package foundation.prayerpartner.app

import foundation.prayerpartner.app.data.Completion
import foundation.prayerpartner.app.data.FLOCK
import foundation.prayerpartner.app.data.Library
import foundation.prayerpartner.app.data.PrayerRequest
import foundation.prayerpartner.app.data.Runtime
import foundation.prayerpartner.app.data.SLOTS
import foundation.prayerpartner.app.data.Settings
import foundation.prayerpartner.app.data.Snapshot
import foundation.prayerpartner.app.data.clipId
import foundation.prayerpartner.app.data.dueSlot
import foundation.prayerpartner.app.data.evenPages
import foundation.prayerpartner.app.data.flockStats
import foundation.prayerpartner.app.data.goalPercent
import foundation.prayerpartner.app.data.nextSheep
import foundation.prayerpartner.app.data.ownedIds
import foundation.prayerpartner.app.data.pagesOf
import foundation.prayerpartner.app.data.prayerStreak
import foundation.prayerpartner.app.data.tidy
import foundation.prayerpartner.app.ui.Screen
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrayersTest {
    private val library = Library(JSONObject(File("../web/src/lib/liturgy.json").readText()), JSONObject(File("src/main/assets/prayer-book.json").readText()))
    private fun day(date: String, slots: List<String> = SLOTS) = slots.map { Completion(date + it, date, it, "", "") }

    @Test fun praysTheSameAsTheWebsiteEveryDay() {
        val lines = javaClass.getResource("/choices.txt")!!.readText().trim().lines()
        assertEquals(90 * 3 * 8, lines.size)
        lines.forEachIndexed { i, line ->
            val (date, slot, category, id) = line.split(" ")
            val p = library.prayer(if (i / 24 % 2 == 1) "Rent for January" else "Will I pass?", category, slot, date)
            val word = library.word(category, slot, date)
            val all = listOf(p.title) + p.shown + p.spoken + listOf(
                word.ref, word.text, word.more.firstOrNull().orEmpty(), library.psalm(slot, date).text, library.hymn(slot, date)?.text.orEmpty(), library.thanks(slot, date).text, library.speak(slot, date),
            )
            assertEquals(line, id, clipId(all.joinToString("|")))
        }
    }

    @Test fun everythingTheVoiceReadsIsRecorded() {
        for (d in 1..28) for (slot in SLOTS) for (category in listOf("provision", "health", "family", "guidance", "peace", "salvation", "breakthrough", "other")) {
            val p = library.prayer("Rent", category, slot, "2027-01-%02d".format(d))
            assertFalse(p.spoken.joinToString().contains("Rent"))
            p.spoken.forEach { assertTrue(it, File("../web/public/voice/${clipId(it)}.mp3").exists()) }
        }
    }

    @Test fun aBrokenStreakDoesNotTakeASheepBack() {
        val days = listOf("2026-12-29", "2026-12-30", "2026-12-31").flatMap { day(it) }
        assertTrue("cloud" in ownedIds(flockStats(days, SLOTS)))
        assertTrue("cloud" in ownedIds(flockStats(days + day("2027-01-09", listOf("morning")), SLOTS)))
        assertTrue("bell" in ownedIds(flockStats(day("2026-12-01", listOf("morning")), SLOTS), listOf("bell")))
    }

    @Test fun streaksRunAcrossANewYearAndStopAtAGap() {
        val prayers = listOf("2026-12-30", "2026-12-31", "2027-01-01", "2027-01-03").flatMap { day(it) }
        val s = flockStats(prayers, SLOTS)
        assertEquals(3, s.bestStreak)
        assertEquals(4, s.fullDays)
        assertEquals(3, prayerStreak(prayers, SLOTS, "2027-01-02"))
        assertEquals(1, prayerStreak(prayers, SLOTS, "2027-01-03"))
        assertEquals(33, goalPercent(day("2027-01-05", listOf("night")), "2027-01-05", SLOTS))
    }

    @Test fun aNewPersonStartsWithOneSheepAndHasANextOne() {
        val s = flockStats(emptyList(), SLOTS)
        assertEquals(listOf("lamb"), ownedIds(s))
        assertNotNull(nextSheep(s, emptyList()))
        assertEquals(FLOCK.size, FLOCK.map { it.id }.toSet().size)
    }

    @Test fun longRequestsSpreadOverPagesWithoutLosingAWord() {
        val ask = "Please help me with this one thing. ".repeat(20).trim()
        val pages = pagesOf(listOf("Father.", ask, "Amen.")) { it.length <= 262 }
        assertEquals("Father. $ask Amen.", pages.joinToString(" ") { it.text }.replace(Regex("\\s+"), " "))
        assertTrue(pages.all { it.text.length <= 262 })
        val even = evenPages(listOf("Father.", ask, "Amen."), 300f) { it.length.toFloat() }.map { it.text.length }
        assertTrue("$even", even.min() > even.max() * 0.6)
    }

    @Test fun noLineHoldsOneWordAlone() = assertEquals("Lord, be with me\u00a0today.", tidy("Lord, be with me today."))

    @Test fun everyScreenGetsALayoutThatFitsIt() {
        assertEquals(1f, Screen(390f, 800f).grow)
        assertFalse(Screen(600f, 895f).wide)
        assertTrue(Screen(600f, 895f).grow > 1 && Screen(1024f, 1366f).grow > Screen(768f, 1024f).grow)
        assertTrue(Screen(960f, 552f).wide && Screen(1440f, 900f).wide && Screen(1920f, 1080f).grow <= 26 / 16f)
    }

    @Test fun theSavedCopyFromTheOldAppOpensWhole() {
        val old = JSONObject(javaClass.getResource("/old-app.json")!!.readText())
        val s = Snapshot.parse(old, "2026-12-26")
        assertEquals("Lord, please help me find work", s.request?.text)
        assertEquals(4, s.completions.size)
        assertEquals("rent came", s.completions[0].testimony)
        assertEquals("06:30", s.settings.morningTime)
        assertTrue(s.settings.onboarded && s.settings.dusk && !s.settings.afternoonOn)
        assertEquals("bell", s.settings.activeSheep)
        assertTrue("bell" in s.settings.earned && "crown" in s.settings.earned)
        assertEquals(setOf("night"), s.runtime.dismissed)
        assertEquals(s, Snapshot.parse(JSONObject(s.json().toString()), "2026-12-26"))
        assertTrue("yesterday's reminders are forgotten", Snapshot.parse(old, "2026-12-27").runtime.dismissed.isEmpty())
        assertTrue("a broken file still opens", Snapshot.parse(JSONObject("""{"completions":[{"slot":"x"},5],"settings":{"morningTime":"abc","mode":7}}"""), "2026-12-26").completions.isEmpty())
    }

    @Test fun theReminderInsideTheAppKeepsItsPromises() {
        val base = Snapshot(PrayerRequest("1", "x", "other", "", ""), emptyList(), Settings(onboarded = true), Runtime("2026-12-26"), null)
        val eight = 8 * 60
        assertNull(dueSlot(base, "2026-12-26", 6 * 60, 0))
        assertEquals("morning", dueSlot(base, "2026-12-26", eight, 1_000))
        assertNull("already prayed", dueSlot(base.copy(completions = day("2026-12-26", listOf("morning"))), "2026-12-26", eight, 1_000))
        assertNull("snoozed", dueSlot(base.copy(runtime = Runtime("2026-12-26", snoozeUntil = mapOf("morning" to 5_000L))), "2026-12-26", eight, 1_000))
        val rang = base.copy(runtime = Runtime("2026-12-26", lastFired = mapOf("morning" to 1_000L), fireCount = mapOf("morning" to 1L), firedOnce = setOf("morning")))
        assertNull(dueSlot(rang, "2026-12-26", eight, 60_000))
        assertEquals("morning", dueSlot(rang, "2026-12-26", eight, 1_000 + 30 * 60_000L))
        assertNull("gentle rings once", dueSlot(rang.copy(settings = rang.settings.copy(mode = "gentle")), "2026-12-26", eight, 99 * 60_000L))
    }
}
