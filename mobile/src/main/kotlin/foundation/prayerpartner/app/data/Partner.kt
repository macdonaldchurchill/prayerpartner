package foundation.prayerpartner.app.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

data class PersonalPrayer(
    val title: String,
    val lines: List<String>,
    /** the Bible passage, and what is taught from it */
    val word: Reading,
    /** what to talk to God about, in the person's own words */
    val speak: List<String>,
    val worship: Reading?,
    val thanks: Reading?,
    val praise: String,
)

class PersonalDay(val prayers: Map<String, PersonalPrayer>, val care: Boolean)

/** The prayer could not be fetched. `care` is true when the request says the person may be in danger. */
class AwayException(val care: Boolean = false, val offline: Boolean = false) : IOException()

/**
 * The person's own prayers. The request goes to the prayer service (`server/partner`), which has Gemini write
 * three prayers for that person's day. They are kept on this phone, so the rest of the day works offline.
 */
class Partner(private val file: JsonFile, private val scope: CoroutineScope, private val post: suspend (String) -> Answer = ::ask) {
    class Answer(val status: Int, val body: String)

    private val writing = mutableMapOf<String, Deferred<PersonalDay>>()

    private fun load(): JSONObject = file.read() ?: JSONObject()
    private fun JSONObject.list(key: String) = optJSONArray(key)?.strings().orEmpty()

    // The words themselves are part of the name, so a changed request always gets new prayers
    private fun keyOf(r: PrayerRequest, date: String) = "$date|${r.category}|${r.text}"

    /** Ask twice for the same day and both get the same answer: it is only written once. */
    suspend fun prayersFor(request: PrayerRequest, date: String): PersonalDay {
        val key = keyOf(request, date)
        val job = synchronized(writing) {
            writing[key] ?: CompletableDeferred<PersonalDay>().also { answer ->
                writing[key] = answer
                scope.launch(Dispatchers.IO) {
                    val done = runCatching { write(key, request, date) }
                    synchronized(writing) { writing.remove(key) }
                    done.fold(answer::complete, answer::completeExceptionally)
                }
            }
        }
        return job.await()
    }

    private suspend fun write(key: String, request: PrayerRequest, date: String): PersonalDay {
        val saved = load()
        val install = saved.text("install") ?: UUID.randomUUID().toString()
        val kept = saved.optJSONObject("days")?.optJSONObject(key)?.let { runCatching { parseDay(it) }.getOrNull() }
        // A day saved by an older app has no teaching: it is fetched again, and only used if that fails
        if (kept != null && kept.prayers.getValue("morning").word.more.isNotEmpty()) return kept
        val answer = try {
            post(
                JSONObject().put("v", 1).put("install", install).put("date", date).put("request", request.text).put("category", categoryLabel(request.category))
                    .put("day", dayNumber(request, date)).put("recent", JSONArray(saved.list("used").takeLast(240)))
                    .put("openings", JSONArray(saved.list("openings").takeLast(30))).toString(),
            )
        } catch (_: IOException) {
            return kept ?: throw AwayException(offline = true)
        }
        if (answer.status !in 200..299) return kept ?: throw AwayException(runCatching { JSONObject(answer.body).optBoolean("care") }.getOrDefault(false))
        val json = runCatching { JSONObject(answer.body) }.getOrNull() ?: throw AwayException()
        val day = runCatching { parseDay(json) }.getOrNull() ?: throw AwayException()
        keep(install, key, json, day)
        return day
    }

    @Synchronized
    private fun keep(install: String, key: String, json: JSONObject, day: PersonalDay) {
        val now = load()
        val from = shiftDate(today(), -1)
        val days = JSONObject()
        now.optJSONObject("days")?.let { old -> old.keys().forEach { if (it.take(10) >= from) days.put(it, old.get(it)) } }
        val prayers = SLOTS.map { day.prayers.getValue(it) }
        val used = prayers.flatMapIndexed { i, p -> listOfNotNull(p.title, json.getJSONObject(SLOTS[i]).text("verse"), p.word.ref, p.worship?.ref, p.thanks?.ref) }
        file.write(
            JSONObject().put("install", now.text("install") ?: install).put("days", days.put(key, json))
                .put("used", JSONArray((now.list("used") + used).takeLast(240)))
                .put("openings", JSONArray((now.list("openings") + prayers.map { sentences(it.lines[0]).take(2).joinToString(" ").take(150) }).takeLast(30))),
        )
    }

    /** With no internet: a prayer kept in the app that this person has not had yet, or null when all have been used. */
    suspend fun spareTitle(titles: List<String>): String? = withContext(Dispatchers.IO) { takeSpare(titles) }

    @Synchronized
    private fun takeSpare(titles: List<String>): String? {
        val saved = load()
        val used = saved.list("used")
        val title = titles.firstOrNull { it !in used } ?: return null
        file.write(saved.put("used", JSONArray(used + title)))
        return title
    }

    /** Writes ahead quietly: today's prayers, and tomorrow's once today's are being used, so early mornings need no internet. */
    fun prepare(request: PrayerRequest, prayedToday: Boolean) {
        scope.launch {
            runCatching {
                prayersFor(request, today())
                if (prayedToday) prayersFor(request, shiftDate(today(), 1))
            }
        }
    }

    @Synchronized fun forget() = file.write(null)

    companion object {
        private const val URL = "https://hewluaqazyzbqkvjusdo.supabase.co/functions/v1/pray"

        /** How our prayer service knows this is the app. It answers only the app and the website (`server/partner`). */
        private const val APP = "https://appassets.androidplatform.net"

        fun dayNumber(request: PrayerRequest, date: String): Long {
            val began = runCatching { OffsetDateTime.parse(request.createdAt).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate() }.getOrDefault(LocalDate.parse(date))
            return maxOf(1, ChronoUnit.DAYS.between(began, LocalDate.parse(date)) + 1)
        }

        fun parseDay(o: JSONObject) = PersonalDay(
            SLOTS.associateWith { slot ->
                val p = o.getJSONObject(slot)
                val passage = p.getJSONObject("passage")
                fun reading(key: String) = p.optJSONObject(key)?.let { Reading(it.getString("ref"), it.getString("text")) }
                PersonalPrayer(
                    p.getString("title"), p.getJSONArray("lines").strings().also { require(it.isNotEmpty()) },
                    Reading(passage.getString("ref"), passage.getString("text"), passage.optJSONArray("teaching")?.strings().orEmpty()),
                    p.optJSONArray("speak")?.strings().orEmpty(), reading("worship"), reading("thanks"), p.optString("praise"),
                )
            },
            o.optBoolean("care"),
        )

        private fun ask(body: String): Answer {
            val link = URL(URL).openConnection() as HttpURLConnection
            try {
                link.requestMethod = "POST"
                link.connectTimeout = 20_000
                link.readTimeout = 130_000
                link.doOutput = true
                link.setRequestProperty("Content-Type", "application/json")
                link.setRequestProperty("Origin", APP)
                link.outputStream.use { it.write(body.toByteArray()) }
                val status = link.responseCode
                val text = (if (status in 200..299) link.inputStream else link.errorStream)?.use { it.readBytes().decodeToString() }.orEmpty()
                return Answer(status, text)
            } finally {
                link.disconnect()
            }
        }
    }
}
