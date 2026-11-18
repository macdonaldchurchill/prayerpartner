package app.prayerhelper.android.ui.cloud

import android.app.ActivityManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.prayerhelper.android.R

/** Entry-level phones (e.g. Android Go) get the lighter cloud (plan section 7.2). */
@Composable
fun isLowRamDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        (context.getSystemService(ActivityManager::class.java))?.isLowRamDevice ?: false
    }
}

/** True when the phone's "Remove animations" accessibility setting is on. */
@Composable
fun motionReducedBySystem(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** What TalkBack reads for the cloud. */
@Composable
fun cloudDescription(percent: Int, raining: Boolean): String =
    if (raining) stringResource(R.string.cloud_description_raining, percent) else stringResource(R.string.home_cloud_description, percent)
