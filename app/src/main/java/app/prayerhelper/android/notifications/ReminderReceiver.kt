package app.prayerhelper.android.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.prayerhelper.android.MainActivity
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shows a Gentle reminder when its alarm fires, unless that session has already been
 * prayed or is being prayed right now (the app's notifications stay quiet during a
 * session, decision D16). Then sets the next reminder.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val type = runCatching { SessionType.valueOf(intent.getStringExtra(EXTRA_TYPE).orEmpty()) }.getOrNull() ?: return
        val isTest = intent.getBooleanExtra(EXTRA_TEST, false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                deliver(context.applicationContext, type, isTest)
            } catch (error: Exception) {
                android.util.Log.e("Reminders", "Could not show the reminder", error)
            } finally {
                pending.finish()
            }
        }
    }

    /** Shows the reminder unless it should stay quiet, then sets the next one. */
    internal suspend fun deliver(context: Context, type: SessionType, isTest: Boolean) {
        val data = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
        val status = data.prayerDays().summaryNow().sessionStatuses[type]
        if (shouldShow(status, isTest) && ReminderChannels.canNotify(context)) show(context, type)
        data.reminders().reschedule()
    }

    private fun show(context: Context, type: SessionType) {
        ReminderChannels.create(context)
        val open = PendingIntent.getActivity(
            context,
            type.ordinal,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val name = context.getString(type.labelRes())
        val notification = NotificationCompat.Builder(context, ReminderChannels.GENTLE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.reminder_title, name))
            .setContentText(context.getString(R.string.reminder_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID_BASE + type.ordinal, notification)
    }

    companion object {
        /** No reminder for a session already prayed or being prayed now (decision D16). Test reminders always show. */
        fun shouldShow(status: SessionStatus?, isTest: Boolean): Boolean =
            isTest || (status != SessionStatus.COMPLETED && status != SessionStatus.IN_PROGRESS)

        const val ACTION_REMIND = "app.prayerhelper.android.action.REMIND"
        const val EXTRA_TYPE = "type"
        const val EXTRA_AT = "at"
        const val EXTRA_TEST = "test"
        const val NOTIFICATION_ID_BASE = 4100
    }
}
