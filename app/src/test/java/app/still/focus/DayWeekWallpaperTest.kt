package app.still.focus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DayWeekWallpaperTest {
    private val today = LocalDate.of(2026, 11, 4)
    private val files get() = ApplicationProvider.getApplicationContext<Context>().filesDir

    private fun data(style: WallpaperStyle) = AppData(
        tasks = listOf(
            Task(id = "day", title = "Write the first page", list = TaskList.DAY),
            Task(id = "day-done", title = "Already handled", done = true, list = TaskList.DAY),
            Task(id = "week", title = "Plan a weekend outside", list = TaskList.WEEK),
        ),
        design = Design(wallpaperStyle = style, showDate = false),
        onboarded = true,
    )

    @Test fun singleListContentAndProgressIgnoreChangesToTheOtherList() {
        for (style in WallpaperStyle.entries) for (list in TaskList.entries) {
            val original = data(style).let { it.copy(design = it.design.copy(wallpaperList = list)) }
            val otherChanged = original.copy(tasks = original.tasks.map {
                if (it.list != list) it.copy(title = "Completely different work", done = !it.done) else it
            } + Task(id = "another", title = "Another unrelated task", list = if (list == TaskList.DAY) TaskList.WEEK else TaskList.DAY))
            val selectedChanged = original.copy(tasks = original.tasks.map {
                if (it.list == list) it.copy(title = "Replace this visible title") else it
            })
            val images = listOf(original, otherChanged, selectedChanged).map { WallpaperPainter.render(it, 360, 780, files, today) }
            try {
                assertTrue("$style/$list leaked another list's title or progress", images[0].sameAs(images[1]))
                assertFalse("$style/$list failed to display its selected list", images[0].sameAs(images[2]))
            } finally { images.forEach(Bitmap::recycle) }
        }
    }

    @Test fun splitListEditsStayInTheirOwnHalfAndPrivateNotesDoNotAffectPixels() {
        for (style in WallpaperStyle.entries) {
            val original = data(style).let { it.copy(design = it.design.copy(wallpaperLayout = WallpaperLayout.DAY_WEEK)) }
            val weekChanged = original.copy(tasks = original.tasks.map {
                if (it.list == TaskList.WEEK) it.copy(title = "Finish the weekly plan", done = true) else it
            })
            val dayChanged = original.copy(tasks = original.tasks.map {
                if (it.list == TaskList.DAY) it.copy(title = "A different daily priority") else it
            })
            val notesChanged = original.copy(tasks = original.tasks.map { it.copy(note = "PRIVATE NOTES MUST NEVER BE RENDERED") })
            val images = listOf(original, weekChanged, dayChanged, notesChanged).map { WallpaperPainter.render(it, 360, 780, files, today) }
            try {
                assertArrayEquals("Weekly edits changed the daily half", region(images[0], 0, 400), region(images[1], 0, 400))
                assertFalse("Weekly edits were not rendered", region(images[0], 420, 780).contentEquals(region(images[1], 420, 780)))
                assertArrayEquals("Daily edits changed the weekly half", region(images[0], 420, 780), region(images[2], 420, 780))
                assertFalse("Daily edits were not rendered", region(images[0], 0, 400).contentEquals(region(images[2], 0, 400)))
                assertTrue("Private notes changed the wallpaper", images[0].sameAs(images[3]))
                assertTrue("Split wallpaper contains chromatic pixels", region(images[0], 0, 780).all {
                    Color.red(it) == Color.green(it) && Color.green(it) == Color.blue(it)
                })
            } finally { images.forEach(Bitmap::recycle) }
        }
    }

    @Test fun longTitlesAndLargeTextCannotEscapeTheirSectionOnAShortCanvas() {
        val original = data(WallpaperStyle.FOCUS).copy(
            tasks = List(40) { index -> Task(id = "task-$index", title = "A long 日本語 task title that must remain bounded ".repeat(4).take(160),
                list = if (index % 2 == 0) TaskList.DAY else TaskList.WEEK) },
            design = Design(wallpaperStyle = WallpaperStyle.FOCUS, wallpaperLayout = WallpaperLayout.DAY_WEEK,
                textScale = 1.3f, showDate = false, showProgress = false),
        )
        val image = WallpaperPainter.render(original, 360, 468, files, today)
        try {
            assertTrue("Daily section is empty", region(image, 104, 229).count { it != Color.BLACK } > 25)
            assertTrue("Weekly section is empty", region(image, 259, 425).count { it != Color.BLACK } > 25)
            for ((top, bottom) in listOf(234 to 241, 251 to 255, 436 to 468)) {
                assertTrue("Task or overflow text escaped a section", region(image, top, bottom).all { it == Color.BLACK })
            }
        } finally { image.recycle() }
    }

    @Test fun staticSwipeExportUsesTheSameTwoListFallbackAsSplitLayout() {
        val original = data(WallpaperStyle.FOCUS)
        val split = WallpaperPainter.render(original.copy(design = original.design.copy(wallpaperLayout = WallpaperLayout.DAY_WEEK)), 360, 780, files, today)
        val swipe = WallpaperPainter.render(original.copy(design = original.design.copy(wallpaperLayout = WallpaperLayout.SWIPE)), 360, 780, files, today)
        try { assertTrue("A static swipe export lost one list", split.sameAs(swipe)) }
        finally { split.recycle(); swipe.recycle() }
    }

    @Test fun livePagesIdentifyTheirListEvenWhenTaskTitlesMatch() {
        for (style in WallpaperStyle.entries) {
            val original = data(style).copy(tasks = listOf(
                Task(id = "day", title = "Make time for this", list = TaskList.DAY),
                Task(id = "week", title = "Make time for this", list = TaskList.WEEK),
            ), design = Design(wallpaperStyle = style, wallpaperLayout = WallpaperLayout.SWIPE, wallpaperList = TaskList.WEEK, showDate = false))
            val day = WallpaperPainter.renderPage(original, 360, 780, files, TaskList.DAY, today)
            val week = WallpaperPainter.renderPage(original, 360, 780, files, TaskList.WEEK, today)
            try {
                assertFalse("Live pages do not identify Today/This week", region(day, 145, 180).contentEquals(region(week, 145, 180)))
                assertArrayEquals("Matching tasks rendered as different list content", region(day, 190, 780), region(week, 190, 780))
            } finally { day.recycle(); week.recycle() }
        }
    }

    private fun region(image: Bitmap, top: Int, bottom: Int) = IntArray(image.width * (bottom - top)).also {
        image.getPixels(it, 0, image.width, 0, top, image.width, bottom - top)
    }
}
