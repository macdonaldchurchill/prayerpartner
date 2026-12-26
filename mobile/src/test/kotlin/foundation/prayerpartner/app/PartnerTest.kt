package foundation.prayerpartner.app

import foundation.prayerpartner.app.data.AwayException
import foundation.prayerpartner.app.data.JsonFile
import foundation.prayerpartner.app.data.Partner
import foundation.prayerpartner.app.data.PrayerRequest
import foundation.prayerpartner.app.data.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException

class PartnerTest {
    private val place = File.createTempFile("partner", ".json")
    private val request = PrayerRequest("1", "Help me pass my exam", "guidance", "2026-12-20T07:00:00.000Z", "")
    private val sent = mutableListOf<JSONObject>()
    private var answer: () -> Partner.Answer = { Partner.Answer(200, DAY) }
    private fun partner() = Partner(JsonFile(place), CoroutineScope(Dispatchers.Default)) { synchronized(sent) { sent += JSONObject(it) }; answer() }

    @Before fun clean() { place.delete() }

    @Test fun oneRequestServesTheWholeDayAndIsKept() = runBlocking {
        val p = partner()
        List(3) { async { p.prayersFor(request, today()) } }.awaitAll()
        assertEquals(1, sent.size)
        assertEquals("Guidance and Decisions", sent[0].getString("category"))
        assertEquals("Help me pass my exam", sent[0].getString("request"))
        answer = { throw IOException() }
        val again = partner().prayersFor(request, today())
        assertEquals("Lord, my exam", again.prayers.getValue("morning").title)
        assertEquals(listOf("Teach one."), again.prayers.getValue("night").word.more)
        assertEquals(1, sent.size)
        assertTrue(JsonFile(place).read()!!.getJSONArray("used").toString().contains("Psalm 1:1"))
    }

    @Test fun aChangedRequestGetsNewPrayersAndIsToldWhatWasUsed() = runBlocking {
        partner().prayersFor(request, today())
        partner().prayersFor(request.copy(text = "Heal my mum"), today())
        assertEquals(2, sent.size)
        assertEquals(sent[0].getString("install"), sent[1].getString("install"))
        assertTrue(sent[1].getJSONArray("recent").toString().contains("Lord, my exam"))
        assertTrue(sent[1].getJSONArray("openings").toString().contains("I am scared."))
    }

    @Test fun troubleIsToldPlainly() = runBlocking {
        answer = { throw IOException() }
        try { partner().prayersFor(request, today()); fail() } catch (e: AwayException) { assertTrue(e.offline) }
        answer = { Partner.Answer(503, """{"care":true}""") }
        try { partner().prayersFor(request, today()); fail() } catch (e: AwayException) { assertTrue(e.care && !e.offline) }
        answer = { Partner.Answer(200, "<html>") }
        try { partner().prayersFor(request, today()); fail() } catch (e: AwayException) { assertTrue(!e.care && !e.offline) }
    }

    @Test fun sparePrayersAreNeverRepeated() = runBlocking {
        val p = partner()
        assertEquals("A", p.spareTitle(listOf("A", "B")))
        assertEquals("B", p.spareTitle(listOf("A", "B")))
        assertNull(p.spareTitle(listOf("A", "B")))
    }

    companion object {
        private const val P = """{"title":"Lord, my exam","lines":["I am scared. But You are here. Stay.","Amen."],"verse":"Isaiah 41:10","passage":{"ref":"Psalm 1:1","text":"Blessed","reflection":"","teaching":["Teach one."]},"speak":["Tell Him."],"worship":{"ref":"Psalm 8","text":"Yahweh"},"thanks":{"ref":"Psalm 9","text":"Thanks"},"praise":"Thank You."}"""
        const val DAY = """{"morning":$P,"afternoon":$P,"night":$P,"care":false}"""
    }
}
