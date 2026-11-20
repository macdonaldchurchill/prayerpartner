package app.prayerhelper.android.di

import android.content.Context
import app.prayerhelper.android.notifications.ReminderScheduler
import app.prayerhelper.android.core.content.BibleDatabase
import app.prayerhelper.android.core.content.ContentLibrary
import app.prayerhelper.android.core.content.ContentSelector
import app.prayerhelper.android.core.content.SessionContentResolver
import app.prayerhelper.android.BuildConfig
import app.prayerhelper.android.core.data.DatabaseHealth
import app.prayerhelper.android.core.data.JournalRepository
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.ProfileRepository
import app.prayerhelper.android.core.data.SystemTimeSource
import app.prayerhelper.android.core.data.TimeSource
import app.prayerhelper.android.core.data.backup.BackupStatusStore
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.data.settings.createSettingsDataStore
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** One instance of each store and repository for the whole app. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): PrayerHelperDatabase = PrayerHelperDatabase.open(context)

    @Provides @Singleton
    fun timeSource(): TimeSource = SystemTimeSource

    @Provides @Singleton
    fun settings(@ApplicationContext context: Context): SettingsRepository = SettingsRepository(createSettingsDataStore(context), allowShortTimers = BuildConfig.DEBUG)

    @Provides @Singleton
    fun prayerDays(database: PrayerHelperDatabase, settings: SettingsRepository, time: TimeSource) =
        PrayerDayRepository(database, settings, time)

    @Provides @Singleton
    fun prayerPoints(database: PrayerHelperDatabase, prayerDays: PrayerDayRepository, time: TimeSource) =
        PrayerPointRepository(database, prayerDays, time)

    @Provides @Singleton
    fun journal(database: PrayerHelperDatabase, time: TimeSource) = JournalRepository(database, time)

    @Provides @Singleton
    fun profile(database: PrayerHelperDatabase, time: TimeSource) = ProfileRepository(database, time)

    @Provides @Singleton
    fun health(database: PrayerHelperDatabase) = DatabaseHealth(database)

    @Provides @Singleton
    fun backupStatus(@ApplicationContext context: Context) = BackupStatusStore(context.noBackupFilesDir)

    /** Opened on first use (first launch copies it to the no-backup folder). */
    /** The AI client exists only in an AI build (one made with an AI proxy address); otherwise there is none. */
    @Provides @Singleton
    fun aiSessions(@ApplicationContext context: Context, settings: SettingsRepository, resolver: SessionContentResolver) =
        app.prayerhelper.android.ai.AiSessionService(
            settings = settings,
            resolver = resolver,
            client = if (BuildConfig.AI_BUILD) app.prayerhelper.android.core.ai.AiClient(BuildConfig.AI_PROXY_URL) else null,
            cacheFile = java.io.File(context.noBackupFilesDir, "ai/cache.json"),
            appVersion = BuildConfig.VERSION_NAME,
        )

    @Provides @Singleton
    fun dataTransfer(database: PrayerHelperDatabase, settings: SettingsRepository, time: TimeSource) =
        app.prayerhelper.android.core.data.export.DataTransfer(database, settings, time)

    @Provides @Singleton
    fun bible(@ApplicationContext context: Context): BibleDatabase = BibleDatabase.open(context)

    @Provides @Singleton
    fun contentLibrary(@ApplicationContext context: Context): ContentLibrary = ContentLibrary.load(context)

    @Provides @Singleton
    fun contentSelector(library: ContentLibrary) = ContentSelector(library)

    @Provides @Singleton
    fun sessionContent(selector: ContentSelector, bible: BibleDatabase) = SessionContentResolver(selector, bible)
}

/** Access to the data layer from places Hilt cannot inject into (and from tests). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface DataEntryPoint {
    fun prayerDays(): PrayerDayRepository
    fun prayerPoints(): PrayerPointRepository
    fun journal(): JournalRepository
    fun profile(): ProfileRepository
    fun settings(): SettingsRepository
    fun health(): DatabaseHealth
    fun backupStatus(): BackupStatusStore
    fun reminders(): ReminderScheduler
    fun dataTransfer(): app.prayerhelper.android.core.data.export.DataTransfer
}
