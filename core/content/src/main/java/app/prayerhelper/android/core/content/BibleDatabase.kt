package app.prayerhelper.android.core.content

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/** The two bundled translations (decision D10). Codes match the database. */
enum class ScriptureTranslation(val code: String, val fullName: String) {
    WEB("WEB", "World English Bible"),
    BSB("BSB", "Berean Standard Bible"),
}

data class Verse(val number: Int, val text: String)

/** Scripture text exactly as stored in the bundled database; never generated or edited. */
data class Passage(
    val reference: BibleReference,
    val translation: ScriptureTranslation,
    val displayReference: String,
    val verses: List<Verse>,
)

/**
 * Read-only access to the bundled Bible database (WEB and BSB).
 *
 * The database ships in the app's assets and is copied once to `noBackupFilesDir`
 * (data group C in section 6: never backed up, rebuilt from the app itself). It is
 * opened read-only, so the text can never be changed by the app.
 */
class BibleDatabase private constructor(private val db: SQLiteDatabase) : AutoCloseable {

    private val bookNames: Map<String, String> = buildMap {
        db.rawQuery("SELECT code, name FROM book", null).use { c ->
            while (c.moveToNext()) put(c.getString(0), c.getString(1))
        }
    }

    val bookCount: Int get() = bookNames.size

    fun verseCount(translation: ScriptureTranslation): Int =
        db.rawQuery("SELECT COUNT(*) FROM verse WHERE translation = ?", arrayOf(translation.code)).use { c ->
            c.moveToFirst()
            c.getInt(0)
        }

    /**
     * The verses of [reference] in [translation], or null if the reference does not
     * exist. Verses a translation omits (e.g. John 5:4 in the BSB) are simply absent.
     */
    fun passage(reference: BibleReference, translation: ScriptureTranslation): Passage? {
        val name = bookNames[reference.book] ?: return null
        val first = reference.firstVerse ?: 1
        val last = reference.lastVerse ?: reference.firstVerse ?: Int.MAX_VALUE
        val verses = db.rawQuery(
            "SELECT verse, text FROM verse WHERE translation = ? AND book = ? AND chapter = ? AND verse BETWEEN ? AND ? ORDER BY verse",
            arrayOf(translation.code, reference.book, reference.chapter.toString(), first.toString(), last.toString()),
        ).use { c ->
            buildList { while (c.moveToNext()) add(Verse(c.getInt(0), c.getString(1))) }
        }
        if (verses.isEmpty()) return null
        if (reference.firstVerse != null && verses.first().number != first) return null
        if (reference.lastVerse != null && verses.last().number != last) return null
        return Passage(reference, translation, reference.display(name), verses)
    }

    override fun close() = db.close()

    companion object {
        /** Bump when the bundled database changes, so the device copy is replaced. */
        const val VERSION = 1
        private const val ASSET = "bible/bible.db"

        fun open(context: Context): BibleDatabase {
            val dir = File(context.noBackupFilesDir, "bible").apply { mkdirs() }
            val file = File(dir, "bible-v$VERSION.db")
            if (!file.exists()) {
                val temp = File(dir, "bible-v$VERSION.tmp")
                context.assets.open(ASSET).use { input -> temp.outputStream().use { input.copyTo(it) } }
                check(temp.renameTo(file)) { "Could not install the Bible database" }
                dir.listFiles()?.filter { it.name != file.name }?.forEach { it.delete() }
            }
            val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
            return BibleDatabase(db)
        }
    }
}
