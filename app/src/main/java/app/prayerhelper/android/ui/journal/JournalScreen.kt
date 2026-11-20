package app.prayerhelper.android.ui.journal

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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).testTag(JOURNAL_SCREEN_TAG),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.journal_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        val list = entries ?: return@Column
        Box(Modifier.testTag(JOURNAL_LOADED_TAG))
        if (list.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.journal_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.journal_empty_body), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        list.forEach { entry ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val date = entry.createdAt.atZone(zone).toLocalDate().format(DATE_TIME)
                    val session = entry.session?.type
                    Text(
                        if (session != null) stringResource(R.string.journal_entry_line, date, stringResource(session.labelRes())) else stringResource(R.string.journal_entry_plain, date),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(entry.text, style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { draft = entry.text; editing = entry }, Modifier.defaultMinSize(minHeight = 48.dp).testTag(journalEditTag(entry.id))) {
                            Text(stringResource(R.string.journal_edit))
                        }
                        TextButton(onClick = { deleting = entry }, Modifier.defaultMinSize(minHeight = 48.dp).testTag(journalDeleteTag(entry.id))) {
                            Text(stringResource(R.string.journal_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = onBack, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_back)) }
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
                    modifier = Modifier.fillMaxWidth().testTag(JOURNAL_EDIT_FIELD_TAG),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = draft.isNotBlank(),
                    onClick = { scope.launch(Dispatchers.Main) { viewModel.save(entry.id, draft); editing = null } },
                    modifier = Modifier.testTag(JOURNAL_SAVE_TAG),
                ) { Text(stringResource(R.string.journal_save)) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.journal_delete_title)) },
            text = { Text(stringResource(R.string.journal_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = { scope.launch(Dispatchers.Main) { viewModel.delete(entry.id); deleting = null } },
                    modifier = Modifier.testTag(JOURNAL_DELETE_CONFIRM_TAG),
                ) { Text(stringResource(R.string.journal_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
