package foundation.prayerpartner.app.art

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * The painted sheep. The pictures give the look; this gives the life: water that rises inside the wool, hops, breath,
 * and what each sheep wears. World units: the sheep is about 350 wide and its feet stand on GROUND.
 */
const val GROUND = 436f
private const val SIZE = 350f
private const val TOP = 0.03f // top of the wool in the picture
private const val FEET = 0.985f
private const val LEGS = 0.83f
private const val REST = 0.2083f // how much lower the head is when it lies down
private const val GOLD = 0xfffdbb2f.toInt()
private const val WATER_LIGHT = 0xffa9dcf8.toInt()
private const val WATER_MAIN = 0xff4aa8ea.toInt()
private const val WATER_DEEP = 0xff1f6fc4.toInt()

enum class Eyes { Open, Blink, Happy, Sleep }

class Pose(
    /** 0 empty, 1 full */
    val level: Float,
    val t: Float = 0f,
    val slosh: Float = 3f,
    val squash: Float = 0f,
    val lift: Float = 0f,
    val tuck: Float = 0f,
    /** leans the top of the sheep sideways, feet stay */
    val sway: Float = 0f,
    val eyes: Eyes = Eyes.Open,
    /** lying down with its legs folded and its eyes closed */
    val rest: Boolean = false,
    val sheep: String = "lamb",
    val shadowOnly: Int? = null,
    /** 0 to 1, moonlight */
    val night: Float = 0f,
)

private val within = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
private val times = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) }
private val pale = Paint(Paint.FILTER_BITMAP_FLAG)
private val whole = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
private val tint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
private val shape = Path()
private val area = RectF()

/**
 * Lays water over paint so the brush strokes still show through it. Under the surface the paint is made a little paler, then
 * multiplied by the colour of the water. The water is only ever drawn on top of `mask`, so none of it can be seen outside.
 */
internal fun soak(c: Canvas, at: RectF, surface: Float, t: Float, slosh: Float, mask: (Paint) -> Unit) {
    val h = at.height()
    fun waves(phase: Float, dy: Float, speed: Float) {
        shape.rewind()
        shape.moveTo(at.left, at.bottom)
        for (i in 0..24) {
            val y = surface + dy + sin(i * 0.42f + t * 2.1f * speed + phase) * slosh + sin(i * 0.17f - t * 1.3f + phase) * slosh * 0.6f
            shape.lineTo(at.left + i / 24f * at.width(), y)
        }
        shape.lineTo(at.right, at.bottom)
        shape.close()
    }
    c.save()
    c.clipRect(at)
    c.save()
    waves(0f, 0f, 1f)
    c.clipPath(shape)
    pale.alpha = 87 // a third
    mask(pale)
    c.restore()

    c.saveLayer(at, times)
    c.drawColor(-1)
    c.saveLayer(at, null)
    pale.alpha = 255
    mask(pale)
    fill.xfermode = within
    fill.color = WATER_LIGHT
    waves(2.4f, -h * 0.012f, 0.8f)
    c.drawPath(shape, fill)
    fill.color = -1
    fill.shader = LinearGradient(0f, surface, 0f, max(surface + 1, at.bottom), WATER_MAIN, WATER_DEEP, Shader.TileMode.CLAMP)
    waves(0f, 0f, 1f)
    c.drawPath(shape, fill)
    fill.shader = null
    val top = surface - at.top
    for (i in 0 until 11) {
        val p = (t * (0.09f + (i % 4) * 0.025f) + i * 0.37f) % 1
        val y = h * 0.86f - p * (h * 0.86f - top)
        if (y < top + h * 0.02f) continue
        val r = at.width() * (0.005f + (i % 3) * 0.0035f)
        c.oval(at.left + at.width() * (0.12f + ((i * 53) % 70) / 100f + sin(t * 2 + i) * 0.01f), at.top + y, r, r, rgba(0xffffff, 0.55f))
    }
    fill.xfermode = null
    c.restore()
    c.restore()
    c.restore()
}

private val rows = Rows(44)

fun Frame.sheep(pose: Pose) = drawSheep(c, pics, pose)

fun drawSheep(c: Canvas, pics: Pictures, pose: Pose) {
    val rest = pose.rest
    val face = pics[
        when {
            rest -> "sheep-rest"
            pose.eyes == Eyes.Happy -> "sheep-happy"
            pose.eyes == Eyes.Open -> "sheep-open"
            else -> "sheep-sleep"
        },
    ] ?: return
    val mask = pics[if (rest) "sheep-rest-water" else "sheep-water"] ?: return
    val down = if (rest) REST else 0f

    // The picture is drawn on rows from the feet up, so it can lean, squash and tuck its legs like something soft
    val wide = SIZE * (1 + pose.squash * 0.5f)
    val tall = SIZE * (1 - pose.squash)
    val foot = GROUND - pose.lift + SIZE * (1 - FEET)
    val legs = 1 - pose.tuck * 0.42f
    fun y(v: Float) = if (v >= LEGS) foot - (1 - v) * tall * legs else foot - (1 - LEGS) * tall * legs - (LEGS - v) * tall
    fun lean(v: Float) = pose.sway * max(0f, 1 - v).pow(1.6f)
    val left = 200 - wide / 2
    for (i in 0..rows.count) {
        val v = i / rows.count.toFloat()
        rows.put(i, left + lean(v), left + wide + lean(v), y(v))
    }

    if (pose.shadowOnly != null) {
        whole.colorFilter = PorterDuffColorFilter(pose.shadowOnly, PorterDuff.Mode.SRC_IN)
        rows.draw(c, face, whole)
        whole.colorFilter = null
        return
    }
    area.set(left - 60, y(-0.24f), left + wide + 60, y(1f) + 2)
    if (pose.night > 0) c.saveLayer(area, null)
    rows.draw(c, face, whole)
    if (pose.level > 0.004f) {
        val surface = FEET + 0.01f - (FEET + 0.03f - TOP - down) * min(1f, pose.level)
        val at = RectF(left - 12, y(0f), left + wide + 12, y(1f))
        soak(c, at, y(surface), pose.t, pose.slosh) { rows.draw(c, mask, it) }
    }
    val head = 0.288f + down
    c.save()
    c.translate(left + 0.727f * wide + lean(head), y(head))
    c.rotate(deg(-0.05f))
    c.scale(wide / 270, tall / 270)
    accessory(c, pics, pose.sheep, pose.t)
    c.restore()
    if (pose.night > 0) {
        tint.color = rgba(0x0e2860, 0.42f * pose.night)
        c.drawRect(area, tint)
        c.restore()
    }
}

/** The big cloud. The owner wants it white at all times, rain or not. `night` only cools it a little so it sits in a dark sky. */
fun drawCloud(c: Canvas, pics: Pictures, x: Float, y: Float, width: Float, night: Boolean = false) {
    val img = pics["bigcloud"] ?: return
    val h = width * img.height / img.width
    c.image(img, x - width / 2, y - h / 2, width, h)
    if (night) pics["raincloud"]?.let { c.image(it, x - width / 2, y - h / 2, width, h, 0.22f) }
}

/** Height of the cloud for a width of 1. */
const val CLOUD_TALL = 0.49f

private val worn = Path()

private inline fun Canvas.shape(paint: Paint, draw: Path.() -> Unit) {
    worn.rewind()
    worn.draw()
    drawPath(worn, paint)
}

private fun Canvas.star(x: Float, y: Float, r: Float) {
    fill.color = GOLD
    shape(fill) {
        for (i in 0 until 10) {
            val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5
            val q = if (i % 2 == 1) r * 0.46f else r
            if (i == 0) moveTo(x + cos(a) * q, y + sin(a) * q) else lineTo(x + cos(a) * q, y + sin(a) * q)
        }
        close()
    }
}

private fun Canvas.flower(x: Float, y: Float, r: Float, color: Int) {
    for (i in 0 until 5) {
        val a = i / 5f * 2 * PI.toFloat() - PI.toFloat() / 2
        oval(x + cos(a) * r, y + sin(a) * r, r * 0.72f, r * 0.72f, color)
    }
    oval(x, y, r * 0.6f, r * 0.6f, GOLD)
}

private fun Canvas.collar(color: Int) {
    line.color = color
    line.strokeWidth = 8f
    drawArc(RectF(-42f, -34f, 42f, 50f), 39.6f, 100.8f, false, line)
}

private const val RED = 0xffeb5441.toInt()
private const val CREAM = 0xfffffdf8.toInt()
private const val BROWN = 0xff7a5300.toInt()

/** What makes each sheep in the flock itself. Drawn in the head's own space. */
private fun accessory(c: Canvas, pics: Pictures, id: String, t: Float) = with(c) {
    when (id) {
        "bell" -> {
            collar(RED)
            save()
            translate(0f, 52f)
            rotate(deg(sin(t * 3) * 0.12f))
            fill.color = GOLD
            shape(fill) { moveTo(-13f, 17f); quadTo(-11f, -3f, 0f, -3f); quadTo(11f, -3f, 13f, 17f); close() }
            oval(0f, 19f, 4f, 4f, BROWN)
            restore()
        }
        "cloud" -> pics["bigcloud"]?.let {
            // A soft blue edge, so a white cloud shows on white wool
            picture.colorFilter = PorterDuffColorFilter(0xff5f9ee0.toInt(), PorterDuff.Mode.SRC_IN)
            for ((dx, dy) in listOf(-3f to 0f, 3f to 0f, 0f to -3f, 0f to 3f, 2f to 2f, -2f to 2f)) image(it, -44 + dx, -112 + dy, 84f, 47f, 0.28f)
            picture.colorFilter = null
            image(it, -44f, -112f, 84f, 47f)
        }
        "star" -> star(0f, -52f, 19f)
        "sunrise" -> {
            fill.color = GOLD
            drawArc(RectF(-17f, -81f, 17f, -47f), 180f, 180f, true, fill)
            line.color = GOLD
            line.strokeWidth = 5f
            for (i in 0 until 5) {
                val a = PI.toFloat() + (i + 0.5f) * (PI.toFloat() / 5)
                drawLine(cos(a) * 23, -64 + sin(a) * 23, cos(a) * 32, -64 + sin(a) * 32, line)
            }
        }
        "night" -> {
            fill.color = 0xff3d4a86.toInt()
            shape(fill) { moveTo(-36f, -44f); quadTo(-24f, -98f, 14f, -92f); quadTo(48f, -86f, 54f, -52f); quadTo(38f, -66f, 34f, -44f); close() }
            line.color = CREAM
            line.strokeWidth = 11f
            shape(line) { moveTo(-34f, -42f); quadTo(0f, -56f, 34f, -42f) }
            star(55f, -46f, 10f)
        }
        "flower" -> {
            flower(-27f, -50f, 8f, 0xffef8fa9.toInt())
            flower(0f, -64f, 9f, CREAM)
            flower(27f, -50f, 8f, 0xfff58a2e.toInt())
        }
        "rain" -> {
            save()
            translate(-2f, -48f)
            rotate(deg(0.12f + sin(t * 1.4f) * 0.03f))
            line.color = BROWN
            line.strokeWidth = 4f
            drawLine(0f, 0f, 0f, -28f, line)
            fill.color = RED
            shape(fill) {
                arcTo(RectF(-40f, -60f, 40f, 20f), 180f, 180f)
                quadTo(27f, -28f, 13.5f, -20f); quadTo(0f, -28f, -13.5f, -20f); quadTo(-27f, -28f, -40f, -20f)
            }
            restore()
        }
        "leaf" -> {
            line.color = 0xff5c8a3a.toInt()
            line.strokeWidth = 4f
            shape(line) { moveTo(6f, 27f); quadTo(28f, 36f, 48f, 24f) }
            for ((x, y, a) in listOf(Triple(24f, 26f, -0.5f), Triple(30f, 38f, 0.5f), Triple(40f, 20f, -0.6f), Triple(50f, 25f, 0f))) {
                save()
                translate(x, y)
                rotate(deg(a))
                oval(0f, 0f, 10f, 4.6f, 0xff7fb24f.toInt())
                restore()
            }
        }
        "scarf" -> {
            collar(RED)
            fill.color = RED
            drawRoundRect(8f, 42f, 25f, 84f, 5f, 5f, fill)
            fill.color = CREAM
            drawRect(8f, 60f, 25f, 65f, fill)
            drawRect(8f, 70f, 25f, 75f, fill)
        }
        "shepherd" -> {
            fill.color = CREAM
            val hood: Path.() -> Unit = {
                moveTo(-42f, 12f); quadTo(-56f, -72f, 0f, -78f); quadTo(56f, -72f, 42f, 12f); quadTo(38f, -36f, 0f, -38f); quadTo(-38f, -36f, -42f, 12f)
            }
            shape(fill, hood)
            line.color = 0xffd9c7a8.toInt()
            line.strokeWidth = 3f
            shape(line, hood)
            line.color = 0xffb5542f.toInt()
            line.strokeWidth = 8f
            shape(line) { moveTo(-40f, -36f); quadTo(0f, -58f, 40f, -36f) }
        }
        "crown" -> {
            fill.color = GOLD
            shape(fill) {
                moveTo(-27f, -58f); lineTo(-31f, -91f); lineTo(-13f, -76f); lineTo(0f, -98f); lineTo(13f, -76f); lineTo(31f, -91f); lineTo(27f, -58f); close()
            }
            for (x in listOf(-15f, 0f, 15f)) oval(x, -65f, 3.6f, 3.6f, RED)
        }
    }
    Unit
}
