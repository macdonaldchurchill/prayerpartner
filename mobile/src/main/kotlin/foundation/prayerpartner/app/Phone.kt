package foundation.prayerpartner.app

/** What only the phone can do, for the screens to use. */
interface Phone {
    val voice: Voice

    val mayNotify: Boolean
    val mayBeExact: Boolean
    fun askReminders()
    fun openAppSettings()
    fun testReminder()

    /** A small feeling in the hand: "tap", "select", "success" or "rain". */
    fun touch(kind: String)

    /** Rain and one soft bell. Returns a way to stop it early. */
    fun rain(seconds: Float): () -> Unit
    fun keepAwake(on: Boolean)

    fun saveCopy()
    fun bringCopyBack()
    suspend fun shareSheep(sheep: String, percent: Int)
    fun openPage(address: String)
}
