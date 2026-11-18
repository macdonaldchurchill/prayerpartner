package app.prayerhelper.android.core.database

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The database itself enforces the rules that protect prayer records. */
@RunWith(AndroidJUnit4::class)
class DatabaseConstraintsTest {

    private lateinit var db: PrayerHelperDatabase

    @Before fun open() { db = PrayerHelperDatabase.inMemory(ApplicationProvider.getApplicationContext()) }
    @After fun close() = db.close()

    private fun point(status: String = "ACTIVE", text: String = "Lord, guide my career") = PrayerPointEntity(
        text = text,
        theme = "GUIDANCE_AND_DECISIONS",
        createdAt = 1_000,
        journeyStartDay = "2026-11-17",
        status = status,
        activeSlot = if (status == "ACTIVE") PrayerPointEntity.ACTIVE_SLOT else null,
        updatedAt = 1_000,
    )

    @Test
    fun `R1 - the database refuses a second active prayer point`() = runBlocking<Unit> {
        db.prayerPointDao().insert(point())
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { db.prayerPointDao().insert(point(text = "A second request")) }
        }
        assertEquals(1, db.prayerPointDao().activeCount())
    }

    @Test
    fun `many answered and closed journeys can be kept alongside one active journey`() = runBlocking<Unit> {
        db.prayerPointDao().insert(point(status = "ANSWERED"))
        db.prayerPointDao().insert(point(status = "CLOSED"))
        db.prayerPointDao().insert(point(status = "ANSWERED"))
        db.prayerPointDao().insert(point())
        assertEquals(4, db.prayerPointDao().all().size)
        assertEquals(1, db.prayerPointDao().activeCount())
    }

    @Test
    fun `R11 - a session can be stored as completed only once per prayer day`() = runBlocking<Unit> {
        val dao = db.prayerRecordsDao()
        dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 1, completedAt = 2))
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 3, completedAt = 4))
            }
        }
        dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-18", sessionType = "MORNING", startedAt = 5, completedAt = 6))
        assertEquals(2, dao.completions().size)
    }

    @Test
    fun `a failed step rolls back the whole transaction`() = runBlocking<Unit> {
        val dao = db.prayerRecordsDao()
        dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 1, completedAt = 2))
        runCatching {
            db.withTransaction {
                dao.insertFill(FillEventEntity(instant = 10, level = 60.0, emptyAt = 20, prayerDay = "2026-11-17", dayCompletion = 60))
                // Duplicate completion: violates the unique rule, so the fill above must not survive.
                dao.insertCompletion(CompletedSessionEntity(prayerPointId = null, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 3, completedAt = 4))
            }
        }
        assertTrue("the fill must be rolled back", dao.fills().isEmpty())
        assertEquals(1, dao.completions().size)
    }

    @Test
    fun `deleting a journey removes its testimony, journal and missed records but keeps session times`() = runBlocking<Unit> {
        val pointDao = db.prayerPointDao()
        val id = pointDao.insert(point(status = "ANSWERED"))
        db.testimonyDao().insert(TestimonyEntity(prayerPointId = id, whatPrayedFor = "a", whatHappened = "b", answeredOn = "2026-12-01", remembrance = null, createdAt = 1, updatedAt = 1))
        db.journalDao().insert(JournalEntryEntity(prayerPointId = id, text = "reflection", prayerDay = null, sessionType = null, createdAt = 1, updatedAt = 1))
        db.prayerRecordsDao().insertMissed(listOf(MissedSessionEntity("2026-11-18", "EVENING", id, 1)))
        db.prayerRecordsDao().insertCompletion(CompletedSessionEntity(prayerPointId = id, prayerDay = "2026-11-17", sessionType = "MORNING", startedAt = 1, completedAt = 2))

        assertEquals(1, pointDao.deleteEnded(id))

        assertNull(db.testimonyDao().forPrayerPoint(id))
        assertTrue(db.journalDao().forPrayerPoint(id).isEmpty())
        assertTrue(db.prayerRecordsDao().missedOn("2026-11-18").isEmpty())
        val completion = db.prayerRecordsDao().completions().single()
        assertNull(completion.prayerPointId)
    }

    @Test
    fun `the active journey can never be deleted`() = runBlocking<Unit> {
        val id = db.prayerPointDao().insert(point())
        assertEquals(0, db.prayerPointDao().deleteEnded(id))
        assertEquals(1, db.prayerPointDao().activeCount())
    }

    @Test
    fun `references to a missing prayer point are refused`() = runBlocking<Unit> {
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                db.journalDao().insert(JournalEntryEntity(prayerPointId = 999, text = "x", prayerDay = null, sessionType = null, createdAt = 1, updatedAt = 1))
            }
        }
    }

    @Test
    fun `missed sessions are recorded once even if written twice`() = runBlocking<Unit> {
        val id = db.prayerPointDao().insert(point())
        val missed = listOf(MissedSessionEntity("2026-11-18", "AFTERNOON", id, 1))
        db.prayerRecordsDao().insertMissed(missed)
        db.prayerRecordsDao().insertMissed(missed)
        assertEquals(1, db.prayerRecordsDao().missedCount(id))
    }
}
