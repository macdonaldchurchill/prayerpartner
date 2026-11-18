package app.prayerhelper.android.ui.prayerpoint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.prayerhelper.android.R
import app.prayerhelper.android.core.data.PrayerPointRepository
import app.prayerhelper.android.core.data.PrayerPointResult
import app.prayerhelper.android.core.domain.PrayerTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorState(
    val editingId: Long? = null,
    val text: String = "",
    val theme: PrayerTheme? = null,
    val textError: RequestError? = null,
    val themeMissing: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val done: Boolean = false,
)

/** Creates a request when none is active, or edits the active one's wording (rule R4). */
@HiltViewModel
class PrayerPointEditorViewModel @Inject constructor(
    private val prayerPoints: PrayerPointRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            prayerPoints.active()?.let { active ->
                _state.update { it.copy(editingId = active.id, text = active.text, theme = active.theme) }
            }
        }
    }

    fun setText(text: String) = _state.update { it.copy(text = text, textError = null) }
    fun setTheme(theme: PrayerTheme) = _state.update { it.copy(theme = theme, themeMissing = false) }

    fun save() {
        val current = _state.value
        val error = RequestValidation.textError(current.text)
        if (error != null || current.theme == null) {
            _state.update { it.copy(textError = error, themeMissing = it.theme == null) }
            return
        }
        _state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = current.editingId
                ?.let { prayerPoints.updateText(it, current.text, current.theme) }
                ?: prayerPoints.create(current.text, current.theme)
            _state.update { it.copy(saving = false, done = result is PrayerPointResult.Success, saveFailed = result !is PrayerPointResult.Success) }
        }
    }
}

@Composable
fun PrayerPointEditorRoute(onDone: () -> Unit, viewModel: PrayerPointEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp).testTag(EDITOR_TAG),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    stringResource(if (state.editingId != null) R.string.request_edit_title else R.string.request_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                RequestForm(state.text, viewModel::setText, state.theme, viewModel::setTheme, state.textError, state.themeMissing)
            }
        }
        if (state.saveFailed) Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onDone) { Text(stringResource(R.string.action_cancel)) }
            Button(onClick = viewModel::save, enabled = !state.saving, modifier = Modifier.weight(1f).testTag("editor_save")) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

const val EDITOR_TAG = "prayer_point_editor"
