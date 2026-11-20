package app.prayerhelper.android.ui.journey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.PrayerPointResult
import app.prayerhelper.android.core.data.TestimonyInput
import app.prayerhelper.android.core.domain.PrayerPoint
import app.prayerhelper.android.core.domain.TextLimits
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val TESTIMONY_HAPPENED_TAG = "testimony_happened"
const val TESTIMONY_PRAYED_FOR_TAG = "testimony_prayed_for"
const val TESTIMONY_REMEMBRANCE_TAG = "testimony_remembrance"
const val TESTIMONY_SAVE_TAG = "testimony_save"
const val CLOSE_NOTE_TAG = "close_note"
const val CLOSE_CONFIRM_TAG = "close_confirm"

data class EndJourneyState(
    val loading: Boolean = true,
    val point: PrayerPoint? = null,
    val today: LocalDate = LocalDate.now(),
    val prayedFor: String = "",
    val happened: String = "",
    val answeredOn: LocalDate = LocalDate.now(),
    val remembrance: String = "",
    val note: String = "",
    val showErrors: Boolean = false,
    val saving: Boolean = false,
)

/** Screens 15 and 16: record the testimony (Answered) or close the journey with an optional note. */
@HiltViewModel
class EndJourneyViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EndJourneyState())
    val state: StateFlow<EndJourneyState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val point = prayerPoints.active()
            val today = prayerDays.currentPrayerDay()
            _state.value = EndJourneyState(loading = false, point = point, today = today, prayedFor = point?.text.orEmpty(), answeredOn = today)
        }
    }

    fun edit(change: EndJourneyState.() -> EndJourneyState) { _state.value = _state.value.change() }

    /** Returns the history id when saved, or null if the form is incomplete or the journey is no longer active. */
    suspend fun saveAnswered(): Long? {
        val s = _state.value
        val point = s.point ?: return null
        if (TextLimits.clean(s.prayedFor, TextLimits.TESTIMONY_FIELD_MAX) == null ||
            TextLimits.clean(s.happened, TextLimits.TESTIMONY_FIELD_MAX) == null
        ) {
            _state.value = s.copy(showErrors = true)
            return null
        }
        _state.value = s.copy(saving = true)
        val result = prayerPoints.markAnswered(
            point.id,
            TestimonyInput(s.prayedFor, s.happened, s.answeredOn, s.remembrance.takeIf { it.isNotBlank() }),
        )
        _state.value = _state.value.copy(saving = false, showErrors = result !is PrayerPointResult.Success)
        return if (result is PrayerPointResult.Success) point.id else null
    }

    suspend fun saveClosed(): Long? {
        val s = _state.value
        val point = s.point ?: return null
        _state.value = s.copy(saving = true)
        val result = prayerPoints.close(point.id, s.note.takeIf { it.isNotBlank() })
        _state.value = _state.value.copy(saving = false, showErrors = result !is PrayerPointResult.Success)
        return if (result is PrayerPointResult.Success) point.id else null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestimonyRoute(onBack: () -> Unit, onSaved: (Long) -> Unit, viewModel: EndJourneyViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.testimony_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (s.point == null) {
            if (!s.loading) Text(stringResource(R.string.journey_none_body), style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_back)) }
            return@Column
        }
        Text(stringResource(R.string.testimony_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        OutlinedTextField(
            value = s.prayedFor,
            onValueChange = { v -> viewModel.edit { copy(prayedFor = v.take(TextLimits.TESTIMONY_FIELD_MAX)) } },
            label = { Text(stringResource(R.string.testimony_prayed_for)) },
            isError = s.showErrors && s.prayedFor.isBlank(),
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag(TESTIMONY_PRAYED_FOR_TAG),
        )
        OutlinedTextField(
            value = s.happened,
            onValueChange = { v -> viewModel.edit { copy(happened = v.take(TextLimits.TESTIMONY_FIELD_MAX)) } },
            label = { Text(stringResource(R.string.testimony_happened)) },
            isError = s.showErrors && s.happened.isBlank(),
            supportingText = { if (s.showErrors && s.happened.isBlank()) Text(stringResource(R.string.testimony_required)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag(TESTIMONY_HAPPENED_TAG),
        )
        Text(stringResource(R.string.testimony_answered_on, s.answeredOn.format(DATE)), style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = { picking = true }) { Text(stringResource(R.string.testimony_change_date)) }
        OutlinedTextField(
            value = s.remembrance,
            onValueChange = { v -> viewModel.edit { copy(remembrance = v.take(TextLimits.TESTIMONY_FIELD_MAX)) } },
            label = { Text(stringResource(R.string.testimony_remembrance)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag(TESTIMONY_REMEMBRANCE_TAG),
        )
        Text(stringResource(R.string.testimony_private), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        Button(
            onClick = { scope.launch(Dispatchers.Main) { viewModel.saveAnswered()?.let(onSaved) } },
            enabled = !s.saving,
            modifier = Modifier.fillMaxWidth().testTag(TESTIMONY_SAVE_TAG),
        ) { Text(stringResource(R.string.testimony_save)) }
        OutlinedButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_cancel)) }
    }
    if (picking) {
        val start = s.point?.journeyStartDay ?: s.today
        val state = rememberDatePickerState(
            initialSelectedDateMillis = s.answeredOn.toUtcMillis(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !date.isBefore(start) && !date.isAfter(s.today)
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.edit { copy(answeredOn = date) }
                    }
                    picking = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@Composable
fun CloseJourneyRoute(onBack: () -> Unit, onClosed: (Long) -> Unit, viewModel: EndJourneyViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.close_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (s.point == null) {
            if (!s.loading) Text(stringResource(R.string.journey_none_body), style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_back)) }
            return@Column
        }
        Text("“${s.point?.text}”", style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.close_body), style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = s.note,
            onValueChange = { v -> viewModel.edit { copy(note = v.take(TextLimits.CLOSING_NOTE_MAX)) } },
            label = { Text(stringResource(R.string.close_note)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag(CLOSE_NOTE_TAG),
        )
        Button(
            onClick = { scope.launch(Dispatchers.Main) { viewModel.saveClosed()?.let(onClosed) } },
            enabled = !s.saving,
            modifier = Modifier.fillMaxWidth().testTag(CLOSE_CONFIRM_TAG),
        ) { Text(stringResource(R.string.close_confirm)) }
        OutlinedButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_cancel)) }
    }
}
