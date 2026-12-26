package foundation.prayerpartner.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import foundation.prayerpartner.app.data.clipId
import java.io.IOException

/**
 * The natural voice. Every line was recorded once and ships with the app, so nothing is sent anywhere,
 * however many times it is heard. Each line follows the one before it.
 */
class Voice(private val context: Context) {
    private var player: MediaPlayer? = null
    private var next: MediaPlayer? = null
    private var turn = 0
    private var onPause: () -> Unit = {}

    fun read(lines: List<String>, from: Int, onLine: (Int) -> Unit, onPause: () -> Unit, onEnd: () -> Unit) {
        stop()
        this.onPause = onPause
        say(lines, from, open(lines.getOrNull(from)), turn, onLine, onEnd)
    }

    private fun say(lines: List<String>, at: Int, clip: MediaPlayer?, mine: Int, onLine: (Int) -> Unit, onEnd: () -> Unit) {
        if (mine != turn) { clip?.release(); return }
        player?.release()
        player = clip
        if (clip == null) return onEnd()
        next = open(lines.getOrNull(at + 1))
        clip.setOnCompletionListener {
            val after = next
            next = null
            say(lines, at + 1, after, mine, onLine, onEnd)
        }
        onLine(at)
        clip.start()
    }

    private fun open(line: String?): MediaPlayer? {
        if (line == null) return null
        return try {
            context.assets.openFd("voice/${clipId(line)}.mp3").use { file ->
                MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    setDataSource(file.fileDescriptor, file.startOffset, file.length)
                    prepare()
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    fun pause() { player?.takeIf { it.isPlaying }?.pause() }
    fun resume() { player?.start() }

    /** Once the app is left there is no button in sight, so the voice waits. */
    fun hidden() {
        if (player?.isPlaying == true) { pause(); onPause() }
    }

    fun stop() {
        turn++
        player?.release()
        next?.release()
        player = null
        next = null
    }
}
