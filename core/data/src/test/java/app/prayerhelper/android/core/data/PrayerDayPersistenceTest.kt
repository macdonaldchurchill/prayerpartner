package app.prayerhelper.android.core.data

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.domain.CompletionOutcome
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType.AFTERNOON
import app.prayerhelper.android.core.domain.SessionType.EVENING
import app.prayerhelper.android.core.domain.SessionType.MORNING
import app.prayerhelper.android.core.domain.StageRejection
import app.prayerhelper.android.core.domain.StageResult
import app.prayerhelper.android.core.domain.StartRefusal
import app.prayerhelper.android.core.domain.StartResult
import java.time.Duration
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** Prayer-day records are saved, survive restarts, and stay consistent. */
@RunWith(AndroidJUnit4::class)
class PrayerDayPersistenceTest {

    @get:Rule val folder = TemporaryFolder()
    private val time = TestTimeSource(at(TUE, "05:00"))
    private lateinit var app: StoredApp

    @Before fun setUp() = runBlocking<Unit> {
        app = StoredApp(folder.newFolder(), time)
        app.prayerPoints.create("Lord, I am trusting You for a new job.", PrayerTheme.PROVISION_AND_WORK)
    }

    @After fun tearDown() = app.close()

    private fun assertWater(expected: Double, actual: Double) = assertEquals(expected, actual, 0.01)

    @Test
    fun `a full day of prayer survives an app restart with the same completion and water`() = runBlocking<Unit> {
        time.set(TUE, "06:00"); app.pray(MORNING)
        time.set(TUE, "13:00"); app.pray(AFTERNOON)
        time.set(TUE, "21:00"); app.pray(EVENING)

        app.restart()

        time.set(WED, "00:00")
        val summary = app.prayerDays.summary(TUE)
        assertEquals(100, summary.completionPercent)
        assertWater(66.67, summary.waterPercent)
        assertEquals(setOf(MORNING, AFTERNOON, EVENING), summary.completedSessions)
        time.set(WED, "03:00"); assertWater(33.33, app.prayerDays.waterNow())
        time.set(WED, "06:00"); assertWater(0.0, app.prayerDays.waterNow())
    }

    @Test
    fun `an unfinished session survives a restart and resumes at the same stage`() = runBlocking<Unit> {
        time.set(TUE, "06:10")
        val key = app.prayPartly(MORNING, stages = 3)
        app.prayerDays.recordStillness(key, Duration.ofMinutes(2)) // stillness paused at 2 of 5 minutes

        app.restart()

        time.set(TUE, "07:00")
        val resumed = app.prayerDays.startSession(MORNING)
        assertTrue(resumed is StartResult.Resumed)
        val progress = (resumed as StartResult.Resumed).progress
        assertEquals(SessionStage.STILLNESS, progress.currentStage)
        assertEquals(Duration.ofMinutes(2), progress.stillnessElapsed)
        assertEquals(0, app.prayerDays.summaryNow().completionPercent)
        val finished = app.finish(key)
        assertEquals(CompletionOutcome.AWARDED, finished.outcome)
        assertEquals(60, app.prayerDays.summaryNow().completionPercent)
    }

    @Test
    fun `completing a session saves the completion and the fill and clears the progress together`() = runBlocking<Unit> {
        time.set(TUE, "06:00")
        app.pray(MORNING)
        val stored = app.prayerDays.records()
        assertEquals(1, stored.completions.size)
        assertEquals(1, stored.fills.size)
        assertTrue(stored.inProgress.isEmpty())
        assertEquals(at(WED, "06:00"), stored.fills.single().emptyAt)
    }

    @Test
    fun `if saving a completion fails part-way, nothing from that step is kept`() = runBlocking<Unit> {
        time.set(TUE, "06:10")
        val key = app.prayPartly(MORNING, stages = 5)
        val before = app.prayerDays.records()
        // Make the database refuse the completion row. The fill is written first in
        // the same transaction, so it must be rolled back with it.
        val sql = app.database.openHelper.writableDatabase
        sql.execSQL("CREATE TRIGGER simulated_failure BEFORE INSERT ON completed_session BEGIN SELECT RAISE(ABORT, 'simulated failure'); END")

        val failure = runCatching { app.prayerDays.completeStage(key, SessionStage.THANKSGIVING) }.exceptionOrNull()
        assertTrue("the save should fail: $failure", failure is SQLiteConstraintException)
        assertEquals("no partial fill, completion or progress change is kept", before, app.prayerDays.records())

        sql.execSQL("DROP TRIGGER simulated_failure")
        val retry = app.prayerDays.completeStage(key, SessionStage.THANKSGIVING)
        assertEquals(CompletionOutcome.AWARDED, (retry as StageResult.SessionFinished).outcome)
        assertEquals(60, app.prayerDays.summaryNow().completionPercent)
    }

    @Test
    fun `a repeated session is never credited twice, even across restarts`() = runBlocking<Unit> {
        time.set(TUE, "06:00"); app.pray(MORNING)
        app.restart()
        time.set(TUE, "08:00")
        val repeat = app.pray(MORNING)
        assertEquals(CompletionOutcome.NOT_AWARDED_ALREADY_COMPLETED, repeat.outcome)
        assertEquals(1, app.prayerDays.records().completions.size)
        assertEquals(1, app.prayerDays.records().fills.size)
    }

    @Test
    fun `date changes - ended days are recorded as missed exactly once`() = runBlocking<Unit> {
        time.set(TUE, "06:00"); app.pray(MORNING)
        time.set(TUE, "21:00"); app.pray(EVENING)

        time.set(WED, "03:30") // inside the 04:00 grace period: Tuesday not closed yet
        assertTrue(app.prayerDays.closeEndedDays().isEmpty())
        assertTrue(app.prayerDays.recordedMissedSessions(TUE).isEmpty())

        time.set(THU, "09:00") // two days later
        assertEquals(listOf(TUE, WED), app.prayerDays.closeEndedDays())
        assertEquals(setOf(AFTERNOON), app.prayerDays.recordedMissedSessions(TUE))
        assertEquals(setOf(MORNING, AFTERNOON, EVENING), app.prayerDays.recordedMissedSessions(WED))

        app.restart()
        assertTrue("closing again records nothing new", app.prayerDays.closeEndedDays().isEmpty())
        assertEquals(setOf(AFTERNOON), app.prayerDays.recordedMissedSessions(TUE))
        assertEquals(3, app.prayerDays.journeyDayNumber())
        assertEquals(75, app.prayerDays.summary(TUE).completionPercent) // history unchanged
    }

    @Test
    fun `a session finished inside the grace period counts and is not recorded as missed`() = runBlocking<Unit> {
        time.set(WED, "02:50")
        val key = app.prayPartly(EVENING, stages = 2)
        app.restart()
        time.set(WED, "03:20")
        assertEquals(CompletionOutcome.AWARDED, app.finish(key).outcome)
        time.set(WED, "09:00")
        app.prayerDays.closeEndedDays()
        assertEquals(setOf(MORNING, AFTERNOON), app.prayerDays.recordedMissedSessions(TUE))
        assertEquals(15, app.prayerDays.summary(TUE).completionPercent)
    }

    @Test
    fun `an abandoned session is cleared after its grace period and recorded as missed`() = runBlocking<Unit> {
        time.set(WED, "02:50")
        app.prayPartly(EVENING, stages = 2)
        time.set(WED, "04:30")
        app.prayerDays.closeEndedDays()
        assertTrue(app.prayerDays.records().inProgress.isEmpty())
        assertTrue(EVENING in app.prayerDays.recordedMissedSessions(TUE))
    }

    @Test
    fun `time zone changes - saved water does not jump and new local times apply after a restart`() = runBlocking<Unit> {
        time.set(TUE, "06:00", LAGOS); app.pray(MORNING)
        time.set(TUE, "13:00", LAGOS); app.pray(AFTERNOON)
        time.instant = java.time.Instant.parse("2026-11-17T18:00:00Z")
        assertWater(55.0, app.prayerDays.waterNow())
        time.currentZone = LONDON // landed in London
        app.restart()
        assertWater(55.0, app.prayerDays.waterNow())
        time.set(TUE, "20:29", LONDON)
        assertEquals(SessionStatus.UPCOMING, app.prayerDays.summaryNow().sessionStatuses[EVENING])
        time.set(TUE, "21:00", LONDON)
        val fill = app.pray(EVENING).fill!!
        assertEquals(at(WED, "06:00", LONDON), fill.emptyAt)
        assertEquals(100, app.prayerDays.summary(TUE).completionPercent)
    }

    @Test
    fun `schedule changes are saved with their history and copied to settings`() = runBlocking<Unit> {
        time.set(TUE, "10:00")
        val newSchedule = PrayerSchedule().withReminder(AFTERNOON, LocalTime.of(14, 30))
        app.prayerDays.changeSchedule(newSchedule)
        app.restart()
        assertEquals(newSchedule, app.prayerDays.currentSchedule())
        assertEquals(2, app.prayerDays.records().scheduleHistory.versions.size)
        assertEquals(newSchedule, app.settings.current().scheduleBackupCopy)
        time.set(TUE, "13:59")
        assertEquals(SessionStatus.UPCOMING, app.prayerDays.summaryNow().sessionStatuses[AFTERNOON])
        time.set(TUE, "14:00")
        assertEquals(SessionStatus.OPEN, app.prayerDays.summaryNow().sessionStatuses[AFTERNOON])
    }

    @Test
    fun `if prayer data was not restored, the schedule comes back from the settings copy`() = runBlocking<Unit> {
        val customised = PrayerSchedule(morningReminder = LocalTime.of(5, 30))
        app.settings.setScheduleBackupCopy(customised)
        // Fresh database, settings kept (a backup that left prayer data out).
        app.close()
        app.database.close()
        folder.root.walkTopDown().filter { it.name.startsWith("prayerhelper.db") }.forEach { it.delete() }
        app.restart()
        assertEquals(customised, app.prayerDays.currentSchedule())
    }

    @Test
    fun `a clock moved backwards saves nothing`() = runBlocking<Unit> {
        time.set(TUE, "21:00"); app.pray(EVENING)
        val before = app.prayerDays.records()
        time.set(TUE, "20:00")
        assertEquals(StartResult.Refused(StartRefusal.CLOCK_INCONSISTENT), app.prayerDays.startSession(MORNING))
        assertEquals(before, app.prayerDays.records())
    }

    @Test
    fun `stage order and the stillness timer are enforced through the repository`() = runBlocking<Unit> {
        time.set(TUE, "06:00")
        val key = app.prayPartly(MORNING, stages = 3)
        assertEquals(
            StageResult.Rejected(StageRejection.STILLNESS_TIMER_NOT_FINISHED),
            app.prayerDays.completeStage(key, SessionStage.STILLNESS),
        )
        assertEquals(
            StageResult.Rejected(StageRejection.WRONG_ORDER),
            app.prayerDays.completeStage(key, SessionStage.THANKSGIVING),
        )
    }

    @Test
    fun `completed sessions are linked to the active prayer point`() = runBlocking<Unit> {
        time.set(TUE, "06:00"); app.pray(MORNING)
        val activeId = app.prayerPoints.active()!!.id
        assertEquals(1, app.database.prayerRecordsDao().completedCount(activeId))
    }
}
