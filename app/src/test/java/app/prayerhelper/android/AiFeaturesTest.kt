package app.prayerhelper.android

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.ai.AiSessionService
import app.prayerhelper.android.core.ai.AiClient
import app.prayerhelper.android.core.ai.AiResult
import app.prayerhelper.android.core.content.BibleDatabase
import app.prayerhelper.android.core.content.ContentLibrary
import app.prayerhelper.android.core.content.ContentSelector
import app.prayerhelper.android.core.content.SessionContentResolver
import app.prayerhelper.android.core.data.JournalRepository
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.TestimonyInput
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.notifications.ReminderScheduler
import app.prayerhelper.android.ui.session.AiPart
import app.prayerhelper.android.ui.session.SessionViewModel
import app.prayerhelper.android.ui.settings.AI_CONSENT_ALLOW_TAG
import app.prayerhelper.android.ui.settings.AI_UNAVAILABLE_TAG
import app.prayerhelper.android.ui.settings.AiCard
import app.prayerhelper.android.ui.settings.aiModeTag
import dagger.hilt.android.EntryPointAccessors
import java.io.File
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
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

private val AI_ZONE: ZoneId = ZoneId.of("Africa/Lagos")
private val AI_DAY: LocalDate = LocalDate.of(2026, 11, 17)

private class AiClock(var instant: Instant) : TimeSource {
    override fun now() = instant
    override fun zone() = AI_ZONE
}

/** Milestone 12: the optional AI features: off by default, consent, what is sent, labels and fallback. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class AiFeaturesTest {
    @get:Rule val composeRule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val clock = AiClock(PrayerCalendar.resolve(LocalDateTime.of(AI_DAY, LocalTime.parse("06:30")), AI_ZONE))
    private lateinit var folder: File
    private lateinit var scope: CoroutineScope
    private lateinit var database: PrayerHelperDatabase
    private lateinit var bible: BibleDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var days: PrayerDayRepository
    private lateinit var points: PrayerPointRepository
    private lateinit var journal: JournalRepository
    private lateinit var resolver: SessionContentResolver
    private val servers = mutableListOf<FakeAiServer>()

    @Before fun open() {
        folder = File(context.cacheDir, "ai-test-${System.nanoTime()}").apply { mkdirs() }
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        database = PrayerHelperDatabase.open(context, File(folder, "db").path)
        settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(folder, "s.preferences_pb") }))
        days = PrayerDayRepository(database, settings, clock)
        points = PrayerPointRepository(database, days, clock)
        journal = JournalRepository(database, clock)
        bible = BibleDatabase.open(context)
        resolver = SessionContentResolver(ContentSelector(ContentLibrary.load(context)), bible)
        runBlocking { points.create("Please heal my mother.", PrayerTheme.HEALING_AND_HEALTH) }
    }

    @After fun close() {
        servers.forEach { it.close() }
        bible.close(); database.close(); scope.cancel(); folder.deleteRecursively()
    }

    private fun candidateIds() = resolver.candidates(AI_DAY, PrayerTheme.HEALING_AND_HEALTH, SessionType.MORNING).map { it.id }

    private fun server(prayer: String = "Father, be near to my mother today. Give her comfort and peace.", scriptureId: String = candidateIds()[1], prompt: String = "What does this passage show you about God’s care?") =
        FakeAiServer(body = JSONObject().put("scriptureId", scriptureId).put("prayer", prayer).put("prompt", prompt).toString()).also { servers += it }

    private fun service(server: FakeAiServer?, cache: String = "cache.json") =
        AiSessionService(settings, resolver, server?.let { AiClient(it.url, 3_000, allowInsecureForTests = true) }, File(folder, cache), "test")

    private fun viewModel(service: AiSessionService) = SessionViewModel(
        SavedStateHandle(mapOf(SessionViewModel.ARG_TYPE to SessionType.MORNING.name)),
        days, points, journal, settings, resolver, ReminderScheduler(context, days, points, settings, clock), service,
    )

    // ---- Off by default ----

    @Test fun ai_is_off_by_default_and_nothing_is_sent() = runBlocking<Unit> {
        val server = server()
        assertEquals(AiMode.OFF, settings.current().aiMode)
        val result = service(server).fetch(AI_DAY, PrayerTheme.HEALING_AND_HEALTH, SessionType.MORNING, "Please heal my mother.")
        assertEquals(AiResult.Disabled, result)
        assertTrue(server.requests.isEmpty())
    }

    @Test fun a_build_without_ai_never_sends_even_if_the_setting_is_on() = runBlocking<Unit> {
        settings.setAiMode(AiMode.REQUEST_TEXT)
        assertEquals(AiResult.Disabled, service(null).fetch(AI_DAY, PrayerTheme.OTHER, SessionType.MORNING, "x"))
    }

    // ---- What is sent ----

    @Test fun theme_only_sends_the_theme_and_never_the_request() = runBlocking<Unit> {
        settings.setAiMode(AiMode.THEME_ONLY)
        val server = server()
        assertTrue(service(server).fetch(AI_DAY, PrayerTheme.HEALING_AND_HEALTH, SessionType.MORNING, "Please heal my mother.") is AiResult.Success)
        val sent = JSONObject(server.requests.single())
        assertFalse(sent.has("requestText"))
        assertEquals("HEALING_AND_HEALTH", sent.getString("theme"))
    }

    @Test fun request_text_mode_sends_the_request_but_never_the_journal_testimony_or_name() = runBlocking<Unit> {
        settings.setAiMode(AiMode.REQUEST_TEXT)
        val point = points.active()!!
        journal.add(point.id, "SECRET-JOURNAL-WORDS about my fears.")
        points.markAnswered(point.id, TestimonyInput("SECRET-PRAYED-FOR", "SECRET-TESTIMONY-WORDS", AI_DAY, "SECRET-REMEMBRANCE"))
        val active = (points.create("Please heal my mother.", PrayerTheme.HEALING_AND_HEALTH) as app.prayerhelper.android.core.data.PrayerPointResult.Success).prayerPoint
        app.prayerhelper.android.core.data.ProfileRepository(database, clock).setFirstName("SECRET-NAME")
        val server = server()
        service(server).fetch(AI_DAY, active.theme, SessionType.MORNING, active.text)
        val body = server.requests.single()
        assertEquals("Please heal my mother.", JSONObject(body).getString("requestText"))
        listOf("SECRET-JOURNAL", "SECRET-PRAYED", "SECRET-TESTIMONY", "SECRET-REMEMBRANCE", "SECRET-NAME").forEach {
            assertFalse("$it was sent", body.contains(it))
        }
    }

    @Test fun the_answer_is_remembered_so_reopening_a_session_asks_again_never() = runBlocking<Unit> {
        settings.setAiMode(AiMode.THEME_ONLY)
        val server = server()
        val service = service(server)
        assertTrue(service.fetch(AI_DAY, PrayerTheme.HEALING_AND_HEALTH, SessionType.MORNING, null) is AiResult.Success)
        server.close() // the network is gone
        assertTrue(service.fetch(AI_DAY, PrayerTheme.HEALING_AND_HEALTH, SessionType.MORNING, null) is AiResult.Success)
        assertEquals(1, server.requests.size)
    }

    // ---- In a session ----

    @Test fun ai_content_is_labelled_and_the_scripture_comes_from_the_bible_database() = runBlocking<Unit> {
        settings.setAiMode(AiMode.THEME_ONLY)
        val chosenId = candidateIds()[1]
        val vm = viewModel(service(server(scriptureId = chosenId)))
        vm.load()
        val curated = vm.state.value.content!!
        vm.loadAi()
        val state = vm.state.value
        assertEquals(setOf(AiPart.PRAYER, AiPart.SCRIPTURE, AiPart.QUESTION), state.aiParts)
        assertEquals("Father, be near to my mother today. Give her comfort and peace.", state.content!!.openingPrayer)
        val expected = resolver.passageById(chosenId, state.content!!.scripture.translation)!!.second
        assertEquals(expected, state.content!!.scripture) // text exactly as stored in the Bible database
        assertFalse(curated.scripture == state.content!!.scripture)
    }

    @Test fun ai_that_arrives_after_the_opening_prayer_only_changes_what_has_not_been_shown() = runBlocking<Unit> {
        settings.setAiMode(AiMode.THEME_ONLY)
        val vm = viewModel(service(server()))
        vm.load()
        val curatedPrayer = vm.state.value.content!!.openingPrayer
        vm.continueStage() // the opening prayer is done
        vm.loadAi()
        assertEquals(curatedPrayer, vm.state.value.content!!.openingPrayer) // never swapped under the reader
        assertEquals(setOf(AiPart.SCRIPTURE, AiPart.QUESTION), vm.state.value.aiParts)
    }

    @Test fun a_rejected_or_failed_answer_leaves_the_curated_session_untouched() = runBlocking<Unit> {
        settings.setAiMode(AiMode.THEME_ONLY)
        listOf(
            server(prayer = "As John 3:16 says, God loves you."),
            server(scriptureId = "p999"),
            FakeAiServer(status = 500, body = "x").also { servers += it },
        ).forEachIndexed { i, server ->
            val vm = viewModel(service(server, cache = "c$i.json"))
            vm.load()
            val before = vm.state.value.content
            vm.loadAi()
            assertEquals(before, vm.state.value.content)
            assertTrue(vm.state.value.aiParts.isEmpty())
            assertEquals(SessionStage.OPENING_PRAYER, vm.state.value.stage) // prayer carries on
        }
    }

    // ---- Consent ----

    private fun showCard(available: Boolean) = composeRule.setContent { PrayerHelperTheme { AiCard(aiAvailable = available) } }
    private val data get() = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)

    @Test fun a_build_without_ai_only_says_so() {
        showCard(false)
        composeRule.onNodeWithTag(AI_UNAVAILABLE_TAG).assertIsDisplayed()
        assertTrue(composeRule.onAllNodes(hasTestTag(aiModeTag(AiMode.THEME_ONLY))).fetchSemanticsNodes().isEmpty())
    }

    @Test fun turning_ai_on_needs_an_explicit_allow_and_cancel_leaves_it_off() {
        showCard(true)
        composeRule.onNodeWithTag(aiModeTag(AiMode.OFF)).assertIsDisplayed()
        composeRule.onNodeWithTag(aiModeTag(AiMode.REQUEST_TEXT)).performClick()
        composeRule.onNodeWithTag(AI_CONSENT_ALLOW_TAG).assertIsDisplayed() // the disclosure is shown first
        assertEquals(AiMode.OFF, runBlocking { data.settings().current().aiMode })
        composeRule.onNodeWithTag(AI_CONSENT_ALLOW_TAG).performClick()
        composeRule.waitUntil(10_000) { runBlocking { data.settings().current().aiMode == AiMode.REQUEST_TEXT } }
        composeRule.onNodeWithTag(aiModeTag(AiMode.OFF)).performClick() // turning it off needs no question
        composeRule.waitUntil(10_000) { runBlocking { data.settings().current().aiMode == AiMode.OFF } }
    }
}
