package app.prayerhelper.android

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application entry point. Hilt sets up dependency injection from here. */
@HiltAndroidApp
class PrayerHelperApplication : Application() {

    @Inject lateinit var dataStartup: DataStartup

    /** Work that should outlive any single screen. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch { dataStartup.run() }
    }
}
