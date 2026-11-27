package app.prayerhelper.android.ui.session

import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import app.prayerhelper.android.core.designsystem.phTween
import app.prayerhelper.android.ui.common.ArcGauge
import app.prayerhelper.android.ui.common.StatusBarIcons
import app.prayerhelper.android.ui.common.featherEdges
import app.prayerhelper.android.ui.common.shortLabelRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhBadge
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PhProgressRing
import app.prayerhelper.android.core.designsystem.PhSkeleton
import app.prayerhelper.android.core.designsystem.PhTone
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phReveal

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.prayerhelper.android.R
import app.prayerhelper.android.core.content.Hymn
import app.prayerhelper.android.core.content.Passage
import app.prayerhelper.android.core.content.ResolvedPraise
import app.prayerhelper.android.core.domain.CloudEngine
import app.prayerhelper.android.core.domain.CompletionOutcome
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.core.domain.StartRefusal
import app.prayerhelper.android.ui.cloud.CloudScenes
import app.prayerhelper.android.ui.cloud.PrayerCloud
import app.prayerhelper.android.ui.cloud.cloudDescription
import app.prayerhelper.android.ui.cloud.isLowRamDevice
import app.prayerhelper.android.ui.cloud.motionReducedBySystem
import app.prayerhelper.android.ui.common.labelRes
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val SESSION_STAGE_TAG = "session_stage"
const val SESSION_CONTINUE_TAG = "session_continue"
const val SESSION_TIMER_TAG = "session_timer_toggle"
const val SESSION_REFLECTION_TAG = "session_reflection"
const val SESSION_RESULT_TAG = "session_result"
const val SESSION_DONE_TAG = "session_done"
const val SESSION_LEAVE_TAG = "session_leave"

@Composable
fun SessionRoute(
    onLeave: () -> Unit,
    onDone: () -> Unit,
    viewModel: SessionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        viewModel.load()
        viewModel.loadAi() // optional; the session is already showing and never waits for it
    }
    SessionAtmosphere(state)

    // One tick a second while a timer runs, measured against the real clock.
    LaunchedEffect(state.timerRunning) {
        if (!state.timerRunning) return@LaunchedEffect
        var last = System.nanoTime()
        while (true) {
            delay(1000)
            val now = System.nanoTime()
            viewModel.tick(Duration.ofNanos(now - last))
            last = now
        }
    }
    // Leaving the screen or the app pauses the timers and saves the stillness time.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { scope.launch { viewModel.pauseAndSave() } }
    KeepScreenOn(state.timerRunning)
    // Reminders stay quiet while a session is on screen.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { app.prayerhelper.android.notifications.ActiveSession.open = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { app.prayerhelper.android.notifications.ActiveSession.open = false }
    DisposableEffect(Unit) { onDispose { app.prayerhelper.android.notifications.ActiveSession.open = false } }

    SessionScreen(
        state = state,
        onReflection = viewModel::setReflection,
        onToggleTimer = { scope.launch { viewModel.toggleTimer() } },
        onContinue = { scope.launch { viewModel.continueStage() } },
        onLeave = { scope.launch(Dispatchers.Main) { viewModel.pauseAndSave(); onLeave() } },
        onDone = onDone,
    )
}

@Composable
private fun KeepScreenOn(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
fun SessionScreen(
    state: SessionState,
    onReflection: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onContinue: () -> Unit,
    onLeave: () -> Unit,
    onDone: () -> Unit,
) {
    StatusBarIcons(lightIcons = true)
    Box(Modifier.fillMaxSize().background(PrayerHelperTheme.extras.coral)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val result = state.result
            when {
                state.loading -> { PhSkeleton(height = 40.dp); PhSkeleton(height = 240.dp) } // a calm placeholder while the session opens
                state.refused != null -> Refused(state.refused, onLeave)
                result != null -> Result(state, result, onDone)
                state.content != null && state.stage != null -> Stage(state, state.content, state.stage, onReflection, onToggleTimer, onContinue, onLeave)
            }
        }
    }
}

/** Text that sits straight on the coral background. */
private val OnCoral = Color(0xFFFFFDF8)

@Composable
private fun Refused(reason: StartRefusal, onLeave: () -> Unit) {
    PhCard(Modifier.fillMaxWidth()) {
        Text(
            stringResource(if (reason == StartRefusal.NOT_YET_OPEN) R.string.session_not_open else R.string.session_clock_problem),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp),
        )
    }
    PhSecondaryButton(onClick = onLeave, Modifier.fillMaxWidth()) { Text(stringResource(R.string.session_leave)) }
}

@Composable
private fun Stage(
    state: SessionState,
    content: app.prayerhelper.android.core.content.ResolvedSession,
    stage: SessionStage,
    onReflection: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onContinue: () -> Unit,
    onLeave: () -> Unit,
) {
    val speech = rememberSpeechReader()
    val reduced = LocalReducedMotion.current
    val drift = with(LocalDensity.current) { PhMotion.DriftDp.dp.roundToPx() }

    // Back (your place is saved) and one dot per stage.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onLeave, Modifier.testTag(SESSION_LEAVE_TAG)) {
            Icon(PhIcons.ArrowBack, contentDescription = stringResource(R.string.session_leave), tint = OnCoral)
        }
        StageDots(state.stageNumber)
    }
    // The illustration is large on the first stage and settles smaller as the prayer goes on.
    val heroH by animateDpAsState(if (stage == SessionStage.OPENING_PRAYER) 300.dp else 190.dp, phTween(PhMotion.Emphasis, reduced = reduced), label = "hero")
    Image(
        painterResource(R.drawable.art_praying), contentDescription = null, contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxWidth().height(heroH).featherEdges(0.06f),
    )
    Text(
        stringResource(state.type.labelRes()),
        style = MaterialTheme.typography.headlineLarge, color = OnCoral,
        modifier = Modifier.semantics { heading() },
    )
    Box(Modifier.width(72.dp).height(1.5.dp).background(OnCoral.copy(alpha = 0.7f)))

    // Each stage drifts in from the right as the last one fades away.
    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            if (reduced) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (fadeIn(tween(PhMotion.Emphasis, PhMotion.Quick, PhMotion.Settle)) +
                    slideInHorizontally(tween(PhMotion.Emphasis, PhMotion.Quick, PhMotion.Settle)) { drift }) togetherWith
                    fadeOut(tween(PhMotion.Quick, easing = PhMotion.Exit)) using SizeTransform(clip = false)
            }
        },
        label = "stage",
    ) { shown ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { StageBody(state, content, shown, onReflection, onToggleTimer) }
    }

    val spoken: String? = when (stage) {
        SessionStage.OPENING_PRAYER -> content.openingPrayer
        SessionStage.SCRIPTURE -> content.scripture.spokenText() + " " + content.meditationPrompt
        SessionStage.PRAISE -> when (val p = content.praise) {
            is ResolvedPraise.PsalmText -> p.passage.spokenText()
            is ResolvedPraise.HymnText -> p.hymn.stanzas.joinToString("\n")
        }
        SessionStage.STILLNESS -> null
        SessionStage.PERSONAL_PRAYER -> content.personalPrompt
        SessionStage.THANKSGIVING -> content.thanksgiving.spokenText() + " " + content.closingPrayer
    }
    if (spoken != null) {
        // The play button reads the stage aloud with the phone's own voice.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val label = stringResource(if (speech.speaking) R.string.action_stop_reading else R.string.action_read_aloud)
            Surface(
                onClick = { if (speech.speaking) speech.stop() else speech.speak(spoken) },
                shape = CircleShape, color = OnCoral, shadowElevation = 4.dp,
                modifier = Modifier.size(80.dp).semantics { contentDescription = label },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (speech.speaking) PhIcons.Pause else PhIcons.Play, contentDescription = null, tint = PrayerHelperTheme.extras.coral, modifier = Modifier.size(38.dp))
                }
            }
        }
    }
    if (state.aiParts.isNotEmpty()) {
        Text(stringResource(R.string.ai_disclaimer), style = MaterialTheme.typography.bodySmall, color = OnCoral)
    }
    val canContinue = !state.busy && (stage != SessionStage.STILLNESS || state.stillnessFinished)
    val last = stage == SessionStage.THANKSGIVING
    PhSecondaryButton(
        onClick = { speech.stop(); onContinue() },
        enabled = canContinue,
        modifier = Modifier.fillMaxWidth().height(64.dp).testTag(SESSION_CONTINUE_TAG),
    ) {
        if (last) Icon(PhIcons.Check, contentDescription = null, modifier = Modifier.padding(end = 14.dp).size(26.dp))
        Text(stringResource(if (last) R.string.session_mark_prayed else stage.actionRes()), style = MaterialTheme.typography.titleMedium)
    }
}

/** Six dots, one per stage: the current one yellow, the ones behind you cream, the ones ahead faded. */
@Composable
private fun StageDots(current: Int) {
    val reduced = LocalReducedMotion.current
    val description = stringResource(R.string.session_step, current)
    Row(Modifier.padding(end = 12.dp).semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(6) { index ->
            val target = when {
                index + 1 == current -> PrayerHelperTheme.extras.yellow
                index + 1 < current -> OnCoral.copy(alpha = 0.9f)
                else -> OnCoral.copy(alpha = 0.3f)
            }
            val color by animateColorAsState(target, app.prayerhelper.android.core.designsystem.phTween(PhMotion.Emphasis, reduced = reduced), label = "dot")
            Box(Modifier.size(if (index + 1 == current) 18.dp else 14.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun StageBody(
    state: SessionState,
    content: app.prayerhelper.android.core.content.ResolvedSession,
    stage: SessionStage,
    onReflection: (String) -> Unit,
    onToggleTimer: () -> Unit,
) {
    Text(
        stringResource(stage.titleRes()),
        style = MaterialTheme.typography.titleLarge,
        color = OnCoral,
        modifier = Modifier.semantics { heading() }.testTag("${SESSION_STAGE_TAG}_${stage.name}"),
    )
    if (state.isRepeat) {
        Text(stringResource(R.string.session_repeat_note), style = MaterialTheme.typography.bodyMedium, color = OnCoral)
    }
    when (stage) {
        SessionStage.OPENING_PRAYER -> TextCard(
            label = stringResource(if (AiPart.PRAYER in state.aiParts) R.string.ai_prayer_label else R.string.prayer_label),
            text = content.openingPrayer,
            aiLabelled = AiPart.PRAYER in state.aiParts,
        )
        SessionStage.SCRIPTURE -> {
            Text(content.scriptureIntro, style = MaterialTheme.typography.bodyMedium, color = OnCoral)
            PassageCard(content.scripture)
            if (AiPart.SCRIPTURE in state.aiParts) Text(stringResource(R.string.ai_scripture_note), style = MaterialTheme.typography.bodySmall, color = OnCoral)
            TextCard(
                label = if (AiPart.QUESTION in state.aiParts) stringResource(R.string.ai_question_label) else null,
                text = content.meditationPrompt,
                italic = true,
                aiLabelled = AiPart.QUESTION in state.aiParts,
            )
        }
        SessionStage.PRAISE -> when (val p = content.praise) {
            is ResolvedPraise.PsalmText -> {
                Text(stringResource(R.string.praise_psalm), style = MaterialTheme.typography.labelLarge, color = OnCoral)
                PassageCard(p.passage)
            }
            is ResolvedPraise.HymnText -> HymnCard(p.hymn)
        }
        SessionStage.STILLNESS -> StillnessBody(state, content.stillnessIntro, onToggleTimer)
        SessionStage.PERSONAL_PRAYER -> PersonalBody(state, content.personalPrompt, onReflection, onToggleTimer)
        SessionStage.THANKSGIVING -> {
            Text(stringResource(R.string.thanksgiving_psalm), style = MaterialTheme.typography.labelLarge, color = OnCoral)
            PassageCard(content.thanksgiving)
            TextCard(label = stringResource(R.string.prayer_label), text = content.closingPrayer)
        }
    }
}

private fun SessionStage.titleRes() = when (this) {
    SessionStage.OPENING_PRAYER -> R.string.stage_opening
    SessionStage.SCRIPTURE -> R.string.stage_scripture
    SessionStage.PRAISE -> R.string.stage_praise
    SessionStage.STILLNESS -> R.string.stage_stillness
    SessionStage.PERSONAL_PRAYER -> R.string.stage_personal
    SessionStage.THANKSGIVING -> R.string.stage_thanksgiving
}

private fun SessionStage.actionRes() = when (this) {
    SessionStage.OPENING_PRAYER -> R.string.action_amen_continue
    SessionStage.PERSONAL_PRAYER -> R.string.action_ready
    SessionStage.THANKSGIVING -> R.string.action_amen
    else -> R.string.action_continue
}

private fun Passage.spokenText(): String = displayReference + ". " + verses.joinToString(" ") { it.text }

@Composable
private fun TextCard(label: String?, text: String, italic: Boolean = false, aiLabelled: Boolean = false) {
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (label != null) {
                if (aiLabelled) PhBadge(label, PhTone.Accent)
                else Text(label, style = MaterialTheme.typography.labelLarge, color = PrayerHelperTheme.extras.accentText)
            }
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else null,
            )
        }
    }
}

/** Scripture: the reference, then each verse with its number in small blue type, then the translation. */
@Composable
private fun PassageCard(passage: Passage) {
    val numberColor = PrayerHelperTheme.extras.accentText
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(passage.displayReference, style = MaterialTheme.typography.titleMedium, color = numberColor)
            passage.verses.forEach { verse ->
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = numberColor, fontWeight = FontWeight.Medium, fontSize = 12.sp)) { append("${verse.number}  ") }
                        append(verse.text)
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                )
            }
            Text(passage.translation.fullName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HymnCard(hymn: Hymn) {
    PhCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(hymn.title, style = MaterialTheme.typography.titleMedium, color = PrayerHelperTheme.extras.accentText)
            hymn.stanzas.forEach { Text(it, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp)) }
            Text(
                stringResource(R.string.praise_hymn_by, hymn.author, hymn.year),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Stillness: a ring that sweeps as the minutes pass, with the time left in the middle. */
@Composable
private fun StillnessBody(state: SessionState, intro: String, onToggle: () -> Unit) {
    TextCard(null, intro)
    val remaining = (state.stillnessRequired - state.stillnessElapsed).coerceAtLeast(Duration.ZERO)
    val progress = state.stillnessElapsed.toMillis().toFloat() / state.stillnessRequired.toMillis().coerceAtLeast(1)
    val reduced = LocalReducedMotion.current
    PhCard(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PhProgressRing(progress = progress, description = stringResource(R.string.stillness_ring_description, clock(remaining))) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimatedVisibility(
                    visible = state.stillnessFinished,
                    enter = if (reduced) EnterTransition.None else scaleIn(tween(PhMotion.Emphasis, easing = PhMotion.Settle), initialScale = 0.6f) + fadeIn(),
                ) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(PhIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(28.dp))
                    }
                }
                Text(
                    if (state.stillnessFinished) stringResource(R.string.stillness_done) else clock(remaining),
                    style = if (state.stillnessFinished) MaterialTheme.typography.titleMedium else MaterialTheme.typography.displayMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("stillness_clock"),
                )
            }
        }
        if (!state.stillnessFinished) {
            val first = state.stillnessElapsed == Duration.ZERO && !state.stillnessRunning
            val label = stringResource(
                when {
                    state.stillnessRunning -> R.string.stillness_pause
                    state.stillnessElapsed > Duration.ZERO -> R.string.stillness_resume
                    else -> R.string.stillness_start
                },
            )
            if (first) PhButton(onClick = onToggle, Modifier.testTag(SESSION_TIMER_TAG)) { Text(label) }
            else PhSecondaryButton(onClick = onToggle, Modifier.testTag(SESSION_TIMER_TAG)) { Text(label) }
            Text(stringResource(R.string.stillness_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
    }
}

@Composable
private fun PersonalBody(state: SessionState, prompt: String, onReflection: (String) -> Unit, onToggle: () -> Unit) {
    state.requestText?.let { TextCard(stringResource(R.string.your_request), "\u201C$it\u201D") }
    TextCard(null, prompt)
    val remaining = (state.personalLength - state.personalElapsed).coerceAtLeast(Duration.ZERO)
    if (state.personalElapsed < state.personalLength) {
        PhSecondaryButton(onClick = onToggle, Modifier.fillMaxWidth().testTag(SESSION_TIMER_TAG)) {
            Text(
                when {
                    state.personalRunning -> stringResource(R.string.stillness_remaining, clock(remaining)) + " \u00B7 " + stringResource(R.string.stillness_pause)
                    state.personalElapsed > Duration.ZERO -> stringResource(R.string.stillness_resume) + " \u00B7 " + clock(remaining)
                    else -> stringResource(R.string.personal_timer_start) + " \u00B7 " + clock(remaining)
                },
            )
        }
    }
    PhCard(Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = state.reflection,
        onValueChange = onReflection,
        label = { Text(stringResource(R.string.reflection_label)) },
        supportingText = { Text(stringResource(R.string.reflection_hint)) },
        minLines = 3,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(12.dp).testTag(SESSION_REFLECTION_TAG),
    )
    }
}

private fun clock(d: Duration): String {
    val total = d.seconds + if (d.nano > 0) 1 else 0
    return "%d:%02d".format(total / 60, total % 60)
}

/** Completion: the cloud fills in its sky tile, a gold check settles in, and the added percent is named in words. */
@Composable
private fun Result(state: SessionState, result: SessionResult, onDone: () -> Unit) {
    val reduced = LocalReducedMotion.current
    Column(
        Modifier.fillMaxWidth().testTag(SESSION_RESULT_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        var shown by remember { mutableStateOf(result.waterBefore) }
        LaunchedEffect(Unit) { shown = result.waterAfter }
        val gauge by animateFloatAsState(shown.toFloat() / 100f, phTween(PhMotion.Slow, reduced = reduced), label = "resultGauge")
        PhCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val after = CloudEngine.displayPercent(result.waterAfter)
                val gaugeDescription = cloudDescription(after, false)
                Box(Modifier.size(200.dp, 130.dp).semantics { contentDescription = gaugeDescription }) {
                    ArcGauge(gauge, Modifier.align(Alignment.TopCenter))
                    Text("$after%", style = MaterialTheme.typography.displayMedium, modifier = Modifier.align(Alignment.BottomCenter))
                }
                Text(stringResource(R.string.home_caption_today), style = MaterialTheme.typography.bodyMedium)
            }
        }
        val awarded = result.outcome == CompletionOutcome.AWARDED
        if (awarded) {
            var visible by remember { mutableStateOf(reduced) }
            LaunchedEffect(Unit) { visible = true }
            AnimatedVisibility(visible, enter = if (reduced) EnterTransition.None else scaleIn(tween(PhMotion.Emphasis, 200, PhMotion.Settle), initialScale = 0.5f) + fadeIn(tween(PhMotion.Emphasis, 200))) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Icon(PhIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(32.dp))
                }
            }
        }
        val sessionName = stringResource(state.type.shortLabelRes())
        Text(
            when (result.outcome) {
                CompletionOutcome.AWARDED -> stringResource(R.string.result_title_awarded, sessionName)
                CompletionOutcome.NOT_AWARDED_ALREADY_COMPLETED -> stringResource(R.string.result_repeat)
                CompletionOutcome.NOT_AWARDED_GRACE_EXPIRED -> stringResource(R.string.result_late)
            },
            style = MaterialTheme.typography.headlineSmall,
            color = OnCoral,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        if (awarded) PhBadge(stringResource(R.string.result_added, result.earnedPercent), PhTone.Gold)
        PhButton(onClick = onDone, Modifier.fillMaxWidth().testTag(SESSION_DONE_TAG)) { Text(stringResource(R.string.result_back_home)) }
    }
}

/** Whether the ambient sound should play: switched on, in a quiet stage, and the screen is showing. */
fun shouldPlayAmbient(enabled: Boolean, stage: SessionStage?, onScreen: Boolean): Boolean =
    enabled && onScreen && (stage == SessionStage.STILLNESS || stage == SessionStage.PERSONAL_PRAYER)

/**
 * The optional extras around a session: ambient sound during stillness and personal prayer, and
 * Do Not Disturb while the session is open. Both stop as soon as the screen is left.
 */
@Composable
private fun SessionAtmosphere(state: SessionState) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by remember(context) {
        dagger.hilt.android.EntryPointAccessors.fromApplication(context.applicationContext, app.prayerhelper.android.di.DataEntryPoint::class.java).settings().settings
    }.collectAsState(initial = app.prayerhelper.android.core.data.settings.UserSettings())
    var onScreen by remember { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onScreen = true }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onScreen = false }
    val ambient = remember(context) { app.prayerhelper.android.audio.MediaAmbientPlayer(context) }
    val dnd = remember(context) { app.prayerhelper.android.dnd.DoNotDisturb(context) }
    LaunchedEffect(settings.ambientSoundEnabled, settings.ambientVolume, state.stage, onScreen) {
        if (shouldPlayAmbient(settings.ambientSoundEnabled, state.stage, onScreen)) ambient.start(settings.ambientVolume) else ambient.stop()
    }
    val inSession = state.stage != null && state.result == null
    LaunchedEffect(settings.dndDuringSessions, inSession, onScreen) {
        if (settings.dndDuringSessions && inSession && onScreen) dnd.enter() else dnd.restore()
    }
    DisposableEffect(Unit) { onDispose { ambient.stop(); dnd.restore() } }
}
