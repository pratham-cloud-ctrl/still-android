package app.still.focus

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val done: Boolean = false,
    val focus: Boolean = false,
    val due: String = "",
    val list: TaskList = TaskList.DAY,
)

enum class TaskList(val label: String) { DAY("Today"), WEEK("This week") }

enum class Palette(val label: String, val background: Long, val ink: Long, val accent: Long, val shape: Long) {
    // Keep the stored enum names so existing lists and portable backups remain readable.
    // Legacy light palettes render as White; Dusk and Ink render as Black.
    OAT("White", 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFFDDDDDD),
    SAGE("White", 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFFDDDDDD),
    CLAY("White", 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFFDDDDDD),
    DUSK("Black", 0xFF000000, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF303030),
    INK("Black", 0xFF000000, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF303030),
    SAND("White", 0xFFFFFFFF, 0xFF000000, 0xFF000000, 0xFFDDDDDD),
}
enum class Artwork(val label: String) { HORIZON("Horizon"), PAPER("Paper"), ORBIT("Orbit") }
enum class WallpaperStyle(val label: String) { EDITORIAL("Editorial"), FOCUS("Bold focus") }

enum class WallpaperLayout(val label: String) {
    SINGLE("Single list"), DAY_WEEK("Today + week"), SWIPE("Swipe pages")
}
enum class Destination(val label: String, val flags: Int) {
    HOME("Home screen", android.app.WallpaperManager.FLAG_SYSTEM),
    LOCK("Lock screen", android.app.WallpaperManager.FLAG_LOCK),
    BOTH("Both screens", android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK)
}
enum class TaskFilter(val label: String) { ALL("All tasks"), TODAY("Due today"), FOCUS("Focus") }

data class Design(
    val palette: Palette = Palette.OAT,
    val artwork: Artwork = Artwork.HORIZON,
    val heading: String = "One thing at a time.",
    val placement: Float = .34f,
    val textScale: Float = 1f,
    val serif: Boolean = true,
    val showDate: Boolean = true,
    val showProgress: Boolean = true,
    val showCompleted: Boolean = false,
    val focusOnly: Boolean = false,
    val photo: String = "",
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.EDITORIAL,
    val wallpaperLayout: WallpaperLayout = WallpaperLayout.SINGLE,
    val wallpaperList: TaskList = TaskList.DAY,
)
data class AppData(
    val tasks: List<Task> = emptyList(),
    val design: Design = Design(),
    val autoSync: Boolean = true,
    val destination: Destination = Destination.LOCK,
    val onboarded: Boolean = false,
    val systemWallpaperId: Int = 0,
    val lockWallpaperId: Int = 0,
    val lastApplied: Long = 0,
    val appliedSignature: String = "",
)

fun visibleTasks(tasks: List<Task>, filter: TaskFilter, today: LocalDate = LocalDate.now()): List<Task> =
    tasks.filter { when (filter) {
        TaskFilter.ALL -> true
        TaskFilter.TODAY -> it.due.isNotBlank() && it.due <= today.toString()
        TaskFilter.FOCUS -> it.focus
    } }.sortedBy { it.done }

/** Membership is explicit; due dates never move work between the daily and weekly lists. */
fun tasksForList(tasks: List<Task>, list: TaskList): List<Task> = tasks.filter { it.list == list }

fun tasksForList(data: AppData, list: TaskList): List<Task> = tasksForList(data.tasks, list)

fun wallpaperTasks(data: AppData, list: TaskList = data.design.wallpaperList): List<Task> = tasksForList(data, list)
    .filter { (!it.done || data.design.showCompleted) && (!data.design.focusOnly || it.focus) }
    .sortedWith(compareBy<Task> { it.done }.thenByDescending { it.focus })

/** An explicit star leads; overdue and due-today work follow, retaining manual order within each group. */
fun focusTasks(tasks: List<Task>, today: LocalDate = LocalDate.now()): List<Task> = tasks
    .filterNot { it.done }
    .sortedWith(compareByDescending<Task> { it.focus }.thenBy {
        when {
            it.due.isNotBlank() && it.due < today.toString() -> 0
            it.due == today.toString() -> 1
            else -> 2
        }
    })

fun sampleTasks() = listOf(
    Task(title = "Make something meaningful", focus = true, due = LocalDate.now().toString()),
    Task(title = "Take the long way home", due = LocalDate.now().toString()),
    Task(title = "A little time, just for me"),
)

object DataCodec {
    const val MAX_TASKS = 500
    const val MAX_BACKUP_BYTES = 2 * 1024 * 1024
    fun encode(data: AppData, backup: Boolean = false): String {
        val d = data.design
        val root = JSONObject().put("format", "still").put("version", 1)
            .put("tasks", JSONArray().apply { data.tasks.forEach { t -> put(JSONObject()
                .put("id", t.id).put("title", t.title).put("note", t.note).put("done", t.done)
                .put("focus", t.focus).put("due", t.due).put("list", t.list.name)) } })
            .put("design", JSONObject().put("palette", d.palette.name).put("artwork", d.artwork.name)
                .put("heading", d.heading).put("placement", d.placement.toDouble()).put("textScale", d.textScale.toDouble())
                .put("serif", d.serif).put("showDate", d.showDate).put("showProgress", d.showProgress)
                .put("showCompleted", d.showCompleted).put("focusOnly", d.focusOnly).put("photo", if (backup) "" else d.photo)
                .put("wallpaperStyle", d.wallpaperStyle.name)
                .put("wallpaperLayout", d.wallpaperLayout.name).put("wallpaperList", d.wallpaperList.name))
            .put("autoSync", data.autoSync).put("destination", data.destination.name).put("onboarded", data.onboarded)
        if (!backup) root.put("systemWallpaperId", data.systemWallpaperId).put("lockWallpaperId", data.lockWallpaperId)
            .put("lastApplied", data.lastApplied).put("appliedSignature", data.appliedSignature)
        return root.toString(2)
    }

    fun decode(text: String, backup: Boolean = false): AppData {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) { "This backup is too large." }
        val r = JSONObject(text)
        require(r.optString("format") == "still" && r.optInt("version") == 1) { "Choose a Still version 1 backup." }
        val array = r.getJSONArray("tasks")
        require(array.length() <= MAX_TASKS) { "A backup can contain up to $MAX_TASKS tasks." }
        val ids = mutableSetOf<String>()
        val tasks = (0 until array.length()).map { i ->
            val t = array.getJSONObject(i)
            val title = t.getString("title").trim()
            require(title.isNotEmpty() && title.length <= 160) { "A task title must be 1–160 characters." }
            val note = t.optString("note")
            require(note.length <= 1000) { "Task notes must be under 1,000 characters." }
            val id = t.getString("id")
            require(id.length in 1..80 && ids.add(id)) { "The backup contains invalid or duplicate task IDs." }
            val due = t.optString("due")
            require(due.isBlank() || runCatching { LocalDate.parse(due); true }.getOrDefault(false)) { "A task has an invalid date." }
            val list = runCatching { TaskList.valueOf(t.optString("list")) }.getOrDefault(TaskList.DAY)
            Task(id, title, note, t.optBoolean("done"), t.optBoolean("focus"), due, list)
        }
        val d = r.getJSONObject("design")
        val defaults = Design()
        fun finiteRange(key: String, fallback: Float, low: Float, high: Float): Float =
            d.optDouble(key, fallback.toDouble()).toFloat().let { if (it.isFinite()) it.coerceIn(low, high) else fallback }
        val design = Design(
            palette = runCatching { Palette.valueOf(d.optString("palette")) }.getOrDefault(defaults.palette),
            artwork = runCatching { Artwork.valueOf(d.optString("artwork")) }.getOrDefault(defaults.artwork),
            heading = d.optString("heading", defaults.heading).take(60),
            placement = finiteRange("placement", defaults.placement, .22f, .60f),
            textScale = finiteRange("textScale", 1f, .8f, 1.3f),
            serif = d.optBoolean("serif", true), showDate = d.optBoolean("showDate", true),
            showProgress = d.optBoolean("showProgress", true), showCompleted = d.optBoolean("showCompleted"),
            focusOnly = d.optBoolean("focusOnly"),
            photo = if (backup) "" else d.optString("photo").takeIf { it.matches(Regex("photo-[a-f0-9-]+\\.jpg")) }.orEmpty(),
            wallpaperStyle = runCatching { WallpaperStyle.valueOf(d.optString("wallpaperStyle")) }.getOrDefault(WallpaperStyle.EDITORIAL),
            wallpaperLayout = runCatching { WallpaperLayout.valueOf(d.optString("wallpaperLayout")) }.getOrDefault(WallpaperLayout.SINGLE),
            wallpaperList = runCatching { TaskList.valueOf(d.optString("wallpaperList")) }.getOrDefault(TaskList.DAY),
        )
        return AppData(tasks, design, r.optBoolean("autoSync", true),
            runCatching { Destination.valueOf(r.optString("destination")) }.getOrDefault(Destination.LOCK),
            if (backup) true else r.optBoolean("onboarded"),
            if (backup) 0 else r.optInt("systemWallpaperId"), if (backup) 0 else r.optInt("lockWallpaperId"),
            if (backup) 0 else r.optLong("lastApplied"), if (backup) "" else r.optString("appliedSignature"))
    }
}
