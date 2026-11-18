package app.prayerhelper.android.backup

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.core.data.backup.BackupPolicy
import app.prayerhelper.android.core.data.backup.BackupStatus
import app.prayerhelper.android.core.data.backup.BackupStatusStore
import app.prayerhelper.android.core.data.settings.SETTINGS_STORE_NAME
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.data.settings.createSettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import java.io.File
import java.time.Instant
import kotlinx.coroutines.runBlocking

/**
 * Decides, at the moment Android backs the app up, exactly which files leave the
 * phone (decision D18, plan section 6).
 *
 * - Settings (Group B, nothing personal) are always included.
 * - The prayer database (Group A) is included ONLY when [BackupPolicy] allows it:
 *   the user has not switched it off AND the backup is end-to-end encrypted or a
 *   direct transfer to the user's new phone. Android 8 cannot tell us, so it is
 *   always left out there.
 * - Everything else (caches, no-backup folder, recovery copies) is never included.
 *
 * The outcome is written to the no-backup folder so Settings can show the truth.
 * Android runs this in a restricted process without the app's normal start-up,
 * so it uses no dependency injection.
 */
class PrayerBackupAgent : BackupAgent() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        val sdk = Build.VERSION.SDK_INT
        // Android 9 (API 28) is the first version that says whether a backup is encrypted.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) data.transportFlags else null
        // If the setting cannot be read for any reason, assume "no" (the safe answer).
        val settingsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val userAllows = try {
            runBlocking {
                SettingsRepository(createSettingsDataStore(applicationContext, settingsScope)).current().includePrayerDataInBackup
            }
        } catch (_: Exception) {
            false
        } finally {
            settingsScope.cancel()
        }
        // Release builds accept only Android's real encryption signal.
        val decision = BackupPolicy.decide(sdk, flags, userAllows, acceptTestEncryption = BuildConfig.DEBUG)

        val written = mutableListOf<String>()
        val settingsFile = File(filesDir, "datastore/$SETTINGS_STORE_NAME.preferences_pb")
        if (settingsFile.exists()) {
            fullBackupFile(settingsFile, data)
            written += settingsFile.name
        }

        if (decision.includePrayerData) {
            val database = getDatabasePath(PrayerHelperDatabase.FILE_NAME)
            if (database.exists()) {
                checkpoint(database)
                fullBackupFile(database, data)
                written += database.name
                // If the checkpoint could not complete, the log still holds recent
                // changes: include it so the copy is complete and consistent.
                val wal = File(database.path + "-wal")
                if (wal.exists() && wal.length() > 0) {
                    fullBackupFile(wal, data)
                    written += wal.name
                }
            }
        }

        BackupStatusStore(noBackupFilesDir).write(
            BackupStatus(Instant.now(), sdk, flags, decision.includePrayerData, decision.reason, written),
        )
        Log.i(TAG, "Backup: prayer data ${if (decision.includePrayerData) "included" else "not included"} (${decision.reason})")
    }

    override fun onRestoreFinished() {
        // Start-up checks (integrity, one active prayer point) run on the next launch.
        BackupStatusStore(noBackupFilesDir).markRestored(Instant.now())
    }

    /** Moves all committed changes from the write-ahead log into the main database file. */
    private fun checkpoint(database: File) {
        runCatching {
            SQLiteDatabase.openDatabase(
                database.path,
                null,
                SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING,
            ).use { db -> db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() } }
        }.onFailure { Log.w(TAG, "Checkpoint before backup failed; including the log file instead", it) }
    }

    // Key/value backup is not used: everything goes through full backup above.
    override fun onBackup(oldState: ParcelFileDescriptor?, data: BackupDataOutput?, newState: ParcelFileDescriptor?) = Unit
    override fun onRestore(data: BackupDataInput?, appVersionCode: Int, newState: ParcelFileDescriptor?) = Unit

    private companion object {
        const val TAG = "PrayerBackup"
    }
}
