package foundation.prayerpartner.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import foundation.prayerpartner.app.art.Art
import foundation.prayerpartner.app.art.sharePicture
import foundation.prayerpartner.app.data.SLOTS
import foundation.prayerpartner.app.data.Store
import foundation.prayerpartner.app.ui.App
import foundation.prayerpartner.app.ui.Nav
import foundation.prayerpartner.app.ui.Page
import foundation.prayerpartner.app.ui.Place
import foundation.prayerpartner.app.ui.World
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The one window of the app. The screens are in `ui`; this connects them to the phone. */
class MainActivity : ComponentActivity(), Phone {
    private lateinit var store: Store
    private lateinit var nav: Nav
    override val voice by lazy { Voice(applicationContext) }
    override var mayNotify by mutableStateOf(false)
        private set
    override var mayBeExact by mutableStateOf(false)
        private set

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) askExact() else if (Build.VERSION.SDK_INT >= 33 && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) openAppSettings()
        look()
    }
    private val chooseCopy = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching { contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()?.let(store::bringBack)
    }
    private val writeCopy = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching { contentResolver.openOutputStream(uri, "wt")?.use { it.write(store.snapshot.copyJson().toString(2).toByteArray()) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.light(0, 0), SystemBarStyle.light(0, 0))
        super.onCreate(savedInstanceState)
        // Phones stay upright. Tablets may be turned, and the screens rearrange themselves.
        if (resources.configuration.smallestScreenWidthDp >= 540) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        Art.ready(this)
        store = Store.of(this)
        nav = Nav(savedInstanceState?.getStringArrayList(TRAIL)?.map(Place::parse) ?: slotOf(intent)?.let { Nav.HOME + Place(Page.Session, it) } ?: Nav.HOME)
        store.open()
        val world = World(store, nav, this)
        setContent {
            val dusk = store.settings.dusk
            LaunchedEffect(dusk) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dusk
                    isAppearanceLightNavigationBars = !dusk
                }
            }
            App(world)
            BackHandler { if (!nav.back()) moveTaskToBack(true) }
        }
    }

    /** A tap on a reminder goes straight to that prayer. */
    private fun slotOf(intent: Intent?): String? = intent?.getStringExtra(Reminders.SLOT)?.takeIf { it in SLOTS }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        slotOf(intent)?.let { nav.move(Page.Session, it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(TRAIL, ArrayList(nav.trail.map { it.toString() }))
    }

    override fun onResume() {
        super.onResume()
        look()
        store.tick()
        Reminders(applicationContext).schedule()
    }

    override fun onPause() {
        voice.hidden()
        super.onPause()
    }

    // ---- Reminders

    private fun look() {
        mayNotify = allowed() && NotificationManagerCompat.from(this).areNotificationsEnabled()
        mayBeExact = Reminders(applicationContext).canBeExact()
    }

    private fun allowed() = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    override fun askReminders() {
        when {
            Build.VERSION.SDK_INT >= 33 && !allowed() -> askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            !NotificationManagerCompat.from(this).areNotificationsEnabled() -> openAppSettings()
            else -> askExact()
        }
    }

    private fun askExact() {
        if (Build.VERSION.SDK_INT >= 31 && !Reminders(applicationContext).canBeExact()) open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
    }

    override fun openAppSettings() = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    override fun testReminder() = Reminders(applicationContext).test(10)

    // ---- Touch, sound, screen

    override fun touch(kind: String) {
        if (!store.settings.haptics) return
        val beats = when (kind) {
            "select" -> longArrayOf(0, 10, 30, 14)
            "success" -> longArrayOf(0, 18, 40, 22)
            "rain" -> longArrayOf(0, 24, 50, 24, 50, 70)
            else -> longArrayOf(0, 12)
        }
        @Suppress("DEPRECATION") // The newer way needs Android 12
        (getSystemService(VIBRATOR_SERVICE) as? Vibrator)?.takeIf { it.hasVibrator() }?.vibrate(VibrationEffect.createWaveform(beats, -1))
    }

    override fun rain(seconds: Float): () -> Unit = if (store.settings.sound) RainSound.play(seconds) else ({})

    override fun keepAwake(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // ---- Saving and sharing

    override fun saveCopy() = attempt { writeCopy.launch("prayer-partner.json") }
    override fun bringCopyBack() = attempt { chooseCopy.launch("*/*") }
    override fun openPage(address: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(address)))

    /** Makes a square picture of today's sheep. It never includes the prayer request. */
    override suspend fun shareSheep(sheep: String, percent: Int) {
        val pics = Art.load(this, Art.SHEEP + listOf("bigcloud", "raincloud", "rain-sky", "rain-land", "meadow-sky", "meadow-land"))
        val picture = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
        val c = Canvas(picture)
        sharePicture(c, pics, sheep, percent)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 0f, 230f, 0xD9012C6F.toInt(), 0x00012C6F, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 1080f, 230f, paint)
        paint.shader = null
        paint.color = -1
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = ResourcesCompat.getFont(this, R.font.poppins_medium)
        paint.textSize = 58f
        c.drawText("My sheep is full today", 540f, 98f, paint)
        paint.typeface = ResourcesCompat.getFont(this, R.font.poppins_regular)
        paint.textSize = 32f
        c.drawText("Prayer Partner", 540f, 150f, paint)
        val file = File(File(cacheDir, "shared").apply { mkdirs() }, "my-sheep.png")
        withContext(Dispatchers.IO) { file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, "Pray with me on Prayer Partner. https://macdonaldchurchill.github.io/prayerpartner/").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        open(Intent.createChooser(send, null))
    }

    private fun open(intent: Intent) = attempt { startActivity(intent) }

    private fun attempt(run: () -> Unit) {
        try {
            run()
        } catch (_: ActivityNotFoundException) {
            // Nothing on this phone can do it
        }
    }

    private companion object { const val TRAIL = "trail" }
}
