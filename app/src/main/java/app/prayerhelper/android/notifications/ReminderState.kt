package app.prayerhelper.android.notifications

import android.content.Context
import app.prayerhelper.android.core.domain.SessionType
import java.time.LocalDate

/**
 * Which sessions the user chose "Dismiss for today" on. Kept in a small preferences file that is
 * not part of device backup (only the files listed in the backup rules are saved), and old days
 * are dropped as new ones are added.
 */
class ReminderState(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("reminder_state", Context.MODE_PRIVATE)

    fun isDismissed(day: LocalDate, type: SessionType): Boolean = key(day, type) in dismissed()

    fun dismiss(day: LocalDate, type: SessionType) {
        val recent = dismissed().filter { LocalDate.parse(it.substringBefore('|')) >= day.minusDays(1) }.toMutableSet()
        recent += key(day, type)
        prefs.edit().putStringSet(KEY, recent).apply()
    }

    private fun dismissed(): Set<String> = prefs.getStringSet(KEY, emptySet()).orEmpty()
    private fun key(day: LocalDate, type: SessionType) = "$day|${type.name}"

    private companion object {
        const val KEY = "dismissed_today"
    }
}
