package app.still.focus

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class TaskListBehaviorTest {
    @Test fun weeklyTasksNeverTriggerTheDailyUnlockReminder() {
        val week = Task(id = "week", title = "Weekly priority", focus = true, list = TaskList.WEEK)
        val day = Task(id = "day", title = "Daily priority")
        assertEquals(listOf(day), checkInTasks(AppData(tasks = listOf(week, day)), LocalDate.of(2026, 11, 4)))
        assertTrue(checkInTasks(AppData(tasks = listOf(week, day.copy(done = true)))).isEmpty())
    }

    @Test fun reorderingOneListPreservesOtherListOrderAndData() {
        val a = Task(id = "a", title = "Day A")
        val w = Task(id = "w", title = "Week A", list = TaskList.WEEK)
        val b = Task(id = "b", title = "Day B")
        val x = Task(id = "x", title = "Week B", list = TaskList.WEEK)
        val tasks = listOf(a, w, b, x)
        val reordered = reorderTaskWithinList(tasks, "a", 1)
        assertEquals(listOf(b, w, a, x), reordered)
        assertEquals(listOf(a, w, b, x), tasks)
        assertEquals(tasks, reorderTaskWithinList(tasks, "a", -1))
        assertEquals(tasks, reorderTaskWithinList(tasks, "unknown", 1))
        assertEquals(tasks, reorderTaskWithinList(tasks, "a", 0))
    }
}
