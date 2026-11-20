package app.prayerhelper.android.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.settings.UserSettings
import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

fun aiModeTag(mode: AiMode) = "ai_mode_${mode.name}"
const val AI_CONSENT_ALLOW_TAG = "ai_consent_allow"
const val AI_UNAVAILABLE_TAG = "ai_unavailable"

/**
 * Settings > AI prayers. AI is off by default; turning it on needs an explicit choice and a plain
 * statement of what is sent (decision D13). In a build without AI the card only says so.
 */
@Composable
fun AiCard(aiAvailable: Boolean = BuildConfig.AI_BUILD) {
    val context = LocalContext.current
    val settings = remember(context) { EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).settings() }
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf<AiMode?>(null) }

    SettingsSection(stringResource(R.string.ai_title)) {
        if (!aiAvailable) {
            Text(stringResource(R.string.ai_unavailable), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag(AI_UNAVAILABLE_TAG))
            return@SettingsSection
        }
        Text(stringResource(R.string.ai_intro), style = MaterialTheme.typography.bodyMedium)
        Column(Modifier.selectableGroup()) {
            listOf(
                AiMode.OFF to R.string.ai_mode_off,
                AiMode.THEME_ONLY to R.string.ai_mode_theme,
                AiMode.REQUEST_TEXT to R.string.ai_mode_request,
            ).forEach { (mode, label) ->
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        .selectable(
                            selected = current.aiMode == mode,
                            onClick = { if (mode == AiMode.OFF) scope.launch { settings.setAiMode(AiMode.OFF) } else if (current.aiMode != mode) asking = mode },
                            role = Role.RadioButton,
                        ).testTag(aiModeTag(mode)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = current.aiMode == mode, onClick = null)
                    Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp))
                }
            }
        }
        Text(stringResource(R.string.ai_never_sent), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }

    asking?.let { mode ->
        AlertDialog(
            onDismissRequest = { asking = null },
            title = { Text(stringResource(R.string.ai_consent_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(if (mode == AiMode.REQUEST_TEXT) R.string.ai_consent_request else R.string.ai_consent_theme), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.ai_consent_never), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { scope.launch { settings.setAiMode(mode) }; asking = null }, Modifier.testTag(AI_CONSENT_ALLOW_TAG)) {
                    Text(stringResource(R.string.ai_consent_allow))
                }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
