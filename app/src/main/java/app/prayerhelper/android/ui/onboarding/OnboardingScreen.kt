package app.prayerhelper.android.ui.onboarding

import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhButton
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.Alignment
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import app.prayerhelper.android.core.designsystem.LocalReducedMotion
import app.prayerhelper.android.core.designsystem.PhBadge
import app.prayerhelper.android.core.designsystem.PhCard
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhMotion
import app.prayerhelper.android.core.designsystem.PhSegmented
import app.prayerhelper.android.core.designsystem.PhTone
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.phTween

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import app.prayerhelper.android.core.designsystem.PhAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.settings.BibleTranslation
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.ui.common.SkyBackground
import app.prayerhelper.android.ui.common.display
import app.prayerhelper.android.ui.common.labelRes
import app.prayerhelper.android.ui.prayerpoint.RequestForm
import java.time.LocalTime

/** First launch: introduction, the first prayer request, then preferences. */
@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    BackHandler(enabled = state.step.ordinal > 0) { viewModel.back() }
    OnboardingScreen(
        state = state,
        onNext = viewModel::next,
        onBack = viewModel::back,
        onRequestText = viewModel::setRequestText,
        onTheme = viewModel::setTheme,
        onFirstName = viewModel::setFirstName,
        onTranslation = viewModel::setTranslation,
        onReminder = viewModel::setReminder,
        onFinish = viewModel::finish,
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onRequestText: (String) -> Unit,
    onTheme: (app.prayerhelper.android.core.domain.PrayerTheme) -> Unit,
    onFirstName: (String) -> Unit,
    onTranslation: (BibleTranslation) -> Unit,
    onReminder: (SessionType, LocalTime) -> Unit,
    onFinish: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val drift = with(LocalDensity.current) { PhMotion.DriftDp.dp.roundToPx() }
    SkyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .testTag("onboarding_${state.step.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            StepProgress(state.step.ordinal + 1, OnboardingStep.entries.size)
            Text(
                stringResource(R.string.onboarding_step, state.step.ordinal + 1, OnboardingStep.entries.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Pages drift in from the right going forward and from the left going back.
            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    if (reduced) {
                        ContentTransform(EnterTransition.None, ExitTransition.None)
                    } else {
                        (fadeIn(tween(PhMotion.Emphasis, PhMotion.Quick, PhMotion.Settle)) +
                            slideInHorizontally(tween(PhMotion.Emphasis, PhMotion.Quick, PhMotion.Settle)) { if (forward) drift else -drift }) togetherWith
                            (fadeOut(tween(PhMotion.Quick, easing = PhMotion.Exit)) +
                                slideOutHorizontally(tween(PhMotion.Standard, easing = PhMotion.Exit)) { if (forward) -drift / 2 else drift / 2 })
                    }
                },
                label = "onboarding",
            ) { step ->
                PhCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        when (step) {
                            OnboardingStep.WELCOME -> Intro(PhIcons.Pray, R.string.onboarding_welcome_title, R.string.onboarding_welcome_body)
                            OnboardingStep.ONE_REQUEST -> Intro(PhIcons.Journey, R.string.onboarding_one_request_title, R.string.onboarding_one_request_body)
                            OnboardingStep.THREE_SESSIONS -> Intro(PhIcons.History, R.string.onboarding_sessions_title, R.string.onboarding_sessions_body)
                            OnboardingStep.PRIVACY -> Intro(PhIcons.Lock, R.string.onboarding_privacy_title, R.string.onboarding_privacy_body)
                            OnboardingStep.REQUEST -> {
                                Heading(R.string.request_title)
                                RequestForm(
                                    text = state.requestText,
                                    onTextChange = onRequestText,
                                    theme = state.theme,
                                    onThemeChange = onTheme,
                                    textError = state.requestError,
                                    themeMissing = state.themeMissing,
                                )
                            }
                            OnboardingStep.PREFERENCES -> Preferences(state, onFirstName, onTranslation, onReminder)
                        }
                    }
                }
            }
            if (state.saveFailed) {
                Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (state.step.ordinal > 0) {
                    PhTextButton(onClick = onBack, modifier = Modifier.testTag("onboarding_back")) {
                        Text(stringResource(R.string.action_back))
                    }
                }
                val last = state.step == OnboardingStep.PREFERENCES
                PhButton(
                    onClick = if (last) onFinish else onNext,
                    enabled = !state.saving,
                    modifier = Modifier.weight(1f).testTag(if (last) "onboarding_finish" else "onboarding_next"),
                ) {
                    Text(stringResource(if (last) R.string.start_journey else R.string.action_continue))
                }
            }
        }
    }
}

/** Segments that fill with blue as the welcome pages go by. */
@Composable
private fun StepProgress(current: Int, total: Int) {
    val reduced = LocalReducedMotion.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            val color by animateColorAsState(
                if (index < current) MaterialTheme.colorScheme.primary else PrayerHelperTheme.extras.silverSurface,
                phTween(PhMotion.Emphasis, reduced = reduced),
                label = "step",
            )
            Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun Heading(res: Int) {
    Text(
        stringResource(res),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
}

/** A welcome page: a soft blue disc holding one icon, then the words. */
@Composable
private fun Intro(icon: androidx.compose.ui.graphics.vector.ImageVector, title: Int, body: Int) {
    Box(
        Modifier.size(72.dp).clip(CircleShape).background(PrayerHelperTheme.extras.blueTint),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) }
    Heading(title)
    Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Preferences(
    state: OnboardingState,
    onFirstName: (String) -> Unit,
    onTranslation: (BibleTranslation) -> Unit,
    onReminder: (SessionType, LocalTime) -> Unit,
) {
    var editing by remember { mutableStateOf<SessionType?>(null) }
    Heading(R.string.preferences_title)
    OutlinedTextField(
        value = state.firstName,
        onValueChange = onFirstName,
        label = { Text(stringResource(R.string.name_label)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag("first_name_field"),
    )
    Text(stringResource(R.string.translation_title), style = MaterialTheme.typography.titleMedium)
    val translations = listOf(BibleTranslation.WEB to R.string.translation_web, BibleTranslation.BSB to R.string.translation_bsb)
    PhSegmented(
        options = translations.map { stringResource(it.second) },
        selectedIndex = translations.indexOfFirst { it.first == state.translation },
        onSelect = { onTranslation(translations[it].first) },
        tags = translations.map { "translation_${it.first.name}" },
    )
    if (state.translationMissing) {
        Text(stringResource(R.string.translation_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    Text(stringResource(R.string.times_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.times_explanation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    SessionType.entries.forEach { type ->
        PhCard(Modifier.fillMaxWidth().testTag("time_${type.name}"), onClick = { editing = type }) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(type.labelRes()), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.time_row, state.schedule.reminderTime(type).display(), state.schedule.openingTime(type).display()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(PhIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
    if (state.scheduleInvalid) {
        Text(stringResource(R.string.times_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    editing?.let { type ->
        TimeDialog(
            initial = state.schedule.reminderTime(type),
            onDismiss = { editing = null },
            onConfirm = { onReminder(type, it); editing = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val context = LocalContext.current
    val picker = rememberTimePickerState(initial.hour, initial.minute, DateFormat.is24HourFormat(context))
    PhAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            PhTextButton(onClick = { onConfirm(LocalTime.of(picker.hour, picker.minute)) }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { PhTextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        text = { TimePicker(state = picker) },
    )
}
