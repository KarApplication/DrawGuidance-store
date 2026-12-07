package com.karapp.drawguidance

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.koin.core.context.GlobalContext

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@org.robolectric.annotation.Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K24EraserUiTest : V33EditorBase() {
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

    private fun threeLines() = (0 until 3).map { i -> Stroke("l$i", List(20) { k -> StrokePoint(200f + k * 30f, 300f + i * 150f) }, "#203040", BrushType.PENCIL, 16f, 1f, i) }

    private fun darkPixels(): Int {
        val c = vm().canvas.value!!
        val bmp = com.karapp.drawguidance.ui.drawing.StrokeRenderer.renderViewportCache(
            com.karapp.drawguidance.data.model.Layers.visible(c.strokes, c.layers), 1000, 1000, 1f, androidx.compose.ui.geometry.Offset.Zero,
            androidx.compose.ui.geometry.Rect(0f, 0f, 1000f, 1000f), layers = c.layers,
        )
        val px = bmp.toPixelMap()
        var n = 0
        for (y in 0 until px.height step 2) for (x in 0 until px.width step 2) if (px[x, y].alpha > 0.3f) n++
        return n
    }

    /** Yoğun noktalı zikzak (parmakla çizilmiş gibi): [x0]..[x1] arası, y [top]..[bottom]. */
    private fun zigzag(x0: Float, x1: Float, top: Float, bottom: Float, step: Float = 14f): List<StrokePoint> {
        val out = ArrayList<StrokePoint>()
        var x = x0; var down = true
        while (x < x1) {
            val ya = if (down) top else bottom; val yb = if (down) bottom else top
            for (k in 0..40) out += StrokePoint(x + step * k / 40f, ya + (yb - ya) * k / 40f)
            x += step; down = !down
        }
        return out
    }

    private fun settle() = repeat(12) { Thread.sleep(150); compose.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }

    @Test fun vectorQuickPasses() = quickPasses(CanvasKind.ART)
    @Test fun artisticQuickPasses() = quickPasses(CanvasKind.SIMPLE_ART)

    /** Üç çizgi ayrı ayrı, art arda (beklemeden) üç silgi geçişiyle tamamen silinir; sonra yeni bir çizgi çizilir. */
    private fun quickPasses(kind: CanvasKind) {
        open("Hızlı $kind", kind, threeLines())
        compose.runOnIdle { vm().selectBrush(BrushType.ERASER) }
        for (i in 0 until 3) compose.runOnIdle { vm().onStrokeFinished(zigzag(170f, 800f, 270f + i * 150f, 330f + i * 150f)) }
        settle()
        org.junit.Assert.assertEquals("üç geçişten sonra hiçbir şey görünmez", 0, darkPixels())
        compose.runOnIdle { vm().selectBrush(BrushType.PENCIL) }
        compose.runOnIdle { vm().onStrokeFinished(listOf(StrokePoint(100f, 900f), StrokePoint(300f, 900f), StrokePoint(500f, 900f))) }
        settle()
        val ink = darkPixels(); org.junit.Assert.assertTrue("yeni çizgi görünür, silinenler geri gelmez: $ink", ink in 100..900)
        compose.runOnIdle { vm().undo() }
        settle()
        org.junit.Assert.assertEquals(0, darkPixels())
        compose.runOnIdle { vm().undo() }
        settle()
        val one = darkPixels(); org.junit.Assert.assertTrue("son geçiş geri alınınca yalnız bir çizgi döner: $one", one in 900..1400)
    }

}
