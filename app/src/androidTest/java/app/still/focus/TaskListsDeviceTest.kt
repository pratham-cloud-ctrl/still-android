package app.still.focus

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runners.model.Statement
import java.io.File

/** Public fixtures replace only an isolated emulator's private Still data. */
class TaskListsDeviceTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    private val emulatorOnly = TestRule { base, _ -> object : Statement() {
        override fun evaluate() {
            assumeTrue("Task-list fixtures must never replace a personal phone's data",
                Build.HARDWARE in setOf("ranchu", "goldfish"))
            base.evaluate()
        }
    } }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(emulatorOnly).around(ui)
    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()
    private val repo get() = app.repository

    @Before fun freshLists() {
        ui.waitUntil(15_000) { repo.data.value != null }
        ui.runOnIdle { CheckInController.get(app).stop() }
        repo.change { AppData(onboarded = true, autoSync = false) }
        ui.waitUntil(10_000) {
            repo.data.value?.let { it.onboarded && it.tasks.isEmpty() && it.design == Design() && !it.autoSync } == true
        }
        ui.onNodeWithTag("tab-0").performClick()
        choosePlan(TaskList.DAY)
    }

    @Test fun weeklyCreationStaysSeparateAndMovingToTodayPreservesTheTask() {
        val daily = Task(id = "daily-fixture", title = "A public Today priority")
        repo.change { it.copy(tasks = listOf(daily)) }
        ui.waitUntil(10_000) { repo.data.value?.tasks == listOf(daily) }

        choosePlan(TaskList.WEEK)
        ui.onNodeWithText(daily.title).assertDoesNotExist()
        ui.onNodeWithTag("add-task").performClick()
        ui.onNodeWithTag("task-list-choice-week").performScrollTo().assertIsSelected()
        ui.onNodeWithTag("task-title").performScrollTo().performTextInput("A public weekly project")
        ui.onNodeWithTag("save-task").performScrollTo().performClick()
        editorClosed()
        ui.waitUntil(10_000) { repo.data.value?.tasks?.size == 2 }

        val weekly = repo.data.value!!.tasks.single { it.title == "A public weekly project" }
        assertEquals(TaskList.WEEK, weekly.list)
        assertEquals(listOf(daily), tasksForList(repo.data.value!!, TaskList.DAY))
        ui.onNodeWithTag("task-list").performScrollToNode(hasText(weekly.title))
        ui.onNodeWithText(weekly.title).assertIsDisplayed()

        choosePlan(TaskList.DAY)
        ui.onNodeWithTag("task-list").performScrollToNode(hasText(daily.title))
        ui.onNodeWithText(daily.title).assertIsDisplayed()
        ui.onNodeWithText(weekly.title).assertDoesNotExist()

        choosePlan(TaskList.WEEK)
        ui.onNodeWithTag("task-list").performScrollToNode(hasText(weekly.title))
        ui.onNodeWithText(weekly.title).performClick()
        ui.onNodeWithTag("task-list-choice-week").performScrollTo().assertIsSelected()
        ui.onNodeWithTag("task-list-choice-day").performScrollTo().performClick().assertIsSelected()
        ui.onNodeWithTag("save-task").performScrollTo().performClick()
        editorClosed()
        ui.waitUntil(10_000) { repo.data.value?.tasks?.singleOrNull { it.id == weekly.id }?.list == TaskList.DAY }

        // Saving a move selects the destination list, keeping the edited task in view.
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("plan-day"))
        ui.onNodeWithTag("plan-day").assertIsSelected()
        ui.onNodeWithTag("task-list").performScrollToNode(hasText(weekly.title))
        ui.onNodeWithText(weekly.title).assertIsDisplayed()
        assertEquals(2, repo.data.value!!.tasks.size)
        assertEquals(weekly.copy(list = TaskList.DAY), repo.data.value!!.tasks.single { it.id == weekly.id })
        assertTrue(tasksForList(repo.data.value!!, TaskList.WEEK).isEmpty())
        assertEquals(repo.data.value!!.tasks, savedData().tasks)

        choosePlan(TaskList.WEEK)
        ui.onNodeWithTag("task-list").performScrollToNode(hasText("START WITH ONE THING."))
        ui.onNodeWithText("START WITH ONE THING.").assertIsDisplayed()
        ui.onNodeWithText(weekly.title).assertDoesNotExist()
    }

    @Test fun studioLayoutsPersistAndSwipePreviewRevealsTheWeeklyPage() {
        val fixture = listOf(
            Task(id = "wallpaper-day", title = "A public Today priority"),
            Task(id = "wallpaper-week", title = "A public weekly project", list = TaskList.WEEK),
        )
        repo.change { it.copy(tasks = fixture) }
        ui.waitUntil(10_000) { repo.data.value?.tasks == fixture }
        ui.onNodeWithTag("tab-1").performClick()

        chooseLayout(WallpaperLayout.DAY_WEEK)
        assertEquals(WallpaperLayout.DAY_WEEK, savedData().design.wallpaperLayout)
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("tab-1").performClick()
        ui.onNodeWithTag("studio-list").performScrollToNode(hasTestTag("layout-day_week"))
        ui.onNodeWithTag("layout-day_week").assertIsSelected()

        chooseLayout(WallpaperLayout.SWIPE)
        assertEquals(WallpaperLayout.SWIPE, savedData().design.wallpaperLayout)
        ui.onNodeWithTag("studio-list").performScrollToNode(hasTestTag("wallpaper-pages"))
        ui.onNodeWithTag("wallpaper-pages").performTouchInput { swipeLeft() }
        ui.waitUntil(10_000) {
            ui.onAllNodesWithText("This week · Swipe the preview").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithText("This week · Swipe the preview").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("studio-list").performScrollToNode(hasTestTag("set-wallpaper"))
        ui.onNodeWithTag("set-wallpaper").assertTextContains("Set swipe wallpaper")

        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("tab-1").performClick()
        ui.onNodeWithTag("studio-list").performScrollToNode(hasTestTag("layout-swipe"))
        ui.onNodeWithTag("layout-swipe").assertIsSelected()
        assertEquals(WallpaperLayout.SWIPE, savedData().design.wallpaperLayout)
    }

    private fun choosePlan(list: TaskList) {
        val tag = "plan-${list.name.lowercase()}"
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performClick().assertIsSelected()
    }

    private fun chooseLayout(layout: WallpaperLayout) {
        val tag = "layout-${layout.name.lowercase()}"
        ui.onNodeWithTag("studio-list").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performClick()
        ui.waitUntil(10_000) { repo.data.value?.design?.wallpaperLayout == layout }
        ui.waitForIdle()
        ui.onNodeWithTag(tag).assertIsSelected()
    }

    private fun editorClosed() {
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("task-title").fetchSemanticsNodes().isEmpty() }
        ui.waitForIdle()
    }

    private fun savedData() = DataCodec.decode(File(app.filesDir, "still.json").readText())
}
