package app.still.focus

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runners.model.Statement

/**
 * Emulator-only integration tests. Fixtures replace the emulator's private Still list.
 * The outer rule rejects physical devices before the Activity or fixture can run.
 * Run with explicit adb -s emulator-...; do not select a connected personal phone.
 * This class covers the in-app preview only; runtime unlock tests own no Compose rule.
 */
class CheckInDeviceTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    private val emulatorOnly = TestRule { base, _ -> object : Statement() {
        override fun evaluate() {
            assumeTrue("Check-in fixture tests must never run on a personal physical phone",
                Build.HARDWARE in setOf("ranchu", "goldfish"))
            val context = ApplicationProvider.getApplicationContext<Context>()
            val keyguard = context.getSystemService(KeyguardManager::class.java)
            assumeFalse("Unlock this isolated emulator before fixture tests; credentials are never automated", keyguard.isDeviceSecure)
            shell("input keyevent 224")
            shell("input keyevent 82")
            shell("wm dismiss-keyguard")
            eventually { !keyguard.isKeyguardLocked && !keyguard.isDeviceLocked }
            base.evaluate()
        }
    } }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(emulatorOnly).around(ui)

    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()
    private val controller get() = CheckInController.get(app)
    private val repo get() = app.repository
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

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
        ui.waitForIdle()
    }

    @After fun stopTestMonitoring() {
        instrumentation.runOnMainSync { controller.stop() }
        // Leave the emulator awake; the foreground rule can then close the test Activity cleanly.
        shell("input keyevent 224")
        shell("wm dismiss-keyguard")
    }

    @Test fun inAppPreviewDoesNotEnableTheBackgroundListener() {
        ui.onNodeWithTag("tab-2").performClick()
        ui.onNodeWithTag("focus-settings").performScrollToNode(hasTestTag("preview-check-in"))
        ui.onNodeWithTag("preview-check-in").performClick()
        ui.onNodeWithTag("check-in-preview").assertIsDisplayed()
        nativeClick("Continue to phone")
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("check-in-preview").fetchSemanticsNodes().isEmpty() }
        assertFalse(controller.options.value.enabled)
        assertFalse(controller.status.value.running)
        assertFalse(controller.status.value.overlayVisible)
    }

    private fun nativeClick(label: String) {
        var target: AccessibilityNodeInfo? = null
        eventually {
            val root = instrumentation.uiAutomation.rootInActiveWindow
            target = root?.findAccessibilityNodeInfosByText(label)?.firstOrNull { it.text?.toString() == label && it.isVisibleToUser }
            target != null
        }
        assertTrue("Native check-in action was not clickable: $label",
            target!!.performAction(AccessibilityNodeInfo.ACTION_CLICK))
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
}
