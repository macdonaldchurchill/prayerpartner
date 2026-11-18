package app.prayerhelper.android

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.core.database.CompletedSessionEntity
import app.prayerhelper.android.core.database.FillEventEntity
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.database.PrayerPointEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The database rules on each Android version's own SQLite (run on the
 * Android 8.0, 8.1, 9 and 14 emulators in CI). Uses its own database file,
 * so the app's real data is never touched.
 */
@RunWith(AndroidJUnit4::class)
class RealDeviceStorageTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "device-storage-test.db"

    @Before fun clean() { context.deleteDatabase(name) }
    @After fun cleanUp() { context.deleteDatabase(name) }

    private fun point(text: String) = PrayerPointEntity(
        text = text, theme = "OTHER", createdAt = 1, journeyStartDay = "2026-11-17",
        status = "ACTIVE", activeSlot = PrayerPointEntity.ACTIVE_SLOT, updatedAt = 1,
    )

    @Test
    fun records_survive_closing_and_reopening_the_database_on_this_android_version() = runBlocking<Unit> {
        val db = PrayerHelperDatabase.open(context, name)
        db.prayerPointDao().insert(point("Provision for my family"))
        db.close()
        val reopened = PrayerHelperDatabase.open(context, name)
        assertEquals("Provision for my family", reopened.prayerPointDao().active()!!.text)
        reopened.close()
    }

    @Test
    fun a_second_active_prayer_point_is_refused_by_this_android_versions_sqlite() = runBlocking<Unit> {
        val db = PrayerHelperDatabase.open(context, name)
        db.prayerPointDao().insert(point("First"))
        try {
            db.prayerPointDao().insert(point("Second"))
            fail("A second active prayer point must be refused")
        } catch (expected: SQLiteConstraintException) {
            // refused by the unique index
        }
        assertEquals(1, db.prayerPointDao().activeCount())
        db.close()
    }

    @Test
    fun a_failed_transaction_leaves_nothing_behind_on_this_android_version() = runBlocking<Unit> {
        val db = PrayerHelperDatabase.open(context, name)
        val dao = db.prayerRecordsDao()
        dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 1, completedAt = 2))
        runCatching {
            db.withTransaction {
                dao.insertFill(FillEventEntity(instant = 10, level = 60.0, emptyAt = 20, prayerDay = "2026-11-17", dayCompletion = 60))
                dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 3, completedAt = 4))
            }
        }
        assertTrue(dao.fills().isEmpty())
        db.close()
    }
}
