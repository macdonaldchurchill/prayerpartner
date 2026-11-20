package app.prayerhelper.android.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.data.settings.UserSettings
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

const val REMINDERS_SWITCH_TAG = "reminders_switch"
fun reminderStyleTag(style: ReminderStyle) = "reminder_style_${style.name}"
fun snoozeTag(minutes: Int) = "snooze_$minutes"

/** Settings > Reminders: the off switch, Gentle or Persistent, and the snooze length. */
@Composable
fun ReminderSettingsCard() {
    val context = LocalContext.current
    val settings = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).settings()
    }
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.reminders_settings_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.reminders_on), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                    checked = current.remindersEnabled,
                    onCheckedChange = { scope.launch { settings.setRemindersEnabled(it) } },
                    modifier = Modifier.testTag(REMINDERS_SWITCH_TAG),
                )
            }
            if (current.remindersEnabled) {
                Column(Modifier.selectableGroup()) {
                    listOf(
                        ReminderStyle.PERSISTENT to R.string.reminder_style_persistent,
                        ReminderStyle.GENTLE to R.string.reminder_style_gentle,
                    ).forEach { (style, label) ->
                        Row(
                            Modifier.fillMaxWidth().selectable(
                                selected = current.reminderStyle == style,
                                onClick = { scope.launch { settings.setReminderStyle(style) } },
                                role = Role.RadioButton,
                            ).testTag(reminderStyleTag(style)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = current.reminderStyle == style, onClick = null)
                            Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 6.dp))
                        }
                    }
                }
                if (current.reminderStyle == ReminderStyle.PERSISTENT) {
                    Text(stringResource(R.string.snooze_length), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserSettings.ALLOWED_SNOOZE_MINUTES.sorted().forEach { minutes ->
                            FilterChip(
                                selected = current.snoozeMinutes == minutes,
                                onClick = { scope.launch { settings.setSnoozeMinutes(minutes) } },
                                label = { Text(stringResource(R.string.snooze_minutes, minutes)) },
                                modifier = Modifier.testTag(snoozeTag(minutes)),
                            )
                        }
                    }
                }
            }
        }
    }
}
