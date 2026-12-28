package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.RasterFx
import com.karapp.drawguidance.data.model.RasterFxOps
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.drawing.V64LiveFx
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.components.BucketPaint
import com.karapp.drawguidance.ui.screens.canvasedit.components.CanvasPick
import com.karapp.drawguidance.ui.screens.canvaslist.components.CanvasFormInitial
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

/** v64 K15 (yapay zekâ önerisi kapalı) ve K19 (canlı raster efekt modeli ve kaydı). */
class V64K15K20RulesTest {
    private fun rect() = ShapeFactory.build(
        ShapeKind.RECTANGLE, Offset(100f, 100f), Offset(300f, 200f), ShapeStyle(strokeColorHex = "#123456", strokeWidth = 6f, fillColorHex = "#FF0000"), id = "r", order = 1,
    )!!

    @Test
    fun newCanvasFormHasAiOff() {
        assertFalse(CanvasFormInitial().aiEnabled)
    }

    @Test
    fun liveFxAddReplaceClearAndSave() {
        val a = RasterFxOps.add(rect(), RasterFx("gaussian_blur", mapOf("radius" to 6f)))
        assertTrue(RasterFxOps.has(a))
        val b = RasterFxOps.add(a, RasterFx("invert"))
        assertEquals(listOf("gaussian_blur", "invert"), b.style2!!.rasterFx.map { it.id })
        val c = RasterFxOps.add(b, RasterFx("grayscale"), replaceLast = true)
        assertEquals(listOf("gaussian_blur", "grayscale"), c.style2!!.rasterFx.map { it.id })
        // Kaldırınca stil boşsa hiç yazılmaz; şekil vektör kalır
        val cleared = RasterFxOps.clear(c)
        assertNull(cleared.style2)
        assertNotNull(cleared.shape)
        // Kayıt: efekt ve ayarları saklanır, eski kayıtlar etkilenmez
        val doc = ContentCodec.decodeDocument(ContentCodec.encodePages(listOf(listOf(c))))
        assertEquals(c.style2!!.rasterFx, doc.pages[0][0].style2!!.rasterFx)
        assertFalse(RasterFxOps.eligible(c.copy(brushType = BrushType.IMAGE)))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K15K20UiTest : V33EditorBase() {
    private fun open(name: String, kind: CanvasKind, strokes: List<Stroke> = emptyList()) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking {
            val repo = GlobalContext.get().get<CanvasRepository>()
            val c = repo.createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind)
            if (strokes.isNotEmpty()) repo.saveStrokes(c.localId, listOf(strokes))
        }
        waitForText(name)
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.strokes?.size == strokes.size }
    }

    private fun strokes() = vm().canvas.value!!.strokes

    private fun rect() = ShapeFactory.build(
        ShapeKind.RECTANGLE, Offset(200f, 200f), Offset(500f, 400f), ShapeStyle(strokeColorHex = "#123456", strokeWidth = 8f, fillColorHex = "#FF0000"), id = "r", order = 1,
    )!!

    /** K16: referans görseli gizlenir, yeniden gösterilir ve kaldırılır (geri alınabilir). */
    @Test
    fun referenceCanBeHiddenAndRemoved() {
        val img = Stroke("img", listOf(StrokePoint(700f, 700f), StrokePoint(900f, 900f)), "#000000", BrushType.IMAGE, 1f, 1f, 9, assetId = "x")
        open("Referans", CanvasKind.SIMPLE_ART, listOf(img))
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        compose.runOnIdle { assertTrue(vm().makeReference()) }
        val id = vm().referenceLayerId()
        assertNotNull(id)
        compose.runOnIdle { vm().toggleReferenceVisible() }
        waitFor { vm().canvas.value!!.layers.first { it.id == id }.visible == false }
        compose.runOnIdle { vm().toggleReferenceVisible() }
        waitFor { vm().canvas.value!!.layers.first { it.id == id }.visible }
        compose.runOnIdle { vm().removeReference() }
        waitFor { vm().referenceLayerId() == null && strokes().none { it.id == "img" } }
        compose.runOnIdle { vm().undo() }
        waitFor { vm().referenceLayerId() != null && strokes().any { it.id == "img" } }
    }

    /** K17: aynı anda tek tuval aracı. */
    @Test
    fun toolsAreMutuallyExclusive() {
        open("Tek araç", CanvasKind.SIMPLE_ART)
        compose.runOnIdle { vm().toggleColorize() }
        assertTrue(vm().colorize.value)
        compose.runOnIdle { vm().toggleCanvasPick(CanvasPick.MEASURE) }
        assertFalse("ölçü açılınca renklendirme kapanır", vm().colorize.value)
        assertEquals(CanvasPick.MEASURE, vm().canvasPick.value)
        compose.runOnIdle { vm().selectBrush(BrushType.PENCIL) }
        assertEquals("fırça seçilince ölçü kapanır", CanvasPick.NONE, vm().canvasPick.value)
        compose.runOnIdle { vm().startBucket(BucketPaint("#FF0000", null)) }
        assertEquals(CanvasPick.BUCKET, vm().canvasPick.value)
        compose.runOnIdle { vm().toggleColorize() }
        assertNull("renklendirme açılınca boya kutusu kapanır", vm().bucket.value)
        assertEquals(CanvasPick.NONE, vm().canvasPick.value)
        // Renklendirme fırçayla karalanır: fırça seçmek onu kapatmaz
        compose.runOnIdle { vm().selectBrush(BrushType.MARKER) }
        assertTrue(vm().colorize.value)
    }

    /** K19: vektörel çizimde efekt canlı efekt olur (şekil kalır), değiştirilir ve kaldırılır; sonuç resim olarak çizilir. */
    @Test
    fun liveRasterFxOnVectorShape() {
        open("Canlı efekt", CanvasKind.ART, listOf(rect()))
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        compose.runOnIdle { assertTrue(vm().fxLiveTarget(setOf("r"))); assertTrue(vm().applyFx("grayscale", emptyMap())) }
        waitFor { RasterFxOps.has(strokes().single()) }
        val s = strokes().single()
        assertEquals(BrushType.SHAPE, s.brushType)
        assertNotNull(s.shape)
        val out = V64LiveFx.now(s)
        assertNotNull(out)
        // Efekt payı elemanın dışına taşar; gri tonlamada kırmızı dolgu griye döner
        val (img, r) = out!!
        assertTrue(r.left < 200f && r.right > 500f)
        val bmp = com.karapp.drawguidance.platform.Compat.readable(img.asAndroidBitmap())
        val px = bmp.getPixel((bmp.width * 0.5f).toInt(), (bmp.height * 0.5f).toInt())
        val red = android.graphics.Color.red(px); val green = android.graphics.Color.green(px)
        assertTrue("gri: $red $green", kotlin.math.abs(red - green) < 6)
        // Değiştir: son efektin yerine
        assertEquals("grayscale", vm().selectionLiveFx()?.id)
        compose.runOnIdle { vm().applyFx("invert", emptyMap(), replaceLast = true) }
        waitFor { strokes().single().style2?.rasterFx?.map { it.id } == listOf("invert") }
        // Kaldır (tek geri alma adımı)
        compose.runOnIdle { vm().clearLiveFx() }
        waitFor { !RasterFxOps.has(strokes().single()) }
        compose.runOnIdle { vm().undo() }
        waitFor { RasterFxOps.has(strokes().single()) }
    }

    /** K19: sanatsal çizimde boya katmanındaki elemanlar canlı efekt almaz (piksele çevrilir); vektör katmanındakiler alır. */
    @Test
    fun artisticLiveFxOnlyOnVectorLayer() {
        open("Sanatsal efekt", CanvasKind.SIMPLE_ART, listOf(rect()))
        compose.runOnIdle { assertFalse(vm().fxLiveTarget(setOf("r"))) }
        compose.runOnIdle { vm().setLayerVector(vm().activeLayer.value, true) }
        waitFor { vm().canvas.value!!.layers.any { it.vector } }
        compose.runOnIdle { assertTrue(vm().fxLiveTarget(setOf("r"))) }
    }

    /** K20: not almada alt panelin seçim düğmeleri tek satırda, yatay kaydırmalı. */
    @Test
    fun notesSelectionTilesScrollHorizontally() {
        open("Not paneli", CanvasKind.NOTES)
        compose.runOnIdle { vm().tables.openCreate() }
        waitFor { exists("table_insert") }
        compose.onNode(hasTestTag("table_insert"), useUnmergedTree = true).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitFor { strokes().isNotEmpty() }
        compose.runOnIdle { vm().chooseMode(EditMode.SELECT); vm().selectAll() }
        waitFor { exists("selection_tiles") }
        val node = compose.onNode(hasTestTag("selection_tiles"), useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("yatay kaydırma", node.config.contains(SemanticsProperties.HorizontalScrollAxisRange))
    }
}
