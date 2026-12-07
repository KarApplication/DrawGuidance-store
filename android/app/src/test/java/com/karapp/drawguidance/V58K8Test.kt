package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.ModelEdit
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.content.model3d.UvMode
import com.karapp.drawguidance.content.model3d.UvPaint
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.ui.screens.sketch3d.SketchEvent
import com.karapp.drawguidance.ui.screens.sketch3d.SketchMode
import com.karapp.drawguidance.ui.screens.sketch3d.SketchTool
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v58 B7 modelin üzerine boyama, OBJ içe aktarma, dokulu GLB dışa aktarma. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V58PaintViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val tex = TextureRepository(db.texture3DDao())

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun vm(): Sketch3DViewModel {
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context, useGallery = false), CanvasAssetStore(db.canvasAssetDao()))
        val vm = Sketch3DViewModel(repo, tex, null, null, images = images)
        idle()
        vm.setViewport(600, 600)
        return vm
    }

    private fun waitIdle(cond: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (!cond() && System.currentTimeMillis() < deadline) { idle(); Thread.sleep(20) }
        idle()
    }

    @Test
    fun paintsOnTheCubeFaceAndUndoes() {
        val vm = vm()
        vm.addPrimitive(PrimitiveKind.CUBE)
        vm.presetView(1)
        val cube = vm.model.value!!.parts.single()
        val c = vm.currentView()!!.project(ModelEdit.worldBounds(cube).center)
        vm.setTool(SketchTool.PAINT)
        vm.setColor(0xFFE53935.toInt())
        vm.setOpacity(1f)
        vm.setSize(30f)
        val id = vm.paintStroke(floatArrayOf(c[0] - 40f, c[1], c[0], c[1], c[0] + 40f, c[1]))
        assertEquals(cube.id, id)
        val painted = vm.model.value!!.parts.single()
        assertEquals(UvMode.MESH, painted.uv)
        val texId = painted.material.texture!!
        assertTrue(texId.startsWith(UvPaint.PREFIX))
        val t = tex.cached(texId)!!
        assertEquals(UvPaint.DEFAULT_SIZE, t.w)
        assertTrue("boyanan pikseller", t.px.count { it == 0xFFE53935.toInt() } > 50)
        // Boyalı yüz çizimde kırmızı
        val f = com.karapp.drawguidance.content.model3d.Renderer.render(vm.model.value!!, vm.currentView()!!,
            com.karapp.drawguidance.content.model3d.RenderOptions(textures = tex::cached, supersample = 1, ground = false, shadow = false))
        val px = f.color[c[1].toInt() * f.width + c[0].toInt()]
        assertTrue("kırmızı: ${Integer.toHexString(px)}", (px shr 16 and 0xFF) > 150 && (px shr 8 and 0xFF) < 100)
        // İkinci iz yeni doku kimliği; geri alma önceki dokuya döner
        vm.paintStroke(floatArrayOf(c[0], c[1] - 40f, c[0], c[1] + 40f))
        val second = vm.model.value!!.parts.single().material.texture
        assertNotEquals(texId, second)
        vm.undo()
        assertEquals(texId, vm.model.value!!.parts.single().material.texture)
        vm.undo()
        assertNull(vm.model.value!!.parts.single().material.texture)
        // Boşluğa boya: değişiklik yok
        assertNull(vm.paintStroke(floatArrayOf(5f, 5f, 10f, 5f)))
        // Doldur: parçanın bütün dokusu renkte
        vm.setPaintFill(true)
        vm.setColor(0xFF1E88E5.toInt())
        vm.paintStroke(floatArrayOf(c[0], c[1]))
        val full = tex.cached(vm.model.value!!.parts.single().material.texture!!)!!
        assertTrue(full.px.all { it == 0xFF1E88E5.toInt() })
        vm.setPaintSize(99_999)
        assertTrue(vm.paintSize.value <= 4096)
    }

    @Test
    fun selectedPartOnlyPaintsTheHiddenPart() {
        val vm = vm()
        vm.addPrimitive(PrimitiveKind.CUBE)
        vm.addPrimitive(PrimitiveKind.CUBE)
        vm.presetView(1)
        val parts = vm.model.value!!.parts
        // İki küp aynı yerde: ışın öndekini (ilkini) bulur; seçili ikinci küp
        assertEquals(setOf(parts[1].id), vm.selection.value)
        val c = vm.currentView()!!.project(ModelEdit.worldBounds(parts[0]).center)
        assertEquals(parts[0].id, vm.paintStroke(floatArrayOf(c[0], c[1])))
        vm.undo()
        vm.setPaintSelected(true)
        assertEquals(parts[1].id, vm.paintStroke(floatArrayOf(c[0], c[1])))
        assertNull(vm.model.value!!.parts[0].material.texture)
        assertNotNull(vm.model.value!!.parts[1].material.texture)
    }

    @Test
    fun importsObjAndExportsTexturedGlb() {
        val vm = vm()
        val obj = """
            v -0.5 0 0
            v 0.5 0 0
            v 0.5 1 0
            v -0.5 1 0
            vt 0 0
            vt 1 0
            vt 1 1
            vt 0 1
            f 1/1 2/2 3/3 4/4
        """.trimIndent()
        vm.importModel(mapOf("kare.obj" to obj.toByteArray()))
        waitIdle { vm.model.value!!.parts.isNotEmpty() }
        val part = vm.model.value!!.parts.single()
        // Dokusuz OBJ'de kutu eşlemesi; boyarken otomatik yerleşim verilir
        assertEquals(UvMode.BOX, part.uv)
        assertEquals(setOf(part.id), vm.selection.value)
        assertEquals(vm.activeLayer.value, part.layer)
        // Bozuk dosya: anlaşılır ileti
        val events = mutableListOf<SketchEvent>()
        val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch { vm.events.collect { synchronized(events) { events += it } } }
        vm.importModel(mapOf("bozuk.obj" to "v a b c".toByteArray()))
        waitIdle { events.any { it is SketchEvent.Message } }
        assertTrue(events.filterIsInstance<SketchEvent.Message>().any { it.text.contains("Bozuk OBJ") })
        // Dokulu GLB
        vm.presetView(1)
        val c = vm.currentView()!!.project(ModelEdit.worldBounds(part).center)
        vm.setTool(SketchTool.PAINT)
        vm.paintStroke(floatArrayOf(c[0] - 20f, c[1], c[0] + 20f, c[1]))
        vm.exportGlb(java.io.File(context.cacheDir, "v58glb").apply { deleteRecursively() })
        waitIdle { events.any { it is SketchEvent.ModelExported } }
        val file = events.filterIsInstance<SketchEvent.ModelExported>().single().file
        assertEquals(UvMode.MESH, vm.model.value!!.parts.single().uv)
        val back = com.karapp.drawguidance.content.model3d.Gltf3.read(file.readBytes())!!
        assertEquals(vm.model.value!!.parts.single().material.texture, back.parts.single().material.texture)
        assertTrue(String(file.readBytes(), Charsets.ISO_8859_1).contains("image/png"))
        job.cancel()
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "w1280dp-h800dp-xhdpi")
class V58PaintUiTest : V23EditorBase() {
    @Test
    fun paintToolAndSettings() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.onNodeWithTag("sketch3d_paint").performScrollTo().performClick()
        waitFor { vm.tool.value == SketchTool.PAINT }
        compose.onNodeWithTag("sketch3d_opt_paint").performScrollTo().performClick()
        waitFor { exists("sketch3d_paint_fill") }
        compose.onNodeWithTag("sketch3d_paint_fill").performClick()
        waitFor { vm.paintFill.value }
        compose.onNodeWithTag("sketch3d_paint_size_1024").performScrollTo().performClick()
        waitFor { vm.paintSize.value == 1024 }
        settleFor(300)
        shot("v58-sk3-paint-settings")
    }
}
