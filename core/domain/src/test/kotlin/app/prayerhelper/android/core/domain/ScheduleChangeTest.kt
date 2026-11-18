package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — schedule changes (cloud rule 4, decision P2). */
class ScheduleChangeTest {

    private val tracker = PrayerTracker()

    @Test
    fun `CE-25 moving the afternoon opening from 12 30 to 14 00 at 10 00 takes effect today without moving the water`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        val waterBefore = tracker.waterAt(at(TUE, "10:00"))
        tracker.changeSchedule(at(TUE, "10:00"), PrayerSchedule().withReminder(AFTERNOON, LocalTime.of(14, 30)))
        assertEquals(waterBefore, tracker.waterAt(at(TUE, "10:00")), 0.0)
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, AFTERNOON, at(TUE, "12:30"), LAGOS))
        assertEquals(SessionStatus.UPCOMING, tracker.status(TUE, AFTERNOON, at(TUE, "13:30"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, AFTERNOON, at(TUE, "14:00"), LAGOS))
    }

    @Test
    fun `CE-26 moving the morning to 08 00 keeps the stored empty time, and the next fill uses 08 00`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        tracker.pray(EVENING, at(TUE, "21:00"))
        tracker.changeSchedule(at(TUE, "21:30"), PrayerSchedule().withReminder(MORNING, LocalTime.of(8, 0)))
        assertEquals(at(WED, "06:00"), tracker.lastFill()!!.emptyAt)
        assertWater(0.0, tracker.waterAt(at(WED, "06:00")))
        assertEquals(SessionStatus.UPCOMING, tracker.status(WED, MORNING, at(WED, "07:59"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(WED, MORNING, at(WED, "08:00"), LAGOS))
        val fill = tracker.pray(MORNING, at(WED, "08:00")).fill!!
        assertEquals(at(THU, "08:00"), fill.emptyAt)
    }

    @Test
    fun `CE-27 an evening that is already open stays open when its opening is moved later`() {
        tracker.changeSchedule(at(TUE, "21:00"), PrayerSchedule().withReminder(EVENING, LocalTime.of(22, 30)))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, EVENING, at(TUE, "21:00"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(TUE, EVENING, at(TUE, "21:30"), LAGOS))
        assertTrue(tracker.startSession(EVENING, at(TUE, "21:30"), LAGOS) is StartResult.Started)
        // Tomorrow the new time applies.
        assertEquals(SessionStatus.UPCOMING, tracker.status(WED, EVENING, at(WED, "21:00"), LAGOS))
        assertEquals(SessionStatus.OPEN, tracker.status(WED, EVENING, at(WED, "22:00"), LAGOS))
    }

    @Test
    fun `CE-28 schedule changes never alter completed sessions or completion`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        val completionsBefore = tracker.records.completions
        tracker.changeSchedule(
            at(TUE, "14:00"),
            PrayerSchedule(LocalTime.of(5, 0), LocalTime.of(15, 0), LocalTime.of(22, 0)),
        )
        assertEquals(85, tracker.completionPercent(TUE))
        assertEquals(completionsBefore, tracker.records.completions)
        assertEquals(SessionStatus.COMPLETED, tracker.status(TUE, MORNING, at(TUE, "14:00"), LAGOS))
        assertEquals(SessionStatus.COMPLETED, tracker.status(TUE, AFTERNOON, at(TUE, "14:00"), LAGOS))
    }

    @Test
    fun `CE-29 reminders follow the new local time and skip completed sessions`() {
        assertEquals(
            listOf(at(TUE, "06:00"), at(TUE, "13:00"), at(TUE, "21:00"), at(WED, "06:00"), at(WED, "13:00"), at(WED, "21:00")),
            tracker.upcomingReminders(at(TUE, "05:00"), LAGOS).map { it.at },
        )
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.changeSchedule(at(TUE, "07:00"), PrayerSchedule().withReminder(AFTERNOON, LocalTime.of(14, 0)))
        val reminders = tracker.upcomingReminders(at(TUE, "07:00"), LAGOS)
        assertEquals(at(TUE, "14:00"), reminders.first().at)
        assertEquals(AFTERNOON, reminders.first().type)
        assertTrue(reminders.none { it.prayerDay == TUE && it.type == MORNING })
        assertEquals(at(WED, "14:00"), reminders.single { it.prayerDay == WED && it.type == AFTERNOON }.at)
    }

    @Test
    fun `reminders are not planned for a session already in progress`() {
        tracker.prayPartly(AFTERNOON, stages = 2, now = at(TUE, "12:45"))
        assertTrue(tracker.upcomingReminders(at(TUE, "12:50"), LAGOS).none { it.prayerDay == TUE && it.type == AFTERNOON })
    }

    @Test
    fun `P2 changing the morning reminder moves the morning opening, and afternoon and evening open 30 minutes early`() {
        val schedule = PrayerSchedule().withReminder(MORNING, LocalTime.of(5, 15))
            .withReminder(AFTERNOON, LocalTime.of(14, 0))
            .withReminder(EVENING, LocalTime.of(22, 0))
        assertEquals(LocalTime.of(5, 15), schedule.openingTime(MORNING))
        assertEquals(LocalTime.of(13, 30), schedule.openingTime(AFTERNOON))
        assertEquals(LocalTime.of(21, 30), schedule.openingTime(EVENING))
    }
}
