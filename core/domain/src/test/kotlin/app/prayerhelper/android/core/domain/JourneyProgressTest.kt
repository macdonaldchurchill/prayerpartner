package app.prayerhelper.android.core.domain

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JourneyProgressTest {
    private val start = LocalDate.of(2026, 11, 1)
    private fun done(day: LocalDate, vararg types: SessionType) =
        types.map { CompletedSession(it, day, Instant.EPOCH, Instant.EPOCH) }

    @Test fun `day one is the day the journey began, and days count in prayer days`() {
        assertEquals(1, JourneyProgress.of(start, start, emptyList()).dayNumber)
        assertEquals(10, JourneyProgress.of(start, start.plusDays(9), emptyList()).dayNumber)
    }

    @Test fun `a new journey shows only the days since it began`() {
        val progress = JourneyProgress.of(start, start.plusDays(2), emptyList())
        assertEquals(listOf(start, start.plusDays(1), start.plusDays(2)), progress.calendar.map { it.day })
    }

    @Test fun `a long journey shows the last 30 days, oldest first`() {
        val today = start.plusDays(99)
        val progress = JourneyProgress.of(start, today, emptyList())
        assertEquals(30, progress.calendar.size)
        assertEquals(today.minusDays(29), progress.calendar.first().day)
        assertEquals(today, progress.calendar.last().day)
    }

    @Test fun `each day records which sessions were prayed`() {
        val completions = done(start, SessionType.MORNING, SessionType.EVENING) + done(start.plusDays(1), SessionType.AFTERNOON)
        val progress = JourneyProgress.of(start, start.plusDays(1), completions)
        assertEquals(setOf(SessionType.MORNING, SessionType.EVENING), progress.calendar[0].prayed)
        assertEquals(setOf(SessionType.AFTERNOON), progress.calendar[1].prayed)
    }

    @Test fun `sessions this week counts the last 7 prayer days only`() {
        val today = start.plusDays(20)
        val completions = done(today.minusDays(7), *SessionType.entries.toTypedArray()) + // too old
            done(today.minusDays(6), SessionType.MORNING) +
            done(today, SessionType.MORNING, SessionType.AFTERNOON)
        assertEquals(3, JourneyProgress.of(start, today, completions).sessionsThisWeek)
    }

    @Test fun `a missed day is simply empty, so there is no streak to lose`() {
        val completions = done(start, SessionType.MORNING) + done(start.plusDays(2), SessionType.MORNING)
        val progress = JourneyProgress.of(start, start.plusDays(2), completions)
        assertEquals(emptySet<SessionType>(), progress.calendar[1].prayed)
        assertEquals(2, progress.sessionsThisWeek)
    }

    @Test fun `milestones appear on days 7, 30, 60 and 100 and stay for three more days`() {
        fun at(dayNumber: Int) = JourneyProgress.of(start, start.plusDays(dayNumber - 1L), emptyList()).milestone
        assertNull(at(6))
        assertEquals(JourneyMilestone.WEEK, at(7))
        assertEquals(JourneyMilestone.WEEK, at(10))
        assertNull(at(11))
        assertEquals(JourneyMilestone.MONTH, at(30))
        assertEquals(JourneyMilestone.SIXTY, at(61))
        assertEquals(JourneyMilestone.HUNDRED, at(100))
        assertNull(at(104))
    }
}
