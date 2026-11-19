package app.prayerhelper.android.core.content

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BibleDatabaseTest {
    private lateinit var bible: BibleDatabase

    @Before fun open() { bible = BibleDatabase.open(ContentTestSupport.context) }
    @After fun close() = bible.close()

    @Test fun `the bundled database holds all 66 books of both translations`() {
        assertEquals(66, bible.bookCount)
        assertEquals(31_098, bible.verseCount(ScriptureTranslation.WEB))
        assertEquals(31_086, bible.verseCount(ScriptureTranslation.BSB))
    }

    @Test fun `it is installed in the no-backup folder and never in backed-up storage`() {
        val context = ContentTestSupport.context
        assertTrue(File(context.noBackupFilesDir, "bible/bible-v${BibleDatabase.VERSION}.db").exists())
        assertFalse(File(context.filesDir, "bible").exists())
        assertFalse(context.getDatabasePath("bible.db").exists())
    }

    @Test fun `Psalm 46 verse 10 matches the source text exactly`() {
        val web = bible.passage(BibleReference.parse("PSA 46:10"), ScriptureTranslation.WEB)!!
        assertEquals("Psalm 46:10", web.displayReference)
        assertEquals(
            "“Be still, and know that I am God. I will be exalted among the nations. I will be exalted on the earth.”",
            web.verses.single().text,
        )
        val bsb = bible.passage(BibleReference.parse("PSA 46:10"), ScriptureTranslation.BSB)!!
        assertTrue(bsb.verses.single().text.startsWith("“Be still and know that I am God;"))
    }

    @Test fun `a range shows every verse in order with an en dash in the reference`() {
        val passage = bible.passage(BibleReference.parse("PHP 4:4-9"), ScriptureTranslation.BSB)!!
        assertEquals("Philippians 4:4–9", passage.displayReference)
        assertEquals((4..9).toList(), passage.verses.map { it.number })
    }

    @Test fun `a whole chapter reference returns the chapter`() {
        val passage = bible.passage(BibleReference.parse("PSA 117"), ScriptureTranslation.WEB)!!
        assertEquals("Psalm 117", passage.displayReference)
        assertEquals(listOf(1, 2), passage.verses.map { it.number })
    }

    @Test fun `references that do not exist return nothing rather than invented text`() {
        assertNull(bible.passage(BibleReference.parse("PSA 151"), ScriptureTranslation.WEB))
        assertNull(bible.passage(BibleReference.parse("JUD 1:30"), ScriptureTranslation.WEB))
        assertNull(bible.passage(BibleReference.parse("PSA 23:5-9"), ScriptureTranslation.WEB))
        assertNull(bible.passage(BibleReference.parse("TOB 1:1"), ScriptureTranslation.WEB))
    }

    @Test fun `a verse a translation omits is left out, not filled in`() {
        assertNull(bible.passage(BibleReference.parse("JHN 5:4"), ScriptureTranslation.BSB))
        val bsb = bible.passage(BibleReference.parse("JHN 5:3-5"), ScriptureTranslation.BSB)!!
        assertEquals(listOf(3, 5), bsb.verses.map { it.number })
    }

    @Test fun `reopening uses the installed copy`() {
        BibleDatabase.open(ContentTestSupport.context).use { assertEquals(66, it.bookCount) }
    }

    @Test fun `references parse and print in the library format`() {
        assertEquals("1JN 4:7-12", BibleReference.parse("1JN 4:7-12").toString())
        assertEquals("PSA 23", BibleReference.parse("PSA 23").toString())
        listOf("PSA 23:", "psa 23:1", "PSA 23:5-2", "PSA 0:1", "PSA 23:1-1").forEach {
            assertTrue(it, runCatching { BibleReference.parse(it) }.isFailure)
        }
    }
}
