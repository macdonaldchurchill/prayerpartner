package app.prayerhelper.android.ai

import app.prayerhelper.android.core.ai.AiCandidate
import app.prayerhelper.android.core.ai.AiClient
import app.prayerhelper.android.core.ai.AiContent
import app.prayerhelper.android.core.ai.AiRequest
import app.prayerhelper.android.core.ai.AiResult
import app.prayerhelper.android.core.content.SessionContentResolver
import app.prayerhelper.android.core.data.settings.SettingsRepository
import app.prayerhelper.android.core.domain.AiMode
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import java.io.File
import java.time.LocalDate
import org.json.JSONObject

/**
 * Asks the AI proxy for one session's prayer and question, only when the user has allowed it.
 *
 * - Nothing is sent unless this build has an AI proxy ([client] not null) and the user's mode is not OFF.
 * - The request text is included only in [AiMode.REQUEST_TEXT]. Journal entries, testimonies and
 *   reflections are never passed to this class at all.
 * - The answer is kept (Group C: never backed up) so reopening the same session makes no second request.
 * - Any failure returns a result the caller treats as "use the curated content".
 */
class AiSessionService(
    private val settings: SettingsRepository,
    private val resolver: SessionContentResolver,
    private val client: AiClient?,
    private val cacheFile: File,
    private val appVersion: String,
) {
    suspend fun fetch(day: LocalDate, theme: PrayerTheme, session: SessionType, requestText: String?): AiResult {
        val mode = settings.current().aiMode
        if (client == null || mode == AiMode.OFF) return AiResult.Disabled
        val candidates = resolver.candidates(day, theme, session).map { AiCandidate(it.id, it.reference.toString()) }
        val request = AiRequest.forMode(mode, settings.aiInstallId(), theme, session, requestText, candidates, appVersion)
            ?: return AiResult.Disabled
        val key = "$day|${session.name}|${theme.name}|${mode.name}|${request.requestText?.hashCode() ?: 0}"
        readCache(key)?.let { cached -> if (candidates.any { it.id == cached.scriptureId }) return AiResult.Success(cached) }
        val result = client.fetch(request)
        if (result is AiResult.Success) writeCache(key, result.content)
        return result
    }

    private fun readCache(key: String): AiContent? = runCatching {
        JSONObject(cacheFile.readText()).optJSONObject(key)?.let {
            AiContent(it.getString("scriptureId"), it.getString("prayer"), it.getString("prompt"))
        }
    }.getOrNull()

    private fun writeCache(key: String, content: AiContent) {
        runCatching {
            val all = runCatching { JSONObject(cacheFile.readText()) }.getOrDefault(JSONObject())
            // Keep the cache small: only the most recent few sessions.
            while (all.length() >= MAX_CACHED) all.remove(all.keys().next())
            all.put(key, JSONObject().put("scriptureId", content.scriptureId).put("prayer", content.openingPrayer).put("prompt", content.reflectionPrompt))
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(all.toString())
        }
    }

    private companion object {
        const val MAX_CACHED = 12
    }
}
