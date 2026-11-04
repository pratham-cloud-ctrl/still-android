package app.still.focus

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TaskListsTest {
    private fun mixedData() = AppData(
        tasks = listOf(
            Task(id = "daily", title = "Today — 日本語", note = "Private day note", focus = true, due = "2026-11-04"),
            Task(id = "weekly", title = "This week's project", note = "Private week note", focus = true, due = "2026-11-09", list = TaskList.WEEK),
            Task(id = "weekly-done", title = "Already finished", done = true, list = TaskList.WEEK),
        ),
        design = Design(wallpaperLayout = WallpaperLayout.DAY_WEEK, wallpaperList = TaskList.WEEK, photo = "photo-abcd.jpg"),
        onboarded = true, systemWallpaperId = 12, lockWallpaperId = 13, lastApplied = 123L, appliedSignature = "owned",
    )

    @Test fun legacyVersionOneListsAndDesignsKeepDailySingleListBehavior() {
        val json = JSONObject(DataCodec.encode(mixedData()))
        val tasks = json.getJSONArray("tasks")
        for (index in 0 until tasks.length()) tasks.getJSONObject(index).remove("list")
        json.getJSONObject("design").apply {
            remove("wallpaperLayout")
            remove("wallpaperList")
        }

        val restored = DataCodec.decode(json.toString())

        assertEquals(1, json.getInt("version"))
        assertTrue(restored.tasks.all { it.list == TaskList.DAY })
        assertEquals(mixedData().tasks.map { it.copy(list = TaskList.DAY) }, restored.tasks)
        assertEquals(WallpaperLayout.SINGLE, restored.design.wallpaperLayout)
        assertEquals(TaskList.DAY, restored.design.wallpaperList)
        assertEquals(mixedData().design.heading, restored.design.heading)
        assertEquals(12, restored.systemWallpaperId)
    }

    @Test fun bothListsAndEveryWallpaperLayoutRoundTripWithoutLosingTaskDetails() {
        for (layout in WallpaperLayout.entries) for (list in TaskList.entries) {
            val original = mixedData().let { it.copy(design = it.design.copy(wallpaperLayout = layout, wallpaperList = list)) }
            assertEquals(original, DataCodec.decode(DataCodec.encode(original)))
        }
    }

    @Test fun portableBackupsRetainMembershipAndLayoutWithoutDeviceOwnershipOrPhoto() {
        val original = mixedData()
        val restored = DataCodec.decode(DataCodec.encode(original, backup = true), backup = true)

        assertEquals(original.tasks, restored.tasks)
        assertEquals(original.design.copy(photo = ""), restored.design)
        assertEquals(0, restored.systemWallpaperId)
        assertEquals(0, restored.lockWallpaperId)
        assertEquals(0L, restored.lastApplied)
        assertEquals("", restored.appliedSignature)
    }

    @Test fun unknownListAndLayoutValuesPreserveTasksWithSafeDefaults() {
        val json = JSONObject(DataCodec.encode(mixedData()))
        json.getJSONArray("tasks").getJSONObject(1).put("list", "FUTURE_LIST")
        json.getJSONObject("design").put("wallpaperLayout", "FUTURE_LAYOUT").put("wallpaperList", "FUTURE_LIST")

        val restored = DataCodec.decode(json.toString())

        assertEquals(mixedData().tasks.size, restored.tasks.size)
        assertEquals(mixedData().tasks[1].copy(list = TaskList.DAY), restored.tasks[1])
        assertEquals(WallpaperLayout.SINGLE, restored.design.wallpaperLayout)
        assertEquals(TaskList.DAY, restored.design.wallpaperList)
    }

    @Test fun dueDateFiltersAndFocusOrderingStayWithinAnExplicitList() {
        val today = LocalDate.of(2026, 11, 4)
        val data = AppData(tasks = listOf(
            Task(id = "day-late", title = "Daily overdue", due = "2026-11-03"),
            Task(id = "week-late", title = "Weekly overdue", due = "2026-11-03", list = TaskList.WEEK),
            Task(id = "week-today", title = "Weekly due today", due = today.toString(), list = TaskList.WEEK),
            Task(id = "week-focus", title = "Weekly starred", focus = true, list = TaskList.WEEK),
            Task(id = "week-future", title = "Weekly future", due = "2026-11-09", list = TaskList.WEEK),
            Task(id = "week-done", title = "Weekly complete", done = true, list = TaskList.WEEK),
        ))
        val before = data.tasks.toList()
        val week = tasksForList(data, TaskList.WEEK)

        assertEquals(listOf("week-late", "week-today"), visibleTasks(week, TaskFilter.TODAY, today).map { it.id })
        assertEquals(listOf("week-focus", "week-late", "week-today", "week-future"), focusTasks(week, today).map { it.id })
        assertEquals(listOf("day-late"), tasksForList(data.tasks, TaskList.DAY).map { it.id })
        assertEquals(before, data.tasks)
    }

    @Test fun wallpaperSelectionHonorsMembershipCompletionAndFocusForEachList() {
        val data = mixedData()
        assertEquals(listOf("weekly"), wallpaperTasks(data).map { it.id })
        assertEquals(listOf("daily"), wallpaperTasks(data, TaskList.DAY).map { it.id })
        assertEquals(listOf("weekly", "weekly-done"), wallpaperTasks(data.copy(design = data.design.copy(showCompleted = true))).map { it.id })
        assertEquals(listOf("weekly"), wallpaperTasks(data.copy(design = data.design.copy(showCompleted = true, focusOnly = true))).map { it.id })
    }

    @Test fun anEmptyWeeklyListNeverFallsBackToDailyTasks() {
        val data = AppData(tasks = listOf(Task(title = "Daily work")), design = Design(wallpaperList = TaskList.WEEK))
        assertTrue(tasksForList(data, TaskList.WEEK).isEmpty())
        assertTrue(wallpaperTasks(data).isEmpty())
        assertEquals(TaskList.DAY, sampleTasks().first().list)
    }
}
