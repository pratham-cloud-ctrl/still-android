package app.still.focus

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runners.model.Statement
import java.time.LocalDate

class TaskDiscoveryDeviceTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    private val isolated = TestRule { base, _ -> object : Statement() {
        override fun evaluate() {
            assumeTrue("Public fixtures require a disposable emulator", Build.HARDWARE in setOf("ranchu", "goldfish"))
            base.evaluate()
        }
    } }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(isolated).around(ui)
    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()
    private val repo get() = app.repository

    @Before fun prepare() {
        ui.waitUntil(15000) { repo.data.value != null }
        ui.runOnIdle { CheckInController.get(app).stop() }
        val reset = java.util.concurrent.atomic.AtomicBoolean(false)
        repo.change(onSuccess = { reset.set(true) }) { AppData(onboarded = true, autoSync = false) }
        ui.waitUntil(10000) { reset.get() }
        ui.onNodeWithTag("tab-0").performClick()
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("plan-day"))
        ui.onNodeWithTag("plan-day").performClick()
        ui.onNodeWithText("All tasks").performClick()
    }

    @Test fun quickCaptureDateAndMoveKeepTheCorrectPlanAndCompletion() {
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("plan-week"))
        ui.onNodeWithTag("plan-week").performClick()
        ui.onNodeWithTag("quick-task").performTextInput("A useful weekly task")
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("quick-date-tomorrow"))
        ui.onNodeWithTag("quick-date-tomorrow").performClick()
        ui.onNodeWithTag("quick-task").performImeAction()
        ui.waitUntil(10000) { repo.data.value?.tasks?.size == 1 }
        val task = repo.data.value!!.tasks.single()
        assertEquals(TaskList.WEEK, task.list)
        assertEquals(LocalDate.now().plusDays(1).toString(), task.due)
        ui.waitUntil(10000) {
            ui.onNodeWithTag("quick-task").fetchSemanticsNode().config[SemanticsProperties.EditableText].text.isEmpty()
        }
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("move-plan-${task.id}"))
        ui.onNodeWithTag("move-plan-${task.id}").performClick()
        ui.waitUntil(10000) { repo.data.value?.tasks?.single()?.list == TaskList.DAY }
        assertEquals(task.copy(list = TaskList.DAY), repo.data.value!!.tasks.single())
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("plan-day"))
        ui.onNodeWithTag("plan-day").performClick()
        ui.onNodeWithTag("task-list").performScrollToNode(hasText(task.title))
        ui.onNodeWithText(task.title).assertIsDisplayed()
    }

    @Test fun localSearchFindsPrivateNotesAndCompletedSectionReopensTasks() {
        val pending = Task(id = "pending", title = "Public current task", note = "unique hidden keyword")
        val done = Task(id = "done", title = "Public finished task", done = true)
        val fixture = java.util.concurrent.atomic.AtomicBoolean(false)
        repo.change(onSuccess = { fixture.set(true) }) { it.copy(tasks = listOf(pending, done)) }
        ui.waitUntil(10000) { fixture.get() }
        ui.waitForIdle()
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("completed-section"))
        ui.onNodeWithText(done.title).assertDoesNotExist()
        ui.onNodeWithTag("completed-section").performClick()
        ui.onNodeWithTag("task-list").performScrollToNode(hasContentDescription("Reopen ${done.title}"))
        ui.onNodeWithContentDescription("Reopen ${done.title}").performClick()
        ui.waitUntil(10000) { repo.data.value?.tasks?.single { it.id == done.id }?.done == false }
        ui.onNodeWithTag("task-list").performScrollToNode(hasTestTag("toggle-search"))
        ui.onNodeWithTag("toggle-search").performClick()
        ui.onNodeWithTag("task-search").performTextInput("HIDDEN keyword")
        ui.onNodeWithTag("task-list").performScrollToNode(hasText(pending.title))
        ui.onNodeWithText(pending.title).assertIsDisplayed()
        ui.onNodeWithText(done.title).assertDoesNotExist()
        assertEquals("unique hidden keyword", repo.data.value!!.tasks.first().note)
    }
}
