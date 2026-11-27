package app.prayerhelper.android.ui.history

import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhCard
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.R
import app.prayerhelper.android.core.designsystem.PhBadge
import app.prayerhelper.android.core.designsystem.PhEmptyState
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhSkeleton
import app.prayerhelper.android.core.designsystem.PhTone
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.ui.common.PhScreen
import app.prayerhelper.android.ui.common.ScreenTitle
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.domain.JourneyCalendar
import app.prayerhelper.android.core.domain.JourneyStatus
import app.prayerhelper.android.core.domain.PrayerPoint
import app.prayerhelper.android.core.domain.Testimony
import app.prayerhelper.android.navigation.TopLevelDestination
import app.prayerhelper.android.ui.AppTestTags
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val HISTORY_LOADED_TAG = "history_loaded"
const val HISTORY_DELETE_TAG = "history_delete"
const val HISTORY_DELETE_CONFIRM_TAG = "history_delete_confirm"
const val HISTORY_DETAIL_TAG = "history_detail"
const val ARG_ID = "id"
fun historyItemTag(id: Long) = "history_item_$id"

private val DATE: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** An ended journey as listed in History, with how many prayer days it lasted. */
data class HistoryItem(val point: PrayerPoint, val daysPrayed: Int, val endedOn: LocalDate)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
) : ViewModel() {
    private val _items = MutableStateFlow<List<HistoryItem>?>(null)
    val items: StateFlow<List<HistoryItem>?> = _items.asStateFlow()

    init {
        viewModelScope.launch { prayerPoints.history.collect { _items.value = it.map { p -> item(prayerDays, p) } } }
    }
}

internal suspend fun item(prayerDays: PrayerDayRepository, point: PrayerPoint): HistoryItem {
    val endedAt: Instant = point.answeredAt ?: point.closedAt ?: point.updatedAt
    val endedOn = prayerDays.prayerDayOf(endedAt)
    val days = if (endedOn.isBefore(point.journeyStartDay)) 1 else JourneyCalendar.dayNumber(point.journeyStartDay, endedOn)
    return HistoryItem(point, days, endedOn)
}

@Composable
fun HistoryRoute(onOpen: (Long) -> Unit, viewModel: HistoryViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsState()
    PhScreen(tag = AppTestTags.screen(TopLevelDestination.HISTORY)) {
        ScreenTitle(stringResource(R.string.history_title), modifier = Modifier.phReveal(0))
        val list = items
        if (list == null) {
            repeat(3) { PhSkeleton(height = 110.dp) } // a calm placeholder while history loads
            return@PhScreen
        }
        Box(Modifier.testTag(HISTORY_LOADED_TAG))
        if (list.isEmpty()) {
            PhEmptyState(
                icon = PhIcons.History,
                title = stringResource(R.string.history_empty_title),
                body = stringResource(R.string.history_empty_body),
                footer = stringResource(R.string.history_private),
            )
            return@PhScreen
        }
        list.forEachIndexed { index, entry ->
            PhCard(Modifier.fillMaxWidth().phReveal(index + 1).testTag(historyItemTag(entry.point.id)), onClick = { onOpen(entry.point.id) }) {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(entry.point.status)
                        Text("\u201C${entry.point.text}\u201D", style = MaterialTheme.typography.titleMedium)
                        Text(
                            pluralStringResource(R.plurals.history_days_prayed, entry.daysPrayed, entry.daysPrayed) + " \u00B7 " + entry.endedOn.format(DATE),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(PhIcons.Chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Answered (gold) and Closed (silver) are told apart by their words, not only by colour. */
@Composable
private fun StatusBadge(status: JourneyStatus) {
    val answered = status == JourneyStatus.ANSWERED
    PhBadge(stringResource(if (answered) R.string.history_answered else R.string.history_closed), if (answered) PhTone.Gold else PhTone.Silver)
}

data class HistoryDetailState(
    val loading: Boolean = true,
    val item: HistoryItem? = null,
    val testimony: Testimony? = null,
    val deleted: Boolean = false,
)

@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val prayerPoints: PrayerPointRepository,
    private val prayerDays: PrayerDayRepository,
) : ViewModel() {
    private val id: Long = requireNotNull(savedState.get<Long>(ARG_ID)) { "Missing history id" }
    private val _state = MutableStateFlow(HistoryDetailState())
    val state: StateFlow<HistoryDetailState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val point = prayerPoints.byId(id)?.takeIf { !it.isActive }
            _state.value = HistoryDetailState(
                loading = false,
                item = point?.let { item(prayerDays, it) },
                testimony = point?.let { prayerPoints.testimonyFor(id) },
            )
        }
    }

    suspend fun delete(): Boolean {
        val ok = prayerPoints.deleteFromHistory(id)
        if (ok) _state.value = HistoryDetailState(loading = false, deleted = true)
        return ok
    }
}

@Composable
fun HistoryDetailRoute(onBack: () -> Unit, viewModel: HistoryDetailViewModel = hiltViewModel()) {
    val s by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    var confirming by remember { mutableStateOf(false) }
    PhScreen(tag = HISTORY_DETAIL_TAG) {
        val entry = s.item
        if (entry == null) {
            if (!s.loading) Text(stringResource(R.string.history_gone), style = MaterialTheme.typography.bodyLarge)
            PhSecondaryButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_back)) }
            return@PhScreen
        }
        val point = entry.point
        StatusBadge(point.status)
        Text("“${point.text}”", style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(point.theme.labelRes()), style = MaterialTheme.typography.labelMedium, color = PrayerHelperTheme.extras.accentText)
        Text(
            stringResource(R.string.history_journey_line, point.journeyStartDay.format(DATE), entry.endedOn.format(DATE)) + " · " +
                pluralStringResource(R.plurals.history_days_prayed, entry.daysPrayed, entry.daysPrayed),
            style = MaterialTheme.typography.bodyMedium,
        )
        s.testimony?.let { t ->
            PhCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.testimony_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Labelled(R.string.testimony_prayed_for, t.whatPrayedFor)
                    Labelled(R.string.testimony_happened, t.whatHappened)
                    Labelled(R.string.testimony_answered_label, t.answeredOn.format(DATE))
                    t.remembrance?.let { Labelled(R.string.testimony_remembrance, it) }
                }
            }
        }
        point.closingNote?.let { note ->
            PhCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Labelled(R.string.close_note_label, note) }
            }
        }
        PhSecondaryButton(onClick = { confirming = true }, Modifier.fillMaxWidth().testTag(HISTORY_DELETE_TAG)) {
            Text(stringResource(R.string.history_delete), color = MaterialTheme.colorScheme.error)
        }
        PhSecondaryButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_back)) }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_body)) },
            confirmButton = {
                PhTextButton(
                    onClick = { scope.launch(Dispatchers.Main) { if (viewModel.delete()) onBack() else confirming = false } },
                    modifier = Modifier.testTag(HISTORY_DELETE_CONFIRM_TAG),
                ) { Text(stringResource(R.string.history_delete_confirm)) }
            },
            dismissButton = { PhTextButton(onClick = { confirming = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun Labelled(label: Int, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = PrayerHelperTheme.extras.accentText)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
