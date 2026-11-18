package app.prayerhelper.android.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.prayerhelper.android.core.domain.PrayerTheme

/** Theme choice for a prayer request (decision D8). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeChips(selected: PrayerTheme?, onSelect: (PrayerTheme) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PrayerTheme.entries.forEach { theme ->
            FilterChip(
                selected = theme == selected,
                onClick = { onSelect(theme) },
                label = { Text(stringResource(theme.labelRes())) },
                modifier = Modifier.testTag("theme_${theme.name}"),
            )
        }
    }
}
