package app.prayerhelper.android.core.ai

import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import org.json.JSONArray
import org.json.JSONObject

/** A Scripture passage the AI may choose: an id and a reference only (never text). */
data class AiCandidate(val id: String, val reference: String)

/**
 * Everything that can ever be sent to the AI proxy. There is deliberately no field for journal
 * entries, testimonies, reflections, the user's name or any other private text: the type cannot hold
 * them, so no later change can send them by accident.
 */
class AiRequest private constructor(
    val installId: String,
    val theme: PrayerTheme,
    val session: SessionType,
    val requestText: String?,
    val candidates: List<AiCandidate>,
    val appVersion: String,
) {
    fun toJson(): String = JSONObject()
        .put("v", PROTOCOL_VERSION)
        .put("installId", installId)
        .put("theme", theme.name)
        .put("session", session.name)
        .put("appVersion", appVersion)
        .also { if (requestText != null) it.put("requestText", requestText) }
        .put("candidates", JSONArray().also { list ->
            candidates.forEach { list.put(JSONObject().put("id", it.id).put("ref", it.reference)) }
        })
        .toString()

    companion object {
        const val PROTOCOL_VERSION = 1

        /**
         * The request allowed by [mode], or null when [mode] is [AiMode.OFF] (or there is nothing to choose
         * from). [requestText] is included only for [AiMode.REQUEST_TEXT].
         */
        fun forMode(
            mode: AiMode,
            installId: String,
            theme: PrayerTheme,
            session: SessionType,
            requestText: String?,
            candidates: List<AiCandidate>,
            appVersion: String,
        ): AiRequest? {
            if (mode == AiMode.OFF || candidates.isEmpty()) return null
            val text = if (mode == AiMode.REQUEST_TEXT) requestText?.trim()?.takeIf { it.isNotEmpty() } else null
            return AiRequest(installId, theme, session, text, candidates, appVersion)
        }
    }
}

/** AI-written content that passed every check. The Scripture is only an id from the approved list. */
data class AiContent(val scriptureId: String, val openingPrayer: String, val reflectionPrompt: String)

sealed interface AiResult {
    data class Success(val content: AiContent) : AiResult

    /** AI is off, not part of this build, or there was nothing to ask. Nothing was sent. */
    data object Disabled : AiResult

    /** The request could not be made or answered in time (offline, error, timeout). The curated content is used. */
    data object Unavailable : AiResult

    /** The proxy answered, but the answer failed the safety checks and was thrown away. */
    data class Rejected(val reason: String) : AiResult
}
