package app.still.focus

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assume.assumeTrue
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runners.model.Statement
import java.io.File

class StillDeviceTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    private val emulatorOnly = TestRule { base, _ -> object : Statement() {
        override fun evaluate() {
            assumeTrue("Fixture tests must not replace a personal phone's list", Build.HARDWARE in setOf("ranchu", "goldfish"))
            base.evaluate()
        }
    } }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(emulatorOnly).around(ui)
    private val context get() = ApplicationProvider.getApplicationContext<StillApplication>()
    private val repo get() = context.repository
    private fun editorClosed() {
        try {
            ui.waitUntil(10000) { ui.onAllNodesWithTag("task-title").fetchSemanticsNodes().isEmpty() }
        } catch (e: Throwable) {
            val roots = ui.onAllNodes(isRoot()).fetchSemanticsNodes().size
            val snapshot = (0 until roots).joinToString("\n") { ui.onAllNodes(isRoot())[it].printToString() }
            throw AssertionError("Editor remained open. Saved tasks: ${repo.data.value?.tasks}\n$snapshot", e)
        }
        ui.waitForIdle()
    }

    @Before fun freshList() {
        ui.waitUntil(15000) { repo.data.value != null }
        val reset = java.util.concurrent.atomic.AtomicBoolean(false)
        repo.change(onSuccess = { reset.set(true) }) { AppData(onboarded=true) }
        ui.waitUntil(10000) { reset.get() }
        ui.waitForIdle()
    }

    @Test fun createEditCompleteDeleteAndUndo() {
        ui.onNodeWithTag("add-task").performClick()
        ui.onNodeWithTag("task-title").performTextInput("Buy fresh flowers")
        ui.onNodeWithTag("task-note").performScrollTo().performTextInput("Keep this note private")
        ui.onNodeWithText("Keep in focus").performScrollTo().performClick()
        ui.onNodeWithTag("save-task").performScrollTo().performClick()
        editorClosed()
        ui.waitUntil(10000) { repo.data.value?.tasks?.size == 1 }
        ui.onNodeWithTag("task-list").performScrollToNode(hasText("Buy fresh flowers"))
        ui.onNodeWithText("Buy fresh flowers").assertIsDisplayed().performClick()
        ui.onNodeWithTag("task-title").performTextReplacement("Pick up fresh flowers")
        ui.onNodeWithTag("save-task").performScrollTo().performClick()
        editorClosed()
        ui.waitUntil(10000) { repo.data.value?.tasks?.firstOrNull()?.title == "Pick up fresh flowers" }
        ui.onNodeWithTag("task-list").performScrollToNode(hasText("Pick up fresh flowers"))
        ui.onNodeWithContentDescription("Complete Pick up fresh flowers").performClick()
        ui.waitUntil(10000) { repo.data.value?.tasks?.firstOrNull()?.done == true }
        ui.onNodeWithText("Pick up fresh flowers").performClick()
        ui.onNodeWithContentDescription("Delete task").performScrollTo().performClick()
        ui.onNodeWithText("Remove task").performClick()
        ui.waitUntil(10000) { repo.data.value?.tasks?.isEmpty() == true }
        ui.waitUntil(10000) { ui.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Undo").performClick()
        ui.waitUntil(10000) { repo.data.value?.tasks?.size == 1 }
        assertEquals("Keep this note private",repo.data.value!!.tasks.first().note)
        assertTrue(repo.data.value!!.tasks.first().focus)
        assertTrue(repo.data.value!!.tasks.first().done)
    }

    @Test fun studioChangesAreSavedAndRealPngExports() {
        repo.change { it.copy(tasks=sampleTasks()) }
        ui.onNodeWithTag("tab-1").performClick()
        ui.onNodeWithTag("studio-list").performScrollToNode(hasContentDescription("Black theme"))
        ui.onNodeWithContentDescription("Black theme").performClick()
        ui.waitUntil(10000) { repo.data.value?.design?.palette == Palette.INK }
        val directory=File(context.cacheDir,"share").apply { mkdirs() }
        val target=File(directory,"test-export.png")
        if(target.exists()) target.delete()
        repo.exportImage(FileProvider.getUriForFile(context,"${context.packageName}.files",target))
        ui.waitUntil(20000) { target.exists() && !repo.busy.value && target.length()>1000 }
        val image=BitmapFactory.decodeFile(target.path)
        assertNotNull(image); assertEquals(1440,image.width); assertTrue(image.height>=1872)
        assertEquals(Palette.INK.background.toInt(),image.getPixel(0,0)); image.recycle()
        val saved=DataCodec.decode(File(context.filesDir,"still.json").readText())
        assertEquals(Palette.INK,saved.design.palette)
    }

    @Test fun wallpaperAppliesSyncsAndPausesAfterExternalReplacement() {
        val manager=WallpaperManager.getInstance(context)
        repo.change { it.copy(tasks=sampleTasks()) }
        ui.waitUntil(10000) { repo.data.value?.tasks?.size==3 }
        ui.onNodeWithTag("task-list").performScrollToNode(hasText("Set wallpaper"))
        ui.onNodeWithText("Set wallpaper").performClick()
        ui.onNodeWithText("Both screens").performClick()
        ui.onNodeWithTag("confirm-wallpaper").performClick()
        ui.waitUntil(25000) { (repo.data.value?.lastApplied ?: 0)>0 && !repo.busy.value }
        val first=repo.data.value!!
        assertEquals(manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM),first.systemWallpaperId)
        assertEquals(manager.getWallpaperId(WallpaperManager.FLAG_LOCK),first.lockWallpaperId)
        assertEquals(Destination.BOTH,first.destination)
        repo.change { it.copy(tasks=it.tasks.mapIndexed { i,t -> if(i==0) t.copy(done=true) else t }) }
        ui.waitUntil(25000) { (repo.data.value?.lastApplied ?: 0)>first.lastApplied }
        val updated=repo.data.value!!
        assertNotEquals(first.appliedSignature,updated.appliedSignature)
        val external=Bitmap.createBitmap(20,40,Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLUE) }
        manager.setBitmap(external,null,false,WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK); external.recycle()
        val externalId=manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
        repo.change { it.copy(tasks=it.tasks+Task(title="Do not overwrite my new wallpaper")) }
        ui.waitUntil(15000) { repo.data.value?.autoSync==false }
        assertEquals(externalId,manager.getWallpaperId(WallpaperManager.FLAG_SYSTEM))
    }

    @Test fun rotationKeepsTheEditingTaskAndUnsavedWords() {
        val original=Task(title="Original title")
        repo.change { it.copy(tasks=listOf(original)) }
        ui.waitUntil(10000) { repo.data.value?.tasks?.size==1 }
        ui.onNodeWithTag("task-list").performScrollToNode(hasText("Original title"))
        ui.onNodeWithText("Original title").performClick()
        ui.onNodeWithTag("task-title").performTextReplacement("Words before rotation")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("task-title").assertTextContains("Words before rotation")
        ui.onNodeWithTag("save-task").performScrollTo().performClick()
        editorClosed()
        ui.waitUntil(10000) { repo.data.value?.tasks?.firstOrNull()?.title=="Words before rotation" }
        assertEquals(1,repo.data.value!!.tasks.size)
        assertEquals(original.id,repo.data.value!!.tasks.first().id)
    }

    @Test fun completedTasksCanBeReopenedAndCancelKeepsSavedWords() {
        val task = Task(title = "A finished priority", done = true)
        repo.change { it.copy(tasks = listOf(task)) }
        ui.waitUntil(10000) { repo.data.value?.tasks == listOf(task) }
        ui.onNodeWithTag("tab-0").assertIsSelected()
        ui.onNodeWithTag("task-list").performScrollToNode(hasContentDescription("Reopen A finished priority"))
        ui.onNodeWithContentDescription("Reopen A finished priority").assertIsOn().performClick()
        ui.waitUntil(10000) { repo.data.value?.tasks?.firstOrNull()?.done == false }
        ui.onNodeWithContentDescription("Complete A finished priority").assertIsOff()
        ui.onNodeWithText("A finished priority").performClick()
        ui.onNodeWithTag("task-title").performTextReplacement("Discard these unsaved words")
        ui.onNodeWithText("Cancel").performClick()
        editorClosed()
        assertEquals("A finished priority", repo.data.value!!.tasks.single().title)
        ui.onNodeWithText("A finished priority").performClick()
        ui.onNodeWithTag("task-title").assertTextContains("A finished priority")
        ui.onNodeWithText("Cancel").performClick()
        editorClosed()
    }

    @Test fun settingRowsToggleOnceAndDestinationCancelDoesNotApply() {
        ui.onNodeWithTag("tab-3").performClick()
        ui.onNodeWithTag("tab-3").assertIsSelected()
        ui.onNodeWithText("Keep wallpaper in sync").performScrollTo().assertIsOn().performClick()
        ui.waitUntil(10000) { repo.data.value?.autoSync == false }
        ui.onNodeWithText("Keep wallpaper in sync").assertIsOff()
        ui.onNodeWithTag("tab-1").performClick()
        ui.onNodeWithTag("studio-list").performScrollToNode(hasTestTag("set-wallpaper"))
        ui.onNodeWithTag("set-wallpaper").performClick()
        ui.onNodeWithText("Both screens").performClick().assertIsSelected()
        ui.onNodeWithText("Home screen").assertIsNotSelected()
        ui.onNodeWithText("Lock screen").assertIsNotSelected()
        ui.onNodeWithText("Cancel").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithTag("confirm-wallpaper").fetchSemanticsNodes().isEmpty() }
        assertEquals(0L, repo.data.value!!.lastApplied)
        assertFalse(repo.data.value!!.autoSync)
    }

    @Test fun backupRestoreRoundTripAndMalformedImportLeaveDataSafe() {
        val initial=sampleTasks()
        repo.change { it.copy(tasks=initial,design=Design(palette=Palette.CLAY)) }
        ui.waitUntil(10000) { repo.data.value?.tasks?.size==3 }
        val directory=File(context.cacheDir,"share").apply { mkdirs() }
        val file=File(directory,"test-backup.json")
        if(file.exists()) file.delete()
        val uri=FileProvider.getUriForFile(context,"${context.packageName}.files",file)
        repo.backup(uri)
        ui.waitUntil(10000) { file.exists() && file.length()>100 && !repo.busy.value }
        repo.change { it.copy(tasks=listOf(Task(title="Temporary task"))) }
        ui.waitUntil(10000) { repo.data.value?.tasks?.size==1 }
        repo.restore(uri)
        ui.waitUntil(10000) { repo.data.value?.tasks?.size==3 && !repo.busy.value }
        assertEquals(initial,repo.data.value!!.tasks)
        assertEquals(Palette.CLAY,repo.data.value!!.design.palette)
        assertEquals(0L,repo.data.value!!.lastApplied)
        val previous=DataCodec.decode(File(context.filesDir,"before-restore.json").readText())
        assertEquals("Temporary task",previous.tasks.first().title)
        val snapshot=repo.data.value!!
        file.writeText("{\"format\":\"unrelated\"}")
        repo.restore(uri)
        ui.waitUntil(10000) { !repo.busy.value }
        Thread.sleep(250)
        assertEquals(snapshot,repo.data.value)
    }

    @Test fun largePhotoIsCopiedDownsampledAndExcludedFromPortableBackup() {
        val directory=File(context.cacheDir,"share").apply { mkdirs() }
        val source=File(directory,"large-photo.png")
        val original=Bitmap.createBitmap(4000,2000,Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.rgb(80,120,90)) }
        source.outputStream().use { assertTrue(original.compress(Bitmap.CompressFormat.PNG,100,it)) }; original.recycle()
        repo.importPhoto(FileProvider.getUriForFile(context,"${context.packageName}.files",source))
        ui.waitUntil(15000) { repo.data.value!!.design.photo.isNotEmpty() && !repo.busy.value }
        val photo=File(context.filesDir,repo.data.value!!.design.photo)
        assertTrue(photo.exists()); assertNotEquals(source.canonicalPath,photo.canonicalPath)
        val decoded=BitmapFactory.decodeFile(photo.path)
        assertTrue(maxOf(decoded.width,decoded.height)<=1920); decoded.recycle()
        assertEquals("",DataCodec.decode(DataCodec.encode(repo.data.value!!,backup=true),backup=true).design.photo)
    }
}
