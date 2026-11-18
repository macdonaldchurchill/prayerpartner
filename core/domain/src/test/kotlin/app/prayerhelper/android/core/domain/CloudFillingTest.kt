package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — filling and depletion (Example A, Africa/Lagos). */
class CloudFillingTest {

    private val tracker = PrayerTracker()

    @Test
    fun `CE-01 with no sessions completion and water stay 0 all day`() {
        for (hour in 3..26) {
            val now = at(TUE, "03:00").plusSeconds((hour - 3) * 3600L)
            assertEquals(0, tracker.completionPercent(TUE))
            assertWater(0.0, tracker.waterAt(now))
        }
    }

    @Test
    fun `CE-02 completing morning at 06 00 gives completion 60 and water 60`() {
        assertAwarded(tracker.pray(MORNING, at(TUE, "06:00")))
        assertEquals(60, tracker.completionPercent(TUE))
        assertWater(60.0, tracker.waterAt(at(TUE, "06:00")))
    }

    @Test
    fun `CE-03 after morning the water drains to 52_5 at 09 00, about 42_54 at 12 59 and 42_5 at 13 00`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        assertWater(52.5, tracker.waterAt(at(TUE, "09:00")))
        assertWater(42.54, tracker.waterAt(at(TUE, "12:59")))
        assertWater(42.5, tracker.waterAt(at(TUE, "13:00")))
    }

    @Test
    fun `CE-04 completing afternoon at 13 00 gives completion 85 and water 85`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        assertAwarded(tracker.pray(AFTERNOON, at(TUE, "13:00")))
        assertEquals(85, tracker.completionPercent(TUE))
        assertWater(85.0, tracker.waterAt(at(TUE, "13:00")))
    }

    @Test
    fun `CE-05 after afternoon the water drains to 65 at 17 00 and 45 at 21 00`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        assertWater(65.0, tracker.waterAt(at(TUE, "17:00")))
        assertWater(45.0, tracker.waterAt(at(TUE, "21:00")))
    }

    @Test
    fun `CE-06 completing evening at 21 00 gives completion 100, water 100 and a full cloud`() {
        prayFullDay()
        assertEquals(100, tracker.completionPercent(TUE))
        val summary = tracker.summary(TUE, at(TUE, "21:00"), LAGOS)
        assertWater(100.0, summary.waterPercent)
        assertEquals(CloudVisualState.FULL, summary.visualState)
        assertTrue("rain falls after a fully prayed day", summary.isReleasingRain)
    }

    @Test
    fun `CE-07 overnight the full cloud drains to 66_67, 33_33, then 0 at 06 00 and stays at 0`() {
        prayFullDay()
        assertWater(66.67, tracker.waterAt(at(WED, "00:00")))
        assertWater(33.33, tracker.waterAt(at(WED, "03:00")))
        assertWater(0.0, tracker.waterAt(at(WED, "06:00")))
        assertWater(0.0, tracker.waterAt(at(WED, "07:00")))
    }

    @Test
    fun `CE-08 at the 03 00 day boundary the water does not jump but completion starts again at 0`() {
        prayFullDay()
        val before = at(WED, "02:59:59")
        val after = at(WED, "03:00:00")
        assertTrue(Math.abs(tracker.waterAt(before) - tracker.waterAt(after)) < TOLERANCE)
        assertEquals(TUE, tracker.prayerDayOf(before, LAGOS))
        assertEquals(WED, tracker.prayerDayOf(after, LAGOS))
        assertEquals(100, tracker.summaryNow(before, LAGOS).completionPercent)
        assertEquals(0, tracker.summaryNow(after, LAGOS).completionPercent)
    }

    @Test
    fun `example A fill events record level, empty time, prayer day and completion`() {
        val morning = tracker.pray(MORNING, at(TUE, "06:00")).fill!!
        assertEquals(at(WED, "06:00"), morning.emptyAt)
        assertEquals(TUE, morning.prayerDay)
        assertEquals(60, morning.dayCompletion)
        val evening = tracker.run {
            pray(AFTERNOON, at(TUE, "13:00"))
            pray(EVENING, at(TUE, "21:00")).fill!!
        }
        assertEquals(at(WED, "06:00"), evening.emptyAt)
        assertWater(100.0, evening.level)
    }

    private fun prayFullDay() {
        assertAwarded(tracker.pray(MORNING, at(TUE, "06:00")))
        assertAwarded(tracker.pray(AFTERNOON, at(TUE, "13:00")))
        assertAwarded(tracker.pray(EVENING, at(TUE, "21:00")))
    }
}
