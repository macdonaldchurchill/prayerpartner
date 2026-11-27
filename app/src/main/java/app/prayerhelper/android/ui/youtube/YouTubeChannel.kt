package app.prayerhelper.android.ui.youtube

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import app.prayerhelper.android.R

/**
 * The official channel (permanent requirement R22). It is only a stored link:
 * Prayer Partner has no internet permission. The YouTube app or the browser
 * fetches the content when, and only if, the user chooses to open it.
 */
object YouTubeChannel {
    const val URL = "https://www.youtube.com/@prayer.partner?sub_confirmation=1"
    const val YOUTUBE_APP_PACKAGE = "com.google.android.youtube"

    /** The YouTube app first, then any browser. Returns false if neither exists. */
    fun open(launch: (Intent) -> Unit): Boolean {
        val uri = Uri.parse(URL)
        val attempts = listOf(
            Intent(Intent.ACTION_VIEW, uri).setPackage(YOUTUBE_APP_PACKAGE),
            Intent(Intent.ACTION_VIEW, uri),
        )
        for (intent in attempts) {
            try {
                launch(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: ActivityNotFoundException) {
                // try the next option
            }
        }
        return false
    }

    fun open(context: Context) {
        if (!open { context.startActivity(it) }) {
            Toast.makeText(context, R.string.youtube_unavailable, Toast.LENGTH_LONG).show()
        }
    }
}
