package app.prayerhelper.android.dnd

import android.app.NotificationManager
import android.content.Context

/**
 * The optional Do Not Disturb during a session (decision D16). It needs the user's permission
 * ("Do Not Disturb access" in Android settings). Prayer Partner only turns it on if it was off,
 * and puts it back as soon as the session is left. The previous state is remembered on disk,
 * so even if the app is closed in the middle, the next start puts it back.
 */
class DoNotDisturb(context: Context) {
    private val app = context.applicationContext
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val prefs = app.getSharedPreferences("dnd_state", Context.MODE_PRIVATE)

    fun hasAccess(): Boolean = manager.isNotificationPolicyAccessGranted

    /** Turns Do Not Disturb on if it is off and access is granted. Returns true if it was turned on. */
    fun enter(): Boolean {
        if (!hasAccess() || manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return false
        prefs.edit().putBoolean(KEY_WE_TURNED_IT_ON, true).apply()
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        return true
    }

    /** Puts Do Not Disturb back to off, but only if this app turned it on. */
    fun restore() {
        if (!prefs.getBoolean(KEY_WE_TURNED_IT_ON, false)) return
        prefs.edit().remove(KEY_WE_TURNED_IT_ON).apply()
        if (hasAccess()) manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
    }

    private companion object {
        const val KEY_WE_TURNED_IT_ON = "turned_on_by_app"
    }
}
