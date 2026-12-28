package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.Brush3D
import com.karapp.drawguidance.content.model3d.BrushStyle3
import com.karapp.drawguidance.content.model3d.Model3DCodec
import com.karapp.drawguidance.content.model3d.Stroke3
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.data.settings.Model3DPrefs
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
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

/** v58 B1 3B fırça: ön ayarlar, sabitleme, dinamikler, saçılma, ayarların ön ayar başına saklanması. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V58Brush3ViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun vm(prefs: Model3DPrefs? = null): Sketch3DViewModel {
        val tex = TextureRepository(db.texture3DDao())
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context, useGallery = false), CanvasAssetStore(db.canvasAssetDao()))
        val vm = Sketch3DViewModel(repo, tex, null, prefs, images = images)
        idle()
        vm.setViewport(900, 900)
        return vm
    }

    /** Düz çizgi; [wobble] px tohumlu rastgele titreme (son nokta titremesiz: kuyruk kalemin son noktasına yetişir). */
    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, n: Int = 40, wobble: Float = 0f): FloatArray {
        val rng = com.karapp.drawguidance.content.model3d.Rng3(7)
        return FloatArray(n * 2) { i ->
            val k = i / 2; val t = k / (n - 1f)
            if (i % 2 == 0) x0 + (x1 - x0) * t else y0 + (y1 - y0) * t + (if (k == n - 1) 0f else wobble * rng.nextSigned())
        }
    }

    @Test
    fun presetsProduceStyledStrokes() {
        val vm = vm()
        vm.setPreset(BrushStyle3.WATERCOLOR)
        assertEquals(Brush3D.INK, vm.brush.value)
        val id = vm.finishStroke(line(200f, 400f, 700f, 420f), FloatArray(40) { 0.3f + it * 0.015f }, false)!!
        val s = vm.model.value!!.strokes.single { it.id == id }
        assertTrue(s.style!!.startsWith("p=watercolor"))
        assertTrue("sır sınırı", s.opacity <= 0.5f)
        assertNotNull("basınç ve incelme örtücülüğü", s.opacities)
        assertNotNull("renk titreşimi", s.colors)
        assertEquals(Stroke3.FACING_PLANE, s.facing)
        assertTrue(s.seed != 0)
        // Kayıt v3 olur ve geri okunur
        val back = Model3DCodec.decode(Model3DCodec.encode(vm.model.value!!)).strokes.single { it.id == id }
        assertEquals(s, back)
        // Eski fırça düğmesi ön ayarı seçer
        vm.setBrush(Brush3D.MARKER)
        assertEquals(BrushStyle3.MARKER, vm.brushStyle.value.preset)
    }

    @Test
    fun streamlineSmoothsAndSprayScattersInThePlane() {
        val vm = vm()
        fun wobbleOf(id: String): Float {
            val s = vm.model.value!!.strokes.single { it.id == id }
            val ys = (0 until s.count).map { s.points[3 * it + 1] }
            val mean = ys.average().toFloat()
            return ys.map { abs(it - mean) }.average().toFloat()
        }
        /** Pürüzlülük: ardışık noktaların ikinci farkının ortalaması (titreme). */
        fun roughness(id: String): Float {
            val s = vm.model.value!!.strokes.single { it.id == id }
            val ys = (0 until s.count).map { s.points[3 * it + 1] }
            return (1 until ys.size - 1).map { abs(ys[it - 1] - 2 * ys[it] + ys[it + 1]) }.average().toFloat()
        }
        vm.setPreset(BrushStyle3.CHARCOAL) // sabitleme 0
        val raw = roughness(vm.finishStroke(line(200f, 400f, 700f, 400f, wobble = 8f), null, false)!!)
        vm.updateBrushStyle { it.copy(streamline = 0.9f) }
        val smooth = roughness(vm.finishStroke(line(200f, 500f, 700f, 500f, wobble = 8f), null, false)!!)
        assertTrue("StreamLine titremeyi azaltır: $smooth < $raw", smooth < raw * 0.6f)
        // Sprey: noktalar ön düzlemde kalır ama çizgiden saçılır
        vm.setPreset(BrushStyle3.SPRAY)
        val sid = vm.finishStroke(line(200f, 600f, 700f, 600f), null, false)!!
        val sp = vm.model.value!!.strokes.single { it.id == sid }
        for (i in 0 until sp.count) assertEquals(vm.plane.value.origin.z, sp.points[3 * i + 2], 1e-4f)
        assertTrue("saçılma: ${wobbleOf(sid)}", wobbleOf(sid) > 1e-3f)
        assertNotNull("sona doğru solma", sp.opacities)
    }

    @Test
    fun settingsAreRememberedPerPresetAndReset() {
        val prefs = Model3DPrefs(context)
        val vm = vm(prefs)
        vm.setPreset(BrushStyle3.INK)
        vm.updateBrushStyle { it.copy(taperEnd = 0.4f) }
        vm.setPreset(BrushStyle3.PEN)
        assertEquals(BrushStyle3.preset(BrushStyle3.PEN), vm.brushStyle.value)
        vm.setPreset(BrushStyle3.INK)
        assertEquals(0.4f, vm.brushStyle.value.taperEnd, 1e-6f)
        // Yeni açılışta da hatırlanır
        val vm2 = vm(prefs)
        vm2.setPreset(BrushStyle3.INK)
        assertEquals(0.4f, vm2.brushStyle.value.taperEnd, 1e-6f)
        vm2.resetBrushStyle()
        assertEquals(BrushStyle3.preset(BrushStyle3.INK), vm2.brushStyle.value)
        assertNull(prefs.brushStyle(BrushStyle3.INK))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V58Brush3UiTest : V23EditorBase() {
    @Test
    fun presetPillsAndBrushSettings() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        // v59 madde 7: fırçalar kategorilerde; her kategori kendi fırçalarını uç simgesiyle gösterir
        com.karapp.drawguidance.content.model3d.BrushCategories3.ALL.forEach { c ->
            compose.onNodeWithTag("sketch3d_brush_cat_${c.id}").performScrollTo().performClick()
            c.presets.forEach { id -> waitFor { exists("sketch3d_brush_$id") }; assertTrue(id, compose.onAllNodesWithTag("sketch3d_brush_${id}_glyph", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) }
        }
        compose.onNodeWithTag("sketch3d_brush_cat_ink").performScrollTo().performClick()
        waitFor { exists("sketch3d_brush_calligraphy") }
        compose.onNodeWithTag("sketch3d_brush_calligraphy").performScrollTo().performClick()
        waitFor { vm.brushStyle.value.preset == BrushStyle3.CALLIGRAPHY }
        waitForText("Hat kalemi")
        compose.onNodeWithTag("sketch3d_opt_brush").performScrollTo().performClick()
        waitFor { exists("sketch3d_brush_streamline") }
        compose.onNodeWithTag("sketch3d_brush_more").performClick()
        waitFor { exists("sketch3d_brush_taper_end") && exists("sketch3d_brush_facing") }
        settleFor(400)
        shot("v58-sk3-brush-settings")
    }
}
