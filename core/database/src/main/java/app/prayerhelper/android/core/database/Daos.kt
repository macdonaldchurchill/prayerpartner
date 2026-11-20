package app.prayerhelper.android.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerPointDao {
    @Query("SELECT * FROM prayer_point WHERE status = 'ACTIVE' LIMIT 1")
    fun observeActive(): Flow<PrayerPointEntity?>

    @Query("SELECT * FROM prayer_point WHERE status = 'ACTIVE' LIMIT 1")
    suspend fun active(): PrayerPointEntity?

    @Query("SELECT COUNT(*) FROM prayer_point WHERE status = 'ACTIVE'")
    suspend fun activeCount(): Int

    @Query("SELECT * FROM prayer_point WHERE id = :id")
    suspend fun byId(id: Long): PrayerPointEntity?

    /** Completed journeys, most recent first (PRD 8.5). */
    @Query("SELECT * FROM prayer_point WHERE status != 'ACTIVE' ORDER BY COALESCE(answered_at, closed_at, updated_at) DESC")
    fun observeHistory(): Flow<List<PrayerPointEntity>>

    @Query("SELECT * FROM prayer_point ORDER BY id")
    suspend fun all(): List<PrayerPointEntity>

    /** Fails with a constraint error if another prayer point is already active. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PrayerPointEntity): Long

    @Update
    suspend fun update(entity: PrayerPointEntity)

    @Query("DELETE FROM prayer_point WHERE id = :id AND status != 'ACTIVE'")
    suspend fun deleteEnded(id: Long): Int
}

@Dao
interface TestimonyDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TestimonyEntity): Long

    @Update
    suspend fun update(entity: TestimonyEntity)

    @Query("SELECT * FROM testimony WHERE prayer_point_id = :prayerPointId")
    suspend fun forPrayerPoint(prayerPointId: Long): TestimonyEntity?

    @Query("SELECT * FROM testimony WHERE prayer_point_id = :prayerPointId")
    fun observeForPrayerPoint(prayerPointId: Long): Flow<TestimonyEntity?>
}

@Dao
interface JournalDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: JournalEntryEntity): Long

    @Update
    suspend fun update(entity: JournalEntryEntity)

    @Query("DELETE FROM journal_entry WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("SELECT * FROM journal_entry WHERE id = :id")
    suspend fun byId(id: Long): JournalEntryEntity?

    @Query("SELECT * FROM journal_entry ORDER BY created_at DESC, id DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entry WHERE prayer_point_id = :prayerPointId ORDER BY created_at DESC, id DESC")
    fun observeForPrayerPoint(prayerPointId: Long): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entry WHERE prayer_point_id = :prayerPointId ORDER BY created_at DESC, id DESC")
    suspend fun forPrayerPoint(prayerPointId: Long): List<JournalEntryEntity>
}

/** Everything the prayer rules engine reads and writes. */
@Dao
interface PrayerRecordsDao {
    @Query("SELECT * FROM schedule_version ORDER BY effective_from, id")
    suspend fun scheduleVersions(): List<ScheduleVersionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertScheduleVersion(entity: ScheduleVersionEntity): Long

    @Query("SELECT * FROM fill_event ORDER BY instant, id")
    suspend fun fills(): List<FillEventEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFill(entity: FillEventEntity): Long

    @Query("SELECT * FROM completed_session ORDER BY completed_at, id")
    suspend fun completions(): List<CompletedSessionEntity>

    /** Fails if the session was already credited that day (rule R11). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCompletion(entity: CompletedSessionEntity): Long

    @Query("SELECT * FROM session_progress ORDER BY started_at")
    suspend fun progress(): List<SessionProgressEntity>

    @Upsert
    suspend fun upsertProgress(entity: SessionProgressEntity)

    @Query("DELETE FROM session_progress WHERE prayer_day = :prayerDay AND session_type = :sessionType")
    suspend fun deleteProgress(prayerDay: String, sessionType: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissed(entities: List<MissedSessionEntity>)

    @Query("SELECT * FROM missed_session WHERE prayer_day = :prayerDay ORDER BY session_type")
    suspend fun missedOn(prayerDay: String): List<MissedSessionEntity>

    @Query("SELECT COUNT(*) FROM missed_session WHERE prayer_point_id = :prayerPointId")
    suspend fun missedCount(prayerPointId: Long): Int

    @Query("SELECT COUNT(*) FROM completed_session WHERE prayer_point_id = :prayerPointId")
    suspend fun completedCount(prayerPointId: Long): Int
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observe(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun get(): UserProfileEntity?

    @Upsert
    suspend fun upsert(entity: UserProfileEntity)
}

@Dao
interface MetaDao {
    @Query("SELECT value FROM app_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun put(entity: AppMetaEntity)
}
