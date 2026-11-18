package app.prayerhelper.android.core.domain

import java.time.Duration
import java.time.LocalTime

/**
 * The user's daily prayer schedule, in local wall-clock times.
 *
 * - Reminder times default to 06:00 / 13:00 / 21:00 (rule R8).
 * - Opening times are derived from reminder times (decision P2): Morning opens at
 *   its reminder time; Afternoon and Evening open 30 minutes before theirs. With the
 *   defaults this gives 06:00 / 12:30 / 20:30 (rule R7).
 * - The prayer day starts at [dayStart], 03:00 by default (rule R6).
 *
 * Times after midnight but before [dayStart] belong to the end of the prayer day
 * (e.g. an evening reminder at 00:30). The constructor rejects schedules whose
 * sessions are not in Morning → Afternoon → Evening order within the prayer day.
 */
data class PrayerSchedule(
    val morningReminder: LocalTime = DEFAULT_MORNING_REMINDER,
    val afternoonReminder: LocalTime = DEFAULT_AFTERNOON_REMINDER,
    val eveningReminder: LocalTime = DEFAULT_EVENING_REMINDER,
    val dayStart: LocalTime = DEFAULT_DAY_START,
) {
    init {
        SessionType.entries.forEach { type ->
            require(secondsIntoDay(openingTime(type)) <= secondsIntoDay(reminderTime(type))) {
                "$type would open after its reminder (it would cross the start of the prayer day)."
            }
        }
        SessionType.entries.zipWithNext().forEach { (earlier, later) ->
            require(secondsIntoDay(openingTime(earlier)) < secondsIntoDay(openingTime(later))) {
                "$earlier must open before $later within the prayer day."
            }
            require(secondsIntoDay(reminderTime(earlier)) < secondsIntoDay(reminderTime(later))) {
                "$earlier reminder must come before $later reminder within the prayer day."
            }
        }
    }

    fun reminderTime(type: SessionType): LocalTime = when (type) {
        SessionType.MORNING -> morningReminder
        SessionType.AFTERNOON -> afternoonReminder
        SessionType.EVENING -> eveningReminder
    }

    fun openingTime(type: SessionType): LocalTime = reminderTime(type).minus(openingLead(type))

    /** Seconds from the start of the prayer day to [time] (0 until 24 h). */
    fun secondsIntoDay(time: LocalTime): Int =
        Math.floorMod(time.toSecondOfDay() - dayStart.toSecondOfDay(), SECONDS_PER_DAY)

    /** Returns a copy with one session's reminder (and therefore its opening time) moved. */
    fun withReminder(type: SessionType, time: LocalTime): PrayerSchedule = when (type) {
        SessionType.MORNING -> copy(morningReminder = time)
        SessionType.AFTERNOON -> copy(afternoonReminder = time)
        SessionType.EVENING -> copy(eveningReminder = time)
    }

    companion object {
        val DEFAULT_MORNING_REMINDER: LocalTime = LocalTime.of(6, 0)
        val DEFAULT_AFTERNOON_REMINDER: LocalTime = LocalTime.of(13, 0)
        val DEFAULT_EVENING_REMINDER: LocalTime = LocalTime.of(21, 0)
        val DEFAULT_DAY_START: LocalTime = LocalTime.of(3, 0)

        /**
         * Decision P1: a session started before the prayer day ends may still be
         * completed, and credited to that day, up to this long afterwards (03:00 → 04:00).
         */
        val GRACE_PERIOD: Duration = Duration.ofMinutes(60)

        /** How long before its reminder each session opens (decision P2). */
        fun openingLead(type: SessionType): Duration = when (type) {
            SessionType.MORNING -> Duration.ZERO
            SessionType.AFTERNOON, SessionType.EVENING -> Duration.ofMinutes(30)
        }

        private const val SECONDS_PER_DAY = 24 * 60 * 60
    }
}
