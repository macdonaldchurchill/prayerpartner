package app.prayerhelper.android.ui.session

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Reads a stage aloud with the phone's own text-to-speech voice (Milestone 6).
 * Uses whatever voice is installed on the phone; nothing is sent anywhere by this app.
 */
class SpeechReader(context: Context) {
    private var ready = false
    private var pending: String? = null
    private val engine: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
        if (ready) pending?.let { speak(it) }
        pending = null
    }
    var speaking by mutableStateOf(false)
        private set

    fun speak(text: String) {
        if (!ready) {
            pending = text
            return
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "stage")
        speaking = true
    }

    fun stop() {
        pending = null
        engine.stop()
        speaking = false
    }

    fun shutdown() {
        engine.stop()
        engine.shutdown()
    }
}

@Composable
fun rememberSpeechReader(): SpeechReader {
    val context = LocalContext.current
    val reader = remember(context) { SpeechReader(context) }
    DisposableEffect(reader) { onDispose { reader.shutdown() } }
    return reader
}
