package app.prayerhelper.android.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.PrayerPointResult
import app.prayerhelper.android.core.data.ProfileRepository
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.ui.prayerpoint.RequestError
import app.prayerhelper.android.ui.prayerpoint.RequestValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Screens 2–4 of the screen map: introduction, first request, preferences (D23). */
enum class OnboardingStep { WELCOME, ONE_REQUEST, THREE_SESSIONS, PRIVACY, REQUEST, PREFERENCES }

data class OnboardingState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val requestText: String = "",
    val theme: PrayerTheme? = null,
    val requestError: RequestError? = null,
    val themeMissing: Boolean = false,
    val firstName: String = "",
    val translation: BibleTranslation? = null,
    val translationMissing: Boolean = false,
    val schedule: PrayerSchedule = PrayerSchedule(),
    val scheduleInvalid: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
    private val profile: ProfileRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val schedule = runCatching { prayerDays.currentSchedule() }.getOrDefault(PrayerSchedule())
            val existing = prayerPoints.active()
            _state.update {
                it.copy(
                    schedule = schedule,
                    requestText = existing?.text ?: it.requestText,
                    theme = existing?.theme ?: it.theme,
                )
            }
        }
    }

    fun next() = _state.update { current ->
        when (current.step) {
            OnboardingStep.REQUEST -> {
                val error = RequestValidation.textError(current.requestText)
                val themeMissing = current.theme == null
                if (error != null || themeMissing) {
                    current.copy(requestError = error, themeMissing = themeMissing)
                } else {
                    current.copy(step = OnboardingStep.PREFERENCES)
                }
            }
            OnboardingStep.PREFERENCES -> current
            else -> current.copy(step = OnboardingStep.entries[current.step.ordinal + 1])
        }
    }

    fun back() = _state.update { if (it.step.ordinal > 0) it.copy(step = OnboardingStep.entries[it.step.ordinal - 1]) else it }

    fun setRequestText(text: String) = _state.update { it.copy(requestText = text, requestError = null) }
    fun setTheme(theme: PrayerTheme) = _state.update { it.copy(theme = theme, themeMissing = false) }
    fun setFirstName(name: String) = _state.update { it.copy(firstName = name.take(50)) }
    fun setTranslation(translation: BibleTranslation) = _state.update { it.copy(translation = translation, translationMissing = false) }

    /** Moves one session's reminder; its opening time follows (decision P2). Invalid orders are refused. */
    fun setReminder(type: SessionType, time: LocalTime) = _state.update { current ->
        runCatching { current.schedule.withReminder(type, time) }
            .fold(
                onSuccess = { current.copy(schedule = it, scheduleInvalid = false) },
                onFailure = { current.copy(scheduleInvalid = true) },
            )
    }

    /** Saves everything, then marks onboarding complete (which switches the app to Home). */
    fun finish() {
        val current = _state.value
        if (current.saving) return
        val textError = RequestValidation.textError(current.requestText)
        if (textError != null || current.theme == null) {
            _state.update { it.copy(step = OnboardingStep.REQUEST, requestError = textError, themeMissing = it.theme == null) }
            return
        }
        if (current.translation == null) {
            _state.update { it.copy(translationMissing = true) }
            return
        }
        _state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val saved = runCatching {
                when (prayerPoints.create(current.requestText, current.theme)) {
                    is PrayerPointResult.Success, PrayerPointResult.AlreadyActive -> Unit
                    else -> error("The prayer request could not be saved")
                }
                profile.setFirstName(current.firstName)
                settings.setTranslation(current.translation)
                if (current.schedule != prayerDays.currentSchedule()) prayerDays.changeSchedule(current.schedule)
                settings.setOnboardingComplete(true)
            }.isSuccess
            _state.update { it.copy(saving = false, saveFailed = !saved) }
        }
    }
}
