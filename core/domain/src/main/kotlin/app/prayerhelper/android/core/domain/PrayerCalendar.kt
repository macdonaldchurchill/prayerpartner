package app.prayerhelper.android.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Converts between instants and prayer days (rules R6, cloud rule 5).
 *
 * A prayer day is identified by the calendar date on which it starts. With the
 * default 03:00 start, Tuesday's prayer day runs from Tue 03:00 to Wed 02:59:59.
 *
 * Daylight-saving rules:
 * - A local time that does not exist (clocks jump forward) resolves to the first
 *   valid instant after the jump (test CE-35).
 * - A local time that occurs twice (clocks go back) resolves to its first occurrence.
 */
object PrayerCalendar {

    fun resolve(dateTime: LocalDateTime, zone: ZoneId): Instant {
        val rules = zone.rules
        return if (rules.getValidOffsets(dateTime).isEmpty()) {
            rules.getTransition(dateTime).instant
        } else {
            ZonedDateTime.ofLocal(dateTime, zone, null).toInstant()
        }
    }

    /** The instant prayer day [day] starts. */
    fun dayStart(day: LocalDate, schedule: PrayerSchedule, zone: ZoneId): Instant =
        resolve(day.atTime(schedule.dayStart), zone)

    /** The instant prayer day [day] ends (= the start of the next prayer day). */
    fun dayEnd(day: LocalDate, schedule: PrayerSchedule, zone: ZoneId): Instant =
        dayStart(day.plusDays(1), schedule, zone)

    /** The prayer day that [instant] belongs to. */
    fun prayerDayOf(instant: Instant, schedule: PrayerSchedule, zone: ZoneId): LocalDate {
        val calendarDate = instant.atZone(zone).toLocalDate()
        return if (instant >= dayStart(calendarDate, schedule, zone)) calendarDate else calendarDate.minusDays(1)
    }

    /** The instant of local [time] within prayer day [day] (times before the day start fall after midnight). */
    fun instantOn(day: LocalDate, time: LocalTime, schedule: PrayerSchedule, zone: ZoneId): Instant {
        val date = if (time >= schedule.dayStart) day else day.plusDays(1)
        return resolve(LocalDateTime.of(date, time), zone)
    }
}
