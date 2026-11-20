package app.prayerhelper.android.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.prayerhelper.android.MainActivity
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.settings.ReminderStyle
import app.prayerhelper.android.core.domain.SessionStatus
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shows a prayer reminder when its alarm fires, unless that session has been prayed, is on screen
 * now, or was dismissed for today. In Persistent style the reminder comes back up to three times,
 * ten minutes apart, and offers Snooze, Reschedule and Dismiss for today. A session left unfinished
 * gets one follow-up. Then the next scheduled reminder is set.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val type = runCatching { SessionType.valueOf(intent.getStringExtra(EXTRA_TYPE).orEmpty()) }.getOrNull() ?: return
        val kind = runCatching { ReminderKind.valueOf(intent.getStringExtra(EXTRA_KIND).orEmpty()) }.getOrDefault(ReminderKind.REMIND)
        val index = intent.getIntExtra(EXTRA_INDEX, 0)
        val isTest = intent.getBooleanExtra(EXTRA_TEST, false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                deliver(context.applicationContext, type, isTest, kind, index)
            } catch (error: Exception) {
                android.util.Log.e("Reminders", "Could not show the reminder", error)
            } finally {
                pending.finish()
            }
        }
    }

    /** Shows the reminder unless it should stay quiet, then sets what comes next. */
    internal suspend fun deliver(
        context: Context,
        type: SessionType,
        isTest: Boolean,
        kind: ReminderKind = ReminderKind.REMIND,
        index: Int = 0,
    ) {
        val data = EntryPointAccessors.fromApplication(context, DataEntryPoint::class.java)
        val settings = data.settings().current()
        val scheduler = data.reminders()
        if (!settings.remindersEnabled && !isTest) {
            scheduler.reschedule() // clears everything
            return
        }
        val status = data.prayerDays().summaryNow().sessionStatuses[type]
        val dismissed = scheduler.isDismissedToday(type)
        val persistent = settings.reminderStyle == ReminderStyle.PERSISTENT
        val shown = decide(kind, status, persistent, dismissed, ActiveSession.open, isTest)
        val channel = ReminderChannels.channelFor(settings.reminderStyle)
        if (shown && ReminderChannels.canNotify(context, channel)) {
            show(context, type, kind, persistent, settings.snoozeMinutes)
        }
        if (shown && persistent && kind != ReminderKind.FOLLOW_UP && index < ReminderScheduler.MAX_REALERTS) {
            scheduler.scheduleNudge(type, ReminderKind.REALERT, index + 1, ReminderScheduler.REALERT_EVERY)
        }
        if (kind == ReminderKind.REMIND) scheduler.reschedule()
    }

    private fun show(context: Context, type: SessionType, kind: ReminderKind, persistent: Boolean, snoozeMinutes: Int) {
        ReminderChannels.create(context)
        val name = context.getString(type.labelRes())
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(
            context, type.ordinal,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            flags,
        )
        val builder = NotificationCompat.Builder(context, ReminderChannels.channelFor(if (persistent) ReminderStyle.PERSISTENT else ReminderStyle.GENTLE))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(if (kind == ReminderKind.FOLLOW_UP) R.string.followup_title else R.string.reminder_title, name))
            .setContentText(context.getString(if (kind == ReminderKind.FOLLOW_UP) R.string.followup_text else R.string.reminder_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (persistent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
        if (persistent && kind != ReminderKind.FOLLOW_UP) {
            fun action(name: String, code: Int) = PendingIntent.getBroadcast(
                context, code + type.ordinal,
                Intent(context, ReminderActionReceiver::class.java).setAction(name).putExtra(EXTRA_TYPE, type.name),
                flags,
            )
            val reschedule = PendingIntent.getActivity(
                context, 600 + type.ordinal,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(EXTRA_RESCHEDULE, type.name),
                flags,
            )
            builder
                .addAction(0, context.getString(R.string.action_snooze, snoozeMinutes), action(ReminderActionReceiver.ACTION_SNOOZE, 100))
                .addAction(0, context.getString(R.string.action_reschedule), reschedule)
                .addAction(0, context.getString(R.string.action_dismiss_today), action(ReminderActionReceiver.ACTION_DISMISS, 200))
        }
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID_BASE + type.ordinal, builder.build())
    }

    companion object {
        /** No reminder for a session already prayed or being prayed now (decision D16). Test reminders always show. */
        fun shouldShow(status: SessionStatus?, isTest: Boolean): Boolean =
            isTest || (status != SessionStatus.COMPLETED && status != SessionStatus.IN_PROGRESS)

        /** Whether a reminder of [kind] should be shown now. */
        fun decide(
            kind: ReminderKind,
            status: SessionStatus?,
            persistent: Boolean,
            dismissedToday: Boolean,
            sessionOnScreen: Boolean,
            isTest: Boolean,
        ): Boolean = when {
            isTest -> true
            dismissedToday || sessionOnScreen -> false
            kind == ReminderKind.FOLLOW_UP -> persistent && status == SessionStatus.IN_PROGRESS
            else -> shouldShow(status, false)
        }

        const val ACTION_REMIND = "app.prayerhelper.android.action.REMIND"
        const val EXTRA_TYPE = "type"
        const val EXTRA_AT = "at"
        const val EXTRA_TEST = "test"
        const val EXTRA_KIND = "kind"
        const val EXTRA_INDEX = "index"
        const val EXTRA_RESCHEDULE = "reschedule_type"
        const val NOTIFICATION_ID_BASE = 4100
    }
}
