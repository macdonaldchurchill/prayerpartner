package foundation.prayerpartner.app.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Small pieces every moving picture shares: backgrounds, rain, petals, stars and light. Sizes are in dp. */
class Frame(val c: Canvas, val pics: Pictures, val w: Float, val h: Float, val t: Float, val dt: Float, val calm: Boolean) {
    operator fun get(name: String): Bitmap? = pics[name]
}

internal val picture = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
internal val fill = Paint(Paint.ANTI_ALIAS_FLAG)
internal val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
internal val light = PorterDuffXfermode(PorterDuff.Mode.ADD)
private val box = RectF()
private val path = Path()

internal fun rgba(rgb: Int, alpha: Float) = (rgb and 0xffffff) or ((alpha.coerceIn(0f, 1f) * 255).toInt() shl 24)

internal fun Canvas.image(img: Bitmap, x: Float, y: Float, w: Float, h: Float, alpha: Float = 1f) {
    picture.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
    box.set(x, y, x + w, y + h)
    drawBitmap(img, null, box, picture)
    picture.alpha = 255
}

internal fun Canvas.oval(x: Float, y: Float, rx: Float, ry: Float, color: Int) {
    fill.color = color
    box.set(x - rx, y - ry, x + rx, y + ry)
    drawOval(box, fill)
}

/** Where a 1080 x 1920 painting sits: `s` scale, `x`/`y` offset. */
class Place(val s: Float, val x: Float, val y: Float)

/** Shows at least `width` x `height` of the painting around (cx, cy), and never past its edges. */
fun place(w: Float, h: Float, cx: Float, cy: Float, width: Float, height: Float, zoom: Float = 1f): Place {
    val s = maxOf(min(w / width, h / height) * zoom, w / 1080, h / 1920)
    fun hold(v: Float, size: Float, full: Float) = min(0f, max(size - full * s, v))
    return Place(s, hold(w / 2 - cx * s, w, 1080f), hold(h / 2 - cy * s, h, 1920f))
}

fun Frame.layer(name: String, p: Place, alpha: Float = 1f, dx: Float = 0f, grow: Float = 1f) {
    val img = this[name] ?: return
    if (alpha <= 0) return
    val w = 1080 * p.s * grow
    val h = 1920 * p.s * grow
    c.image(img, p.x - (w - 1080 * p.s) / 2 + dx, p.y - (h - 1920 * p.s) / 2, w, h, alpha)
}

/** The sky slides slowly behind the still hills. */
fun drift(t: Float, p: Place) = sin(t * 0.11f) * 26 * p.s

fun Frame.rays(x: Float, y: Float, r: Float, alpha: Float, color: Int = 0xfff4c8) {
    fill.shader = RadialGradient(x, y, max(1f, r), rgba(color, alpha), rgba(color, 0f), Shader.TileMode.CLAMP)
    fill.xfermode = light
    box.set(x - r, y - r, x + r, y + r)
    for (i in 0 until 9) {
        val a = i / 9f * 2 * PI.toFloat() + t * 0.045f
        val spread = 0.09f + 0.05f * sin(t * 0.7f + i * 1.7f)
        c.drawArc(box, deg(a - spread), deg(spread * 2), true, fill)
    }
    fill.xfermode = null
    fill.shader = null
}

internal fun deg(rad: Float) = rad * 180 / PI.toFloat()

fun Frame.glow(x: Float, y: Float, r: Float, color: Int, alpha: Float) {
    fill.shader = RadialGradient(x, y, max(1f, r), rgba(color, alpha), rgba(color, 0f), Shader.TileMode.CLAMP)
    fill.xfermode = light
    c.drawRect(x - r, y - r, x + r, y + r, fill)
    fill.xfermode = null
    fill.shader = null
}

fun Frame.petals(count: Int, up: Boolean = false) {
    for (i in 0 until count) {
        val p = (t * (0.045f + (i % 5) * 0.012f) + i * 0.618f) % 1
        val x = ((i * 0.381f + p * 0.45f) % 1.1f) * w + sin(t * 1.1f + i * 2) * 14
        val y = (if (up) 1 - p else p) * h * 1.1f - h * 0.05f
        c.save()
        c.translate(x, y)
        c.rotate(deg(t * 0.9f + i))
        c.scale(1f, 0.45f + 0.4f * sin(t * 2 + i))
        c.oval(0f, 0f, 5.5f, 3.6f, rgba(if (i % 3 != 0) 0xffffff else 0xffe9b0, sin(p * PI.toFloat()) * 0.9f))
        c.restore()
    }
}

fun Frame.stars(h: Float) {
    for (i in 0 until 70) {
        val x = ((i * 0.6180339f) % 1) * w
        val y = ((i * 0.7548776f) % 1).pow(1.3f) * h
        c.oval(x, y, 0.8f + (i % 4) * 0.45f, 0.8f + (i % 4) * 0.45f, rgba(0xffffff, (0.45f + 0.4f * sin(t * (0.8f + (i % 5) * 0.3f) + i)) * (1 - y / h)))
    }
}

fun Frame.fireflies(top: Float) {
    for (i in 0 until 12) {
        val x = ((i * 0.618f) % 1) * w + sin(t * 0.5f + i * 2) * 26
        val y = top + ((i * 0.37f) % 1) * (h - top) + cos(t * 0.6f + i) * 16
        glow(x, y, 9f, 0xffe88c, 0.9f * max(0f, sin(t * 1.2f + i * 1.9f)))
    }
}

const val DROP = 0xe6f4ff

/** Rain and splashes in whatever units the caller draws in. `unit` is one world unit in those units. */
class Rain {
    class Drop(val x: Float, var y: Float, val floor: Float, val into: Boolean, var v: Float, val len: Float)
    private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val r: Float)

    private val drops = ArrayList<Drop>()
    private val bits = ArrayList<Bit>()
    private var owed = 0f

    fun splash(x: Float, y: Float, n: Int, power: Float, unit: Float = 1f) {
        if (bits.size > 170) return
        repeat(n) {
            val a = PI.toFloat() * (1.12f + Random.nextFloat() * 0.76f)
            val v = power * unit * (0.5f + Random.nextFloat() * 0.7f)
            bits += Bit(x, y, cos(a) * v, sin(a) * v, 1f, (1.4f + Random.nextFloat() * 2.4f) * unit)
        }
    }

    fun fall(rate: Float, dt: Float, unit: Float = 1f, make: (add: (x: Float, y: Float, floor: Float, into: Boolean) -> Unit) -> Unit) {
        owed += rate * dt
        while (owed >= 1) {
            owed -= 1
            make { x, y, floor, into -> drops += Drop(x, y, floor, into, (520 + Random.nextFloat() * 180) * unit, (13 + Random.nextFloat() * 11) * unit) }
        }
    }

    fun draw(c: Canvas, dt: Float, unit: Float = 1f, onLand: (Drop) -> Unit = {}) {
        line.color = rgba(DROP, 0.85f)
        line.strokeWidth = 2.6f * unit
        path.rewind()
        val each = drops.iterator()
        while (each.hasNext()) {
            val d = each.next()
            d.y += d.v * dt
            d.v += 480 * unit * dt
            if (d.y >= d.floor) {
                if (Random.nextFloat() < 0.5f) splash(d.x, d.floor, 2, 95f, unit)
                onLand(d)
                each.remove()
            } else {
                path.moveTo(d.x, d.y - d.len)
                path.lineTo(d.x, d.y)
            }
        }
        c.drawPath(path, line)
    }

    fun drawBits(c: Canvas, dt: Float, unit: Float = 1f) {
        val each = bits.iterator()
        while (each.hasNext()) {
            val s = each.next()
            s.life -= dt * 1.7f
            s.vy += 760 * unit * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            if (s.life <= 0) each.remove() else c.oval(s.x, s.y, s.r, s.r, rgba(DROP, min(1f, s.life * 1.5f)))
        }
    }
}

/** Draws a picture on a grid of rows, so it can lean, breathe or slide. `at` gives the left, right and top of each row line. */
internal class Rows(private val rows: Int) {
    private val verts = FloatArray((rows + 1) * 4)
    private val colors = IntArray((rows + 1) * 2)

    val count get() = rows
    fun put(i: Int, l: Float, r: Float, y: Float) {
        verts[i * 4] = l; verts[i * 4 + 1] = y; verts[i * 4 + 2] = r; verts[i * 4 + 3] = y
    }

    fun draw(c: Canvas, img: Bitmap, paint: Paint) = c.drawBitmapMesh(img, 1, rows, verts, 0, null, 0, paint)

    /** The picture multiplied by a colour that changes down the page, from `from` at the height `y` to `to` at the bottom. */
    fun draw(c: Canvas, img: Bitmap, paint: Paint, from: Int, to: Int, y: Float) {
        val bottom = verts[rows * 4 + 1]
        for (i in 0..rows) {
            val k = ((verts[i * 4 + 1] - y) / (bottom - y).coerceAtLeast(1f)).coerceIn(0f, 1f)
            fun mix(shift: Int) = ((from shr shift and 255) + ((to shr shift and 255) - (from shr shift and 255)) * k).toInt() shl shift
            val color = 0xff000000.toInt() or mix(16) or mix(8) or mix(0)
            colors[i * 2] = color
            colors[i * 2 + 1] = color
        }
        c.drawBitmapMesh(img, 1, rows, verts, 0, colors, 0, paint)
    }

    val top get() = verts[1]
}

internal fun ease(n: Float) = 1 - (1 - n.coerceIn(0f, 1f)).pow(3)
internal fun wave(v: Float) = abs(sin(v))
