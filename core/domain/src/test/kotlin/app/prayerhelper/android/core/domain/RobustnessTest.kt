package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — robustness and invariants. */
class RobustnessTest {

    @Test
    fun `CE-36 after the app is closed and reopened the water equals the continuous value`() {
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        tracker.prayPartly(EVENING, stages = 3, now = at(TUE, "20:45"))
        // "Process killed": rebuild from the saved records only.
        val reopened = PrayerTracker(records = tracker.records.copy())
        listOf("13:00", "17:00", "20:45", "23:59").forEach { time ->
            assertEquals(tracker.waterAt(at(TUE, time)), reopened.waterAt(at(TUE, time)), 0.0)
            assertEquals(tracker.summary(TUE, at(TUE, time), LAGOS), reopened.summary(TUE, at(TUE, time), LAGOS))
        }
        assertEquals(SessionStage.PRAISE.ordinal + 1, reopened.progressFor(SessionKey(TUE, EVENING))!!.completedStages.size)
    }

    @Test
    fun `CE-37 a clock moved back before the last fill shows the last level and awards nothing`() {
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(TUE, "06:00"))
        val key = tracker.prayPartly(AFTERNOON, stages = 5, now = at(TUE, "13:00"))
        tracker.pray(EVENING, at(TUE, "21:00"))
        val clockBack = at(TUE, "20:00")
        // The afternoon was never finished, so the evening filled the cloud to 75.
        assertWater(75.0, tracker.lastFill()!!.level)
        assertWater(75.0, tracker.waterAt(clockBack))
        assertEquals(StartResult.Refused(StartRefusal.CLOCK_INCONSISTENT), tracker.startSession(MORNING, clockBack, LAGOS))
        assertEquals(
            StageResult.Rejected(StageRejection.CLOCK_INCONSISTENT),
            tracker.completeStage(key, SessionStage.THANKSGIVING, clockBack, LAGOS),
        )
        assertEquals(75, tracker.completionPercent(TUE))
        assertTrue(tracker.waterAt(clockBack) in 0.0..100.0)
    }

    @Test
    fun `CE-38 property test - 10,000 random sequences keep every invariant`() {
        val random = Random(20261118)
        val zones = listOf(LAGOS, LONDON, NEW_YORK, ZoneId.of("Asia/Kolkata"), ZoneId.of("Australia/Lord_Howe"))
        var awards = 0
        repeat(10_000) { sequence ->
            val tracker = PrayerTracker()
            var zone = zones.random(random)
            var now = at(TUE, "03:00").plusSeconds(random.nextLong(0, 400L * 24 * 3600))
            repeat(25) {
                now = now.plusSeconds(random.nextLong(0, 10L * 3600))
                when (random.nextInt(10)) {
                    0 -> zone = zones.random(random)
                    1 -> randomSchedule(random)?.let { tracker.changeSchedule(now, it) }
                    else -> {
                        val type = SessionType.entries.random(random)
                        val start = tracker.startSession(type, now, zone)
                        val progress = (start as? StartResult.Started)?.progress ?: (start as? StartResult.Resumed)?.progress
                        if (progress != null) {
                            val stagesToDo = random.nextInt(0, 7)
                            repeat(stagesToDo) {
                                val current = tracker.progressFor(progress.key) ?: return@repeat
                                val stage = current.currentStage ?: return@repeat
                                if (stage == SessionStage.STILLNESS) tracker.recordStillness(progress.key, Duration.ofMinutes(30))
                                val waterBefore = tracker.waterAt(now)
                                val result = tracker.completeStage(progress.key, stage, now, zone)
                                if (result is StageResult.SessionFinished && result.outcome == CompletionOutcome.AWARDED) {
                                    awards++
                                    assertTrue("never lower (sequence $sequence)", tracker.waterAt(now) >= waterBefore - 1e-9)
                                }
                            }
                        }
                    }
                }
                assertInvariants(tracker, now, zone, sequence)
            }
        }
        assertTrue("the random sequences should award many sessions, awarded $awards", awards > 10_000)
    }

    private fun assertInvariants(tracker: PrayerTracker, now: java.time.Instant, zone: ZoneId, sequence: Int) {
        listOf(0L, 3600L, 6 * 3600L, 30 * 3600L).forEach { offset ->
            val water = tracker.waterAt(now.plusSeconds(offset))
            assertTrue("water $water out of range (sequence $sequence)", water in 0.0..100.0)
        }
        val byKey = tracker.records.completions.groupBy { it.key }
        assertTrue("a session was awarded twice (sequence $sequence)", byKey.values.all { it.size == 1 })
        tracker.records.completions.map { it.prayerDay }.distinct().forEach { day ->
            assertTrue(tracker.completionPercent(day) in FillEvent.VALID_COMPLETIONS)
        }
        val today = tracker.prayerDayOf(now, zone)
        val summary = tracker.summary(today, now, zone)
        assertTrue(summary.completedSessions.intersect(summary.missedSessions).isEmpty())
    }

    private fun randomSchedule(random: Random): PrayerSchedule? = try {
        PrayerSchedule(
            morningReminder = LocalTime.of(random.nextInt(4, 10), random.nextInt(0, 60)),
            afternoonReminder = LocalTime.of(random.nextInt(11, 16), random.nextInt(0, 60)),
            eveningReminder = LocalTime.of(random.nextInt(18, 24), random.nextInt(0, 60)),
            dayStart = listOf(LocalTime.of(2, 0), LocalTime.of(3, 0), LocalTime.of(3, 30)).random(random),
        )
    } catch (_: IllegalArgumentException) {
        null
    }

    @Test
    fun `CE-39 today's completion, water, completed and missed sessions are separate values`() {
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(TUE, "06:00"))
        tracker.pray(EVENING, at(TUE, "21:00"))
        tracker.pray(AFTERNOON, at(TUE, "22:00")) // example C
        val summary = tracker.summary(TUE, at(WED, "02:00"), LAGOS)
        assertEquals(100, summary.completionPercent)
        assertWater(50.0, summary.waterPercent)
        assertEquals(SessionStatus.COMPLETED, summary.sessionStatuses[AFTERNOON])
        assertEquals(SessionType.entries.toSet(), summary.completedSessions)
        assertTrue(summary.missedSessions.isEmpty())
        val afterDayEnd = tracker.summary(TUE, at(WED, "03:00"), LAGOS)
        assertTrue(afterDayEnd.missedSessions.isEmpty())
        assertEquals(100, afterDayEnd.completionPercent)
        assertWater(37.5, afterDayEnd.waterPercent)
    }

    @Test
    fun `CE-40 display percentages round halves up`() {
        assertEquals(43, CloudEngine.displayPercent(42.5))
        assertEquals(67, CloudEngine.displayPercent(200.0 / 3.0))
        assertEquals(0, CloudEngine.displayPercent(0.4))
        assertEquals(100, CloudEngine.displayPercent(100.0))
        assertEquals(42, CloudEngine.displayPercent(42.49))
        assertEquals(43, CloudEngine.displayPercent(60.0 * 17.0 / 24.0))
    }

    @Test
    fun `visual states follow the plan thresholds`() {
        assertEquals(CloudVisualState.EMPTY, CloudEngine.visualState(0.0))
        assertEquals(CloudVisualState.EMPTY, CloudEngine.visualState(9.99))
        assertEquals(CloudVisualState.PARTIAL, CloudEngine.visualState(10.0))
        assertEquals(CloudVisualState.PARTIAL, CloudEngine.visualState(74.99))
        assertEquals(CloudVisualState.NEARLY_FULL, CloudEngine.visualState(75.0))
        assertEquals(CloudVisualState.NEARLY_FULL, CloudEngine.visualState(94.99))
        assertEquals(CloudVisualState.FULL, CloudEngine.visualState(95.0))
        assertEquals(CloudVisualState.FULL, CloudEngine.visualState(100.0))
    }

    @Test
    fun `rain falls only while a fully prayed day's water is released`() {
        val tracker = PrayerTracker()
        tracker.pray(MORNING, at(TUE, "06:00"))
        assertTrue(!tracker.summaryNow(at(TUE, "07:00"), LAGOS).isReleasingRain)
        tracker.pray(AFTERNOON, at(TUE, "13:00"))
        tracker.pray(EVENING, at(TUE, "21:00"))
        assertTrue(tracker.summaryNow(at(WED, "01:00"), LAGOS).isReleasingRain)
        assertTrue(!tracker.summaryNow(at(WED, "06:00"), LAGOS).isReleasingRain)
    }
}
