package app.prayerhelper.android.core.data.settings

import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionTimerSettings

/** Reminder styles (decision D15). The full-screen alarm is deferred. */
enum class ReminderStyle { GENTLE, PERSISTENT }

/** Public-domain translations planned for Milestone 5 (decision D10). */
enum class BibleTranslation { WEB, BSB }

/**
 * Group B settings (plan section 6.2): nothing personal, so they are always
 * included in device backup. The first name and all prayer data live in the
 * database (Group A) instead.
 */
data class UserSettings(
    /** Persistent is the default since Milestone 9 (D15). */
    val reminderStyle: ReminderStyle = ReminderStyle.PERSISTENT,
    /** The off switch for every prayer reminder. */
    val remindersEnabled: Boolean = true,
    val snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES,
    val timers: SessionTimerSettings = SessionTimerSettings(),
    /** Null until chosen in onboarding (D23). */
    val translation: BibleTranslation? = null,
    val motionEffectsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val textScale: Float = 1.0f,
    /** Plan section 6.3: only takes effect when backup is encrypted or a direct transfer. */
    val includePrayerDataInBackup: Boolean = true,
    val onboardingComplete: Boolean = false,
    /** The optional AI features (decision D13): off until the user turns them on. Never exported or backed up with consent. */
    val aiMode: AiMode = AiMode.OFF,
    /** A random number that lets the AI proxy limit requests per install. It identifies no person. */
    val aiInstallId: String? = null,
    /** Ask for the phone's screen lock when the app is opened again after being away (Milestone 11). */
    val appLockEnabled: Boolean = false,
    /** Turn on Do Not Disturb while a session is on screen (decision D16, needs the user's permission). */
    val dndDuringSessions: Boolean = false,
    /** Soft ambient sound during stillness and personal prayer. Off by default. */
    val ambientSoundEnabled: Boolean = false,
    val ambientVolume: Float = DEFAULT_AMBIENT_VOLUME,
    /** Test builds only (the repository ignores it in release builds): five-second timers. */
    val shortTimersForTesting: Boolean = false,
    /**
     * A copy of the current schedule. The database holds the authoritative
     * schedule history; this copy is backed up with the other preferences so the
     * user's times survive even a backup that had to leave prayer data out.
     */
    val scheduleBackupCopy: PrayerSchedule = PrayerSchedule(),
) {
    companion object {
        const val DEFAULT_SNOOZE_MINUTES = 10
        val ALLOWED_SNOOZE_MINUTES = setOf(10, 15, 30)
        const val DEFAULT_AMBIENT_VOLUME = 0.5f
        const val MIN_TEXT_SCALE = 0.85f
        const val MAX_TEXT_SCALE = 1.5f
    }
}
