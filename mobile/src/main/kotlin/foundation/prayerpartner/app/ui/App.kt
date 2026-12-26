package foundation.prayerpartner.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import foundation.prayerpartner.app.Phone
import foundation.prayerpartner.app.art.Art
import foundation.prayerpartner.app.art.SceneId
import foundation.prayerpartner.app.data.Store
import foundation.prayerpartner.app.data.isKept
import foundation.prayerpartner.app.data.slotLabel
import foundation.prayerpartner.app.data.today
import kotlinx.coroutines.delay

/** What every screen may use. */
class World(val store: Store, val nav: Nav, val phone: Phone)

private val FULL = setOf(Page.Session, Page.Welcome, Page.Reward)

@Composable
fun App(world: World) {
    val store = world.store
    val nav = world.nav
    val colours = if (store.settings.dusk) Dusk else Day
    CompositionLocalProvider(LocalColours provides colours) {
        BoxWithConstraints(Modifier.fillMaxSize().background(colours.mist).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))) {
            val size = Screen(maxWidth.value, maxHeight.value)
            val real = LocalDensity.current
            CompositionLocalProvider(
                LocalScreen provides size,
                // Everything is sized in dp and sp, so changing these grows the whole app together. The phone's text size is followed as far as one page can hold.
                LocalDensity provides Density(real.density * size.grow, real.fontScale.coerceIn(0.9f, 1.12f)),
            ) {
                Box(Modifier.fillMaxSize().imePadding()) {
                    if (store.ready) {
                        Clockwork(world)
                        val page = nav.here.page
                        val menu = page !in FULL
                        val greeting = remember { mutableStateOf(store.settings.onboarded && !greeted && page == Page.Home) }
                        // While the greeting covers the page, nothing under it can be touched or read aloud
                        Box(if (greeting.value) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) {
                            if (size.wide) Row { if (menu) Menu(world); Inside(world, Modifier.weight(1f)) }
                            else Column { Inside(world, Modifier.weight(1f)); if (menu) Menu(world) }
                        }
                        if (greeting.value) Splash { greeting.value = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun Inside(world: World, modifier: Modifier) = Column(modifier) {
    val here = world.nav.here
    key(here) {
        val still = calm()
        val come = remember { Animatable(if (still) 1f else 0f) }
        LaunchedEffect(Unit) { come.animateTo(1f, tween(260, easing = Settle)) }
        Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer { alpha = come.value; translationY = (1 - come.value) * 8.dp.toPx() }) {
            when (here.page) {
                Page.Home -> HomeScreen(world)
                Page.Prayer -> PrayerScreen(world)
                Page.Journey -> JourneyScreen(world)
                Page.History -> HistoryScreen(world)
                Page.Settings -> SettingsScreen(world)
                Page.Welcome -> WelcomeScreen(world)
                Page.Request -> RequestScreen(world, here.slot)
                Page.Session -> SessionScreen(world, here.slot ?: "morning")
                Page.Reward -> RewardScreen(world, here.slot ?: "morning", here.fresh)
                Page.Flock -> FlockScreen(world)
            }
        }
    }
    Banner(world)
}

/** Watches the clock for prayer times, and gets the day's prayers ready ahead of time. */
@Composable
private fun Clockwork(world: World) {
    val store = world.store
    LaunchedEffect(store.settings.onboarded) { if (!store.settings.onboarded && world.nav.here.page != Page.Welcome) world.nav.welcome() }
    LaunchedEffect(Unit) {
        while (true) {
            val slot = store.tick()
            if (slot != null && store.settings.mode == "focus" && store.request != null) world.nav.go(Page.Session, slot)
            delay(15_000)
        }
    }
    val request = store.request
    val prayed = store.completions.any { it.date == today() }
    LaunchedEffect(request, prayed) { if (request != null) store.partner.prepare(request, prayed) }
}

/**
 * Upright: the page runs from top to bottom, with the picture where `picture()` is called. Wide: the picture is on the left half,
 * and `picture()` leaves nothing behind. `scroll` is for pages that may be taller than a turned tablet.
 */
@Composable
fun Split(art: (@Composable (Modifier) -> Unit)?, padding: Modifier = Modifier, scroll: Boolean = true, page: @Composable ColumnScope.(picture: @Composable (Modifier) -> Unit) -> Unit) {
    if (!screen.wide) return Column(Modifier.fillMaxSize().then(padding)) { page { art?.invoke(it) } }
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) { art?.invoke(Modifier.fillMaxSize()) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val whole = Modifier.fillMaxWidth().let { if (scroll) it.verticalScroll(rememberScrollState()).heightIn(min = maxHeight) else it.fillMaxHeight() }
            Column(whole.padding(horizontal = 32.dp, vertical = 20.dp), verticalArrangement = Arrangement.Center) { page {} }
        }
    }
}

private val MENU = listOf(Triple(Page.Home, "Home", Icon.House), Triple(Page.Prayer, "Prayer", Icon.Book), Triple(Page.Journey, "Journey", Icon.CloudSun), Triple(Page.History, "History", Icon.Calendar), Triple(Page.Settings, "Settings", Icon.Gear))

@Composable
private fun Menu(world: World) {
    val c = look
    val wide = screen.wide
    val item: @Composable (Modifier, Triple<Page, String, Icon>) -> Unit = { modifier, (page, name, icon) ->
        val on = world.nav.here.page == page
        val color = if (on) c.onPrimary else c.muted
        Column(
            modifier.semantics { selected = on }.press(Role.Tab) { world.phone.touch("tap"); world.nav.open(page) }.background(if (on) c.primary else Color.Transparent),
            Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
        ) {
            Picto(icon, 18.dp, color, width = 1.5f)
            Words(name, 11f, line = 11f, color = color, lines = 1)
        }
    }
    val card = Modifier.lifted().background(c.cloud).ring(c.line)
    if (wide) Box(Modifier.fillMaxHeight().padding(start = 12.dp, top = 12.dp, bottom = 12.dp)) {
        Column(card.width(80.dp).fillMaxHeight().padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
            MENU.forEach { item(Modifier.fillMaxWidth().height(64.dp), it) }
        }
    } else Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)) {
        Row(card.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            MENU.forEach { item(Modifier.weight(1f).height(48.dp), it) }
        }
    }
}

@Composable
private fun Banner(world: World) {
    val store = world.store
    val slot = store.banner ?: return
    if (world.nav.here.page in FULL || world.nav.here.page == Page.Settings || world.nav.here.page == Page.Request) return
    val c = look
    Row(
        Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp).lifted().fillMaxWidth().background(c.ink).padding(horizontal = 8.dp, vertical = 4.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Words(slotLabel(slot), 12f, Modifier.weight(1f), color = c.onInk, lines = 1)
        Btn("Begin", height = 40.dp) {
            world.phone.touch("tap")
            store.banner = null
            world.begin(slot)
        }
        Btn("Snooze", tone = Tone.Ghost, height = 40.dp) { store.snooze(slot) }
        Box(Modifier.height(40.dp).press { store.dismissToday(slot) }.padding(horizontal = 4.dp), Alignment.Center) { Words("Dismiss", 12f, color = c.onInk) }
    }
}

/** Starts a time of prayer, or asks what to pray for first. */
fun World.begin(slot: String) = nav.go(if (store.request == null) Page.Request else Page.Session, slot)

private var greeted = false

/** The shepherd greets people each time the app opens. A tap skips it. */
@Composable
private fun BoxScope.Splash(onGone: () -> Unit) {
    var leaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var here by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        greeted = true
        Art.load(context, SceneId.Splash.needs) // on a slow phone the blue page stays until the picture can be seen
        here = true
        delay(2600)
        leaving = true
    }
    if (!here) return Box(Modifier.matchParentSize().background(Brand))
    val fade = remember { Animatable(1f) }
    LaunchedEffect(leaving) { if (leaving) { fade.animateTo(0f, tween(300, easing = Settle)); onGone() } }
    Box(Modifier.matchParentSize().graphicsLayer { alpha = fade.value }.press(push = false) { leaving = true }.semantics { contentDescription = "Open Prayer Partner" }) {
        Greeting(100, 56.dp) {
            val come = remember { Animatable(0f) }
            LaunchedEffect(Unit) { come.animateTo(1f, tween(620, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f))) }
            Logo(80.dp, Modifier.graphicsLayer { alpha = come.value.coerceIn(0f, 1f); scaleX = 0.8f + 0.2f * come.value; scaleY = scaleX })
            Spacer(Modifier.height(16.dp))
            Words("Prayer Partner", 20f, medium = true, color = Color.White)
        }
    }
}

/** The shepherd and his sheep with words above them (or beside them on a turned tablet). The cloud keeps below the words. */
@Composable
fun BoxScope.Greeting(percent: Int, top: Dp, words: @Composable ColumnScope.() -> Unit) {
    if (screen.wide) return Row(Modifier.matchParentSize()) {
        Scene(SceneId.Splash, Modifier.weight(1f).fillMaxHeight(), percent)
        Column(Modifier.weight(1f).fillMaxHeight().background(Brand).padding(48.dp, 32.dp), Arrangement.Center, Alignment.CenterHorizontally, words)
    }
    var clear by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current.density
    Scene(SceneId.Splash, Modifier.matchParentSize(), percent, clear)
    Column(Modifier.fillMaxWidth().veil()) {
        Column(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = top, bottom = 32.dp)
                .onGloballyPositioned { clear = (it.positionInParent().y + it.size.height) / density },
            horizontalAlignment = Alignment.CenterHorizontally, content = words,
        )
    }
}
