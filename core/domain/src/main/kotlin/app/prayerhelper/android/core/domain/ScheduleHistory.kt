package app.prayerhelper.android.core.domain

import java.time.Instant

/** A schedule and the moment it took effect. */
data class ScheduleVersion(val effectiveFrom: Instant, val schedule: PrayerSchedule)

/**
 * Every schedule the user has had, oldest first.
 *
 * Keeping the history lets the rules honour "a session that is already open stays
 * open" when the user moves an opening time (cloud rule 4 in the plan).
 */
data class ScheduleHistory(val versions: List<ScheduleVersion>) {
    init {
        require(versions.isNotEmpty()) { "A schedule history needs at least one schedule" }
        require(versions.zipWithNext().all { (a, b) -> a.effectiveFrom <= b.effectiveFrom }) {
            "Schedule versions must be in time order"
        }
    }

    /** The schedule in force at [instant]. */
    fun at(instant: Instant): PrayerSchedule =
        versions.lastOrNull { it.effectiveFrom <= instant }?.schedule ?: versions.first().schedule

    val current: PrayerSchedule get() = versions.last().schedule

    fun changedAt(instant: Instant, schedule: PrayerSchedule): ScheduleHistory {
        require(instant >= versions.last().effectiveFrom) { "Schedule changes must be recorded in time order" }
        return ScheduleHistory(versions + ScheduleVersion(instant, schedule))
    }

    companion object {
        fun of(initial: PrayerSchedule = PrayerSchedule()): ScheduleHistory =
            ScheduleHistory(listOf(ScheduleVersion(Instant.MIN, initial)))
    }
}
