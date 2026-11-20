package app.prayerhelper.android.core.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.content.ContentSelector
import app.prayerhelper.android.core.content.ContentTestSupport
import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Milestone 12: what can be sent to the AI, what is accepted back, and the client's safety. */
@RunWith(AndroidJUnit4::class)
class AiTest {
    private val candidates = listOf(AiCandidate("p001", "MAT 6:25-34"), AiCandidate("p002", "PHP 4:10-19"))

    private fun request(mode: AiMode, text: String? = "Please heal my mother.") =
        AiRequest.forMode(mode, "install-1", PrayerTheme.HEALING_AND_HEALTH, SessionType.MORNING, text, candidates, "1.0")

    private fun good(prayer: String = "Father, thank You for this morning. Be near to those I love.", prompt: String = "What does this passage show you about God's care?") =
        JSONObject().put("scriptureId", "p002").put("prayer", prayer).put("prompt", prompt).toString()

    // ---- What may be sent ----

    @Test fun nothing_is_built_when_ai_is_off() {
        assertNull(request(AiMode.OFF))
        assertNull(AiRequest.forMode(AiMode.THEME_ONLY, "i", PrayerTheme.OTHER, SessionType.MORNING, null, emptyList(), "1"))
    }

    @Test fun theme_only_never_includes_the_request_text() {
        val json = JSONObject(request(AiMode.THEME_ONLY)!!.toJson())
        assertTrue(!json.has("requestText"))
        assertTrue(!json.toString().contains("heal my mother"))
        assertEquals("HEALING_AND_HEALTH", json.getString("theme"))
    }

    @Test fun the_request_text_is_included_only_in_request_text_mode() {
        val json = JSONObject(request(AiMode.REQUEST_TEXT)!!.toJson())
        assertEquals("Please heal my mother.", json.getString("requestText"))
        assertTrue(!JSONObject(request(AiMode.REQUEST_TEXT, "   ")!!.toJson()).has("requestText")) // blank is not sent
    }

    @Test fun a_request_holds_only_the_agreed_fields_and_no_scripture_text() {
        val json = JSONObject(request(AiMode.REQUEST_TEXT)!!.toJson())
        assertEquals(setOf("v", "installId", "theme", "session", "appVersion", "requestText", "candidates"), json.keys().asSequence().toSet())
        val first = json.getJSONArray("candidates").getJSONObject(0)
        assertEquals(setOf("id", "ref"), first.keys().asSequence().toSet())
    }

    // ---- What is accepted back ----

    @Test fun a_good_answer_is_accepted() {
        val check = AiOutputFilter.check(good(), candidates)
        assertTrue(check is AiOutputFilter.Check.Passed)
        assertEquals("p002", (check as AiOutputFilter.Check.Passed).content.scriptureId)
    }

    @Test fun scripture_must_be_on_the_approved_list() {
        val unknown = JSONObject(good()).put("scriptureId", "p999").toString()
        assertTrue(AiOutputFilter.check(unknown, candidates) is AiOutputFilter.Check.Failed)
        val freeText = JSONObject(good()).put("scriptureId", "For God so loved the world").toString()
        assertTrue(AiOutputFilter.check(freeText, candidates) is AiOutputFilter.Check.Failed)
    }

    @Test fun answers_containing_verses_references_quotations_links_markup_or_promises_are_thrown_away() {
        listOf(
            "As John 3:16 says, God loves us.",
            "Psalm 23:1 comforts me.",
            "Remember PSA 46:10 today.",
            "Lord, “for God so loved the world that he gave his only Son”, hear me.",
            "Visit https://example.org for more.",
            "Pray at www.example.com tonight.",
            "Lord, **hear** me.",
            "<b>Lord</b> hear me.",
            "I guarantee you will be well.",
            "Thus says the Lord: you are healed.",
            "",
            "x".repeat(AiOutputFilter.MAX_PRAYER + 1),
        ).forEach { prayer ->
            assertTrue("accepted: $prayer", AiOutputFilter.check(good(prayer = prayer), candidates) is AiOutputFilter.Check.Failed)
        }
        assertTrue(AiOutputFilter.check(good(prompt = "See Romans 8:28."), candidates) is AiOutputFilter.Check.Failed)
        assertTrue(AiOutputFilter.check("not json", candidates) is AiOutputFilter.Check.Failed)
    }

    @Test fun a_short_quoted_phrase_is_allowed() {
        assertTrue(AiOutputFilter.check(good(prayer = "Lord, help me to “be still” before You today."), candidates) is AiOutputFilter.Check.Passed)
    }

    // ---- The client ----

    private fun client(server: FakeAiServer, timeout: Int = 3_000) = AiClient(server.url, timeout, allowInsecureForTests = true)

    @Test fun the_client_sends_the_request_as_json_and_returns_a_checked_answer() = runBlocking<Unit> {
        FakeAiServer(body = good()).use { server ->
            val result = client(server).fetch(request(AiMode.THEME_ONLY)!!)
            assertTrue(result is AiResult.Success)
            assertEquals("application/json; charset=utf-8", server.contentTypes.single())
            assertEquals("HEALING_AND_HEALTH", JSONObject(server.requests.single()).getString("theme"))
        }
    }

    @Test fun errors_slow_answers_and_the_network_being_off_all_mean_use_the_curated_content() = runBlocking<Unit> {
        FakeAiServer(status = 500, body = "oops").use { assertEquals(AiResult.Unavailable, client(it).fetch(request(AiMode.THEME_ONLY)!!)) }
        FakeAiServer(body = good(), delayMillis = 1_500).use { assertEquals(AiResult.Unavailable, client(it, timeout = 300).fetch(request(AiMode.THEME_ONLY)!!)) }
        val closed = FakeAiServer().also { it.close() }
        assertEquals(AiResult.Unavailable, client(closed).fetch(request(AiMode.THEME_ONLY)!!))
    }

    @Test fun an_answer_that_fails_the_checks_is_rejected() = runBlocking<Unit> {
        FakeAiServer(body = good(prayer = "As John 3:16 says.")).use { server ->
            assertTrue(client(server).fetch(request(AiMode.THEME_ONLY)!!) is AiResult.Rejected)
        }
    }

    @Test fun only_secure_addresses_are_used_in_the_real_app() = runBlocking<Unit> {
        assertEquals(AiResult.Disabled, AiClient("http://example.org/ai").fetch(request(AiMode.THEME_ONLY)!!))
        assertEquals(AiResult.Disabled, AiClient("").fetch(request(AiMode.THEME_ONLY)!!))
    }

    // ---- The approved list ----

    @Test fun the_candidates_come_only_from_the_approved_library_and_start_with_the_curated_pick() {
        val library = ContentTestSupport.library
        val selector = ContentSelector(library)
        val day = LocalDate.of(2026, 11, 20)
        PrayerTheme.entries.forEach { theme ->
            SessionType.entries.forEach { session ->
                val list = selector.candidates(day, theme, session)
                assertTrue(list.isNotEmpty() && list.size <= 12)
                assertTrue(list.all { it in library.passages })
                assertEquals(selector.select(day, theme, session).passage.id, list.first().id)
                assertEquals(list.map { it.id }.toSet().size, list.size)
            }
        }
    }
}
