package foundation.prayerpartner.app

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** What the person chose, sent by the app's settings screen. No prayer text ever comes here. */
data class ReminderPlan(
    val active: Boolean = false,
    val times: Map<String, LocalTime> = emptyMap(),
    val persistent: Boolean = true,
    val intervalMin: Int = 30,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
) {
    companion object {
        val SLOTS = listOf("morning", "afternoon", "night")

        fun parse(json: JSONObject): ReminderPlan {
            val times = json.optJSONObject("times") ?: JSONObject()
            return ReminderPlan(
                active = json.optBoolean("active"),
                times = SLOTS.mapNotNull { slot ->
                    times.optString(slot).takeIf { it.isNotEmpty() }
                        ?.let { runCatching { slot to LocalTime.parse(it) }.getOrNull() }
                }.toMap(),
                persistent = json.optString("mode", "persistent") == "persistent",
                intervalMin = json.optInt("intervalMin", 30).coerceIn(5, 180),
                sound = json.optBoolean("sound", true),
                vibrate = json.optBoolean("vibrate", true),
            )
        }
    }
}

/** What has happened today. It starts empty each new day. */
data class ReminderDay(
    val date: LocalDate,
    val quiet: Set<String> = emptySet(), // prayed, or "Not today"
    val rung: Map<String, Int> = emptyMap(),
    val lastRing: Map<String, Long> = emptyMap(),
    val snoozeUntil: Map<String, Long> = emptyMap(),
) {
    fun on(today: LocalDate) = if (today == date) this else ReminderDay(today)

    fun toJson(): JSONObject = JSONObject()
        .put("date", date.toString())
        .put("quiet", JSONArray(quiet.toList()))
        .put("rung", JSONObject(rung as Map<*, *>))
        .put("lastRing", JSONObject(lastRing as Map<*, *>))
        .put("snoozeUntil", JSONObject(snoozeUntil as Map<*, *>))

    companion object {
        fun parse(json: JSONObject): ReminderDay {
            fun longs(key: String) = json.optJSONObject(key)?.let { o -> o.keys().asSequence().associateWith { o.getLong(it) } }.orEmpty()
            val quiet = json.optJSONArray("quiet") ?: JSONArray()
            return ReminderDay(
                date = LocalDate.parse(json.getString("date")),
                quiet = (0 until quiet.length()).map { quiet.getString(it) }.toSet(),
                rung = longs("rung").mapValues { it.value.toInt() },
                lastRing = longs("lastRing"),
                snoozeUntil = longs("snoozeUntil"),
            )
        }
    }
}

/** Decides when each reminder rings next. Pure, so every rule can be tested without a phone. */
object ReminderClock {
    const val MAX_RINGS = 8

    /** The moment this prayer's turn ends: when the next prayer begins, or midnight. */
    private fun turnEnds(plan: ReminderPlan, slot: String, now: ZonedDateTime): ZonedDateTime {
        val mine = plan.times.getValue(slot)
        val next = plan.times.values.filter { it > mine }.minOrNull()
        return if (next != null) now.toLocalDate().atTime(next).atZone(now.zone)
        else now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    }

    fun isDue(plan: ReminderPlan, day: ReminderDay, slot: String, now: ZonedDateTime): Boolean {
        val time = plan.times[slot] ?: return false
        if (!plan.active || slot in day.quiet || (day.rung[slot] ?: 0) >= MAX_RINGS) return false
        return !now.toLocalTime().isBefore(time) && now.isBefore(turnEnds(plan, slot, now))
    }

    fun next(plan: ReminderPlan, saved: ReminderDay, slot: String, now: ZonedDateTime): ZonedDateTime? {
        val time = plan.times[slot] ?: return null
        if (!plan.active) return null
        val day = saved.on(now.toLocalDate())
        val start = now.toLocalDate().atTime(time).atZone(now.zone)
        val tomorrow = now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        if (slot in day.quiet) return tomorrow
        if (now.isBefore(start)) return start
        val ends = turnEnds(plan, slot, now)
        fun fits(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(now.zone).takeIf { it.isAfter(now) && it.isBefore(ends) }
        day.snoozeUntil[slot]?.let(::fits)?.let { return it }
        val last = day.lastRing[slot]
        if (plan.persistent && last != null && (day.rung[slot] ?: 0) < MAX_RINGS) {
            fits(last + plan.intervalMin * 60_000L)?.let { return it }
        }
        return tomorrow
    }

    /** After a restart: a prayer whose alarm passed while the phone was off, if its turn is still on. */
    fun missed(plan: ReminderPlan, saved: ReminderDay, now: ZonedDateTime): String? {
        val day = saved.on(now.toLocalDate())
        return plan.times.keys.firstOrNull { (day.rung[it] ?: 0) == 0 && isDue(plan, day, it, now) }
    }
}
