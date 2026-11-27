package app.prayerhelper.android.ui.common

import androidx.annotation.StringRes
import app.prayerhelper.android.R
import app.prayerhelper.android.core.domain.PrayerTheme
import app.prayerhelper.android.core.domain.SessionType
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@StringRes
fun PrayerTheme.labelRes(): Int = when (this) {
    PrayerTheme.PROVISION_AND_WORK -> R.string.theme_provision_and_work
    PrayerTheme.HEALING_AND_HEALTH -> R.string.theme_healing_and_health
    PrayerTheme.FAMILY_AND_RELATIONSHIPS -> R.string.theme_family_and_relationships
    PrayerTheme.GUIDANCE_AND_DECISIONS -> R.string.theme_guidance_and_decisions
    PrayerTheme.PEACE_AND_ANXIETY -> R.string.theme_peace_and_anxiety
    PrayerTheme.SALVATION_OF_A_LOVED_ONE -> R.string.theme_salvation_of_a_loved_one
    PrayerTheme.BREAKTHROUGH_AND_WAITING -> R.string.theme_breakthrough_and_waiting
    PrayerTheme.OTHER -> R.string.theme_other
}

@StringRes
fun SessionType.labelRes(): Int = when (this) {
    SessionType.MORNING -> R.string.session_morning
    SessionType.AFTERNOON -> R.string.session_afternoon
    SessionType.EVENING -> R.string.session_evening
}

/** Local time in the phone's own style (12- or 24-hour, by locale). */
fun LocalTime.display(): String = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(this)

/** The short form used on Home: "Morning". */
fun SessionType.shortLabelRes(): Int = when (this) {
    SessionType.MORNING -> R.string.session_short_morning
    SessionType.AFTERNOON -> R.string.session_short_afternoon
    SessionType.EVENING -> R.string.session_short_evening
}

/** The category icon of a prayer request's theme. */
fun PrayerTheme.icon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    PrayerTheme.HEALING_AND_HEALTH -> app.prayerhelper.android.core.designsystem.PhIcons.Heart
    PrayerTheme.FAMILY_AND_RELATIONSHIPS -> app.prayerhelper.android.core.designsystem.PhIcons.Family
    PrayerTheme.PROVISION_AND_WORK -> app.prayerhelper.android.core.designsystem.PhIcons.Briefcase
    PrayerTheme.PEACE_AND_ANXIETY -> app.prayerhelper.android.core.designsystem.PhIcons.Peace
    else -> app.prayerhelper.android.core.designsystem.PhIcons.Star
}
