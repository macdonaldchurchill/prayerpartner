package app.prayerhelper.android.core.ai

import org.json.JSONException
import org.json.JSONObject

/**
 * Checks everything the AI proxy returns before the app uses it (decision D12, rule R19):
 * - the Scripture must be an id from the approved list sent with the request, never free text;
 * - the prayer and question must be plain, short text with no Bible verse, reference, quotation, link,
 *   markup or promise of a result.
 * Anything that fails is thrown away and the curated content is used instead.
 */
object AiOutputFilter {
    const val MAX_PRAYER = 700
    const val MAX_PROMPT = 300

    private val reference = Regex("""\b(?:[1-3]\s?)?[A-Za-z]{2,}\.?\s+\d{1,3}\s*[:.]\s*\d{1,3}""")
    private val link = Regex("""(?i)(https?://|www\.|\.com\b|\.org\b|\.net\b)""")
    private val markup = Regex("""[<>{}\[\]`#*_~|\\]""")
    private val quoted = Regex("""[“"]([^”"]{1,400})[”"]""")
    private val promises = listOf(
        "guarantee", "i promise you", "you will be healed", "you will be cured", "god will certainly",
        "cannot fail", "will definitely", "he will surely heal", "thus says the lord", "god told me",
    )

    sealed interface Check {
        data class Passed(val content: AiContent) : Check
        data class Failed(val reason: String) : Check
    }

    fun check(json: String, candidates: List<AiCandidate>): Check {
        val obj = try { JSONObject(json) } catch (_: JSONException) { return Check.Failed("not valid JSON") }
        val scriptureId = obj.optString("scriptureId")
        if (candidates.none { it.id == scriptureId }) return Check.Failed("scripture is not on the approved list")
        val prayer = obj.optString("prayer").trim()
        val prompt = obj.optString("prompt").trim()
        validateText("prayer", prayer, MAX_PRAYER)?.let { return Check.Failed(it) }
        validateText("prompt", prompt, MAX_PROMPT)?.let { return Check.Failed(it) }
        return Check.Passed(AiContent(scriptureId, prayer, prompt))
    }

    private fun validateText(name: String, text: String, max: Int): String? {
        if (text.isEmpty()) return "$name is empty"
        if (text.length > max) return "$name is too long"
        if (reference.containsMatchIn(text)) return "$name contains a Bible reference"
        if (link.containsMatchIn(text)) return "$name contains a link"
        if (markup.containsMatchIn(text)) return "$name contains markup"
        if (quoted.findAll(text).any { it.groupValues[1].trim().split(Regex("\\s+")).size >= 7 }) return "$name contains a long quotation"
        val lower = text.lowercase()
        promises.firstOrNull { it in lower }?.let { return "$name makes a promise of a result" }
        return null
    }
}
