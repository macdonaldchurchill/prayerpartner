package app.prayerhelper.android.ui.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import app.prayerhelper.android.core.content.ResolvedSession
import app.prayerhelper.android.core.content.ScriptureTranslation
import app.prayerhelper.android.core.content.SessionContentResolver
import app.prayerhelper.android.core.data.JournalRepository
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.notifications.ReminderScheduler
import app.prayerhelper.android.core.domain.CompletionOutcome
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionProgress
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.core.domain.StageRejection
import app.prayerhelper.android.core.domain.StageResult
import app.prayerhelper.android.core.domain.StartRefusal
import app.prayerhelper.android.core.domain.StartResult
import app.prayerhelper.android.core.domain.TextLimits
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The result shown after thanksgiving is completed. */
data class SessionResult(
    val outcome: CompletionOutcome,
    /** Percent this session added to today's completion (0 when nothing was earned). */
    val earnedPercent: Int,
    val waterBefore: Double,
    val waterAfter: Double,
)

/** Which parts of the session were written or chosen by AI (they are labelled as such on screen). */
enum class AiPart { PRAYER, SCRIPTURE, QUESTION }

data class SessionState(
    val type: SessionType,
    val loading: Boolean = true,
    val refused: StartRefusal? = null,
    val content: ResolvedSession? = null,
    val requestText: String? = null,
    val stage: SessionStage? = null,
    val isRepeat: Boolean = false,
    val stillnessRequired: Duration = Duration.ZERO,
    val stillnessElapsed: Duration = Duration.ZERO,
    val stillnessRunning: Boolean = false,
    val personalLength: Duration = Duration.ZERO,
    val personalElapsed: Duration = Duration.ZERO,
    val personalRunning: Boolean = false,
    val reflection: String = "",
    val busy: Boolean = false,
    /** Set when the stillness timer had not finished (should not happen: the button is disabled). */
    val rejection: StageRejection? = null,
    val result: SessionResult? = null,
    val aiParts: Set<AiPart> = emptySet(),
) {
    val stageNumber: Int get() = (stage?.ordinal ?: SessionStage.entries.size - 1) + 1
    val stillnessFinished: Boolean get() = stillnessElapsed >= stillnessRequired
    val timerRunning: Boolean get() = stillnessRunning || personalRunning
}

/**
 * Runs one guided session (rules R12–R15). Every stage is completed by a user action;
 * progress is saved after each stage and the stillness time is saved as it runs, so a
 * session killed mid-way resumes where it stopped. The cloud only changes when the
 * rules engine awards the session at thanksgiving.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val prayerDays: PrayerDayRepository,
    private val prayerPoints: PrayerPointRepository,
    private val journal: JournalRepository,
    private val settings: SettingsRepository,
    private val resolver: SessionContentResolver,
    private val reminders: ReminderScheduler,
    private val ai: app.prayerhelper.android.ai.AiSessionService,
) : ViewModel() {

    private val type = SessionType.valueOf(requireNotNull(savedState.get<String>(ARG_TYPE)) { "Missing session type" })
    private val _state = MutableStateFlow(SessionState(type))
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val lock = Mutex()
    private var progress: SessionProgress? = null
    private var prayerPointId: Long? = null
    private var waterBefore = 0.0
    private var unsaved = Duration.ZERO

    /** Starts or resumes the session. Called once by the screen; later calls do nothing. */
    suspend fun load() = lock.withLock {
        if (!_state.value.loading) return@withLock
        val current = settings.current()
        val point = prayerPoints.active()
        prayerPointId = point?.id
        val started = when (val r = prayerDays.startSession(type)) {
            is StartResult.Started -> r.progress
            is StartResult.Resumed -> r.progress
            is StartResult.Refused -> {
                _state.value = SessionState(type, loading = false, refused = r.reason)
                return@withLock
            }
        }
        progress = started
        reminders.cancelFollowUp() // the user is back
        waterBefore = prayerDays.waterNow()
        val translation = current.translation?.let { ScriptureTranslation.valueOf(it.name) } ?: ScriptureTranslation.WEB
        val content = withContext(Dispatchers.IO) {
            resolver.resolve(started.prayerDay, point?.theme ?: PrayerTheme.OTHER, type, translation)
        }
        _state.value = SessionState(
            type = type,
            loading = false,
            content = content,
            requestText = point?.text,
            stage = started.currentStage,
            isRepeat = started.isRepeat,
            stillnessRequired = current.timers.stillnessFor(type),
            stillnessElapsed = started.stillnessElapsed,
            personalLength = current.timers.personalPrayerFor(type),
        )
    }

    private var aiRequested = false

    /**
     * Asks for the optional AI prayer and question (only if the user allowed it). The session never waits
     * for this: it is already showing curated content, and AI content replaces a part only if that part
     * has not been shown yet. Failure or a rejected answer changes nothing.
     */
    suspend fun loadAi() {
        val s = _state.value
        val p = progress ?: return
        val content = s.content ?: return
        if (aiRequested || s.stage == null) return
        aiRequested = true
        val point = prayerPoints.active()
        val result = ai.fetch(p.prayerDay, point?.theme ?: PrayerTheme.OTHER, type, point?.text)
        val aiContent = (result as? app.prayerhelper.android.core.ai.AiResult.Success)?.content ?: return
        val translation = settings.current().translation?.let { ScriptureTranslation.valueOf(it.name) } ?: ScriptureTranslation.WEB
        val chosen = withContext(Dispatchers.IO) { resolver.passageById(aiContent.scriptureId, translation) } ?: return
        lock.withLock {
            val now = _state.value
            val base = now.content ?: return@withLock
            when (now.stage) {
                SessionStage.OPENING_PRAYER -> _state.value = now.copy(
                    content = base.copy(
                        openingPrayer = aiContent.openingPrayer,
                        scriptureIntro = chosen.first.intro,
                        scripture = chosen.second,
                        meditationPrompt = aiContent.reflectionPrompt,
                    ),
                    aiParts = setOf(AiPart.PRAYER, AiPart.SCRIPTURE, AiPart.QUESTION),
                )
                SessionStage.SCRIPTURE -> _state.value = now.copy(
                    content = base.copy(scriptureIntro = chosen.first.intro, scripture = chosen.second, meditationPrompt = aiContent.reflectionPrompt),
                    aiParts = setOf(AiPart.SCRIPTURE, AiPart.QUESTION),
                )
                else -> Unit
            }
        }
    }

    fun setReflection(text: String) {
        _state.value = _state.value.copy(reflection = text.take(TextLimits.JOURNAL_ENTRY_MAX))
    }

    /** Start or pause the timer of the current stage (stillness, or the optional personal-prayer timer). */
    suspend fun toggleTimer() {
        val s = _state.value
        when (s.stage) {
            SessionStage.STILLNESS -> {
                if (s.stillnessFinished) return
                _state.value = s.copy(stillnessRunning = !s.stillnessRunning)
                if (s.stillnessRunning) saveStillness() // paused: keep the time
            }
            SessionStage.PERSONAL_PRAYER -> {
                if (s.personalElapsed >= s.personalLength) return
                _state.value = s.copy(personalRunning = !s.personalRunning)
            }
            else -> Unit
        }
    }

    /** Advances a running timer by [delta]. Called about once a second while a timer runs. */
    suspend fun tick(delta: Duration) {
        val s = _state.value
        if (s.stillnessRunning) {
            val elapsed = minOf(s.stillnessRequired, s.stillnessElapsed + delta)
            val finished = elapsed >= s.stillnessRequired
            _state.value = s.copy(stillnessElapsed = elapsed, stillnessRunning = !finished)
            unsaved += delta
            if (finished || unsaved >= SAVE_EVERY) saveStillness()
        } else if (s.personalRunning) {
            val elapsed = minOf(s.personalLength, s.personalElapsed + delta)
            _state.value = s.copy(personalElapsed = elapsed, personalRunning = elapsed < s.personalLength)
        }
    }

    /** Pauses any running timer and saves the stillness time (called when the screen is left). */
    suspend fun pauseAndSave() {
        _state.value = _state.value.copy(stillnessRunning = false, personalRunning = false)
        saveStillness()
        // Left unfinished: Persistent reminders send one follow-up.
        if (progress != null) runCatching { reminders.scheduleFollowUp(type) }
    }

    private suspend fun saveStillness() {
        val p = progress ?: return
        if (_state.value.stage != SessionStage.STILLNESS) return
        unsaved = Duration.ZERO
        prayerDays.recordStillness(p.key, _state.value.stillnessElapsed)
    }

    /** The user's intentional "Continue / Amen" for the current stage (rule R12). */
    suspend fun continueStage() = lock.withLock {
        val s = _state.value
        val p = progress ?: return@withLock
        val stage = s.stage ?: return@withLock
        if (s.busy) return@withLock
        _state.value = s.copy(busy = true, stillnessRunning = false, personalRunning = false)
        if (stage == SessionStage.STILLNESS) prayerDays.recordStillness(p.key, s.stillnessElapsed)
        if (stage == SessionStage.PERSONAL_PRAYER && s.reflection.isNotBlank()) {
            // Optional reflection (rule R14): saved privately on the phone.
            prayerPointId?.let { journal.add(it, s.reflection, p.key) }
        }
        when (val result = prayerDays.completeStage(p.key, stage)) {
            is StageResult.Advanced -> {
                progress = result.progress
                _state.value = _state.value.copy(
                    busy = false,
                    stage = result.progress.currentStage,
                    reflection = "",
                )
            }
            is StageResult.SessionFinished -> {
                progress = null
                runCatching { reminders.cancelFollowUp(); reminders.reschedule() } // a prayed session needs no reminder
                val earned = result.completed?.type?.contributionPercent ?: 0
                _state.value = _state.value.copy(
                    busy = false,
                    stage = null,
                    result = SessionResult(result.outcome, earned, waterBefore, prayerDays.waterNow()),
                )
            }
            is StageResult.Rejected -> _state.value = _state.value.copy(busy = false, rejection = result.reason)
        }
    }

    companion object {
        const val ARG_TYPE = "type"
        private val SAVE_EVERY: Duration = Duration.ofSeconds(5)
    }
}
