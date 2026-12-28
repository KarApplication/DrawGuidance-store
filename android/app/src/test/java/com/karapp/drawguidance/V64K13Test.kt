package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** v64 K13 (fen planı Madde 7): "Başka yapı" izomerler arasında gezer, adlı yapı doğrudan seçilir, yeni formül seçimi siler. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K13UiTest : V33EditorBase() {
    private fun has(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun click(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
    private fun shape(): Stroke = canvas().strokes.single { it.brushType == BrushType.SHAPE }
    private fun chosen() = shape().shape!!.params?.get("structure")

    private fun openMolecule(kind: String = "sci.chem.molecule") {
        val s = com.karapp.drawguidance.ui.drawing.ShapeFactory.build(
            com.karapp.drawguidance.content.library.ShapeLibrary.PREFIX + kind, Offset(100f, 100f), Offset(1100f, 800f),
            com.karapp.drawguidance.data.model.ShapeStyle(strokeColorHex = "#263238", strokeWidth = 3f), id = "p", order = 0,
        )!!
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val repo = GlobalContext.get().get<CanvasRepository>()
            val c = repo.createCanvas("Molekül", 1200, 900, "#FFFFFF", false, kind = CanvasKind.NOTES)
            repo.saveStrokes(c.localId, listOf(listOf(s)))
        }
        waitForText("Molekül")
        compose.onNodeWithText("Molekül").performClick()
        waitFor { compose.onAllNodesWithTag("drawing_canvas").fetchSemanticsNodes().isNotEmpty() }
        mode("Düzenle")
        val size = canvasSize()
        val m = 2 * 24f * compose.density.density
        val scale = minOf((size.x - m) / 1200f, (size.y - m) / 900f)
        val p = shape().points.minByOrNull { abs(it.x - 600f) + abs(it.y - 450f) }!!
        tap(Offset((size.x - 1200f * scale) / 2f + p.x * scale, (size.y - 900f * scale) / 2f + p.y * scale))
        waitFor { vm().mode.value == EditMode.SHAPE_EDIT && has("param_controls") }
    }

    /** F2: birim seçilir, oklar ve değerler gizlenir; seçimler kaydedilir, tabana dönünce silinir. */
    @Test
    fun unitsAndVisibility() {
        openMolecule("sci.phys.free_body")
        val all = shape().shape!!.params.orEmpty()
        assertFalse(has("param_show_row"))
        click("param_show_toggle"); waitFor { has("param_show_row") }
        click("param_show_a"); waitFor { shape().shape!!.params?.get("__hide") == "a" }
        click("param_show_v"); waitFor { shape().shape!!.params?.get("__hide") == "av" }
        click("param_show_a"); waitFor { shape().shape!!.params?.get("__hide") == "v" }
        click("param_show_v"); waitFor { shape().shape!!.params?.get("__hide") == null }
        click("param_unit_N_kgf"); waitFor { shape().shape!!.params?.get("__u:N") == "kgf" }
        waitFor { compose.onAllNodesWithText("kgf", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size > 1 }
        click("param_unit_N_N"); waitFor { shape().shape!!.params?.get("__u:N") == null }
        assertEquals(all.filterKeys { it.startsWith("__") }, shape().shape!!.params.orEmpty().filterKeys { it.startsWith("__") })
    }

    @Test
    fun otherStructureCyclesAndNamedChipSelects() {
        openMolecule()
        // varsayılan yarı açık formül (C2H5OH) tek yapıdır: düğme yok
        assertFalse(has("param_variant_next"))
        compose.runOnIdle { vm().paramShapes.applyFormula("C4H10O") }
        waitFor { has("param_variant_next") }
        compose.onNodeWithText("Başka yapı (1/7)", useUnmergedTree = true).assertExists()
        click("param_variant_1") // dietil eter
        waitFor { chosen() == "CCOCC" }
        waitFor { compose.onAllNodesWithTag("param_variant_next", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        waitForText("Başka yapı (2/7)")
        click("param_variant_next")
        waitFor { chosen() == "CC(C)CO" }
        assertEquals("C4H10O", shape().shape!!.params?.get("formula"))
        // görünüm ve bilgi katmanları: görünüm tek seçim, katman aç/kapa
        click("param_choice_lewis")
        waitFor { shape().shape!!.params?.get("view") == "lewis" }
        click("param_choice_groups"); waitFor { shape().shape!!.params?.get("groups") == "groups" }
        click("param_choice_numbers"); waitFor { shape().shape!!.params?.get("numbers") == "numbers" }
        assertEquals("groups", shape().shape!!.params?.get("groups"))
        click("param_choice_groups"); waitFor { shape().shape!!.params?.get("groups").isNullOrEmpty() }
        assertEquals("CC(C)CO", chosen())
        compose.runOnIdle { vm().paramShapes.applyFormula("C2H6O") }
        waitFor { chosen() == null }
        waitForText("Başka yapı (1/2)")
        assertNull(chosen())
    }

    @Test
    fun projectionsAppearOnlyWhereTheyApply() {
        openMolecule()
        compose.runOnIdle { vm().paramShapes.applyFormula("etan") }
        waitFor { has("param_choice_newman") }
        assertFalse(has("param_choice_haworth")); assertFalse(has("param_choice_fischer")); assertFalse(has("param_step_dihedral"))
        click("param_choice_newman"); waitFor { has("param_step_dihedral") }
        assertFalse("atom katmanları izdüşümde yok", has("param_choice_numbers"))
        compose.runOnIdle { vm().paramShapes.applyFormula("glikoz") }
        waitFor { has("param_choice_haworth") && has("param_choice_fischer") }
        click("param_choice_haworth"); waitFor { has("param_choice_alpha") }
        assertFalse(has("param_step_dihedral"))
        click("param_choice_alpha"); waitFor { shape().shape!!.params?.get("anomer") == "alpha" }
        // uygun olmayan moleküle geçince not düşülür
        compose.runOnIdle { vm().paramShapes.applyFormula("su") }
        waitFor { has("param_notes") }
        assertFalse(has("param_choice_haworth"))
    }

    @Test
    fun equationShowsNetIonicView() {
        openMolecule("sci.chem.equation")
        waitFor { has("param_choice_eq_structures") }
        assertFalse("yanma tepkimesinde iyonik görünüm yok", has("param_choice_eq_net"))
        compose.runOnIdle { vm().paramShapes.applyFormula("AgNO3 + NaCl -> AgCl + NaNO3") }
        waitFor { has("param_choice_eq_net") && has("param_choice_eq_ionic") }
        click("param_choice_eq_net"); waitFor { shape().shape!!.params?.get("view") == "eq_net" }
        waitFor { has("param_notes") }
    }

    @Test
    fun circuitSwitchAndMagnetSetupFromChips() {
        openMolecule("sci.phys.circuit")
        assertFalse("açık devrede çözüm adımı yok", has("param_steps_toggle"))
        click("param_choice_circuit_closed")
        waitFor { shape().shape!!.params?.get("switch") == "circuit_closed" && has("param_steps_toggle") }
        compose.onNodeWithText("Anahtar kapalı", useUnmergedTree = true).assertExists()
        compose.runOnIdle { vm().paramShapes.applyFormula("I = 0,5") }
        waitFor { shape().shape!!.params?.get("R")?.toDouble() == 12.0 }
        click("param_choice_circuit_closed")
        waitFor { shape().shape!!.params?.get("switch").isNullOrEmpty() }
    }

    @Test
    fun thermometerWarnsOutsideTheScale() {
        openMolecule("sci.phys.thermometer")
        assertFalse(has("param_notes"))
        compose.onNodeWithText("35 … 42 °C", useUnmergedTree = true).assertExists()
        click("param_choice_range_body")
        waitFor { has("param_notes") } // 63 °C vücut ölçeğinin dışında
        compose.runOnIdle { vm().paramShapes.applyFormula("F = 98,6") }
        waitFor { abs((shape().shape!!.params?.get("T")?.toDouble() ?: 0.0) - 37.0) < 1e-3 && !has("param_notes") }
        click("param_choice_temp_f")
        waitFor { shape().shape!!.params?.get("unit") == "temp_f" }
    }
}
