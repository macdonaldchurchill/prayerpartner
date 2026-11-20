package app.prayerhelper.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.data.backup.BackupReason
import app.prayerhelper.android.core.data.backup.BackupStatus
import app.prayerhelper.android.core.data.backup.BackupStatusStore
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Where prayer data lives and what the last device backup really contained
 * (plan section 6.3). The full Privacy & Backup screen comes later.
 */
@Composable
fun YourDataCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val status by produceState<BackupStatus?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { BackupStatusStore(context.noBackupFilesDir).read() }
    }
    PhCard(modifier.fillMaxWidth().testTag(TAG), containerColor = PrayerHelperTheme.extras.silverSurface, border = PrayerHelperTheme.extras.hairline) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.data_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.data_stored_on_phone),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = backupText(status),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(BACKUP_LINE_TAG),
            )
        }
    }
}

@Composable
private fun backupText(status: BackupStatus?): String {
    if (status == null) return stringResource(R.string.backup_none_yet)
    val time = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withZone(ZoneId.systemDefault())
        .format(status.at)
    val resource = when (status.reason) {
        BackupReason.INCLUDED_ENCRYPTED -> R.string.backup_included_encrypted
        BackupReason.INCLUDED_DEVICE_TRANSFER -> R.string.backup_included_transfer
        BackupReason.INCLUDED_TEST_ENCRYPTION -> R.string.backup_included_test
        BackupReason.EXCLUDED_ANDROID_TOO_OLD -> R.string.backup_excluded_old_android
        BackupReason.EXCLUDED_NOT_ENCRYPTED -> R.string.backup_excluded_not_encrypted
        BackupReason.EXCLUDED_USER_SWITCHED_OFF -> R.string.backup_excluded_switched_off
    }
    return stringResource(resource, time)
}

private const val TAG = "your_data_card"
const val BACKUP_LINE_TAG = "backup_status_line"
