package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.library.science.ParamValues
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * v64 K10 (fen planı F1): fizik şeklinde "Canlandır" → oynat/duraklat, hız, zaman çubuğu, iz, tarama;
 * canlandırma geri alma geçmişine girmez; "Bu kareyi sabitle" o anki kareyi şekle yazar.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K10UiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()
    private fun has(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun click(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
    private fun sci(kind: String): Stroke = com.karapp.drawguidance.ui.drawing.ShapeFactory.build(
        com.karapp.drawguidance.content.library.ShapeLibrary.PREFIX + kind, Offset(100f, 100f), Offset(1100f, 800f),
        com.karapp.drawguidance.data.model.ShapeStyle(strokeColorHex = "#263238", strokeWidth = 3f), id = "p", order = 0,
    )!!

    private fun shape(): Stroke = canvas().strokes.single { it.brushType == BrushType.SHAPE }

    private fun open(stroke: Stroke) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val c = repo().createCanvas("Sarkaç", 1200, 900, "#FFFFFF", false, kind = CanvasKind.NOTES)
            repo().saveStrokes(c.localId, listOf(listOf(stroke)))
        }
        waitForText("Sarkaç")
        compose.onNodeWithText("Sarkaç").performClick()
        waitFor { compose.onAllNodesWithTag("drawing_canvas").fetchSemanticsNodes().isNotEmpty() }
        mode("Düzenle")
        val size = canvasSize()
        val m = 2 * 24f * compose.density.density
        val scale = minOf((size.x - m) / 1200f, (size.y - m) / 900f)
        val p = shape().points.minByOrNull { abs(it.x - 600f) + abs(it.y - 450f) }!!
        tap(Offset((size.x - 1200f * scale) / 2f + p.x * scale, (size.y - 900f * scale) / 2f + p.y * scale))
        waitFor { vm().mode.value == EditMode.SHAPE_EDIT }
        waitFor { has("param_controls") }
    }

    @Test
    fun animateScrubTraceSweepAndFreeze() {
        open(sci("sci.phys.pendulum"))
        val before = shape().shape!!.params
        assertTrue(has("param_anim_open"))
        click("param_anim_open")
        waitFor { has("param_anim_play") && has("param_anim_scrub") }
        // şekil düzenleme kapanır; canlandırma alt panelde kendi sekmesinde, seçim sekmesiyle yan yana
        assertEquals(EditMode.SELECT, vm().mode.value)
        assertTrue(!has("param_controls") && has("v56_tab_anim") && has("v56_tab_mode"))
        assertTrue("saydam menü şeklin üstünü örtmez", !has("selection_menu"))
        val ctl = vm().paramShapes
        assertNotNull(ctl.anim.value)
        // oynarken geri alma geçmişine girmez, kayıt değişmez
        compose.runOnIdle { ctl.seek(0.25f) }
        compose.waitForIdle()
        // hız tek seçim
        click("param_anim_speed_0.5")
        assertEquals(0.5f, ctl.anim.value!!.speed)
        // tarama: L parametresi
        assertTrue(has("param_anim_sweep_L"))
        click("param_anim_sweep_L")
        waitFor { ctl.anim.value?.sweep == "L" }
        click("param_anim_motion")
        waitFor { ctl.anim.value?.sweep == null }
        compose.runOnIdle { ctl.seek(0.5f) }
        shot("v64-k10-anim")
        // Durdur: şekil aynen geri gelir
        click("param_anim_stop")
        waitFor { ctl.anim.value?.playing == false && ctl.anim.value?.t == 0.0 }
        assertEquals(before, shape().shape!!.params)
        assertTrue("sekme açık kalır", has("param_anim_play"))
        // Oynarken kopyalama: canlandırma karesi belgeye yazılmaz, geri al özgün hali getirir
        click("param_anim_play")
        compose.runOnIdle { ctl.seek(0.4f); vm().duplicateSelected() }
        waitFor { canvas().strokes.size == 2 }
        assertTrue(canvas().strokes.all { it.shape!!.params?.get(ParamValues.TIME) == null })
        compose.runOnIdle { vm().undo() }
        waitFor { canvas().strokes.size == 1 }
        assertEquals(before, shape().shape!!.params)
        waitFor { ctl.panel.value == null }
        // Sabitle: o anki kare (zaman) şekle yazılır
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAt(shape().points[0].x, shape().points[0].y, 20f) }
        waitFor { has("selection_menu_animate") }
        click("selection_menu_animate")
        waitFor { ctl.anim.value != null && has("param_anim_freeze") }
        compose.runOnIdle { ctl.seek(0.5f) }
        click("param_anim_freeze")
        waitFor { ctl.anim.value == null }
        waitFor { shape().shape!!.params?.get(ParamValues.TIME) != null }
        assertTrue(shape().shape!!.subpaths.any { it.tag == "bob" })
    }

    /** Seçili şeklin saydam menüsündeki Canlandır: alt panelde Canlandır sekmesini açar, şekil düzenlemeye girmez; canlandırılamayan şekilde görünmez. */
    @Test
    fun animateFromSelectionMenu() {
        open(sci("sci.phys.pendulum"))
        val id = shape().id
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); if (vm().selectedIds.value.isEmpty()) shape().points[0].let { vm().selectAt(it.x, it.y, 20f) } }
        waitFor { has("selection_menu_animate") }
        val cancel = compose.onNodeWithTag("selection_cancel", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val menu = compose.onNodeWithTag("selection_menu", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("iptal çarpısı menünün üstüne binmez: $cancel $menu", !cancel.overlaps(menu))
        click("selection_menu_animate")
        waitFor { vm().paramShapes.anim.value?.strokeId == id && has("param_anim_play") }
        assertEquals(EditMode.SELECT, vm().mode.value)
        assertTrue(!has("param_controls"))
        // Sekmenin çarpısı canlandırmayı bitirir
        click("v56_tab_close")
        waitFor { vm().paramShapes.anim.value == null && !has("param_anim") }
        compose.runOnIdle { vm().selectShapeId("STAR"); vm().addShapeAt("STAR", Offset(200f, 200f)) }
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT) }
        waitFor { has("selection_menu_edit") }
        assertTrue(!has("selection_menu_animate"))
    }

    @Test
    fun staticShapesOnlySweep() {
        open(sci("sci.phys.convex_lens"))
        click("param_anim_open")
        waitFor { vm().paramShapes.anim.value != null }
        assertNotNull("hareket yok, bir değer taranır", vm().paramShapes.anim.value!!.sweep)
        assertFalse(has("param_anim_motion"))
        assertFalse(has("param_anim_trace"))
        compose.runOnIdle { vm().clearSelection() }
        waitFor { vm().paramShapes.anim.value == null && !has("param_anim") }
        assertNull(shape().shape!!.params?.get(ParamValues.TIME))
    }
}
