package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import java.time.Duration
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Schedule and timer settings validation (rules R6–R8, R13, decisions P2, P3, D6). */
class PrayerScheduleTest {

    @Test
    fun `the prayer day starts at 03 00 by default with a 60-minute grace period`() {
        assertEquals(LocalTime.of(3, 0), PrayerSchedule().dayStart)
        assertEquals(Duration.ofMinutes(60), PrayerSchedule.GRACE_PERIOD)
    }

    @Test
    fun `sessions out of order are rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            PrayerSchedule(morningReminder = LocalTime.of(14, 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PrayerSchedule(eveningReminder = LocalTime.of(12, 0))
        }
    }

    @Test
    fun `an opening that would cross the start of the prayer day is rejected`() {
        // Afternoon reminder at 03:10 would open at 02:40, i.e. in the previous prayer day.
        assertThrows(IllegalArgumentException::class.java) {
            PrayerSchedule(
                morningReminder = LocalTime.of(3, 5),
                afternoonReminder = LocalTime.of(3, 10),
            )
        }
    }

    @Test
    fun `an evening reminder after midnight belongs to the end of the prayer day`() {
        val schedule = PrayerSchedule(eveningReminder = LocalTime.of(0, 30))
        assertEquals(LocalTime.of(0, 0), schedule.openingTime(EVENING))
        val tracker = PrayerTracker(PrayerRecords(ScheduleHistory.of(schedule)))
        assertEquals(at(WED, "00:00"), tracker.openingInstant(TUE, EVENING, LAGOS))
    }

    @Test
    fun `P3 stillness can be set from 1 to 30 minutes and defaults to 5, 2 and 2`() {
        val defaults = SessionTimerSettings()
        assertEquals(Duration.ofMinutes(5), defaults.stillnessFor(MORNING))
        assertEquals(Duration.ofMinutes(2), defaults.stillnessFor(AFTERNOON))
        assertEquals(Duration.ofMinutes(2), defaults.stillnessFor(EVENING))
        SessionTimerSettings(stillness = defaults.stillness + (MORNING to Duration.ofMinutes(1)))
        SessionTimerSettings(stillness = defaults.stillness + (MORNING to Duration.ofMinutes(30)))
        assertThrows(IllegalArgumentException::class.java) {
            SessionTimerSettings(stillness = defaults.stillness + (MORNING to Duration.ofSeconds(59)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SessionTimerSettings(stillness = defaults.stillness + (MORNING to Duration.ofMinutes(31)))
        }
    }

    @Test
    fun `D6 personal prayer timers default to 10, 3 and 4 minutes`() {
        val defaults = SessionTimerSettings()
        assertEquals(
            listOf(10L, 3L, 4L),
            SessionType.entries.map { defaults.personalPrayerFor(it).toMinutes() },
        )
    }

    @Test
    fun `schedule changes must be recorded in time order`() {
        val history = ScheduleHistory.of().changedAt(at(TUE, "10:00"), PrayerSchedule())
        assertThrows(IllegalArgumentException::class.java) {
            history.changedAt(at(TUE, "09:00"), PrayerSchedule())
        }
    }

    @Test
    fun `journey days count from Day 1`() {
        assertEquals(1, JourneyCalendar.dayNumber(TUE, TUE))
        assertEquals(100, JourneyCalendar.dayNumber(TUE, TUE.plusDays(99)))
    }
}
