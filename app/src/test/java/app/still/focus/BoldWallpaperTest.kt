package app.still.focus

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BoldWallpaperTest {
    private val today = LocalDate.of(2026, 10, 27)
    private fun data() = AppData(tasks = listOf(
        Task(id = "normal", title = "Review the design", note = "Private details should never appear"),
        Task(id = "star", title = "Ship the important thing", focus = true, due = "2026-10-27"),
        Task(id = "late", title = "Pay the invoice", due = "2026-10-26"),
        Task(id = "done", title = "Already handled", done = true, focus = true),
    ), design = Design(wallpaperStyle = WallpaperStyle.FOCUS), onboarded = true)

    @Test fun focusStyleRoundTripsInLocalAndPortableData() {
        val original = data()
        assertEquals(original, DataCodec.decode(DataCodec.encode(original)))
        assertEquals(WallpaperStyle.FOCUS, DataCodec.decode(DataCodec.encode(original, backup = true), backup = true).design.wallpaperStyle)
    }

    @Test fun oldAndFutureUnknownStylesKeepExistingEditorialAppearance() {
        val json = JSONObject(DataCodec.encode(data()))
        json.getJSONObject("design").remove("wallpaperStyle")
        assertEquals(WallpaperStyle.EDITORIAL, DataCodec.decode(json.toString()).design.wallpaperStyle)
        json.getJSONObject("design").put("wallpaperStyle", "FUTURE_STYLE")
        assertEquals(WallpaperStyle.EDITORIAL, DataCodec.decode(json.toString()).design.wallpaperStyle)
    }

    @Test fun focusOrderingHonorsExplicitStarsThenUrgencyWithStableManualOrder() {
        val tasks = listOf(
            Task(id="normal", title="No date"),
            Task(id="due", title="Today", due=today.toString()),
            Task(id="lateA", title="Earlier in list", due="2026-10-26"),
            Task(id="lateB", title="Later in list", due="2026-10-20"),
            Task(id="futureStar", title="Explicit focus", focus=true, due="2026-12-01"),
            Task(id="done", title="Complete focus", focus=true, done=true),
        )
        val before = tasks.toList()
        assertEquals(listOf("futureStar","lateA","lateB","due","normal"), focusTasks(tasks,today).map { it.id })
        assertEquals(before, tasks)
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun boldDesignProducesHighContrastNativePixels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val image = WallpaperPainter.render(data(),360,780,context.filesDir,today)
        assertEquals(0xFF000000.toInt(),image.getPixel(0,0))
        val pixels=pixels(image)
        assertTrue("No white task typography",pixels.count { it == 0xFFFFFFFF.toInt() } > 100)
        assertTrue("Colored pixels in Focus wallpaper", pixels.all { pixel ->
            android.graphics.Color.red(pixel) == android.graphics.Color.green(pixel) &&
                android.graphics.Color.green(pixel) == android.graphics.Color.blue(pixel)
        })
        image.recycle()
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun privateNotesAndDecorativeControlsCannotChangeTheFocusImage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = data()
        val changed = original.copy(tasks=original.tasks.map { it.copy(note="COMPLETELY DIFFERENT PRIVATE NOTE") },
            design=original.design.copy(palette=Palette.DUSK,artwork=Artwork.ORBIT,photo="photo-missing.jpg",serif=false,heading="Changed heading",showCompleted=true))
        val first=WallpaperPainter.render(original,360,780,context.filesDir,today)
        val second=WallpaperPainter.render(changed,360,780,context.filesDir,today)
        assertArrayEquals(pixels(first),pixels(second))
        first.recycle(); second.recycle()
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun extremeTitlesAndPlacementCannotSpillIntoTheFooter() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val long = data().copy(tasks=List(12) { Task(title="Long 日本語 text for the next important task ".repeat(4).take(160)) },
            design=Design(wallpaperStyle=WallpaperStyle.FOCUS,placement=.60f,textScale=1.3f,showDate=false,showProgress=false))
        val image=WallpaperPainter.render(long,360,468,context.filesDir,today)
        // Body text is clipped before 86.5%; only the explicit overflow label may use 88–91%.
        for (y in (image.height*.92f).toInt() until image.height) for (x in 0 until image.width) {
            assertEquals("Task text escaped the content region",0xFF000000.toInt(),image.getPixel(x,y))
        }
        image.recycle()
        for (tasks in listOf(emptyList(), listOf(Task(title="Done",done=true)))) {
            val empty=WallpaperPainter.render(long.copy(tasks=tasks),360,468,context.filesDir,today)
            assertEquals(360,empty.width); empty.recycle()
        }
    }

    private fun pixels(image: Bitmap) = IntArray(image.width*image.height).also {
        image.getPixels(it,0,image.width,0,0,image.width,image.height)
    }
}
