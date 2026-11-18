package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — time zones and daylight saving (cloud rule 5, section 7.2). */
class TimeZoneTest {

    @Test
    fun `CE-30 example A in Africa Lagos (UTC+1, no daylight saving)`() {
        val tracker = PrayerTracker()
        assertEquals(Instant.parse("2026-11-17T05:00:00Z"), at(TUE, "06:00", LAGOS))
        tracker.pray(MORNING, at(TUE, "06:00"))
        assertWater(52.5, tracker.waterAt(at(TUE, "09:00")))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        assertWater(65.0, tracker.waterAt(at(TUE, "17:00")))
        tracker.pray(EVENING, at(TUE, "21:00"))
        assertWater(100.0, tracker.waterAt(at(TUE, "21:00")))
        assertWater(66.67, tracker.waterAt(at(WED, "00:00")))
        assertWater(33.33, tracker.waterAt(at(WED, "03:00")))
        assertWater(0.0, tracker.waterAt(at(WED, "06:00")))
    }

    @Test
    fun `CE-31 travelling from Lagos to London does not move the water and uses London times`() {
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(TUE, "06:00", LAGOS), LAGOS)
        tracker.pray(AFTERNOON, at(TUE, "13:00", LAGOS), LAGOS)
        val landing = Instant.parse("2026-11-17T18:00:00Z")
        assertWater(55.0, tracker.waterAt(landing)) // same instant, either zone
        assertEquals(TUE, tracker.prayerDayOf(landing, LONDON))
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, EVENING, at(TUE, "20:29", LONDON), LONDON))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, EVENING, at(TUE, "20:30", LONDON), LONDON))
        val fill = tracker.pray(EVENING, at(TUE, "21:00", LONDON), LONDON).fill!!
        assertWater(100.0, fill.level)
        assertEquals(TUE, fill.prayerDay)
        assertEquals(at(WED, "06:00", LONDON), fill.emptyAt)
    }

    @Test
    fun `CE-32 London spring forward makes the night 8 real hours, so the water is 37_5 at 03 00`() {
        val sat = LocalDate.of(2027, 3, 27)
        val sun = sat.plusDays(1)
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(sat, "06:00", LONDON), LONDON)
        tracker.pray(AFTERNOON, at(sat, "13:00", LONDON), LONDON)
        val fill = tracker.pray(EVENING, at(sat, "21:00", LONDON), LONDON).fill!!
        assertEquals(Instant.parse("2027-03-28T05:00:00Z"), fill.emptyAt) // 06:00 BST
        assertEquals(8 * 3600L, java.time.Duration.between(fill.instant, fill.emptyAt).seconds)
        assertWater(37.5, tracker.waterAt(at(sun, "03:00", LONDON)))
        assertWater(0.0, tracker.waterAt(at(sun, "06:00", LONDON)))
    }

    @Test
    fun `CE-33 New York fall back makes the night 10 real hours, so the water is 30 at 03 00`() {
        val sat = LocalDate.of(2026, 10, 31)
        val sun = sat.plusDays(1)
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(sat, "06:00", NEW_YORK), NEW_YORK)
        tracker.pray(AFTERNOON, at(sat, "13:00", NEW_YORK), NEW_YORK)
        val fill = tracker.pray(EVENING, at(sat, "21:00", NEW_YORK), NEW_YORK).fill!!
        assertEquals(10 * 3600L, java.time.Duration.between(fill.instant, fill.emptyAt).seconds)
        assertWater(30.0, tracker.waterAt(at(sun, "03:00", NEW_YORK)))
    }

    @Test
    fun `CE-34 both 01 30 EDT and 01 30 EST belong to Saturday and the evening is awarded only once`() {
        val sat = LocalDate.of(2026, 10, 31)
        val firstOneThirty = Instant.parse("2026-11-01T05:30:00Z") // 01:30 EDT
        val secondOneThirty = Instant.parse("2026-11-01T06:30:00Z") // 01:30 EST
        val tracker = PrayerTracker()
        assertEquals(sat, tracker.prayerDayOf(firstOneThirty, NEW_YORK))
        assertEquals(sat, tracker.prayerDayOf(secondOneThirty, NEW_YORK))
        assertAwarded(tracker.pray(EVENING, firstOneThirty, NEW_YORK))
        val again = tracker.pray(EVENING, secondOneThirty, NEW_YORK)
        assertEquals(CompletionOutcome.NOT_AWARDED_ALREADY_COMPLETED, again.outcome)
        assertEquals(15, tracker.completionPercent(sat))
        assertEquals(1, tracker.records.completions.size)
    }

    @Test
    fun `CE-35 a day boundary inside the skipped hour falls at the first valid instant`() {
        val schedule = PrayerSchedule(dayStart = LocalTime.of(2, 30))
        val day = LocalDate.of(2027, 3, 14) // US clocks jump 02:00 → 03:00
        val start = PrayerCalendar.dayStart(day, schedule, NEW_YORK)
        assertEquals(Instant.parse("2027-03-14T07:00:00Z"), start) // 03:00 EDT
        assertEquals(day.minusDays(1), PrayerCalendar.prayerDayOf(start.minusSeconds(1), schedule, NEW_YORK))
        assertEquals(day, PrayerCalendar.prayerDayOf(start, schedule, NEW_YORK))
    }

    @Test
    fun `opening and reminder times are local wall-clock times in each zone`() {
        val tracker = PrayerTracker()
        listOf(LAGOS, LONDON, NEW_YORK).forEach { zone ->
            assertEquals(at(TUE, "06:00", zone), tracker.openingInstant(TUE, MORNING, zone))
            assertEquals(at(TUE, "12:30", zone), tracker.openingInstant(TUE, AFTERNOON, zone))
            assertTrue(tracker.upcomingReminders(at(TUE, "05:00", zone), zone).first().at == at(TUE, "06:00", zone))
        }
    }
}
