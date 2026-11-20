package app.prayerhelper.android

import android.content.Context
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.ai.AiSessionService
import app.prayerhelper.android.notifications.ReminderScheduler
import app.prayerhelper.android.core.content.BibleDatabase
import app.prayerhelper.android.core.content.ContentLibrary
import app.prayerhelper.android.core.content.ContentSelector
import app.prayerhelper.android.core.content.SessionContentResolver
import app.prayerhelper.android.core.data.JournalRepository
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.domain.CompletionOutcome
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.core.domain.StageRejection
import app.prayerhelper.android.core.domain.StartRefusal
import app.prayerhelper.android.ui.session.SESSION_CONTINUE_TAG
import app.prayerhelper.android.ui.session.SessionScreen
import app.prayerhelper.android.ui.session.SessionState
import app.prayerhelper.android.ui.session.SessionViewModel
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private val LAGOS: ZoneId = ZoneId.of("Africa/Lagos")
private val DAY: LocalDate = LocalDate.of(2026, 11, 17)

private class TestClock(var instant: Instant) : TimeSource {
    override fun now() = instant
    override fun zone() = LAGOS
    fun set(time: String) { instant = PrayerCalendar.resolve(LocalDateTime.of(DAY, LocalTime.parse(time)), LAGOS) }
}

/** Milestone 6: the guided session in the real app code (CE-21 to CE-23) with real stored data. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SessionFlowTest {
    @get:Rule val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val clock = TestClock(PrayerCalendar.resolve(LocalDateTime.of(DAY, LocalTime.parse("06:00")), LAGOS))
    private lateinit var folder: File
    private lateinit var scope: CoroutineScope
    private lateinit var database: PrayerHelperDatabase
    private lateinit var bible: BibleDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var days: PrayerDayRepository
    private lateinit var points: PrayerPointRepository
    private lateinit var journal: JournalRepository
    private lateinit var resolver: SessionContentResolver

    @Before fun open() {
        folder = File(context.cacheDir, "session-test-${System.nanoTime()}").apply { mkdirs() }
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        database = PrayerHelperDatabase.open(context, File(folder, "db").path)
        settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(folder, "s.preferences_pb") }))
        days = PrayerDayRepository(database, settings, clock)
        points = PrayerPointRepository(database, days, clock)
        journal = JournalRepository(database, clock)
        bible = BibleDatabase.open(context)
        resolver = SessionContentResolver(ContentSelector(ContentLibrary.load(context)), bible)
        runBlocking {
            settings.setTranslation(BibleTranslation.BSB)
            points.create("Please guide our family.", PrayerTheme.FAMILY_AND_RELATIONSHIPS)
        }
    }

    @After fun close() {
        bible.close(); database.close(); scope.cancel(); folder.deleteRecursively()
    }

    private fun viewModel(type: SessionType = SessionType.MORNING) =
        SessionViewModel(SavedStateHandle(mapOf(SessionViewModel.ARG_TYPE to type.name)), days, points, journal, settings, resolver, ReminderScheduler(context, days, points, settings, clock), AiSessionService(settings, resolver, null, File(folder, "ai.json"), "test"))

    private suspend fun SessionViewModel.until(stage: SessionStage) {
        while (state.value.stage != stage) step()
    }

    /** Completes the current stage the way a person would (running the stillness timer in full). */
    private suspend fun SessionViewModel.step() {
        val s = state.value
        if (s.stage == SessionStage.STILLNESS) {
            toggleTimer()
            tick(s.stillnessRequired)
        }
        continueStage()
    }

    private suspend fun SessionViewModel.finish() {
        while (state.value.result == null) step()
    }

    @Test fun a_full_morning_session_earns_60_percent_and_fills_the_cloud() = runBlocking {
        val vm = viewModel(); vm.load()
        val s = vm.state.value
        assertEquals(SessionStage.OPENING_PRAYER, s.stage)
        assertNotNull(s.content)
        assertEquals("Please guide our family.", s.requestText)
        assertEquals(Duration.ofMinutes(5), s.stillnessRequired)

        vm.until(SessionStage.PERSONAL_PRAYER)
        vm.setReflection("Peace in our home.")
        vm.finish()

        val result = vm.state.value.result!!
        assertEquals(CompletionOutcome.AWARDED, result.outcome)
        assertEquals(60, result.earnedPercent)
        assertEquals(60, days.summaryNow().completionPercent)
        assertEquals(60.0, days.waterNow(), 0.01)
        // The optional reflection was saved privately, linked to the session.
        val entry = journal.entries(points.active()!!.id).single()
        assertEquals("Peace in our home.", entry.text)
        assertEquals(SessionType.MORNING, entry.session!!.type)
    }

    @Test fun stages_come_in_order_and_each_needs_a_user_action() = runBlocking {
        val vm = viewModel(); vm.load()
        val seen = mutableListOf<SessionStage?>()
        while (vm.state.value.result == null) { seen += vm.state.value.stage; vm.step() }
        assertEquals(SessionStage.entries.toList(), seen)
    }

    @Test fun stillness_cannot_be_skipped_but_can_be_paused_and_resumed() = runBlocking {
        val vm = viewModel(); vm.load(); vm.until(SessionStage.STILLNESS)
        vm.continueStage()
        assertEquals(StageRejection.STILLNESS_TIMER_NOT_FINISHED, vm.state.value.rejection)
        assertEquals(SessionStage.STILLNESS, vm.state.value.stage)

        vm.tick(Duration.ofMinutes(1)) // not started: time does not count
        assertEquals(Duration.ZERO, vm.state.value.stillnessElapsed)
        vm.toggleTimer(); vm.tick(Duration.ofMinutes(2)); vm.toggleTimer() // pause
        vm.tick(Duration.ofMinutes(1))
        assertEquals(Duration.ofMinutes(2), vm.state.value.stillnessElapsed)
        vm.toggleTimer(); vm.tick(Duration.ofMinutes(10)) // runs to the end and stops
        assertTrue(vm.state.value.stillnessFinished)
        assertFalse(vm.state.value.stillnessRunning)
        vm.continueStage()
        assertEquals(SessionStage.PERSONAL_PRAYER, vm.state.value.stage)
    }

    @Test fun ce22_a_session_stopped_after_stage_5_earns_nothing() = runBlocking {
        val vm = viewModel(); vm.load(); vm.until(SessionStage.THANKSGIVING)
        vm.pauseAndSave()
        assertEquals(0, days.summaryNow().completionPercent)
        assertEquals(0.0, days.waterNow(), 0.01)
    }

    @Test fun ce23_after_the_app_is_killed_the_session_resumes_and_earns_when_thanksgiving_is_completed() = runBlocking {
        val first = viewModel(); first.load(); first.until(SessionStage.STILLNESS)
        first.toggleTimer(); first.tick(Duration.ofMinutes(2)); first.pauseAndSave()
        // A brand-new view model, as after the app process was killed: it picks up where the first stopped.
        val resumed = viewModel(); resumed.load()
        assertEquals(SessionStage.STILLNESS, resumed.state.value.stage)
        assertEquals(Duration.ofMinutes(2), resumed.state.value.stillnessElapsed)
        resumed.until(SessionStage.THANKSGIVING)

        clock.set("07:30")
        val again = viewModel(); again.load()
        assertEquals(SessionStage.THANKSGIVING, again.state.value.stage)
        again.continueStage()
        assertEquals(60, again.state.value.result!!.earnedPercent)
        assertEquals(60.0, days.waterNow(), 0.01)
    }

    @Test fun ce21_repeating_a_completed_session_adds_nothing() = runBlocking {
        val first = viewModel(); first.load(); first.finish()
        assertEquals(60, days.summaryNow().completionPercent)
        clock.set("08:00")
        val waterBefore = days.waterNow()

        val repeat = viewModel(); repeat.load()
        assertTrue(repeat.state.value.isRepeat)
        repeat.finish()
        assertEquals(CompletionOutcome.NOT_AWARDED_ALREADY_COMPLETED, repeat.state.value.result!!.outcome)
        assertEquals(60, days.summaryNow().completionPercent)
        assertEquals(waterBefore, days.waterNow(), 0.0001)
    }

    @Test fun a_session_that_has_not_opened_yet_cannot_start() = runBlocking {
        clock.set("06:30")
        val vm = viewModel(SessionType.EVENING); vm.load()
        assertEquals(StartRefusal.NOT_YET_OPEN, vm.state.value.refused)
        assertNull(vm.state.value.stage)
    }

    @Test fun the_praise_and_thanksgiving_stages_show_database_text() = runBlocking {
        val vm = viewModel(); vm.load()
        val content = vm.state.value.content!!
        assertTrue(content.scripture.verses.isNotEmpty())
        assertTrue(content.thanksgiving.verses.isNotEmpty())
        assertEquals(app.prayerhelper.android.core.content.ScriptureTranslation.BSB, content.scripture.translation)
    }

    @Test fun the_continue_button_stays_disabled_until_the_stillness_timer_finishes() {
        val content = runBlocking { val vm = viewModel(); vm.load(); vm.state.value.content!! }
        fun render(finished: Boolean) = composeRule.setContent {
            PrayerHelperTheme {
                SessionScreen(
                    state = SessionState(
                        type = SessionType.MORNING, loading = false, content = content, stage = SessionStage.STILLNESS,
                        stillnessRequired = Duration.ofMinutes(5),
                        stillnessElapsed = if (finished) Duration.ofMinutes(5) else Duration.ofMinutes(1),
                    ),
                    onReflection = {}, onToggleTimer = {}, onContinue = {}, onLeave = {}, onDone = {},
                )
            }
        }
        render(finished = false)
        composeRule.onNodeWithTag(SESSION_CONTINUE_TAG).assertIsNotEnabled()
    }

    @Test fun the_continue_button_is_enabled_once_stillness_is_complete() {
        val content = runBlocking { val vm = viewModel(); vm.load(); vm.state.value.content!! }
        composeRule.setContent {
            PrayerHelperTheme {
                SessionScreen(
                    state = SessionState(
                        type = SessionType.MORNING, loading = false, content = content, stage = SessionStage.STILLNESS,
                        stillnessRequired = Duration.ofMinutes(5), stillnessElapsed = Duration.ofMinutes(5),
                    ),
                    onReflection = {}, onToggleTimer = {}, onContinue = {}, onLeave = {}, onDone = {},
                )
            }
        }
        composeRule.onNodeWithTag(SESSION_CONTINUE_TAG).assertIsEnabled()
    }
}
