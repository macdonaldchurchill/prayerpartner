package app.prayerhelper.android.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.io.File

/**
 * Android's default reaction to a corrupted database file is to delete it and
 * start empty. Prayer records are too precious for that, so this wrapper first
 * copies the damaged file (and its write-ahead log) into [recoveryDirectory],
 * where it can later be examined or salvaged, and only then lets Android
 * continue. The copy lives in no-backup storage and never leaves the phone.
 */
class CorruptionPreservingOpenHelperFactory(
    private val recoveryDirectory: File,
    private val delegate: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory(),
) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val original = configuration.callback
        val preserving = object : SupportSQLiteOpenHelper.Callback(original.version) {
            override fun onConfigure(db: SupportSQLiteDatabase) = original.onConfigure(db)
            override fun onCreate(db: SupportSQLiteDatabase) = original.onCreate(db)
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onUpgrade(db, oldVersion, newVersion)
            override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                original.onDowngrade(db, oldVersion, newVersion)
            override fun onOpen(db: SupportSQLiteDatabase) = original.onOpen(db)
            override fun onCorruption(db: SupportSQLiteDatabase) {
                db.path?.let { preserveCopy(File(it)) }
                original.onCorruption(db)
            }
        }
        return delegate.create(
            SupportSQLiteOpenHelper.Configuration.builder(configuration.context)
                .name(configuration.name)
                .callback(preserving)
                .noBackupDirectory(configuration.useNoBackupDirectory)
                .allowDataLossOnRecovery(configuration.allowDataLossOnRecovery)
                .build(),
        )
    }

    private fun preserveCopy(databaseFile: File) {
        runCatching {
            val target = File(recoveryDirectory, "corrupt-${System.currentTimeMillis()}").apply { mkdirs() }
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                val file = File(databaseFile.path + suffix)
                if (file.exists()) file.copyTo(File(target, file.name), overwrite = true)
            }
        }
    }
}
