package app.still.focus

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

/** Recovery keeps the user's opt-in and snooze, without enabling a previously disabled feature. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CheckInRecoveryTest {
    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()
    private val prefs get() = app.getSharedPreferences("still_checkins", Context.MODE_PRIVATE)

    @Before fun freshLocalConsent() {
        prefs.edit().clear().commit()
        ShadowSettings.setCanDrawOverlays(true)
        while (shadowOf(app).nextStartedService != null) { /* Drain only this hermetic application. */ }
    }

    private fun controller(enabled: Boolean = false, snoozedUntil: Long = 0L): CheckInController {
        prefs.edit().putBoolean("enabled", enabled).putInt("interval_minutes", 30)
            .putLong("snoozed_until", snoozedUntil).commit()
        // A fresh instance models process recreation without changing the production singleton.
        return CheckInController::class.java.getDeclaredConstructor(Context::class.java)
            .apply { isAccessible = true }.newInstance(app)
    }

    private fun assertStartRequested() {
        val intent = shadowOf(app).nextStartedService
        assertNotNull("Previously enabled check-ins need a new listener request", intent)
        assertEquals(CheckInService.ACTION_START, intent!!.action)
        assertEquals(CheckInService::class.java.name, intent.component?.className)
        assertNull("A recovery request must not open a settings Activity", shadowOf(app).nextStartedActivity)
    }

    @Test fun openingStillDoesNotEnableCheckInsThatWereOff() {
        val controller = controller()
        controller.setMainForeground(true)
        assertFalse(controller.restoreIfEnabled())
        assertFalse(controller.options.value.enabled)
        assertFalse(controller.status.value.running)
        assertNull(shadowOf(app).nextStartedService)
    }

    @Test fun recoveryWaitsForAVisibleForegroundActivity() {
        val controller = controller(enabled = true)
        assertFalse(controller.restoreIfEnabled())
        assertNull(shadowOf(app).nextStartedService)
        controller.setMainForeground(true)
        assertTrue(controller.restoreIfEnabled())
        assertStartRequested()
    }

    @Test fun restoringAStoppedListenerPreservesCooldownAndActiveSnooze() {
        val until = System.currentTimeMillis() + 15 * 60_000L
        val controller = controller(enabled = true, snoozedUntil = until)
        controller.setMainForeground(true)
        assertTrue(controller.restoreIfEnabled())
        assertStartRequested()
        assertTrue(controller.options.value.enabled)
        assertEquals(30, controller.options.value.intervalMinutes)
        assertEquals(until, controller.options.value.snoozedUntil)
        assertEquals(until, prefs.getLong("snoozed_until", 0L))
        assertFalse("Don't enqueue a second start while the first is pending", controller.restoreIfEnabled())
        assertNull(shadowOf(app).nextStartedService)
        controller.markRunning()
        assertFalse(controller.restoreIfEnabled())
        assertNull(shadowOf(app).nextStartedService)
    }

    @Test fun explicitEnableClearsSnoozeButRecoveryDoesNot() {
        val controller = controller(enabled = true, snoozedUntil = System.currentTimeMillis() + 900_000L)
        controller.setMainForeground(true)
        assertTrue(controller.start())
        assertStartRequested()
        assertEquals(0L, controller.options.value.snoozedUntil)
        assertTrue(controller.options.value.enabled)
    }

    @Test fun revokedOverlayConsentDisablesRecoveryWithoutStartingAnything() {
        val controller = controller(enabled = true)
        ShadowSettings.setCanDrawOverlays(false)
        controller.setMainForeground(true)
        assertFalse(controller.restoreIfEnabled())
        assertFalse(controller.options.value.enabled)
        assertFalse(controller.status.value.running)
        assertFalse(controller.status.value.overlayVisible)
        assertNotNull(controller.status.value.lastError)
        assertNull(shadowOf(app).nextStartedService)
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test fun explicitTurnOffStaysOffOnTheNextForegroundVisit() {
        val controller = controller(enabled = true)
        controller.setMainForeground(true)
        assertTrue(controller.restoreIfEnabled())
        assertStartRequested()
        controller.stop()
        controller.setMainForeground(false)
        controller.setMainForeground(true)
        assertFalse(controller.restoreIfEnabled())
        assertFalse(controller.options.value.enabled)
        assertNull(shadowOf(app).nextStartedService)
    }
}
