package app.still.focus

import android.os.Build
import android.view.WindowManager
import kotlin.math.roundToInt

/** Cross-window effects leave the native task panel itself sharp and its geometry unchanged. */
object CheckInBackdrop {
    const val BLUR_RADIUS_DP = 96f
    const val MAX_BLUR_RADIUS_PX = 150
    const val DIM_WITH_BLUR = .55f
    const val DIM_WITHOUT_BLUR = .85f

    fun apply(params: WindowManager.LayoutParams, density: Float, blurEnabled: Boolean) {
        val canBlur = Build.VERSION.SDK_INT >= 31 && blurEnabled
        params.flags = (params.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND) and
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL.inv()
        params.dimAmount = if (canBlur) DIM_WITH_BLUR else DIM_WITHOUT_BLUR
        if (Build.VERSION.SDK_INT >= 31) {
            val safeDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
            params.blurBehindRadius = if (canBlur)
                (BLUR_RADIUS_DP * safeDensity).roundToInt().coerceIn(1, MAX_BLUR_RADIUS_PX) else 0
        }
        params.flags = if (canBlur) params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            else params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
    }
}
