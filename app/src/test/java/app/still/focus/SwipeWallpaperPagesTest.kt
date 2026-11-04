package app.still.focus

import org.junit.Assert.*
import org.junit.Test

class SwipeWallpaperPagesTest {
    @Test fun noPageEvidenceKeepsTheCombinedFallback() {
        val offsets = SwipeWallpaperOffsets()
        assertFalse(offsets.update(.5f, 0f))
        assertFalse(offsets.update(.5f, -1f))
        assertNull(offsets.frame)
        assertFalse(offsets.update(Float.NaN, .5f))
        assertFalse(offsets.update(Float.POSITIVE_INFINITY, 1f))
        assertNull(offsets.frame)
    }

    @Test fun eachAdjacentLauncherCellAlternatesListsInsteadOfSpanningTheWholeLauncher() {
        val offsets = SwipeWallpaperOffsets()
        offsets.update(0f, .25f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, 0f), offsets.frame)
        offsets.update(.125f, .25f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, .5f), offsets.frame)
        offsets.update(.25f, .25f)
        assertEquals(SwipeWallpaperFrame(TaskList.WEEK, TaskList.DAY, 0f), offsets.frame)
        offsets.update(.5f, .25f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, 0f), offsets.frame)
        offsets.update(.875f, .25f)
        assertEquals(SwipeWallpaperFrame(TaskList.WEEK, TaskList.DAY, .5f), offsets.frame)
        offsets.update(1f, .25f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, 0f), offsets.frame)
    }

    @Test fun missingStepCanUseObservedMotionButDisabledScrollingReturnsToBothLists() {
        val offsets = SwipeWallpaperOffsets()
        offsets.update(0f, 0f)
        offsets.update(.4f, 0f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, .4f), offsets.frame)
        offsets.update(.5f, .5f)
        assertEquals(TaskList.WEEK, offsets.frame?.first)
        assertTrue(offsets.update(.5f, 0f))
        assertNull(offsets.frame)
        assertFalse(offsets.update(.5f, 0f))
        assertNull(offsets.frame)
    }

    @Test fun outOfRangeAndRoundingInputsCannotLeaveSliversAtSettledCells() {
        val offsets = SwipeWallpaperOffsets()
        offsets.update(-1f, 1f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, 0f), offsets.frame)
        offsets.update(2f, 1f)
        assertEquals(SwipeWallpaperFrame(TaskList.WEEK, TaskList.DAY, 0f), offsets.frame)
        offsets.update(.6666666f, .33333334f)
        assertEquals(SwipeWallpaperFrame(TaskList.DAY, TaskList.WEEK, 0f), offsets.frame)
        assertFalse(offsets.update(.6666666f, .33333334f))
        offsets.update(1f, Float.MIN_VALUE)
        assertEquals(0f, offsets.frame!!.progress, 0f)
    }

    @Test fun cachedPageDimensionsPreserveAspectRatioWithinTheMemoryBound() {
        assertEquals(720 to 1600, swipeWallpaperSize(720, 1600))
        assertEquals(1080 to 2400, swipeWallpaperSize(2160, 4800))
        assertEquals(1080 to 608, swipeWallpaperSize(3840, 2160))
        assertEquals(1 to 1, swipeWallpaperSize(1, 1))
        assertThrows(IllegalArgumentException::class.java) { swipeWallpaperSize(0, 1600) }
    }

    @Test fun privateNotesAndStaticOwnershipChangesDoNotInvalidateLivePages() {
        val original = AppData(tasks = listOf(Task(id = "day", title = "Today", note = "Private")))
        val unrelated = original.copy(tasks = original.tasks.map { it.copy(note = "Changed private note") },
            autoSync = false, destination = Destination.HOME, lastApplied = 123L, systemWallpaperId = 7)
        assertEquals(swipeWallpaperSnapshot(original), swipeWallpaperSnapshot(unrelated))
        val moved = original.copy(tasks = original.tasks.map { it.copy(list = TaskList.WEEK) })
        assertNotEquals(swipeWallpaperSnapshot(original), swipeWallpaperSnapshot(moved))
        val completed = original.copy(tasks = original.tasks.map { it.copy(done = true) })
        assertNotEquals(swipeWallpaperSnapshot(original), swipeWallpaperSnapshot(completed))
    }
}
