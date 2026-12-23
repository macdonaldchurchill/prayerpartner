package foundation.prayerpartner.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderClockTest {
    private val zone = ZoneId.of("Africa/Lagos")
    private val day = LocalDate.of(2026, 12, 23)
    private val plan = ReminderPlan(true, mapOf("morning" to LocalTime.of(7, 0), "afternoon" to LocalTime.of(13, 0), "night" to LocalTime.of(21, 0)))
    private val empty = ReminderDay(day)
    private fun at(h: Int, m: Int = 0, d: LocalDate = day): ZonedDateTime = d.atTime(h, m).atZone(zone)
    private fun ms(t: ZonedDateTime) = t.toInstant().toEpochMilli()

    @Test fun ringsLaterToday() = assertEquals(at(13), ReminderClock.next(plan, empty, "afternoon", at(9)))

    @Test fun settingUpAfterTheTimeWaitsForTomorrow() = assertEquals(at(7, 0, day.plusDays(1)), ReminderClock.next(plan, empty, "morning", at(10)))

    @Test fun prayingEarlySkipsToday() = assertEquals(at(21, 0, day.plusDays(1)), ReminderClock.next(plan, empty.copy(quiet = setOf("night")), "night", at(20)))

    @Test fun persistentRingsAgainUntilTheNextPrayerBegins() {
        val rung = empty.copy(rung = mapOf("morning" to 1), lastRing = mapOf("morning" to ms(at(7))))
        assertEquals(at(7, 30), ReminderClock.next(plan, rung, "morning", at(7, 1)))
        val late = empty.copy(rung = mapOf("morning" to 5), lastRing = mapOf("morning" to ms(at(12, 45))))
        assertEquals(at(7, 0, day.plusDays(1)), ReminderClock.next(plan, late, "morning", at(12, 46)))
    }

    @Test fun gentleRingsOnce() {
        val rung = empty.copy(rung = mapOf("morning" to 1), lastRing = mapOf("morning" to ms(at(7))))
        assertEquals(at(7, 0, day.plusDays(1)), ReminderClock.next(plan.copy(persistent = false), rung, "morning", at(7, 1)))
    }

    @Test fun stopsAfterEightRings() {
        val worn = empty.copy(rung = mapOf("night" to 8), lastRing = mapOf("night" to ms(at(22))))
        assertEquals(at(21, 0, day.plusDays(1)), ReminderClock.next(plan, worn, "night", at(22, 1)))
        assertFalse(ReminderClock.isDue(plan, worn, "night", at(22, 5)))
    }

    @Test fun snoozeWinsEvenWhenGentle() {
        val s = empty.copy(rung = mapOf("morning" to 1), lastRing = mapOf("morning" to ms(at(7))), snoozeUntil = mapOf("morning" to ms(at(7, 45))))
        assertEquals(at(7, 45), ReminderClock.next(plan.copy(persistent = false), s, "morning", at(7, 5)))
    }

    @Test fun yesterdayDoesNotSilenceToday() {
        val old = ReminderDay(day.minusDays(1), quiet = setOf("morning"))
        assertEquals(at(7), ReminderClock.next(plan, old, "morning", at(6)))
    }

    @Test fun aSwitchedOffPrayerNeverRings() {
        val two = plan.copy(times = plan.times - "afternoon")
        assertNull(ReminderClock.next(two, empty, "afternoon", at(9)))
        assertFalse(ReminderClock.isDue(two, empty, "afternoon", at(14)))
        assertNull(ReminderClock.next(plan.copy(active = false), empty, "morning", at(6)))
    }

    @Test fun afterARestartTheCurrentPrayerIsCaughtUp() {
        assertEquals("afternoon", ReminderClock.missed(plan, empty, at(15)))
        assertNull(ReminderClock.missed(plan, empty.copy(quiet = setOf("afternoon")), at(15)))
        assertNull(ReminderClock.missed(plan, empty, at(5)))
    }

    @Test fun clockChangesKeepTheWallTime() {
        val paris = ZoneId.of("Europe/Paris") // clocks go forward on 28 March 2027
        val next = ReminderClock.next(plan, ReminderDay(LocalDate.of(2027, 3, 27)), "morning", ZonedDateTime.of(2027, 3, 27, 10, 0, 0, 0, paris))!!
        assertEquals(LocalTime.of(7, 0), next.toLocalTime())
        assertEquals(LocalDate.of(2027, 3, 28), next.toLocalDate())
    }

    @Test fun savedStateComesBackTheSame() {
        val d = ReminderDay(day, setOf("night"), mapOf("morning" to 2), mapOf("morning" to 5L), mapOf("morning" to 9L))
        assertEquals(d, ReminderDay.parse(JSONObject(d.toJson().toString())))
        val p = ReminderPlan.parse(JSONObject("""{"active":true,"times":{"morning":"06:15","night":"bad"},"mode":"gentle","intervalMin":15,"sound":false}"""))
        assertEquals(mapOf("morning" to LocalTime.of(6, 15)), p.times)
        assertTrue(p.active && !p.persistent && !p.sound && p.vibrate)
    }
}
