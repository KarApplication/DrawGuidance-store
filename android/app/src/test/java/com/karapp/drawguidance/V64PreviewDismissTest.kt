package com.karapp.drawguidance

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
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

/** v64: Tekrarla paneli Tamam'a basılmadan kapatılınca önizleme asılı kalmaz; Tamam'dan sonra kopyalar belgede kalır. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V64PreviewDismissTest : V33EditorBase() {
    private fun tap(tag: String) { waitFor { exists(tag) }; runCatching { compose.onNodeWithTag(tag).performScrollTo() }; compose.onNodeWithTag(tag).performClick() }
    private fun count() = vm().canvas.value!!.strokes.size

    private fun openGrid() {
        waitFor { compose.onAllNodes(hasContentDescription("Nesne")).fetchSemanticsNodes().isNotEmpty() }
        runCatching { compose.onNode(hasContentDescription("Nesne")).performScrollTo() }
        compose.onNode(hasContentDescription("Nesne")).performClick()
        tap("v56_objcat_repeat"); tap("v56_repeat_grid")
        waitFor { count() > 1 }
    }

    @Test
    fun closingThePanelEndsThePreview() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas("Tekrar", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.ART) }
        waitForText("Tekrar"); compose.onAllNodes(hasText("Tekrar"))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == "Tekrar" }
        compose.runOnIdle {
            vm().onStrokeFinished(listOf(StrokePoint(100f, 100f), StrokePoint(160f, 160f)))
        }
        waitFor { count() == 1 }
        compose.runOnIdle { vm().setMode(EditMode.EDIT_PICK); vm().selectAll() }
        openGrid(); tap("v56_tab_close")
        waitFor { count() == 1 }
        assertEquals(1, count())
        openGrid(); val n = count(); tap("v56_repeat_apply")
        compose.waitForIdle()
        assertTrue(n > 1); assertEquals(n, count())
        tap("v56_tab_close"); compose.waitForIdle()
        assertEquals(n, count())
    }

    /** Boya kutusu ve gradyan kement dolgunun kendisini boyar; altına görünmeyen bir dolgu eklemez. */
    @Test
    fun bucketAndGradientPaintALassoFill() {
        val pts = (0..40).map { val a = it / 40f * 6.2831855f; StrokePoint(300 + 200 * kotlin.math.cos(a), 300 + 200 * kotlin.math.sin(a)) }
        val lasso = Stroke(id = "k", points = pts, colorHex = "#112233", brushType = com.karapp.drawguidance.data.model.BrushType.LASSO_FILL, sizePx = 4f, opacity = 1f, order = 0)
        val ink = com.karapp.drawguidance.ui.screens.canvasedit.editor.InkFill
        val red = ink.apply(listOf(lasso), setOf("k"), "#FF0000")
        assertEquals(listOf("#FF0000"), red.map { it.colorHex }); assertEquals("k", red[0].id)
        val shape = ink.lassoToShapes(listOf(lasso), setOf("k"), "#00FF00").single()
        assertEquals("k", shape.id); assertEquals(com.karapp.drawguidance.data.model.BrushType.SHAPE, shape.brushType)
        assertEquals("#00FF00", shape.shape!!.style.fillColorHex)
    }
}
