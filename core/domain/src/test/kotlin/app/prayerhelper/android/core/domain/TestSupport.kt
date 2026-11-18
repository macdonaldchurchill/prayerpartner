package app.prayerhelper.android.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

val LAGOS: ZoneId = ZoneId.of("Africa/Lagos")
val LONDON: ZoneId = ZoneId.of("Europe/London")
val NEW_YORK: ZoneId = ZoneId.of("America/New_York")

/** Tuesday 17 November 2026 and the following days, as used in the plan's examples. */
val TUE: LocalDate = LocalDate.of(2026, 11, 17)
val WED: LocalDate = TUE.plusDays(1)
val THU: LocalDate = TUE.plusDays(2)

/** A local date-time in [zone], e.g. at(TUE, "06:00"). */
fun at(date: LocalDate, time: String, zone: ZoneId = LAGOS): Instant =
    PrayerCalendar.resolve(LocalDateTime.of(date, java.time.LocalTime.parse(time)), zone)

const val TOLERANCE = 0.01

fun assertWater(expected: Double, actual: Double) {
    assertEquals("water level", expected, actual, TOLERANCE)
}

/**
 * Prays a whole session at [now]: starts it, completes all six stages in order
 * (running the stillness timer to its end) and returns the final result.
 */
fun PrayerTracker.pray(type: SessionType, now: Instant, zone: ZoneId = LAGOS): StageResult.SessionFinished {
    val progress = when (val start = startSession(type, now, zone)) {
        is StartResult.Started -> start.progress
        is StartResult.Resumed -> start.progress
        is StartResult.Refused -> throw AssertionError("Could not start $type at $now: ${start.reason}")
    }
    return finishStages(progress.key, now, zone)
}

/** Completes every remaining stage of an in-progress session. */
fun PrayerTracker.finishStages(key: SessionKey, now: Instant, zone: ZoneId = LAGOS): StageResult.SessionFinished {
    while (true) {
        val progress = progressFor(key) ?: error("No session in progress for $key")
        val stage = progress.currentStage ?: error("No stage left")
        if (stage == SessionStage.STILLNESS) recordStillness(key, timers.stillnessFor(key.type))
        when (val result = completeStage(key, stage, now, zone)) {
            is StageResult.Advanced -> Unit
            is StageResult.SessionFinished -> return result
            is StageResult.Rejected -> error("Stage $stage rejected: ${result.reason}")
        }
    }
}

/** Starts a session and completes the first [stages] stages only. */
fun PrayerTracker.prayPartly(type: SessionType, stages: Int, now: Instant, zone: ZoneId = LAGOS): SessionKey {
    val start = startSession(type, now, zone)
    assertTrue("expected the session to start: $start", start is StartResult.Started)
    val key = (start as StartResult.Started).progress.key
    repeat(stages) {
        val stage = progressFor(key)!!.currentStage!!
        if (stage == SessionStage.STILLNESS) recordStillness(key, timers.stillnessFor(type))
        assertTrue(completeStage(key, stage, now, zone) is StageResult.Advanced)
    }
    return key
}

fun assertAwarded(result: StageResult.SessionFinished) =
    assertEquals(CompletionOutcome.AWARDED, result.outcome)
