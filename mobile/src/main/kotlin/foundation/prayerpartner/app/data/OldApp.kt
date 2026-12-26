package foundation.prayerpartner.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.File

/**
 * Versions 2.0 and earlier kept their prayers where web pages keep things. This opens that place once, unseen,
 * after the update, and hands everything to the new app. Nothing is shown and nothing leaves the phone.
 */
object OldApp {
    private const val PLACE = "https://appassets.androidplatform.net/www/index.html"
    private const val PAGE = """<!doctype html><script>
const done = (a, b) => Carry.take(a ? JSON.stringify(a) : "", b ? JSON.stringify(b) : "");
const plain = (k) => { try { return JSON.parse(localStorage.getItem("pp:" + k)); } catch { return null; } };
const open = indexedDB.open("prayer-partner", 1);
open.onupgradeneeded = () => open.result.createObjectStore("kv");
open.onerror = () => done(plain("snapshot"), plain("partner"));
open.onsuccess = () => {
  try {
    const s = open.result.transaction("kv").objectStore("kv"), a = s.get("snapshot"), b = s.get("partner");
    b.onsuccess = () => done(a.result || plain("snapshot"), b.result || plain("partner"));
    b.onerror = () => done(null, null);
  } catch { done(plain("snapshot"), plain("partner")); }
};
</script>"""

    class Found(val prayers: JSONObject?, val own: JSONObject?)

    private fun json(text: String) = runCatching { JSONObject(text) }.getOrNull()
    private fun folder(context: Context) = File(context.applicationInfo.dataDir, "app_webview")
    fun wasHere(context: Context) = folder(context).isDirectory

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun read(context: Context, then: (found: Found?) -> Unit) {
        var web: WebView? = null
        var finished = false
        fun finish(found: Found?) {
            if (finished) return
            finished = true
            then(found)
            web?.destroy()
        }
        // If the phone's web view does not answer, open anyway. The old copy stays, and is tried again next time.
        Store.main.postDelayed({ finish(null) }, 12_000)
        try {
            web = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                addJavascriptInterface(object {
                    @JavascriptInterface fun take(prayers: String, own: String) { Store.main.post { finish(Found(json(prayers), json(own))) } }
                }, "Carry")
                webViewClient = object : WebViewClient() {
                    // Every address is answered here, so nothing is ever fetched
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                        WebResourceResponse("text/html", "utf-8", (if (request.isForMainFrame) PAGE else "").byteInputStream())
                }
                loadUrl(PLACE)
            }
        } catch (_: RuntimeException) {
            finish(null)
        }
    }

    /** Only called when the new app already has its own saved prayers, and before any web view is open. */
    fun clear(context: Context) = folder(context).deleteRecursively()
}
