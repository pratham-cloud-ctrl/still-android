package app.still.focus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MonochromeWallpaperTest {
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun colorPhotosRenderInGrayscaleWithoutRewritingThePrivateOriginal() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.filesDir, "photo-aabbcc.jpg")
        val original = Bitmap.createBitmap(60, 60, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(original)
        val brush = Paint()
        listOf(Color.RED, Color.GREEN, Color.BLUE).forEachIndexed { index, color ->
            brush.color = color
            canvas.drawRect(index * 20f, 0f, (index + 1) * 20f, 60f, brush)
        }
        file.outputStream().use { assertTrue(original.compress(Bitmap.CompressFormat.JPEG, 100, it)) }
        original.recycle()
        val bytesBefore = file.readBytes()
        val decoded = BitmapFactory.decodeFile(file.path)
        assertNotEquals(Color.red(decoded.getPixel(5, 5)), Color.green(decoded.getPixel(5, 5)))
        decoded.recycle()
        try {
            for (palette in listOf(Palette.OAT, Palette.INK)) {
                val data = AppData(tasks = listOf(Task(title = "A visible priority", focus = true)),
                    design = Design(palette = palette, photo = file.name), onboarded = true)
                val today = LocalDate.of(2026, 10, 28)
                val image = WallpaperPainter.render(data, 120, 260, context.filesDir, today)
                val plain = WallpaperPainter.render(data.copy(design = data.design.copy(photo = "")), 120, 260, context.filesDir, today)
                assertFalse("The photo was discarded instead of rendered", image.sameAs(plain))
                val pixels = IntArray(image.width * image.height)
                image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
                assertTrue("Photo leaked color into $palette wallpaper", pixels.all {
                    Color.red(it) == Color.green(it) && Color.green(it) == Color.blue(it)
                })
                image.recycle(); plain.recycle()
            }
            assertArrayEquals("Rendering modified the private source photo", bytesBefore, file.readBytes())
        } finally { file.delete() }
    }
}
