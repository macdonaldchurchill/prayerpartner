package app.prayerhelper.android.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.prayerhelper.android.R

/** The notification channel for the Gentle prayer reminders (decision D15). */
object ReminderChannels {
    const val GENTLE = "prayer_reminders_gentle"

    fun create(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(GENTLE, context.getString(R.string.channel_gentle_name), NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = context.getString(R.string.channel_gentle_description)
        manager.createNotificationChannel(channel)
    }

    /** True when reminders can be shown: the notification permission (Android 13+) and the app/channel are not switched off. */
    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.areNotificationsEnabled()) return false
        val channel = manager.getNotificationChannel(GENTLE)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }
}
