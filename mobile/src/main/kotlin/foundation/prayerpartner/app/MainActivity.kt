package foundation.prayerpartner.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.File

/** Shows the app's screens, which are packed inside the APK, and connects them to the phone. */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private lateinit var room: FrameLayout
    private var pickFile: ValueCallback<Array<Uri>>? = null
    private var textToSave: String? = null
    private var loaded = false

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) askExact() else if (!shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) openAppSettings()
        tell("status")
    }
    private val choose = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        pickFile?.onReceiveValue(if (uri == null) emptyArray() else arrayOf(uri))
        pickFile = null
    }
    private val save = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = textToSave
        textToSave = null
        if (uri != null && text != null) runCatching { contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.light(0, 0), SystemBarStyle.light(0, 0))
        super.onCreate(savedInstanceState)
        // Phones stay upright. Tablets may be turned, and the screens rearrange themselves.
        if (resources.configuration.smallestScreenWidthDp >= 600) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER

        val assets = WebViewAssetLoader.Builder().addPathHandler("/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web = WebView(this).apply {
            setBackgroundColor(ContextCompat.getColor(context, R.color.brand))
            overScrollMode = WebView.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = true // lets "Bring a copy back" read the chosen file
            settings.mediaPlaybackRequiresUserGesture = false
            // Follow the phone's text size, up to what the one-screen layouts can hold.
            settings.textZoom = (resources.configuration.fontScale * 100).toInt().coerceIn(90, 112)
            addJavascriptInterface(Bridge(this@MainActivity), "PrayerNative")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) = assets.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (request.url.host == HOST) return false
                    if (request.url.scheme == "https") open(Intent(Intent.ACTION_VIEW, request.url))
                    return true
                }

                override fun onPageFinished(view: WebView, url: String) {
                    loaded = true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(view: WebView, result: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                    pickFile?.onReceiveValue(emptyArray())
                    pickFile = result
                    choose.launch("*/*")
                    return true
                }
            }
        }
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)

        room = FrameLayout(this).apply {
            setBackgroundColor(ContextCompat.getColor(context, R.color.brand))
            addView(web, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        setContentView(room)
        ViewCompat.setOnApplyWindowInsetsListener(room) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        dusk(getPreferences(MODE_PRIVATE).getBoolean("dusk", false))

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val home = web.url?.substringAfter('#', "/").let { it.isNullOrEmpty() || it == "/" }
                if (!home && web.canGoBack()) web.goBack() else moveTaskToBack(true)
            }
        })

        if (savedInstanceState != null && web.restoreState(savedInstanceState) != null) return
        web.loadUrl("$START${route(intent)}")
    }

    /** A tap on a reminder goes straight to that prayer. */
    private fun route(intent: Intent?): String =
        intent?.getStringExtra(Reminders.SLOT)?.takeIf { it in ReminderPlan.SLOTS }?.let { "#/session?slot=$it" }.orEmpty()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val route = route(intent)
        if (route.isEmpty()) return
        if (loaded) web.evaluateJavascript("location.hash='$route'", null) else web.loadUrl(START + route)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
        Reminders(applicationContext).schedule()
        tell("status")
    }

    override fun onPause() {
        web.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }

    private fun tell(event: String) = web.evaluateJavascript("window.dispatchEvent(new Event('native:$event'))", null)

    // ---- Reminders

    private fun mayNotify() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun reminderStatus(): String = JSONObject()
        .put("notify", mayNotify() && androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled())
        .put("exact", Reminders(applicationContext).canBeExact())
        .put("version", BuildConfig.VERSION_NAME)
        .toString()

    fun askReminders() {
        when {
            Build.VERSION.SDK_INT >= 33 && !mayNotify() -> askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            !androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled() -> openAppSettings()
            else -> askExact()
        }
    }

    private fun askExact() {
        if (Build.VERSION.SDK_INT >= 31 && !Reminders(applicationContext).canBeExact()) {
            open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
        }
    }

    fun openAppSettings() = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Nothing on this phone can open it.
        }
    }

    // ---- Saving, sharing, screen

    fun saveText(name: String, text: String) {
        textToSave = text
        save.launch(name)
    }

    fun sharePicture(base64: String, text: String) {
        val file = File(File(cacheDir, "shared").apply { mkdirs() }, "my-sheep.png")
        file.writeBytes(Base64.decode(base64, Base64.DEFAULT))
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(null, uri)
        open(Intent.createChooser(send, null))
    }

    fun keepAwake(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** The strips behind the clock and the gesture bar match the app's look. */
    fun dusk(on: Boolean) {
        getPreferences(MODE_PRIVATE).edit().putBoolean("dusk", on).apply()
        room.setBackgroundColor(ContextCompat.getColor(this, if (on) R.color.dusk else R.color.day))
        WindowCompat.getInsetsController(window, room).apply {
            isAppearanceLightStatusBars = !on
            isAppearanceLightNavigationBars = !on
        }
    }

    private companion object {
        const val HOST = WebViewAssetLoader.DEFAULT_DOMAIN
        const val START = "https://$HOST/www/index.html"
    }
}
