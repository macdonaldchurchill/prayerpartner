package app.prayerhelper.android

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Application entry point. Hilt sets up dependency injection from here. */
@HiltAndroidApp
class PrayerHelperApplication : Application()
