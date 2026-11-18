package app.prayerhelper.android.core.data

import androidx.room.withTransaction
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.database.AppMetaEntity
import app.prayerhelper.android.core.database.MissedSessionEntity
import app.prayerhelper.android.core.database.PrayerHelperDatabase
import app.prayerhelper.android.core.domain.JourneyCalendar
import app.prayerhelper.android.core.domain.PlannedReminder
import app.prayerhelper.android.core.domain.PrayerCalendar
import app.prayerhelper.android.core.domain.PrayerDaySummary
import app.prayerhelper.android.core.domain.PrayerRecords
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.PrayerTracker
import app.prayerhelper.android.core.domain.ScheduleHistory
import app.prayerhelper.android.core.domain.ScheduleVersion
import app.prayerhelper.android.core.domain.SessionKey
import app.prayerhelper.android.core.domain.SessionProgress
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.core.domain.StageResult
import app.prayerhelper.android.core.domain.StartResult
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Stores and applies the prayer-day rules (plan sections 2 and 3).
 *
 * Each operation loads the saved records, applies the rules engine
 * ([PrayerTracker]) and writes back only what changed, all inside ONE database
 * transaction: a session's completion, its cloud fill and the removal of its
 * in-progress record are saved together or not at all. Operations are also
 * serialised with a lock so two can never interleave.
 *
 * The water level is never stored; it is recalculated from saved fills.
 */
class PrayerDayRepository(
    private val database: PrayerHelperDatabase,
    private val settings: SettingsRepository,
    private val time: TimeSource,
) {
    private val lock = Mutex()
    private val recordsDao = database.prayerRecordsDao()
    private val prayerPointDao = database.prayerPointDao()
    private val metaDao = database.metaDao()

    // ---------- Reading ----------

    suspend fun summaryNow(): PrayerDaySummary = withTracker { tracker, now, zone -> tracker.summaryNow(now, zone) }

    suspend fun summary(day: LocalDate): PrayerDaySummary = withTracker { tracker, now, zone -> tracker.summary(day, now, zone) }

    suspend fun currentPrayerDay(): LocalDate = withTracker { tracker, now, zone -> tracker.prayerDayOf(now, zone) }

    suspend fun prayerDayOf(instant: Instant): LocalDate =
        withTracker { tracker, _, zone -> tracker.prayerDayOf(instant, zone) }

    suspend fun currentSchedule(): PrayerSchedule = withTracker { tracker, now, _ -> tracker.scheduleAt(now) }

    suspend fun waterNow(): Double = withTracker { tracker, now, _ -> tracker.waterAt(now) }

    suspend fun resumableSessions(): List<SessionProgress> =
        withTracker { tracker, now, zone -> tracker.resumableSessions(now, zone) }

    suspend fun upcomingReminders(): List<PlannedReminder> =
        withTracker { tracker, now, zone -> tracker.upcomingReminders(now, zone) }

    /** "Day N of your journey" for the active prayer point, or null if there is none (D20). */
    suspend fun journeyDayNumber(): Int? {
        val active = prayerPointDao.active() ?: return null
        val today = currentPrayerDay()
        val start = active.journeyStartDay.toLocalDate()
        return if (today.isBefore(start)) 1 else JourneyCalendar.dayNumber(start, today)
    }

    /** Sessions recorded as "Not prayed" for [day] (written by [closeEndedDays]). */
    suspend fun recordedMissedSessions(day: LocalDate): Set<SessionType> =
        recordsDao.missedOn(day.toStored()).map { SessionType.valueOf(it.sessionType) }.toSet()

    suspend fun records(): PrayerRecords = withTracker { tracker, _, _ -> tracker.records }

    // ---------- Changing ----------

    suspend fun startSession(type: SessionType): StartResult =
        withTracker { tracker, now, zone -> tracker.startSession(type, now, zone) }

    suspend fun recordStillness(key: SessionKey, elapsed: Duration): SessionProgress? =
        withTracker { tracker, _, _ -> tracker.recordStillness(key, elapsed) }

    suspend fun completeStage(key: SessionKey, stage: SessionStage): StageResult =
        withTracker { tracker, now, zone -> tracker.completeStage(key, stage, now, zone) }

    /** Changes the schedule from now on (cloud rule 4) and refreshes its backup copy in settings. */
    suspend fun changeSchedule(schedule: PrayerSchedule) {
        withTracker { tracker, now, _ -> tracker.changeSchedule(now, schedule) }
        settings.setScheduleBackupCopy(schedule)
    }

    /**
     * Records "Not prayed" sessions for every prayer day of the active journey that
     * has fully ended (including the 04:00 grace period), and clears unfinished
     * sessions whose grace period has passed. Safe to call any number of times: each
     * day is closed once, and nothing is ever awarded here.
     */
    suspend fun closeEndedDays(): List<LocalDate> {
        val closed = mutableListOf<LocalDate>()
        withTracker { tracker, now, zone ->
            val active = prayerPointDao.active() ?: return@withTracker
            val schedule = tracker.scheduleAt(now)
            val journeyStart = active.journeyStartDay.toLocalDate()
            val lastClosed = metaDao.get(META_LAST_CLOSED_DAY)?.toLocalDate()
            var day = if (lastClosed != null && !lastClosed.isBefore(journeyStart)) lastClosed.plusDays(1) else journeyStart
            val today = tracker.prayerDayOf(now, zone)
            while (day.isBefore(today)) {
                val graceEnd = PrayerCalendar.dayEnd(day, schedule, zone).plus(PrayerSchedule.GRACE_PERIOD)
                if (!now.isAfter(graceEnd)) break
                val missed = tracker.missedSessions(day, now, zone)
                if (missed.isNotEmpty()) {
                    recordsDao.insertMissed(
                        missed.map { MissedSessionEntity(day.toStored(), it.name, active.id, now.toStored()) },
                    )
                }
                metaDao.put(AppMetaEntity(META_LAST_CLOSED_DAY, day.toStored()))
                closed += day
                day = day.plusDays(1)
            }
            tracker.pruneExpiredSessions(now, zone)
        }
        return closed
    }

    // ---------- Engine plumbing ----------

    private suspend fun <T> withTracker(operation: suspend (PrayerTracker, Instant, ZoneId) -> T): T {
        val currentSettings = settings.current()
        return lock.withLock {
            database.withTransaction {
                val now = time.now()
                val zone = time.zone()
                val before = loadRecords(currentSettings.scheduleBackupCopy)
                val tracker = PrayerTracker(before, currentSettings.timers)
                val result = operation(tracker, now, zone)
                persistChanges(before, tracker.records, now)
                result
            }
        }
    }

    private suspend fun loadRecords(initialSchedule: PrayerSchedule): PrayerRecords {
        var versions = recordsDao.scheduleVersions().map { it.toDomain() }
        if (versions.isEmpty()) {
            // First use, or a restore that left prayer data out: start from the
            // backed-up schedule copy (or the defaults).
            val initial = ScheduleVersion(Instant.MIN, initialSchedule)
            recordsDao.insertScheduleVersion(initial.toEntity())
            versions = listOf(initial)
        }
        return PrayerRecords(
            scheduleHistory = ScheduleHistory(versions),
            fills = recordsDao.fills().map { it.toDomain() },
            completions = recordsDao.completions().map { it.toDomain() },
            inProgress = recordsDao.progress().map { it.toDomain() },
        )
    }

    private suspend fun persistChanges(before: PrayerRecords, after: PrayerRecords, now: Instant) {
        if (before == after) return
        val activeId = prayerPointDao.active()?.id

        after.scheduleHistory.versions.drop(before.scheduleHistory.versions.size)
            .forEach { recordsDao.insertScheduleVersion(it.toEntity()) }

        val existingFills = before.fills.toSet()
        after.fills.filterNot { it in existingFills }.forEach { recordsDao.insertFill(it.toEntity()) }

        val existingCompletions = before.completions.toSet()
        after.completions.filterNot { it in existingCompletions }
            .forEach { recordsDao.insertCompletion(it.toEntity(activeId)) }

        val beforeProgress = before.inProgress.associateBy { it.key }
        val afterProgress = after.inProgress.associateBy { it.key }
        (beforeProgress.keys - afterProgress.keys).forEach { key ->
            recordsDao.deleteProgress(key.prayerDay.toStored(), key.type.name)
        }
        afterProgress.values.filter { beforeProgress[it.key] != it }
            .forEach { recordsDao.upsertProgress(it.toEntity(activeId, now)) }
    }

    companion object {
        const val META_LAST_CLOSED_DAY = "last_closed_prayer_day"
    }
}
