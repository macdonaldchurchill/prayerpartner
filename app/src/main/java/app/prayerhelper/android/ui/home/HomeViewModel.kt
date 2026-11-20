package app.prayerhelper.android.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.domain.PrayerDaySummary
import app.prayerhelper.android.core.domain.PrayerPoint
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What "next" means on Home (screen map 5). */
sealed interface NextSession {
    data class OpenNow(val type: SessionType) : NextSession
    data class OpensAt(val type: SessionType, val time: LocalTime) : NextSession
    data class Tomorrow(val morningOpens: LocalTime) : NextSession
}

data class HomeState(
    val loading: Boolean = true,
    val prayerPoint: PrayerPoint? = null,
    val journeyDay: Int? = null,
    val summary: PrayerDaySummary? = null,
    val schedule: PrayerSchedule = PrayerSchedule(),
    val next: NextSession? = null,
    /** The user's reduced-motion setting (the phone's own setting is checked on screen). */
    val reducedMotion: Boolean = false,
    /** The user's "motion effects" (tilt) setting. */
    val motionEffects: Boolean = true,
)

/**
 * Home reads everything from the stored records through the rules engine; it
 * never keeps its own copy of the water level. It refreshes every minute so the
 * cloud drains and sessions open while the screen is visible.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    // Declared before init: init starts refreshes that use it.
    private val refreshLock = Mutex()

    init {
        viewModelScope.launch { prayerPoints.activePrayerPoint.collect { refresh() } }
        viewModelScope.launch {
            while (isActive) {
                delay(REFRESH_MILLIS)
                refresh()
            }
        }
    }

    /** Refreshes run one at a time, so an older read can never overwrite a newer one. */
    fun refresh() {
        viewModelScope.launch {
            refreshLock.withLock { load() }
        }
    }

    private suspend fun load() {
        run {
            val summary = prayerDays.summaryNow()
            val schedule = prayerDays.currentSchedule()
            _state.value = HomeState(
                loading = false,
                prayerPoint = prayerPoints.active(),
                journeyDay = prayerDays.journeyDayNumber(),
                summary = summary,
                schedule = schedule,
                next = nextSession(summary, schedule),
                reducedMotion = settings.current().reducedMotion,
                motionEffects = settings.current().motionEffectsEnabled,
            )
        }
    }

    companion object {
        const val REFRESH_MILLIS = 60_000L

        fun nextSession(summary: PrayerDaySummary, schedule: PrayerSchedule): NextSession {
            SessionType.entries.firstOrNull {
                summary.sessionStatuses[it] == SessionStatus.OPEN || summary.sessionStatuses[it] == SessionStatus.IN_PROGRESS
            }?.let { return NextSession.OpenNow(it) }
            SessionType.entries.firstOrNull { summary.sessionStatuses[it] == SessionStatus.UPCOMING }
                ?.let { return NextSession.OpensAt(it, schedule.openingTime(it)) }
            return NextSession.Tomorrow(schedule.openingTime(SessionType.MORNING))
        }
    }
}
