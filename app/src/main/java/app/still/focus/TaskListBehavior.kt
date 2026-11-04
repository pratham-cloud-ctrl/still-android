package app.still.focus

import java.time.LocalDate

/** Unlock check-ins are the daily reminder; weekly planning stays on its own list. */
internal fun checkInTasks(data: AppData, today: LocalDate = LocalDate.now()): List<Task> =
    focusTasks(tasksForList(data, TaskList.DAY), today)

/** Move within one plan without disturbing the other plan's manual order. */
internal fun reorderTaskWithinList(tasks: List<Task>, taskId: String, direction: Int): List<Task> {
    if (direction != -1 && direction != 1) return tasks
    val index = tasks.indexOfFirst { it.id == taskId }
    if (index < 0) return tasks
    val peers = tasks.indices.filter { tasks[it].list == tasks[index].list }
    val peerIndex = peers.indexOf(index)
    val target = peers.getOrNull(peerIndex + direction) ?: return tasks
    return tasks.toMutableList().apply { java.util.Collections.swap(this, index, target) }
}
