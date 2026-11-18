package app.prayerhelper.android.core.domain

import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import java.time.Duration
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plan section 3.4 — single award, partial sessions, stage order and the never-lower rule. */
class AwardRulesTest {

    private val tracker = PrayerTracker()

    @Test
    fun `CE-21 repeating the morning at 08 00 earns nothing and does not refill the cloud`() {
        tracker.pray(MORNING, at(TUE, "06:00"))
        val fillsBefore = tracker.records.fills
        val start = tracker.startSession(MORNING, at(TUE, "08:00"), LAGOS)
        assertTrue((start as StartResult.Started).progress.isRepeat)
        val repeat = tracker.finishStages(start.progress.key, at(TUE, "08:00"))
        assertEquals(CompletionOutcome.NOT_AWARDED_ALREADY_COMPLETED, repeat.outcome)
        assertEquals(60, tracker.completionPercent(TUE))
        assertEquals(fillsBefore, tracker.records.fills)
        assertWater(55.0, tracker.waterAt(at(TUE, "08:00")))
        assertEquals(1, tracker.records.completions.size)
    }

    @Test
    fun `CE-22 a session stopped after stage 5 earns nothing`() {
        tracker.prayPartly(MORNING, stages = 5, now = at(TUE, "06:10"))
        assertEquals(0, tracker.completionPercent(TUE))
        assertWater(0.0, tracker.waterAt(at(TUE, "07:00")))
        assertTrue(tracker.records.fills.isEmpty())
        assertEquals(SessionStatus.IN_PROGRESS, tracker.status(TUE, MORNING, at(TUE, "07:00"), LAGOS))
    }

    @Test
    fun `CE-23 resuming at 07 30 and completing thanksgiving earns 60 then`() {
        val key = tracker.prayPartly(MORNING, stages = 5, now = at(TUE, "06:10"))
        val result = tracker.completeStage(key, SessionStage.THANKSGIVING, at(TUE, "07:30"), LAGOS)
        assertTrue(result is StageResult.SessionFinished)
        assertAwarded(result as StageResult.SessionFinished)
        assertEquals(at(TUE, "07:30"), result.completed!!.completedAt)
        assertEquals(at(TUE, "06:10"), result.completed!!.startedAt)
        assertWater(60.0, tracker.waterAt(at(TUE, "07:30")))
    }

    @Test
    fun `CE-24 example F - completing a session never lowers the water`() {
        tracker.pray(SessionType.MORNING, at(TUE, "06:00"))
        tracker.pray(SessionType.AFTERNOON, at(TUE, "13:00"))
        tracker.pray(EVENING, at(WED, "02:30"))
        assertWater(100.0, tracker.waterAt(at(WED, "02:30")))
        assertEquals(at(WED, "06:00"), tracker.lastFill()!!.emptyAt)

        tracker.changeSchedule(at(WED, "02:45"), PrayerSchedule(morningReminder = LocalTime.of(3, 0)))
        assertWater(80.95, tracker.waterAt(at(WED, "03:10")))

        val fill = tracker.pray(MORNING, at(WED, "03:10")).fill!!
        assertEquals(60, fill.dayCompletion)
        assertWater(80.95, fill.level) // not 60
        assertEquals(at(THU, "03:00"), fill.emptyAt)
    }

    @Test
    fun `stages must be completed in order`() {
        val start = tracker.startSession(MORNING, at(TUE, "06:00"), LAGOS) as StartResult.Started
        val key = start.progress.key
        assertEquals(
            StageResult.Rejected(StageRejection.WRONG_ORDER),
            tracker.completeStage(key, SessionStage.SCRIPTURE, at(TUE, "06:00"), LAGOS),
        )
        assertEquals(
            StageResult.Rejected(StageRejection.WRONG_ORDER),
            tracker.completeStage(key, SessionStage.THANKSGIVING, at(TUE, "06:00"), LAGOS),
        )
        assertTrue(tracker.completeStage(key, SessionStage.OPENING_PRAYER, at(TUE, "06:00"), LAGOS) is StageResult.Advanced)
    }

    @Test
    fun `stages other than stillness have no waiting period`() {
        val key = (tracker.startSession(MORNING, at(TUE, "06:00"), LAGOS) as StartResult.Started).progress.key
        val now = at(TUE, "06:00")
        listOf(SessionStage.OPENING_PRAYER, SessionStage.SCRIPTURE, SessionStage.PRAISE).forEach {
            assertTrue(tracker.completeStage(key, it, now, LAGOS) is StageResult.Advanced)
        }
        tracker.recordStillness(key, Duration.ofMinutes(5))
        assertTrue(tracker.completeStage(key, SessionStage.STILLNESS, now, LAGOS) is StageResult.Advanced)
        // Personal prayer and thanksgiving complete immediately when the user is ready.
        assertTrue(tracker.completeStage(key, SessionStage.PERSONAL_PRAYER, now, LAGOS) is StageResult.Advanced)
        assertAwarded(tracker.completeStage(key, SessionStage.THANKSGIVING, now, LAGOS) as StageResult.SessionFinished)
    }

    @Test
    fun `the stillness timer must run to its end, with pauses allowed`() {
        val key = tracker.prayPartly(MORNING, stages = 3, now = at(TUE, "06:00"))
        tracker.recordStillness(key, Duration.ofMinutes(2)) // paused after 2 minutes
        assertEquals(
            StageResult.Rejected(StageRejection.STILLNESS_TIMER_NOT_FINISHED),
            tracker.completeStage(key, SessionStage.STILLNESS, at(TUE, "06:10"), LAGOS),
        )
        tracker.recordStillness(key, Duration.ofMinutes(5)) // resumed and finished
        assertTrue(tracker.completeStage(key, SessionStage.STILLNESS, at(TUE, "06:10"), LAGOS) is StageResult.Advanced)
    }

    @Test
    fun `a contribution is earned only when thanksgiving is completed`() {
        val key = tracker.prayPartly(MORNING, stages = 5, now = at(TUE, "06:00"))
        assertNull(tracker.lastFill())
        tracker.completeStage(key, SessionStage.THANKSGIVING, at(TUE, "06:20"), LAGOS)
        assertEquals(60, tracker.completionPercent(TUE))
    }

    @Test
    fun `stillness uses the user's adjusted length`() {
        val custom = PrayerTracker(
            timers = SessionTimerSettings(
                stillness = SessionTimerSettings.DEFAULT_STILLNESS + (MORNING to Duration.ofMinutes(12)),
            ),
        )
        val key = custom.prayPartly(MORNING, stages = 3, now = at(TUE, "06:00"))
        custom.recordStillness(key, Duration.ofMinutes(5))
        assertEquals(
            StageResult.Rejected(StageRejection.STILLNESS_TIMER_NOT_FINISHED),
            custom.completeStage(key, SessionStage.STILLNESS, at(TUE, "06:20"), LAGOS),
        )
    }
}
