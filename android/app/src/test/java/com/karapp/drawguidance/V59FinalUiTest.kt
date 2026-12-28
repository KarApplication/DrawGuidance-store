package com.karapp.drawguidance

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.BrushCategories3
import com.karapp.drawguidance.content.model3d.Catalog3D
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.QuickBrushLayout
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.BrushTipGlyphs
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.screens.sketch3d.SketchMode
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import androidx.activity.compose.setContent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 son teslim (madde 3, 4, 6, 7): hızlı fırça uç simgeleri, 3B renk seçici, gömülü örnek modeller, fırça kategorileri. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V59FinalUiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun tap(tag: String) {
        waitFor { exists(tag) }
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).performClick()
    }

    @Test
    fun everyBrushHasTipGlyph() {
        BrushType.entries.forEach { t -> assertTrue(t.name, com.karapp.drawguidance.content.model3d.TipGlyphs.primitives(BrushTipGlyphs.of(t)).isNotEmpty()) }
        // Uçlar birbirinden ayırt edilir
        assertNotEquals(BrushTipGlyphs.of(BrushType.CALLIGRAPHY).kind, BrushTipGlyphs.of(BrushType.SOFT_ROUND).kind)
        assertTrue(BrushTipGlyphs.of(BrushType.PENCIL).grain > 0f && BrushTipGlyphs.of(BrushType.INK_PEN).grain == 0f)
        assertTrue(BrushTipGlyphs.of(BrushType.SOFT_ROUND).hardness < 0.2f)
    }

    @Test
    fun quickBrushShowsOnlySmallTipIcons() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { repo().createCanvas("Uç simgesi", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.SIMPLE_ART) }
        waitForText("Uç simgesi")
        compose.onAllNodes(hasText("Uç simgesi"))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == "Uç simgesi" }
        compose.runOnIdle { vm().setMode(EditMode.DRAW); vm().selectBrush(BrushType.MARKER); vm().selectBrush(BrushType.PENCIL) }
        tap("quick_brush_button")
        waitFor { exists("quick_brush_strip") }
        val density = compose.activity.resources.displayMetrics.density
        for (t in listOf(BrushType.PENCIL, BrushType.MARKER)) {
            val item = compose.onNodeWithTag("quick_brush_item_${t.name}").fetchSemanticsNode().boundsInRoot
            assertTrue("küçük simge ${item.width / density}", item.width / density <= QuickBrushLayout.ITEM + 1f)
            assertTrue(compose.onAllNodesWithTag("quick_brush_icon_${t.name}", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        }
        tap("quick_brush_item_MARKER")
        waitFor { vm().brushSettings.value.brushType == BrushType.MARKER }
    }

    private fun glyph(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun open3D(): Sketch3DViewModel {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        return vm
    }

    @Test
    fun brushCategoriesWithTipIcons() {
        val vm = open3D()
        // Açılışta kalem fırçasının kategorisi seçili
        waitFor { exists("sketch3d_brush_categories") && glyph("sketch3d_brush_pen_glyph") }
        assertFalse(exists("sketch3d_brush_spray"))
        tap("sketch3d_brush_cat_effect")
        waitFor { glyph("sketch3d_brush_stars_glyph") }
        tap("sketch3d_brush_stars")
        waitFor { vm.brushStyle.value.preset == "stars" }
        assertEquals("effect", BrushCategories3.of(vm.brushStyle.value.preset).id)
    }

    @Test
    fun colorPickerForBrushAndBackground() {
        val vm = open3D()
        tap("sketch3d_opt_color")
        tap("sketch3d_color_custom")
        waitFor { exists("sketch3d_color_picker") }
        // Doygunluk/parlaklık alanının sağ üstüne dokunulur: canlı, açık bir renk
        val sv = compose.onNodeWithTag("color_sv_area")
        sv.performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.9f, height * 0.15f)) }
        tap("sketch3d_color_picker_ok")
        waitFor { !exists("sketch3d_color_picker") }
        val c = vm.color.value
        assertTrue("seçilen renk paletten farklı: ${Integer.toHexString(c)}", c != 0xFF263238.toInt())
        // Arka plan (Görünüm modu)
        compose.runOnIdle { vm.setMode(SketchMode.VIEW) }
        tap("sketch3d_bg_custom")
        waitFor { exists("sketch3d_color_picker") }
        compose.onNodeWithTag("color_sv_area").performTouchInput { click(androidx.compose.ui.geometry.Offset(width / 2f, height / 2f)) }
        tap("sketch3d_color_picker_ok")
        waitFor { vm.model.value?.scene?.background !in com.karapp.drawguidance.content.model3d.Sketch3Setup.BACKGROUNDS }
    }

    @Test
    fun embeddedSamplesInAddMenuNotInTopMenu() {
        val vm = open3D()
        tap("sketch3d_more")
        waitFor { exists("sketch3d_export_image") }
        assertFalse("örnek modeller üst menüde değil", exists("sketch3d_pack_models"))
        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.runOnIdle { vm.setMode(SketchMode.ADD) }
        tap("sketch3d_add_samples")
        waitFor { exists("sketch3d_samples_sheet") }
        val drawing = Catalog3D.categories.indexOf(Catalog3D.DRAWING)
        tap("sketch3d_sample_cat_$drawing")
        tap("sketch3d_sample_draw.chair")
        waitFor { vm.model.value?.parts?.isNotEmpty() == true && vm.selection.value.isNotEmpty() }
        assertEquals(vm.model.value!!.parts.size, vm.selection.value.size)
    }
}
