package app.prayerhelper.android.core.content

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContentLibraryTest {
    private val library = ContentTestSupport.library

    @Test fun `every Scripture reference resolves completely in both WEB and BSB`() {
        BibleDatabase.open(ContentTestSupport.context).use { bible ->
            val failures = library.allReferences.flatMap { ref ->
                ScriptureTranslation.entries.mapNotNull { tr ->
                    val passage = bible.passage(ref, tr)
                    val expected = ref.firstVerse?.let { (it..(ref.lastVerse ?: it)).toList() }
                    when {
                        passage == null -> "$ref missing in $tr"
                        expected != null && passage.verses.map { it.number } != expected -> "$ref has gaps in $tr"
                        else -> null
                    }
                }
            }
            assertEquals(emptyList<String>(), failures)
        }
    }

    @Test fun `passage lengths match their category`() {
        library.passages.forEach {
            val first = requireNotNull(it.reference.firstVerse) { "${it.id} must name verses" }
            val count = (it.reference.lastVerse ?: first) - first + 1
            val range = if (it.length == PassageLength.SHORT) 1..4 else 5..12
            assertTrue("${it.id} ${it.reference} has $count verses", count in range)
        }
    }

    @Test fun `every theme has at least twelve passages of its own plus the general pool`() {
        PrayerTheme.entries.forEach { theme ->
            assertEquals("$theme", 12, library.passages.count { theme in it.themes })
        }
        assertTrue(library.passages.count { it.themes.isEmpty() } >= 40)
    }

    @Test fun `the library has the planned launch sizes`() {
        assertTrue(library.praise.size >= 20)
        assertTrue(library.hymns.size >= 20)
        assertTrue(library.hymns.all { it.stanzas.isNotEmpty() && it.stanzas.all { s -> s.isNotBlank() } && it.title.isNotBlank() })
        assertTrue(library.thanksgiving.size >= 12)
        SessionType.entries.forEach { session ->
            assertEquals(3, library.closingPrayers.count { session in it.sessions })
            assertEquals(3, library.stillnessIntros.count { session in it.sessions })
            assertEquals(3, library.personalPrompts.count { session in it.sessions })
            PrayerTheme.entries.forEach { theme ->
                val openings = library.openingPrayers.count {
                    (it.themes.isEmpty() || theme in it.themes) && (it.sessions.isEmpty() || session in it.sessions)
                }
                assertTrue("$theme $session", openings >= 2)
            }
        }
    }

    @Test fun `ids are unique and no text is empty`() {
        val ids = library.passages.map { it.id } + library.praise.map { it.id } + library.hymns.map { it.id } + library.thanksgiving.map { it.id } +
            listOf(library.openingPrayers, library.closingPrayers, library.stillnessIntros, library.personalPrompts, library.meditationPrompts)
                .flatten().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(library.passages.all { it.intro.isNotBlank() })
        assertTrue(listOf(library.openingPrayers, library.closingPrayers, library.stillnessIntros, library.personalPrompts, library.meditationPrompts)
            .flatten().all { it.text.isNotBlank() })
    }
}
