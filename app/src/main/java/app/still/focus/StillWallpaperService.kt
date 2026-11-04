package app.still.focus

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Event-driven live wallpaper: offset callbacks draw cached pages; hidden engines do no work. */
class StillWallpaperService : WallpaperService() {
    private val engines = mutableSetOf<DayWeekEngine>()
    private val repository get() = (application as StillApplication).repository

    override fun onCreateEngine(): Engine = DayWeekEngine().also { engines.add(it) }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        engines.toList().forEach { it.invalidatePages() }
    }

    override fun onDestroy() {
        engines.toList().forEach { it.shutdown() }
        super.onDestroy()
    }

    private data class RenderKey(val data: AppData, val width: Int, val height: Int, val date: LocalDate, val revision: Int)
    private data class Pages(val key: RenderKey, val day: Bitmap, val week: Bitmap, val both: Bitmap) {
        fun recycle() { day.recycle(); week.recycle(); both.recycle() }
        fun forList(list: TaskList) = if (list == TaskList.DAY) day else week
    }

    inner class DayWeekEngine : Engine() {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val offsets = SwipeWallpaperOffsets()
        private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private var observing: Job? = null
        private var rendering: Job? = null
        private var currentData: AppData? = null
        private var pages: Pages? = null
        private var requested: RenderKey? = null
        private var generation = 0
        private var surfaceReady = false
        private var visible = false
        private var destroyed = false
        private var receiverRegistered = false
        private var lastBackground: Int? = null
        private var renderRevision = 0
        private val dateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { invalidatePages() }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setOffsetNotificationsEnabled(true)
            setTouchEventsEnabled(false)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                startObserving()
                requestPages()
                drawFrame()
            } else releaseWork()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            if (visible) startObserving()
            requestPages()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceReady = width > 0 && height > 0
            requestPages()
            drawFrame()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            requestPages()
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            releaseWork()
            super.onSurfaceDestroyed(holder)
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xOffsetStep: Float, yOffsetStep: Float,
            xPixelOffset: Int, yPixelOffset: Int) {
            if (offsets.update(xOffset, xOffsetStep)) drawFrame()
        }

        override fun onWallpaperFlagsChanged(which: Int) {
            super.onWallpaperFlagsChanged(which)
            drawFrame()
        }

        override fun onComputeColors(): WallpaperColors {
            val background = backgroundColor(currentData ?: repository.data.value)
            val foreground = if (background == Color.BLACK) Color.WHITE else Color.BLACK
            return WallpaperColors(Color.valueOf(background), Color.valueOf(foreground), null)
        }

        override fun onDestroy() {
            shutdown()
            super.onDestroy()
        }

        fun shutdown() {
            if (destroyed) return
            destroyed = true
            visible = false
            surfaceReady = false
            releaseWork()
            scope.cancel()
            engines.remove(this)
        }

        private fun startObserving() {
            if (destroyed || !visible || observing != null) return
            if (!receiverRegistered) {
                ContextCompat.registerReceiver(this@StillWallpaperService, dateReceiver, IntentFilter().apply {
                    addAction(Intent.ACTION_DATE_CHANGED)
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                }, ContextCompat.RECEIVER_NOT_EXPORTED)
                receiverRegistered = true
            }
            observing = scope.launch {
                repository.data.filterNotNull().map(::swipeWallpaperSnapshot).distinctUntilChanged().collect {
                    currentData = it
                    requestPages()
                }
            }
        }

        private fun releaseWork() {
            generation++
            observing?.cancel(); observing = null
            rendering?.cancel(); rendering = null
            requested = null
            currentData = null
            pages?.recycle(); pages = null
            if (receiverRegistered) {
                runCatching { unregisterReceiver(dateReceiver) }
                receiverRegistered = false
            }
        }

        fun invalidatePages() {
            renderRevision++
            requested = null
            requestPages()
        }

        private fun requestPages() {
            if (destroyed || !visible || !surfaceReady) return
            val value = currentData ?: return
            val bounds = surfaceHolder.surfaceFrame
            if (bounds.width() <= 0 || bounds.height() <= 0) return
            val (width, height) = swipeWallpaperSize(bounds.width(), bounds.height())
            val key = RenderKey(value, width, height, LocalDate.now(), renderRevision)
            if (pages?.key == key || (requested == key && rendering?.isActive == true)) return
            requested = key
            rendering?.cancel()
            val thisGeneration = ++generation
            rendering = scope.launch {
                var pending: Pages? = null
                try {
                    withContext(Dispatchers.Default) { buildPages(key).also { pending = it } }
                    currentCoroutineContext().ensureActive()
                    if (!destroyed && visible && surfaceReady && generation == thisGeneration) {
                        val previous = pages
                        pages = pending
                        pending = null
                        previous?.recycle()
                        val background = backgroundColor(value)
                        if (lastBackground != background) { lastBackground = background; notifyColorsChanged() }
                        drawFrame()
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* Existing pages stay usable; a later visible/data event may retry. */ }
                catch (_: OutOfMemoryError) { /* Keep the engine alive on a memory-constrained device. */ }
                finally {
                    pending?.recycle()
                    if (generation == thisGeneration) { requested = null; rendering = null }
                }
            }
        }

        private suspend fun buildPages(key: RenderKey): Pages {
            var day: Bitmap? = null
            var week: Bitmap? = null
            var both: Bitmap? = null
            try {
                currentCoroutineContext().ensureActive()
                day = WallpaperPainter.renderPage(key.data, key.width, key.height, filesDir, TaskList.DAY, key.date)
                currentCoroutineContext().ensureActive()
                week = WallpaperPainter.renderPage(key.data, key.width, key.height, filesDir, TaskList.WEEK, key.date)
                currentCoroutineContext().ensureActive()
                both = WallpaperPainter.render(key.data.copy(design = key.data.design.copy(wallpaperLayout = WallpaperLayout.DAY_WEEK)),
                    key.width, key.height, filesDir, key.date)
                currentCoroutineContext().ensureActive()
                return Pages(key, day, week, both)
            } catch (e: Throwable) {
                day?.recycle(); week?.recycle(); both?.recycle()
                throw e
            }
        }

        private fun drawFrame() {
            if (destroyed || !visible || !surfaceReady || !surfaceHolder.surface.isValid) return
            val canvas = try { surfaceHolder.lockHardwareCanvas() }
                catch (_: RuntimeException) { try { surfaceHolder.lockCanvas() } catch (_: RuntimeException) { null } } ?: return
            try {
                canvas.drawColor(backgroundColor(currentData))
                val cached = pages ?: return
                val lockOnly = Build.VERSION.SDK_INT >= 34 && wallpaperFlags == WallpaperManager.FLAG_LOCK
                val frame = if (lockOnly) null else offsets.frame
                if (frame == null) {
                    canvas.drawBitmap(cached.both, null, RectF(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat()), bitmapPaint)
                } else drawPages(canvas, cached, frame)
            } finally {
                runCatching { surfaceHolder.unlockCanvasAndPost(canvas) }
            }
        }

        private fun drawPages(canvas: Canvas, cached: Pages, frame: SwipeWallpaperFrame) {
            val width = canvas.width.toFloat()
            val height = canvas.height.toFloat()
            val shift = width * frame.progress
            canvas.drawBitmap(cached.forList(frame.first), null, RectF(-shift, 0f, width - shift, height), bitmapPaint)
            if (frame.progress > 0f) canvas.drawBitmap(cached.forList(frame.next), null,
                RectF(width - shift, 0f, 2 * width - shift, height), bitmapPaint)
        }
    }

    private fun backgroundColor(data: AppData?): Int = if (data?.design?.wallpaperStyle == WallpaperStyle.EDITORIAL)
        data.design.palette.background.toInt() else Color.BLACK
}
