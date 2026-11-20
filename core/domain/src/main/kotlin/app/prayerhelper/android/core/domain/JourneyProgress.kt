package app.prayerhelper.android.core.domain

import java.time.LocalDate

/** One day in the 30-day calendar: which sessions were prayed. No scores, no streaks (rule R18). */
data class JourneyDay(val day: LocalDate, val prayed: Set<SessionType>) {
    val sessionCount: Int get() = prayed.size
}

/** Gentle milestone messages at Days 7, 30, 60 and 100 (rule R18, decision D20). */
enum class JourneyMilestone(val day: Int) {
    WEEK(7), MONTH(30), SIXTY(60), HUNDRED(100);

    companion object {
        /** How many days after a milestone its message is still shown. */
        const val SHOWN_FOR_DAYS = 3
    }
}

/** What the Journey screen shows about the active journey. Computed from stored sessions, never stored. */
data class JourneyProgress(
    val dayNumber: Int,
    /** The last 30 prayer days, oldest first, never earlier than Day 1 of the journey. */
    val calendar: List<JourneyDay>,
    /** Sessions prayed in the last 7 prayer days, out of [SESSIONS_PER_WEEK]. */
    val sessionsThisWeek: Int,
    val milestone: JourneyMilestone?,
) {
    companion object {
        const val CALENDAR_DAYS = 30
        const val SESSIONS_PER_WEEK = 21

        fun of(journeyStart: LocalDate, today: LocalDate, completions: List<CompletedSession>): JourneyProgress {
            val dayNumber = if (today.isBefore(journeyStart)) 1 else JourneyCalendar.dayNumber(journeyStart, today)
            val firstDay = maxOf(journeyStart, today.minusDays(CALENDAR_DAYS - 1L))
            val byDay = completions.groupBy({ it.prayerDay }, { it.type })
            val calendar = generateSequence(firstDay) { it.plusDays(1) }
                .takeWhile { !it.isAfter(today) }
                .map { JourneyDay(it, byDay[it].orEmpty().toSet()) }
                .toList()
            val weekStart = maxOf(journeyStart, today.minusDays(6))
            val week = calendar.filter { !it.day.isBefore(weekStart) }.sumOf { it.sessionCount }
            val milestone = JourneyMilestone.entries.lastOrNull {
                dayNumber >= it.day && dayNumber - it.day <= JourneyMilestone.SHOWN_FOR_DAYS
            }
            return JourneyProgress(dayNumber, calendar, week, milestone)
        }
    }
}
