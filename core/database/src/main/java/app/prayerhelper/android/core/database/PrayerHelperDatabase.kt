package app.prayerhelper.android.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

/**
 * The single on-device database. Its file is Group A (sensitive) data in the
 * backup design (plan section 6) and is only ever backed up under the
 * encrypted-only conditions enforced by the app's backup agent.
 *
 * Integrity rules:
 * - No destructive migration fallback is ever configured: a missing migration
 *   fails loudly instead of silently deleting prayer records.
 * - Opening a database written by a newer app version fails instead of wiping it.
 * - A corrupted file is copied to [recoveryDirectory] before Android replaces it.
 */
@Database(
    entities = [
        PrayerPointEntity::class,
        TestimonyEntity::class,
        JournalEntryEntity::class,
        CompletedSessionEntity::class,
        SessionProgressEntity::class,
        FillEventEntity::class,
        ScheduleVersionEntity::class,
        MissedSessionEntity::class,
        UserProfileEntity::class,
        AppMetaEntity::class,
    ],
    version = PrayerHelperDatabase.VERSION,
    exportSchema = true,
)
abstract class PrayerHelperDatabase : RoomDatabase() {
    abstract fun prayerPointDao(): PrayerPointDao
    abstract fun testimonyDao(): TestimonyDao
    abstract fun journalDao(): JournalDao
    abstract fun prayerRecordsDao(): PrayerRecordsDao
    abstract fun profileDao(): ProfileDao
    abstract fun metaDao(): MetaDao

    companion object {
        const val VERSION = 1
        const val FILE_NAME = "prayerhelper.db"

        /** All migrations, oldest first. Every one must have a migration test. */
        val MIGRATIONS: Array<androidx.room.migration.Migration> = emptyArray()

        /** Where copies of corrupted database files are kept (never backed up). */
        fun recoveryDirectory(context: Context): File = File(context.noBackupFilesDir, "database-recovery")

        fun open(context: Context, fileName: String = FILE_NAME): PrayerHelperDatabase =
            Room.databaseBuilder(context.applicationContext, PrayerHelperDatabase::class.java, fileName)
                .addMigrations(*MIGRATIONS)
                .openHelperFactory(CorruptionPreservingOpenHelperFactory(recoveryDirectory(context)))
                .build()

        /** In-memory database for tests. */
        fun inMemory(context: Context): PrayerHelperDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, PrayerHelperDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }
}
