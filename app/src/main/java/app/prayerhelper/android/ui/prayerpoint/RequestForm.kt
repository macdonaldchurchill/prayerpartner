package app.prayerhelper.android.ui.prayerpoint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.TextLimits
import app.prayerhelper.android.ui.common.ThemeChips

enum class RequestError { EMPTY, TOO_LONG }

/** Checks a request before saving (screen map 3: 1–500 characters, a theme). */
object RequestValidation {
    fun textError(text: String): RequestError? {
        val trimmed = text.trim()
        return when {
            trimmed.isEmpty() -> RequestError.EMPTY
            trimmed.length > TextLimits.PRAYER_REQUEST_MAX -> RequestError.TOO_LONG
            else -> null
        }
    }
}

@Composable
fun RequestForm(
    text: String,
    onTextChange: (String) -> Unit,
    theme: PrayerTheme?,
    onThemeChange: (PrayerTheme) -> Unit,
    textError: RequestError?,
    themeMissing: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.request_guidance), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.request_example),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(stringResource(R.string.request_field_label)) },
            minLines = 3,
            shape = MaterialTheme.shapes.medium,
            isError = textError != null,
            supportingText = {
                Text(
                    when (textError) {
                        RequestError.EMPTY -> stringResource(R.string.request_error_empty)
                        RequestError.TOO_LONG -> stringResource(R.string.request_error_too_long, TextLimits.PRAYER_REQUEST_MAX)
                        null -> stringResource(R.string.request_counter, text.trim().length, TextLimits.PRAYER_REQUEST_MAX)
                    },
                )
            },
            modifier = Modifier.fillMaxWidth().testTag(REQUEST_FIELD_TAG),
        )
        Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.titleMedium)
        ThemeChips(selected = theme, onSelect = onThemeChange)
        if (themeMissing) {
            Text(
                stringResource(R.string.theme_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

const val REQUEST_FIELD_TAG = "request_field"
