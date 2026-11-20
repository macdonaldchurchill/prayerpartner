package app.prayerhelper.android.core.content

import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import java.time.LocalDate

/** The praise stage's content with Scripture text filled in from the Bible database. */
sealed interface ResolvedPraise {
    data class PsalmText(val passage: Passage) : ResolvedPraise
    data class HymnText(val hymn: Hymn) : ResolvedPraise
}

/** Everything a guided session shows, ready to display (Scripture text from the database, never edited). */
data class ResolvedSession(
    val openingPrayer: String,
    val scriptureIntro: String,
    val scripture: Passage,
    val meditationPrompt: String,
    val praise: ResolvedPraise,
    val stillnessIntro: String,
    val personalPrompt: String,
    val thanksgiving: Passage,
    val closingPrayer: String,
)

/** Chooses a session's content for a prayer day and reads its Scripture from the bundled Bible. */
class SessionContentResolver(private val selector: ContentSelector, private val bible: BibleDatabase) {

    /** The approved passage [id] with its text from the Bible database, or null if it is not in the library. */
    fun passageById(id: String, translation: ScriptureTranslation): Pair<ScripturePassage, Passage>? {
        val entry = selector.passageById(id) ?: return null
        return bible.passage(entry.reference, translation)?.let { entry to it }
    }

    fun candidates(day: LocalDate, theme: PrayerTheme, session: SessionType) = selector.candidates(day, theme, session)

    fun resolve(day: LocalDate, theme: PrayerTheme, session: SessionType, translation: ScriptureTranslation): ResolvedSession {
        val c = selector.select(day, theme, session)
        fun passage(ref: BibleReference) =
            checkNotNull(bible.passage(ref, translation)) { "$ref is missing in ${translation.code}" }
        return ResolvedSession(
            openingPrayer = c.openingPrayer.text,
            scriptureIntro = c.passage.intro,
            scripture = passage(c.passage.reference),
            meditationPrompt = c.meditationPrompt.text,
            praise = when (val p = c.praise) {
                is PraiseItem.PsalmPraise -> ResolvedPraise.PsalmText(passage(p.reference))
                is PraiseItem.HymnPraise -> ResolvedPraise.HymnText(p.hymn)
            },
            stillnessIntro = c.stillnessIntro.text,
            personalPrompt = c.personalPrompt.text,
            thanksgiving = passage(c.thanksgiving),
            closingPrayer = c.closingPrayer.text,
        )
    }
}
