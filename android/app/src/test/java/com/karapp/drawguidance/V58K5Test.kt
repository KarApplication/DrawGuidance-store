package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.Assist3
import com.karapp.drawguidance.content.model3d.BrushStyle3
import com.karapp.drawguidance.content.model3d.Model3DCodec
import com.karapp.drawguidance.content.model3d.ModelEdit
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.content.model3d.Symmetry3
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.ui.screens.sketch3d.SketchMode
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v58 B4 kılavuzlar (simetri, ızgara/izometrik yaslama) ve B6.4 her fırçayla yüzeye çizim. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V58GuidesViewModelTest {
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

    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, n: Int = 30, wobble: Float = 0f): FloatArray {
        val rng = com.karapp.drawguidance.content.model3d.Rng3(5)
        return FloatArray(n * 2) { i ->
            val k = i / 2; val t = k / (n - 1f)
            if (i % 2 == 0) x0 + (x1 - x0) * t else y0 + (y1 - y0) * t + wobble * rng.nextSigned()
        }
    }

    @Test
    fun mirrorCopiesShareAGroupAndAreSelectedAndDeletedTogether() {
        val vm = vm()
        vm.setPreset(BrushStyle3.PEN)
        vm.setSymmetry(Symmetry3.MIRROR_X)
        val center = vm.symmetry.value.center
        assertEquals(vm.camera().target, center)
        val id = vm.finishStroke(line(500f, 300f, 700f, 500f), null, false)!!
        val strokes = vm.model.value!!.strokes
        assertEquals(2, strokes.size)
        val group = strokes.single { it.id == id }.sym!!
        assertTrue(strokes.all { it.sym == group })
        val a = strokes[0]; val b = strokes[1]
        for (i in 0 until a.count) {
            assertEquals(a.points[3 * i] - center.x, center.x - b.points[3 * i], 1e-4f)
            assertEquals(a.points[3 * i + 1], b.points[3 * i + 1], 1e-6f)
        }
        // Bir kopyaya dokunmak grubu seçer, silmek ikisini birden kaldırır (tek geri alma adımı)
        vm.setMode(SketchMode.SELECT)
        val view = vm.currentView()!!
        val s = view.project(com.karapp.drawguidance.content.model3d.V3(b.points[0], b.points[1], b.points[2]))
        vm.tapSelect(s[0], s[1], 24f)
        assertEquals(setOf(a.id, b.id), vm.selection.value)
        vm.deleteSelected()
        assertTrue(vm.model.value!!.strokes.isEmpty())
        vm.undo()
        assertEquals(2, vm.model.value!!.strokes.size)
        // Kayıtta grup korunur
        val back = Model3DCodec.decode(Model3DCodec.encode(vm.model.value!!))
        assertTrue(back.strokes.all { it.sym == group })
    }

    @Test
    fun radialAndQuadMakeTheRightNumberOfCopiesAndPreview() {
        val vm = vm()
        vm.setSymmetry(Symmetry3.RADIAL, count = 5)
        vm.finishStroke(line(480f, 300f, 640f, 360f), null, false)
        assertEquals(5, vm.model.value!!.strokes.size)
        vm.setSymmetry(Symmetry3.RADIAL, mirrored = true)
        assertEquals(5, vm.symmetry.value.count)
        assertEquals(9, vm.symmetryPreview(listOf(Offset(480f, 300f), Offset(560f, 330f), Offset(640f, 360f))).size)
        vm.setSymmetry(Symmetry3.QUAD)
        vm.finishStroke(line(480f, 300f, 640f, 360f), null, false)
        assertEquals(9, vm.model.value!!.strokes.size)
        assertEquals(3, vm.symmetryPreview(listOf(Offset(480f, 300f), Offset(640f, 360f))).size)
        vm.setSymmetry(Symmetry3.NONE)
        assertTrue(vm.symmetryPreview(listOf(Offset(480f, 300f), Offset(640f, 360f))).isEmpty())
        vm.finishStroke(line(480f, 300f, 640f, 360f), null, false)
        assertEquals(null, vm.model.value!!.strokes.last().sym)
    }

    @Test
    fun assistIsPerLayerAndSnapsToTheGrid() {
        val vm = vm()
        vm.setPreset(BrushStyle3.PEN)
        vm.setAssist(Assist3.GRID)
        assertEquals(Assist3.GRID, vm.assist.value)
        val id = vm.finishStroke(line(300f, 450f, 700f, 470f, wobble = 6f), null, false)!!
        val s = vm.model.value!!.strokes.single { it.id == id }
        val plane = vm.plane.value
        val b0 = plane.local(com.karapp.drawguidance.content.model3d.V3(s.points[0], s.points[1], s.points[2])).second
        for (i in 0 until s.count) {
            val p = com.karapp.drawguidance.content.model3d.V3(s.points[3 * i], s.points[3 * i + 1], s.points[3 * i + 2])
            assertEquals("ızgara ekseninde düz", b0, plane.local(p).second, 1e-4f)
        }
        // Başka katman kendi ayarını taşır
        val first = vm.activeLayer.value
        vm.addLayer()
        assertEquals(Assist3.OFF, vm.assist.value)
        val free = vm.finishStroke(line(300f, 450f, 700f, 470f, wobble = 6f), null, false)!!
        val fs = vm.model.value!!.strokes.single { it.id == free }
        val bs = (0 until fs.count).map { plane.local(com.karapp.drawguidance.content.model3d.V3(fs.points[3 * it], fs.points[3 * it + 1], fs.points[3 * it + 2])).second }
        assertTrue("yaslamasız katman titrek kalır", bs.max() - bs.min() > 0.005f)
        vm.setActiveLayer(first)
        assertEquals(Assist3.GRID, vm.assist.value)
    }

    @Test
    fun surfaceDrawSendsAnyBrushOntoTheSurface() {
        val vm = vm()
        vm.addPrimitive(PrimitiveKind.CUBE)
        vm.presetView(1)
        val cube = vm.model.value!!.parts.single()
        val c = vm.currentView()!!.project(ModelEdit.worldBounds(cube).center)
        vm.setPreset(BrushStyle3.GRAPHITE)
        val xy = FloatArray(20 * 2) { i -> if (i % 2 == 0) c[0] - 60f + (i / 2) * 6f else c[1] }
        // Kapalıyken düzleme
        val flat = vm.finishStroke(xy, null, false)!!
        assertTrue(vm.model.value!!.strokes.single { it.id == flat }.plane != Sketch3DViewModel.SURFACE_PLANE)
        vm.setSurfaceDraw(true)
        val on = vm.finishStroke(xy, FloatArray(20) { 0.5f }, false)!!
        val s = vm.model.value!!.strokes.single { it.id == on }
        assertEquals(Sketch3DViewModel.SURFACE_PLANE, s.plane)
        assertTrue(s.style!!.startsWith("p=graphite"))
        val front = ModelEdit.worldBounds(cube).max.z
        for (i in 0 until s.count) assertEquals(front, s.points[3 * i + 2], 0.02f)
        // B6.4 temel cisimlere Halka
        vm.addPrimitive(PrimitiveKind.TORUS)
        assertEquals(PrimitiveKind.TORUS, vm.model.value!!.parts.last().primitive?.kind)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V58GuidesUiTest : V23EditorBase() {
    @Test
    fun guidePanelSetsSymmetryAssistAndSurface() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.onNodeWithTag("sketch3d_opt_guide").performScrollTo().performClick()
        waitForText("Simetri")
        compose.onNodeWithTag("sketch3d_sym_${Symmetry3.RADIAL}").performScrollTo().performClick()
        waitFor { vm.symmetry.value.kind == Symmetry3.RADIAL && exists("sketch3d_sym_count") }
        compose.onNodeWithTag("sketch3d_sym_mirrored").performClick()
        waitFor { vm.symmetry.value.mirrored }
        compose.onNodeWithTag("sketch3d_assist_${Assist3.ISO}").performScrollTo().performClick()
        waitFor { vm.assist.value == Assist3.ISO }
        compose.onNodeWithTag("sketch3d_surface_draw").performScrollTo().performClick()
        waitFor { vm.surfaceDraw.value }
        settleFor(400)
        shot("v58-sk3-guides")
    }
}
