package foundation.prayerpartner.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** The six steps of a time of prayer, from the owner's first product document (docs/PRD.md, section 6). */
enum class Stage(val title: String) {
    Opening("Opening Prayer"), Word("The Word"), Worship("Praise and Worship"), Still("Meditation"), Personal("Personal Prayer"), Thanks("Thanksgiving"), Amen("Amen")
}

data class Reading(val ref: String, val text: String, val more: List<String> = emptyList())

/** What is on the screen, one paragraph at a time, and what the voice reads. The voice never reads the request. */
data class GuidedPrayer(val title: String, val shown: List<String>, val spoken: List<String>)

/** The prayers and readings kept inside the app. Both files are shared with the website: `web/src/lib`. */
class Library(liturgy: JSONObject, book: JSONObject) {
    private class Kept(val title: String, val lines: List<String>)
    private class Hymn(val reading: Reading, val slot: String?)

    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.reading() = Reading(getString("ref"), getString("text"), listOfNotNull(text("intro")))

    private val passages = liturgy.getJSONObject("passages").let { p -> p.keys().asSequence().associateWith { p.getJSONArray(it).objects().map { o -> o.reading() } } }
    private val praise = liturgy.getJSONArray("praise").objects().map { it.reading() }
    private val thanks = liturgy.getJSONArray("thanks").objects().map { it.reading() }
    private val hymns = liturgy.getJSONArray("hymns").objects().map { Hymn(it.reading().copy(more = emptyList()), it.text("slot")) }
    private val speak = SLOTS.associateWith { liturgy.getJSONObject("speak").getJSONArray(it).strings() }

    private val carrying = book.getString("carrying")
    private val openers = SLOTS.associateWith { book.getJSONObject("openers").getJSONArray(it).strings() }
    private val closes = SLOTS.associateWith { book.getJSONObject("closes").getJSONArray(it).strings() }
    private val prayers = CATEGORIES.associate { (id, _) -> id to book.getJSONObject("book").getJSONArray(id).objects().map { Kept(it.getString("title"), it.getJSONArray("lines").strings()) } }

    private val theme = mapOf(
        "provision" to "PROVISION_AND_WORK", "health" to "HEALING_AND_HEALTH", "family" to "FAMILY_AND_RELATIONSHIPS", "guidance" to "GUIDANCE_AND_DECISIONS",
        "peace" to "PEACE_AND_ANXIETY", "salvation" to "SALVATION_OF_A_LOVED_ONE", "breakthrough" to "BREAKTHROUGH_AND_WAITING", "other" to "OTHER",
    )

    private fun dayOf(date: String) = LocalDate.parse(date).toEpochDay().toInt()

    /** Counts every prayer time there has ever been, so a list is walked from end to end before it starts again. */
    private fun turnOf(slot: String, date: String) = dayOf(date) * 3 + SLOTS.indexOf(slot)
    private fun <T> List<T>.at(n: Int) = this[n % size]

    fun word(category: String, slot: String, date: String) = (passages.getValue(theme[category] ?: "OTHER") + passages.getValue("ANY")).at(turnOf(slot, date))
    fun psalm(slot: String, date: String) = praise.at(turnOf(slot, date))
    fun thanks(slot: String, date: String) = thanks.at(turnOf(slot, date))
    fun speak(slot: String, date: String) = speak.getValue(slot).at(turnOf(slot, date) / 3)

    /** A psalm of praise and a hymn take turns. Null when it is the psalm's turn. */
    fun hymn(slot: String, date: String): Reading? {
        val turn = turnOf(slot, date)
        if (turn % 2 != 0) return null
        val any = hymns.filter { it.slot == null }
        val n = turn / 2 % any.size
        // A hymn for the morning or the night is only sung then
        return (hymns.firstOrNull { n == 0 && it.slot == slot } ?: any[n]).reading
    }

    fun prayer(request: String, category: String, slot: String, date: String, title: String? = null): GuidedPrayer {
        val day = dayOf(date)
        val mine = prayers[category] ?: prayers.getValue("other")
        val prayer = prayers.values.flatten().firstOrNull { it.title == title } ?: mine.at(day * 3 + SLOTS.indexOf(slot))
        val open = openers.getValue(slot)[(day + day / 4) % 4]
        val close = closes.getValue(slot)[(day + day / 16) % 4]
        val ask = request.trim()
        val said = "$carrying ${if (ask.isNotEmpty() && ask.last() in ".!?…") ask else "$ask."}"
        return GuidedPrayer(prayer.title, listOf(open, said) + prayer.lines + close, listOf(open, carrying) + prayer.lines + close)
    }

    /** Every prayer kept in the app for this need, then the ones for any need. */
    fun spareTitles(category: String) = (prayers.getValue(category) + prayers.getValue("other")).map { it.title }
}

data class Page(val text: String, val first: Int)

private val SENTENCE = Regex("(?<=[.!?])\\s+")
fun sentences(text: String): List<String> = text.split(SENTENCE)

/**
 * Puts as many paragraphs on each page as fit there. `first` is the paragraph a page begins with.
 * A paragraph is only broken, between sentences, when it is too long for a page of its own.
 */
fun pagesOf(paragraphs: List<String>, fits: (String) -> Boolean): List<Page> {
    val pages = mutableListOf<Page>()
    paragraphs.forEachIndexed { first, paragraph ->
        (if (fits(paragraph)) listOf(paragraph) else sentences(paragraph)).forEachIndexed { i, part ->
            val joined = pages.lastOrNull()?.let { it.text + (if (i > 0) " " else "\n\n") + part }
            if (joined != null && fits(joined)) pages[pages.lastIndex] = pages.last().copy(text = joined) else pages += Page(part, first)
        }
    }
    return pages
}

/** As few pages as possible, and evenly filled, so none is left with a line or two. `tall` measures words, `room` is the space for them. */
fun evenPages(parts: List<String>, room: Float, tall: (String) -> Float): List<Page> {
    fun at(space: Float) = pagesOf(parts) { tall(it) <= space }
    var high = room
    var best = at(high)
    var low = high * 0.3f
    while (best.size > 1 && high - low > 4) {
        val middle = (low + high) / 2
        val next = at(middle)
        if (next.size > best.size) low = middle else { best = next; high = middle }
    }
    return best
}

private val LAST_WORDS = Regex(" (\\S+) (\\S+)$")

/** Ties the last words of a paragraph together, so a line never holds one word alone. */
fun tidy(text: String) = LAST_WORDS.replace(text) { m ->
    val (a, b) = m.destructured
    if (a.length + b.length < 8) "\u00a0$a\u00a0$b" else " $a\u00a0$b"
}

/** Every recorded line is stored under a name made from its own words, so a changed line can never play an old recording. */
fun clipId(text: String): String {
    var h = 0x811c9dc5.toInt()
    for (c in text) h = (h xor c.code) * 0x01000193
    return h.toUInt().toString(36)
}
