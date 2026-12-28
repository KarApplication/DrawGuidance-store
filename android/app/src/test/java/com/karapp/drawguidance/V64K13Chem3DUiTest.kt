package com.karapp.drawguidance

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 K13 (kimya Madde 4): 3B şekil penceresinde formülden molekül ve kristal örgüsü. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K13Chem3DUiTest : V23EditorBase() {
    private fun field() = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("chem3d_formula")))

    @Test
    fun moleculeFromFormulaToCanvas() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        createCanvasAndOpen("3B molekül"); addMenu("3B şekil ekle"); waitFor { exists("model3d_picker") }
        compose.onNodeWithText("Kimya").performScrollTo().performClick(); waitFor { exists("chem3d_panel") }
        // hatalı yazımda neden söylenir, düzeltince model gelir
        field().performScrollTo().performTextInput("Xx9"); waitFor { exists("param_error") }
        field().performTextClearance(); field().performTextInput("C6H12O6"); waitFor { exists("chem3d_result") }
        field().performTextClearance(); field().performTextInput("C1CCCCC1"); waitFor { exists("chem3d_ring_note") }
        field().performTextClearance(); field().performTextInput("H2O"); waitFor { exists("chem3d_result") }
        compose.onNodeWithTag("chem3d_view_fill").performScrollTo().performClick(); settleFor(600); shotAll("v64-k13-chem3d")
        // örgü: 2 hücre
        compose.onNodeWithTag("chem3d_lattice_bcc").performScrollTo().performClick(); compose.onNodeWithTag("chem3d_cells_2").performScrollTo().performClick(); waitFor { exists("chem3d_lattice_result") }
        compose.onNodeWithTag("chem3d_result").performScrollTo().performClick(); waitForText("Seçili: su")
        compose.onNodeWithTag("model3d_add_button").performClick(); waitFor { exists("model3d_angle") }
        compose.onNodeWithTag("model3d_angle_confirm").performClick(); waitFor(30_000) { canvas().strokes.any { it.model != null } }
        assertTrue(canvas().strokes.first { it.model != null }.model != null)
    }
}
