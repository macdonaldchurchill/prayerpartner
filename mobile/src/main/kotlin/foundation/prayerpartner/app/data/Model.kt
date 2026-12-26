package foundation.prayerpartner.app.data

import org.json.JSONArray
import org.json.JSONObject

/** The three times of prayer. The names are what is saved, so they never change. */
val SLOTS = listOf("morning", "afternoon", "night")

fun slotLabel(slot: String) = slot.replaceFirstChar { it.uppercase() }

val CATEGORIES = listOf(
    "provision" to "Provision and Work",
    "health" to "Health and Healing",
    "family" to "Family and Relationships",
    "guidance" to "Guidance and Decisions",
    "peace" to "Peace and Anxiety",
    "salvation" to "Salvation of a Loved One",
    "breakthrough" to "Breakthrough and Waiting",
    "other" to "Other",
)

fun categoryLabel(id: String) = CATEGORIES.firstOrNull { it.first == id }?.second ?: "Other"

data class PrayerRequest(val id: String, val text: String, val category: String, val createdAt: String, val updatedAt: String) {
    fun json(): JSONObject = JSONObject().put("id", id).put("text", text).put("category", category).put("createdAt", createdAt).put("updatedAt", updatedAt)

    companion object {
        fun parse(o: JSONObject?): PrayerRequest? = o?.takeIf { it.opt("text") is String }?.let {
            PrayerRequest(it.optString("id"), it.getString("text"), it.optString("category", "other"), it.optString("createdAt"), it.optString("updatedAt"))
        }
    }
}

data class Completion(val id: String, val date: String, val slot: String, val completedAt: String, val requestId: String, val testimony: String? = null) {
    fun json(): JSONObject = JSONObject().put("id", id).put("date", date).put("slot", slot).put("completedAt", completedAt).put("requestId", requestId)
        .apply { testimony?.let { put("testimony", it) } }

    companion object {
        fun parse(o: JSONObject?): Completion? = o?.takeIf { DATE.matches(it.optString("date")) && it.optString("slot") in SLOTS }?.let {
            Completion(it.optString("id"), it.getString("date"), it.getString("slot"), it.optString("completedAt"), it.optString("requestId"), it.text("testimony"))
        }
    }
}

data class Settings(
    val morningTime: String = "07:00",
    val afternoonTime: String = "13:00",
    val nightTime: String = "21:00",
    val morningOn: Boolean = true,
    val afternoonOn: Boolean = true,
    val nightOn: Boolean = true,
    val mode: String = "persistent",
    val intervalMin: Int = 30,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val meditationMin: Int = 3,
    val bible: String = "web",
    val haptics: Boolean = true,
    val narration: Boolean = true,
    val appearance: String = "sky",
    val onboarded: Boolean = false,
    val activeSheep: String = "lamb",
    /** Sheep already earned. Never shrinks. */
    val earned: List<String> = listOf("lamb"),
) {
    val dusk get() = appearance == "dusk"

    fun time(slot: String) = when (slot) { "morning" -> morningTime; "afternoon" -> afternoonTime; else -> nightTime }
    fun isOn(slot: String) = when (slot) { "morning" -> morningOn; "afternoon" -> afternoonOn; else -> nightOn }
    fun withTime(slot: String, time: String) = when (slot) { "morning" -> copy(morningTime = time); "afternoon" -> copy(afternoonTime = time); else -> copy(nightTime = time) }
    fun withOn(slot: String, on: Boolean) = when (slot) { "morning" -> copy(morningOn = on); "afternoon" -> copy(afternoonOn = on); else -> copy(nightOn = on) }

    /** The times this person prays. There is always at least one. */
    val slots: List<String> get() = SLOTS.filter(::isOn).ifEmpty { listOf("morning") }

    fun json(): JSONObject = JSONObject()
        .put("morningTime", morningTime).put("afternoonTime", afternoonTime).put("nightTime", nightTime)
        .put("morningOn", morningOn).put("afternoonOn", afternoonOn).put("nightOn", nightOn)
        .put("mode", mode).put("intervalMin", intervalMin).put("sound", sound).put("vibrate", vibrate)
        .put("meditationMin", meditationMin).put("bible", bible).put("haptics", haptics).put("narration", narration)
        .put("appearance", appearance).put("onboarded", onboarded).put("activeSheep", activeSheep).put("earned", JSONArray(earned))

    companion object {
        private val TIME = Regex("([01]\\d|2[0-3]):[0-5]\\d")

        fun parse(o: JSONObject?, base: Settings = Settings()): Settings {
            if (o == null) return base
            fun time(key: String, was: String) = o.optString(key).takeIf(TIME::matches) ?: was
            return Settings(
                time("morningTime", base.morningTime), time("afternoonTime", base.afternoonTime), time("nightTime", base.nightTime),
                o.optBoolean("morningOn", base.morningOn), o.optBoolean("afternoonOn", base.afternoonOn), o.optBoolean("nightOn", base.nightOn),
                o.optString("mode").takeIf { it in listOf("gentle", "persistent", "focus") } ?: base.mode,
                o.optInt("intervalMin").takeIf { it in listOf(15, 30, 60) } ?: base.intervalMin,
                o.optBoolean("sound", base.sound), o.optBoolean("vibrate", base.vibrate),
                o.optInt("meditationMin").takeIf { it in listOf(3, 5, 10) } ?: base.meditationMin,
                o.optString("bible", base.bible), o.optBoolean("haptics", base.haptics), o.optBoolean("narration", base.narration),
                if (o.optString("appearance", base.appearance) == "dusk") "dusk" else "sky",
                o.optBoolean("onboarded", base.onboarded), o.optString("activeSheep", base.activeSheep),
                o.optJSONArray("earned")?.strings() ?: base.earned,
            )
        }
    }
}

/** What the reminders have done today. */
data class Runtime(
    val date: String,
    val dismissed: Set<String> = emptySet(),
    val snoozeUntil: Map<String, Long> = emptyMap(),
    val lastFired: Map<String, Long> = emptyMap(),
    val fireCount: Map<String, Long> = emptyMap(),
    val firedOnce: Set<String> = emptySet(),
    val activeSlot: String? = null,
) {
    fun on(today: String) = if (today == date) this else Runtime(today)

    fun json(): JSONObject = JSONObject().put("date", date).put("dismissed", JSONArray(dismissed.toList())).put("snoozeUntil", JSONObject(snoozeUntil))
        .put("lastFired", JSONObject(lastFired)).put("fireCount", JSONObject(fireCount)).put("firedOnce", JSONArray(firedOnce.toList()))
        .put("activeSlot", activeSlot ?: JSONObject.NULL)

    companion object {
        fun parse(o: JSONObject): Runtime {
            fun longs(key: String) = o.optJSONObject(key)?.let { m -> m.keys().asSequence().associateWith { m.optLong(it) } }.orEmpty()
            fun names(key: String) = o.optJSONArray(key)?.strings().orEmpty().toSet()
            return Runtime(o.optString("date"), names("dismissed"), longs("snoozeUntil"), longs("lastFired"), longs("fireCount"), names("firedOnce"), o.text("activeSlot"))
        }
    }
}

/** A meditation that has begun. `endsAt` is null while it is paused. */
data class Still(val slot: String, val date: String, val remainingMs: Long, val endsAt: Long?) {
    val running get() = endsAt != null

    fun json(): JSONObject = JSONObject().put("slot", slot).put("date", date).put("remainingMs", remainingMs).put("running", running).put("endsAt", endsAt ?: JSONObject.NULL)

    companion object {
        fun parse(o: JSONObject?): Still? = o?.let {
            Still(it.optString("slot"), it.optString("date"), it.optLong("remainingMs"), if (it.optBoolean("running") && !it.isNull("endsAt")) it.optLong("endsAt") else null)
        }
    }
}

/** Everything the app remembers. Saved in the same shape as a saved copy, so copies move freely between the app and the website. */
data class Snapshot(val request: PrayerRequest?, val completions: List<Completion>, val settings: Settings, val runtime: Runtime, val still: Still?) {
    fun json(): JSONObject = copyJson().put("runtime", runtime.json()).put("still", still?.json() ?: JSONObject.NULL)

    /** What "Save a copy" writes. */
    fun copyJson(): JSONObject = JSONObject().put("request", request?.json() ?: JSONObject.NULL)
        .put("completions", JSONArray(completions.map { it.json() })).put("settings", settings.json())

    companion object {
        fun parse(o: JSONObject?, today: String): Snapshot {
            val completions = completionsOf(o).orEmpty()
            val saved = Settings.parse(o?.optJSONObject("settings"))
            val settings = saved.copy(
                onboarded = o?.optJSONObject("settings")?.opt("onboarded") as? Boolean ?: completions.isNotEmpty(),
                // Sheep earned before this list existed are worked out once from the saved prayers
                earned = ownedIds(flockStats(completions, saved.slots), saved.earned),
            )
            return Snapshot(
                PrayerRequest.parse(o?.optJSONObject("request")),
                completions,
                settings,
                (o?.optJSONObject("runtime")?.let(Runtime::parse) ?: Runtime(today)).on(today),
                Still.parse(o?.optJSONObject("still"))?.takeIf { it.remainingMs <= settings.meditationMin * 60_000L },
            )
        }

        fun completionsOf(o: JSONObject?): List<Completion>? =
            o?.optJSONArray("completions")?.let { list -> (0 until list.length()).mapNotNull { Completion.parse(list.optJSONObject(it)) } }
    }
}

private val DATE = Regex("\\d{4}-\\d{2}-\\d{2}")

fun JSONArray.strings(): List<String> = (0 until length()).mapNotNull { opt(it) as? String }
fun JSONObject.text(key: String): String? = if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
