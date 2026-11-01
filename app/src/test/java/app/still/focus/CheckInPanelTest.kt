package app.still.focus

import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ScrollView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xhdpi")
class CheckInPanelTest {
    @Test fun panelUsesThirtyPercentOfUsableHeightWithoutGrowingToFullScreen() {
        for (available in listOf(240, 360, 761, 1490, 2400, 5000)) {
            val height = CheckInPanelGeometry.height(available)
            assertTrue("Panel is not approximately 30% for $available", kotlin.math.abs(height - available * .30) <= .5)
            assertTrue(height < available)
        }
        assertEquals(1, CheckInPanelGeometry.height(0))
        assertEquals(1, CheckInPanelGeometry.height(-1))
    }

    @Test fun normalPortraitKeepsContinueAndStopVisibleBelowTheTaskScroll() {
        val panel = panel(fontScale = 1f)
        measure(panel, widthDp = 360, availableHeightDp = 760)
        val scroll = descendants(panel).filterIsInstance<ScrollView>().single()
        for (label in listOf("Continue to phone", "Snooze 15 min", "Turn off")) {
            val button = button(panel, label)
            assertFalse("Normal portrait should keep $label fixed", isDescendantOf(button, scroll))
            assertFullyInsidePanel(panel, button)
        }
    }

    @Test fun enlargedTextRetainsReachableExitControlsInTheThirtyPercentPanel() {
        var continued = false
        val panel = panel(fontScale = 2f, onContinue = { continued = true })
        measure(panel, widthDp = 360, availableHeightDp = 760)
        for (label in listOf("Continue to phone", "Snooze 15 min", "Turn off")) {
            val button = button(panel, label)
            scrollIntoView(panel, button)
            assertFullyInsidePanel(panel, button)
        }
        button(panel, "Continue to phone").performClick()
        assertTrue(continued)
    }

    @Test fun shortLandscapeScrollsToStopAndRestoresFixedActionsWhenPortraitReturns() {
        var stopped = false
        val panel = panel(fontScale = 1f, onDisable = { stopped = true })
        measure(panel, widthDp = 760, availableHeightDp = 360)
        val scroll = descendants(panel).filterIsInstance<ScrollView>().single()
        for (label in listOf("Continue to phone", "Snooze 15 min", "Turn off")) {
            val button = button(panel, label)
            assertTrue("Short panels must scroll instead of clipping $label", isDescendantOf(button, scroll))
            scrollIntoView(panel, button)
            assertFullyInsidePanel(panel, button)
        }
        button(panel, "Turn off").performClick()
        assertTrue(stopped)
        measure(panel, widthDp = 360, availableHeightDp = 760)
        assertFalse(isDescendantOf(button(panel, "Continue to phone"), scroll))
        assertFullyInsidePanel(panel, button(panel, "Continue to phone"))
        assertFullyInsidePanel(panel, button(panel, "Turn off"))
    }

    private fun panel(fontScale: Float, onContinue: () -> Unit = {}, onDisable: () -> Unit = {}): CheckInCardView {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val configuration = Configuration(app.resources.configuration).apply { this.fontScale = fontScale }
        val themed = ContextThemeWrapper(app.createConfigurationContext(configuration), R.style.Theme_Still)
        return CheckInCardView(themed, onComplete = {}, onContinue = onContinue, onSnooze = {}, onDisable = onDisable).apply {
            update(AppData(tasks = listOf(
                Task(title = "Finish the priority with a title long enough to wrap", focus = true),
                Task(title = "A supporting priority"),
                Task(title = "Another supporting priority"),
            ), onboarded = true))
        }
    }

    private fun measure(panel: CheckInCardView, widthDp: Int, availableHeightDp: Int) {
        val density = panel.resources.displayMetrics.density
        val width = (widthDp * density).toInt()
        val height = CheckInPanelGeometry.height((availableHeightDp * density).toInt())
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        panel.layout(0, 0, width, height)
        assertEquals(height, panel.height)
    }

    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(descendants(view.getChildAt(index)))
    }

    private fun button(panel: CheckInCardView, label: String) =
        descendants(panel).filterIsInstance<Button>().single { it.text.toString() == label }

    private fun isDescendantOf(view: View, ancestor: ViewGroup): Boolean {
        var parent = view.parent
        while (parent is View) {
            if (parent === ancestor) return true
            parent = parent.parent
        }
        return false
    }

    private fun scrollIntoView(panel: CheckInCardView, button: Button) {
        val scroll = descendants(panel).filterIsInstance<ScrollView>().single()
        if (!isDescendantOf(button, scroll)) return
        val body = scroll.getChildAt(0) as ViewGroup
        val rect = Rect(0, 0, button.width, button.height)
        body.offsetDescendantRectToMyCoords(button, rect)
        scroll.scrollTo(0, rect.top.coerceIn(0, (body.height - scroll.height).coerceAtLeast(0)))
    }

    private fun assertFullyInsidePanel(panel: CheckInCardView, button: Button) {
        val rect = Rect(0, 0, button.width, button.height)
        panel.offsetDescendantRectToMyCoords(button, rect)
        assertTrue("${button.text} has no touch area", rect.width() > 0 && rect.height() > 0)
        assertTrue("${button.text} is clipped above: $rect", rect.top >= panel.paddingTop)
        assertTrue("${button.text} is clipped below: $rect in ${panel.height}px", rect.bottom <= panel.height - panel.paddingBottom)
        assertTrue("${button.text} is clipped horizontally: $rect", rect.left >= panel.paddingLeft && rect.right <= panel.width - panel.paddingRight)
    }
}
