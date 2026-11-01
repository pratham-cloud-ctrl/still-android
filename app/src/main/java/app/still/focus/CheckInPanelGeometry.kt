package app.still.focus

import kotlin.math.roundToInt

/** Shared by the actual overlay and its preview; takes screen height after safe system insets. */
object CheckInPanelGeometry {
    const val HEIGHT_FRACTION = .30f

    fun height(availableHeightPx: Int): Int =
        (availableHeightPx.coerceAtLeast(1) * HEIGHT_FRACTION).roundToInt().coerceAtLeast(1)
}
