package foundation.prayerpartner.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.random.Random

/** Rain and one soft bell, made on the phone. No sound files. */
object RainSound {
    private const val RATE = 32000

    fun play(seconds: Float): () -> Unit {
        var track: AudioTrack? = null
        var stopped = false
        val lock = Any()
        thread(name = "rain") {
            val sound = make(seconds)
            synchronized(lock) {
                if (stopped) return@thread
                track = runCatching {
                    AudioTrack.Builder()
                        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(sound.size * 2).build()
                        .apply { write(sound, 0, sound.size); play() }
                }.getOrNull()
            }
        }
        return {
            synchronized(lock) {
                stopped = true
                track?.runCatching { stop(); release() }
                track = null
            }
        }
    }

    /** White noise through a wide band around 2400 Hz, and three bell notes: C, E and G. */
    fun make(seconds: Float): ShortArray {
        val out = ShortArray((seconds * RATE).toInt())
        val w = 2 * PI * 2400 / RATE
        val a = sin(w) / (2 * 0.4)
        val b0 = a / (1 + a)
        val a1 = -2 * cos(w) / (1 + a)
        val a2 = (1 - a) / (1 + a)
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        // Loudness moves the way the ear hears it: by equal steps of times, not of plus
        fun slide(from: Double, to: Double, share: Double) = from * exp(ln(to / from) * share.coerceIn(0.0, 1.0))
        val notes = doubleArrayOf(523.25, 659.25, 783.99)
        for (i in out.indices) {
            val t = i.toDouble() / RATE
            val x = Random.nextDouble() * 2 - 1
            val y = b0 * x - b0 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            val rain = if (t < 0.9) slide(0.0001, 0.045, t / 0.9) else if (t < seconds - 1.6) 0.045 else slide(0.045, 0.0001, (t - seconds + 1.6) / 1.6)
            var v = y * rain
            for (n in notes.indices) {
                val at = t - 0.1 - n * 0.16
                if (at < 0 || at > 1.4) continue
                v += sin(2 * PI * notes[n] * at) * if (at < 0.03) slide(0.0001, 0.05, at / 0.03) else slide(0.05, 0.0001, (at - 0.03) / 1.27)
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
