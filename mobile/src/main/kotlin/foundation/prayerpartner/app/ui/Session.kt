package foundation.prayerpartner.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import foundation.prayerpartner.app.art.Mood
import foundation.prayerpartner.app.art.SceneId
import foundation.prayerpartner.app.data.AwayException
import foundation.prayerpartner.app.data.GuidedPrayer
import foundation.prayerpartner.app.data.PersonalDay
import foundation.prayerpartner.app.data.Reading
import foundation.prayerpartner.app.data.Stage
import foundation.prayerpartner.app.data.Still
import foundation.prayerpartner.app.data.evenPages
import foundation.prayerpartner.app.data.flockStats
import foundation.prayerpartner.app.data.goalPercent
import foundation.prayerpartner.app.data.ownedIds
import foundation.prayerpartner.app.data.sheepById
import foundation.prayerpartner.app.data.slotLabel
import foundation.prayerpartner.app.data.tidy
import foundation.prayerpartner.app.data.today
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import foundation.prayerpartner.app.data.Page as WordsPage

/** The person's own prayer: on its way, here, or away. */
private sealed interface Own {
    data object Coming : Own
    class Here(val day: PersonalDay) : Own
    class Away(val care: Boolean, val offline: Boolean) : Own
}

private enum class Voice { Idle, Playing, Paused }

/** A time of prayer, in six steps. */
@Composable
fun SessionScreen(world: World, slot: String) {
    val store = world.store
    val phone = world.phone
    val request = store.request
    if (request == null) {
        LaunchedEffect(Unit) { world.nav.move(Page.Request, slot) }
        return
    }
    val settings = store.settings
    val scope = rememberCoroutineScope()
    val date = remember { today() }
    val whole = settings.meditationMin * 60_000L
    val still = store.snapshot.still?.takeIf { it.slot == slot && it.date == date }
    // Someone who left in the middle of the meditation comes back to it
    var stage by remember { mutableStateOf(if (still != null && (still.running || still.remainingMs < whole)) Stage.Still else Stage.Opening) }
    var fresh by remember { mutableStateOf(false) }
    var voice by remember { mutableStateOf(Voice.Idle) }

    DisposableEffect(Unit) {
        store.praying(slot)
        phone.keepAwake(true)
        onDispose {
            store.praying(null)
            phone.voice.stop()
            phone.keepAwake(false)
        }
    }

    var asked by remember { mutableIntStateOf(0) }
    val own by produceState<Own>(Own.Coming, request, asked) {
        value = Own.Coming
        value = try {
            Own.Here(store.partner.prayersFor(request, date))
        } catch (e: AwayException) {
            Own.Away(e.care, e.offline)
        }
    }
    var opened by remember { mutableStateOf(false) }
    // With no internet: a prayer kept in the app
    var spare by remember { mutableStateOf<String?>(null) }
    val mine = if (spare == null) (own as? Own.Here)?.day?.prayers?.getValue(slot) else null
    val prayer = remember(mine, spare) {
        if (mine != null) GuidedPrayer(mine.title, mine.lines, emptyList()) else store.library.prayer(request.text, request.category, slot, date, spare)
    }
    val care = when (val o = own) { is Own.Here -> o.day.care; is Own.Away -> o.care; else -> false }
    val lib = store.library

    fun go(next: Stage) {
        phone.touch("tap")
        phone.voice.stop()
        voice = Voice.Idle
        stage = next
    }

    if (stage == Stage.Amen) return AmenStage(world) { world.nav.move(Page.Reward, slot, fresh) }

    val scene = when (stage) {
        Stage.Opening -> if (opened) SceneId.of(slot) else SceneId.Listen
        Stage.Word -> SceneId.Scripture
        Stage.Worship -> SceneId.Praise
        Stage.Personal -> SceneId.Listen
        else -> SceneId.Journey
    }
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    val left = when {
        still == null -> whole
        still.endsAt != null -> (still.endsAt - now.longValue).coerceAtLeast(0)
        else -> still.remainingMs
    }
    val art: @Composable (Modifier) -> Unit = { modifier ->
        if (stage == Stage.Still) SheepScene(
            0, settings.activeSheep, slot == "night" || settings.dusk, modifier, Mood.Still, cloud = 1 - left.toFloat() / whole, label = "Your sheep rests while the cloud fills",
        ) else key(scene) { Scene(scene, modifier) }
    }

    Split(art, scroll = false) { picture ->
        val side = if (screen.wide) Modifier else Modifier.padding(horizontal = 20.dp)
        Box(side.fillMaxWidth().padding(top = if (screen.wide) 0.dp else 16.dp)) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Words(slotLabel(slot), 12f, line = 16f, color = look.muted)
                Words(stage.title, 16f, line = 24f, medium = true)
            }
            Box(Modifier.height(44.dp).press { phone.touch("tap"); world.nav.open(Page.Prayer) }.padding(end = 12.dp), Alignment.CenterStart) { Words(if (settings.mode == "focus") "Leave" else "Back", 14f) }
        }
        Row(side.padding(top = 12.dp), Arrangement.spacedBy(6.dp)) {
            Stage.entries.dropLast(1).forEach { Box(Modifier.weight(1f).height(4.dp).background(if (it <= stage) look.primary else look.line)) }
        }
        Spacer(Modifier.height(12.dp))
        when (stage) {
            Stage.Opening -> if (!opened) {
                Prepare(own, side, picture, { opened = true }, { asked++ }) {
                    scope.launch {
                        val title = store.partner.spareTitle(lib.spareTitles(request.category))
                        if (title == null) stage = Stage.Word else { spare = title; opened = true }
                    }
                }
            } else key(prayer) {
                val pages = pagesFor(prayer.shown, if (care) 120f else 0f)
                var at by remember { mutableIntStateOf(0) }
                val recorded = settings.narration && prayer.spoken.isNotEmpty()
                // The pages turn by themselves as the voice reads
                fun read(from: Int) {
                    voice = Voice.Playing
                    phone.voice.read(prayer.spoken, from, onLine = { line -> at = pages.indexOfLast { it.first <= line }.coerceAtLeast(0) }, onPause = { voice = Voice.Paused }, onEnd = { voice = Voice.Idle })
                }
                fun turn(to: Int) {
                    phone.touch("tap")
                    at = to
                    if (voice == Voice.Playing) read(pages[to].first) else if (voice == Voice.Paused) { phone.voice.stop(); voice = Voice.Idle }
                }
                Reader(prayer.title, pages, at, side, picture, above = { if (care) CareNote() }, foot = {
                    if (recorded) Box(
                        Modifier.semantics { contentDescription = if (voice == Voice.Playing) "Pause" else "Play" }.press {
                            when (voice) {
                                Voice.Playing -> { phone.voice.pause(); voice = Voice.Paused }
                                Voice.Paused -> { phone.voice.resume(); voice = Voice.Playing }
                                Voice.Idle -> { phone.touch("tap"); read(pages[at].first) }
                            }
                        }.size(48.dp).background(look.ink),
                        Alignment.Center,
                    ) { Picto(if (voice == Voice.Playing) Icon.Pause else Icon.Play, 20.dp, look.onInk) }
                }, onTurn = ::turn) { go(Stage.Word) }
            }
            Stage.Word -> {
                val word = mine?.word ?: lib.word(request.category, slot, date)
                Reading(world, stage, word.ref, word.text, word.more, side, picture) { go(Stage.Worship) }
            }
            Stage.Worship -> {
                val song = lib.hymn(slot, date) ?: mine?.worship ?: lib.psalm(slot, date)
                Reading(world, stage, song.ref, song.text, emptyList(), side, picture) { go(Stage.Still) }
            }
            Stage.Still -> Meditation(world, slot, date, whole, still, left, now::longValue::set, side, picture) { phone.touch("success"); go(Stage.Personal) }
            Stage.Personal -> Reading(world, stage, null, lib.speak(slot, date), mine?.speak.orEmpty(), side, picture, quote = request.text) { go(Stage.Thanks) }
            Stage.Thanks -> {
                val thanks = mine?.thanks ?: lib.thanks(slot, date).copy(more = emptyList())
                Reading(world, stage, thanks.ref, thanks.text, listOfNotNull(mine?.praise?.takeIf { it.isNotBlank() }), side, picture, last = "Amen") {
                    fresh = store.complete(slot)
                    if (fresh) phone.touch("success")
                    phone.voice.stop()
                    stage = Stage.Amen
                }
            }
            Stage.Amen -> Unit
        }
    }
}

// ---- Words on pages

/** How every word read while praying looks: straight edges on both sides, and only long words may be split. */
@Composable
private fun prayerType(centred: Boolean = false): TextStyle = type(14f, 22.75f, color = look.ink, align = if (centred) TextAlign.Center else TextAlign.Justify)
    .copy(hyphens = if (centred) Hyphens.None else Hyphens.Auto, localeList = LocaleList("en-GB"))

/** Turns words into pages that fit this screen and this person's text size. The painting always keeps close to a third of the page. */
@Composable
private fun pagesFor(parts: List<String>, extra: Float = 0f): List<WordsPage> {
    val size = screen
    val density = LocalDensity.current
    val ruler = rememberTextMeasurer()
    val style = prayerType()
    return remember(parts, extra, size.w, size.h, density) {
        val h = size.h / size.grow
        val picture = if (size.h < 600) 0.24f else if (size.h < 860) 0.3f else 0.33f
        val room = if (size.wide) h - 210 - extra else h * (1 - picture) - 190 - extra
        val width = with(density) { (if (size.wide) size.w / size.grow / 2 - 64 else size.w / size.grow - 40).dp.roundToPx() }
        val known = HashMap<String, Float>()
        evenPages(parts, room) { text ->
            known.getOrPut(text) {
                text.split("\n\n").sumOf { ruler.measure(tidy(it), style, constraints = Constraints.fixedWidth(width)).size.height } / density.density + 12f * (text.split("\n\n").size - 1)
            }
        }
    }
}

/** A page of words, the painting, and the buttons that turn the page. */
@Composable
private fun ColumnScope.Reader(
    title: String?, pages: List<WordsPage>, at: Int, side: Modifier, picture: @Composable (Modifier) -> Unit, last: String = "Continue",
    above: @Composable () -> Unit = {}, foot: @Composable () -> Unit = {}, onTurn: (Int) -> Unit, onDone: () -> Unit,
) {
    val page = at.coerceIn(0, pages.lastIndex)
    if (screen.wide) Spacer(Modifier.weight(1f))
    Column(side) {
        if (title != null) Words(title, 14f, Modifier.fillMaxWidth().padding(bottom = 8.dp), medium = true, color = look.accent, align = TextAlign.Center, balance = true)
        above()
        key(page) {
            val come = remember { Animatable(0f) }
            LaunchedEffect(Unit) { come.animateTo(1f, tween(200, easing = Settle)) }
            Column(Modifier.graphicsLayer { alpha = come.value }, Arrangement.spacedBy(12.dp)) {
                pages[page].text.split("\n\n").forEach { words ->
                    // A hymn keeps its own short lines, so it stays centred
                    androidx.compose.foundation.text.BasicText(tidy(words), Modifier.fillMaxWidth(), prayerType(centred = '\n' in words))
                }
            }
        }
    }
    if (screen.wide) Spacer(Modifier.weight(1f)) else picture(Modifier.padding(top = 12.dp).weight(1f).fillMaxWidth())
    Row(side.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
        foot()
        if (page > 0) Btn("Previous", Modifier.weight(1f), Tone.Ghost) { onTurn(page - 1) }
        Btn(if (page == pages.lastIndex) last else "Continue", Modifier.weight(1f)) { if (page < pages.lastIndex) onTurn(page + 1) else onDone() }
    }
}

/** A reading, a psalm, a hymn or an invitation, and what is said about it. */
@Composable
private fun ColumnScope.Reading(
    world: World, stage: Stage, title: String?, lead: String, more: List<String>, side: Modifier, picture: @Composable (Modifier) -> Unit, quote: String? = null, last: String = "Continue", onDone: () -> Unit,
) = key(stage) {
    val parts = remember(lead, more) { lead.split("\n\n") + more }
    val pages = pagesFor(parts, if (quote != null) 60 + 24 * ceil(quote.length / 40f) else 0f)
    var at by remember { mutableIntStateOf(0) }
    Reader(title, pages, at, side, picture, last, above = {
        if (quote != null && at == 0) Words("“$quote”", 14f, Modifier.padding(bottom = 12.dp).fillMaxWidth().background(look.waterSoft).padding(12.dp), line = 22.75f, color = look.water, align = TextAlign.Center)
    }, onTurn = { world.phone.touch("tap"); at = it }, onDone = onDone)
}

@Composable
private fun CareNote() = Words(
    "You matter. If you are in danger, or thinking of ending your life, please call your emergency number (112 in Nigeria) or go to someone you trust now.",
    14f, Modifier.padding(top = 4.dp, bottom = 12.dp).fillMaxWidth().background(look.waterSoft).padding(12.dp), line = 22.75f,
)

// ---- The quiet moments

/** A quiet moment before the prayer, with a bar that fills. It never talks about how the prayer comes to be. */
@Composable
private fun ColumnScope.Prepare(own: Own, side: Modifier, picture: @Composable (Modifier) -> Unit, onOpen: () -> Unit, onAgain: () -> Unit, onGoOn: () -> Unit) {
    val began = remember { System.currentTimeMillis() }
    var filled by remember { mutableStateOf(4f) }
    LaunchedEffect(own) {
        when (own) {
            is Own.Away -> filled = 4f
            is Own.Here -> {
                // A prayer already on the phone opens straight away
                if (System.currentTimeMillis() - began >= 400) { filled = 100f; delay(550) }
                onOpen()
            }
            // Quick at first, slower as it goes, and never quite full until the prayer is there
            Own.Coming -> while (true) { delay(400); filled += (96 - filled) * 0.022f }
        }
    }
    val shown by animateFloatAsState(filled, tween(500), label = "filling")
    val away = own as? Own.Away
    if (screen.wide) Spacer(Modifier.weight(1f))
    Words(
        if (away == null) "Be still, and know that I am God." else if (away.offline) "There is no internet right now." else "Today's prayer is not here yet.",
        16f, side.fillMaxWidth().padding(top = 8.dp), line = 26f, align = TextAlign.Center, balance = true,
    )
    Words(if (away == null) "Psalm 46:10" else "God still hears you.", 14f, side.fillMaxWidth().padding(top = 4.dp), color = look.muted, align = TextAlign.Center)
    if (away?.care == true) Box(side) { CareNote() }
    if (screen.wide) Spacer(Modifier.weight(1f)) else picture(Modifier.padding(top = 12.dp).weight(1f).fillMaxWidth())
    if (away != null) Row(side.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
        Btn("Try again", Modifier.weight(1f), Tone.Ghost, onClick = onAgain)
        Btn("Pray now", Modifier.weight(1f), onClick = onGoOn)
    } else Bar(shown / 100, 10.dp, side.padding(top = 20.dp, bottom = 24.dp).semantics { contentDescription = "Getting ready to pray" })
}

/** The quiet time begins by itself, and the next step comes by itself when it ends. */
@Composable
private fun ColumnScope.Meditation(
    world: World, slot: String, date: String, whole: Long, still: Still?, left: Long, setNow: (Long) -> Unit, side: Modifier, picture: @Composable (Modifier) -> Unit, onDone: () -> Unit,
) {
    val store = world.store
    LaunchedEffect(Unit) {
        if (still == null) store.still(Still(slot, date, whole, System.currentTimeMillis() + whole))
        while (true) { setNow(System.currentTimeMillis()); delay(250) }
    }
    LaunchedEffect(left <= 0) { if (left <= 0) onDone() }
    val seconds = ceil(left / 1000f).toInt()
    if (screen.wide) Spacer(Modifier.weight(1f)) else picture(Modifier.weight(1f).fillMaxWidth())
    val size = if (screen.wide) 48f else 30f
    Words("${seconds / 60}:${"%02d".format(seconds % 60)}", size, side.fillMaxWidth().padding(top = 12.dp), line = size, medium = true, color = look.water, align = TextAlign.Center, even = true)
    if (screen.wide) Spacer(Modifier.weight(1f))
    val running = still?.running != false
    Btn(if (running) "Pause" else "Resume", side.fillMaxWidth().padding(vertical = 12.dp), if (running) Tone.Ghost else Tone.Primary) {
        world.phone.touch("tap")
        val now = System.currentTimeMillis()
        val s = store.snapshot.still ?: return@Btn
        setNow(now)
        store.still(if (s.endsAt != null) s.copy(remainingMs = (s.endsAt - now).coerceAtLeast(0), endsAt = null) else s.copy(endsAt = now + s.remainingMs))
    }
}

/** The steps are finished: the sheep in his arms fills, the rain falls, and the day's page follows by itself. */
@Composable
private fun AmenStage(world: World, onEnd: () -> Unit) {
    var level by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) { val quiet = world.phone.rain(7f); onDispose(quiet) }
    LaunchedEffect(Unit) { delay(350); level = 100; delay(6650); onEnd() }
    val picture: @Composable (Modifier) -> Unit = { Scene(SceneId.Amen, it.semantics { contentDescription = "Go on" }.press(push = false, onClick = onEnd), level) }
    if (screen.wide) return picture(Modifier.fillMaxSize())
    Column(Modifier.fillMaxSize()) {
        Words(Stage.Amen.title, 16f, Modifier.fillMaxWidth().padding(vertical = 16.dp), line = 24f, medium = true, align = TextAlign.Center)
        picture(Modifier.weight(1f).fillMaxWidth())
    }
}

// ---- After a prayer

@Composable
fun RewardScreen(world: World, slot: String, fresh: Boolean) {
    val store = world.store
    val phone = world.phone
    val settings = store.settings
    val slots = settings.slots
    val today = today()
    val percent = goalPercent(store.completions, today, slots)
    // Compare with and without this prayer, so a sheep is announced once and only once
    val without = store.completions.filterNot { it.date == today && it.slot == slot }
    val won = remember { if (fresh) (ownedIds(flockStats(store.completions, slots)) - ownedIds(flockStats(without, slots)).toSet()).lastOrNull() else null }
    val from = remember { if (fresh) goalPercent(without, today, slots) else percent }
    val full = percent >= 100
    var shown by remember { mutableIntStateOf(from) }
    var settled by remember { mutableStateOf(!fresh) }
    var gift by remember { mutableStateOf(false) }
    var shared by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    var hush by remember { mutableStateOf<() -> Unit>({}) }
    DisposableEffect(Unit) { hush = phone.rain(if (full) 8f else 4.5f); onDispose { hush() } }
    // When the day is full, the words wait for the water, not for a clock
    LaunchedEffect(Unit) { if (!full) { delay(3700); settled = true } }

    fun home() { phone.touch("tap"); world.nav.open(Page.Home) }
    fun goOn() { hush(); if (won != null) gift = true else home() }
    // After a prayer the page moves on by itself. A tap on the picture goes sooner.
    LaunchedEffect(settled, gift, shared) { if (fresh && settled && !gift) { delay(if (full) 9000 else 1600); goOn() } }

    if (gift && won != null) {
        val sheep = sheepById(won)
        Split({ modifier ->
            Box(modifier) {
                SheepScene(percent, sheep.id, settings.dusk, Modifier.fillMaxSize(), top = 110f, label = sheep.name) { phone.touch("select") }
                Column(Modifier.fillMaxWidth().height(160.dp).veil().padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Rise { Words("A new sheep joins your flock", 14f, color = Color.White) }
                    Rise(120) { Words(sheep.name, 24f, Modifier.padding(top = 4.dp), line = 32f, medium = true, color = Color.White) }
                }
            }
        }) { picture ->
            picture(Modifier.weight(1f).fillMaxWidth())
            Column(if (screen.wide) Modifier else Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp), Arrangement.spacedBy(8.dp)) {
                Btn("Pray with ${sheep.name}", Modifier.fillMaxWidth(), height = 56.dp) { store.patch { copy(activeSheep = sheep.id) }; home() }
                Btn("Keep ${sheepById(settings.activeSheep).name}", Modifier.fillMaxWidth(), Tone.Ghost) { home() }
            }
        }
        return
    }

    val art: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            SheepScene(
                percent, settings.activeSheep, settings.dusk, Modifier.fillMaxSize(), if (fresh) Mood.Pour else Mood.Home, from, top = 118f, label = if (fresh) "Go on" else "Your sheep is $percent percent full",
                onLevel = { shown = it }, onFull = { phone.touch("rain"); settled = true },
            ) { if (fresh) goOn() else phone.touch("select") }
            Box(Modifier.fillMaxWidth().height(176.dp).veil().padding(top = 28.dp), Alignment.TopCenter) { Words("$shown%", 20f, line = 20f, medium = true, color = Color.White, even = true) }
        }
    }
    if (fresh && !full) return art(Modifier.fillMaxSize())
    Split(art) { picture ->
        picture(Modifier.weight(1f).fillMaxWidth())
        Column(if (screen.wide) Modifier else Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            if (full) Box(Modifier.fillMaxWidth().height(88.dp), Alignment.Center) {
                if (settled) Rise {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Words("“If the clouds be full of rain, they empty themselves upon the earth.”", 14f, line = 22.75f, align = TextAlign.Center, balance = true)
                        Words("Ecclesiastes 11:3", 12f, Modifier.padding(top = 4.dp), line = 16f, color = look.muted)
                    }
                }
            } else Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (full) Btn("Share", Modifier.weight(1f), Tone.Ghost) {
                    phone.touch("tap")
                    shared++ // the page waits again after a share
                    scope.launch { phone.shareSheep(settings.activeSheep, percent) }
                }
                if (!fresh) Btn("Home", Modifier.weight(2f)) { home() }
            }
        }
    }
}

/** Comes up softly. */
@Composable
private fun Rise(wait: Int = 0, words: @Composable () -> Unit) {
    val come = remember { Animatable(0f) }
    LaunchedEffect(Unit) { come.animateTo(1f, tween(520, wait, Settle)) }
    Box(Modifier.graphicsLayer { alpha = come.value; translationY = (1 - come.value) * 16.dp.toPx() }) { words() }
}
