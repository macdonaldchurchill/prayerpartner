package foundation.prayerpartner.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZonedDateTime

/** Sets the phone's alarms and shows the reminder. Works with the app closed and after a restart. */
class Reminders(private val context: Context) {
    private val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notes = NotificationManagerCompat.from(context)

    private val plan: ReminderPlan
        get() = runCatching { ReminderPlan.parse(JSONObject(prefs.getString("plan", "{}")!!)) }.getOrDefault(ReminderPlan())

    private fun day(today: LocalDate): ReminderDay =
        (runCatching { ReminderDay.parse(JSONObject(prefs.getString("day", null)!!)) }.getOrNull() ?: ReminderDay(today)).on(today)

    // commit, not apply: a receiver's process can end the moment it returns
    private fun save(day: ReminderDay) = prefs.edit(commit = true) { putString("day", day.toJson().toString()) }

    /** The app sends its settings and what was prayed today, every time either changes. */
    fun sync(json: String) {
        val data = JSONObject(json)
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        prefs.edit(commit = true) { putString("plan", data.toString()) }
        var day = day(today)
        if (data.optString("date") == today.toString()) {
            val done = data.optJSONArray("quiet") ?: JSONArray()
            val quiet = (0 until done.length()).map { done.getString(it) }.toSet()
            day = day.copy(quiet = day.quiet + quiet)
            data.optJSONObject("snoozeUntil")?.let { o ->
                val more = o.keys().asSequence().associateWith { o.getLong(it) }.filterValues { it > System.currentTimeMillis() }
                more.filter { (slot, at) -> day.snoozeUntil[slot] != at }.keys.forEach { notes.cancel(noteId(it)) }
                day = day.copy(snoozeUntil = day.snoozeUntil + more)
            }
        }
        save(day)
        day.quiet.forEach { notes.cancel(noteId(it)) }
        schedule(now)
    }

    fun schedule(now: ZonedDateTime = ZonedDateTime.now()) {
        val plan = plan
        val day = day(now.toLocalDate())
        for (slot in ReminderPlan.SLOTS) {
            val at = ReminderClock.next(plan, day, slot, now)
            val alarm = ring(slot)
            if (at == null) alarms.cancel(alarm) else set(at.toInstant().toEpochMilli(), alarm)
        }
    }

    fun canBeExact() = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    private fun set(at: Long, alarm: PendingIntent) {
        try {
            if (canBeExact()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
                return
            }
        } catch (_: SecurityException) {
            // The permission was taken away between the check and the call.
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm)
    }

    /** Called when an alarm goes off. */
    fun rang(slot: String) {
        val now = ZonedDateTime.now()
        val day = day(now.toLocalDate())
        if (ReminderClock.isDue(plan, day, slot, now)) {
            ReminderPlan.SLOTS.filter { it != slot }.forEach { notes.cancel(noteId(it)) }
            show(slot)
            save(
                day.copy(
                    rung = day.rung + (slot to (day.rung[slot] ?: 0) + 1),
                    lastRing = day.lastRing + (slot to System.currentTimeMillis()),
                    snoozeUntil = day.snoozeUntil - slot,
                ),
            )
        }
        schedule(now)
    }

    fun snooze(slot: String) {
        val today = LocalDate.now()
        val wait = maxOf(10, plan.intervalMin) * 60_000L
        val day = day(today)
        save(day.copy(snoozeUntil = day.snoozeUntil + (slot to System.currentTimeMillis() + wait)))
        notes.cancel(noteId(slot))
        schedule()
    }

    fun notToday(slot: String) {
        val day = day(LocalDate.now())
        save(day.copy(quiet = day.quiet + slot))
        notes.cancel(noteId(slot))
        schedule()
    }

    fun afterRestart() {
        val now = ZonedDateTime.now()
        val missed = ReminderClock.missed(plan, day(now.toLocalDate()), now)
        if (missed != null) rang(missed) else schedule(now)
    }

    /** Rings once in a few seconds, so a person can close the app and hear it for themselves. */
    fun test(seconds: Int) = set(System.currentTimeMillis() + seconds * 1000L, ring(TEST))

    fun show(slot: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val real = if (slot == TEST) "morning" else slot
        val picture = BitmapFactory.decodeResource(
            context.resources,
            when (real) {
                "afternoon" -> R.drawable.remind_afternoon
                "night" -> R.drawable.remind_night
                else -> R.drawable.remind_morning
            },
        )
        val title = context.getString(
            when (slot) {
                "morning" -> R.string.time_morning
                "afternoon" -> R.string.time_afternoon
                "night" -> R.string.time_night
                else -> R.string.time_test
            },
        )
        val text = context.getString(if (slot == TEST) R.string.body_test else R.string.body)
        val open = PendingIntent.getActivity(
            context,
            noteId(slot),
            Intent(context, MainActivity::class.java)
                .setData(Uri.parse("prayer://open/$slot"))
                .putExtra(SLOT, if (slot == TEST) null else slot)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            FLAGS,
        )
        val note = NotificationCompat.Builder(context, channel())
            .setSmallIcon(R.drawable.ic_stat_cross)
            .setColor(ContextCompat.getColor(context, R.color.brand))
            .setContentTitle(title)
            .setContentText(text)
            .setLargeIcon(picture)
            .setStyle(NotificationCompat.BigPictureStyle().bigPicture(picture).bigLargeIcon(null as android.graphics.Bitmap?).setSummaryText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(open)
        if (slot != TEST) {
            note.addAction(0, context.getString(R.string.begin), open)
            note.addAction(0, context.getString(R.string.snooze), act(ReminderReceiver.SNOOZE, slot))
            note.addAction(0, context.getString(R.string.not_today), act(ReminderReceiver.NOT_TODAY, slot))
        }
        notes.notify(noteId(slot), note.build())
    }

    /** Android fixes a channel's sound and vibration when it is made, so each choice has its own channel. */
    private fun channel(): String {
        val plan = plan
        val id = "prayer-1-${if (plan.sound) "bell" else "silent"}-${if (plan.vibrate) "buzz" else "still"}"
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notificationChannels.filter { it.id.startsWith("prayer-") && it.id != id }.forEach { manager.deleteNotificationChannel(it.id) }
        manager.createNotificationChannel(
            NotificationChannel(id, context.getString(R.string.channel), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.channel_about)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(plan.vibrate)
                if (plan.vibrate) vibrationPattern = longArrayOf(0, 260, 180, 260, 180, 420)
                if (plan.sound) {
                    setSound(
                        Uri.parse("android.resource://${context.packageName}/${R.raw.prayer_bell}"),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                    )
                } else {
                    setSound(null, null)
                }
            },
        )
        return id
    }

    private fun ring(slot: String) = act(ReminderReceiver.RING, slot)

    private fun act(action: String, slot: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        noteId(slot),
        Intent(context, ReminderReceiver::class.java).setAction(action).setData(Uri.parse("prayer://$slot")).putExtra(SLOT, slot),
        FLAGS,
    )

    companion object {
        const val SLOT = "slot"
        const val TEST = "test"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        private fun noteId(slot: String) = when (slot) {
            "morning" -> 7100
            "afternoon" -> 7101
            "night" -> 7102
            else -> 7109
        }
    }
}
