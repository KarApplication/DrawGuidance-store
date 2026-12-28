package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.BrushStyle3
import com.karapp.drawguidance.content.model3d.Grain3
import com.karapp.drawguidance.content.model3d.Material3
import com.karapp.drawguidance.content.model3d.Model3DCodec
import com.karapp.drawguidance.content.model3d.Stamp3
import com.karapp.drawguidance.content.model3d.StrokeLook3
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.data.model.V56Textures
import com.karapp.drawguidance.data.settings.Model3DPrefs
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K10 (C1.1–C1.8) 3B fırça: çizgide yeni ayarlar, 2B dokularla aynı grenler, ayar paneli. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K10ViewModelTest {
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

    private fun line(y: Float, n: Int = 40) = FloatArray(n * 2) { i -> if (i % 2 == 0) 200f + (i / 2) * 12f else y }

    @Test
    fun grainsMatch2dTextures() {
        // İlk altı 3B doku 2B fırçaların yerleşik dokularıyla aynı
        V56Textures.NAMES.forEachIndexed { i, name ->
            val a = Grain3.tile(i + 1); val b = V56Textures.tile(V56Textures.PREFIX + name)
            for (k in a.indices) assertEquals("$name $k", b[k], a[k], 1e-6f)
        }
        assertEquals(Grain3.NAMES.take(6), V56Textures.NAMES)
    }

    @Test
    fun strokesCarryTheNewSettings() {
        val prefs = Model3DPrefs(context)
        val vm = vm(prefs)
        vm.setPreset(BrushStyle3.PEN)
        vm.updateBrushStyle {
            it.copy(hardness = 0.2f, grain = Grain3.CANVAS, grainMode = Grain3.PLANE, wetEdge = 0.5f, material = Material3.GLOSSY,
                stamp = Stamp3.LEAF, spacing = 1.2f, tiltColor = 1f, secondColor = 0xFF00FF00.toInt(), dilution = 0.5f, load = 0.2f)
        }
        // Yatık kalemle (eğim 1): ikinci renk; sulandırma ve yük örtücülükte
        val id = vm.finishStroke(line(400f), FloatArray(40) { 1f }, false, tilts = FloatArray(40) { 1f })!!
        val s = vm.model.value!!.strokes.single { it.id == id }
        val style = BrushStyle3.decode(s.style)!!
        assertEquals(0.2f, style.hardness, 1e-6f); assertEquals(Grain3.CANVAS, style.grain); assertEquals(Stamp3.LEAF, style.stamp)
        assertEquals(0xFF00FF00.toInt(), style.secondColor)
        assertEquals(0xFF00FF00.toInt(), s.colors!![20])
        assertNotNull(s.opacities)
        assertTrue("sulandırma ve yük: ${s.opacities!!.first()} ${s.opacities!!.last()}", s.opacities!!.first() <= 0.66f && s.opacities!!.last() < s.opacities!!.first())
        val look = StrokeLook3.of(s)
        assertTrue(look.advanced && look.stamped && look.material == Material3.GLOSSY)
        // Kayıt ve geri okuma
        assertEquals(s, Model3DCodec.decode(Model3DCodec.encode(vm.model.value!!)).strokes.single { it.id == id })
        // Ön ayar başına hatırlanır
        val vm2 = vm(prefs)
        vm2.setPreset(BrushStyle3.PEN)
        assertEquals(Stamp3.LEAF, vm2.brushStyle.value.stamp)
        assertEquals(0xFF00FF00.toInt(), vm2.brushStyle.value.secondColor)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V59K10UiTest : V23EditorBase() {
    /** Ayar listesi baştan aşağı kaydırılır (iç içe yatay satırdaki düğme görünene dek), sonra düğmeye dokunulur. */
    private fun tap(tag: String) {
        val list = compose.onNodeWithTag("sketch3d_brush_settings")
        list.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, -100000f) }
        repeat(60) {
            compose.waitForIdle()
            val b = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
            if (b != null && b.height > 40f) { compose.onNodeWithTag(tag).performClick(); return }
            list.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { it(0f, 90f) }
        }
        error("$tag görünmedi")
    }

    @Test
    fun brushLookSettings() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.onNodeWithTag("sketch3d_brush_pen").performScrollTo().performClick()
        compose.onNodeWithTag("sketch3d_opt_brush").performScrollTo().performClick()
        waitFor { exists("sketch3d_brush_streamline") }
        compose.onNodeWithTag("sketch3d_brush_more").performClick()
        waitFor { exists("sketch3d_brush_hardness") && exists("sketch3d_brush_grain_1") }
        // Doku: Kağıt, sonra davranış "Düzleme sabit"
        tap("sketch3d_brush_grain_1")
        waitFor { vm.brushStyle.value.grain == Grain3.PAPER && exists("sketch3d_brush_grain_mode_1") }
        tap("sketch3d_brush_grain_mode_1")
        waitFor { vm.brushStyle.value.grainMode == Grain3.PLANE }
        // Damga: yıldız (boyuna saçılma ve dönme ayarları görünür)
        tap("sketch3d_brush_stamp_3")
        waitFor { vm.brushStyle.value.stamp == Stamp3.STAR && exists("sketch3d_brush_jitter_long") && exists("sketch3d_brush_stamp_rotation") }
        // Malzeme: Metal (parlaklık görünür)
        tap("sketch3d_brush_material_4")
        waitFor { vm.brushStyle.value.material == Material3.METAL && exists("sketch3d_brush_gloss") }
        // Eğimle ikinci renk açılınca renk seçenekleri görünür
        compose.runOnUiThread { vm.updateBrushStyle { it.copy(tiltColor = 0.8f) } }
        waitFor { exists("sketch3d_brush_second_2") }
        tap("sketch3d_brush_second_2")
        waitFor { vm.brushStyle.value.secondColor == 0xFFE53935.toInt() }
        listOf("wet_edge", "burnt_edge", "dilution", "load", "wet_jitter", "roundness", "spacing").forEach { assertTrue(it, exists("sketch3d_brush_$it")) }
        settleFor(300)
        shot("v59-sk3-brush-look")
    }
}
