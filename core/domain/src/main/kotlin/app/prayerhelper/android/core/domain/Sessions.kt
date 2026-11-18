package app.prayerhelper.android.core.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** The six stages of every session, in their required order (rule R12). */
enum class SessionStage {
    OPENING_PRAYER,
    SCRIPTURE,
    PRAISE,
    STILLNESS,
    PERSONAL_PRAYER,
    THANKSGIVING,
}

/** How a session appears to the user on a given prayer day. */
enum class SessionStatus {
    /** Not open yet today (or a future day). */
    UPCOMING,

    /** Open and not started. */
    OPEN,

    /** Started and not finished (resumable). */
    IN_PROGRESS,

    /** Earned its contribution on that prayer day. */
    COMPLETED,

    /** Shown as "Not prayed": the prayer day (and any grace period) ended without completion. */
    MISSED,
}

/** Identifies one session on one prayer day. */
data class SessionKey(val prayerDay: LocalDate, val type: SessionType)

/** A session that earned its contribution. */
data class CompletedSession(
    val type: SessionType,
    val prayerDay: LocalDate,
    val startedAt: Instant,
    val completedAt: Instant,
) {
    val key: SessionKey get() = SessionKey(prayerDay, type)
}

/**
 * A session that has been started but not finished. Saved after every stage so the
 * user can resume (rule R15).
 *
 * @property isRepeat true when the session was already completed today: it can be
 *   prayed again for devotion but earns nothing (rule R11).
 * @property stillnessElapsed time the stillness timer has run (pauses excluded).
 */
data class SessionProgress(
    val type: SessionType,
    val prayerDay: LocalDate,
    val startedAt: Instant,
    val isRepeat: Boolean = false,
    val completedStages: List<SessionStage> = emptyList(),
    val stillnessElapsed: Duration = Duration.ZERO,
) {
    init {
        require(completedStages == SessionStage.entries.take(completedStages.size)) {
            "Stages must be completed in order"
        }
    }

    val key: SessionKey get() = SessionKey(prayerDay, type)

    /** The stage the user is on, or null once every stage is complete. */
    val currentStage: SessionStage? get() = SessionStage.entries.getOrNull(completedStages.size)
}

/** A reminder that should be scheduled (used by the reminder system in Milestone 7). */
data class PlannedReminder(val type: SessionType, val prayerDay: LocalDate, val at: Instant)

sealed interface StartResult {
    data class Started(val progress: SessionProgress) : StartResult
    data class Resumed(val progress: SessionProgress) : StartResult
    data class Refused(val reason: StartRefusal) : StartResult
}

enum class StartRefusal {
    /** The session has not opened yet on the current prayer day. */
    NOT_YET_OPEN,

    /** The device clock is earlier than the last recorded prayer. */
    CLOCK_INCONSISTENT,
}

sealed interface StageResult {
    /** The stage was completed; the session continues. */
    data class Advanced(val progress: SessionProgress) : StageResult

    /** Thanksgiving was completed, so the session is finished. */
    data class SessionFinished(
        val outcome: CompletionOutcome,
        val completed: CompletedSession?,
        val fill: FillEvent?,
    ) : StageResult

    data class Rejected(val reason: StageRejection) : StageResult
}

enum class CompletionOutcome {
    /** The contribution was earned and the cloud filled. */
    AWARDED,

    /** A devotional repeat: nothing more is earned (rule R11). */
    NOT_AWARDED_ALREADY_COMPLETED,

    /** Started before the day ended but finished after the grace period (decision P1). */
    NOT_AWARDED_GRACE_EXPIRED,
}

enum class StageRejection {
    NO_SESSION_IN_PROGRESS,
    WRONG_ORDER,
    STILLNESS_TIMER_NOT_FINISHED,
    CLOCK_INCONSISTENT,
}
