package app.prayerhelper.android.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** The Snooze and "Dismiss for today" buttons on a Persistent reminder. */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = runCatching { SessionType.valueOf(intent.getStringExtra(ReminderReceiver.EXTRA_TYPE).orEmpty()) }.getOrNull() ?: return
        val action = intent.action ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(context.applicationContext, type, action)
            } finally {
                pending.finish()
            }
        }
    }

    internal suspend fun handle(context: Context, type: SessionType, action: String) {
        val scheduler = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java).reminders()
        when (action) {
            ACTION_SNOOZE -> scheduler.snooze(type)
            ACTION_DISMISS -> scheduler.dismissToday(type)
            else -> return
        }
        context.getSystemService(NotificationManager::class.java).cancel(ReminderReceiver.NOTIFICATION_ID_BASE + type.ordinal)
    }

    companion object {
        const val ACTION_SNOOZE = "app.prayerhelper.android.action.SNOOZE"
        const val ACTION_DISMISS = "app.prayerhelper.android.action.DISMISS_TODAY"
    }
}
