package foundation.prayerpartner.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** An alarm went off, or a button on the reminder was tapped. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getStringExtra(Reminders.SLOT) ?: return
        val reminders = Reminders(context.applicationContext)
        when (intent.action) {
            RING -> if (slot == Reminders.TEST) reminders.show(slot) else reminders.rang(slot)
            SNOOZE -> reminders.snooze(slot)
            NOT_TODAY -> reminders.notToday(slot)
        }
    }

    companion object {
        const val RING = "foundation.prayerpartner.RING"
        const val SNOOZE = "foundation.prayerpartner.SNOOZE"
        const val NOT_TODAY = "foundation.prayerpartner.NOT_TODAY"
    }
}

/** Android forgets alarms when it restarts, and their times shift with the clock. Set them again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminders = Reminders(context.applicationContext)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> reminders.afterRestart()
            Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            -> reminders.schedule()
        }
    }
}
