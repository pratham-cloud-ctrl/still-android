package app.still.focus

/** Search stays on device and within the selected plan. Notes are never copied to wallpaper. */
internal fun matchingTasks(tasks: List<Task>, query: String): List<Task> {
    val terms = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
    return tasks.filter { task -> terms.all { term ->
        task.title.contains(term, ignoreCase = true) || task.note.contains(term, ignoreCase = true)
    } }
}

/** Resolve by ID at commit time so a quick action cannot restore stale completion or notes. */
internal fun moveTaskToPlan(data: AppData, id: String, destination: TaskList): AppData =
    data.copy(tasks = data.tasks.map { if (it.id == id) it.copy(list = destination) else it })
