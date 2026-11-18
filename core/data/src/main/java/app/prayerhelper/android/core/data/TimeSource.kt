package app.prayerhelper.android.core.data

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The current time and time zone. Replaced by a controllable clock in tests. */
interface TimeSource {
    /** Now, truncated to milliseconds (the precision stored in the database). */
    fun now(): Instant

    /** The phone's current time zone. Re-read on every call so travel is picked up. */
    fun zone(): ZoneId
}

object SystemTimeSource : TimeSource {
    override fun now(): Instant = Clock.systemUTC().instant().truncatedTo(ChronoUnit.MILLIS)
    override fun zone(): ZoneId = ZoneId.systemDefault()
}
