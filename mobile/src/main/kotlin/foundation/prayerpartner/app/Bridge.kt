package foundation.prayerpartner.app

import android.webkit.JavascriptInterface

/** The only things the screens may ask the phone to do. Called off the main thread. */
class Bridge(private val app: MainActivity) {
    private fun ui(block: () -> Unit) = app.runOnUiThread(block)

    @JavascriptInterface fun sync(json: String) = Reminders(app.applicationContext).sync(json)
    @JavascriptInterface fun status(): String = app.reminderStatus()
    @JavascriptInterface fun askReminders() = ui(app::askReminders)
    @JavascriptInterface fun appSettings() = ui(app::openAppSettings)
    @JavascriptInterface fun testReminder(seconds: Int) = Reminders(app.applicationContext).test(seconds.coerceIn(1, 60))

    @JavascriptInterface fun speak(text: String) = ui { app.speech.start(text) }
    @JavascriptInterface fun pauseSpeech() = ui { app.speech.pause() }
    @JavascriptInterface fun resumeSpeech() = ui { app.speech.resume() }
    @JavascriptInterface fun stopSpeech() = ui { app.speech.stop() }

    @JavascriptInterface fun saveText(name: String, text: String) = ui { app.saveText(name, text) }
    @JavascriptInterface fun sharePicture(base64: String, text: String) = ui { app.sharePicture(base64, text) }
    @JavascriptInterface fun keepAwake(on: Boolean) = ui { app.keepAwake(on) }
    @JavascriptInterface fun dusk(on: Boolean) = ui { app.dusk(on) }
}
