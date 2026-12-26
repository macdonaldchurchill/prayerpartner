package foundation.prayerpartner.app.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private enum class Move { Breathe, Sway, Walk, Trot }

/** A painting with its moving parts cut out. Boxes are x, y, width, height in the 1080 x 1920 picture. */
private class Part(val art: String, val x: Float, val y: Float, val w: Float, val h: Float, val move: Move)
private class Painting(
    /** what to keep in view: centre x, centre y, width, height */
    val cx: Float, val cy: Float, val vw: Float, val vh: Float,
    /** where the sky meets the land; everything above it drifts */
    val horizon: Float,
    val sunX: Float, val sunY: Float, val sun: Float,
    vararg val parts: Part,
    /** the top of his hair, when something else, such as his staff, is higher */
    val hair: Float = parts.minOf { it.y },
)

/** One shepherd, one flock, many moments. */
enum class SceneId(val label: String, val needs: List<String>) {
    Splash("A shepherd holds his sheep close in a sunny meadow", listOf("splash-sky", "splash-land", "shepherd", "held-wool", "bigcloud")),
    Morning("The shepherd kneels in prayer at sunrise, a sheep beside him", listOf("morning")),
    Afternoon("The shepherd prays under a tree with a sheep asleep on his lap", listOf("afternoon", "afternoon-fig")),
    Night("The shepherd prays by lantern light under the stars", listOf("night", "night-fig")),
    Scripture("The shepherd reads from a big book while his sheep listen", listOf("scripture", "scripture-fig")),
    Praise("The shepherd lifts his arms and sings while his sheep leap for joy", listOf("praise", "praise-fig") + Art.SHEEP),
    Amen("A full cloud begins to rain over the shepherd and his sheep", listOf("rain-sky", "rain-land", "shepherd", "held-wool", "bigcloud")),
    Journey("The shepherd walks the path with a lamb on his shoulders and the flock behind him", listOf("journey", "journey-fig", "journey-sheep")),
    Listen("The shepherd cups his ear to hear what his sheep whispers", listOf("listen", "listen-fig"));

    companion object {
        fun of(slot: String) = when (slot) { "morning" -> Morning; "afternoon" -> Afternoon; else -> Night }
    }
}

private val PAINTED = mapOf(
    SceneId.Scripture to Painting(550f, 1050f, 1000f, 1080f, 850f, 560f, 800f, 0.12f, Part("scripture-fig", 49f, 550f, 1003f, 1028f, Move.Breathe)),
    SceneId.Listen to Painting(550f, 960f, 1080f, 860f, 860f, 820f, 720f, 0.05f, Part("listen-fig", 41f, 560f, 1030f, 907f, Move.Breathe)),
    SceneId.Afternoon to Painting(560f, 960f, 1000f, 1080f, 800f, 860f, 640f, 0.05f, Part("afternoon-fig", 145f, 459f, 726f, 931f, Move.Breathe), hair = 590f),
    SceneId.Night to Painting(560f, 930f, 1000f, 1240f, 860f, 838f, 282f, 0.07f, Part("night-fig", 343f, 644f, 349f, 812f, Move.Breathe)),
    SceneId.Praise to Painting(510f, 1010f, 1080f, 1180f, 1240f, 490f, 720f, 0.16f, Part("praise-fig", 136f, 540f, 738f, 1013f, Move.Sway)),
    SceneId.Journey to Painting(
        560f, 930f, 1000f, 1080f, 880f, 885f, 850f, 0.17f,
        Part("journey-sheep", 86f, 1176f, 284f, 394f, Move.Trot), Part("journey-fig", 231f, 386f, 607f, 1360f, Move.Walk),
    ),
)

private val limb = Rows(40)
private val sky = Rows(48)

/** One of the shepherd's moments, alive. Keeps what must last from one frame to the next. */
class SceneArt(private val id: SceneId) {
    private val rain = Rain()
    private var wet = 0f
    private var level = -1f
    private var curls: Bitmap? = null

    /** `goal` fills the held sheep, 0 to 1. The splash keeps the cloud and his head below `clear`, the last line of words on the picture. */
    fun draw(f: Frame, goal: Float, clear: Float) {
        level = if (level < 0 || f.calm) goal else level + (goal - level) * min(1f, f.dt * 1.9f)
        val painting = PAINTED[id]
        when {
            id == SceneId.Morning -> f.morning()
            painting != null -> f.painted(painting)
            id == SceneId.Splash -> f.splash(clear)
            else -> f.amen()
        }
    }

    private fun slow(t: Float) = 1.03f + 0.03f * sin(t * 0.16f)

    private fun Frame.morning() {
        val img = this["morning"] ?: return
        val s = maxOf(w / 1080, h / 1440, min(w / 820, h / 900)) * slow(t)
        val x = min(0f, max(w - 1080 * s, w / 2 - 560 * s))
        // His hair starts at 435 in the painting and always stays in the frame
        val y = min(0f, maxOf(h - 1440 * s, h * 0.55f - 840 * s, -400 * s))
        c.image(img, x, y, 1080 * s, 1440 * s)
        rays(x + 800 * s, y + 745 * s, 620 * s, 0.2f)
        petals(9, up = true)
    }

    private fun Frame.painted(q: Painting) {
        val zoom = 1.02f + 0.02f * sin(t * 0.16f)
        // When the box is wide and low only a strip of the painting shows. Let it be the strip with his face.
        val strip = h / place(w, h, q.cx, q.cy, q.vw, q.vh, zoom).s
        val head = q.hair - 30
        val p = place(w, h, q.cx, min(q.cy, head + strip / 2), q.vw, q.vh, zoom)
        backdrop(q.parts[0].art.substringBefore('-'), p, q.horizon)
        rays(p.x + q.sunX * p.s, p.y + q.sunY * p.s, 950 * p.s, q.sun, if (id == SceneId.Night) 0xaac8ff else 0xfff4c8)
        if (id == SceneId.Night) stars(p.y + 760 * p.s)
        if (id == SceneId.Praise) {
            hopper(p, 120f, 1480f, 250f, 0.1f, 250f)
            hopper(p, 925f, 1490f, 250f, 0.6f, 250f, flip = true)
        }
        q.parts.forEach { part(p, it) }
        when (id) {
            SceneId.Praise -> {
                hopper(p, 215f, 1690f, 330f, 0.35f, 130f)
                hopper(p, 850f, 1700f, 330f, 0.85f, 130f, flip = true)
                petals(26, up = true)
            }
            SceneId.Night -> {
                glow(p.x + 758 * p.s, p.y + 1375 * p.s, 430 * p.s, 0xffb048, 0.2f + 0.05f * sin(t * 9) + 0.04f * sin(t * 13.7f))
                fireflies(p.y + 1050 * p.s)
            }
            else -> petals(if (id == SceneId.Afternoon) 12 else 8)
        }
    }

    /** The painting itself, with its sky sliding: near the horizon it holds still, higher up it moves more. */
    private fun Frame.backdrop(name: String, p: Place, horizon: Float) {
        val img = this[name] ?: return
        val move = sin(t * 0.14f) * 24
        // The rows cover the whole picture; below the horizon they do not move
        for (i in 0..sky.count) {
            val y = i / sky.count.toFloat() * 1920
            val far = max(0f, 1 - y / horizon)
            val ease = far * far * (3 - 2 * far)
            val spare = 26 * ease // stretch a little so the sides never show
            sky.put(i, p.x + (move * ease - spare) * p.s, p.x + (1080 + move * ease + spare) * p.s, p.y + y * p.s)
        }
        sky.draw(c, img, picture)
    }

    /** Draws a cut-out in rows from its feet up, so it can lean and breathe like something alive. */
    private fun Frame.part(p: Place, q: Part) {
        val img = this[q.art] ?: return
        var up = 0f
        var lean = 0f
        var tall = 1f
        when (q.move) {
            Move.Breathe -> tall = 1 + sin(t * 1.5f) * 0.006f
            Move.Sway -> { lean = sin(t * 1.7f) * 26; up = wave(t * 1.7f) * 12; tall = 1 + sin(t * 3.4f) * 0.012f }
            Move.Walk -> { up = wave(t * 2.6f) * 11; lean = sin(t * 2.6f) * 9 }
            Move.Trot -> { up = wave(t * 3.4f + 1) * 15; lean = sin(t * 3.4f) * 5 }
        }
        val foot = p.y + (q.y + q.h - up) * p.s
        for (i in 0..limb.count) {
            val v = 1 - i / limb.count.toFloat()
            val x = p.x + (q.x + lean * v * v) * p.s
            limb.put(i, x, x + q.w * p.s, foot - v * q.h * tall * p.s)
        }
        limb.draw(c, img, picture)
    }

    private fun Frame.hopper(p: Place, x: Float, y: Float, size: Float, phase: Float, high: Float, flip: Boolean = false) {
        val beat = (t * 1.25f + phase) % 1
        val air = if (beat > 0.25f && beat < 0.8f) sin((beat - 0.25f) / 0.55f * PI.toFloat()) else 0f
        c.save()
        c.translate(p.x + x * p.s, p.y + y * p.s)
        c.oval(0f, 0f, size * p.s * 0.33f * (1 - air * 0.3f), size * p.s * 0.035f, rgba(0x1e3c0a, 0.22f))
        val k = size * p.s / 350
        c.scale(if (flip) -k else k, k)
        c.translate(-200f, -GROUND)
        sheep(
            Pose(
                level = 0f, t = t, lift = air * high, tuck = air, squash = if (beat < 0.25f) sin(beat / 0.25f * PI.toFloat()) * 0.09f else -0.05f * air,
                sway = sin(t * 2 + phase * 6) * 5, eyes = Eyes.Happy,
            ),
        )
        c.restore()
    }

    private fun Frame.shepherd(x: Float, y: Float, s: Float) {
        val img = this["shepherd"] ?: return
        val breath = 1 + sin(t * 1.5f) * 0.0045f
        val left = x + MAN_X * s
        val wide = MAN_W * s
        val tall = MAN_H * s * breath
        val top = y + (MAN_Y + MAN_H) * s - tall
        c.image(img, left, top, wide, tall)
        val wool = this["held-wool"] ?: return
        if (level <= 0.01f) return
        // The held sheep runs from 32% to 86% of the cut-out
        val surface = top + tall * (0.87f - 0.57f * level)
        val at = RectF(left, top, left + wide, top + tall)
        soak(c, at, surface, t, 6 * wide / 520) { paint -> c.drawBitmap(wool, null, at, paint) }
        // The held wool is painted very pale, so its curls are brought back over the water
        c.save()
        c.clipRect(left, surface, left + wide, top + tall)
        c.image(curls ?: curlsOf(img, wool).also { curls = it }, left, top, wide, tall, 0.5f)
        c.restore()
    }

    // From the top: the words, the cloud, his head. The land moves down to make the room and the sky stretches after it.
    private fun Frame.splash(clear: Float) {
        val p = place(w, h, 540f, 960f, 1080f, 1920f, 1.02f)
        val cloudW = min(w * 0.84f, 900 * p.s)
        val cloudH = cloudW * CLOUD_TALL
        val under = clear + 10
        val spare = h - under - (MAN_H + 40) * p.s
        val down = max(0f, under + max(6f, min(cloudH * 0.72f, spare)) - (p.y + MAN_Y * p.s))
        this["splash-sky"]?.let {
            c.image(it, p.x - 0.035f * 1080 * p.s + drift(t, p), p.y - 0.035f * 1920 * p.s, 1080 * p.s * 1.07f, 1920 * p.s * 1.07f + down)
        }
        val low = Place(p.s, p.x, p.y + down)
        val cloudY = max(under + cloudH / 2, low.y + MAN_Y * p.s - cloudH * 0.22f)
        rays(low.x + 690 * p.s, low.y + 1000 * p.s, 900 * p.s, 0.13f)
        // When the held sheep is full the cloud comes, white, behind his head, and the rain with it
        wet += ((if (level > 0.97f) 1f else 0f) - wet) * min(1f, dt * 1.6f)
        if (calm) wet = if (level > 0.97f) 1f else 0f
        if (wet > 0.02f) {
            c.drawColor(rgba(0x105496, 0.22f * wet))
            drawCloud(c, pics, w / 2 + (1 - wet) * -w + sin(t * 0.5f) * 6, cloudY, cloudW)
        }
        layer("splash-land", low)
        shepherd(low.x, low.y, p.s)
        petals(9)
        if (wet > 0.5f && !calm) {
            rain.fall(110 * wet, dt) { add -> add(w / 2 + (Random.nextFloat() - 0.5f) * cloudW * 0.94f, cloudY + cloudH * 0.42f, h * (0.76f + Random.nextFloat() * 0.22f), false) }
        }
        rain.draw(c, dt)
        rain.drawBits(c, dt)
    }

    private fun Frame.amen() {
        val p = place(w, h, 520f, 960f, 860f, 1160f, slow(t))
        layer("rain-sky", p, 1f, drift(t, p), 1.07f)
        drawCloud(c, pics, p.x + 540 * p.s + sin(t * 0.5f) * 8, p.y + 520 * p.s, 900 * p.s)
        if (!calm) {
            rain.fall(75f, dt, 0.8f) { add -> add(p.x + (180 + Random.nextFloat() * 720) * p.s, p.y + 690 * p.s, p.y + (1420 + Random.nextFloat() * 160) * p.s, false) }
        }
        layer("rain-land", p)
        shepherd(p.x, p.y, p.s)
        rain.draw(c, dt, 0.8f)
        rain.drawBits(c, dt, 0.8f)
    }

    private companion object {
        // The shepherd in the 1080 x 1920 painting
        const val MAN_X = 188f
        const val MAN_Y = 631f
        const val MAN_W = 650f
        const val MAN_H = 825f

        /** The brush strokes of the held wool alone, as clear black and white, which lie over the water like hard light. Made once. */
        fun curlsOf(img: Bitmap, wool: Bitmap): Bitmap {
            val w = img.width
            val h = img.height
            val paint = IntArray(w * h).also { img.getPixels(it, 0, w, 0, 0, w, h) }
            val mask = IntArray(w * h).also { Bitmap.createScaledBitmap(wool, w, h, true).getPixels(it, 0, w, 0, 0, w, h) }
            fun grey(p: Int) = (Color.red(p) + Color.green(p) + Color.blue(p)) / 3f
            var sum = 0.0
            var n = 0
            for (i in paint.indices) if (Color.alpha(mask[i]) > 200 && Color.alpha(paint[i]) > 200) { sum += grey(paint[i]); n++ }
            val mean = (sum / max(1, n)).toFloat()
            for (i in paint.indices) {
                val a = Color.alpha(mask[i]) * Color.alpha(paint[i]) / 255
                val g = ((135 + (grey(paint[i]) - mean) * 2.6f) / 255).coerceIn(0f, 1f) * 2 - 1
                paint[i] = if (a == 0) 0 else Color.argb((abs(g) * a).toInt(), if (g > 0) 255 else 0, if (g > 0) 255 else 0, if (g > 0) 255 else 0)
            }
            return Bitmap.createBitmap(paint, w, h, Bitmap.Config.ARGB_8888)
        }
    }
}

enum class Mood { Home, Pour, Still }

/**
 * Home:  the sheep stands with today's water in it. At 100 it rains and the sheep hops.
 * Pour:  a cloud arrives and rains into the sheep, from `from` up to the goal.
 * Still: the sheep lies down and rests while the cloud above slowly grows.
 */
class SheepSceneArt(private val from: Float, private val night: Boolean) {
    private val rain = Rain()
    private var level = from
    private var speed = 0f
    private var slosh = 3f
    private var hopAt = -1f
    private var nextHop = 0.2f
    private var hops = 0
    private var wasFull = level >= 0.999f
    private var sent = -1
    private var wet = if (wasFull) 1f else 0f

    fun poke(mood: Mood) {
        slosh = 11f
        if (hopAt < 0 && mood != Mood.Still) hopAt = 0f
    }

    /** `top` is the height covered by words. `cloud` is 0 to 1, for the meditation. */
    fun draw(f: Frame, goal: Float, mood: Mood, cloud: Float, sheep: String, top: Float, onLevel: (Int) -> Unit, onFull: () -> Unit) = with(f) {
        val pouring = mood == Mood.Pour && t > POUR_START && t < POUR_START + POUR_LENGTH
        val still = mood == Mood.Still
        when {
            calm -> level = goal
            mood == Mood.Pour -> {
                val p = ((t - POUR_START - 0.35f) / POUR_LENGTH).coerceIn(0f, 1f)
                level = from + (goal - from) * (p * p * (3 - 2 * p))
            }
            else -> {
                speed += ((goal - level) * 26 - speed * 8.5f) * dt
                level += speed * dt
                if (abs(speed) > 0.02f) slosh = max(slosh, 7f)
            }
        }
        val shown = Math.round(level * 100)
        if (shown != sent) {
            sent = shown
            onLevel(shown)
        }
        val full = level >= 0.995f && goal >= 0.995f && !still
        if (full && !wasFull) {
            wasFull = true
            hopAt = 0f
            slosh = 13f
            repeat(30) { rain.splash(60 + Random.nextFloat() * 270, 170 + Random.nextFloat() * 110, 1, 340f) }
            onFull()
        }
        if (!full) wasFull = false
        slosh += ((if (pouring) 6f else 3f) - slosh) * min(1f, dt * 1.8f)
        wet = if (calm) (if (full) 1f else 0f) else (wet + if (full || pouring) dt * 1.4f else -dt * 0.6f).coerceIn(0f, 1f)

        // Hop: crouch, spring up, land, settle
        var lift = 0f
        var squash = 0f
        var tuck = 0f
        if (full && hopAt < 0 && !calm) {
            nextHop -= dt
            if (nextHop <= 0) hopAt = 0f
        }
        if (hopAt >= 0) {
            val before = hopAt / HOP
            hopAt += dt
            val p = hopAt / HOP
            when {
                p < 0.2f -> squash = sin(p / 0.2f * PI.toFloat() * 0.5f) * 0.13f
                p < 0.72f -> {
                    val a = sin((p - 0.2f) / 0.52f * PI.toFloat())
                    lift = a * if (full) 58 else 26
                    tuck = a
                    squash = -0.07f * a
                }
                else -> squash = sin((p - 0.72f) / 0.28f * PI.toFloat()) * 0.12f
            }
            if (before < 0.72f && p >= 0.72f) {
                slosh = max(slosh, if (full) 10f else 8f)
                if (full) {
                    rain.splash(110f, GROUND, 7, 190f)
                    rain.splash(270f, GROUND, 7, 190f)
                }
            }
            if (p >= 1) {
                hopAt = -1f
                hops++
                nextHop = if (hops % 3 == 0) 1.7f else 0.05f // three quick hops, then a rest
            }
        }

        // Where things stand
        val footY = h - max(14f, h * 0.045f)
        val s = min(w / 400 * if (still) 0.7f else 0.97f, (footY - top) / if (still) 560 else 425)
        val ps = maxOf(w / 1080, footY / 1440, (h - footY) / 480)
        val p = Place(ps, (w - 1080 * ps) / 2, footY - 1440 * ps)

        // Land and sky
        if (night) {
            layer("night-sky", p, 1f, drift(t, p), 1.07f)
            stars(p.y + 1200 * ps)
            layer("night-land", p)
        } else {
            val grey = if (still) 0f else ease(wet)
            if (grey < 1) layer("meadow-sky", p, 1f, drift(t, p), 1.07f)
            layer("rain-sky", p, grey, drift(t, p), 1.07f)
            if (grey < 1) rays(p.x + 540 * ps, p.y + 1210 * ps, 900 * ps, 0.13f * (1 - grey))
            layer("meadow-land", p)
            layer("rain-land", p, grey * 0.8f)
        }

        c.save()
        c.translate(w / 2, footY)
        c.scale(s, s)
        c.translate(-200f, -GROUND)
        val left = 200 - w / 2 / s
        val right = 200 + w / 2 / s
        val sky = GROUND - footY / s
        val cloudY = if (still) max(sky + top / s + 90, -40f) else max(sky + top / s + 24, 40f)
        val cloudW = min(330f, (right - left) * 0.8f)

        val near = 1 - lift / 140
        c.oval(196f, GROUND - 4, 138 * near, 13 * near, if (night) rgba(0x00081e, 0.4f) else rgba(0x233c08, 0.3f))

        // Rain, then the cloud in front of where it starts
        if (!calm) {
            rain.fall(if (full) 105f else if (pouring) 85f else 0f, dt) { add ->
                val into = pouring && !full
                val x = if (into) 80 + Random.nextFloat() * 190 else left + Random.nextFloat() * (right - left)
                add(x, if (into) cloudY + 20 else sky - 20, if (into) 170 + abs(x - 170) * 0.25f else GROUND - 16 + Random.nextFloat() * 46, into)
            }
        }
        rain.draw(c, dt) { if (it.into) slosh = min(8f, slosh + 0.2f) }
        if (still) {
            // While someone is still, the cloud gathers: it starts small and grows
            drawCloud(c, pics, 200 + sin(t * 0.35f) * 7, cloudY, cloudW * (0.5f + 0.62f * cloud.coerceIn(0f, 1f).pow(0.5f)) * (1 + 0.012f * sin(t * 0.9f)), night)
        } else if (mood == Mood.Pour || wet > 0.01f) {
            val arrive = if (calm) 1f else ease(if (mood == Mood.Pour) t / 0.9f else wet)
            drawCloud(c, pics, 190 + (1 - arrive) * -420 + sin(t * 0.5f) * 7, cloudY, cloudW, night)
        }

        sheep(
            Pose(
                level = if (still) 0f else level,
                t = t,
                slosh = if (calm) 2f else slosh,
                squash = squash + sin(t * if (still) 1.1f else 1.9f) * if (still) 0.011f else 0.007f,
                lift = lift,
                tuck = tuck,
                sway = if (still) sin(t * 0.55f) * 3 else sin(t * 0.9f) * 4 + if (full) sin(t * 5) * 6 else 0f,
                eyes = if (still) Eyes.Sleep else if (full || hopAt >= 0 || pouring) Eyes.Happy else if (t % 4.2f > 4.05f) Eyes.Blink else Eyes.Open,
                rest = still,
                sheep = sheep,
                night = if (night) 1f else 0f,
            ),
        )
        rain.drawBits(c, dt)
        c.restore()
        if (night) fireflies(footY - 160) else if (!full && !pouring) petals(7)
    }

    companion object {
        private const val HOP = 0.78f
        private const val POUR_START = 0.9f
        private const val POUR_LENGTH = 2.6f

        fun needs(night: Boolean) = Art.SHEEP + listOf("sheep-rest", "sheep-rest-water", "bigcloud", "raincloud") +
            if (night) listOf("night-sky", "night-land") else listOf("meadow-sky", "meadow-land", "rain-sky", "rain-land")
    }
}

/** A square picture of today's sheep to share. It never includes the prayer request. The words are added by the caller. */
fun sharePicture(c: Canvas, pics: Pictures, sheep: String, percent: Int) {
    val f = Frame(c, pics, 1080f, 1080f, 1f, 0f, true)
    val full = percent >= 100
    val p = Place(1f, 0f, -560f)
    f.layer(if (full) "rain-sky" else "meadow-sky", p)
    f.layer(if (full) "rain-land" else "meadow-land", p)
    c.save()
    c.translate(540f, 985f)
    c.scale(1.75f, 1.75f)
    c.translate(-200f, -GROUND)
    if (full) {
        drawCloud(c, pics, 190f, 30f, 330f)
        line.color = rgba(DROP, 1f)
        line.strokeWidth = 2.6f
        for (i in 0 until 60) {
            val x = -100f + (i * 67) % 600
            val y = -60f + (i * 97) % 480
            c.drawLine(x, y, x, y + 15, line)
        }
    }
    drawSheep(c, pics, Pose(level = percent / 100f, t = 1f, sheep = sheep, eyes = Eyes.Happy))
    c.restore()
}
