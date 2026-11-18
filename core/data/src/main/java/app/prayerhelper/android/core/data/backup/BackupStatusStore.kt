package app.prayerhelper.android.core.data.backup

import java.io.File
import java.time.Instant
import java.util.Properties

/** What the last device backup actually contained (shown in Settings, plan section 6.3). */
data class BackupStatus(
    val at: Instant,
    val sdkInt: Int,
    val transportFlags: Int?,
    val includedPrayerData: Boolean,
    val reason: BackupReason,
    val filesWritten: List<String>,
)

/**
 * Keeps the last backup result and the "restored from backup" marker in the
 * app's no-backup folder (Group C): these records are never backed up themselves.
 */
class BackupStatusStore(noBackupDirectory: File) {
    private val directory = File(noBackupDirectory, "backup").apply { mkdirs() }
    private val statusFile = File(directory, "last-backup.properties")
    private val restoredFile = File(directory, "restored.properties")

    @Synchronized
    fun write(status: BackupStatus) {
        val properties = Properties().apply {
            setProperty("at", status.at.toString())
            setProperty("sdk", status.sdkInt.toString())
            status.transportFlags?.let { setProperty("flags", it.toString()) }
            setProperty("includedPrayerData", status.includedPrayerData.toString())
            setProperty("reason", status.reason.name)
            setProperty("files", status.filesWritten.joinToString(","))
        }
        writeAtomically(statusFile, properties)
    }

    @Synchronized
    fun read(): BackupStatus? = runCatching {
        if (!statusFile.exists()) return null
        val p = Properties().apply { statusFile.inputStream().use { load(it) } }
        BackupStatus(
            at = Instant.parse(p.getProperty("at")),
            sdkInt = p.getProperty("sdk").toInt(),
            transportFlags = p.getProperty("flags")?.toInt(),
            includedPrayerData = p.getProperty("includedPrayerData").toBoolean(),
            reason = BackupReason.valueOf(p.getProperty("reason")),
            filesWritten = p.getProperty("files").orEmpty().split(",").filter { it.isNotEmpty() },
        )
    }.getOrNull()

    @Synchronized
    fun clear() {
        statusFile.delete()
    }

    /** Called when Android finishes restoring this app's data from a backup. */
    @Synchronized
    fun markRestored(at: Instant) {
        writeAtomically(restoredFile, Properties().apply { setProperty("at", at.toString()) })
    }

    /** Returns when a restore happened (and forgets it), so start-up checks run once. */
    @Synchronized
    fun consumeRestoredMarker(): Instant? {
        if (!restoredFile.exists()) return null
        val at = runCatching {
            Properties().apply { restoredFile.inputStream().use { load(it) } }.getProperty("at")?.let(Instant::parse)
        }.getOrNull()
        restoredFile.delete()
        return at ?: Instant.EPOCH
    }

    private fun writeAtomically(target: File, properties: Properties) {
        val temp = File(target.parentFile, target.name + ".tmp")
        temp.outputStream().use { out ->
            properties.store(out, null)
            out.fd.sync()
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }
}
