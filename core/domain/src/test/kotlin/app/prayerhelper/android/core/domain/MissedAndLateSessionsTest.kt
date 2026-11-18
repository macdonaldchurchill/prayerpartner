package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — missed sessions and late completion (Examples B, C, D). */
class MissedAndLateSessionsTest {

    private val tracker = PrayerTracker()

    /** Example B: morning at 06:00, afternoon not prayed, evening at 21:00. */
    private fun exampleB() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(EVENING, at(TUE, "21:00"))
    }

    @Test
    fun `CE-09 example B gives completion 75 and water 75, 50, 25, 0`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        assertWater(43.75, tracker.waterAt(at(TUE, "12:30")))
        assertWater(42.5, tracker.waterAt(at(TUE, "13:00")))
        assertWater(22.5, tracker.waterAt(at(TUE, "21:00")))
        tracker.pray(EVENING, at(TUE, "21:00"))
        assertEquals(75, tracker.completionPercent(TUE))
        assertWater(75.0, tracker.waterAt(at(TUE, "21:00")))
        assertWater(50.0, tracker.waterAt(at(WED, "00:00")))
        assertWater(25.0, tracker.waterAt(at(WED, "03:00")))
        assertWater(0.0, tracker.waterAt(at(WED, "06:00")))
    }

    @Test
    fun `CE-10 at 02 59 the unprayed afternoon is still open, not missed`() {
        exampleB()
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, AFTERNOON, at(WED, "02:59"), LAGOS))
        assertWater(25.14, tracker.waterAt(at(WED, "02:59")))
    }

    @Test
    fun `CE-11 at 03 00 the unprayed afternoon becomes missed and Tuesday has one missed session`() {
        exampleB()
        val now = at(WED, "03:00")
        assertEquals(SessionStatus.MISSED, tracker.status(TUE, AFTERNOON, now, LAGOS))
        assertEquals(setOf(AFTERNOON), tracker.missedSessions(TUE, now, LAGOS))
        assertEquals(75, tracker.completionPercent(TUE))
    }

    @Test
    fun `CE-12 completing the afternoon late at 22 00 still earns 25 and fills the cloud to 100`() {
        exampleB()
        assertWater(66.67, tracker.waterAt(at(TUE, "22:00")))
        assertAwarded(tracker.pray(AFTERNOON, at(TUE, "22:00")))
        assertEquals(100, tracker.completionPercent(TUE))
        assertWater(100.0, tracker.waterAt(at(TUE, "22:00")))
        assertWater(50.0, tracker.waterAt(at(WED, "02:00")))
        assertWater(37.5, tracker.waterAt(at(WED, "03:00")))
        assertEquals(emptySet<SessionType>(), tracker.missedSessions(TUE, at(WED, "03:00"), LAGOS))
    }

    @Test
    fun `CE-13 example D - morning prayed late after the afternoon, evening missed`() {
        assertWater(0.0, tracker.waterAt(at(TUE, "06:00")))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        assertWater(25.0, tracker.waterAt(at(TUE, "13:00")))
        assertWater(23.53, tracker.waterAt(at(TUE, "14:00")))
        tracker.pray(MORNING, at(TUE, "14:00"))
        assertWater(85.0, tracker.waterAt(at(TUE, "14:00")))
        assertWater(42.5, tracker.waterAt(at(TUE, "22:00")))
        assertWater(15.94, tracker.waterAt(at(WED, "03:00")))
        assertEquals(85, tracker.completionPercent(TUE))
        assertEquals(setOf(EVENING), tracker.missedSessions(TUE, at(WED, "03:00"), LAGOS))
    }

    @Test
    fun `CE-14 a day with no prayer has three missed sessions and leaves earlier days unchanged`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        tracker.pray(EVENING, at(TUE, "21:00"))
        val now = at(THU, "03:00")
        assertEquals(SessionType.entries.toSet(), tracker.missedSessions(WED, now, LAGOS))
        assertEquals(0, tracker.completionPercent(WED))
        assertWater(0.0, tracker.waterAt(now))
        assertEquals(100, tracker.completionPercent(TUE))
        assertEquals(emptySet<SessionType>(), tracker.missedSessions(TUE, now, LAGOS))
    }

    @Test
    fun `CE-15 after the phone is off for two days nothing is awarded and both days show missed sessions`() {
        val journeyStart = TUE
        tracker.pray(MORNING, at(TUE, "06:00"))
        val completionsBefore = tracker.records.completions
        // Phone switched off after Tuesday morning; next opened on Thursday morning.
        val now = at(THU, "09:00")
        assertWater(0.0, tracker.waterAt(now))
        assertEquals(setOf(AFTERNOON, EVENING), tracker.missedSessions(TUE, now, LAGOS))
        assertEquals(SessionType.entries.toSet(), tracker.missedSessions(WED, now, LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(THU, MORNING, now, LAGOS))
        assertEquals(completionsBefore, tracker.records.completions)
        assertEquals(1, JourneyCalendar.dayNumber(journeyStart, TUE))
        assertEquals(3, JourneyCalendar.dayNumber(journeyStart, tracker.prayerDayOf(now, LAGOS))) // advanced by 2
        assertTrue(tracker.summaryNow(now, LAGOS).completedSessions.isEmpty())
    }
}
