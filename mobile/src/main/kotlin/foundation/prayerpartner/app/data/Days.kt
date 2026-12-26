package foundation.prayerpartner.app.data

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

fun today(): String = LocalDate.now().toString()
fun shiftDate(date: String, days: Long): String = LocalDate.parse(date).plusDays(days).toString()
fun lastDays(n: Int, from: String = today()): List<String> = (n - 1 downTo 0).map { shiftDate(from, -it.toLong()) }
fun shortDay(date: String): String = LocalDate.parse(date).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2)

fun isKept(completions: List<Completion>, date: String, slot: String) = completions.any { it.date == date && it.slot == slot }

fun goalPercent(completions: List<Completion>, date: String, slots: List<String>): Int =
    if (slots.isEmpty()) 0 else (slots.count { isKept(completions, date, it) } * 100.0 / slots.size).roundToInt()

fun prayerStreak(completions: List<Completion>, slots: List<String>, today: String = today()): Int {
    val kept = completions.groupBy({ it.date }, { it.slot })
    fun done(date: String) = kept[date]?.containsAll(slots) == true
    var day = if (done(today)) today else shiftDate(today, -1)
    var count = 0
    while (done(day)) {
        count++
        day = shiftDate(day, -1)
    }
    return count
}

fun nextOpenSlot(completions: List<Completion>, date: String, slots: List<String>): String = slots.firstOrNull { !isKept(completions, date, it) } ?: slots.first()

fun minutesOf(time: String): Int = time.split(":").let { it[0].toInt() * 60 + it[1].toInt() }

/** The prayer the in-app reminder should show now, or null. The phone's own alarms are in Reminders.kt. */
fun dueSlot(s: Snapshot, today: String, minuteNow: Int, now: Long): String? {
    val runtime = s.runtime.on(today)
    val slot = SLOTS.lastOrNull { s.settings.isOn(it) && minuteNow >= minutesOf(s.settings.time(it)) } ?: return null
    if (isKept(s.completions, today, slot) || slot in runtime.dismissed || runtime.activeSlot == slot) return null
    if (now < (runtime.snoozeUntil[slot] ?: 0)) return null
    if (s.settings.mode != "persistent") return slot.takeIf { it !in runtime.firedOnce }
    if ((runtime.fireCount[slot] ?: 0) >= 8) return null
    val last = runtime.lastFired[slot] ?: 0
    return slot.takeIf { last == 0L || now - last >= s.settings.intervalMin * 60_000L }
}
