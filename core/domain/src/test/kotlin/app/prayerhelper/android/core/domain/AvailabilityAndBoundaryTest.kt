package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — availability and the prayer-day boundary (rules R6, R7, R9, decision P1). */
class AvailabilityAndBoundaryTest {

    private val tracker = PrayerTracker()

    @Test
    fun `CE-16 morning is upcoming at 03 00 and 05 59 and opens at 06 00`() {
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, MORNING, at(TUE, "03:00"), LAGOS))
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, MORNING, at(TUE, "05:59"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, MORNING, at(TUE, "06:00"), LAGOS))
        assertEquals(
            StartResult.Refused(StartRefusal.NOT_YET_OPEN),
            tracker.startSession(MORNING, at(TUE, "05:59"), LAGOS),
        )
    }

    @Test
    fun `CE-17 afternoon opens at 12 30 and evening at 20 30`() {
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, AFTERNOON, at(TUE, "12:29"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, AFTERNOON, at(TUE, "12:30"), LAGOS))
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, EVENING, at(TUE, "20:29"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, EVENING, at(TUE, "20:30"), LAGOS))
    }

    @Test
    fun `default opening times are 06 00, 12 30 and 20 30 and reminders 06 00, 13 00 and 21 00`() {
        val schedule = PrayerSchedule()
        assertEquals(listOf("06:00", "12:30", "20:30"), SessionType.entries.map { schedule.openingTime(it).toString() })
        assertEquals(listOf("06:00", "13:00", "21:00"), SessionType.entries.map { schedule.reminderTime(it).toString() })
    }

    @Test
    fun `an open session stays available until the prayer day ends`() {
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, MORNING, at(WED, "02:59:59"), LAGOS))
        assertEquals(SessionStatus.MISSED, tracker.status(TUE, MORNING, at(WED, "03:00"), LAGOS))
    }

    @Test
    fun `CE-18 an evening prayed at 01 30 counts for Tuesday`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        val result = tracker.pray(EVENING, at(WED, "01:30"))
        assertAwarded(result)
        assertEquals(TUE, result.fill!!.prayerDay)
        assertEquals(100, tracker.completionPercent(TUE))
        assertEquals(at(WED, "06:00"), result.fill!!.emptyAt)
        assertWater(66.67, tracker.waterAt(at(WED, "03:00")))
        assertEquals(0, tracker.completionPercent(WED))
    }

    @Test
    fun `CE-19 Tuesday's evening cannot be started at 03 05 and is missed`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        val now = at(WED, "03:05")
        // At 03:05 "evening" means Wednesday's evening, which has not opened.
        assertEquals(StartResult.Refused(StartRefusal.NOT_YET_OPEN), tracker.startSession(EVENING, now, LAGOS))
        assertEquals(SessionStatus.MISSED, tracker.status(TUE, EVENING, now, LAGOS))
        assertEquals(85, tracker.completionPercent(TUE))
    }

    @Test
    fun `CE-20a a session started at 02 50 and completed at 03 20 is credited to the previous day`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        val key = tracker.prayPartly(EVENING, stages = 3, now = at(WED, "02:50"))
        assertEquals(TUE, key.prayerDay)
        assertEquals(SessionStatus.IN_PROGRESS, tracker.status(TUE, EVENING, at(WED, "03:10"), LAGOS))
        val result = tracker.finishStages(key, at(WED, "03:20"))
        assertAwarded(result)
        assertEquals(100, tracker.completionPercent(TUE))
        assertEquals(0, tracker.completionPercent(WED))
        assertEquals(SessionStatus.COMPLETED, tracker.status(TUE, EVENING, at(WED, "03:20"), LAGOS))
    }

    @Test
    fun `CE-20a completing exactly at 04 00 is still within the grace period`() {
        val key = tracker.prayPartly(EVENING, stages = 1, now = at(WED, "02:50"))
        assertAwarded(tracker.finishStages(key, at(WED, "04:00")))
        assertEquals(15, tracker.completionPercent(TUE))
    }

    @Test
    fun `CE-20b a session started at 02 50 but completed at 04 10 gets no credit for the previous day`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        val key = tracker.prayPartly(EVENING, stages = 2, now = at(WED, "02:50"))
        assertEquals(SessionStatus.MISSED, tracker.status(TUE, EVENING, at(WED, "04:01"), LAGOS))
        val result = tracker.finishStages(key, at(WED, "04:10"))
        assertEquals(CompletionOutcome.NOT_AWARDED_GRACE_EXPIRED, result.outcome)
        assertNull(result.fill)
        assertEquals(60, tracker.completionPercent(TUE))
        assertEquals(0, tracker.completionPercent(WED))
        assertEquals(SessionStatus.MISSED, tracker.status(TUE, EVENING, at(WED, "04:10"), LAGOS))
    }

    @Test
    fun `CE-20c a session started at or after 03 00 belongs to the new prayer day`() {
        assertEquals(WED, tracker.prayerDayOf(at(WED, "03:00"), LAGOS))
        // With the morning moved to 03:00, a morning started at 03:00 is Wednesday's.
        tracker.changeSchedule(at(TUE, "12:00"), PrayerSchedule(morningReminder = java.time.LocalTime.of(3, 0)))
        val start = tracker.startSession(MORNING, at(WED, "03:00"), LAGOS)
        assertTrue(start is StartResult.Started)
        assertEquals(WED, (start as StartResult.Started).progress.prayerDay)
    }

    @Test
    fun `an unfinished session can be resumed at the same stage`() {
        val key = tracker.prayPartly(MORNING, stages = 4, now = at(TUE, "06:10"))
        val resumed = tracker.startSession(MORNING, at(TUE, "07:00"), LAGOS)
        assertTrue(resumed is StartResult.Resumed)
        assertEquals(SessionStage.PERSONAL_PRAYER, (resumed as StartResult.Resumed).progress.currentStage)
        assertEquals(listOf(key), tracker.resumableSessions(at(TUE, "07:00"), LAGOS).map { it.key })
    }

    @Test
    fun `expired unfinished sessions are pruned after the grace period`() {
        tracker.prayPartly(EVENING, stages = 2, now = at(WED, "02:50"))
        tracker.pruneExpiredSessions(at(WED, "03:30"), LAGOS)
        assertEquals(1, tracker.records.inProgress.size)
        tracker.pruneExpiredSessions(at(WED, "04:01"), LAGOS)
        assertTrue(tracker.records.inProgress.isEmpty())
    }
}
