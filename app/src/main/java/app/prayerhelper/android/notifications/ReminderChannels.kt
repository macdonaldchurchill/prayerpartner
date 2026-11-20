package app.prayerhelper.android.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.settings.ReminderStyle

/** The notification channels for the Gentle and Persistent prayer reminders (decision D15). */
object ReminderChannels {
    const val GENTLE = "prayer_reminders_gentle"
    const val PERSISTENT = "prayer_reminders_persistent"

    fun channelFor(style: ReminderStyle) = if (style == ReminderStyle.PERSISTENT) PERSISTENT else GENTLE

    fun create(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(GENTLE, context.getString(R.string.channel_gentle_name), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = context.getString(R.string.channel_gentle_description) },
        )
        manager.createNotificationChannel(
            NotificationChannel(PERSISTENT, context.getString(R.string.channel_persistent_name), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = context.getString(R.string.channel_persistent_description) },
        )
    }

    /** True when reminders can be shown: the notification permission (Android 13+) and the app/channel are not switched off. */
    fun canNotify(context: Context, channelId: String = GENTLE): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.areNotificationsEnabled()) return false
        val channel = manager.getNotificationChannel(channelId)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }
}
