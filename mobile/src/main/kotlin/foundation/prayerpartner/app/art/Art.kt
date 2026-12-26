package foundation.prayerpartner.app.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

/** The painted pictures, shared with the website (`web/public/art`). Every scene is built from these layers. */
object Art {
    val SHEEP = listOf("sheep-open", "sheep-happy", "sheep-sleep", wool("sheep-open"), wool("sheep-happy"), wool("sheep-sleep"))
    val SHEPHERD = listOf("shepherd", "shepherd+held-wool")

    /** The part of a sheep that water can fill, ready to be coloured. */
    fun wool(sheep: String) = "$sheep+sheep-water"

    // Pictures are drawn bigger than half the screen, so a phone with fewer dots gets smaller ones and keeps its memory
    private var scale = 1f
    private val kept = object : LruCache<String, Bitmap>(110 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount / 1024
    }

    fun ready(context: Context) {
        val dm = context.resources.displayMetrics
        scale = (minOf(dm.widthPixels, dm.heightPixels) / 1080f * 1.1f).coerceIn(0.5f, 1f)
    }

    operator fun get(name: String): Bitmap? = kept[name]

    /** Holds the pictures a scene needs for as long as the caller holds the answer. */
    suspend fun load(context: Context, names: List<String>): Map<String, Bitmap> = withContext(Dispatchers.IO) {
        names.distinct().map { name -> async { name to (kept[name] ?: open(context, name).also { kept.put(name, it) }) } }.awaitAll().toMap()
    }

    private fun open(context: Context, name: String): Bitmap {
        if ('+' in name) return bake(open(context, name.substringBefore('+')), open(context, name.substringAfter('+')))
        val whole = context.assets.open("art/$name.webp").use { BitmapFactory.decodeStream(it) } ?: error(name)
        if (scale >= 0.99f || whole.width < 700) return whole
        return Bitmap.createScaledBitmap(whole, (whole.width * scale).toInt(), (whole.height * scale).toInt(), true)
    }

    /**
     * Cuts out the wool and makes it a little paler, so that multiplied by the colour of water it looks wet and its brush strokes
     * still show. The held sheep is painted very pale, so its curls are made stronger. Done once, so that every moment after is easy.
     */
    private fun bake(paint: Bitmap, mask: Bitmap): Bitmap {
        val w = paint.width
        val h = paint.height
        val px = IntArray(w * h).also { paint.getPixels(it, 0, w, 0, 0, w, h) }
        val shape = IntArray(w * h).also { (if (mask.width == w && mask.height == h) mask else Bitmap.createScaledBitmap(mask, w, h, true)).getPixels(it, 0, w, 0, 0, w, h) }
        fun grey(p: Int) = ((p shr 16 and 255) + (p shr 8 and 255) + (p and 255)) / 3f
        var sum = 0.0
        var n = 0
        for (i in px.indices) if (shape[i] ushr 24 > 200 && px[i] ushr 24 > 200) { sum += grey(px[i]); n++ }
        val mean = (sum / maxOf(1, n)).toFloat()
        val strong = if (mean > 205) 0.5f else 0f
        for (i in px.indices) {
            val p = px[i]
            val a = (shape[i] ushr 24) * (p ushr 24) / 255
            if (a == 0) { px[i] = 0; continue }
            val g = (((135 + (grey(p) - mean) * 2.6f) / 255).coerceIn(0f, 1f) * 2 - 1) * strong
            fun tone(v: Int): Int {
                val pale = v * 0.66f + 87
                return (if (g < 0) pale * (1 + g) else pale + (255 - pale) * g).toInt().coerceIn(0, 255)
            }
            px[i] = (a shl 24) or (tone(p shr 16 and 255) shl 16) or (tone(p shr 8 and 255) shl 8) or tone(p and 255)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }
}

/** The pictures one scene is holding. */
typealias Pictures = Map<String, Bitmap>
