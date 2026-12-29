package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.content.model3d.VideoFrames
import com.karapp.drawguidance.data.export.DocFormat
import com.karapp.drawguidance.data.images.CbzOptions
import com.karapp.drawguidance.data.images.CmykFormat
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.images.PageAnimExport
import com.karapp.drawguidance.data.images.SaveTarget
import com.karapp.drawguidance.data.images.SavedImageDao
import com.karapp.drawguidance.data.images.SavedImageEntity
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.data.settings.ExportSettingsStore
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel.SaveTab
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun shape(id: String, kind: String, x: Float, y: Float, w: Float, h: Float): Stroke = ShapeFactory.build(
    ShapeLibrary.PREFIX + kind, Offset(x, y), Offset(x + w, y + h), ShapeStyle(strokeColorHex = "#263238", strokeWidth = 3f), id = id, order = 0,
)!!

/** v66 her kayıt Kaydedilenler'e girer (resim, PDF, CBZ, CMYK, SVG/PSD/DXF, canlandırma, zaman atlamalı, animasyon, 3B model). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V66SavingTest {
    @After fun tearDown() = stopKoin()
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val repo by lazy { GlobalContext.get().get<ImagesRepository>() }
    private fun saved() = runBlocking { GlobalContext.get().get<SavedImageDao>().observeAll().first() }

    @Test
    fun everyFormatIsListed() = runBlocking {
        val a = shape("a", "sci.phys.pendulum", 40f, 40f, 300f, 300f); val b = shape("b", "sci.chem.ph_scale", 60f, 100f, 300f, 190f)
        val c = CanvasUi("c", "Not", 400, 400, "#FFFFFF", false, listOf(listOf(a), listOf(b)), 0, 0)
        assertEquals(1, repo.saveCanvasAsImage(c, repo.defaultOptions(c)).size)
        assertEquals(2, repo.saveCanvasAsImage(c, repo.defaultOptions(c).copy(allPages = true)).size)
        repo.exportCmykDocument(c, repo.defaultOptions(c).copy(cmyk = com.karapp.drawguidance.data.print.CmykOptions(), cmykFormat = CmykFormat.TIFF))
        repo.exportCbz(c, CbzOptions("roman"))
        for (f in DocFormat.entries) repo.exportDoc(c, f, "belge")
        val item = PageAnim.item("a", ShapeRegistry.paramModel(a.shape!!.kind)!!, a.shape!!.params.orEmpty())!!
        val pa = repo.exportPageAnim(c, PageAnimExport.Options(side = 240, fps = 10, seconds = 1, items = mapOf(0 to listOf(item)), fileName = "salınım"), progress = {}, cancelled = { false })!!
        assertEquals(240, pa.second.single().saved.width)
        assertNotNull(repo.exportTimeLapse(c, TimeLapse.Options(seconds = 1, format = TimeLapse.Format.GIF, holdSeconds = 0f), "kurulus", progress = {}, cancelled = { false }))
        val frames = c.copy(layers = listOf(Layer("L1", "1"), Layer("L2", "2")), pages = listOf(listOf(a.copy(layerId = "L1"), b.copy(layerId = "L2"))))
        assertNotNull(repo.exportAnimation(frames, AnimationAssist.Settings(), TimeLapse.Format.GIF, 240, "film", progress = {}, cancelled = { false }))
        val glb = java.io.File(context.cacheDir, "kule.glb").apply { writeBytes(ByteArray(64) { 1 }) }
        assertNotNull(repo.saveVideo(glb, "Kule", "model3d:x", "model/gltf-binary", 0, 0))
        val list = saved()
        assertEquals(listOf("CBZ", "DXF", "GIF", "GIF", "GIF", "GLB", "PNG", "PNG", "PNG", "PSD", "SVG", "TIFF"), list.map { it.typeLabel }.sorted())
        for (i in list) {
            assertTrue(i.location, i.sizeBytes > 0)
            assertEquals(i.typeLabel, i.typeLabel in setOf("PNG", "GIF"), i.isImage)
        }
        assertTrue(list.map { it.location }.any { it.endsWith("salınım.gif") } && list.any { it.location.endsWith("kule.glb") })
    }

    /** Kodlayıcı boyutu: hizaya ve en küçük boyuta tamamlanır, hiç küçülmez. */
    @Test
    fun encoderSize() {
        assertEquals(510 to 720, VideoFrames.encoderSize(509, 720, 2, 2, 96, 96)); assertEquals(512 to 720, VideoFrames.encoderSize(508, 720, 16, 16, 96, 96))
        assertEquals(144 to 720, VideoFrames.encoderSize(40, 720, 2, 2, 144, 144)); assertEquals(2 to 2, VideoFrames.encoderSize(1, 1, 1, 1, 1, 1))
    }

    /** Seçilen klasör hatırlanır; izni kalkmışsa ya da varsayılan seçildiyse seçili gelmez. */
    @Test
    fun lastFolder() {
        val store = ExportSettingsStore(context); val f = SaveTarget.Folder("content://com.android.externalstorage.documents/tree/primary%3ACizim", "Cizim")
        assertEquals(SaveTarget.Default, store.lastTarget())
        store.setPickedFolder(f); store.setLastTarget(f)
        assertEquals("izin yok", SaveTarget.Default, store.lastTarget())
        context.contentResolver.takePersistableUriPermission(android.net.Uri.parse(f.treeUri), 3)
        assertEquals(f, ExportSettingsStore(context).lastTarget())
        store.setLastTarget(SaveTarget.Document("content://x", "x")); assertEquals(f, store.lastTarget())
        store.setLastTarget(SaveTarget.Default); assertEquals(SaveTarget.Default, store.lastTarget()); assertEquals(f, store.pickedFolder())
    }
}

/** v66 Kaydet penceresinin uzun sekmeleri telefonda sonuna kadar kayar: Kaydet düğmesi ekranda ve dokunulabilir. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w393dp-h780dp-xhdpi")
class V66SaveSheetUiTest : V33EditorBase() {
    private fun has(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /** Alt pencere ayrı bir Android penceresidir: en üsttekinin resmi. */
    private fun sheet(name: String) {
        val dir = System.getenv("DG_SHOTS")?.takeIf { it.isNotBlank() } ?: return
        repeat(4) { Thread.sleep(80); compose.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }
        compose.runOnUiThread {
            val v = android.view.inspector.WindowInspector.getGlobalWindowViews().last()
            val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
            java.io.File(dir, "$name.png").apply { parentFile?.mkdirs() }.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun saveButtonsAreReachable() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val repo = GlobalContext.get().get<CanvasRepository>(); val c = repo.createCanvas("Ders", 800, 1100, "#FFFFFF", false, kind = CanvasKind.NOTES)
            repo.saveStrokes(c.localId, listOf(listOf(shape("a", "sci.phys.pendulum", 40f, 40f, 300f, 300f))))
        }
        waitForText("Ders"); compose.onNodeWithText("Ders").performClick()
        waitFor { compose.onAllNodesWithTag("drawing_canvas").fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { vm().openUnifiedSave() }
        for ((tab, body, button) in listOf(Triple(SaveTab.PAGE_ANIM, "page_anim", "pa_save"), Triple(SaveTab.TIMELAPSE, "v59_timelapse", "tl_save"), Triple(SaveTab.SVG, "v56_doc_save", "v56_doc_save_button"))) {
            compose.runOnIdle { vm().selectSaveTab(tab) }
            waitFor { has(body) }
            sheet("kaydet-${tab.name.lowercase()}-ust")
            compose.onNodeWithTag("save_location_section").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag(button).performScrollTo().assertIsDisplayed()
            sheet("kaydet-${tab.name.lowercase()}-alt")
        }
        compose.onNodeWithTag("v56_doc_save_button").performClick()
        val dao = GlobalContext.get().get<SavedImageDao>()
        var list = emptyList<SavedImageEntity>()
        waitFor(30_000) { list = runBlocking { dao.observeAll().first() }; list.isNotEmpty() }
        assertEquals("SVG", list.single().typeLabel); assertFalse(list.single().isImage)
        waitFor { !has("v56_doc_save") }
    }
}
