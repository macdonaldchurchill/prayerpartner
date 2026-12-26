package foundation.prayerpartner.app.ui

import android.app.TimePickerDialog
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import foundation.prayerpartner.app.BuildConfig
import foundation.prayerpartner.app.data.SLOTS
import foundation.prayerpartner.app.data.Settings
import foundation.prayerpartner.app.data.minutesOf
import foundation.prayerpartner.app.data.slotLabel
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

private val TABS = listOf("Times", "Prayer", "Look", "Touch", "Private", "App")

@Composable
fun SettingsScreen(world: World) {
    val c = look
    val phone = world.phone
    val settings = world.store.settings
    var tab by rememberSaveable { mutableStateOf(TABS[0]) }
    var slot by rememberSaveable { mutableStateOf(SLOTS[0]) }
    fun set(edit: Settings.() -> Settings) { phone.touch("select"); world.store.patch(edit) }

    val ring: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier.then(if (screen.wide) Modifier.background(c.waterSoft) else Modifier), Alignment.Center) {
            TimeRing(settings, slot, if (screen.wide) 320.dp else if (screen.mid) 160.dp else 208.dp) { phone.touch("select"); slot = it; tab = TABS[0] }
        }
    }
    Split(ring, Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) { picture ->
        if (!screen.short) picture(Modifier.fillMaxWidth().padding(top = 4.dp))
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
            TABS.forEach { name ->
                val on = tab == name
                Box(
                    Modifier.weight(1f).semantics { selected = on }.press(Role.Tab, push = false) { phone.touch("select"); tab = name }.height(40.dp).background(if (on) c.ink else Color.Transparent),
                    Alignment.Center,
                ) { Words(name, 11f, line = 11f, color = if (on) c.onInk else c.muted, lines = 1) }
            }
        }
        Box(Modifier.padding(top = 12.dp, bottom = 12.dp)) {
            when (tab) {
                "Times" -> Times(world, slot, ::set) { phone.touch("select"); slot = it }
                "Prayer" -> Panel {
                    Words("Meditation", 14f, medium = true)
                    Words("${settings.meditationMin} minutes", 20f, Modifier.padding(top = 4.dp, bottom = 12.dp), medium = true)
                    Choices(listOf(3, 5, 10), settings.meditationMin, 40.dp, { "$it min" }) { set { copy(meditationMin = it) } }
                    Toggle("Voice when there is no internet", settings.narration, Modifier.padding(top = 16.dp)) { set { copy(narration = !narration) } }
                }
                "Look" -> Panel {
                    Words(if (settings.dusk) "Dusk" else "Day", 14f, Modifier.padding(bottom = 16.dp), medium = true)
                    Choices(listOf("sky", "dusk"), settings.appearance, 44.dp, { if (it == "sky") "Day" else "Dusk" }) { set { copy(appearance = it) } }
                }
                "Touch" -> Panel {
                    Words(if (settings.haptics) "On" else "Off", 14f, Modifier.padding(bottom = 16.dp), medium = true)
                    Toggle("Haptic feedback", settings.haptics) { set { copy(haptics = !haptics) } }
                }
                "Private" -> Panel {
                    Words("Your request goes to our prayer service and Google Gemini only to write your prayers. We do not store it. Your notes and history stay on this phone. There is no account.", 14f, line = 22.75f)
                    Words("For people aged 18 and over.", 14f, Modifier.padding(top = 12.dp), line = 22.75f)
                    Soft("Privacy policy", Modifier.padding(top = 16.dp)) { phone.openPage("https://macdonaldchurchill.github.io/prayerpartner/privacy.html") }
                }
                else -> AppPanel(world)
            }
        }
    }
}

@Composable
private fun Times(world: World, slot: String, set: (Settings.() -> Settings) -> Unit, onSlot: (String) -> Unit) {
    val c = look
    val settings = world.store.settings
    val context = LocalContext.current
    val time = settings.time(slot)
    val on = settings.isOn(slot)
    val dusk = settings.dusk
    fun pick() {
        val style = if (dusk) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        TimePickerDialog(context, style, { _, h, m -> set { withTime(slot, "%02d:%02d".format(java.util.Locale.ROOT, h, m)) } }, minutesOf(time) / 60, minutesOf(time) % 60, true).show()
    }
    Column(verticalArrangement = Arrangement.spacedBy(if (screen.short) 8.dp else 12.dp)) {
        Choices(listOf("gentle", "persistent", "focus"), settings.mode, 40.dp, { slotLabel(it) }) { set { copy(mode = it) } }
        Panel(if (screen.short) 12.dp else 16.dp) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Words(slotLabel(slot), 14f, medium = true)
                Words(time, 14f, medium = true, even = true)
            }
            Bar(share(time), 8.dp, Modifier.padding(top = 12.dp))
            Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).semantics(true) { contentDescription = "Change the ${slotLabel(slot).lowercase()} time" }.press(push = false) { pick() }.height(44.dp).background(c.mist).ring(c.line).padding(horizontal = 12.dp), Alignment.CenterStart) {
                    Words(time, 14f, even = true)
                }
                Box(
                    Modifier.press { set { withOn(slot, !on) } }.width(64.dp).height(44.dp).background(if (on) c.primary else c.mist).then(if (on) Modifier else Modifier.ring(c.line)),
                    Alignment.Center,
                ) { Words(if (on) "On" else "Off", 12f, color = if (on) c.onPrimary else c.ink) }
            }
            if (settings.mode == "persistent") Choices(listOf(15, 30, 60), settings.intervalMin, 36.dp, { "$it min" }, Modifier.padding(top = 12.dp), quiet = true) { set { copy(intervalMin = it) } }
        }
        SLOTS.filter { it != slot }.forEach { other ->
            Row(
                Modifier.press { onSlot(other) }.fillMaxWidth().height(if (screen.short) 44.dp else 48.dp).background(c.cloud).ring(c.line).padding(horizontal = 12.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Words(slotLabel(other), 14f, Modifier.width(96.dp), medium = true)
                Bar(share(settings.time(other)), 6.dp, Modifier.weight(1f))
                Words(settings.time(other), 12f, Modifier.width(48.dp), color = c.muted, align = TextAlign.End, even = true)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Toggle("Sound", settings.sound) { set { copy(sound = !sound) } }
            Toggle("Vibrate", settings.vibrate) { set { copy(vibrate = !vibrate) } }
        }
        Ringing(world)
    }
}

/** Makes sure the phone may ring, and lets the person hear it. */
@Composable
private fun Ringing(world: World) {
    val phone = world.phone
    var waiting by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) { if (waiting) { delay(12_000); waiting = false } }
    if (!phone.mayNotify || !phone.mayBeExact) return Btn(if (phone.mayNotify) "Ring on the exact minute" else "Allow reminders", Modifier.fillMaxWidth()) { phone.askReminders() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(if (waiting) "Close the app now" else "Test the ring", Modifier.weight(1f), enabled = !waiting) { phone.touch("tap"); waiting = true; phone.testReminder() }
        Btn("Not ringing?", Modifier.weight(1f), Tone.Ghost) { phone.openAppSettings() }
    }
}

@Composable
private fun AppPanel(world: World) {
    var sure by remember { mutableStateOf(false) }
    Panel {
        Words(BuildConfig.VERSION_NAME, 14f, medium = true)
        Words("Prayer Partner", 14f, Modifier.padding(top = 4.dp, bottom = 16.dp), color = look.muted)
        Btn("Save a copy", Modifier.fillMaxWidth(), Tone.Ink, 44.dp) { world.phone.saveCopy() }
        Btn("Bring a copy back", Modifier.padding(top = 8.dp).fillMaxWidth(), Tone.Ghost, 44.dp) { world.phone.bringCopyBack() }
        Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
            if (!sure) Btn("Clear data", tone = Tone.Ghost) { sure = true }
            else {
                Btn("Clear all", tone = Tone.Ink) { world.store.clearAll() }
                Btn("Cancel", tone = Tone.Ghost) { sure = false }
            }
        }
    }
}

// ---- Pieces

@Composable
private fun Panel(padding: Dp = 16.dp, inside: @Composable () -> Unit) = Column(Modifier.lifted().fillMaxWidth().background(look.cloud).ring(look.line).padding(padding)) { inside() }

@Composable
private fun <T> Choices(items: List<T>, chosen: T, height: Dp, name: (T) -> String, modifier: Modifier = Modifier, quiet: Boolean = false, onPick: (T) -> Unit) = Row(modifier.fillMaxWidth()) {
    val c = look
    items.forEach { item ->
        val on = item == chosen
        val back = if (!on) (if (quiet) Color.Transparent else c.cloud) else if (quiet) c.ink else c.primary
        Box(
            Modifier.weight(1f).semantics { selected = on }.press(Role.RadioButton, push = false) { onPick(item) }.height(height).background(back).then(if (on || quiet) Modifier else Modifier.ring(c.line)),
            Alignment.Center,
        ) { Words(name(item), 12f, color = if (!on) (if (quiet) c.muted else c.ink) else if (quiet) c.onInk else c.onPrimary) }
    }
}

@Composable
private fun Soft(text: String, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.press(onClick = onClick).fillMaxWidth().height(44.dp).background(look.waterSoft), Alignment.Center) { Words(text, 14f, color = look.water) }

@Composable
private fun Toggle(label: String, on: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val x by animateDpAsState(if (on) 22.dp else 2.dp, label = "toggle")
    Row(modifier.semantics { stateDescription = if (on) "On" else "Off" }.press(Role.Switch, push = false, onClick = onToggle).height(44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Words(label, 14f, medium = true)
        Box(Modifier.size(44.dp, 24.dp).background(if (on) look.primary else look.line), Alignment.CenterStart) { Box(Modifier.offset(x).size(20.dp).background(look.cloud)) }
    }
}

private fun share(time: String) = (minutesOf(time) / 1440f).coerceIn(0.04f, 1f)

/** The three prayer times as one ring. A tap on a part chooses it. */
@Composable
private fun TimeRing(settings: Settings, slot: String, size: Dp, onPick: (String) -> Unit) {
    val c = look
    val colors = listOf(c.primary, c.water, Color(0xFF8CB8EA))
    val widths = SLOTS.map { animateFloatAsState(if (it == slot) 16f else 11f, label = "ring") }
    Box(
        Modifier.size(size).pointerInput(Unit) {
            detectTapGestures { at ->
                val x = at.x - this.size.width / 2
                val y = at.y - this.size.height / 2
                if (hypot(x, y) < this.size.width * 0.5f) onPick(SLOTS[(((atan2(y, x) * 180 / PI + 450) % 360) / 120).toInt().coerceIn(0, 2)])
            }
        },
        Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val k = this.size.width / 200
            val gap = 16 / (2 * PI.toFloat() * 74) * 360
            SLOTS.forEachIndexed { i, id ->
                drawArc(
                    if (settings.isOn(id)) colors[i] else c.line, -84 + i * 120f, 120 - gap, false, Offset(26 * k, 26 * k), Size(148 * k, 148 * k), style = Stroke(widths[i].value * k),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Words(settings.time(slot), 24f, line = 32f, medium = true, even = true)
            Words(slotLabel(slot), 12f, Modifier.padding(top = 4.dp), line = 16f, color = c.muted)
        }
    }
}
