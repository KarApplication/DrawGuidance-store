package com.karapp.drawguidance

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K24 arayüz: hızlı fırça simgesi ve "Tüm fırçalar"ın yeri, fırça ön ayarları, sanatsal çizimde seçim araçları, açılır alan. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K24UiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun openKind(name: String, kind: CanvasKind, strokes: List<Stroke> = emptyList()) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val c = repo().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind)
            if (strokes.isNotEmpty()) repo().saveStrokes(c.localId, listOf(strokes))
        }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name && vm().canvas.value?.strokes?.size == strokes.size }
    }

    private fun line() = Stroke("l", List(10) { StrokePoint(200f + it * 40f, 400f) }, "#203040", BrushType.MARKER, 20f, 1f, 0)

    @Test
    fun quickBrushShowsIconsAndAllBrushesRightAfterList() {
        openKind("Hızlı simge", CanvasKind.ART)
        compose.runOnIdle { vm().setMode(EditMode.DRAW); vm().selectBrush(BrushType.MARKER); vm().selectBrush(BrushType.PENCIL) }
        waitFor { exists("quick_brush_button") }
        compose.onNodeWithTag("quick_brush_button").performClick()
        waitFor { exists("quick_brush_strip") && exists("quick_brush_all") }
        assertTrue(listOf("quick_brush_icon_PENCIL", "quick_brush_icon_MARKER").all { compose.onAllNodesWithTag(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() })
        // "Tüm fırçalar" son fırçanın hemen ardında, renk ve silgiden önce
        val strip = vm().quickBrush.lists.value.strip()
        val last = compose.onNodeWithTag("quick_brush_item_${strip.last().name}").getBoundsInRoot()
        val all = compose.onNodeWithTag("quick_brush_all").getBoundsInRoot()
        val eraser = compose.onNodeWithTag("quick_brush_eraser").getBoundsInRoot()
        val vertical = all.top >= last.bottom
        // Silgi kaydırılan şeridin dışında kalabilir (sınırı boş): o zaman zaten daha sonra gelir
        val eraserShown = eraser.right > eraser.left
        if (vertical) assertTrue(!eraserShown || all.top < eraser.top) else assertTrue(all.left >= last.right && (!eraserShown || all.left < eraser.left))
    }

    @Test
    fun presetsInPickerApplySettings() {
        openKind("Ön ayar", CanvasKind.ART)
        compose.runOnIdle { vm().setMode(EditMode.DRAW); vm().openBrushPicker() }
        waitFor { exists("brush_preset_section_PENCILS") && exists("brush_preset_pencil_2b") }
        runCatching { compose.onNodeWithTag("brush_preset_pencil_coarse").performScrollTo() }
        compose.onNodeWithTag("brush_preset_pencil_coarse").performClick()
        waitFor { vm().brushPreset.value == "pencil_coarse" }
        val s = vm().brushSettings.value
        assertEquals(BrushType.CHARCOAL, s.brushType)
        assertEquals(9f, s.sizePx, 0.01f)
        assertEquals("builtin:charcoal", s.tuning.grain?.textureId)
        // Düz fırça seçilince ön ayar kalkar
        compose.runOnIdle { vm().selectBrush(BrushType.MARKER) }
        waitFor { vm().brushPreset.value == null }
        // Ad dile göre: Türkçe "Kaba" görünür
        compose.runOnIdle { vm().openBrushPicker() }
        waitFor { compose.onAllNodes(hasText("Kaba")).fetchSemanticsNodes().isNotEmpty() }
    }

    @org.junit.Ignore("v64 K4: sanatsal çizim gelişmiş menü düzenine ve yeni şekil kütüphanelerine geçti; yeni kurallar V64K4Test'te")

    @Test
    fun artisticSelectionShowsTransformPatternGradientInMovablePanel() {
        openKind("Sanatsal seçim", CanvasKind.SIMPLE_ART, listOf(line()))
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        waitFor { vm().selectedIds.value.isNotEmpty() }
        val ctx = compose.activity
        waitFor { compose.onAllNodes(hasText(ctx.getString(R.string.v56_transform))).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodes(hasText(ctx.getString(R.string.v56_pattern))).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodes(hasText(ctx.getString(R.string.v59_fill_gradient))).fetchSemanticsNodes().isNotEmpty())
        assertTrue(com.karapp.drawguidance.data.model.V56Flags.enabled(com.karapp.drawguidance.data.model.V56Flags.Feature.ADV_TRANSFORM, CanvasKind.SIMPLE_ART))
        assertTrue(com.karapp.drawguidance.data.model.V56Flags.enabled(com.karapp.drawguidance.data.model.V56Flags.Feature.SYMMETRY, CanvasKind.SIMPLE_ART))
        // Desen ayarları ayrı pencere değil, alt menünün üstünde açılır alan
        // v59 madde 1: Seç çubuğunun düğmeleri kutucuk (etiketli); desen kutucuğu etiketinden
        runCatching { compose.onNodeWithTag("sel_v56_pattern_open").performScrollTo() }
        compose.onNodeWithTag("sel_v56_pattern_open").performClick()
        waitFor { exists("v59_inline_dock") && exists("v56_pattern_apply") }
        compose.onNodeWithTag("v59_inline_close").performClick()
        waitFor { !exists("v59_inline_dock") }
    }

    @Test
    fun notesSelectionBarIsMovableTabbedPanel() {
        openKind("Not seçim", CanvasKind.NOTES, listOf(line().copy(brushType = BrushType.NOTE_BALLPOINT)))
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        waitFor { vm().selectedIds.value.isNotEmpty() }
        waitFor { exists("v56_bottom_panel") }
    }
}
