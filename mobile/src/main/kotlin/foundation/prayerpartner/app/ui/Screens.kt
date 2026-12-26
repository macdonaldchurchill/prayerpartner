package foundation.prayerpartner.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import foundation.prayerpartner.app.art.SceneId
import foundation.prayerpartner.app.data.CATEGORIES
import foundation.prayerpartner.app.data.FLOCK
import foundation.prayerpartner.app.data.SLOTS
import foundation.prayerpartner.app.data.Settings
import foundation.prayerpartner.app.data.flockStats
import foundation.prayerpartner.app.data.goalPercent
import foundation.prayerpartner.app.data.isKept
import foundation.prayerpartner.app.data.lastDays
import foundation.prayerpartner.app.data.nextOpenSlot
import foundation.prayerpartner.app.data.nextSheep
import foundation.prayerpartner.app.data.ownedIds
import foundation.prayerpartner.app.data.prayerStreak
import foundation.prayerpartner.app.data.sheepById
import foundation.prayerpartner.app.data.shortDay
import foundation.prayerpartner.app.data.slotLabel
import foundation.prayerpartner.app.data.today
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// ---- The first time

private class Goal(val count: Int, val label: String, val note: String, val set: Settings.() -> Settings)

private val GOALS = listOf(
    Goal(1, "Once a day", "Morning") { copy(morningOn = true, afternoonOn = false, nightOn = false) },
    Goal(2, "Morning and night", "Begin and end with God") { copy(morningOn = true, afternoonOn = false, nightOn = true) },
    Goal(3, "Three times", "Morning, afternoon, night") { copy(morningOn = true, afternoonOn = true, nightOn = true) },
)

@Composable
fun WelcomeScreen(world: World) {
    val c = look
    var step by rememberSaveable { mutableIntStateOf(0) }
    var count by rememberSaveable { mutableIntStateOf(3) }
    val goal = GOALS[count - 1]
    fun next(to: Int) { world.phone.touch("tap"); step = to }
    fun finish(remind: Boolean) {
        world.phone.touch("success")
        world.store.patch { goal.set(this).copy(onboarded = true) }
        world.nav.move(Page.Request, "morning")
        if (remind) world.phone.askReminders()
    }
    when (step) {
        0 -> {
            // The first screen shows the whole idea without words: it fills, it rains, it hops
            var fill by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) {
                while (true) for ((level, wait) in listOf(0 to 1400L, 34 to 2000L, 67 to 2000L, 100 to 7000L)) { fill = level; delay(wait) }
            }
            Cover("Get started", { next(1) }) {
                Greeting(fill, if (screen.tiny) 16.dp else 24.dp) {
                    Logo(if (screen.tiny) 40.dp else 56.dp)
                    Words("When the clouds be full of rain, they empty themselves upon the earth.", 18f, Modifier.padding(top = if (screen.tiny) 8.dp else 12.dp), line = 24.75f, medium = true, color = Color.White, align = TextAlign.Center, balance = true)
                    Words("Ecclesiastes 11:3", 14f, Modifier.padding(top = 4.dp), color = Color.White)
                }
            }
        }
        1 -> Split({ Scene(SceneId.Morning, it) }, Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
            Box(Modifier.fillMaxWidth().height(44.dp)) {
                Words("Your prayer goal", 14f, Modifier.align(Alignment.Center), color = c.muted)
                Box(Modifier.align(Alignment.CenterEnd).height(44.dp).press { finish(false) }.padding(horizontal = 8.dp), Alignment.Center) { Words("Skip", 14f, color = c.muted) }
            }
            Words("${goal.count}", 36f, Modifier.fillMaxWidth().padding(top = 24.dp), line = 40f, medium = true, color = c.water, align = TextAlign.Center)
            Words("prayers a day", 14f, Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 24.dp), color = c.muted, align = TextAlign.Center)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GOALS.forEach { item ->
                    val on = item === goal
                    Row(
                        Modifier.semantics { selected = on }.press { world.phone.touch("select"); count = item.count }.fillMaxWidth().height(64.dp)
                            .background(if (on) c.primary else c.cloud).then(if (on) Modifier else Modifier.ring(c.line)).padding(horizontal = 16.dp),
                        Arrangement.SpaceBetween, Alignment.CenterVertically,
                    ) {
                        val color = if (on) c.onPrimary else c.ink
                        Column {
                            Words(item.label, 14f, color = color)
                            Words(item.note, 12f, line = 16f, color = color.copy(alpha = 0.8f))
                        }
                        Words("${item.count}", 16f, color = color)
                    }
                }
            }
            if (screen.wide) Spacer(Modifier.height(16.dp)) else Spacer(Modifier.weight(1f))
            Btn("Done", Modifier.fillMaxWidth(), height = 56.dp) { next(2) }
        }
        else -> Cover("Remind me to pray", { finish(true) }) {
            val card: @Composable () -> Unit = {
                Words("Reminders", 18f, line = 44f, medium = true, color = Color.White)
                Column(Modifier.padding(top = 12.dp).widthIn(max = 320.dp).fillMaxWidth().background(Color.White).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Words("Time to pray", 14f, medium = true, color = Color(0xFF0B1A33))
                    Words("Your Shepherd is waiting for you.", 14f, Modifier.padding(top = 4.dp), color = Color(0xFF0B1A33), align = TextAlign.Center)
                }
            }
            if (screen.wide) Row(Modifier.fillMaxSize()) {
                SheepScene(34, "lamb", false, Modifier.weight(1f).fillMaxHeight(), label = "Your sheep in the meadow")
                Column(Modifier.weight(1f).fillMaxHeight().background(Brand).padding(48.dp, 32.dp), Arrangement.Center, Alignment.CenterHorizontally) { card() }
            } else {
                SheepScene(34, "lamb", false, Modifier.fillMaxSize(), top = 200f, label = "Your sheep in the meadow")
                Column(Modifier.fillMaxWidth().veil().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) { card() }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 12.dp).height(44.dp).press { finish(false) }.padding(horizontal = 12.dp), Alignment.Center) { Words("Skip", 14f, color = Color.White) }
        }
    }
}

/** A picture over the whole page with one button under it. */
@Composable
private fun Cover(action: String, onClick: () -> Unit, picture: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    if (screen.wide) Box(Modifier.fillMaxSize()) {
        picture()
        Row(Modifier.align(Alignment.BottomEnd).fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Btn(action, Modifier.weight(1f).padding(horizontal = 48.dp, vertical = 32.dp), Tone.White, 56.dp, onClick = onClick)
        }
    } else Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), content = picture)
        Btn(action, Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp), height = 56.dp, onClick = onClick)
    }
}

// ---- Home

@Composable
fun HomeScreen(world: World) {
    val c = look
    val store = world.store
    val settings = store.settings
    val today = today()
    val slots = settings.slots
    val percent = goalPercent(store.completions, today, slots)
    val open = nextOpenSlot(store.completions, today, slots)
    val done = slots.all { isKept(store.completions, today, it) }
    Split({ modifier ->
        Box(modifier) {
            SheepScene(percent, settings.activeSheep, settings.dusk, Modifier.fillMaxSize(), top = 118f) { world.phone.touch("select") }
            Box(Modifier.fillMaxWidth().height(176.dp).veil())
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp).height(48.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Box(Modifier.semantics { contentDescription = "Prayer streak" }.press { world.nav.open(Page.History) }) { Streak(store, percent) }
                Words("$percent%", 20f, medium = true, color = Color.White, even = true)
                Box(Modifier.semantics { contentDescription = "Your flock" }.press { world.nav.go(Page.Flock) }.size(48.dp).clip(CircleShape).background(c.cloud).padding(6.dp)) {
                    SheepStill(settings.activeSheep, Modifier.fillMaxSize())
                }
            }
        }
    }) { picture ->
        picture(Modifier.weight(1f).fillMaxWidth())
        Column(if (screen.wide) Modifier else Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                slots.forEach { slot ->
                    val kept = isKept(store.completions, today, slot)
                    Row(
                        Modifier.weight(1f).height(36.dp).background(if (kept) c.waterSoft else c.cloud).then(if (kept) Modifier else Modifier.ring(c.line)),
                        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
                    ) {
                        if (kept) Picto(Icon.Check, 14.dp, c.water, "Prayed", 2.5f)
                        Words(if (kept) slotLabel(slot) else "${slotLabel(slot)} ${settings.time(slot)}", 12f, color = if (kept) c.water else c.muted, lines = 1)
                    }
                }
            }
            store.request?.let { request ->
                Row(
                    Modifier.press { world.nav.go(Page.Request) }.fillMaxWidth().height(44.dp).background(c.cloud).ring(c.line).padding(horizontal = 12.dp),
                    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
                ) {
                    Words(request.text.replace('\n', ' '), 14f, Modifier.weight(1f), lines = 1)
                    Picto(Icon.Pencil, 16.dp, c.muted, "Change prayer request")
                }
            }
            Btn(if (done) "Celebrate today" else "Begin $open prayer", Modifier.fillMaxWidth(), height = 56.dp, end = Icon.ArrowRight) {
                world.phone.touch("tap")
                if (done) world.nav.go(Page.Reward, open) else world.begin(open)
            }
        }
    }
}

/** Day streak in a circle, with today's progress drawn around the edge. */
@Composable
private fun Streak(store: foundation.prayerpartner.app.data.Store, percent: Int, large: Boolean = false) {
    val c = look
    val days = prayerStreak(store.completions, store.settings.slots)
    Box(Modifier.size(if (large) 80.dp else 48.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width / 12
            val inner = Size(size.width - w, size.height - w)
            drawCircle(c.cloud)
            drawArc(c.line, 0f, 360f, false, Offset(w / 2, w / 2), inner, style = Stroke(w))
            drawArc(c.primary, -90f, 3.6f * percent, false, Offset(w / 2, w / 2), inner, style = Stroke(w))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Words("$days", if (large) 24f else 16f, line = if (large) 24f else 16f, medium = true)
            if (large) Words(if (days == 1) "day" else "days", 11f, Modifier.padding(top = 4.dp), line = 11f, color = c.muted)
        }
    }
}

// ---- What to pray for

@Composable
fun RequestScreen(world: World, next: String?) {
    val c = look
    val store = world.store
    val tiny = screen.tiny
    var text by rememberSaveable { mutableStateOf(store.request?.text.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(store.request?.category) }
    val gap = if (tiny) 6.dp else 8.dp
    Split({ Scene(SceneId.Listen, it) }) { picture ->
        val side = if (screen.wide) Modifier else Modifier.padding(horizontal = 20.dp)
        Words("What are you praying for?", 18f, side.fillMaxWidth().padding(top = if (screen.wide) 0.dp else 16.dp), line = 28f, medium = true, align = TextAlign.Center)
        Box(side.padding(top = if (tiny) 8.dp else 16.dp).lifted().fillMaxWidth().background(c.cloud).ring(c.line).padding(12.dp)) {
            BasicTextField(
                text, { text = it.take(400) }, Modifier.fillMaxWidth().height(if (tiny) 56.dp else 96.dp).verticalScroll(rememberScrollState()).heightIn(min = if (tiny) 56.dp else 96.dp),
                textStyle = type(14f, 22.75f, color = c.ink), cursorBrush = SolidColor(c.primary), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
                decorationBox = { field -> if (text.isEmpty()) Words("Lord, please...", 14f, line = 22.75f, color = c.muted); field() },
            )
        }
        Column(side.padding(top = if (tiny) 8.dp else 12.dp), Arrangement.spacedBy(gap)) {
            CATEGORIES.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    pair.forEach { (id, label) ->
                        val on = category == id
                        Box(
                            Modifier.weight(1f).semantics { selected = on }.press { world.phone.touch("select"); category = id }.height(if (tiny) 40.dp else 48.dp)
                                .background(if (on) c.primary else c.cloud).then(if (on) Modifier else Modifier.ring(c.line)).padding(horizontal = 12.dp),
                            Alignment.CenterStart,
                        ) { Words(label, 12f, line = 15f, color = if (on) c.onPrimary else c.ink, balance = true) }
                    }
                }
            }
        }
        picture(Modifier.padding(top = 12.dp).weight(1f).fillMaxWidth())
        Btn(if (next != null) "Begin praying" else "Save", side.fillMaxWidth().padding(vertical = 12.dp), enabled = text.isNotBlank() && category != null) {
            world.phone.touch("success")
            store.saveRequest(text, category!!)
            if (next != null) world.nav.move(Page.Session, next) else world.nav.open(Page.Home)
        }
    }
}

// ---- The day's prayers

@Composable
fun PrayerScreen(world: World) {
    val c = look
    val store = world.store
    val today = today()
    val slots = store.settings.slots
    Split({ Scene(SceneId.of(nextOpenSlot(store.completions, today, slots)), it) }) { picture ->
        picture(Modifier.weight(1f).fillMaxWidth())
        Column(if (screen.wide) Modifier else Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
            slots.forEach { slot ->
                val kept = isKept(store.completions, today, slot)
                Row(
                    Modifier.press { world.phone.touch("tap"); world.begin(slot) }.lifted().fillMaxWidth().height(64.dp).background(c.cloud).ring(c.line).padding(horizontal = 12.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).background(c.waterSoft), Alignment.Center) { Picto(Icon.of(slot), 20.dp, c.water, width = 1.75f) }
                    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                        Words(slotLabel(slot), 14f, medium = true)
                        Words(if (kept) "Prayed" else store.settings.time(slot), 14f, color = c.muted)
                    }
                    if (kept) Picto(Icon.Check, 20.dp, c.accent) else Words("Begin", 14f, Modifier.padding(end = 4.dp), medium = true, color = c.accent)
                }
            }
        }
    }
}

// ---- The flock

@Composable
fun FlockScreen(world: World) {
    val c = look
    val store = world.store
    val stats = flockStats(store.completions, store.settings.slots)
    val owned = ownedIds(stats, store.settings.earned)
    val active = sheepById(store.settings.activeSheep)
    val next = nextSheep(stats, store.settings.earned)
    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(80.dp).clip(CircleShape).background(c.waterSoft).padding(12.dp)) { SheepStill(active.id, Modifier.fillMaxSize()) }
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Words(active.name, 18f, line = 22.5f, medium = true)
                Words("${owned.size} of ${FLOCK.size} in your flock", 14f, color = c.water)
            }
            Square(Icon.Close, "Close") { world.nav.open(Page.Home) }
        }
        if (next != null) {
            val has = next.measure(stats).coerceAtMost(next.need)
            Column(Modifier.background(c.cloud).ring(c.line).padding(12.dp), Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Words("Next: ${next.hint}", 14f)
                    Words("$has/${next.need}", 14f, color = c.muted, even = true)
                }
                Bar(has.toFloat() / next.need, 6.dp)
            }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            FLOCK.chunked(if (screen.wide) 6 else 3).forEach { line ->
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    line.forEach { sheep ->
                        val open = sheep.id in owned
                        val on = sheep === active
                        Column(
                            Modifier.weight(1f).fillMaxHeight().semantics(true) { selected = on }.press(enabled = open) { world.phone.touch("select"); store.patch { copy(activeSheep = sheep.id) } }
                                .background(if (on) c.waterSoft else c.cloud).ring(if (on) c.primary else c.line, if (on) 2.dp else 1.dp).padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            SheepStill(sheep.id, Modifier.weight(1f).fillMaxWidth(), locked = !open)
                            Words(if (open) sheep.name else sheep.hint, 11f, Modifier.padding(top = 4.dp), line = 13.75f, color = if (open) c.ink else c.muted, align = TextAlign.Center, balance = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Bar(share: Float, height: Dp, modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(height).background(look.line)) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(share.coerceIn(0f, 1f)).background(look.primary))
}

@Composable
private fun Square(icon: Icon, label: String, onClick: () -> Unit) =
    Box(Modifier.semantics { contentDescription = label }.press(onClick = onClick).size(44.dp).background(look.cloud).ring(look.line), Alignment.Center) { Picto(icon, 20.dp, look.ink) }

// ---- The journey

@Composable
fun JourneyScreen(world: World) {
    val c = look
    val store = world.store
    val settings = store.settings
    val stats = flockStats(store.completions, settings.slots)
    val next = nextSheep(stats, settings.earned)
    val today = today()
    Split({ Scene(SceneId.Journey, it) }) { picture ->
        picture(Modifier.weight(1f).fillMaxWidth())
        Column(if (screen.wide) Modifier else Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(stats.prayers to "prayers", stats.bestStreak to "best streak", stats.fullDays to "full days").forEach { (n, name) ->
                    Column(Modifier.weight(1f).background(c.cloud).ring(c.line).padding(vertical = 12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                        Words("$n", 20f, line = 20f, medium = true, color = c.water)
                        Words(name, 12f, line = 16f, color = c.muted)
                    }
                }
            }
            Words("Last 7 days", 14f, Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), medium = true, align = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                lastDays(7).forEach { date ->
                    val percent = goalPercent(store.completions, date, settings.slots)
                    Column(
                        Modifier.weight(1f).background(c.cloud).ring(if (date == today) c.primary else c.line, if (date == today) 2.dp else 1.dp).padding(top = 4.dp, bottom = 6.dp)
                            .semantics(true) { contentDescription = "${shortDay(date)}, $percent percent" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SheepStill(settings.activeSheep, Modifier.fillMaxWidth().height(48.dp), percent)
                        Words(shortDay(date), 11f, Modifier.padding(top = 4.dp).clearAndSetSemantics {}, color = c.muted)
                    }
                }
            }
            if (next != null) Row(
                Modifier.padding(top = 12.dp).press { world.nav.go(Page.Flock) }.fillMaxWidth().height(56.dp).background(c.waterSoft).padding(horizontal = 8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                SheepStill(next.id, Modifier.size(44.dp), locked = true)
                Words("Next sheep: ${next.hint}", 14f, Modifier.weight(1f))
                Words("${next.measure(stats)}/${next.need}", 14f, Modifier.padding(end = 8.dp), color = c.water, even = true)
            }
        }
    }
}

// ---- History

@Composable
fun HistoryScreen(world: World) {
    val c = look
    val store = world.store
    val settings = store.settings
    val today = today()
    var chosen by rememberSaveable { mutableStateOf(today) }
    var ahead by rememberSaveable { mutableIntStateOf(0) }
    val month = remember(ahead, today) { YearMonth.from(LocalDate.parse(today)).plusMonths(ahead.toLong()) }
    val percent = goalPercent(store.completions, chosen, settings.slots)
    val small = screen.short

    val calendar: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Square(Icon.Left, "Month before") { ahead-- }
                Streak(store, goalPercent(store.completions, today, settings.slots), large = true)
                Square(Icon.Right, "Month after") { ahead++ }
            }
            Words(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), 14f, Modifier.fillMaxWidth().padding(vertical = if (screen.tiny) 4.dp else 8.dp), medium = true, align = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { "SMTWTFS".forEach { Words("$it", 11f, Modifier.weight(1f), color = c.muted, align = TextAlign.Center) } }
            val first = month.atDay(1).let { it.minusDays((it.dayOfWeek.value % DayOfWeek.SUNDAY.value).toLong()) }
            Column(Modifier.padding(top = 4.dp).heightIn(max = 432.dp).weight(1f, fill = false), Arrangement.spacedBy(4.dp)) {
                for (week in 0 until 6) Row(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    for (day in 0 until 7) {
                        val at = first.plusDays(week * 7L + day)
                        val date = at.toString()
                        val inside = YearMonth.from(at) == month
                        val share = goalPercent(store.completions, date, settings.slots)
                        Box(
                            Modifier.weight(1f).fillMaxHeight().semantics { selected = date == chosen }.press(push = false) { world.phone.touch("select"); chosen = date }.alpha(if (inside) 1f else 0.5f)
                                .then(if (inside) Modifier.background(c.cloud) else Modifier).then(if (date == chosen) Modifier.ring(c.ink, 2.dp) else Modifier),
                            Alignment.Center,
                        ) {
                            if (share > 0) Box(Modifier.align(Alignment.BottomCenter).padding(if (date == chosen) 2.dp else 0.dp).fillMaxWidth().fillMaxHeight(share / 100f).background(Color(0xFF7CC8F0)))
                            Words("${at.dayOfMonth}", 12f, color = if (share >= 60) Color(0xFF171717) else if (inside) c.ink else c.muted)
                        }
                    }
                }
            }
        }
    }
    val chosenDay: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().background(c.cloud).ring(c.line).padding(8.dp, if (screen.wide) 32.dp else 8.dp),
                Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
            ) {
                SheepStill(settings.activeSheep, Modifier.size(if (screen.wide) 144.dp else if (small) 56.dp else 80.dp), percent)
                val size = if (screen.wide) 96f else if (small) 48f else 68f
                Words("$percent%", size, line = size, medium = true, color = c.water, even = true)
            }
            val kept = SLOTS.filter { isKept(store.completions, chosen, it) }
            if (kept.isNotEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                kept.forEach { slot ->
                    val row = store.completions.first { it.date == chosen && it.slot == slot }
                    val time = remember(row) { runCatching { Instant.parse(row.completedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)) }.getOrDefault("") }
                    Column(Modifier.weight(1f, fill = false).widthIn(max = 160.dp).fillMaxWidth().background(c.waterSoft).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Words(slotLabel(slot), 14f)
                        Words(time, 12f, line = 16f, color = c.muted)
                    }
                }
            }
        }
    }
    if (screen.wide) Row(Modifier.fillMaxSize().padding(32.dp, 16.dp), Arrangement.spacedBy(40.dp), Alignment.CenterVertically) {
        calendar(Modifier.weight(1f))
        chosenDay(Modifier.weight(1f))
    } else Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        calendar(Modifier.weight(1f))
        chosenDay(Modifier.padding(top = if (screen.tiny) 4.dp else 12.dp, bottom = 12.dp))
    }
}
