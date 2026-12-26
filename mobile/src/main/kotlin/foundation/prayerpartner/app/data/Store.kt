package foundation.prayerpartner.app.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import foundation.prayerpartner.app.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.Executors

/** Everything the screens show and change. One for the whole app, used on the main thread. */
class Store(private val app: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val file = JsonFile(File(app.filesDir, "prayers.json"))
    private val disk = Executors.newSingleThreadExecutor()

    val library: Library by lazy { Library(asset("liturgy.json"), asset("prayer-book.json")) }
    val partner = Partner(JsonFile(File(app.filesDir, "partner.json")), scope)

    var snapshot by mutableStateOf(Snapshot.parse(null, today()))
        private set
    var ready by mutableStateOf(false)
        private set
    /** The prayer the reminder inside the app is showing. */
    var banner by mutableStateOf<String?>(null)

    val settings get() = snapshot.settings
    val request get() = snapshot.request
    val completions get() = snapshot.completions

    private fun asset(name: String) = JSONObject(app.assets.open(name).use { it.readBytes().decodeToString() })

    /** Opens what was saved. The first time after the update from the old app, that app's prayers are carried over first. */
    fun open() {
        if (ready) return
        val saved = file.read()
        if (saved != null) {
            begin(saved)
            disk.execute { if (OldApp.wasHere(app)) OldApp.clear(app) }
            return
        }
        if (!OldApp.wasHere(app)) return begin(null)
        OldApp.read(app) { old ->
            old?.own?.let { JsonFile(File(app.filesDir, "partner.json")).write(it) }
            begin(old?.prayers)
            if (old?.prayers != null) save()
        }
    }

    private fun begin(saved: JSONObject?) {
        snapshot = Snapshot.parse(saved, today())
        ready = true
        tellPhone()
    }

    private fun change(next: Snapshot) {
        snapshot = next
        save()
        tellPhone()
    }

    private fun save() {
        val text = snapshot
        disk.execute { file.write(text.json()) }
    }

    fun saveRequest(text: String, category: String) {
        val now = now()
        val was = request
        change(snapshot.copy(request = PrayerRequest(was?.id ?: newId(), text.trim(), category, was?.createdAt ?: now, now)))
    }

    /** Returns false when this time of prayer was already kept today. */
    fun complete(slot: String): Boolean {
        val date = today()
        val added = !isKept(completions, date, slot)
        val all = if (added) completions + Completion(newId(), date, slot, now(), request?.id.orEmpty()) else completions
        val runtime = snapshot.runtime.on(date)
        banner = null
        change(
            snapshot.copy(
                completions = all, still = null, runtime = runtime.copy(activeSlot = null, dismissed = runtime.dismissed + slot),
                settings = settings.copy(earned = ownedIds(flockStats(all, settings.slots), settings.earned)),
            ),
        )
        return added
    }

    fun patch(edit: Settings.() -> Settings) = change(snapshot.copy(settings = settings.edit()))
    fun still(still: Still?) = change(snapshot.copy(still = still))
    private fun runtime(edit: Runtime.() -> Runtime) = change(snapshot.copy(runtime = snapshot.runtime.on(today()).edit()))
    fun praying(slot: String?) = runtime { copy(activeSlot = slot) }

    fun snooze(slot: String) {
        banner = null
        runtime { copy(snoozeUntil = snoozeUntil + (slot to System.currentTimeMillis() + maxOf(10, settings.intervalMin) * 60_000L)) }
    }

    fun dismissToday(slot: String) {
        banner = null
        runtime { copy(dismissed = dismissed + slot) }
    }

    /** Looks at the clock. Returns a prayer that has just come due, and shows it unless the person chose Focus. */
    fun tick(): String? {
        if (!ready) return null
        if (snapshot.runtime.date != today()) {
            banner = null
            runtime { this }
        }
        if (!settings.onboarded) return null
        val clock = LocalTime.now()
        val now = System.currentTimeMillis()
        val slot = dueSlot(snapshot, today(), clock.hour * 60 + clock.minute, now) ?: return null
        if (banner == slot) return null
        runtime { copy(lastFired = lastFired + (slot to now), fireCount = fireCount + (slot to (fireCount[slot] ?: 0) + 1), firedOnce = firedOnce + slot) }
        if (settings.mode != "focus") banner = slot
        return slot
    }

    fun clearAll() {
        disk.execute { partner.forget() }
        banner = null
        change(Snapshot.parse(null, today()))
    }

    /** Brings back a saved copy. Returns false when the file is something else. */
    fun bringBack(text: String): Boolean {
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return false
        val prayers = Snapshot.completionsOf(o)
        val request = PrayerRequest.parse(o.optJSONObject("request"))
        val saved = o.optJSONObject("settings")
        if (prayers == null && request == null && saved == null) return false
        val all = prayers ?: completions
        val next = Settings.parse(saved, settings).copy(onboarded = true)
        change(snapshot.copy(request = request ?: this.request, completions = all, settings = next.copy(earned = ownedIds(flockStats(all, next.slots), next.earned))))
        return true
    }

    private var told = ""

    /** Tells the alarms when to ring. Times and what was prayed only: never the prayer request. */
    private fun tellPhone() {
        val date = today()
        val runtime = snapshot.runtime.on(date)
        val quiet = SLOTS.filter { isKept(completions, date, it) || it in runtime.dismissed }
        val json = JSONObject().put("active", settings.onboarded).put("date", date)
            .put("times", JSONObject(settings.slots.associateWith { settings.time(it) }))
            .put("mode", settings.mode).put("intervalMin", settings.intervalMin).put("sound", settings.sound).put("vibrate", settings.vibrate)
            .put("quiet", JSONArray(quiet)).put("snoozeUntil", JSONObject(runtime.snoozeUntil)).toString()
        if (json == told) return
        told = json
        disk.execute { Reminders(app).sync(json) }
    }

    /** Waits for everything to be on the disk. */
    fun settle() = disk.submit {}.get()

    companion object {
        private var one: Store? = null
        fun of(context: Context): Store = one ?: Store(context.applicationContext).also { one = it }

        /** For tests only: the next Store starts from what is on the disk. */
        fun forgetInstance() { one = null }

        private fun now() = Instant.now().truncatedTo(ChronoUnit.MILLIS).toString()
        private fun newId() = UUID.randomUUID().toString()
        val main = Handler(Looper.getMainLooper())
    }
}
