package app.prayerhelper.android.core.data

import app.prayerhelper.android.core.database.JournalEntryEntity
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.domain.JournalEntry
import app.prayerhelper.android.core.domain.SessionKey
import app.prayerhelper.android.core.domain.TextLimits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Private journal reflections (rule R14, decision D21). Stored only on the phone. */
class JournalRepository(
    database: PrayerHelperDatabase,
    private val time: TimeSource,
) {
    private val dao = database.journalDao()
    private val prayerPointDao = database.prayerPointDao()

    /** Every reflection from every journey, newest first (the Journal screen). */
    fun observeAll(): Flow<List<JournalEntry>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observe(prayerPointId: Long): Flow<List<JournalEntry>> =
        dao.observeForPrayerPoint(prayerPointId).map { list -> list.map { it.toDomain() } }

    suspend fun entries(prayerPointId: Long): List<JournalEntry> = dao.forPrayerPoint(prayerPointId).map { it.toDomain() }

    /** Returns the new entry, or null if the text is empty/too long or the prayer point does not exist. */
    suspend fun add(prayerPointId: Long, text: String, session: SessionKey? = null): JournalEntry? {
        val clean = TextLimits.clean(text, TextLimits.JOURNAL_ENTRY_MAX) ?: return null
        if (prayerPointDao.byId(prayerPointId) == null) return null
        val now = time.now().toStored()
        val entity = JournalEntryEntity(
            prayerPointId = prayerPointId,
            text = clean,
            prayerDay = session?.prayerDay?.toStored(),
            sessionType = session?.type?.name,
            createdAt = now,
            updatedAt = now,
        )
        return entity.copy(id = dao.insert(entity)).toDomain()
    }

    suspend fun update(id: Long, text: String): JournalEntry? {
        val clean = TextLimits.clean(text, TextLimits.JOURNAL_ENTRY_MAX) ?: return null
        val current = dao.byId(id) ?: return null
        val updated = current.copy(text = clean, updatedAt = time.now().toStored())
        dao.update(updated)
        return updated.toDomain()
    }

    suspend fun delete(id: Long): Boolean = dao.delete(id) > 0
}
