package app.prayerhelper.android

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.prayerhelper.android.applock.AppLock
import app.prayerhelper.android.core.domain.SessionStage
import app.prayerhelper.android.dnd.DoNotDisturb
import app.prayerhelper.android.ui.session.shouldPlayAmbient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Milestone 11: the app lock rules, Do Not Disturb during a session, and when the ambient sound plays. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PrivacyFeaturesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun reset() = AppLock.resetForTest()

    // ---- App lock ----

    @Test fun the_app_is_open_when_the_lock_is_off_or_the_phone_has_no_screen_lock() {
        AppLock.onStarted(enabled = false, deviceSecure = true)
        assertEquals(AppLock.State.OPEN, AppLock.state.value)
        AppLock.resetForTest()
        AppLock.onStarted(enabled = true, deviceSecure = false)
        assertEquals(AppLock.State.OPEN, AppLock.state.value) // a lock that cannot be answered is never applied
    }

    @Test fun a_cold_start_is_always_locked_when_the_lock_is_on() {
        AppLock.onStarted(enabled = true, deviceSecure = true)
        assertEquals(AppLock.State.LOCKED, AppLock.state.value)
        AppLock.unlock()
        assertEquals(AppLock.State.OPEN, AppLock.state.value)
    }

    @Test fun a_short_trip_away_stays_open_but_a_long_one_locks_again() {
        AppLock.onStarted(true, true, now = 1_000)
        AppLock.unlock()
        AppLock.onStopped(now = 2_000)
        AppLock.onStarted(true, true, now = 2_000 + AppLock.GRACE_MILLIS - 1)
        assertEquals(AppLock.State.OPEN, AppLock.state.value)
        AppLock.onStopped(now = 100_000)
        AppLock.onStarted(true, true, now = 100_000 + AppLock.GRACE_MILLIS + 1)
        assertEquals(AppLock.State.LOCKED, AppLock.state.value)
    }

    @Test fun switching_the_lock_off_opens_the_app_at_once() {
        AppLock.onStarted(true, true)
        AppLock.onStarted(enabled = false, deviceSecure = true)
        assertEquals(AppLock.State.OPEN, AppLock.state.value)
    }

    // ---- Do Not Disturb ----

    private val manager get() = context.getSystemService(NotificationManager::class.java)

    @Test fun do_not_disturb_is_never_touched_without_the_users_permission() {
        shadowOf(manager).setNotificationPolicyAccessGranted(false)
        val dnd = DoNotDisturb(context)
        assertFalse(dnd.hasAccess())
        assertFalse(dnd.enter())
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
    }

    @Test fun do_not_disturb_is_turned_on_for_a_session_and_put_back_afterwards() {
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        val dnd = DoNotDisturb(context)
        assertTrue(dnd.enter())
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, manager.currentInterruptionFilter)
        dnd.restore()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
    }

    @Test fun do_not_disturb_the_user_already_chose_is_left_alone() {
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        val dnd = DoNotDisturb(context)
        assertFalse(dnd.enter())
        dnd.restore() // we did not turn it on, so we do not turn it off
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, manager.currentInterruptionFilter)
    }

    @Test fun a_restart_in_the_middle_of_a_session_puts_do_not_disturb_back() {
        shadowOf(manager).setNotificationPolicyAccessGranted(true)
        DoNotDisturb(context).enter() // the app was closed here, so restore() never ran
        DoNotDisturb(context).restore() // what the next start does
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, manager.currentInterruptionFilter)
    }

    // ---- Ambient sound ----

    @Test fun ambient_sound_plays_only_when_on_in_the_quiet_stages_with_the_screen_showing() {
        val quiet = listOf(SessionStage.STILLNESS, SessionStage.PERSONAL_PRAYER)
        SessionStage.entries.forEach { stage ->
            assertEquals(stage in quiet, shouldPlayAmbient(enabled = true, stage = stage, onScreen = true))
            assertFalse(shouldPlayAmbient(enabled = false, stage = stage, onScreen = true))
            assertFalse(shouldPlayAmbient(enabled = true, stage = stage, onScreen = false))
        }
        assertFalse(shouldPlayAmbient(true, null, true)) // after the session
    }
}
