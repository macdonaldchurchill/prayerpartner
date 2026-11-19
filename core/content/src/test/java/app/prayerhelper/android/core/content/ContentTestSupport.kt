package app.prayerhelper.android.core.content

import androidx.test.core.app.ApplicationProvider
import android.content.Context

internal object ContentTestSupport {
    val context: Context get() = ApplicationProvider.getApplicationContext()
    val library: ContentLibrary by lazy { ContentLibrary.load(context) }
}
