package app.prayerhelper.android.core.data

import android.app.backup.BackupAgent
import app.prayerhelper.android.core.data.backup.BackupPolicy
import app.prayerhelper.android.core.data.backup.BackupReason
import app.prayerhelper.android.core.data.backup.BackupStatus
import app.prayerhelper.android.core.data.backup.BackupStatusStore
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The encrypted-only backup rule (plan section 6.3), every combination. */
class BackupPolicyTest {

    @get:Rule val folder = TemporaryFolder()

    private val encrypted = BackupPolicy.FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED
    private val transfer = BackupPolicy.FLAG_DEVICE_TO_DEVICE_TRANSFER

    @Test
    fun `our flag values are Android's own`() {
        assertEquals(BackupAgent.FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED, BackupPolicy.FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED)
        assertEquals(BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER, BackupPolicy.FLAG_DEVICE_TO_DEVICE_TRANSFER)
    }

    @Test
    fun `Android 8_0 and 8_1 never include prayer data`() {
        for (sdk in 26..27) for (flags in listOf(null, 0, encrypted, transfer, encrypted or transfer)) {
            val decision = BackupPolicy.decide(sdk, flags, userAllowsPrayerData = true)
            assertFalse("sdk $sdk flags $flags", decision.includePrayerData)
            assertEquals(BackupReason.EXCLUDED_ANDROID_TOO_OLD, decision.reason)
        }
    }

    @Test
    fun `Android 9 and later include prayer data only when encrypted or a direct transfer`() {
        for (sdk in listOf(28, 29, 30, 31, 33, 34, 35, 36)) {
            assertEquals(BackupReason.EXCLUDED_NOT_ENCRYPTED, BackupPolicy.decide(sdk, 0, true).reason)
            assertFalse(BackupPolicy.decide(sdk, 0, true).includePrayerData)
            assertEquals(BackupReason.INCLUDED_ENCRYPTED, BackupPolicy.decide(sdk, encrypted, true).reason)
            assertTrue(BackupPolicy.decide(sdk, encrypted, true).includePrayerData)
            assertEquals(BackupReason.INCLUDED_DEVICE_TRANSFER, BackupPolicy.decide(sdk, transfer, true).reason)
            assertTrue(BackupPolicy.decide(sdk, transfer, true).includePrayerData)
            // Unknown flags only: not encrypted.
            assertFalse(BackupPolicy.decide(sdk, 0x40, true).includePrayerData)
            // Flags unavailable for some reason: treated as unsafe.
            assertFalse(BackupPolicy.decide(sdk, null, true).includePrayerData)
        }
    }

    @Test
    fun `release builds never treat Android's test-only encryption flag as encryption`() {
        val fake = BackupPolicy.FLAG_FAKE_CLIENT_SIDE_ENCRYPTION_ENABLED
        for (sdk in listOf(28, 31, 34, 36)) {
            val release = BackupPolicy.decide(sdk, fake, userAllowsPrayerData = true, acceptTestEncryption = false)
            assertFalse(release.includePrayerData)
            assertEquals(BackupReason.EXCLUDED_NOT_ENCRYPTED, release.reason)
            assertFalse(BackupPolicy.decide(sdk, fake, true).includePrayerData) // the default is strict
        }
    }

    @Test
    fun `debug builds accept the test flag only on Android 9+ and only if the user allows it`() {
        val fake = BackupPolicy.FLAG_FAKE_CLIENT_SIDE_ENCRYPTION_ENABLED
        assertEquals(
            BackupReason.INCLUDED_TEST_ENCRYPTION,
            BackupPolicy.decide(28, fake, userAllowsPrayerData = true, acceptTestEncryption = true).reason,
        )
        assertFalse(BackupPolicy.decide(27, fake, true, acceptTestEncryption = true).includePrayerData)
        assertFalse(BackupPolicy.decide(34, fake, false, acceptTestEncryption = true).includePrayerData)
        assertEquals(1 shl 31, fake)
    }

    @Test
    fun `the user's switch turns prayer data off in every case`() {
        for (sdk in listOf(26, 28, 34)) for (flags in listOf(null, 0, encrypted, transfer, encrypted or transfer, Int.MIN_VALUE)) {
            val decision = BackupPolicy.decide(sdk, flags, userAllowsPrayerData = false, acceptTestEncryption = true)
            assertFalse(decision.includePrayerData)
            assertEquals(BackupReason.EXCLUDED_USER_SWITCHED_OFF, decision.reason)
        }
    }

    @Test
    fun `preferences are always included because they hold nothing personal`() {
        for (sdk in listOf(26, 28, 34)) for (allowed in listOf(true, false)) {
            assertTrue(BackupPolicy.decide(sdk, 0, allowed).includePreferences)
        }
    }

    @Test
    fun `the backup status and restore marker are saved and read back`() {
        val store = BackupStatusStore(folder.root)
        assertNull(store.read())
        val status = BackupStatus(Instant.parse("2026-11-18T10:00:00Z"), 34, 0, false, BackupReason.EXCLUDED_NOT_ENCRYPTED, listOf("settings.preferences_pb"))
        store.write(status)
        assertEquals(status, BackupStatusStore(folder.root).read())
        store.clear()
        assertNull(store.read())

        assertNull(store.consumeRestoredMarker())
        store.markRestored(Instant.parse("2026-11-18T11:00:00Z"))
        assertEquals(Instant.parse("2026-11-18T11:00:00Z"), store.consumeRestoredMarker())
        assertNull("the marker is consumed once", store.consumeRestoredMarker())
    }

    @Test
    fun `a damaged status file reads as no status`() {
        val store = BackupStatusStore(folder.root)
        java.io.File(folder.root, "backup/last-backup.properties").writeText("at=not-a-time\nsdk=x")
        assertNull(store.read())
    }
}
