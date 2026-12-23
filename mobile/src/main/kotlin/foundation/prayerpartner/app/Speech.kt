package foundation.prayerpartner.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Reads prayers aloud, sentence by sentence, so Pause can carry on from the same place. */
class Speech(context: Context, private val onDone: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var parts = emptyList<String>()
    private var at = 0
    private var speaking = false
    private var turn = 0

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        main.post {
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                prepare()
                if (speaking) say()
            } else if (speaking) finish()
        }
    }

    private fun prepare() {
        // The prayers are in English, so keep the phone's own English voice or fall back to a British one.
        val own = Locale.getDefault()
        if (own.language != "en" || tts.setLanguage(own) < TextToSpeech.LANG_AVAILABLE) tts.setLanguage(Locale.UK)
        tts.setSpeechRate(0.88f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) = Unit
            override fun onDone(id: String) = next(id)
            @Deprecated("Deprecated in Java")
            override fun onError(id: String) = next(id)
        })
    }

    private fun next(id: String) {
        main.post {
            if (speaking && id == "$turn:$at") {
                at += 1
                if (at >= parts.size) finish() else say()
            }
        }
    }

    fun start(text: String) {
        turn += 1
        parts = text.split(Regex("(?<=[.!?;:])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        at = 0
        speaking = parts.isNotEmpty()
        if (ready && speaking) say()
    }

    fun pause() {
        speaking = false
        tts.stop()
    }

    fun resume() {
        if (at >= parts.size) return
        speaking = true
        if (ready) say()
    }

    fun stop() {
        turn += 1
        speaking = false
        parts = emptyList()
        tts.stop()
    }

    fun close() = tts.shutdown()

    private fun say() {
        if (tts.speak(parts[at], TextToSpeech.QUEUE_FLUSH, null, "$turn:$at") == TextToSpeech.ERROR) finish()
    }

    private fun finish() {
        speaking = false
        at = parts.size
        onDone()
    }
}
