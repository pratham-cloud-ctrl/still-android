package app.still.focus

import android.app.Application
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID

class StillApplication : Application() {
    val repository by lazy { StillRepository(this) }
    override fun onCreate() { super.onCreate(); StillFonts.load(this) }
}

data class Feedback(val message: String, val removed: Task? = null, val index: Int = -1, val share: Uri? = null)

/** Process-owned scope lets atomic saves finish when the Activity leaves the foreground. */
class StillRepository(private val app: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val file = AtomicFile(File(app.filesDir, "still.json"))
    val data = MutableStateFlow<AppData?>(null)
    val loadError = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)
    val feedback = Channel<Feedback>(Channel.BUFFERED)
    private var syncJob: Job? = null

    init { scope.launch {
        mutex.withLock {
            try {
                val loaded = if (file.baseFile.exists() || File(file.baseFile.path+".bak").exists())
                    DataCodec.decode(file.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }) else AppData()
                withContext(Dispatchers.Main.immediate) { data.value = loaded }
            } catch (_: Exception) { loadError.value = "Your saved list couldn't be read. It has been kept on this device." }
        }
        refresh()
    } }

    private suspend fun write(value: AppData) {
        val stream = file.startWrite()
        try { stream.write(DataCodec.encode(value).toByteArray(Charsets.UTF_8)); file.finishWrite(stream) }
        catch (e: Exception) { file.failWrite(stream); throw e }
        // Publish committed state on the UI dispatcher, after all disk work has finished.
        withContext(NonCancellable + Dispatchers.Main.immediate) { data.value = value }
    }

    private fun failure(e: Exception, fallback: String) {
        val message = when (e) {
            is SecurityException -> "Android blocked this action. Check your device's wallpaper or file restrictions."
            is IllegalArgumentException -> e.message ?: fallback
            else -> fallback
        }
        feedback.trySend(Feedback(message))
    }

    fun change(onSuccess: (() -> Unit)? = null, onFailure: (() -> Unit)? = null, transform: (AppData) -> AppData) { scope.launch {
        try {
            mutex.withLock { val current = data.value ?: error("List unavailable"); write(transform(current)) }
            refresh()
            if (onSuccess != null) withContext(Dispatchers.Main) { onSuccess() }
        }
        catch (e: Exception) {
            failure(e, "Couldn't save that change. Please try again.")
            if (onFailure != null) withContext(Dispatchers.Main) { onFailure() }
        }
    } }

    fun start(samples: Boolean) = change { it.copy(onboarded = true, tasks = if (samples) sampleTasks() else emptyList()) }
    @Synchronized fun refresh() {
        syncJob?.cancel()
        syncJob = scope.launch {
            delay(650)
            try { mutex.withLock {
                val current = data.value ?: return@withLock
                // The live engine follows committed data itself. Static auto-sync must never replace it.
                if (current.destination.flags and WallpaperManager.FLAG_SYSTEM != 0 &&
                    runCatching { WallpaperManager.getInstance(app).wallpaperInfo?.component ==
                        android.content.ComponentName(app, StillWallpaperService::class.java) }.getOrDefault(false)) return@withLock
                if (!current.autoSync || current.lastApplied == 0L || signature(current) == current.appliedSignature) return@withLock
                if (!ownsWallpaper(current)) {
                    write(current.copy(autoSync = false))
                    feedback.send(Feedback("Auto-sync paused because your wallpaper changed. Set a Still wallpaper to reconnect."))
                    return@withLock
                }
                applyLocked(current, current.destination)
            } } catch (e: CancellationException) { throw e }
            catch (e: Exception) { failure(e, "Your list is saved. Wallpaper sync failed; try Set wallpaper.") }
        }
    }

    private fun signature(value: AppData): String {
        val content = "render:${WallpaperPainter.RENDER_REVISION}:" + DataCodec.encode(value.copy(autoSync = true, destination = Destination.LOCK, onboarded = true), backup = true) + value.design.photo + LocalDate.now()
        return MessageDigest.getInstance("SHA-256").digest(content.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private fun ownsWallpaper(value: AppData): Boolean {
        val wm = WallpaperManager.getInstance(app)
        return when (value.destination) {
            Destination.HOME -> value.systemWallpaperId > 0 && wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) == value.systemWallpaperId
            Destination.LOCK -> value.lockWallpaperId > 0 && wm.getWallpaperId(WallpaperManager.FLAG_LOCK) == value.lockWallpaperId
            // Android can represent both screens with one system image and no separate lock ID (-1).
            Destination.BOTH -> value.systemWallpaperId > 0 && value.lockWallpaperId != 0 &&
                wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) == value.systemWallpaperId && wm.getWallpaperId(WallpaperManager.FLAG_LOCK) == value.lockWallpaperId
        }
    }

    private fun dimensions(): Pair<Int, Int> {
        val wm = app.getSystemService(android.view.WindowManager::class.java)
        val bounds = if (android.os.Build.VERSION.SDK_INT >= 30) wm.maximumWindowMetrics.bounds else null
        val metrics = app.resources.displayMetrics
        val a = bounds?.width() ?: metrics.widthPixels
        val b = bounds?.height() ?: metrics.heightPixels
        val ratio = (maxOf(a,b).toFloat()/minOf(a,b).coerceAtLeast(1)).coerceIn(1.3f, 2.5f)
        return 1440 to (1440*ratio).toInt().coerceAtMost(3600)
    }

    private fun bitmap(value: AppData): Bitmap {
        val (w,h) = dimensions()
        return WallpaperPainter.render(value, w, h, app.filesDir)
    }

    private suspend fun applyLocked(value: AppData, destination: Destination) {
        val manager = WallpaperManager.getInstance(app)
        require(manager.isWallpaperSupported && manager.isSetWallpaperAllowed) { "Wallpaper changes aren't available on this device or profile." }
        val image = bitmap(value)
        try {
            val id = manager.setBitmap(image, null, false, destination.flags)
            check(id > 0) { "Android didn't confirm the wallpaper change." }
            write(value.copy(destination = destination, systemWallpaperId = if (destination.flags and WallpaperManager.FLAG_SYSTEM != 0) manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM) else 0,
                lockWallpaperId = if (destination.flags and WallpaperManager.FLAG_LOCK != 0) manager.getWallpaperId(WallpaperManager.FLAG_LOCK) else 0,
                lastApplied = System.currentTimeMillis(), appliedSignature = signature(value)))
        } finally { image.recycle() }
    }

    fun apply(destination: Destination) { scope.launch {
        busy.value = true
        try {
            mutex.withLock { val current = data.value ?: return@withLock; applyLocked(current, destination) }
            feedback.send(Feedback("Wallpaper set · ${destination.label.lowercase()}"))
        } catch (e: Exception) { failure(e, "Couldn't set your wallpaper. Your list is safe; please try again.") }
        finally { busy.value = false }
    } }

    fun saveTask(task: Task, onFailed: () -> Unit = {}, onSaved: () -> Unit = {}) = change(onSuccess = onSaved, onFailure = onFailed) { current ->
        require(task.title.trim().isNotEmpty() && task.title.trim().length <= 160) { "Add a title of up to 160 characters." }
        val existing = current.tasks.any { it.id == task.id }
        require(existing || current.tasks.size < DataCodec.MAX_TASKS) { "Your list is full. Remove a few tasks or save a backup." }
        current.copy(tasks = if (existing) current.tasks.map { if (it.id == task.id) task.copy(title = task.title.trim()) else it }
            else current.tasks + task.copy(title = task.title.trim()))
    }

    fun deleteTask(task: Task) { scope.launch {
        try { mutex.withLock { val current = data.value ?: return@withLock
            val index = current.tasks.indexOfFirst { it.id == task.id }
            if (index >= 0) { write(current.copy(tasks = current.tasks.filterNot { it.id == task.id })); feedback.send(Feedback("Task removed", task, index)) }
        }; refresh() } catch (e: Exception) { failure(e, "Couldn't remove this task.") }
    } }

    fun undo(task: Task, index: Int) = change { current ->
        if (current.tasks.any { it.id == task.id }) current else current.copy(tasks = current.tasks.toMutableList().apply { add(index.coerceIn(0,size), task) })
    }

    fun move(task: Task, direction: Int) = change { current ->
        current.copy(tasks = reorderTaskWithinList(current.tasks, task.id, direction))
    }

    fun exportImage(uri: Uri) = ioAction("Wallpaper saved as PNG", "Couldn't save the image. Choose another location.") {
        val current = mutex.withLock { data.value } ?: return@ioAction
        val image = bitmap(current)
        try { app.contentResolver.openOutputStream(uri, "wt")?.use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            ?: error("No output stream") } finally { image.recycle() }
    }

    fun shareImage() = ioAction(null, "Couldn't share the wallpaper.") {
        val current = mutex.withLock { data.value } ?: return@ioAction
        val directory = File(app.cacheDir, "share").apply { mkdirs() }
        // Unique names preserve an earlier recipient's read grant while it is in use.
        directory.listFiles()?.filter { it.lastModified() < System.currentTimeMillis()-24*60*60*1000 }?.forEach { it.delete() }
        val target = File(directory, "still-${System.currentTimeMillis()}.png")
        val image = bitmap(current)
        try { target.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) } } finally { image.recycle() }
        feedback.send(Feedback("", share = FileProvider.getUriForFile(app, "${app.packageName}.files", target)))
    }

    fun backup(uri: Uri) = ioAction("Backup saved. Custom photos are kept on this device only.", "Couldn't save the backup.") {
        val current = mutex.withLock { data.value } ?: return@ioAction
        app.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(DataCodec.encode(current, backup = true)) }
            ?: error("No output stream")
    }

    fun restore(uri: Uri) = ioAction("Backup restored. Tap Set wallpaper to reconnect sync.", "Couldn't restore this backup. Your existing list is unchanged.") {
        val bytes = app.contentResolver.openInputStream(uri)?.use { stream ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (output.size() <= DataCodec.MAX_BACKUP_BYTES) {
                val n = stream.read(buffer, 0, minOf(buffer.size, DataCodec.MAX_BACKUP_BYTES+1-output.size()))
                if (n < 0) break
                output.write(buffer, 0, n)
            }
            output.toByteArray()
        } ?: error("No input")
        require(bytes.size <= DataCodec.MAX_BACKUP_BYTES) { "This backup is too large." }
        val restored = DataCodec.decode(bytes.toString(Charsets.UTF_8), backup = true)
        mutex.withLock {
            // Keep the prior list privately before an explicitly confirmed replacement.
            data.value?.let { File(app.filesDir, "before-restore.json").writeText(DataCodec.encode(it)) }
            write(restored); loadError.value = null
        }
    }

    fun importPhoto(uri: Uri) = ioAction("Photo added", "Couldn't open this photo. Try a JPEG, PNG, or WebP image.") {
        val source = android.graphics.ImageDecoder.createSource(app.contentResolver, uri)
        val decoded = android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val maxEdge = maxOf(info.size.width, info.size.height)
            if (maxEdge > 1920) decoder.setTargetSampleSize((maxEdge+1919)/1920)
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val target = File(app.filesDir, "photo-${UUID.randomUUID()}.jpg")
        try { target.outputStream().use { check(decoded.compress(Bitmap.CompressFormat.JPEG, 90, it)) } } finally { decoded.recycle() }
        try { mutex.withLock { val current = data.value ?: error("List unavailable"); write(current.copy(design = current.design.copy(photo = target.name))) } }
        catch (e: Exception) { target.delete(); throw e }
        refresh()
    }

    fun freshStart() = ioAction(null, "Couldn't create a fresh list.") {
        mutex.withLock {
            if (file.baseFile.exists()) file.baseFile.copyTo(File(app.filesDir, "recovery-${System.currentTimeMillis()}.json"))
            write(AppData(onboarded = true)); loadError.value = null
        }
    }

    private fun ioAction(success: String?, fallback: String, action: suspend () -> Unit) { scope.launch {
        busy.value = true
        try { action(); if (success != null) feedback.send(Feedback(success)) }
        catch (e: Exception) { failure(e, fallback) }
        finally { busy.value = false }
    } }
}

class StillModel(application: Application) : AndroidViewModel(application) {
    val repository = (application as StillApplication).repository
    val data = repository.data.asStateFlow()
    val busy = repository.busy.asStateFlow()
    val loadError = repository.loadError.asStateFlow()
}
