package app.prayerhelper.android.core.content

import android.content.Context
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import org.json.JSONArray
import org.json.JSONObject

enum class PassageLength { SHORT, MEDIUM }

/** A Scripture passage with a short, factual introduction (the text comes from the Bible database). */
data class ScripturePassage(
    val id: String,
    val reference: BibleReference,
    /** Empty means suitable for every theme (the general pool). */
    val themes: Set<PrayerTheme>,
    val length: PassageLength,
    val intro: String,
)

/** A Psalm for praise or thanksgiving: the full reference, and a shorter one for brief sessions. */
data class PsalmReading(val id: String, val reference: BibleReference, val shortReference: BibleReference)

/** A traditional hymn (the opening stanzas and any refrain), shown in the praise stage. */
data class Hymn(
    val id: String,
    val title: String,
    val author: String,
    val year: Int,
    /** Empty means suitable for every session. */
    val sessions: Set<SessionType>,
    val stanzas: List<String>,
)

/** An original prayer or prompt (never a Scripture quotation). Empty sets mean "any". */
data class DevotionalText(val id: String, val themes: Set<PrayerTheme>, val sessions: Set<SessionType>, val text: String)

/** The reviewed launch library (decision D9), bundled as `content/library.json`. */
data class ContentLibrary(
    val version: Int,
    val passages: List<ScripturePassage>,
    val praise: List<PsalmReading>,
    val hymns: List<Hymn>,
    val thanksgiving: List<PsalmReading>,
    val openingPrayers: List<DevotionalText>,
    val closingPrayers: List<DevotionalText>,
    val stillnessIntros: List<DevotionalText>,
    val personalPrompts: List<DevotionalText>,
    val meditationPrompts: List<DevotionalText>,
) {
    /** Every Scripture reference in the library, for checking against the Bible database. */
    val allReferences: List<BibleReference>
        get() = passages.map { it.reference } + (praise + thanksgiving).flatMap { listOf(it.reference, it.shortReference) }

    companion object {
        private const val ASSET = "content/library.json"

        fun load(context: Context): ContentLibrary =
            parse(context.assets.open(ASSET).bufferedReader().use { it.readText() })

        fun parse(json: String): ContentLibrary {
            val root = JSONObject(json)
            return ContentLibrary(
                version = root.getInt("version"),
                passages = root.getJSONArray("passages").objects().map {
                    ScripturePassage(
                        id = it.getString("id"),
                        reference = BibleReference.parse(it.getString("ref")),
                        themes = it.getJSONArray("themes").strings().map(PrayerTheme::valueOf).toSet(),
                        length = PassageLength.valueOf(it.getString("length")),
                        intro = it.getString("intro"),
                    )
                },
                praise = root.getJSONArray("praise").psalms(),
                hymns = root.getJSONArray("hymns").objects().map {
                    Hymn(
                        id = it.getString("id"),
                        title = it.getString("title"),
                        author = it.getString("author"),
                        year = it.getInt("year"),
                        sessions = it.getJSONArray("sessions").strings().map(SessionType::valueOf).toSet(),
                        stanzas = it.getJSONArray("stanzas").strings(),
                    )
                },
                thanksgiving = root.getJSONArray("thanksgiving").psalms(),
                openingPrayers = root.getJSONArray("openingPrayers").texts(),
                closingPrayers = root.getJSONArray("closingPrayers").texts(),
                stillnessIntros = root.getJSONArray("stillnessIntros").texts(),
                personalPrompts = root.getJSONArray("personalPrompts").texts(),
                meditationPrompts = root.getJSONArray("meditationPrompts").texts(),
            )
        }

        private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
        private fun JSONArray.strings() = (0 until length()).map { getString(it) }
        private fun JSONArray.psalms() = objects().map {
            PsalmReading(it.getString("id"), BibleReference.parse(it.getString("ref")), BibleReference.parse(it.getString("shortRef")))
        }
        private fun JSONArray.texts() = objects().map {
            DevotionalText(
                id = it.getString("id"),
                themes = it.getJSONArray("themes").strings().map(PrayerTheme::valueOf).toSet(),
                sessions = it.getJSONArray("sessions").strings().map(SessionType::valueOf).toSet(),
                text = it.getString("text"),
            )
        }
    }
}
