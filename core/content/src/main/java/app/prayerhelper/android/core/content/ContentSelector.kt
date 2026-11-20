package app.prayerhelper.android.core.content

import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import java.time.LocalDate

/** Everything one guided session shows, in stage order (rule R12). References only; text comes from the Bible database. */
data class SessionContent(
    val openingPrayer: DevotionalText,
    val passage: ScripturePassage,
    val meditationPrompt: DevotionalText,
    val praise: PraiseItem,
    val stillnessIntro: DevotionalText,
    val personalPrompt: DevotionalText,
    val thanksgiving: BibleReference,
    val closingPrayer: DevotionalText,
)

/** What the praise stage shows: a Psalm (text from the Bible database) or a traditional hymn. */
sealed interface PraiseItem {
    data class PsalmPraise(val reference: BibleReference) : PraiseItem
    data class HymnPraise(val hymn: Hymn) : PraiseItem
}

/**
 * Chooses each session's content by a fixed rotation over the prayer day, so the
 * same day always shows the same content and no history needs to be stored.
 *
 * - Morning and evening read MEDIUM passages (themed + general), the evening half
 *   a cycle behind the morning, so a passage never returns within 14 days.
 * - The afternoon reads SHORT passages.
 * - Pools are shuffled once per theme with a fixed seed, so themes do not move in step.
 * - Praise alternates between a Psalm and a traditional hymn from day to day (and from
 *   session to session within a day), so a prayer day mixes both.
 * - Praise and thanksgiving Psalms use the full reading in the morning and the
 *   short one later; each session is offset so a day never repeats a Psalm.
 */
class ContentSelector(private val library: ContentLibrary) {

    private val mediumPools = PrayerTheme.entries.associateWith { pool(it, PassageLength.MEDIUM) }
    private val shortPools = PrayerTheme.entries.associateWith { pool(it, PassageLength.SHORT) }

    fun select(day: LocalDate, theme: PrayerTheme, session: SessionType): SessionContent {
        val d = day.toEpochDay()
        val s = session.ordinal
        val passage = when (session) {
            SessionType.MORNING -> mediumPools.getValue(theme).at(d)
            SessionType.AFTERNOON -> shortPools.getValue(theme).at(d)
            SessionType.EVENING -> mediumPools.getValue(theme).let { it.at(d + it.size / 2) }
        }
        val psalm = library.praise.at(d + s * library.praise.size / 3)
        val hymns = library.hymns.filter { it.sessions.isEmpty() || session in it.sessions }
        val praise: PraiseItem =
            if (hymns.isEmpty() || Math.floorMod(d + s, 2L) == 0L) {
                PraiseItem.PsalmPraise(if (session == SessionType.MORNING) psalm.reference else psalm.shortReference)
            } else {
                PraiseItem.HymnPraise(hymns.at(d / 2 + s * hymns.size / 3))
            }
        val thanks = library.thanksgiving.at(d + s * library.thanksgiving.size / 3)
        return SessionContent(
            openingPrayer = library.openingPrayers.matching(theme, session).at(d + 2L * s),
            passage = passage,
            meditationPrompt = library.meditationPrompts.matching(theme, session).let { it.at(d + s * (it.size / 3).toLong()) },
            praise = praise,
            stillnessIntro = library.stillnessIntros.matching(theme, session).at(d),
            personalPrompt = library.personalPrompts.matching(theme, session).at(d),
            thanksgiving = if (session == SessionType.MORNING) thanks.reference else thanks.shortReference,
            closingPrayer = library.closingPrayers.matching(theme, session).at(d),
        )
    }

    /**
     * The passages the AI may choose from for [session] on [day] (rule R19: Scripture only from the
     * approved library). The curated pick for the day comes first, then the rest of the theme's pool.
     */
    fun candidates(day: LocalDate, theme: PrayerTheme, session: SessionType, limit: Int = 12): List<ScripturePassage> {
        val d = day.toEpochDay()
        val pool = if (session == SessionType.AFTERNOON) shortPools.getValue(theme) else mediumPools.getValue(theme)
        val start = when (session) {
            SessionType.EVENING -> d + pool.size / 2
            else -> d
        }
        return (0 until minOf(limit, pool.size)).map { pool.at(start + it) }
    }

    fun passageById(id: String): ScripturePassage? = library.passages.firstOrNull { it.id == id }

    private fun pool(theme: PrayerTheme, length: PassageLength): List<ScripturePassage> {
        val items = library.passages
            .filter { it.length == length && (it.themes.isEmpty() || theme in it.themes) }
            .sortedBy { it.id }
        check(items.isNotEmpty()) { "No $length passages for $theme" }
        return items.shuffled(seed = 0x5EED_0000L + theme.ordinal)
    }

    /** Theme-specific texts first, then general ones, each in library order. */
    private fun List<DevotionalText>.matching(theme: PrayerTheme, session: SessionType): List<DevotionalText> {
        val forSession = filter { it.sessions.isEmpty() || session in it.sessions }
        val result = forSession.filter { theme in it.themes } + forSession.filter { it.themes.isEmpty() }
        check(result.isNotEmpty()) { "No content for $theme $session" }
        return result
    }

    private companion object {
        fun <T> List<T>.at(index: Long): T = this[Math.floorMod(index, size.toLong()).toInt()]

        /** Fisher–Yates with a fixed linear congruential generator, stable on every device and Java version. */
        fun <T> List<T>.shuffled(seed: Long): List<T> {
            val out = toMutableList()
            var state = seed
            for (i in out.indices.reversed()) {
                state = (state * 6364136223846793005L + 1442695040888963407L)
                val j = Math.floorMod(state ushr 33, (i + 1).toLong()).toInt()
                val tmp = out[i]; out[i] = out[j]; out[j] = tmp
            }
            return out
        }
    }
}
