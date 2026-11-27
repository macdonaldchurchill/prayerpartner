package app.prayerhelper.android.ui.journal

import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.core.designsystem.PhTextButton
import app.prayerhelper.android.core.designsystem.PhSecondaryButton
import app.prayerhelper.android.core.designsystem.PhCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import app.prayerhelper.android.core.designsystem.PhEmptyState
import app.prayerhelper.android.core.designsystem.PhIcons
import app.prayerhelper.android.core.designsystem.PhSkeleton
import app.prayerhelper.android.core.designsystem.phReveal
import app.prayerhelper.android.ui.common.PhScreen
import app.prayerhelper.android.ui.common.ScreenTitle
import androidx.compose.ui.unit.sp
import app.prayerhelper.android.core.data.JournalRepository
import app.prayerhelper.android.core.data.PrayerDayRepository
import app.prayerhelper.android.core.domain.JournalEntry
import app.prayerhelper.android.core.domain.TextLimits
import app.prayerhelper.android.ui.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val JOURNAL_LOADED_TAG = "journal_loaded"
const val JOURNAL_SCREEN_TAG = "journal_screen"
const val JOURNAL_EDIT_FIELD_TAG = "journal_edit_field"
const val JOURNAL_SAVE_TAG = "journal_save"
const val JOURNAL_DELETE_CONFIRM_TAG = "journal_delete_confirm"
fun journalEditTag(id: Long) = "journal_edit_$id"
fun journalDeleteTag(id: Long) = "journal_delete_$id"

@HiltViewModel
class JournalViewModel @Inject constructor(private val journal: JournalRepository) : ViewModel() {
    private val _entries = MutableStateFlow<List<JournalEntry>?>(null)
    val entries: StateFlow<List<JournalEntry>?> = _entries.asStateFlow()

    init {
        viewModelScope.launch { journal.observeAll().collect { _entries.value = it } }
    }

    suspend fun save(id: Long, text: String): Boolean = journal.update(id, text) != null
    suspend fun delete(id: Long): Boolean = journal.delete(id)
}

private val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Screen map 19: browse, edit and delete reflections. Private, on this phone only. */
@Composable
fun JournalRoute(onBack: () -> Unit, viewModel: JournalViewModel = hiltViewModel()) {
    val entries by viewModel.entries.collectAsState()
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<JournalEntry?>(null) }
    var deleting by remember { mutableStateOf<JournalEntry?>(null) }
    var draft by remember { mutableStateOf("") }
    val zone = remember { java.time.ZoneId.systemDefault() }

    PhScreen(tag = JOURNAL_SCREEN_TAG) {
        ScreenTitle(stringResource(R.string.journal_title), modifier = Modifier.phReveal(0))
        val list = entries
        if (list == null) {
            repeat(3) { PhSkeleton(height = 110.dp) } // a calm placeholder while reflections load
            return@PhScreen
        }
        Box(Modifier.testTag(JOURNAL_LOADED_TAG))
        if (list.isEmpty()) {
            PhEmptyState(PhIcons.Book, stringResource(R.string.journal_empty_title), stringResource(R.string.journal_empty_body))
        }
        list.forEachIndexed { index, entry ->
            PhCard(Modifier.fillMaxWidth().phReveal(index + 1)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val date = entry.createdAt.atZone(zone).toLocalDate().format(DATE_TIME)
                    val session = entry.session?.type
                    Text(
                        if (session != null) stringResource(R.string.journal_entry_line, date, stringResource(session.labelRes())) else stringResource(R.string.journal_entry_plain, date),
                        style = MaterialTheme.typography.labelMedium,
                        color = PrayerHelperTheme.extras.accentText,
                    )
                    Text(entry.text, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhTextButton(onClick = { draft = entry.text; editing = entry }, Modifier.defaultMinSize(minHeight = 48.dp).testTag(journalEditTag(entry.id))) {
                            Text(stringResource(R.string.journal_edit))
                        }
                        PhTextButton(onClick = { deleting = entry }, Modifier.defaultMinSize(minHeight = 48.dp).testTag(journalDeleteTag(entry.id))) {
                            Text(stringResource(R.string.journal_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        PhSecondaryButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_back)) }
    }
    editing?.let { entry ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.journal_edit)) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(TextLimits.JOURNAL_ENTRY_MAX) },
                    minLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag(JOURNAL_EDIT_FIELD_TAG),
                )
            },
            confirmButton = {
                PhTextButton(
                    enabled = draft.isNotBlank(),
                    onClick = { scope.launch(Dispatchers.Main) { viewModel.save(entry.id, draft); editing = null } },
                    modifier = Modifier.testTag(JOURNAL_SAVE_TAG),
                ) { Text(stringResource(R.string.journal_save)) }
            },
            dismissButton = { PhTextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.journal_delete_title)) },
            text = { Text(stringResource(R.string.journal_delete_body)) },
            confirmButton = {
                PhTextButton(
                    onClick = { scope.launch(Dispatchers.Main) { viewModel.delete(entry.id); deleting = null } },
                    modifier = Modifier.testTag(JOURNAL_DELETE_CONFIRM_TAG),
                ) { Text(stringResource(R.string.journal_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { PhTextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
