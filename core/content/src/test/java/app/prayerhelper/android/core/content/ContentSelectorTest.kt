package app.prayerhelper.android.core.content

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ContentSelectorTest {
    private val selector = ContentSelector(ContentTestSupport.library)
    private val start = LocalDate.of(2026, 11, 19)
    private val days = (0L until 90L).map { start.plusDays(it) }

    @Test fun `in 90 simulated days a morning passage does not return within 30 days`() {
        PrayerTheme.entries.forEach { theme ->
            val seen = mutableMapOf<String, Int>()
            days.forEachIndexed { i, day ->
                val id = selector.select(day, theme, SessionType.MORNING).passage.id
                seen[id]?.let { assertTrue("$theme $id after ${i - it} days", i - it >= 30) }
                seen[id] = i
            }
        }
    }

    @Test fun `in 90 simulated days no passage returns within 14 days in any session`() {
        PrayerTheme.entries.forEach { theme ->
            val seen = mutableMapOf<String, Int>()
            days.forEachIndexed { i, day ->
                SessionType.entries.forEach { session ->
                    val id = selector.select(day, theme, session).passage.id
                    seen[id]?.let { assertTrue("$theme $session $id after ${i - it} days", i - it >= 14) }
                    seen[id] = i
                }
            }
        }
    }

    @Test fun `no item is repeated within one prayer day`() {
        PrayerTheme.entries.forEach { theme ->
            days.forEach { day ->
                val all = SessionType.entries.map { selector.select(day, theme, it) }
                listOf<(SessionContent) -> Any>(
                    { it.passage.id }, { it.openingPrayer.id }, { it.meditationPrompt.id },
                    { it.praise.key() }, { it.thanksgiving.book + it.thanksgiving.chapter },
                ).forEach { key -> assertEquals("$theme $day", 3, all.map(key).toSet().size) }
            }
        }
    }

    private fun PraiseItem.key(): String = when (this) {
        is PraiseItem.PsalmPraise -> reference.book + reference.chapter
        is PraiseItem.HymnPraise -> hymn.id
    }

    @Test fun `praise mixes Psalms and hymns, and a hymn does not return within 14 days in the same session`() {
        SessionType.entries.forEach { session ->
            val lastSeen = mutableMapOf<String, Int>()
            var psalms = 0
            var hymns = 0
            days.forEachIndexed { i, day ->
                when (val p = selector.select(day, PrayerTheme.OTHER, session).praise) {
                    is PraiseItem.PsalmPraise -> psalms++
                    is PraiseItem.HymnPraise -> {
                        hymns++
                        assertTrue(p.hymn.sessions.isEmpty() || session in p.hymn.sessions)
                        lastSeen[p.hymn.id]?.let { assertTrue("${p.hymn.id} after ${i - it} days", i - it >= 14) }
                        lastSeen[p.hymn.id] = i
                    }
                }
            }
            assertTrue("$session had $psalms Psalms", psalms >= 30)
            assertTrue("$session had $hymns hymns", hymns >= 30)
        }
    }

    @Test fun `content matches the session and theme`() {
        PrayerTheme.entries.forEach { theme ->
            days.forEach { day ->
                SessionType.entries.forEach { session ->
                    val c = selector.select(day, theme, session)
                    val expected = if (session == SessionType.AFTERNOON) PassageLength.SHORT else PassageLength.MEDIUM
                    assertEquals(expected, c.passage.length)
                    assertTrue(c.passage.themes.isEmpty() || theme in c.passage.themes)
                    listOf(c.openingPrayer, c.meditationPrompt, c.stillnessIntro, c.personalPrompt, c.closingPrayer).forEach {
                        assertTrue(it.id, it.themes.isEmpty() || theme in it.themes)
                        assertTrue(it.id, it.sessions.isEmpty() || session in it.sessions)
                    }
                }
            }
        }
    }

    @Test fun `the same day always shows the same content`() {
        val again = ContentSelector(ContentTestSupport.library)
        days.forEach { day ->
            SessionType.entries.forEach {
                assertEquals(selector.select(day, PrayerTheme.PEACE_AND_ANXIETY, it), again.select(day, PrayerTheme.PEACE_AND_ANXIETY, it))
            }
        }
    }

    @Test fun `themed passages appear regularly for every theme`() {
        PrayerTheme.entries.forEach { theme ->
            val themed = days.map { selector.select(it, theme, SessionType.MORNING).passage }.count { theme in it.themes }
            assertTrue("$theme had $themed themed mornings", themed >= 10)
        }
    }
}
