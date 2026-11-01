package app.still.focus

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.graphics.Rect
import android.view.WindowManager
import android.provider.Settings
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runners.model.Statement

/**
 * Destructive public fixtures run only on an isolated emulator. No Compose or Activity rule owns
 * the foreground while the real overlay is tested. Setup starts the listener from a real foreground
 * Activity through its controller; all card interactions then use Android's actual overlay window.
 * Overlay and notification consent must be pregranted by the explicit emulator harness.
 */
class CheckInRuntimeDeviceTest {
    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()
    private val controller get() = CheckInController.get(app)
    private val repo get() = app.repository
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @get:Rule val emulatorOnly = TestRule { base, _ -> object : Statement() {
        override fun evaluate() {
            assumeTrue("Runtime fixtures must never run on a personal physical phone",
                Build.HARDWARE in setOf("ranchu", "goldfish"))
            val context = ApplicationProvider.getApplicationContext<Context>()
            val keyguard = context.getSystemService(KeyguardManager::class.java)
            assumeFalse("This automation only dismisses a swipe keyguard, never credentials", keyguard.isDeviceSecure)
            shell("input keyevent 224")
            shell("input keyevent 82")
            shell("wm dismiss-keyguard")
            eventually { !keyguard.isKeyguardLocked && !keyguard.isDeviceLocked }
            base.evaluate()
        }
    } }

    @Before fun preparePublicFixture() {
        eventually { repo.data.value != null }
        instrumentation.runOnMainSync { controller.stop(); controller.setIntervalMinutes(0) }
        val fixture = listOf(
            Task(title = "QA primary task", focus = true, note = "Private QA note stays off the card"),
            Task(title = "QA supporting task"),
            Task(title = "QA third task"),
        )
        repo.change { AppData(tasks = fixture, onboarded = true, autoSync = false) }
        eventually { repo.data.value?.tasks == fixture && !controller.status.value.running }
    }

    @After fun stopTestMonitoring() {
        instrumentation.runOnMainSync { controller.stop() }
        shell("input keyevent 224")
        shell("input keyevent 82")
        shell("wm dismiss-keyguard")
    }

    @Test fun actualUnlockShowsInteractiveCardAndHonorsSnoozeCooldownAndOff() {
        assumeTrue("Grant overlay access on the emulator before this scenario", Settings.canDrawOverlays(app))
        if (Build.VERSION.SDK_INT >= 33) assumeTrue("Grant emulator notification permission before this scenario",
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

        shell("am start -W -n app.still.focus/.MainActivity -a app.still.focus.CHECK_IN")
        eventually { controller.mainForeground }
        instrumentation.runOnMainSync { assertTrue(controller.start()) }
        eventually { controller.status.value.running }
        assertTrue(controller.options.value.enabled)
        // No ActivityScenario or Compose rule owns the app during background/overlay transitions.
        shell("input keyevent 3")
        eventually { !controller.mainForeground }

        unlockCycle()
        eventually { controller.status.value.overlayVisible }
        assertCompactBottomWindow()
        shell("input keyevent 4")
        eventually { !controller.status.value.overlayVisible }

        unlockCycle()
        eventually { controller.status.value.overlayVisible }
        nativeClick("Continue to phone")
        eventually { !controller.status.value.overlayVisible }

        unlockCycle()
        eventually { controller.status.value.overlayVisible }
        nativeClick("QA primary task")
        eventually { repo.data.value!!.tasks.first().done }
        nativeClick("Snooze 15 min")
        eventually { !controller.status.value.overlayVisible && controller.options.value.snoozedUntil > System.currentTimeMillis() }
        unlockCycle()
        staysHidden()

        instrumentation.runOnMainSync { controller.resume(); controller.setIntervalMinutes(15) }
        eventually { controller.options.value.intervalMinutes == 15 && controller.options.value.snoozedUntil == 0L }
        unlockCycle()
        staysHidden()

        instrumentation.runOnMainSync { controller.setIntervalMinutes(0) }
        unlockCycle()
        eventually { controller.status.value.overlayVisible }
        nativeClick("Turn off")
        eventually { !controller.status.value.running }
        assertFalse(controller.options.value.enabled)
        assertFalse(controller.status.value.overlayVisible)
    }

    @Test fun reopeningStillRecoversEnabledListenerButTurnOffStaysOff() {
        assumeTrue("Grant overlay access on the emulator before this scenario", Settings.canDrawOverlays(app))
        shell("am start -W -n app.still.focus/.MainActivity -a app.still.focus.CHECK_IN")
        eventually { controller.mainForeground }
        instrumentation.runOnMainSync { assertTrue(controller.start()) }
        eventually { controller.status.value.running }
        // Model an ordinary listener stop without changing the saved opt-in.
        instrumentation.runOnMainSync { app.stopService(android.content.Intent(app, CheckInService::class.java)) }
        eventually { !controller.status.value.running }
        assertTrue(controller.options.value.enabled)
        shell("input keyevent 3")
        eventually { !controller.mainForeground }
        shell("am start -W -n app.still.focus/.MainActivity -a app.still.focus.CHECK_IN")
        eventually { controller.status.value.running }
        instrumentation.runOnMainSync { controller.stop() }
        eventually { !controller.status.value.running }
        shell("input keyevent 3")
        shell("am start -W -n app.still.focus/.MainActivity -a app.still.focus.CHECK_IN")
        eventually { controller.mainForeground }
        staysHidden()
        assertFalse(controller.status.value.running)
        assertFalse(controller.options.value.enabled)
    }

    @androidx.test.filters.SdkSuppress(minSdkVersion = 31)
    @Test fun actualOverlayRespondsToBlurAvailabilityAndRemovesBackdropWhenDismissed() {
        assumeTrue("Native cross-window blur availability starts at Android 12", Build.VERSION.SDK_INT >= 31)
        assumeTrue("Grant overlay access on the emulator before this scenario", Settings.canDrawOverlays(app))
        if (Build.VERSION.SDK_INT >= 33) assumeTrue("Grant emulator notification permission before this scenario",
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        val original = shellOutput("settings get global disable_window_blurs").trim()
        check(original in setOf("null", "0", "1")) { "Unexpected emulator blur override" }
        val windows = app.getSystemService(WindowManager::class.java)
        try {
            shell("settings put global disable_window_blurs 1")
            assertEquals("Emulator blur-disable override was not applied", "1",
                shellOutput("settings get global disable_window_blurs").trim())
            eventually { !windows.isCrossWindowBlurEnabled }
            shell("am start -W -n app.still.focus/.MainActivity -a app.still.focus.CHECK_IN")
            eventually { controller.mainForeground }
            instrumentation.runOnMainSync { assertTrue(controller.start()) }
            eventually { controller.status.value.running }
            shell("input keyevent 3")
            eventually { !controller.mainForeground }
            unlockCycle()
            eventually { controller.status.value.overlayVisible }
            // Window dumps can omit numeric dim values on some API/OEM versions. Policy tests
            // assert exact dim amounts; this scenario verifies live compositor flags and cleanup.
            eventually {
                val section = checkInWindowSection()
                section.contains("DIM_BEHIND") && !section.contains("BLUR_BEHIND")
            }

            shell("settings put global disable_window_blurs 0")
            assertEquals("Emulator blur-disable override was not cleared", "0",
                shellOutput("settings get global disable_window_blurs").trim())
            SystemClock.sleep(500)
            val blurAvailable = windows.isCrossWindowBlurEnabled
            // Hardware may keep blur unavailable even after the developer override is cleared.
            // Both outcomes still require a live listener response without recreating the card.
            eventually {
                val section = checkInWindowSection()
                if (blurAvailable) section.contains("DIM_BEHIND") && section.contains("BLUR_BEHIND") &&
                    (Regex("blurBehindRadius=(\\d+)").find(section)?.groupValues?.get(1)?.toIntOrNull() ?: 0) > 0
                else section.contains("DIM_BEHIND") && !section.contains("BLUR_BEHIND")
            }
            nativeClick("Continue to phone")
            eventually { !controller.status.value.overlayVisible && checkInWindowSection().isEmpty() }
            assertTrue("Dismissing one panel must retain the enabled listener", controller.status.value.running)
        } finally {
            if (original == "null") shell("settings delete global disable_window_blurs")
            else shell("settings put global disable_window_blurs $original")
        }
    }

    private fun checkInWindowSection(): String =
        Regex("(?ms)^  Window #\\d+ Window\\{[^\\r\\n]*Still unlock check-in.*?(?=^  Window #|\\z)")
            .find(shellOutput("dumpsys window windows"))?.value.orEmpty()

    private fun assertCompactBottomWindow() {
        // The app-context metrics can differ from the overlay's fitted system-bar area.
        // Wait for nonzero fitted frames; addView can precede the first completed layout.
        var section = ""
        var parent = Rect()
        var frame = Rect()
        try {
            eventually {
                section = checkInWindowSection()
                val frames = Regex("Frames: parent=\\[(-?\\d+),(-?\\d+)\\]\\[(-?\\d+),(-?\\d+)\\].*?frame=\\[(-?\\d+),(-?\\d+)\\]\\[(-?\\d+),(-?\\d+)\\]")
                    .find(section)?.groupValues?.drop(1)?.map(String::toInt)
                if (frames == null) false else {
                    parent = Rect(frames[0], frames[1], frames[2], frames[3])
                    frame = Rect(frames[4], frames[5], frames[6], frames[7])
                    parent.height() > 0 && frame.height() > 0 && frame.width() > 0 &&
                        kotlin.math.abs(CheckInPanelGeometry.height(parent.height()) - frame.height()) <= 2 &&
                        parent.bottom == frame.bottom
                }
            }
        } catch (failure: AssertionError) {
            throw AssertionError("No stable bottom 40% window: frame=$frame parent=$parent", failure)
        }
        val bounds = Rect()
        eventually {
            instrumentation.uiAutomation.rootInActiveWindow?.getBoundsInScreen(bounds)
            bounds.height() > 0 && bounds.height() == frame.height()
        }
        assertTrue("The background must be dimmed", section.contains("DIM_BEHIND"))
        assertFalse("Taps must not pass through to obscured apps", section.contains("NOT_TOUCH_MODAL"))
        if (Build.VERSION.SDK_INT >= 31 && app.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled) {
            assertTrue("Supported native blur must be enabled behind the panel", section.contains("BLUR_BEHIND"))
        }
        assertTrue("Fitted window must be nonzero: frame=$frame parent=$parent", parent.height() > 0 && frame.height() > 0 && frame.width() > 0)
        assertTrue("Popup must occupy 40% of usable height: $frame / $parent",
            kotlin.math.abs(CheckInPanelGeometry.height(parent.height()) - frame.height()) <= 2)
        assertEquals("Popup must sit immediately above navigation: frame=$frame parent=$parent", parent.bottom, frame.bottom)
        assertTrue("Upper screen must remain uncovered: frame=$frame parent=$parent", frame.top > parent.top + parent.height() * .5)
        assertEquals("Accessibility root must match the real panel height: root=$bounds frame=$frame parent=$parent", frame.height(), bounds.height())
    }

    private fun unlockCycle() {
        val power = app.getSystemService(PowerManager::class.java)
        val keyguard = app.getSystemService(KeyguardManager::class.java)
        shell("input keyevent 223")
        eventually { !power.isInteractive }
        eventually { keyguard.isKeyguardLocked }
        shell("input keyevent 224")
        eventually { power.isInteractive }
        eventually {
            if (keyguard.isKeyguardLocked) {
                shell("input keyevent 82")
                shell("wm dismiss-keyguard")
            }
            !keyguard.isKeyguardLocked && !keyguard.isDeviceLocked
        }
        // Only Android emits USER_PRESENT as this real swipe-keyguard wake/unlock completes.
    }

    private fun nativeClick(label: String, scrollToFind: Boolean = false) {
        eventually(timeoutMillis = if (scrollToFind) 30_000L else 15_000L) {
            val root = instrumentation.uiAutomation.rootInActiveWindow
            val text = root?.findAccessibilityNodeInfosByText(label)
                ?.firstOrNull { it.text?.toString() == label && it.isVisibleToUser }
            var target = text
            while (target != null && !target.isClickable) target = target.parent
            if (target != null) {
                assertTrue("Native check-in action was not clickable: $label",
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                true
            } else {
                if (scrollToFind && root != null) {
                    scrollable(root)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                    SystemClock.sleep(150)
                }
                false
            }
        }
    }

    private fun scrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isVisibleToUser && node.isScrollable) return node
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            scrollable(child)?.let { return it }
        }
        return null
    }

    private fun staysHidden() {
        val end = SystemClock.uptimeMillis() + 2_000L
        while (SystemClock.uptimeMillis() < end) {
            assertFalse("An ineligible unlock displayed a check-in", controller.status.value.overlayVisible)
            SystemClock.sleep(50)
        }
    }

    private fun eventually(timeoutMillis: Long = 15_000L, condition: () -> Boolean) {
        val end = SystemClock.uptimeMillis() + timeoutMillis
        while (!condition()) {
            if (SystemClock.uptimeMillis() >= end) fail("Timed out. Check-in status: ${controller.status.value}")
            SystemClock.sleep(50)
        }
    }

    private fun shell(command: String) {
        instrumentation.uiAutomation.executeShellCommand(command).use { descriptor ->
            android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { stream ->
                val buffer = ByteArray(1024)
                while (stream.read(buffer) != -1) { /* Drain until the device command completes. */ }
            }
        }
    }

    private fun shellOutput(command: String): String =
        instrumentation.uiAutomation.executeShellCommand(command).use { descriptor ->
            android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
        }
}
