package app.prayerhelper.android.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import app.prayerhelper.android.R

/** Plays and stops the ambient loop (so screens and tests can use a stand-in). */
interface AmbientPlayer {
    val isPlaying: Boolean
    fun start(volume: Float)
    fun setVolume(volume: Float)
    fun stop()
}

/**
 * The soft ambient loop (self-produced, see docs/LICENSES.md). Played only during stillness and personal
 * prayer, only when the user has switched it on, and stopped the moment the session is left.
 */
class MediaAmbientPlayer(private val context: Context) : AmbientPlayer {
    private var player: MediaPlayer? = null
    override val isPlaying: Boolean get() = player != null

    override fun start(volume: Float) {
        if (player != null) return setVolume(volume)
        player = runCatching {
            MediaPlayer.create(
                context, R.raw.ambient_loop,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                android.media.AudioManager.AUDIO_SESSION_ID_GENERATE,
            )?.apply {
                isLooping = true
                setVolume(volume, volume)
                start()
            }
        }.getOrNull()
    }

    override fun setVolume(volume: Float) {
        runCatching { player?.setVolume(volume, volume) }
    }

    override fun stop() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
    }
}
