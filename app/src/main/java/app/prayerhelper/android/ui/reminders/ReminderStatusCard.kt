package app.prayerhelper.android.ui.reminders

import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhButton
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.prayerhelper.android.R
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.notifications.ReminderChannels
import app.prayerhelper.android.notifications.ReminderScheduler
import dagger.hilt.android.EntryPointAccessors

const val REMINDER_CARD_TAG = "reminder_status_card"

/** What stops reminders from working well on this phone (permission, exact timing, battery use). */
data class ReminderIssues(val needsNotifications: Boolean, val approximateTiming: Boolean) {
    val any: Boolean get() = needsNotifications || approximateTiming
}

fun reminderIssues(context: Context, scheduler: ReminderScheduler) = ReminderIssues(
    needsNotifications = !ReminderChannels.canNotify(context),
    approximateTiming = scheduler.timing() == ReminderScheduler.Timing.APPROXIMATE,
)

private val BATTERY_KILLER_BRANDS = setOf("tecno", "infinix", "itel", "samsung", "xiaomi", "redmi", "poco", "oppo", "vivo", "realme", "huawei", "honor", "oneplus")

/**
 * Explains in plain words what is needed for reminders to arrive, and asks. It shows
 * only while something needs attention, so it disappears once everything is set.
 */
@Composable
fun ReminderStatusCard() {
    val context = LocalContext.current
    val scheduler = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java).reminders()
    }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val issues = remember(refresh) { reminderIssues(context, scheduler) }
    val askForPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) context.startSafely(notificationSettings(context))
        refresh++
    }
    if (!issues.any) return

    PhCard(Modifier.fillMaxWidth().testTag(REMINDER_CARD_TAG)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.reminders_card_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            if (issues.needsNotifications) {
                Text(stringResource(R.string.reminders_need_permission), style = MaterialTheme.typography.bodyMedium)
                if (Build.VERSION.SDK_INT >= 33) {
                    PhButton(onClick = { askForPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reminders_allow))
                    }
                } else {
                    PhButton(onClick = { context.startSafely(notificationSettings(context)) }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reminders_open_settings))
                    }
                }
            }
            if (issues.approximateTiming) {
                Text(stringResource(R.string.reminders_approximate), style = MaterialTheme.typography.bodyMedium)
                PhSecondaryButton(onClick = { context.startSafely(exactAlarmSettings(context)) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.reminders_allow_exact))
                }
            }
            if (Build.MANUFACTURER.lowercase() in BATTERY_KILLER_BRANDS) {
                Text(stringResource(R.string.reminders_battery_tip), style = MaterialTheme.typography.bodySmall)
                PhSecondaryButton(onClick = { context.startSafely(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.reminders_battery_settings))
                }
            }
        }
    }
}

private fun notificationSettings(context: Context) =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

private fun exactAlarmSettings(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= 31) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }

private fun Context.startSafely(intent: Intent) {
    runCatching { startActivity(intent) }
}
