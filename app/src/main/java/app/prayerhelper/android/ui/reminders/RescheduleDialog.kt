package app.prayerhelper.android.ui.reminders

import app.prayerhelper.android.core.designsystem.PhTextButton
import androidx.compose.foundation.layout.Column
import app.prayerhelper.android.core.designsystem.PhAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.notifications.RescheduleResult
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val RESCHEDULE_CONFIRM_TAG = "reschedule_confirm"

/** "Reschedule (today)": choose a later time today for the reminder (opened from the notification). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RescheduleDialog(type: SessionType, onDone: () -> Unit) {
    val context = LocalContext.current
    val scheduler = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).reminders()
    }
    val scope = rememberCoroutineScope()
    val now = remember { LocalTime.now() }
    val picker = rememberTimePickerState(initialHour = (now.hour + 1) % 24, initialMinute = now.minute, is24Hour = android.text.format.DateFormat.is24HourFormat(context))
    var refused by remember { mutableStateOf(false) }
    PhAlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.reschedule_title, stringResource(type.labelRes()))) },
        text = {
            Column {
                TimePicker(state = picker)
                if (refused) Text(stringResource(R.string.reschedule_later_today), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            PhTextButton(
                onClick = {
                    scope.launch(Dispatchers.Main) {
                        when (scheduler.rescheduleToday(type, LocalTime.of(picker.hour, picker.minute))) {
                            RescheduleResult.SCHEDULED -> onDone()
                            RescheduleResult.NOT_LATER_TODAY -> refused = true
                        }
                    }
                },
                modifier = androidx.compose.ui.Modifier.testTag(RESCHEDULE_CONFIRM_TAG),
            ) { Text(stringResource(R.string.reschedule_confirm)) }
        },
        dismissButton = { PhTextButton(onClick = onDone) { Text(stringResource(R.string.action_cancel)) } },
    )
}

