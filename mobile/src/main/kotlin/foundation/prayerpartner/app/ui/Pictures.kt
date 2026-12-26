package foundation.prayerpartner.app.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import foundation.prayerpartner.app.art.Art
import foundation.prayerpartner.app.art.Eyes
import foundation.prayerpartner.app.art.Frame
import foundation.prayerpartner.app.art.Mood
import foundation.prayerpartner.app.art.Pictures
import foundation.prayerpartner.app.art.Pose
import foundation.prayerpartner.app.art.SceneArt
import foundation.prayerpartner.app.art.SceneId
import foundation.prayerpartner.app.art.SheepSceneArt
import foundation.prayerpartner.app.art.drawSheep

@Composable
private fun pictures(names: List<String>): Pictures? {
    val context = LocalContext.current
    var pics by remember(names) { mutableStateOf<Pictures?>(null) }
    LaunchedEffect(names) { pics = Art.load(context, names) }
    return pics
}

/** True when the person has turned animations off on their phone. */
@Composable
fun calm(): Boolean {
    val context = LocalContext.current
    return remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** A picture that moves. `draw` is called for every frame, with sizes in dp. It rests while the app is out of sight. */
@Composable
private fun Moving(needs: List<String>, label: String, modifier: Modifier, draw: Frame.() -> Unit) {
    val pics = pictures(needs)
    val calm = calm()
    var tick by remember { mutableIntStateOf(0) }
    val clock = remember { FloatArray(2) } // time so far, and the time since the last drawing
    LaunchedEffect(calm) {
        if (calm) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last != 0L) clock[1] = (clock[1] + (now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
            tick++
        }
    }
    Canvas(modifier.background(look.waterSoft).clipToBounds().semantics { contentDescription = label; role = Role.Image }) {
        tick
        if (pics == null) return@Canvas
        val dt = clock[1]
        clock[1] = 0f
        clock[0] += dt
        drawIntoCanvas {
            val c = it.nativeCanvas
            c.save()
            c.scale(density, density)
            Frame(c, pics, size.width / density, size.height / density, clock[0], dt, calm).draw()
            c.restore()
        }
    }
}

/** One of the shepherd's moments. `clear` is the bottom of the words lying on the picture, in dp. */
@Composable
fun Scene(id: SceneId, modifier: Modifier = Modifier, percent: Int = 0, clear: Float = 0f) {
    val art = remember(id) { SceneArt(id) }
    val goal by rememberUpdatedState(percent)
    val words by rememberUpdatedState(clear)
    Moving(id.needs, id.label, modifier) { art.draw(this, goal / 100f, words) }
}

/** The person's sheep. `top` is the height covered by words, in dp. A tap makes it hop. */
@Composable
fun SheepScene(
    percent: Int, sheep: String, night: Boolean, modifier: Modifier = Modifier, mood: Mood = Mood.Home, from: Int = percent, cloud: Float = 0f, top: Float = 0f,
    label: String = "Your sheep is $percent percent full", onLevel: (Int) -> Unit = {}, onFull: () -> Unit = {}, onTap: (() -> Unit)? = null,
) {
    val art = remember(night) { SheepSceneArt(from / 100f, night) }
    val needs = remember(night) { SheepSceneArt.needs(night) }
    val now by rememberUpdatedState(Triple(percent / 100f, mood, cloud))
    val level by rememberUpdatedState(onLevel)
    val full by rememberUpdatedState(onFull)
    Moving(needs, label, if (onTap == null) modifier else modifier.press(push = false) { art.poke(mood); onTap() }) {
        art.draw(this, now.first, now.second, now.third, sheep, top, { level(it) }, { full() })
    }
}

/** One still picture of a sheep, for the flock, the week and the calendar. */
@Composable
fun SheepStill(sheep: String, modifier: Modifier = Modifier, percent: Int = 0, locked: Boolean = false) {
    val pics = pictures(STILL)
    val shadow = look.line.toArgb()
    Canvas(modifier) {
        if (pics == null) return@Canvas
        val s = minOf(size.width / 356, size.height / 392)
        drawIntoCanvas {
            val c = it.nativeCanvas
            c.save()
            c.translate(size.width / 2 - 200 * s, size.height - 446 * s)
            c.scale(s, s)
            drawSheep(c, pics, Pose(percent / 100f, t = 1f, slosh = 5f, sheep = sheep, eyes = if (percent >= 100) Eyes.Happy else Eyes.Open, shadowOnly = if (locked) shadow else null))
            c.restore()
        }
    }
}

private val STILL = Art.SHEEP + listOf("bigcloud", "raincloud")
