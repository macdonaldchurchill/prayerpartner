package app.prayerhelper.android.core.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Everything the Home screen needs about one prayer day. The four values of rule
 * R16 are kept separate: [completionPercent], [waterPercent], [completedSessions]
 * and [missedSessions].
 */
data class PrayerDaySummary(
    val prayerDay: LocalDate,
    val completionPercent: Int,
    val waterPercent: Double,
    val sessionStatuses: Map<SessionType, SessionStatus>,
    val isReleasingRain: Boolean,
) {
    val completedSessions: Set<SessionType>
        get() = sessionStatuses.filterValues { it == SessionStatus.COMPLETED }.keys

    val missedSessions: Set<SessionType>
        get() = sessionStatuses.filterValues { it == SessionStatus.MISSED }.keys

    val displayPercent: Int get() = CloudEngine.displayPercent(waterPercent)

    val visualState: CloudVisualState get() = CloudEngine.visualState(waterPercent)
}

/** Journey day counting (decision D20): Day 1 is the prayer day the journey began. */
object JourneyCalendar {
    fun dayNumber(journeyStart: LocalDate, today: LocalDate): Int {
        require(!today.isBefore(journeyStart)) { "Today cannot be before the journey started" }
        return ChronoUnit.DAYS.between(journeyStart, today).toInt() + 1
    }
}
