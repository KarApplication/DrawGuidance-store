package com.karapp.drawguidance

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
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
import com.karapp.drawguidance.ui.screens.canvasedit.components.SelectionTiles
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v59 madde 1–2: uygulamadan atan pencereler. Vektörel çizimde Renk ayarları ve Nesne › Efektler › Efekt listesi açılınca
 * uygulama kapanıyordu (açılır alanın içinde iç içe dikey kaydırma: sonsuz yükseklik). Bu test seçimi düzenleyen bütün
 * açılır alanları sırayla açar; biri çökerse test düşer. Sanatsal çizimde Seç çubuğunun düğmeleri görünür (boş değil).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V59CrashSweepUiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun open(name: String, kind: CanvasKind, strokes: List<Stroke>) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val c = repo().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind)
            repo().saveStrokes(c.localId, listOf(strokes))
        }
        waitForText(name)
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name && vm().canvas.value?.strokes?.size == strokes.size }
    }

    private fun tap(tag: String) {
        waitFor { exists(tag) }
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.onNodeWithTag(tag).performClick()
    }

    private fun closeInline() {
        tap("v59_inline_close")
        waitFor { !exists("v59_inline_panel") }
    }

    private fun sample() = listOf(
        Stroke("a", List(8) { StrokePoint(200f + it * 40f, 300f + (it % 2) * 30f) }, "#203040", BrushType.MARKER, 14f, 1f, 0),
        Stroke("b", List(8) { StrokePoint(200f + it * 40f, 600f) }, "#AA3040", BrushType.INK_PEN, 8f, 1f, 0),
    )

    private fun tapDescribed(label: String, row: String) {
        val m = hasContentDescription(label) and hasAnyAncestor(hasTestTag(row))
        waitFor { compose.onAllNodes(m).fetchSemanticsNodes().isNotEmpty() }
        runCatching { compose.onNode(m).performScrollTo() }
        compose.onNode(m).performClick()
    }

    @Test
    fun vectorDrawingInlinePanelsOpenWithoutCrash() {
        open("Çökme vektörel", CanvasKind.ART, sample())
        compose.runOnIdle { vm().setMode(EditMode.SELECT); vm().selectAll(); vm().chooseMode(EditMode.EDIT_PICK) }
        waitFor { exists("tool_row_context") && vm().selectedIds.value.size == 2 }
        val ctx = compose.activity
        // Renk ayarları (açılır alan)
        tapDescribed(ctx.getString(R.string.v56_color_adjust), "tool_row_context")
        waitFor { exists("v56_color_adjust_dialog") }
        closeInline()
        // Desen
        tapDescribed(ctx.getString(R.string.v56_pattern), "tool_row_context")
        waitFor { exists("v56_pattern_apply") }
        closeInline()
        // Nesne › Efektler › Efekt listesi
        tapDescribed(ctx.getString(R.string.v56_object_menu), "tool_row_context")
        waitFor { exists("v56_object_menu") }
        tap("v56_objcat_effects")
        tap("v56_effects_list")
        waitFor { exists("v56_effects_dialog") }
        closeInline()
        // Nesne › Tekrarla (doğrusal, dairesel, ızgara)
        tap("v56_tab_object")
        tap("v56_objcat_repeat")
        for (k in listOf("linear", "radial", "grid")) {
            tap("v56_repeat_$k")
            waitFor { exists("v56_repeat_dialog") }
            closeInline()
        }
        // Dönüştür panelinin açılır alanları (yaslama, referans noktası, sayısal değer)
        tapDescribed(ctx.getString(R.string.v56_transform), "tool_row_context")
        for (t in listOf("v56_tf_snapping", "v56_tf_pivot", "v56_tf_numeric")) {
            if (!exists(t)) continue
            tap(t)
            waitFor { exists("v59_inline_panel") }
            closeInline()
        }
        tap("v56_tf_cancel")
        assertTrue(vm().canvas.value!!.strokes.size >= 2)
    }

    @org.junit.Ignore("v64 K4: sanatsal çizim gelişmiş menü düzenine ve yeni şekil kütüphanelerine geçti; yeni kurallar V64K4Test'te")

    @Test
    fun artisticSelectionShowsReadableTilesAndOpensPanels() {
        open("Çökme sanatsal", CanvasKind.SIMPLE_ART, sample())
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        waitFor { vm().selectedIds.value.isNotEmpty() && exists("selection_tiles") }
        // Düğmeler sabit genişlikte (eşit paylaşımda simgeler sığmıyordu)
        val tile = compose.onNodeWithTag("sel_fill_gradient").fetchSemanticsNode().boundsInRoot
        val density = compose.activity.resources.displayMetrics.density
        assertTrue("kutucuk genişliği ${tile.width / density}", tile.width / density >= SelectionTiles.WIDTH_DP - 1)
        tap("sel_v56_color_adjust_open")
        waitFor { exists("v56_color_adjust_dialog") }
        closeInline()
        tap("sel_v56_pattern_open")
        waitFor { exists("v56_pattern_apply") }
        closeInline()
        tap("sel_v56_object_menu_open")
        waitFor { exists("v56_object_menu") }
        tap("v56_objcat_effects")
        tap("v56_effects_list")
        waitFor { exists("v56_effects_dialog") }
        closeInline()
    }
}
