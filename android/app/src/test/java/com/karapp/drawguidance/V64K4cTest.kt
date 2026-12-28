package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.components.CanvasPick
import com.karapp.drawguidance.ui.screens.canvasedit.state.V64Krita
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
import kotlin.math.cos
import kotlin.math.sin

/** v64 K4c: Krita gibi sanatsal çizim (boya/vektör katmanı, şekil araçlarının fırçaya dönüşmesi, seçimler, araçlar). */
class V64K4cRulesTest {
    private fun rect(fill: String? = null) = ShapeFactory.build(
        ShapeKind.RECTANGLE, Offset(0f, 0f), Offset(100f, 50f), ShapeStyle(strokeColorHex = "#123456", strokeWidth = 4f, fillColorHex = fill), id = "r", order = 3,
    )!!

    @Test
    fun rasterizeTurnsShapeIntoBrushStroke() {
        val out = V64Krita.rasterize(rect(), BrushType.CHARCOAL, 9f, 0.8f)
        assertEquals(1, out.size)
        val s = out.single()
        assertNull(s.shape)
        assertEquals(BrushType.CHARCOAL, s.brushType)
        assertEquals("#123456", s.colorHex)
        assertEquals(9f, s.sizePx); assertEquals(0.8f, s.opacity)
        // Köşeler korunsun diye sık noktalar; kapalı yol başa döner
        assertTrue(s.points.size > 40)
        assertEquals(s.points.first().x, s.points.last().x, 0.01f)
        // Dolgulu şekil: altında dolgu, ikisi bir grup
        val filled = V64Krita.rasterize(rect("#FF0000"), BrushType.PENCIL, 4f, 1f)
        assertEquals(2, filled.size)
        assertNotNull(filled[0].shape); assertEquals("#FF0000", filled[0].shape!!.style.fillColorHex)
        assertEquals(filled[0].groupId, filled[1].groupId)
        // Silgi seçiliyse kalemle
        assertEquals(BrushType.PENCIL, V64Krita.rasterize(rect(), BrushType.ERASER, 4f, 1f).single().brushType)
    }

    @Test
    fun geometryHelpers() {
        assertTrue(V64Krita.insideEllipse(Offset(0f, 0f), Offset(100f, 50f), Offset(50f, 25f)))
        assertFalse(V64Krita.insideEllipse(Offset(0f, 0f), Offset(100f, 50f), Offset(2f, 2f)))
        assertEquals(48, V64Krita.ellipse(Offset(0f, 0f), Offset(10f, 10f)).size)
        val (len, ang) = V64Krita.measure(Offset(0f, 0f), Offset(30f, -40f))
        assertEquals(50f, len, 0.01f); assertEquals(53.13f, ang, 0.05f)
        val ink = Stroke("a", listOf(StrokePoint(10f, 10f), StrokePoint(50f, 10f)), "#000000", BrushType.PENCIL, 4f, 1f, 0)
        val snapped = V64Krita.magnetic(listOf(Offset(12f, 14f), Offset(200f, 200f)), listOf(ink), 10f)
        assertEquals(Offset(10f, 10f), snapped[0]); assertEquals(Offset(200f, 200f), snapped[1])
        // Bitişik: dokunan ve benzer renkli zincir; uzak ya da farklı renk dışarıda
        fun line(id: String, x: Float, color: String) = Stroke(id, listOf(StrokePoint(x, 0f), StrokePoint(x + 20f, 0f)), color, BrushType.PENCIL, 4f, 1f, 0)
        val strokes = listOf(line("1", 0f, "#FF0000"), line("2", 18f, "#FE0101"), line("3", 36f, "#FF0000"), line("4", 200f, "#FF0000"), line("5", 54f, "#00FF00"))
        assertEquals(setOf("1", "2", "3"), V64Krita.contiguous(strokes, "1", 2f, 0.1f))
    }

    @Test
    fun layerKindAndTreeSurviveSaving() {
        val layers = listOf(Layer.Default, Layer("g", "Grup", group = true), Layer("v", "Vektör 1", vector = true, parentId = "g", collapsed = false))
        val bytes = ContentCodec.encodePages(listOf(emptyList()), layers = layers)
        val doc = ContentCodec.decodeDocument(bytes)
        assertEquals(layers, doc.layers)
        assertTrue(doc.extras.isEmpty)
        // Ek bilgisi olmayan katmanlar eski biçimde kalır
        assertFalse(ContentCodec.requiresV11(ContentCodec.Document(listOf(emptyList()), listOf(Layer.Default))))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K4cUiTest : V33EditorBase() {
    private fun open(name: String, strokes: List<Stroke> = emptyList()) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val repo = GlobalContext.get().get<CanvasRepository>()
            val c = repo.createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.SIMPLE_ART)
            if (strokes.isNotEmpty()) repo.saveStrokes(c.localId, listOf(strokes))
        }
        waitForText(name)
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.strokes?.size == strokes.size }
    }

    private fun ring(id: String, cx: Float, cy: Float, r: Float, color: String = "#000000") = Stroke(
        id, (0..60).map { i -> val a = i / 60.0 * 2 * Math.PI; StrokePoint(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat()) }, color, BrushType.PENCIL, 6f, 1f, 0,
    )

    private fun strokes() = vm().canvas.value!!.strokes

    @Test
    fun shapeToolsFollowLayerKind() {
        open("Krita katman")
        compose.runOnIdle { vm().selectBrush(BrushType.CHARCOAL); vm().artisticShape(ShapeKind.RECTANGLE); vm().addShapeAt("g1", Offset(300f, 300f)) }
        waitFor { strokes().isNotEmpty() }
        // Boya katmanı: dikdörtgen kömür fırçasıyla çizgi olur
        assertTrue(strokes().all { it.shape == null || it.id.startsWith("inkfill-") })
        assertTrue(strokes().any { it.brushType == BrushType.CHARCOAL })
        // Vektör katmanı: düzenlenebilir şekil kalır
        val n = strokes().size
        compose.runOnIdle { vm().addVectorLayer(); vm().artisticShape(ShapeKind.ELLIPSE); vm().addShapeAt("g2", Offset(600f, 600f)) }
        waitFor { strokes().size > n }
        assertTrue(vm().activeLayerIsVector())
        assertTrue(strokes().any { it.shape?.kind == ShapeKind.ELLIPSE.name })
        // Ekle menüsündeki kütüphane şekli boya katmanında da şekil kalır (araç değil)
        assertEquals(2, vm().canvas.value!!.layers.size)
        compose.runOnIdle { vm().setLayerVector(vm().activeLayer.value, false) }
        waitFor { !vm().activeLayerIsVector() }
        // Katmanlar panelinde iki tür düğmesi
        compose.runOnIdle { vm().togglePanel(com.karapp.drawguidance.ui.screens.canvasedit.PanelTab.LAYERS) }
        waitFor { exists("v64_layer_add_vector") && exists("v64_layer_add_paint") }
    }

    @Test
    fun selectionsAndTools() {
        val a = ring("a", 200f, 200f, 60f, "#FF0000")
        val b = ring("b", 270f, 200f, 30f, "#FF0101")
        val far = ring("far", 800f, 800f, 40f, "#FF0000")
        val dot = Stroke("dot", listOf(StrokePoint(500f, 500f), StrokePoint(510f, 505f)), "#0000FF", BrushType.PENCIL, 6f, 1f, 0)
        open("Krita seçim", listOf(a, b, far, dot))
        // Elips seçim: kutunun içteki elipsine girenler
        compose.runOnIdle { vm().toggleCanvasPick(CanvasPick.ELLIPSE_SELECT) }
        assertEquals(EditMode.SELECT, vm().mode.value)
        compose.runOnIdle { vm().kritaGesture(CanvasPick.ELLIPSE_SELECT, listOf(Offset(100f, 100f), Offset(320f, 300f))) }
        waitFor { vm().selectedIds.value == setOf("a", "b") }
        // Bitişik seçim: dokunulan halka ve ona değen benzer renkli halka
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().clearSelection(); vm().kritaGesture(CanvasPick.CONTIGUOUS_SELECT, listOf(Offset(140f, 200f)), 8f) }
        waitFor { vm().selectedIds.value == setOf("a", "b") }
        // Ölçü
        compose.runOnIdle { vm().kritaGesture(CanvasPick.MEASURE, listOf(Offset(0f, 0f), Offset(300f, 400f))) }
        assertEquals(Offset(0f, 0f) to Offset(300f, 400f), vm().lastMeasure.value)
        // Akıllı yama: alandaki iz kalkar, yerine dolgu gelir
        compose.runOnIdle { vm().smartPatch(listOf(Offset(450f, 450f), Offset(560f, 450f), Offset(560f, 560f), Offset(450f, 560f))) }
        waitFor { strokes().none { it.id == "dot" } && strokes().any { it.brushType == BrushType.LASSO_FILL } }
    }

    @Test
    fun colorizeAndReference() {
        val img = Stroke("img", listOf(StrokePoint(700f, 700f), StrokePoint(900f, 900f)), "#000000", BrushType.IMAGE, 1f, 1f, 9, assetId = "x")
        open("Krita renk", listOf(ring("ring", 400f, 400f, 120f), img))
        compose.runOnIdle { vm().toggleColorize() }
        assertTrue(vm().colorize.value)
        assertEquals(EditMode.DRAW, vm().mode.value)
        compose.runOnIdle {
            vm().updateBrushColor("#43A047")
            vm().onStrokeFinished(listOf(StrokePoint(390f, 400f), StrokePoint(400f, 405f), StrokePoint(410f, 400f)))
        }
        waitFor { strokes().size == 3 }
        val painted = vm().applyColorize()
        assertEquals(1, painted)
        assertFalse(vm().colorize.value)
        waitFor { strokes().any { it.id == "inkfill-ring" && it.shape?.style?.fillColorHex.equals("#43A047", true) } }
        assertTrue(strokes().none { it.points.size == 3 })
        // Referans görsel: seçili resim yarı saydam, kilitli "Referans" katmanına
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); assertTrue(vm().selectOnlyAt(800f, 800f, 8f)) }
        assertEquals(setOf("img"), vm().selectedIds.value)
        compose.runOnIdle { assertTrue(vm().makeReference()) }
        val layer = vm().canvas.value!!.layers.last()
        assertEquals("Referans", layer.name); assertTrue(layer.locked); assertEquals(0.5f, layer.opacity)
        assertEquals(layer.id, strokes().first { it.id == "img" }.layerId)
    }
}
