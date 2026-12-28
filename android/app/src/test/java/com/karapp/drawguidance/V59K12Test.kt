package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.Assist3
import com.karapp.drawguidance.content.model3d.Layer3
import com.karapp.drawguidance.content.model3d.Lighting3
import com.karapp.drawguidance.content.model3d.Symmetry3
import com.karapp.drawguidance.content.model3d.V3
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.ui.screens.model3d.ImageExport
import com.karapp.drawguidance.ui.screens.sketch3d.OrbitMp4
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import kotlin.math.abs

/** v59 K12: kılavuzlar (C3), katman grupları ve maskeleri, ortamlar, zemin, TIFF ve PNG dizisi (C4). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K12ViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun vm(): Sketch3DViewModel {
        val tex = TextureRepository(db.texture3DDao())
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context, useGallery = false), CanvasAssetStore(db.canvasAssetDao()))
        val vm = Sketch3DViewModel(repo, tex, null, null, images = images)
        idle()
        vm.setViewport(900, 900)
        return vm
    }

    private fun line(y: Float, n: Int = 30) = FloatArray(n * 2) { i -> if (i % 2 == 0) 250f + (i / 2) * 12f else y }

    @Test
    fun guidesOnScreen() {
        val vm = vm()
        assertEquals(0, vm.guideScreenLines().size)
        vm.setAssist(Assist3.GRID)
        val lines = vm.guideScreenLines()
        assertTrue(lines.size >= 8 && lines.size % 4 == 0)
        vm.setGuideStyle(vm.guideStyle.value.copy(spacing = 5f, opacity = 0f, width = 99f))
        assertEquals(2f, vm.guideStyle.value.spacing); assertEquals(0.05f, vm.guideStyle.value.opacity); assertEquals(6f, vm.guideStyle.value.width)
        vm.setGuideStyle(vm.guideStyle.value.copy(spacing = 0.5f))
        assertTrue(vm.guideScreenLines().size < lines.size)
        vm.setGuideVisible(false)
        assertEquals(0, vm.guideScreenLines().size)
        assertNull(vm.horizonLine())
        vm.setHorizon(true)
        val h = vm.horizonLine()
        assertNotNull(h)
        assertEquals(h!![1], h[3], 2f)
    }

    @Test
    fun symmetryAxisAndCenter() {
        val vm = vm()
        vm.setSymmetry(Symmetry3.RADIAL, count = 4)
        assertEquals(1, vm.symmetry.value.axis)
        vm.setSymmetryAxis(2)
        assertEquals(2, vm.symmetry.value.axis)
        vm.setSymmetryAxis(7)
        assertEquals(2, vm.symmetry.value.axis)
        val c0 = vm.symmetry.value.center
        val screen0 = vm.symmetryCenterOnScreen()!!
        // Merkez dokunulan yere (çizim düzlemine) taşınır
        vm.setPickingCenter(true)
        assertTrue(vm.setSymmetryCenterAt(screen0.x + 120f, screen0.y))
        assertFalse(vm.pickingCenter.value)
        val c1 = vm.symmetry.value.center
        assertNotEquals(c0, c1)
        assertEquals(screen0.x + 120f, vm.symmetryCenterOnScreen()!!.x, 2f)
        // Simetri türü değişince merkez ve eksen korunur
        vm.setSymmetry(Symmetry3.MIRROR_X)
        assertEquals(c1, vm.symmetry.value.center)
        assertEquals(2, vm.symmetry.value.axis)
        vm.resetSymmetryCenter()
        assertEquals(c0, vm.symmetry.value.center)
        vm.setSymmetry(Symmetry3.NONE)
        assertNull(vm.symmetryCenterOnScreen())
    }

    @Test
    fun groupsClipAndMasks() {
        val vm = vm()
        val base = vm.activeLayer.value
        vm.finishStroke(line(400f), null, false)!!
        // Grup: katman grubun içine, grup listede katmanın üstünde
        val g = vm.groupLayer()!!
        var m = vm.model.value!!
        assertEquals(g, m.layers.first { it.id == base }.parent)
        assertTrue(m.layers.first { it.id == g }.isGroup)
        assertEquals(m.layers.indexOfFirst { it.id == base } + 1, m.layers.indexOfFirst { it.id == g })
        // Gruba çizilmez
        vm.setActiveLayer(g)
        assertNull(vm.finishStroke(line(500f), null, false))
        // Grup gizlenince içindeki katman gizli; grup silinince katman gruptan çıkar, içindekiler kalır
        vm.toggleLayerVisible(g)
        assertTrue(vm.model.value!!.visibleLayers().strokes.isEmpty())
        vm.toggleLayerVisible(g)
        // Kırpma ve maske
        vm.addLayer()
        val top = vm.activeLayer.value
        vm.toggleClip(top)
        assertTrue(vm.model.value!!.layers.first { it.id == top }.clip)
        val mk = vm.addMask(top)!!
        assertEquals(mk, vm.activeLayer.value)
        m = vm.model.value!!
        assertEquals(mk, m.layers.first { it.id == top }.mask)
        assertTrue(m.layers.first { it.id == mk }.isMask)
        assertNull(vm.addMask(top)) // ikinci maske yok
        vm.finishStroke(line(450f), null, false)!!
        assertTrue(com.karapp.drawguidance.content.model3d.Layers3.needsSoftware(vm.model.value!!))
        vm.removeMask(top)
        m = vm.model.value!!
        assertNull(m.layers.first { it.id == top }.mask)
        assertTrue(m.layers.none { it.id == mk })
        assertTrue(m.strokes.none { it.layer == mk })
        vm.deleteLayer(g)
        m = vm.model.value!!
        assertNull(m.layers.first { it.id == base }.parent)
        assertEquals(1, m.strokes.count { it.layer == base || it.layer == null })
        // Bütün karışım modları seçilebilir
        vm.setLayerBlend(base, Layer3.BLEND_LUMINOSITY)
        assertEquals(Layer3.BLEND_LUMINOSITY, vm.model.value!!.layers.first { it.id == base }.blend)
        vm.setLayerBlend(base, 99)
        assertEquals(Layer3.BLEND_COUNT - 1, vm.model.value!!.layers.first { it.id == base }.blend)
    }

    @Test
    fun environmentsFloorAndExports() {
        val vm = vm()
        vm.applyLightPreset("neon")
        assertEquals(Lighting3.preset("neon")!!.light.color, vm.model.value!!.scene.light.color)
        vm.setFloorGrid(true)
        assertTrue(vm.model.value!!.scene.floorGrid && vm.model.value!!.scene.ground)
        vm.finishStroke(line(450f), null, false)!!
        // TIFF Resimlerim'e
        val uri = runBlocking { vm.saveImage(ImageExport(size = 120, tiff = true)) }
        assertNotNull(uri)
        val saved = runBlocking { db.savedImageDao().observeAll().first() }
        assertEquals("image/tiff", saved.single().mime)
        // PNG dizisi
        val zip = java.io.File(context.cacheDir, "k12.zip")
        OrbitMp4.encodePngSequence(zip, 4, 3, 3) { i -> IntArray(12) { 0x80FF0000.toInt() + i } }
        val names = java.util.zip.ZipFile(zip).use { z -> z.entries().toList().map { it.name } }
        assertEquals(listOf("frame_0001.png", "frame_0002.png", "frame_0003.png"), names)
        assertEquals("tif", ImageExport(tiff = true, jpeg = true).extension)
        assertEquals("image/tiff", ImageExport(tiff = true).mime)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V59K12UiTest : V23EditorBase() {
    private fun tap(list: String, tag: String) {
        val l = compose.onNodeWithTag(list)
        l.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, -100000f) }
        repeat(60) {
            compose.waitForIdle()
            val b = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
            if (b != null && b.height > 30f) { compose.onNodeWithTag(tag).performClick(); return }
            l.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, 80f) }
        }
        error("$tag görünmedi")
    }

    @Test
    fun guidePanelAndLayers() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.onNodeWithTag("sketch3d_brush_pen").performScrollTo().performClick()
        compose.onNodeWithTag("sketch3d_opt_guide").performScrollTo().performClick()
        waitFor { exists("sketch3d_guide_settings") }
        tap("sketch3d_guide_settings", "sketch3d_sym_${Symmetry3.RADIAL}")
        waitFor { vm.symmetry.value.kind == Symmetry3.RADIAL }
        tap("sketch3d_guide_settings", "sketch3d_sym_axis_0")
        waitFor { vm.symmetry.value.axis == 0 }
        // Merkezi taşı: düğme, sonra tuvale dokunuş
        tap("sketch3d_guide_settings", "sketch3d_sym_center_pick")
        waitFor { vm.pickingCenter.value }
        val before = vm.symmetry.value.center
        compose.onNodeWithTag("sketch3d_viewport").performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX + 150f, height * 0.35f)) }
        waitFor { !vm.pickingCenter.value }
        assertNotEquals(before, vm.symmetry.value.center)
        assertTrue(vm.model.value?.strokes.isNullOrEmpty()) // dokunuş çizgi çizmez
        tap("sketch3d_guide_settings", "sketch3d_assist_${Assist3.GRID}")
        waitFor { vm.assist.value == Assist3.GRID && exists("sketch3d_grid_spacing") }
        tap("sketch3d_guide_settings", "sketch3d_grid_color_3")
        waitFor { vm.guideStyle.value.color == 0xFFE53935.toInt() }
        tap("sketch3d_guide_settings", "sketch3d_horizon")
        waitFor { vm.horizon.value }
        settleFor(300)
        shot("v59-sk3-guides")
        // Katmanlar: Kaplama modu, gruba al, kırp, maske
        compose.onNodeWithTag("sketch3d_layers").performClick()
        waitFor { exists("sketch3d_layer_settings") }
        compose.onNodeWithTag("sketch3d_blend_${Layer3.BLEND_OVERLAY}").performScrollTo().performClick()
        waitFor { vm.model.value?.layers?.first()?.blend == Layer3.BLEND_OVERLAY }
        compose.onNodeWithTag("sketch3d_layer_mask_add").performScrollTo().performClick()
        waitFor { vm.model.value?.layers?.any { it.isMask } == true }
        settleFor(300)
        shot("v59-sk3-layer-mask")
        val base = vm.model.value!!.layers.first().id
        compose.runOnUiThread { vm.setActiveLayer(base) }
        waitFor { exists("sketch3d_layer_group") }
        compose.onNodeWithTag("sketch3d_layer_group").performScrollTo().performClick()
        waitFor { vm.model.value?.layers?.any { it.isGroup } == true && vm.model.value!!.layers.first { it.id == base }.parent != null }
        assertTrue(abs(vm.model.value!!.layerOpacity(base) - 1f) < 1e-6f)
        val unused = V3.ZERO
        assertNotNull(unused)
    }
}
