package app.still.focus

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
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
class StillCoreTest {
    private fun data() = AppData(tasks = listOf(
        Task(id = "a", title = "Café — write 日本語", note = "Private note\nAnother line", focus = true, due = "2026-10-21"),
        Task(id = "b", title = "Walk", done = true),
    ), design = Design(palette = Palette.INK, artwork = Artwork.ORBIT, heading = "A gentle day.", photo = "photo-abcd.jpg"),
        onboarded = true, systemWallpaperId = 42, lockWallpaperId = 43, lastApplied = 123, appliedSignature = "hash")

    @Test fun localRoundTripPreservesTaskNotesUnicodeAndWallpaperOwnership() {
        assertEquals(data(), DataCodec.decode(DataCodec.encode(data())))
    }
    @Test fun portableBackupStripsPhotoAndWallpaperOwnership() {
        val restored = DataCodec.decode(DataCodec.encode(data(), backup = true), backup = true)
        assertEquals(data().tasks, restored.tasks)
        assertEquals("", restored.design.photo)
        assertEquals(0, restored.systemWallpaperId)
        assertEquals(0, restored.lockWallpaperId)
        assertEquals(0L, restored.lastApplied)
        assertEquals("", restored.appliedSignature)
        assertTrue(restored.onboarded)
    }
    @Test fun importedOwnershipCannotReconnectToAnUnrelatedWallpaper() {
        val restored = DataCodec.decode(DataCodec.encode(data()), backup = true)
        assertEquals(0, restored.systemWallpaperId)
        assertEquals(0, restored.lockWallpaperId)
        assertEquals("", restored.design.photo)
    }
    @Test fun duplicateTaskIdsAreRejected() {
        val r = JSONObject(DataCodec.encode(data()))
        r.getJSONArray("tasks").getJSONObject(1).put("id", "a")
        assertThrows(IllegalArgumentException::class.java) { DataCodec.decode(r.toString()) }
    }
    @Test fun unsupportedBackupDoesNotSilentlyBecomeAnEmptyList() {
        assertThrows(IllegalArgumentException::class.java) { DataCodec.decode("{\"format\":\"other\",\"version\":1}") }
        val r = JSONObject(DataCodec.encode(data())).put("version", 7)
        assertThrows(IllegalArgumentException::class.java) { DataCodec.decode(r.toString()) }
    }
    @Test fun blankAndOversizedTitlesAreRejected() {
        for (title in listOf("  ", "x".repeat(161))) {
            val r = JSONObject(DataCodec.encode(data()))
            r.getJSONArray("tasks").getJSONObject(0).put("title", title)
            assertThrows(IllegalArgumentException::class.java) { DataCodec.decode(r.toString()) }
        }
    }
    @Test fun malformedDueDatesAreRejected() {
        val r = JSONObject(DataCodec.encode(data()))
        r.getJSONArray("tasks").getJSONObject(0).put("due", "2026-99-99")
        assertThrows(IllegalArgumentException::class.java) { DataCodec.decode(r.toString()) }
    }
    @Test fun largeAndOverpopulatedBackupsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { DataCodec.decode(" ".repeat(DataCodec.MAX_BACKUP_BYTES+1)) }
        val tasks = JSONArray()
        repeat(501) { tasks.put(JSONObject().put("id", "$it").put("title", "Task")) }
        val r = JSONObject(DataCodec.encode(data())).put("tasks", tasks)
        assertThrows(IllegalArgumentException::class.java) { DataCodec.decode(r.toString()) }
    }
    @Test fun unknownThemeAndUnsafePhotoPathHaveSafeDefaults() {
        val r = JSONObject(DataCodec.encode(data()))
        r.getJSONObject("design").put("palette", "FUTURE").put("photo", "../../secret.jpg").put("placement", 999).put("textScale", -10)
        val restored = DataCodec.decode(r.toString())
        assertEquals(Palette.OAT, restored.design.palette)
        assertEquals("", restored.design.photo)
        assertEquals(.60f, restored.design.placement)
        assertEquals(.8f, restored.design.textScale)
    }
    @Test fun todayIncludesOverdueButNotFutureOrUndatedTasks() {
        val today = LocalDate.of(2026,10,21)
        val tasks = listOf(Task(title="old",due="2026-10-20"), Task(title="now",due="2026-10-21"), Task(title="later",due="2026-10-22"), Task(title="anytime"))
        assertEquals(listOf("old","now"), visibleTasks(tasks,TaskFilter.TODAY,today).map { it.title })
    }
    @Test fun focusedTasksKeepManualOrderAndCompletedTasksFollowPendingOnes() {
        val tasks = listOf(Task(title="normal"),Task(title="done focus",focus=true,done=true),Task(title="focus one",focus=true),Task(title="focus two",focus=true))
        val d = AppData(tasks = tasks, design=Design(showCompleted=true))
        assertEquals(listOf("focus one","focus two","normal","done focus"),wallpaperTasks(d).map { it.title })
        assertEquals(listOf("focus one","focus two"),wallpaperTasks(d.copy(design=Design(focusOnly=true))).map { it.title })
    }
    @Test fun completingEveryTaskLeavesAValidEmptyWallpaperList() {
        assertTrue(wallpaperTasks(AppData(tasks=listOf(Task(title="done",done=true)))).isEmpty())
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun everyPaletteAndLayoutRendersRealPixelsWithoutMutatingTasks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = data()
        for (palette in Palette.entries) for (art in Artwork.entries) {
            val bitmap = WallpaperPainter.render(original.copy(design=original.design.copy(palette=palette,artwork=art,photo="")),360,780,context.filesDir)
            assertEquals(360,bitmap.width); assertEquals(780,bitmap.height)
            assertEquals(palette.background.toInt(),bitmap.getPixel(0,0))
            var changes=0
            for (y in 0 until 780 step 4) for (x in 0 until 360 step 4) {
                val pixel = bitmap.getPixel(x,y)
                assertEquals("Color leaked from legacy palette $palette", android.graphics.Color.red(pixel), android.graphics.Color.green(pixel))
                assertEquals("Color leaked from legacy palette $palette", android.graphics.Color.green(pixel), android.graphics.Color.blue(pixel))
                if(pixel!=palette.background.toInt()) changes++
            }
            assertTrue("No visible content: $palette/$art",changes>100)
            bitmap.recycle()
        }
        assertEquals(original.tasks,data().tasks)
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun extremeContentEmptyListsAndMissingPhotosStillRender() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        for (tasks in listOf(emptyList(), List(30) { Task(title="A very long 日本語 task ".repeat(6), done=it%2==0) })) {
            val bitmap=WallpaperPainter.render(AppData(tasks=tasks, design=Design(placement=.60f,textScale=1.3f,showCompleted=true,photo="photo-missing.jpg")),360,540,context.filesDir)
            assertEquals(540,bitmap.height); bitmap.recycle()
        }
    }
    @Test fun exportDimensionsHaveExplicitMemoryLimits() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        assertThrows(IllegalArgumentException::class.java) { WallpaperPainter.render(data(),10000,10000,context.filesDir) }
    }
}
