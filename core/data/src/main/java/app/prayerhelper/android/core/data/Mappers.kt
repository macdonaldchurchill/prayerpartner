package app.prayerhelper.android.core.data

import app.prayerhelper.android.core.database.CompletedSessionEntity
import app.prayerhelper.android.core.database.FillEventEntity
import app.prayerhelper.android.core.database.JournalEntryEntity
import app.prayerhelper.android.core.database.PrayerPointEntity
import app.prayerhelper.android.core.database.ScheduleVersionEntity
import app.prayerhelper.android.core.database.SessionProgressEntity
import app.prayerhelper.android.core.database.TestimonyEntity
import app.prayerhelper.android.core.domain.CompletedSession
import app.prayerhelper.android.core.domain.FillEvent
import app.prayerhelper.android.core.domain.JournalEntry
import app.prayerhelper.android.core.domain.JourneyStatus
import app.prayerhelper.android.core.domain.PrayerPoint
import app.prayerhelper.android.core.domain.PrayerSchedule
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.ScheduleVersion
import app.prayerhelper.android.core.domain.SessionKey
import app.prayerhelper.android.core.domain.SessionProgress
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.core.domain.Testimony
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

internal fun Instant.toStored(): Long = if (this == Instant.MIN) Long.MIN_VALUE else toEpochMilli()
internal fun Long.toInstant(): Instant = if (this == Long.MIN_VALUE) Instant.MIN else Instant.ofEpochMilli(this)
internal fun LocalDate.toStored(): String = toString()
internal fun String.toLocalDate(): LocalDate = LocalDate.parse(this)

internal fun PrayerPointEntity.toDomain() = PrayerPoint(
    id = id,
    text = text,
    theme = PrayerTheme.valueOf(theme),
    createdAt = createdAt.toInstant(),
    journeyStartDay = journeyStartDay.toLocalDate(),
    status = JourneyStatus.valueOf(status),
    updatedAt = updatedAt.toInstant(),
    answeredAt = answeredAt?.toInstant(),
    closedAt = closedAt?.toInstant(),
    closingNote = closingNote,
)

internal fun TestimonyEntity.toDomain() = Testimony(
    id = id,
    prayerPointId = prayerPointId,
    whatPrayedFor = whatPrayedFor,
    whatHappened = whatHappened,
    answeredOn = answeredOn.toLocalDate(),
    remembrance = remembrance,
    createdAt = createdAt.toInstant(),
    updatedAt = updatedAt.toInstant(),
)

internal fun JournalEntryEntity.toDomain(): JournalEntry {
    val day = prayerDay
    val type = sessionType
    return JournalEntry(
        id = id,
        prayerPointId = prayerPointId,
        text = text,
        createdAt = createdAt.toInstant(),
        updatedAt = updatedAt.toInstant(),
        session = if (day != null && type != null) SessionKey(day.toLocalDate(), SessionType.valueOf(type)) else null,
    )
}

internal fun ScheduleVersionEntity.toDomain() = ScheduleVersion(
    effectiveFrom = effectiveFrom.toInstant(),
    schedule = PrayerSchedule(
        morningReminder = LocalTime.parse(morningReminder),
        afternoonReminder = LocalTime.parse(afternoonReminder),
        eveningReminder = LocalTime.parse(eveningReminder),
        dayStart = LocalTime.parse(dayStart),
    ),
)

internal fun ScheduleVersion.toEntity() = ScheduleVersionEntity(
    effectiveFrom = effectiveFrom.toStored(),
    morningReminder = schedule.morningReminder.toString(),
    afternoonReminder = schedule.afternoonReminder.toString(),
    eveningReminder = schedule.eveningReminder.toString(),
    dayStart = schedule.dayStart.toString(),
)

internal fun FillEventEntity.toDomain() = FillEvent(
    instant = instant.toInstant(),
    level = level,
    emptyAt = emptyAt.toInstant(),
    prayerDay = prayerDay.toLocalDate(),
    dayCompletion = dayCompletion,
)

internal fun FillEvent.toEntity() = FillEventEntity(
    instant = instant.toStored(),
    level = level,
    emptyAt = emptyAt.toStored(),
    prayerDay = prayerDay.toStored(),
    dayCompletion = dayCompletion,
)

internal fun CompletedSessionEntity.toDomain() = CompletedSession(
    type = SessionType.valueOf(sessionType),
    prayerDay = prayerDay.toLocalDate(),
    startedAt = startedAt.toInstant(),
    completedAt = completedAt.toInstant(),
)

internal fun CompletedSession.toEntity(prayerPointId: Long?) = CompletedSessionEntity(
    prayerPointId = prayerPointId,
    prayerDay = prayerDay.toStored(),
    sessionType = type.name,
    startedAt = startedAt.toStored(),
    completedAt = completedAt.toStored(),
)

internal fun SessionProgressEntity.toDomain() = SessionProgress(
    type = SessionType.valueOf(sessionType),
    prayerDay = prayerDay.toLocalDate(),
    startedAt = startedAt.toInstant(),
    isRepeat = isRepeat,
    completedStages = SessionStage.entries.take(completedStageCount),
    stillnessElapsed = Duration.ofMillis(stillnessElapsedMs),
)

internal fun SessionProgress.toEntity(prayerPointId: Long?, updatedAt: Instant) = SessionProgressEntity(
    prayerDay = prayerDay.toStored(),
    sessionType = type.name,
    prayerPointId = prayerPointId,
    startedAt = startedAt.toStored(),
    isRepeat = isRepeat,
    completedStageCount = completedStages.size,
    stillnessElapsedMs = stillnessElapsed.toMillis(),
    updatedAt = updatedAt.toStored(),
)
