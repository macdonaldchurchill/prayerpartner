package app.prayerhelper.android.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Schema versioning and recovery behaviour. */
@RunWith(AndroidJUnit4::class)
class MigrationAndRecoveryTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PrayerHelperDatabase::class.java,
    )

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before fun clean() {
        listOf("survive.db", "future.db", "corrupt.db", "schema-v1.db").forEach { context.deleteDatabase(it) }
        PrayerHelperDatabase.recoveryDirectory(context).deleteRecursively()
    }

    @Test
    fun `version 1 matches the committed schema exactly`() {
        migrationHelper.createDatabase("schema-v1.db", 1).close()
        migrationHelper.runMigrationsAndValidate("schema-v1.db", PrayerHelperDatabase.VERSION, true, *PrayerHelperDatabase.MIGRATIONS).close()
    }

    @Test
    fun `every schema version from 1 to the current one has a committed schema file`() {
        (1..PrayerHelperDatabase.VERSION).forEach { version ->
            val path = "app.prayerhelper.android.core.database.PrayerHelperDatabase/$version.json"
            assertNotNull("missing schema $path", javaClass.classLoader!!.getResource(path) ?: context.assets.open(path))
        }
        assertEquals(PrayerHelperDatabase.VERSION - 1, PrayerHelperDatabase.MIGRATIONS.size)
    }

    @Test
    fun `saved records survive closing and reopening the database`() = runBlocking<Unit> {
        val first = PrayerHelperDatabase.open(context, "survive.db")
        first.journalDao() // touch
        val id = first.prayerPointDao().insert(
            PrayerPointEntity(text = "Healing for my mother", theme = "HEALING_AND_HEALTH", createdAt = 1, journeyStartDay = "2026-11-17", status = "ACTIVE", activeSlot = 1, updatedAt = 1),
        )
        first.journalDao().insert(JournalEntryEntity(prayerPointId = id, text = "Today I felt peace.", prayerDay = null, sessionType = null, createdAt = 2, updatedAt = 2))
        first.close()

        val reopened = PrayerHelperDatabase.open(context, "survive.db")
        assertEquals("Healing for my mother", reopened.prayerPointDao().active()!!.text)
        assertEquals("Today I felt peace.", reopened.journalDao().forPrayerPoint(id).single().text)
        reopened.close()
    }

    @Test
    fun `a database from a newer app version is refused, never wiped`() = runBlocking<Unit> {
        val db = PrayerHelperDatabase.open(context, "future.db")
        db.prayerPointDao().insert(
            PrayerPointEntity(text = "Keep me", theme = "OTHER", createdAt = 1, journeyStartDay = "2026-11-17", status = "ACTIVE", activeSlot = 1, updatedAt = 1),
        )
        db.close()
        val file = context.getDatabasePath("future.db")
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { it.version = PrayerHelperDatabase.VERSION + 1 }

        val newer = PrayerHelperDatabase.open(context, "future.db")
        try {
            newer.prayerPointDao().active()
            fail("Opening a newer database must fail rather than destroy it")
        } catch (expected: IllegalStateException) {
            // Room refuses: no destructive fallback is configured.
        } finally {
            newer.close()
        }
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
            raw.rawQuery("SELECT text FROM prayer_point", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Keep me", cursor.getString(0))
            }
        }
    }

    @Test
    fun `a corrupted database file is copied aside before a fresh database is created`() = runBlocking<Unit> {
        val file = context.getDatabasePath("corrupt.db")
        file.parentFile!!.mkdirs()
        file.writeBytes(ByteArray(8192) { (it * 31 % 251).toByte() }) // not a SQLite file

        val db = PrayerHelperDatabase.open(context, "corrupt.db")
        assertEquals(0, db.prayerPointDao().activeCount()) // opens, empty
        db.close()

        val copies = PrayerHelperDatabase.recoveryDirectory(context).walkTopDown().filter { it.isFile && it.name == "corrupt.db" }.toList()
        assertEquals("the damaged file must be preserved for recovery", 1, copies.size)
        assertEquals(8192L, copies.single().length())
    }
}
