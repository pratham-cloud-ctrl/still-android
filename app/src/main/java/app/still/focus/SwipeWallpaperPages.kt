package app.still.focus

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/** Adjacent launcher cells alternate Today / This week, even when there are more than two cells. */
data class SwipeWallpaperFrame(val first: TaskList, val next: TaskList, val progress: Float)

class SwipeWallpaperOffsets {
    private var previousOffset: Float? = null
    private var usableOffsets = false
    private var stepWasKnown = false
    var frame: SwipeWallpaperFrame? = null
        private set

    fun update(xOffset: Float, xOffsetStep: Float): Boolean {
        if (!xOffset.isFinite()) return false
        val offset = xOffset.coerceIn(0f, 1f)
        val step = xOffsetStep.takeIf { it.isFinite() && it > 0f && it <= 1f }
        val lostStep = stepWasKnown && step == null
        stepWasKnown = step != null
        if (lostStep) {
            // A launcher can disable scrolling while this engine remains bound.
            usableOffsets = false
            previousOffset = offset
            val changed = frame != null
            frame = null
            return changed
        }
        val previous = previousOffset
        if (step != null || (previous != null && kotlin.math.abs(previous - offset) > .0001f)) usableOffsets = true
        previousOffset = offset
        // One constant callback is not evidence that a launcher has more than one wallpaper page.
        if (!usableOffsets) return false
        val phase = (offset.toDouble() / (step?.toDouble() ?: 1.0)).coerceIn(0.0, 1000.0)
        // Snap framework rounding at cell boundaries so settled screens never retain a sliver of the other list.
        val nearest = kotlin.math.round(phase)
        val snapped = if (kotlin.math.abs(phase - nearest) < .0001) nearest else phase
        val cell = floor(snapped).toInt()
        val first = if (cell % 2 == 0) TaskList.DAY else TaskList.WEEK
        val updated = SwipeWallpaperFrame(first, if (first == TaskList.DAY) TaskList.WEEK else TaskList.DAY,
            (snapped - cell).toFloat().coerceIn(0f, 1f))
        if (frame == updated) return false
        frame = updated
        return true
    }
}

/** Three cached pages remain bounded on high-resolution phones and tablets. */
fun swipeWallpaperSize(width: Int, height: Int): Pair<Int, Int> {
    require(width > 0 && height > 0)
    val scale = min(1.0, min(1080.0 / width, 2400.0 / height))
    return (width * scale).roundToInt().coerceIn(1, 1080) to (height * scale).roundToInt().coerceIn(1, 2400)
}

/** Notes and wallpaper ownership/settings do not change pixels or trigger background re-rendering. */
fun swipeWallpaperSnapshot(value: AppData): AppData = AppData(
    tasks = value.tasks.map { it.copy(note = "") },
    design = value.design.copy(wallpaperLayout = WallpaperLayout.SWIPE, wallpaperList = TaskList.DAY),
    autoSync = false,
    onboarded = true,
)
