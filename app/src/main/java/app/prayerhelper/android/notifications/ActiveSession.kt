package app.prayerhelper.android.notifications

/** True while a guided session is on screen, so reminders stay quiet then (decision D16). */
object ActiveSession {
    @Volatile var open: Boolean = false
}
