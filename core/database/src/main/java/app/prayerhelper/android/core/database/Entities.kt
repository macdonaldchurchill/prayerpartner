package app.prayerhelper.android.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Storage conventions:
 * - Instants are stored as epoch milliseconds (UTC).
 * - Prayer days are stored as ISO dates ("2026-11-17").
 * - Local times are stored as ISO times ("06:00").
 * - Enums are stored by name.
 */

/**
 * A prayer request and its journey.
 *
 * Rule R1 (only one active prayer point) is enforced by the database itself:
 * [activeSlot] is 1 for the active row and NULL otherwise, and has a UNIQUE
 * index. SQLite allows many NULLs but only one 1, so a second active prayer
 * point can never be stored, even by a bug.
 */
@Entity(
    tableName = "prayer_point",
    indices = [Index(value = ["active_slot"], unique = true), Index(value = ["status"])],
)
data class PrayerPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val theme: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "journey_start_day") val journeyStartDay: String,
    val status: String,
    @ColumnInfo(name = "active_slot") val activeSlot: Int?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "answered_at") val answeredAt: Long? = null,
    @ColumnInfo(name = "closed_at") val closedAt: Long? = null,
    @ColumnInfo(name = "closing_note") val closingNote: String? = null,
) {
    companion object {
        const val ACTIVE_SLOT = 1
    }
}

/** A testimony for an answered prayer. Deleted with its prayer point. */
@Entity(
    tableName = "testimony",
    foreignKeys = [
        ForeignKey(
            entity = PrayerPointEntity::class,
            parentColumns = ["id"],
            childColumns = ["prayer_point_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["prayer_point_id"], unique = true)],
)
data class TestimonyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "prayer_point_id") val prayerPointId: Long,
    @ColumnInfo(name = "what_prayed_for") val whatPrayedFor: String,
    @ColumnInfo(name = "what_happened") val whatHappened: String,
    @ColumnInfo(name = "answered_on") val answeredOn: String,
    val remembrance: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** A private journal reflection. Deleted with its prayer point. */
@Entity(
    tableName = "journal_entry",
    foreignKeys = [
        ForeignKey(
            entity = PrayerPointEntity::class,
            parentColumns = ["id"],
            childColumns = ["prayer_point_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["prayer_point_id"]), Index(value = ["created_at"])],
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "prayer_point_id") val prayerPointId: Long,
    val text: String,
    @ColumnInfo(name = "prayer_day") val prayerDay: String?,
    @ColumnInfo(name = "session_type") val sessionType: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/**
 * A session that earned its contribution. The UNIQUE (prayer_day, session_type)
 * index guarantees a session can never be credited twice in a day (rule R11).
 * The cloud reflects daily engagement, so the record outlives a deleted journey.
 */
@Entity(
    tableName = "completed_session",
    foreignKeys = [
        ForeignKey(
            entity = PrayerPointEntity::class,
            parentColumns = ["id"],
            childColumns = ["prayer_point_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["prayer_day", "session_type"], unique = true), Index(value = ["prayer_point_id"])],
)
data class CompletedSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "prayer_point_id") val prayerPointId: Long?,
    @ColumnInfo(name = "prayer_day") val prayerDay: String,
    @ColumnInfo(name = "session_type") val sessionType: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "completed_at") val completedAt: Long,
)

/** A started, unfinished session, saved after every stage so it can be resumed (rule R15). */
@Entity(
    tableName = "session_progress",
    primaryKeys = ["prayer_day", "session_type"],
    foreignKeys = [
        ForeignKey(
            entity = PrayerPointEntity::class,
            parentColumns = ["id"],
            childColumns = ["prayer_point_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["prayer_point_id"])],
)
data class SessionProgressEntity(
    @ColumnInfo(name = "prayer_day") val prayerDay: String,
    @ColumnInfo(name = "session_type") val sessionType: String,
    @ColumnInfo(name = "prayer_point_id") val prayerPointId: Long?,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "is_repeat") val isRepeat: Boolean,
    /** Stages are always completed in order, so the count identifies them exactly. */
    @ColumnInfo(name = "completed_stage_count") val completedStageCount: Int,
    @ColumnInfo(name = "stillness_elapsed_ms") val stillnessElapsedMs: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** A cloud fill (plan section 3.1). The water level is always calculated from these. */
@Entity(tableName = "fill_event", indices = [Index(value = ["instant"])])
data class FillEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instant: Long,
    val level: Double,
    @ColumnInfo(name = "empty_at") val emptyAt: Long,
    @ColumnInfo(name = "prayer_day") val prayerDay: String,
    @ColumnInfo(name = "day_completion") val dayCompletion: Int,
)

/** One version of the prayer schedule. The first version has effective_from = Long.MIN_VALUE. */
@Entity(tableName = "schedule_version", indices = [Index(value = ["effective_from"])])
data class ScheduleVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "effective_from") val effectiveFrom: Long,
    @ColumnInfo(name = "morning_reminder") val morningReminder: String,
    @ColumnInfo(name = "afternoon_reminder") val afternoonReminder: String,
    @ColumnInfo(name = "evening_reminder") val eveningReminder: String,
    @ColumnInfo(name = "day_start") val dayStart: String,
)

/** A session recorded as "Not prayed" once its prayer day closed (rules R10, R16). */
@Entity(
    tableName = "missed_session",
    primaryKeys = ["prayer_day", "session_type"],
    foreignKeys = [
        ForeignKey(
            entity = PrayerPointEntity::class,
            parentColumns = ["id"],
            childColumns = ["prayer_point_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["prayer_point_id"])],
)
data class MissedSessionEntity(
    @ColumnInfo(name = "prayer_day") val prayerDay: String,
    @ColumnInfo(name = "session_type") val sessionType: String,
    @ColumnInfo(name = "prayer_point_id") val prayerPointId: Long,
    @ColumnInfo(name = "recorded_at") val recordedAt: Long,
)

/** The user's optional first name (Group A: personal). Single row, id = 1. */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "first_name") val firstName: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}

/** Small internal bookkeeping values (e.g. the last prayer day whose misses were recorded). */
@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)
