package app.prayerhelper.android.core.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.SessionTimerSettings
import app.prayerhelper.android.core.domain.SessionType
import java.io.IOException
import java.time.Duration
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** File name of the settings store: files/datastore/settings.preferences_pb (Group B). */
const val SETTINGS_STORE_NAME = "settings"

/**
 * Opens the settings store (files/datastore/settings.preferences_pb). Create ONE
 * per process: the app graph holds a singleton, and the backup agent (which runs
 * in its own restricted process) creates its own. A damaged settings file is
 * replaced with defaults: settings are not precious, and prayer data is not in here.
 */
fun createSettingsDataStore(
    context: Context,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope,
    produceFile = { context.applicationContext.preferencesDataStoreFile(SETTINGS_STORE_NAME) },
)

class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
    /** True only in test builds. A stored short-timers flag is ignored everywhere else. */
    private val allowShortTimers: Boolean = false,
) {

    val settings: Flow<UserSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings(allowShortTimers) }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setReminderStyle(style: ReminderStyle) = edit { it[Keys.REMINDER_STYLE] = style.name }

    suspend fun setRemindersEnabled(enabled: Boolean) = edit { it[Keys.REMINDERS_ENABLED] = enabled }

    suspend fun setSnoozeMinutes(minutes: Int) {
        require(minutes in UserSettings.ALLOWED_SNOOZE_MINUTES) { "Snooze must be one of ${UserSettings.ALLOWED_SNOOZE_MINUTES}" }
        edit { it[Keys.SNOOZE_MINUTES] = minutes }
    }

    /** Validated by [SessionTimerSettings] itself (stillness 1–30 minutes, decision P3). */
    suspend fun setTimers(timers: SessionTimerSettings) = edit { prefs ->
        SessionType.entries.forEach { type ->
            prefs[Keys.stillness(type)] = timers.stillnessFor(type).toMillis()
            prefs[Keys.personalPrayer(type)] = timers.personalPrayerFor(type).toMillis()
        }
    }

    suspend fun setTranslation(translation: BibleTranslation) = edit { it[Keys.TRANSLATION] = translation.name }

    suspend fun setMotionEffectsEnabled(enabled: Boolean) = edit { it[Keys.MOTION_EFFECTS] = enabled }

    suspend fun setReducedMotion(enabled: Boolean) = edit { it[Keys.REDUCED_MOTION] = enabled }

    suspend fun setTextScale(scale: Float) {
        require(scale in UserSettings.MIN_TEXT_SCALE..UserSettings.MAX_TEXT_SCALE) { "Text scale out of range: $scale" }
        edit { it[Keys.TEXT_SCALE] = scale }
    }

    suspend fun setIncludePrayerDataInBackup(include: Boolean) = edit { it[Keys.INCLUDE_PRAYER_DATA_IN_BACKUP] = include }

    suspend fun setShortTimersForTesting(enabled: Boolean) = edit { it[Keys.SHORT_TIMERS] = enabled }

    suspend fun setAiMode(mode: AiMode) = edit { it[Keys.AI_MODE] = mode.name }

    /** The random install number for the AI proxy, created the first time it is needed. */
    suspend fun aiInstallId(): String {
        current().aiInstallId?.let { return it }
        val id = java.util.UUID.randomUUID().toString()
        edit { it[Keys.AI_INSTALL_ID] = id }
        return id
    }

    suspend fun setAppLockEnabled(enabled: Boolean) = edit { it[Keys.APP_LOCK] = enabled }

    suspend fun setDndDuringSessions(enabled: Boolean) = edit { it[Keys.DND] = enabled }

    suspend fun setAmbientSoundEnabled(enabled: Boolean) = edit { it[Keys.AMBIENT] = enabled }

    suspend fun setAmbientVolume(volume: Float) {
        require(volume in 0f..1f) { "Volume out of range: $volume" }
        edit { it[Keys.AMBIENT_VOLUME] = volume }
    }

    /** Erases every setting (used by "Delete all my data"). */
    suspend fun clearAll() { dataStore.edit { it.clear() } }

    suspend fun setOnboardingComplete(complete: Boolean) = edit { it[Keys.ONBOARDING_COMPLETE] = complete }

    /** Called by the prayer-day repository whenever the schedule changes. */
    suspend fun setScheduleBackupCopy(schedule: PrayerSchedule) = edit { prefs ->
        prefs[Keys.MORNING_REMINDER] = schedule.morningReminder.toString()
        prefs[Keys.AFTERNOON_REMINDER] = schedule.afternoonReminder.toString()
        prefs[Keys.EVENING_REMINDER] = schedule.eveningReminder.toString()
        prefs[Keys.DAY_START] = schedule.dayStart.toString()
    }

    private suspend fun edit(change: (MutablePreferences) -> Unit) {
        dataStore.edit { change(it) }
    }

    private object Keys {
        val REMINDER_STYLE = stringPreferencesKey("reminder_style")
        val SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val TRANSLATION = stringPreferencesKey("bible_translation")
        val MOTION_EFFECTS = booleanPreferencesKey("motion_effects_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val INCLUDE_PRAYER_DATA_IN_BACKUP = booleanPreferencesKey("include_prayer_data_in_backup")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val AI_MODE = stringPreferencesKey("ai_mode")
        val AI_INSTALL_ID = stringPreferencesKey("ai_install_id")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val DND = booleanPreferencesKey("dnd_during_sessions")
        val AMBIENT = booleanPreferencesKey("ambient_sound_enabled")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val SHORT_TIMERS = booleanPreferencesKey("short_timers_for_testing")
        val MORNING_REMINDER = stringPreferencesKey("schedule_morning_reminder")
        val AFTERNOON_REMINDER = stringPreferencesKey("schedule_afternoon_reminder")
        val EVENING_REMINDER = stringPreferencesKey("schedule_evening_reminder")
        val DAY_START = stringPreferencesKey("schedule_day_start")
        fun stillness(type: SessionType) = longPreferencesKey("stillness_ms_${type.name.lowercase()}")
        fun personalPrayer(type: SessionType) = longPreferencesKey("personal_prayer_ms_${type.name.lowercase()}")
    }

    /** Any missing or invalid value falls back to its default, field by field. */
    private fun Preferences.toSettings(allowShortTimers: Boolean): UserSettings {
        val defaults = UserSettings()
        val shortTimers = allowShortTimers && this[Keys.SHORT_TIMERS] == true
        return UserSettings(
            reminderStyle = enumOrNull<ReminderStyle>(this[Keys.REMINDER_STYLE]) ?: defaults.reminderStyle,
            remindersEnabled = this[Keys.REMINDERS_ENABLED] ?: defaults.remindersEnabled,
            snoozeMinutes = this[Keys.SNOOZE_MINUTES]?.takeIf { it in UserSettings.ALLOWED_SNOOZE_MINUTES }
                ?: defaults.snoozeMinutes,
            timers = if (shortTimers) SessionTimerSettings.SHORT_FOR_TESTING else runCatching {
                SessionTimerSettings(
                    stillness = SessionType.entries.associateWith { type ->
                        this[Keys.stillness(type)]?.let(Duration::ofMillis) ?: defaults.timers.stillnessFor(type)
                    },
                    personalPrayer = SessionType.entries.associateWith { type ->
                        this[Keys.personalPrayer(type)]?.let(Duration::ofMillis) ?: defaults.timers.personalPrayerFor(type)
                    },
                )
            }.getOrDefault(defaults.timers),
            translation = enumOrNull<BibleTranslation>(this[Keys.TRANSLATION]),
            motionEffectsEnabled = this[Keys.MOTION_EFFECTS] ?: defaults.motionEffectsEnabled,
            reducedMotion = this[Keys.REDUCED_MOTION] ?: defaults.reducedMotion,
            textScale = this[Keys.TEXT_SCALE]?.takeIf { it in UserSettings.MIN_TEXT_SCALE..UserSettings.MAX_TEXT_SCALE }
                ?: defaults.textScale,
            includePrayerDataInBackup = this[Keys.INCLUDE_PRAYER_DATA_IN_BACKUP] ?: defaults.includePrayerDataInBackup,
            onboardingComplete = this[Keys.ONBOARDING_COMPLETE] ?: defaults.onboardingComplete,
            aiMode = enumOrNull<AiMode>(this[Keys.AI_MODE]) ?: defaults.aiMode,
            aiInstallId = this[Keys.AI_INSTALL_ID],
            appLockEnabled = this[Keys.APP_LOCK] ?: defaults.appLockEnabled,
            dndDuringSessions = this[Keys.DND] ?: defaults.dndDuringSessions,
            ambientSoundEnabled = this[Keys.AMBIENT] ?: defaults.ambientSoundEnabled,
            ambientVolume = this[Keys.AMBIENT_VOLUME]?.takeIf { it in 0f..1f } ?: defaults.ambientVolume,
            shortTimersForTesting = shortTimers,
            scheduleBackupCopy = runCatching {
                PrayerSchedule(
                    morningReminder = this[Keys.MORNING_REMINDER]?.let(LocalTime::parse) ?: defaults.scheduleBackupCopy.morningReminder,
                    afternoonReminder = this[Keys.AFTERNOON_REMINDER]?.let(LocalTime::parse) ?: defaults.scheduleBackupCopy.afternoonReminder,
                    eveningReminder = this[Keys.EVENING_REMINDER]?.let(LocalTime::parse) ?: defaults.scheduleBackupCopy.eveningReminder,
                    dayStart = this[Keys.DAY_START]?.let(LocalTime::parse) ?: defaults.scheduleBackupCopy.dayStart,
                )
            }.getOrDefault(defaults.scheduleBackupCopy),
        )
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
        name?.let { value -> enumValues<T>().firstOrNull { it.name == value } }
}
