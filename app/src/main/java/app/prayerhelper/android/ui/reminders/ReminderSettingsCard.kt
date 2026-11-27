package app.prayerhelper.android.ui.reminders

import app.prayerhelper.android.core.designsystem.PhCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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

/** The Reminders row of the main Settings card: a bell, the label and the switch that turns every reminder on or off. */
@Composable
fun ReminderToggleCard() {
    val context = LocalContext.current
    val settings = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).settings()
    }
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            app.prayerhelper.android.ui.settings.SettingSwitchRow(
                stringResource(R.string.reminders_settings_title), current.remindersEnabled, REMINDERS_SWITCH_TAG,
                icon = app.prayerhelper.android.core.designsystem.PhIcons.Bell,
            ) { scope.launch { settings.setRemindersEnabled(it) } }
        }
    }
}

/** Settings > Reminder options: Gentle or Persistent, and the snooze length (shown while reminders are on). */
@Composable
fun ReminderSettingsCard() {
    val context = LocalContext.current
    val settings = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).settings()
    }
    val current by settings.settings.collectAsState(initial = UserSettings())
    val scope = rememberCoroutineScope()
    if (!current.remindersEnabled) return
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.reminder_options_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ReminderStyle.PERSISTENT to R.string.reminder_style_persistent,
                    ReminderStyle.GENTLE to R.string.reminder_style_gentle,
                ).forEach { (style, label) ->
                    app.prayerhelper.android.ui.settings.SelectableRow(
                        stringResource(label), current.reminderStyle == style, reminderStyleTag(style),
                    ) { scope.launch { settings.setReminderStyle(style) } }
                }
            }
            if (current.reminderStyle == ReminderStyle.PERSISTENT) {
                Text(stringResource(R.string.snooze_length), style = MaterialTheme.typography.labelLarge)
                val minutes = UserSettings.ALLOWED_SNOOZE_MINUTES.sorted()
                app.prayerhelper.android.core.designsystem.PhSegmented(
                    options = minutes.map { stringResource(R.string.snooze_minutes, it) },
                    selectedIndex = minutes.indexOf(current.snoozeMinutes),
                    onSelect = { scope.launch { settings.setSnoozeMinutes(minutes[it]) } },
                    tags = minutes.map { snoozeTag(it) },
                )
            }
        }
    }
}
