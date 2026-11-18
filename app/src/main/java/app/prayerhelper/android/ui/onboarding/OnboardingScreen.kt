package app.prayerhelper.android.ui.onboarding

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    SkyBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .testTag("onboarding_${state.step.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.onboarding_step, state.step.ordinal + 1, OnboardingStep.entries.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    when (state.step) {
                        OnboardingStep.WELCOME -> Intro(R.string.onboarding_welcome_title, R.string.onboarding_welcome_body)
                        OnboardingStep.ONE_REQUEST -> Intro(R.string.onboarding_one_request_title, R.string.onboarding_one_request_body)
                        OnboardingStep.THREE_SESSIONS -> Intro(R.string.onboarding_sessions_title, R.string.onboarding_sessions_body)
                        OnboardingStep.PRIVACY -> Intro(R.string.onboarding_privacy_title, R.string.onboarding_privacy_body)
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
            if (state.saveFailed) {
                Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (state.step.ordinal > 0) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("onboarding_back")) {
                        Text(stringResource(R.string.action_back))
                    }
                }
                val last = state.step == OnboardingStep.PREFERENCES
                Button(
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

@Composable
private fun Heading(res: Int) {
    Text(
        stringResource(res),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Intro(title: Int, body: Int) {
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
        modifier = Modifier.fillMaxWidth().testTag("first_name_field"),
    )
    Text(stringResource(R.string.translation_title), style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(BibleTranslation.WEB to R.string.translation_web, BibleTranslation.BSB to R.string.translation_bsb)
            .forEach { (translation, label) ->
                FilterChip(
                    selected = state.translation == translation,
                    onClick = { onTranslation(translation) },
                    label = { Text(stringResource(label)) },
                    modifier = Modifier.testTag("translation_${translation.name}"),
                )
            }
    }
    if (state.translationMissing) {
        Text(stringResource(R.string.translation_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    Text(stringResource(R.string.times_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.times_explanation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    SessionType.entries.forEach { type ->
        TextButton(onClick = { editing = type }, modifier = Modifier.fillMaxWidth().testTag("time_${type.name}")) {
            Column(Modifier.fillMaxWidth()) {
                Text(stringResource(type.labelRes()), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(
                        R.string.time_row,
                        state.schedule.reminderTime(type).display(),
                        state.schedule.openingTime(type).display(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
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
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(picker.hour, picker.minute)) }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        text = { TimePicker(state = picker) },
    )
}
