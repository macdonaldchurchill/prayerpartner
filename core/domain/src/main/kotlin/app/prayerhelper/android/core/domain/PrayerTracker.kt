package app.prayerhelper.android.core.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Everything the rules need to remember. Milestone 2 stores this in the database.
 * The water level is never stored: it is always calculated from [fills].
 */
data class PrayerRecords(
    val scheduleHistory: ScheduleHistory = ScheduleHistory.of(),
    val fills: List<FillEvent> = emptyList(),
    val completions: List<CompletedSession> = emptyList(),
    val inProgress: List<SessionProgress> = emptyList(),
)

/**
 * Applies the approved product rules (plan sections 2 and 3) to [PrayerRecords].
 *
 * Every method takes the current instant and time zone explicitly, so behaviour is
 * fully determined by its inputs and can be tested with simulated clocks.
 */
class PrayerTracker(
    records: PrayerRecords = PrayerRecords(),
    val timers: SessionTimerSettings = SessionTimerSettings(),
) {
    var records: PrayerRecords = records
        private set

    // ---------- Schedule and calendar ----------

    fun scheduleAt(instant: Instant): PrayerSchedule = records.scheduleHistory.at(instant)

    /** Records a schedule change. Already-open sessions stay open; stored empty times never change. */
    fun changeSchedule(at: Instant, schedule: PrayerSchedule) {
        records = records.copy(scheduleHistory = records.scheduleHistory.changedAt(at, schedule))
    }

    fun prayerDayOf(instant: Instant, zone: ZoneId): LocalDate =
        PrayerCalendar.prayerDayOf(instant, scheduleAt(instant), zone)

    fun dayEnd(day: LocalDate, now: Instant, zone: ZoneId): Instant =
        PrayerCalendar.dayEnd(day, scheduleAt(now), zone)

    /**
     * When [type] opens on prayer [day]. If the opening time was changed, a session
     * that had already opened under the earlier schedule keeps that opening (rule 4).
     */
    fun openingInstant(day: LocalDate, type: SessionType, zone: ZoneId): Instant {
        val versions = records.scheduleHistory.versions
        versions.forEachIndexed { index, version ->
            val until = versions.getOrNull(index + 1)?.effectiveFrom ?: Instant.MAX
            val scheduled = PrayerCalendar.instantOn(day, version.schedule.openingTime(type), version.schedule, zone)
            val opens = maxOf(scheduled, version.effectiveFrom)
            if (opens < until) return opens
        }
        error("unreachable: the last schedule version is open-ended")
    }

    // ---------- Completion and water ----------

    fun isCompleted(key: SessionKey): Boolean = records.completions.any { it.key == key }

    /** Today's completion for [day]: the sum of contributions earned that day. */
    fun completionPercent(day: LocalDate): Int =
        records.completions.filter { it.prayerDay == day }.sumOf { it.type.contributionPercent }

    fun lastFill(): FillEvent? = records.fills.maxByOrNull { it.instant }

    fun waterAt(now: Instant): Double = CloudEngine.waterAt(now, lastFill())

    // ---------- Status ----------

    fun progressFor(key: SessionKey): SessionProgress? = records.inProgress.firstOrNull { it.key == key }

    fun status(day: LocalDate, type: SessionType, now: Instant, zone: ZoneId): SessionStatus {
        val key = SessionKey(day, type)
        if (isCompleted(key)) return SessionStatus.COMPLETED
        val today = prayerDayOf(now, zone)
        val progress = progressFor(key)
        return when {
            day.isAfter(today) -> SessionStatus.UPCOMING
            day.isBefore(today) ->
                if (progress != null && !isGraceExpired(day, now, zone)) SessionStatus.IN_PROGRESS else SessionStatus.MISSED
            progress != null -> SessionStatus.IN_PROGRESS
            now < openingInstant(day, type, zone) -> SessionStatus.UPCOMING
            else -> SessionStatus.OPEN
        }
    }

    fun missedSessions(day: LocalDate, now: Instant, zone: ZoneId): Set<SessionType> =
        SessionType.entries.filter { status(day, it, now, zone) == SessionStatus.MISSED }.toSet()

    fun summary(day: LocalDate, now: Instant, zone: ZoneId): PrayerDaySummary = PrayerDaySummary(
        prayerDay = day,
        completionPercent = completionPercent(day),
        waterPercent = waterAt(now),
        sessionStatuses = SessionType.entries.associateWith { status(day, it, now, zone) },
        isReleasingRain = CloudEngine.isReleasingRain(now, lastFill()),
    )

    fun summaryNow(now: Instant, zone: ZoneId): PrayerDaySummary = summary(prayerDayOf(now, zone), now, zone)

    /** Sessions the user can resume now: today's, or yesterday's within the grace period. */
    fun resumableSessions(now: Instant, zone: ZoneId): List<SessionProgress> =
        records.inProgress.filter { !isGraceExpired(it.prayerDay, now, zone) }

    // ---------- Guided session ----------

    /**
     * Starts (or resumes) [type] for the current prayer day. A completed session may be
     * prayed again for devotion; it is marked as a repeat and earns nothing.
     */
    fun startSession(type: SessionType, now: Instant, zone: ZoneId): StartResult {
        val last = lastFill()
        if (last != null && now < last.instant) return StartResult.Refused(StartRefusal.CLOCK_INCONSISTENT)
        val day = prayerDayOf(now, zone)
        val key = SessionKey(day, type)
        progressFor(key)?.let { return StartResult.Resumed(it) }
        if (now < openingInstant(day, type, zone)) return StartResult.Refused(StartRefusal.NOT_YET_OPEN)
        val progress = SessionProgress(type = type, prayerDay = day, startedAt = now, isRepeat = isCompleted(key))
        records = records.copy(inProgress = records.inProgress + progress)
        return StartResult.Started(progress)
    }

    /** Updates how long the stillness timer has run (pauses excluded). */
    fun recordStillness(key: SessionKey, elapsed: Duration): SessionProgress? {
        require(!elapsed.isNegative) { "Elapsed time cannot be negative" }
        val progress = progressFor(key) ?: return null
        val updated = progress.copy(stillnessElapsed = maxOf(progress.stillnessElapsed, elapsed))
        replaceProgress(updated)
        return updated
    }

    /**
     * Completes [stage] by an intentional user action (rule R12). There are no waiting
     * periods; only the stillness timer must have finished. Completing THANKSGIVING
     * finishes the session and, if eligible, awards its contribution (rule R15).
     */
    fun completeStage(key: SessionKey, stage: SessionStage, now: Instant, zone: ZoneId): StageResult {
        val progress = progressFor(key) ?: return StageResult.Rejected(StageRejection.NO_SESSION_IN_PROGRESS)
        if (stage != progress.currentStage) return StageResult.Rejected(StageRejection.WRONG_ORDER)
        if (stage == SessionStage.STILLNESS && progress.stillnessElapsed < timers.stillnessFor(key.type)) {
            return StageResult.Rejected(StageRejection.STILLNESS_TIMER_NOT_FINISHED)
        }
        if (stage != SessionStage.THANKSGIVING) {
            val updated = progress.copy(completedStages = progress.completedStages + stage)
            replaceProgress(updated)
            return StageResult.Advanced(updated)
        }
        return finishSession(progress, now, zone)
    }

    private fun finishSession(progress: SessionProgress, now: Instant, zone: ZoneId): StageResult {
        val last = lastFill()
        if (last != null && now < last.instant) return StageResult.Rejected(StageRejection.CLOCK_INCONSISTENT)

        records = records.copy(inProgress = records.inProgress.filterNot { it.key == progress.key })
        if (progress.isRepeat || isCompleted(progress.key)) {
            return StageResult.SessionFinished(CompletionOutcome.NOT_AWARDED_ALREADY_COMPLETED, null, null)
        }
        if (isGraceExpired(progress.prayerDay, now, zone)) {
            return StageResult.SessionFinished(CompletionOutcome.NOT_AWARDED_GRACE_EXPIRED, null, null)
        }

        val day = progress.prayerDay
        val completion = completionPercent(day) + progress.type.contributionPercent
        val fill = FillEvent(
            instant = now,
            level = CloudEngine.levelAfterCompletion(completion, waterAt(now)),
            emptyAt = nextMorningOpeningAfter(day, now, zone),
            prayerDay = day,
            dayCompletion = completion,
        )
        val completed = CompletedSession(progress.type, day, progress.startedAt, now)
        records = records.copy(completions = records.completions + completed, fills = records.fills + fill)
        return StageResult.SessionFinished(CompletionOutcome.AWARDED, completed, fill)
    }

    /** Removes in-progress sessions whose grace period has passed (they show as Not prayed). */
    fun pruneExpiredSessions(now: Instant, zone: ZoneId) {
        records = records.copy(
            inProgress = records.inProgress.filterNot { isGraceExpired(it.prayerDay, now, zone) },
        )
    }

    // ---------- Reminders ----------

    /**
     * Reminders to schedule from [now]: today's and tomorrow's, in the schedule now in
     * force, skipping sessions already completed or in progress (test CE-29).
     */
    fun upcomingReminders(now: Instant, zone: ZoneId): List<PlannedReminder> {
        val schedule = scheduleAt(now)
        val today = prayerDayOf(now, zone)
        return listOf(today, today.plusDays(1)).flatMap { day ->
            SessionType.entries.mapNotNull { type ->
                val at = PrayerCalendar.instantOn(day, schedule.reminderTime(type), schedule, zone)
                val key = SessionKey(day, type)
                if (at > now && !isCompleted(key) && progressFor(key) == null) PlannedReminder(type, day, at) else null
            }
        }.sortedBy { it.at }
    }

    // ---------- Helpers ----------

    /** Decision P1: credit is possible until the end of the prayer day plus the grace period (inclusive). */
    private fun isGraceExpired(day: LocalDate, now: Instant, zone: ZoneId): Boolean =
        now > dayEnd(day, now, zone).plus(PrayerSchedule.GRACE_PERIOD)

    /**
     * The cloud empties at the morning opening of the next prayer day (cloud rule 1).
     * If that moment has already passed (possible only for a completion inside the
     * grace period with a very early morning), the following morning opening is used.
     */
    private fun nextMorningOpeningAfter(day: LocalDate, now: Instant, zone: ZoneId): Instant {
        var candidateDay = day.plusDays(1)
        while (true) {
            val opening = openingInstant(candidateDay, SessionType.MORNING, zone)
            if (opening > now) return opening
            candidateDay = candidateDay.plusDays(1)
        }
    }

    private fun replaceProgress(updated: SessionProgress) {
        records = records.copy(inProgress = records.inProgress.map { if (it.key == updated.key) updated else it })
    }
}
