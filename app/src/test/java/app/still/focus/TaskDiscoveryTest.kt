package app.still.focus

import org.junit.Assert.*
import org.junit.Test

class TaskDiscoveryTest {
    private val tasks = listOf(
        Task(id = "a", title = "Write the report", note = "Discuss BUDGET with Asha"),
        Task(id = "b", title = "Review budget", done = true),
        Task(id = "c", title = "日本語を読む", list = TaskList.WEEK))

    @Test fun searchMatchesEveryWordAcrossTitleAndNoteWithoutChangingData() {
        assertEquals(listOf(tasks[0]), matchingTasks(tasks, "  REPORT   budget  "))
        assertEquals(listOf(tasks[0], tasks[1]), matchingTasks(tasks, "Budget"))
        assertEquals(listOf(tasks[2]), matchingTasks(tasks, "日本語"))
        assertEquals(tasks, matchingTasks(tasks, "  "))
        assertTrue(matchingTasks(tasks, "report weekend").isEmpty())
        assertEquals("Discuss BUDGET with Asha", tasks[0].note)
    }

    @Test fun searchDoesNotEscapeTheSelectedListOrLoseCompletedResults() {
        assertTrue(matchingTasks(tasksForList(tasks, TaskList.DAY), "日本語").isEmpty())
        assertTrue(matchingTasks(tasksForList(tasks, TaskList.DAY), "Review").single().done)
    }

    @Test fun quickMoveChangesOnlyMembershipOnTheLatestSavedTask() {
        val updated = tasks[0].copy(done = true, note = "Newest note")
        val state = AppData(tasks = listOf(updated, tasks[1]))
        val moved = moveTaskToPlan(state, "a", TaskList.WEEK)
        assertEquals(updated.copy(list = TaskList.WEEK), moved.tasks[0])
        assertEquals(state.tasks[1], moved.tasks[1])
        assertEquals(state, moveTaskToPlan(state, "missing", TaskList.DAY))
        assertEquals(state, moveTaskToPlan(state, "a", TaskList.DAY))
    }
}
