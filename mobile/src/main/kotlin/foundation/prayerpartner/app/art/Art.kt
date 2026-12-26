package foundation.prayerpartner.app.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The painted pictures, shared with the website (`web/public/art`). Every scene is built from these layers. */
object Art {
    val SHEEP = listOf("sheep-open", "sheep-happy", "sheep-sleep", "sheep-water")

    // Pictures are drawn bigger than half the screen, so a phone with fewer dots gets smaller ones and keeps its memory
    private var scale = 1f
    private val kept = object : LruCache<String, Bitmap>(110 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount / 1024
    }
    private val door = Mutex()

    fun ready(context: Context) {
        val dm = context.resources.displayMetrics
        scale = (minOf(dm.widthPixels, dm.heightPixels) / 1080f * 1.1f).coerceIn(0.5f, 1f)
    }

    operator fun get(name: String): Bitmap? = kept[name]

    /** Holds the pictures a scene needs for as long as the caller holds the answer. */
    suspend fun load(context: Context, names: List<String>): Map<String, Bitmap> = withContext(Dispatchers.IO) {
        names.distinct().associateWith { name -> door.withLock { kept[name] ?: open(context, name).also { kept.put(name, it) } } }
    }

    private fun open(context: Context, name: String): Bitmap {
        val whole = context.assets.open("art/$name.webp").use { BitmapFactory.decodeStream(it) } ?: error(name)
        if (scale >= 0.99f || whole.width < 700) return whole
        return Bitmap.createScaledBitmap(whole, (whole.width * scale).toInt(), (whole.height * scale).toInt(), true)
    }
}

/** The pictures one scene is holding. */
typealias Pictures = Map<String, Bitmap>
