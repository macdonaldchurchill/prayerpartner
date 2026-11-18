package app.prayerhelper.android.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.SessionKey
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.core.domain.StageResult
import app.prayerhelper.android.core.domain.StartResult
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

val LAGOS: ZoneId = ZoneId.of("Africa/Lagos")
val LONDON: ZoneId = ZoneId.of("Europe/London")
val TUE: LocalDate = LocalDate.of(2026, 11, 17)
val WED: LocalDate = TUE.plusDays(1)
val THU: LocalDate = TUE.plusDays(2)

fun at(date: LocalDate, time: String, zone: ZoneId = LAGOS): Instant =
    PrayerCalendar.resolve(LocalDateTime.of(date, LocalTime.parse(time)), zone)

/** A clock and time zone the test controls. */
class TestTimeSource(var instant: Instant, var currentZone: ZoneId = LAGOS) : TimeSource {
    override fun now(): Instant = instant
    override fun zone(): ZoneId = currentZone
    fun set(date: LocalDate, time: String, zone: ZoneId = currentZone) {
        currentZone = zone
        instant = at(date, time, zone)
    }
}

/**
 * Everything the app stores, on real files in a temporary folder. [restart]
 * closes the database and settings and opens them again from disk, exactly as
 * after the app process is killed or the phone restarts.
 */
class StoredApp(private val folder: File, val time: TestTimeSource) {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = File(folder, "prayerhelper.db").path
    private val settingsFile = File(folder, "settings.preferences_pb")

    lateinit var database: PrayerHelperDatabase; private set
    private lateinit var settingsScope: CoroutineScope
    lateinit var dataStore: DataStore<Preferences>; private set
    lateinit var settings: SettingsRepository; private set
    lateinit var prayerDays: PrayerDayRepository; private set
    lateinit var prayerPoints: PrayerPointRepository; private set
    lateinit var journal: JournalRepository; private set
    lateinit var profile: ProfileRepository; private set

    init { open() }

    private fun open() {
        database = PrayerHelperDatabase.open(context, dbName)
        settingsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = settingsScope, produceFile = { settingsFile })
        settings = SettingsRepository(dataStore)
        prayerDays = PrayerDayRepository(database, settings, time)
        prayerPoints = PrayerPointRepository(database, prayerDays, time)
        journal = JournalRepository(database, time)
        profile = ProfileRepository(database, time)
    }

    fun restart() {
        close()
        open()
    }

    fun close() {
        database.close()
        settingsScope.cancel()
        Thread.sleep(50) // let the settings store release its file
    }

    /** Prays a whole session now (all six stages, stillness timer completed). */
    suspend fun pray(type: SessionType): StageResult.SessionFinished {
        val start = prayerDays.startSession(type)
        val key = when (start) {
            is StartResult.Started -> start.progress.key
            is StartResult.Resumed -> start.progress.key
            is StartResult.Refused -> throw AssertionError("Could not start $type: ${start.reason}")
        }
        return finish(key)
    }

    suspend fun finish(key: SessionKey): StageResult.SessionFinished {
        val timers = settings.current().timers
        while (true) {
            val progress = prayerDays.records().inProgress.first { it.key == key }
            val stage = progress.currentStage!!
            if (stage == SessionStage.STILLNESS) prayerDays.recordStillness(key, timers.stillnessFor(key.type))
            when (val result = prayerDays.completeStage(key, stage)) {
                is StageResult.Advanced -> Unit
                is StageResult.SessionFinished -> return result
                is StageResult.Rejected -> throw AssertionError("Stage $stage rejected: ${result.reason}")
            }
        }
    }

    /** Starts a session and completes [stages] stages. */
    suspend fun prayPartly(type: SessionType, stages: Int): SessionKey {
        val key = (prayerDays.startSession(type) as StartResult.Started).progress.key
        repeat(stages) {
            val stage = prayerDays.records().inProgress.first { it.key == key }.currentStage!!
            if (stage == SessionStage.STILLNESS) prayerDays.recordStillness(key, settings.current().timers.stillnessFor(type))
            check(prayerDays.completeStage(key, stage) is StageResult.Advanced)
        }
        return key
    }
}
