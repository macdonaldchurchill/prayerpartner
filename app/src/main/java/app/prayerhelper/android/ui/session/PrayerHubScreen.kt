package app.prayerhelper.android.ui.session

import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PhBadge
import app.prayerhelper.android.core.designsystem.PhEmptyState
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.PhSkeleton
import app.prayerhelper.android.core.designsystem.PhTone
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.ui.common.PhScreen
import app.prayerhelper.android.ui.common.ScreenTitle
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.domain.PrayerDaySummary
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.common.display
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class HubState(
    val loading: Boolean = true,
    val hasRequest: Boolean = false,
    val summary: PrayerDaySummary? = null,
    val schedule: PrayerSchedule = PrayerSchedule(),
)

/** Screen map 6: today's sessions, resume, and start any open session. */
@HiltViewModel
class PrayerHubViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HubState())
    val state: StateFlow<HubState> = _state.asStateFlow()
    private val lock = Mutex()

    init {
        viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(60_000)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            lock.withLock {
                _state.value = HubState(
                    loading = false,
                    hasRequest = prayerPoints.active() != null,
                    summary = prayerDays.summaryNow(),
                    schedule = prayerDays.currentSchedule(),
                )
            }
        }
    }
}

@Composable
fun PrayerHubRoute(onOpenSession: (SessionType) -> Unit, viewModel: PrayerHubViewModel = hiltViewModel()) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    PrayerHubScreen(state, onOpenSession)
}

@Composable
fun PrayerHubScreen(state: HubState, onOpenSession: (SessionType) -> Unit) {
    PhScreen(tag = AppTestTags.screen(TopLevelDestination.PRAYER)) {
        ScreenTitle(stringResource(R.string.hub_title), modifier = Modifier.phReveal(0))
        val summary = state.summary
        if (state.loading || summary == null) {
            repeat(3) { PhSkeleton(height = 88.dp) } // a calm placeholder while today's sessions load
            return@PhScreen
        }
        if (!state.hasRequest) {
            PhEmptyState(PhIcons.Pray, stringResource(R.string.hub_title), stringResource(R.string.hub_no_request))
            return@PhScreen
        }
        SessionType.entries.forEachIndexed { index, type ->
            val status = summary.sessionStatuses.getValue(type)
            PhCard(Modifier.fillMaxWidth().phReveal(index + 1).testTag("hub_${type.name}")) {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(
                        when (type) { SessionType.MORNING -> PhIcons.Sunrise; SessionType.AFTERNOON -> PhIcons.Sun; SessionType.EVENING -> PhIcons.Moon },
                        contentDescription = null, tint = PrayerHelperTheme.extras.yellowDeep, modifier = Modifier.size(32.dp),
                    )
                    Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(type.labelRes()), style = MaterialTheme.typography.titleMedium)
                        val label = when (status) {
                            SessionStatus.UPCOMING -> stringResource(R.string.hub_opens_at, state.schedule.openingTime(type).display())
                            SessionStatus.COMPLETED -> stringResource(R.string.hub_completed)
                            SessionStatus.MISSED -> stringResource(R.string.hub_not_prayed)
                            SessionStatus.IN_PROGRESS -> stringResource(R.string.status_in_progress)
                            SessionStatus.OPEN -> stringResource(R.string.status_open)
                        }
                        PhBadge(
                            label,
                            when (status) {
                                SessionStatus.COMPLETED -> PhTone.Gold
                                SessionStatus.OPEN, SessionStatus.IN_PROGRESS -> PhTone.Accent
                                else -> PhTone.Silver
                            },
                        )
                    }
                    when (status) {
                        SessionStatus.OPEN -> PhButton(onClick = { onOpenSession(type) }, Modifier.testTag("hub_start_${type.name}")) {
                            Text(stringResource(R.string.hub_begin))
                        }
                        SessionStatus.IN_PROGRESS -> PhButton(onClick = { onOpenSession(type) }, Modifier.testTag("hub_start_${type.name}")) {
                            Text(stringResource(R.string.hub_resume))
                        }
                        SessionStatus.COMPLETED -> PhSecondaryButton(onClick = { onOpenSession(type) }, Modifier.testTag("hub_start_${type.name}")) {
                            Text(stringResource(R.string.hub_pray_again))
                        }
                        else -> Unit
                    }
                }
            }
        }
        Text(
            stringResource(R.string.hub_pray_again_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.phReveal(4),
        )
    }
}
