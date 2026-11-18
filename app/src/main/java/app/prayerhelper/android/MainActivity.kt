package app.prayerhelper.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.prayerhelper.android.core.designsystem.PrayerHelperTheme
import app.prayerhelper.android.ui.PrayerHelperApp
import dagger.hilt.android.AndroidEntryPoint

/** The single screen container. Every screen is a Compose destination inside it. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrayerHelperTheme {
                PrayerHelperApp()
            }
        }
    }
}
