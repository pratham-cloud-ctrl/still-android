package app.still.focus

import android.view.Gravity
import android.view.WindowManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CheckInBackdropTest {
    private fun panel() = WindowManager.LayoutParams().apply {
        width = WindowManager.LayoutParams.MATCH_PARENT
        height = 598
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        title = "Still unlock check-in"
        flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_SECURE
    }

    private fun assertGeometryAndIndependentFlagsPreserved(params: WindowManager.LayoutParams) {
        assertEquals(WindowManager.LayoutParams.MATCH_PARENT, params.width)
        assertEquals(598, params.height)
        assertEquals(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, params.gravity)
        assertEquals(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, params.type)
        assertEquals("Still unlock check-in", params.title)
        assertTrue(params.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
        assertTrue(params.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0)
        assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
    }

    @Test fun supportedBlurDarkensOnlyTheBackdropWithoutGrowingThePanel() {
        val params = panel()
        CheckInBackdrop.apply(params, density = 2f, blurEnabled = true)
        assertGeometryAndIndependentFlagsPreserved(params)
        assertTrue(params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0)
        assertEquals(.55f, params.dimAmount, .001f)
        assertEquals(150, params.blurBehindRadius)
    }

    @Test fun disablingBlurWhileOpenRemovesItsRadiusAndUsesTheDarkFallback() {
        val params = panel()
        CheckInBackdrop.apply(params, density = 2f, blurEnabled = true)
        CheckInBackdrop.apply(params, density = 2f, blurEnabled = false)
        assertGeometryAndIndependentFlagsPreserved(params)
        assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        assertEquals(0, params.blurBehindRadius)
        assertEquals(.85f, params.dimAmount, .001f)
    }

    @Test @Config(sdk = [30])
    fun preAndroidTwelveUsesDimmingWithoutCallingBlurApis() {
        val params = panel()
        CheckInBackdrop.apply(params, density = 2f, blurEnabled = true)
        assertGeometryAndIndependentFlagsPreserved(params)
        assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        assertEquals(.85f, params.dimAmount, .001f)
    }

    @Test fun radiusIsDensityAwareAndBoundedForVeryDenseDisplays() {
        val params = panel()
        CheckInBackdrop.apply(params, density = 1f, blurEnabled = true)
        assertEquals(96, params.blurBehindRadius)
        CheckInBackdrop.apply(params, density = 4f, blurEnabled = true)
        assertEquals(150, params.blurBehindRadius)
        CheckInBackdrop.apply(params, density = Float.NaN, blurEnabled = true)
        assertEquals(96, params.blurBehindRadius)
    }
}
