package app.prayerhelper.android.core.data.backup

/** Why prayer data (Group A) was or was not included in a backup (plan section 6.3). */
enum class BackupReason {
    /** Android 9+ backup transport reported client-side (end-to-end) encryption. */
    INCLUDED_ENCRYPTED,

    /** Direct transfer to the user's own new phone. */
    INCLUDED_DEVICE_TRANSFER,

    /** Android 8.x cannot report whether a backup is encrypted. */
    EXCLUDED_ANDROID_TOO_OLD,

    /** The backup is not end-to-end encrypted (e.g. no screen lock, or the service does not say). */
    EXCLUDED_NOT_ENCRYPTED,

    /** The user switched off "Include prayer data in device backup". */
    EXCLUDED_USER_SWITCHED_OFF,
}

data class BackupDecision(val includePrayerData: Boolean, val reason: BackupReason) {
    /** Group B (preferences, nothing personal) is always included. */
    val includePreferences: Boolean get() = true
}

/**
 * The encrypted-only backup rule (decision D18, plan section 6). Pure logic, so
 * every combination is unit-tested.
 *
 * Prayer data is included ONLY if the user allows it AND either the transport
 * reports end-to-end encryption or it is a direct device-to-device transfer.
 * In every other case, including any unknown situation, it is left out.
 */
object BackupPolicy {
    /** Same value as android.app.backup.BackupAgent.FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED (API 28). */
    const val FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED = 1

    /** Same value as android.app.backup.BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER (API 28). */
    const val FLAG_DEVICE_TO_DEVICE_TRANSFER = 2

    /** Android 9: the first version that tells apps whether a backup is encrypted. */
    const val FIRST_SDK_WITH_TRANSPORT_FLAGS = 28

    fun decide(sdkInt: Int, transportFlags: Int?, userAllowsPrayerData: Boolean): BackupDecision = when {
        !userAllowsPrayerData -> BackupDecision(false, BackupReason.EXCLUDED_USER_SWITCHED_OFF)
        sdkInt < FIRST_SDK_WITH_TRANSPORT_FLAGS || transportFlags == null ->
            BackupDecision(false, BackupReason.EXCLUDED_ANDROID_TOO_OLD)
        transportFlags and FLAG_DEVICE_TO_DEVICE_TRANSFER != 0 ->
            BackupDecision(true, BackupReason.INCLUDED_DEVICE_TRANSFER)
        transportFlags and FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED != 0 ->
            BackupDecision(true, BackupReason.INCLUDED_ENCRYPTED)
        else -> BackupDecision(false, BackupReason.EXCLUDED_NOT_ENCRYPTED)
    }
}
