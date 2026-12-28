package com.karapp.drawguidance

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.TableShape
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.components.V64Table
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 K8: 9×9 ızgaranın hücre hesabı. */
class V64K8GridTest {
    @Test
    fun cellAt() {
        val s = IntSize(900, 900)
        assertEquals(1 to 1, V64Table.cellAt(5f, 5f, s))
        assertEquals(5 to 4, V64Table.cellAt(350f, 450f, s))
        assertEquals(9 to 9, V64Table.cellAt(2000f, 2000f, s))
        assertEquals(1 to 1, V64Table.cellAt(-10f, -10f, s))
        assertEquals(1 to 1, V64Table.cellAt(10f, 10f, IntSize.Zero))
    }
}

/** v64 K8: ızgaradan tablo ekleme ve Seç panelinden satır/sütun ve ayarlar. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K8TableUiTest : V33EditorBase() {
    private fun open(name: String) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, 1000, 1400, "#FFFFFF", aiEnabled = false, kind = CanvasKind.NOTES) }
        waitForText(name)
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value != null }
    }

    private fun node(tag: String, text: String): SemanticsNodeInteraction {
        val m: SemanticsMatcher = hasTestTag(tag) or hasTestTag("tool_$tag") or hasText(text) or hasContentDescription(text)
        return compose.onAllNodes(m, useUnmergedTree = true)[0]
    }

    private fun table() = vm().canvas.value!!.strokes.first { TableShape.isTable(it.shape?.kind) }
    private fun p() = table().shape!!.params.orEmpty()

    @Test
    fun gridThenSelectPanel() {
        open("Not tablosu")
        compose.runOnIdle { vm().tables.openCreate() }
        waitFor { exists("table_create_sheet") && exists("v64_table_grid") }
        compose.onNode(hasTestTag("v64_table_cell_4_3"), useUnmergedTree = true).performTouchInput { click() }
        waitForText("5 × 4")
        compose.onNode(hasTestTag("table_insert"), useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        waitFor { vm().canvas.value!!.strokes.any { TableShape.isTable(it.shape?.kind) } }
        assertEquals(5, TableShape.rows(p())); assertEquals(4, TableShape.cols(p()))
        assertEquals(setOf(table().id), vm().selectedIds.value)

        // Seç panelindeki tablo araçları
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        waitFor { vm().selectedIds.value == setOf(table().id) }
        waitFor { compose.onAllNodes(hasText("Son satırı sil") or hasContentDescription("Son satırı sil"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        node("v64_table_row_remove", "Son satırı sil").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { TableShape.rows(p()) == 4 }
        node("v64_table_col_add", "Sağa sütun ekle").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { TableShape.cols(p()) == 5 }
        node("v64_table_hr", "Başlık satırı").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { p()["hr"] == "0" }
        node("v64_table_border", "Çizgiler").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { p()["border"] == "outer" }
        // Tek geri alma adımı: çizgiler eski haline
        compose.runOnIdle { vm().undo() }
        waitFor { p()["border"] == "all" }
        node("v64_table_settings", "Tabloyu düzenle").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { vm().tables.editing.value == table().id }
    }
}
