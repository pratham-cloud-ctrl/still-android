package app.still.focus

import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** One renderer for the preview, image export, and actual system wallpaper. */
object WallpaperPainter {
    // Bump when pixel output changes without a design edit; ownership-aware sync refreshes installed wallpapers.
    const val RENDER_REVISION = 3

    fun render(data: AppData, width: Int, height: Int, files: File, today: LocalDate = LocalDate.now()): Bitmap {
        require(width in 1..2160 && height in 1..3840)
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            draw(Canvas(it), data, width.toFloat(), height.toFloat(), files, today)
        }
    }

    /** Live pages share the image renderer but always identify the list being shown. */
    fun renderPage(data: AppData, width: Int, height: Int, files: File, list: TaskList, today: LocalDate = LocalDate.now()): Bitmap {
        require(width in 1..2160 && height in 1..3840)
        val scoped = data.copy(design = data.design.copy(wallpaperLayout = WallpaperLayout.SINGLE, wallpaperList = list))
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            draw(Canvas(it), scoped, width.toFloat(), height.toFloat(), files, today, pageLabel = true)
        }
    }

    private fun draw(c: Canvas, data: AppData, w: Float, h: Float, files: File, today: LocalDate, pageLabel: Boolean = false) {
        val d = data.design
        if (d.wallpaperLayout != WallpaperLayout.SINGLE) {
            drawDayWeek(c, data, w, h, files, today)
            return
        }
        if (d.wallpaperStyle == WallpaperStyle.FOCUS) {
            drawFocus(c, data, w, h, today, pageLabel)
            return
        }
        val theme = d.palette
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ink = theme.ink.toInt()
        val listTasks = tasksForList(data, d.wallpaperList)
        drawEditorialBackground(c, d, w, h, files)
        val left = w*.10f
        val contentWidth = w*.80f
        val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent.toInt(); textSize = w*.024f; letterSpacing = .12f
            typeface = StillFonts.sans
        }
        var y = h*d.placement
        if (pageLabel) {
            label.textSize = min(w * .024f, h * .025f)
            val captionY = min(h * .20f, y - label.fontSpacing - min(w * .02f, h * .01f))
            block(c, pageCaption(d, today), label, left, captionY, contentWidth, 1)
            label.textSize = w * .024f
        }
        if (d.wallpaperList == TaskList.WEEK && !pageLabel) {
            c.drawText("THIS WEEK", left, y, label); y += w*.065f
        }
        if (d.showDate && !pageLabel) {
            val date = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())).uppercase(Locale.getDefault())
            c.drawText(date, left, y, label); y += w*.095f
        }
        val headline = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink; textSize = w*.088f*d.textScale
            typeface = if (d.serif) StillFonts.serif else StillFonts.sans
        }
        y += block(c, d.heading.ifBlank { "A little more clarity." }, headline, left, y, contentWidth, 2)
        y += w*.065f
        val tasks = wallpaperTasks(data)
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink; textSize = w*.035f*d.textScale; typeface = StillFonts.sans
        }
        val maxY = h*.84f
        var drawn = 0
        if (tasks.isEmpty()) {
            body.alpha = 170
            block(c, if (listTasks.isNotEmpty() && listTasks.all { it.done }) "All done. Enjoy the space." else "Room for your next good thing.", body, left, y, contentWidth, 2)
        } else for (task in tasks.take(8)) {
            val rowHeight = layout(task.title, body, (contentWidth-w*.07f).toInt(), 2).height.toFloat() + w*.047f
            if (y + rowHeight > maxY) break
            p.color = if (task.focus) theme.accent.toInt() else ink
            p.alpha = if (task.done) 100 else 180
            p.style = Paint.Style.STROKE; p.strokeWidth = w*.002f
            val cy = y+body.textSize*.57f
            c.drawCircle(left+w*.012f, cy, w*.0105f, p)
            if (task.done) {
                c.drawLine(left+w*.005f, cy, left+w*.011f, cy+w*.005f, p)
                c.drawLine(left+w*.011f, cy+w*.005f, left+w*.020f, cy-w*.007f, p)
            }
            p.style = Paint.Style.FILL; p.alpha = 255
            body.alpha = if (task.done) 105 else 255
            body.isStrikeThruText = task.done
            block(c, task.title, body, left+w*.055f, y, contentWidth-w*.055f, 2)
            y += rowHeight; drawn++
        }
        if (tasks.size > drawn && tasks.isNotEmpty()) {
            label.letterSpacing = .02f; label.alpha = 180
            c.drawText("+ ${tasks.size-drawn} more in Still", left, min(y+w*.02f, h*.89f), label)
        }
        if (d.showProgress && listTasks.isNotEmpty()) {
            val complete = listTasks.count { it.done }
            label.letterSpacing = .08f; label.alpha = 180
            c.drawText("$complete OF ${listTasks.size} COMPLETE", left, h*.925f, label)
            p.color = ink; p.alpha = 30
            c.drawRoundRect(left, h*.94f, left+contentWidth, h*.9415f, w*.002f, w*.002f, p)
            if (complete > 0) {
                p.color = theme.accent.toInt(); p.alpha = 220
                c.drawRoundRect(left, h*.94f, left+contentWidth*complete/listTasks.size, h*.9415f, w*.002f, w*.002f, p)
            }
        }
    }

    private fun drawEditorialBackground(c: Canvas, d: Design, w: Float, h: Float, files: File) {
        val theme = d.palette
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(theme.background.toInt())
        if (d.photo.isNotEmpty()) {
            val photo = BitmapFactory.decodeFile(File(files, d.photo).path)
            if (photo != null) {
                val scale = max(w / photo.width, h / photo.height)
                val pw = photo.width * scale; val ph = photo.height * scale
                // Convert only the rendered image; the original private photo remains untouched.
                val photoPaint = Paint(p).apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                c.drawBitmap(photo, null, RectF((w-pw)/2, (h-ph)/2, (w+pw)/2, (h+ph)/2), photoPaint)
                photo.recycle()
                p.color = theme.background.toInt(); p.alpha = 222
                c.drawRect(0f, 0f, w, h, p); p.alpha = 255
            }
        } else {
            p.color = theme.shape.toInt()
            when (d.artwork) {
                Artwork.HORIZON -> {
                    p.alpha = 100
                    c.drawCircle(w*.94f, h*.84f, w*.73f, p)
                    p.alpha = 75
                    c.drawCircle(w*.04f, h*1.04f, w*.86f, p)
                    p.alpha = 255
                }
                Artwork.ORBIT -> {
                    p.style = Paint.Style.STROKE; p.strokeWidth = w*.003f; p.alpha = 150
                    for (i in 0..3) c.drawCircle(w*.82f, h*.79f, w*(.37f+i*.09f), p)
                    p.style = Paint.Style.FILL; p.alpha = 255
                    c.drawCircle(w*.77f, h*.12f, w*.019f, p)
                }
                Artwork.PAPER -> {
                    p.alpha = 70; p.strokeWidth = max(1f, w*.001f)
                    var y = h*.12f
                    while (y < h*.94f) { c.drawLine(w*.08f, y, w*.92f, y, p); y += w*.088f }
                    p.alpha = 255
                }
            }
        }
    }

    /** A static, launcher-independent fallback: each list owns its own bounded region. */
    private fun drawDayWeek(c: Canvas, data: AppData, w: Float, h: Float, files: File, today: LocalDate) {
        val d = data.design
        val focus = d.wallpaperStyle == WallpaperStyle.FOCUS
        if (focus) c.drawColor(Color.BLACK) else drawEditorialBackground(c, d, w, h, files)
        val ink = if (focus) Color.WHITE else d.palette.ink.toInt()
        val muted = if (focus) Color.rgb(176, 176, 176) else ink
        val left = w * .08f
        val width = w * .84f
        val header = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = min(w * .070f, h * .060f)
            typeface = if (!focus && d.serif) StillFonts.serif else Typeface.create(StillFonts.sans, Typeface.BOLD)
        }
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = min(w * .047f, h * .045f) * d.textScale
            typeface = StillFonts.sans
        }
        val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = min(w * .025f, h * .025f)
            typeface = StillFonts.sans
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (d.showDate) {
            val date = today.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())).uppercase(Locale.getDefault())
            block(c, date, footer, left, h * .16f, width, 1)
        }
        fun section(list: TaskList, top: Float, bottom: Float) {
            val source = tasksForList(data, list)
            val scoped = data.copy(design = d.copy(wallpaperList = list))
            val tasks = if (focus) focusTasks(source, today).filter { !d.focusOnly || it.focus } else wallpaperTasks(scoped)
            val rowGap = min(w * .030f, h * .025f)
            val footerTop = bottom - footer.fontSpacing
            val bodyBottom = footerTop - rowGap
            c.save()
            c.clipRect(left, top, left + width, bottom)
            val title = if (list == TaskList.DAY) "TODAY" else "THIS WEEK"
            c.drawText(title, left, top - header.ascent(), header)
            var y = top + header.fontSpacing + min(w * .035f, h * .025f)
            var shown = 0
            if (tasks.isEmpty()) {
                val message = when {
                    source.isNotEmpty() && source.all { it.done } -> "All done. Enjoy the space."
                    d.focusOnly -> "Star a task to put it here."
                    list == TaskList.DAY -> "Make room for what matters today."
                    else -> "A little room for the week ahead."
                }
                body.alpha = 175
                c.save()
                c.clipRect(left, y, left + width, max(y, bodyBottom))
                block(c, message, body, left, y, width, 2)
                c.restore()
                body.alpha = 255
            } else {
                val checkbox = min(w * .022f, body.textSize * .55f)
                val textLeft = left + checkbox * 2f
                val textWidth = width - checkbox * 2f
                for (task in tasks.take(4)) {
                    val textHeight = layout(task.title, body, textWidth.toInt(), 2).height.toFloat()
                    if (y + textHeight > bodyBottom) break
                    body.alpha = if (task.done) 110 else 255
                    body.isStrikeThruText = task.done
                    paint.color = ink
                    paint.alpha = if (task.done) 110 else 210
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = max(1f, w * .002f)
                    val cy = y + body.textSize * .57f
                    val cx = left + checkbox * .55f
                    val radius = checkbox * .45f
                    c.drawCircle(cx, cy, radius, paint)
                    if (task.done) {
                        c.drawLine(cx - radius * .55f, cy, cx - radius * .05f, cy + radius * .45f, paint)
                        c.drawLine(cx - radius * .05f, cy + radius * .45f, cx + radius * .65f, cy - radius * .45f, paint)
                    }
                    block(c, task.title, body, textLeft, y, textWidth, 2)
                    y += textHeight + rowGap
                    shown++
                }
                body.alpha = 255
                body.isStrikeThruText = false
            }
            val caption = buildList {
                if (tasks.size > shown) add("+ ${tasks.size - shown} more in Still")
                if (d.showProgress && source.isNotEmpty()) add("${source.count { it.done }} / ${source.size} done")
            }.joinToString("  ·  ")
            if (caption.isNotEmpty()) block(c, caption, footer, left, footerTop, width, 1)
            c.restore()
        }
        section(TaskList.DAY, h * .22f, h * .49f)
        section(TaskList.WEEK, h * .55f, h * .91f)
        paint.color = ink
        paint.alpha = 65
        paint.style = Paint.Style.FILL
        c.drawRect(left, h * .52f, left + width, h * .52f + max(1f, w * .002f), paint)
    }

    /** A task-first composition: no photo, decorative artwork, or private note is read here. */
    private fun drawFocus(c: Canvas, data: AppData, w: Float, h: Float, today: LocalDate, pageLabel: Boolean) {
        val black = Color.BLACK
        val white = Color.WHITE
        val accent = Color.WHITE
        val muted = Color.rgb(176, 176, 176)
        c.drawColor(black)
        val d = data.design
        val listTasks = tasksForList(data, d.wallpaperList)
        val left = w * .08f
        val width = w * .84f
        val top = h * d.placement.coerceIn(.22f, .60f)
        val bottom = h * .865f
        val all = focusTasks(listTasks, today).filter { !d.focusOnly || it.focus }
        val pending = all.take(3)
        val primary = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white; typeface = Typeface.create(StillFonts.sans, Typeface.BOLD)
        }
        val secondary = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white; typeface = StillFonts.sans
        }
        val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent; typeface = Typeface.create(StillFonts.sans, Typeface.BOLD); letterSpacing = .12f
        }
        val meta = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted; typeface = StillFonts.sans
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun sizes(scale: Float) {
            primary.textSize = w * .112f * d.textScale * scale
            secondary.textSize = w * .051f * d.textScale * scale
            label.textSize = w * .024f * scale
            meta.textSize = w * .027f * scale
        }
        fun dueLabel(task: Task): String = when {
            task.due.isBlank() -> if (task.focus) "IN FOCUS" else ""
            task.due < today.toString() -> "OVERDUE"
            task.due == today.toString() -> "DUE TODAY"
            else -> runCatching { "DUE ${LocalDate.parse(task.due).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())).uppercase(Locale.getDefault())}" }.getOrDefault("")
        }
        fun rowHeight(task: Task, index: Int, scale: Float): Float {
            val body = if (index == 0) primary else secondary
            val textHeight = layout(task.title, body, width.toInt(), if (index == 0) 3 else 2).height
            val metadata = if (dueLabel(task).isNotEmpty()) meta.fontSpacing + w * .018f * scale else 0f
            return label.fontSpacing + w * .025f * scale + textHeight + metadata + w * .055f * scale
        }
        // Retain readable type and declare overflow instead of squeezing every task into a short canvas.
        var scale = 1f
        var shown = pending.size
        while (true) {
            sizes(scale)
            val needed = pending.take(shown).mapIndexed { index, task -> rowHeight(task, index, scale) }.sum()
            if (needed <= bottom - top || shown == 0) break
            if (scale > .73f) scale = (scale - .07f).coerceAtLeast(.72f) else shown--
        }
        c.save()
        c.clipRect(left, top, left + width, bottom)
        var y = top
        if (pending.isEmpty()) {
            sizes(1f)
            label.textSize = w * .028f
            c.drawText(if (listTasks.isNotEmpty() && listTasks.all { it.done }) "ALL CLEAR" else "MAKE IT COUNT", left, y - label.ascent(), label)
            y += label.fontSpacing + w * .06f
            val message = if (listTasks.isNotEmpty() && listTasks.all { it.done }) "Done.\nGo live." else if (d.focusOnly) "Choose what\ngets your focus." else "What matters\nnext?"
            var messageScale = 1f
            while (layout(message, primary, width.toInt(), 3).height > bottom-y && messageScale > .5f) {
                messageScale -= .07f
                primary.textSize = w * .112f * d.textScale * messageScale
            }
            block(c, message, primary, left, y, width, 3)
        } else {
            pending.take(shown).forEachIndexed { index, task ->
                val taskPaint = if (index == 0) primary else secondary
                c.drawText(if (index == 0) "01 / NOW" else "0${index + 1} / NEXT", left, y - label.ascent(), label)
                y += label.fontSpacing + w * .025f * scale
                y += block(c, task.title, taskPaint, left, y, width, if (index == 0) 3 else 2)
                val due = dueLabel(task)
                if (due.isNotEmpty()) {
                    y += w * .018f * scale
                    c.drawText(due, left, y - meta.ascent(), meta)
                    y += meta.fontSpacing
                }
                y += w * .028f * scale
                paint.color = if (index == 0) accent else Color.rgb(64, 64, 64)
                c.drawRect(left, y, left + width, y + if (index == 0) w * .006f else max(1f, w * .002f), paint)
                y += w * .027f * scale
            }
        }
        c.restore()
        // The footer owns a separate region so extreme titles cannot cover the progress or overflow count.
        val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted; textSize = if (pageLabel) min(w * .024f, h * .025f) else w * .024f; typeface = StillFonts.sans
        }
        if (pageLabel) {
            val captionY = min(h * .20f, top - footer.fontSpacing - min(w * .02f, h * .01f))
            block(c, pageCaption(d, today), footer, left, captionY, width, 1)
        }
        else if (d.wallpaperList == TaskList.WEEK) block(c, "THIS WEEK", footer, left, h * .12f, width, 1)
        if (all.size > shown) block(c, "+ ${all.size - shown} more in Still", footer, left, h * .88f, width, 1)
        if (d.showDate && !pageLabel) {
            val date = today.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())).uppercase(Locale.getDefault())
            block(c, date, footer, left, h * .16f, width, 1)
        }
        if (d.showProgress && listTasks.isNotEmpty()) {
            val complete = listTasks.count { it.done }
            footer.color = accent
            c.drawText("$complete / ${listTasks.size} DONE", left, h * .94f, footer)
            paint.color = Color.rgb(64, 64, 64)
            c.drawRect(left, h * .956f, left + width, h * .960f, paint)
            if (complete > 0) {
                paint.color = accent
                c.drawRect(left, h * .956f, left + width * complete / listTasks.size, h * .960f, paint)
            }
        }
    }

    private fun pageCaption(design: Design, today: LocalDate): String {
        val title = if (design.wallpaperList == TaskList.DAY) "TODAY" else "THIS WEEK"
        if (!design.showDate) return title
        val date = today.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())).uppercase(Locale.getDefault())
        return "$title  ·  $date"
    }

    private fun layout(text: String, paint: TextPaint, width: Int, lines: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false)
            .setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).setLineSpacing(paint.textSize*.12f, 1f).build()

    private fun block(c: Canvas, text: String, paint: TextPaint, x: Float, y: Float, width: Float, lines: Int): Float {
        val l = layout(text, paint, width.toInt(), lines)
        c.save(); c.translate(x, y); l.draw(c); c.restore()
        return l.height.toFloat()
    }
}
