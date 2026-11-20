package app.prayerhelper.android.core.ai

import java.net.HttpURLConnection
import java.net.URL

/**
 * Talks to the AI proxy: one short HTTPS request per session, with a firm time limit and no retries.
 * It carries no key or secret: the proxy holds the provider's key on the server. Any failure simply
 * returns [AiResult.Unavailable], so prayer never waits on, or depends on, the network.
 *
 * @param allowInsecureForTests lets automated tests talk to a local server; never true in the app.
 */
class AiClient(
    private val proxyUrl: String,
    private val timeoutMillis: Int = TIMEOUT_MILLIS,
    private val allowInsecureForTests: Boolean = false,
) {
    suspend fun fetch(request: AiRequest): AiResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (!proxyUrl.startsWith("https://") && !(allowInsecureForTests && proxyUrl.startsWith("http://127.0.0.1"))) {
            return@withContext AiResult.Disabled
        }
        val body = request.toJson().toByteArray(Charsets.UTF_8)
        val connection = (URL(proxyUrl).openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.doOutput = true
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.outputStream.use { it.write(body) }
            if (connection.responseCode != 200) return@withContext AiResult.Unavailable
            val text = connection.inputStream.use { stream -> readAtMost(stream, MAX_RESPONSE_BYTES + 1) }
            if (text.size > MAX_RESPONSE_BYTES) return@withContext AiResult.Rejected("response too large")
            when (val check = AiOutputFilter.check(String(text, Charsets.UTF_8), request.candidates)) {
                is AiOutputFilter.Check.Passed -> AiResult.Success(check.content)
                is AiOutputFilter.Check.Failed -> AiResult.Rejected(check.reason)
            }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            AiResult.Unavailable
        } finally {
            connection.disconnect()
        }
    }

    /** Reads up to [limit] bytes (readNBytes needs a newer Android than this app supports). */
    private fun readAtMost(stream: java.io.InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(2048)
        while (out.size() < limit) {
            val n = stream.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    companion object {
        const val TIMEOUT_MILLIS = 6_000
        const val MAX_RESPONSE_BYTES = 16 * 1024
    }
}
