package app.prayerhelper.android.applock

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The app lock (Milestone 11): when switched on, Prayer Partner asks for the phone's own screen lock
 * (PIN, pattern, password or fingerprint) when it is opened, and again if it has been away for more
 * than [GRACE_MILLIS]. It uses the phone's lock, so there is no separate code to forget, and nothing
 * is stored by the app beyond the on/off switch.
 */
object AppLock {
    const val GRACE_MILLIS = 30_000L

    enum class State { UNKNOWN, LOCKED, OPEN }

    private val _state = MutableStateFlow(State.UNKNOWN)
    val state: StateFlow<State> = _state.asStateFlow()
    private var stoppedAt = 0L
    private var everStarted = false

    /** The app went out of view. */
    fun onStopped(now: Long = System.currentTimeMillis()) {
        stoppedAt = now
    }

    /**
     * The app came into view. [enabled] is the user's switch and [deviceSecure] whether the phone has a
     * screen lock. The very first call after the process starts always counts as being away.
     */
    fun onStarted(enabled: Boolean, deviceSecure: Boolean, now: Long = System.currentTimeMillis()) {
        val cold = !everStarted
        everStarted = true
        when {
            !enabled || !deviceSecure -> _state.value = State.OPEN
            cold || (stoppedAt != 0L && now - stoppedAt > GRACE_MILLIS) -> _state.value = State.LOCKED
            // A short trip away (such as the unlock screen itself) leaves the state as it was.
        }
    }

    fun unlock() { _state.value = State.OPEN }

    internal fun resetForTest() {
        _state.value = State.UNKNOWN; stoppedAt = 0L; everStarted = false
    }

    fun isDeviceSecure(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /** The phone's own unlock screen, to be started for a result. Null if the phone has no screen lock. */
    @Suppress("DEPRECATION")
    fun unlockIntent(context: Context, title: String, description: String): Intent? =
        context.getSystemService(KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent(title, description)
}
