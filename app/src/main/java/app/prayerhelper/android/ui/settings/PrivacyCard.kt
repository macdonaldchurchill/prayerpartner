package app.prayerhelper.android.ui.settings

import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhButton
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.applock.AppLock
import app.prayerhelper.android.core.data.export.ExportCodec
import app.prayerhelper.android.core.data.export.ImportResult
import app.prayerhelper.android.core.data.settings.UserSettings
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.dnd.DoNotDisturb
import app.prayerhelper.android.ui.YourDataCard
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val BACKUP_SWITCH_TAG = "backup_switch"
const val APP_LOCK_SWITCH_TAG = "app_lock_switch"
const val DND_SWITCH_TAG = "dnd_switch"
const val EXPORT_BUTTON_TAG = "export_button"
const val IMPORT_BUTTON_TAG = "import_button"
const val ERASE_BUTTON_TAG = "erase_button"
const val PASSPHRASE_TAG = "passphrase"
const val PASSPHRASE_AGAIN_TAG = "passphrase_again"
const val PASSPHRASE_CONTINUE_TAG = "passphrase_continue"
const val TRANSFER_MESSAGE_TAG = "transfer_message"
const val ERASE_CONFIRM_TAG = "erase_confirm"
const val IMPORT_CONFIRM_TAG = "import_confirm"

private enum class Step { NONE, EXPORT_PASSPHRASE, IMPORT_PASSPHRASE, ERASE }

/**
 * Privacy and backup: where the data lives and what the last device backup contained, the backup
 * switch, the encrypted export and import, the app lock, Do Not Disturb, and deleting everything.
 */
@Composable
fun PrivacyCard() {
    val context = LocalContext.current
    val data = remember(context) { EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java) }
    val settings = data.settings()
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    val dnd = remember(context) { DoNotDisturb(context) }

    var step by remember { mutableStateOf(Step.NONE) }
    var passphrase by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var importBytes by remember { mutableStateOf<ByteArray?>(null) }
    var importResult by remember { mutableStateOf<ImportResult?>(null) }
    var lockMessage by remember { mutableStateOf<String?>(null) }
    var pendingLockChange by remember { mutableStateOf<Boolean?>(null) }

    fun close() { step = Step.NONE; passphrase = ""; again = ""; importBytes = null }

    // ---- Export: passphrase, then the file picker, then write ----
    val savedText = stringResource(R.string.transfer_exported)
    val saveFailed = stringResource(R.string.transfer_export_failed)
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val chars = passphrase.toCharArray()
        if (uri == null) { close(); return@rememberLauncherForActivityResult }
        scope.launch(Dispatchers.Main) {
            message = runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = data.dataTransfer().export(chars)
                    context.contentResolver.openOutputStream(uri, "w")!!.use { it.write(bytes) }
                }
                savedText
            }.getOrElse { saveFailed }
            close()
        }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.Main) {
            importBytes = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openInputStream(uri)!!.use { it.readBytes() } }.getOrNull() }
            if (importBytes == null) message = saveFailed else step = Step.IMPORT_PASSPHRASE
        }
    }

    // ---- App lock: confirm with the phone's own lock before changing it ----
    val unlockResult = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val wanted = pendingLockChange
        pendingLockChange = null
        if (wanted != null && result.resultCode == android.app.Activity.RESULT_OK) {
            scope.launch { settings.setAppLockEnabled(wanted); AppLock.unlock() }
        }
    }
    val lockTitle = stringResource(R.string.lock_prompt_title)
    val lockDescription = stringResource(R.string.lock_prompt_description)
    val needsSecure = stringResource(R.string.settings_lock_needs_secure)

    SettingsSection(stringResource(R.string.settings_privacy_title)) {
        YourDataCard()
        SettingSwitchRow(stringResource(R.string.settings_backup_switch), current.includePrayerDataInBackup, BACKUP_SWITCH_TAG) {
            scope.launch { settings.setIncludePrayerDataInBackup(it) }
        }
        SettingSwitchRow(stringResource(R.string.settings_lock_switch), current.appLockEnabled, APP_LOCK_SWITCH_TAG) { wanted ->
            val intent = AppLock.unlockIntent(context, lockTitle, lockDescription)
            if (intent == null || !AppLock.isDeviceSecure(context)) {
                lockMessage = needsSecure
            } else {
                lockMessage = null; pendingLockChange = wanted; unlockResult.launch(intent)
            }
        }
        lockMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        SettingSwitchRow(stringResource(R.string.settings_dnd_switch), current.dndDuringSessions, DND_SWITCH_TAG) {
            scope.launch { settings.setDndDuringSessions(it) }
        }
        if (current.dndDuringSessions && !dnd.hasAccess()) {
            Text(stringResource(R.string.settings_dnd_needs_access), style = MaterialTheme.typography.bodySmall)
            PhSecondaryButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) } }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_dnd_open))
            }
        }
        Text(stringResource(R.string.transfer_title), style = MaterialTheme.typography.labelLarge, color = PrayerHelperTheme.extras.accentText)
        Text(stringResource(R.string.transfer_note), style = MaterialTheme.typography.bodySmall)
        PhButton(onClick = { message = null; importResult = null; step = Step.EXPORT_PASSPHRASE }, Modifier.fillMaxWidth().testTag(EXPORT_BUTTON_TAG)) {
            Text(stringResource(R.string.transfer_export))
        }
        PhSecondaryButton(onClick = { message = null; importResult = null; openFile.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().testTag(IMPORT_BUTTON_TAG)) {
            Text(stringResource(R.string.transfer_import))
        }
        val resultText = when (val r = importResult) {
            is ImportResult.Imported -> stringResource(R.string.transfer_imported, r.prayerPoints, r.journalEntries)
            ImportResult.WrongPassphrase -> stringResource(R.string.transfer_wrong_passphrase)
            ImportResult.NotAnExport -> stringResource(R.string.transfer_not_export)
            is ImportResult.Unsupported -> stringResource(R.string.transfer_unsupported, r.reason)
            null -> null
        }
        (resultText ?: message)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag(TRANSFER_MESSAGE_TAG)) }
        PhSecondaryButton(onClick = { step = Step.ERASE }, Modifier.fillMaxWidth().testTag(ERASE_BUTTON_TAG)) {
            Text(stringResource(R.string.erase_button), color = MaterialTheme.colorScheme.error)
        }
    }

    val mismatch = stringResource(R.string.transfer_passphrase_mismatch)
    val tooShort = stringResource(R.string.transfer_passphrase_short)
    when (step) {
        Step.NONE -> Unit
        Step.EXPORT_PASSPHRASE -> AlertDialog(
            onDismissRequest = ::close,
            title = { Text(stringResource(R.string.transfer_export)) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.transfer_passphrase_warning), style = MaterialTheme.typography.bodyMedium)
                    PassphraseField(stringResource(R.string.transfer_passphrase), passphrase, PASSPHRASE_TAG) { passphrase = it }
                    PassphraseField(stringResource(R.string.transfer_passphrase_again), again, PASSPHRASE_AGAIN_TAG) { again = it }
                    val problem = when {
                        passphrase.isNotEmpty() && passphrase.length < ExportCodec.MIN_PASSPHRASE_LENGTH -> tooShort
                        again.isNotEmpty() && again != passphrase -> mismatch
                        else -> null
                    }
                    problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                PhTextButton(
                    enabled = passphrase.length >= ExportCodec.MIN_PASSPHRASE_LENGTH && passphrase == again,
                    onClick = { createFile.launch("prayerhelper-${LocalDate.now()}.prayerhelper") },
                    modifier = Modifier.testTag(PASSPHRASE_CONTINUE_TAG),
                ) { Text(stringResource(R.string.transfer_continue)) }
            },
            dismissButton = { PhTextButton(onClick = ::close) { Text(stringResource(R.string.action_cancel)) } },
        )
        Step.IMPORT_PASSPHRASE -> {
            AlertDialog(
                onDismissRequest = ::close,
                title = { Text(stringResource(R.string.transfer_import)) },
                text = {
                    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.transfer_import_warning), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Text(stringResource(R.string.transfer_enter_passphrase), style = MaterialTheme.typography.bodyMedium)
                        PassphraseField(stringResource(R.string.transfer_passphrase), passphrase, PASSPHRASE_TAG) { passphrase = it }
                    }
                },
                confirmButton = {
                    PhTextButton(
                        enabled = passphrase.isNotEmpty(),
                        onClick = {
                            val bytes = importBytes ?: return@PhTextButton
                            val chars = passphrase.toCharArray()
                            scope.launch(Dispatchers.Main) {
                                val result = withContext(Dispatchers.IO) { data.dataTransfer().import(bytes, chars) }
                                importResult = result
                                message = null
                                close()
                            }
                        },
                        modifier = Modifier.testTag(IMPORT_CONFIRM_TAG),
                    ) { Text(stringResource(R.string.transfer_import_confirm)) }
                },
                dismissButton = { PhTextButton(onClick = ::close) { Text(stringResource(R.string.action_cancel)) } },
            )
        }
        Step.ERASE -> AlertDialog(
            onDismissRequest = ::close,
            title = { Text(stringResource(R.string.erase_title)) },
            text = { Text(stringResource(R.string.erase_body)) },
            confirmButton = {
                PhTextButton(
                    onClick = { scope.launch(Dispatchers.Main) { withContext(Dispatchers.IO) { data.dataTransfer().eraseEverything() }; close() } },
                    modifier = Modifier.testTag(ERASE_CONFIRM_TAG),
                ) { Text(stringResource(R.string.erase_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { PhTextButton(onClick = ::close) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun PassphraseField(label: String, value: String, tag: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        shape = MaterialTheme.shapes.medium,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

