package app.prayerhelper.android.ui.reminders

import app.prayerhelper.android.core.designsystem.PhTextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.SessionType
import app.prayerhelper.android.di.DataEntryPoint
import dagger.hilt.android.EntryPointAccessors
import java.time.Duration

const val TEST_REMINDER_TAG = "test_reminder_button"

/** Test builds only: sends a real reminder through the alarm path in ten seconds. */
@Composable
fun TestReminderButton() {
    val context = LocalContext.current
    PhTextButton(
        onClick = {
            EntryPointAccessors.fromApplication(context.applicationContext, DataEntryPoint::class.java)
                .reminders().scheduleTest(SessionType.MORNING, Duration.ofSeconds(10))
        },
        modifier = Modifier.testTag(TEST_REMINDER_TAG),
    ) { Text(stringResource(R.string.reminders_test_button)) }
}
