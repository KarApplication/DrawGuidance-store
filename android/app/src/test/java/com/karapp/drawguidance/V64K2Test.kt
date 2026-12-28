package com.karapp.drawguidance

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.data.model.V64VectorTools
import com.karapp.drawguidance.data.model.V64VectorTools.Reshape
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorTool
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
import kotlin.math.hypot

/** v64 K2: Düzenle › Vektör araçları (şekillendirme fırçaları, yol silgisi, birleştir, eğrilik çemberi, kalem, kementler). */
class V64K2RulesTest {
    private fun line(id: String, y: Float = 100f, n: Int = 11) =
        Stroke(id, (0 until n).map { StrokePoint(it * 20f, y) }, "#000000", BrushType.FINELINER, 4f, 1f, 0)

    @Test
    fun flagOnlyInVectorDrawing() {
        assertTrue(V56Flags.enabled(V56Flags.Feature.VECTOR_TOOLS, CanvasKind.ART))
        assertFalse(V56Flags.enabled(V56Flags.Feature.VECTOR_TOOLS, CanvasKind.SIMPLE_ART))
        assertFalse(V56Flags.enabled(V56Flags.Feature.VECTOR_TOOLS, CanvasKind.NOTES))
    }

    @Test
    fun brushesMoveOnlyPointsInsideRadius() {
        val s = listOf(line("a"))
        val ids = V64VectorTools.targets(s, emptySet(), Reshape.WARP)
        assertEquals(setOf("a"), ids)
        val prep = V64VectorTools.prepare(s, ids)
        assertTrue("sıklaştırıldı", prep[0].points.size > s[0].points.size)
        val warped = V64VectorTools.brush(prep, ids, Reshape.WARP, 100f, 100f, 0f, 30f, 40f, 1f)[0]
        assertTrue(warped.points.any { it.y > 110f })
        assertTrue("dairenin dışı değişmez", warped.points.filter { abs(it.x - 100f) >= 40f }.all { it.y == 100f })
        for (r in listOf(Reshape.TWIRL, Reshape.PUCKER, Reshape.BLOAT, Reshape.SCALLOP, Reshape.CRYSTALLIZE, Reshape.WRINKLE)) {
            val out = V64VectorTools.brush(prep, ids, r, 100f, 110f, 0f, 0f, 40f, 1f)[0]
            assertTrue("$r değiştirir", out.points != prep[0].points)
            // Aynı girdiyle aynı sonuç (önizleme ile kayıt aynı)
            assertEquals(out.points, V64VectorTools.brush(prep, ids, r, 100f, 110f, 0f, 0f, 40f, 1f)[0].points)
        }
        // Seçim varsa yalnız seçili eleman
        val two = listOf(line("a"), line("b", 300f))
        assertEquals(setOf("b"), V64VectorTools.targets(two, setOf("b"), Reshape.WARP))
    }

    @Test
    fun widthProfileGrowsAndThins() {
        val s = V64VectorTools.prepare(listOf(line("a")), setOf("a"))
        val wide = V64VectorTools.brush(s, setOf("a"), Reshape.WIDTH, 100f, 100f, 0f, 0f, 30f, 1f)[0]
        assertTrue(V64VectorTools.hasWidthProfile(wide))
        val mid = wide.points.indices.minBy { abs(wide.points[it].x - 100f) }
        assertTrue(V64VectorTools.widthAt(wide, mid) > 1.05f)
        // Uzaktaki nokta 1× kalır
        assertEquals(1f, V64VectorTools.widthAt(wide, 0), 0.01f)
        val thin = V64VectorTools.brush(listOf(wide), setOf("a"), Reshape.WIDTH, 100f, 100f, 0f, 0f, 30f, 1f, invert = true)[0]
        assertTrue(V64VectorTools.widthAt(thin, mid) < V64VectorTools.widthAt(wide, mid))
        // Şekle genişlik uygulanmaz
        assertFalse(V64VectorTools.canReshape(line("x").copy(shape = com.karapp.drawguidance.data.model.ShapeSpec("CIRCLE", emptyList())), Reshape.WIDTH))
    }

    @Test
    fun smoothFlattensZigzag() {
        val zig = Stroke("z", (0 until 21).map { StrokePoint(it * 10f, if (it % 2 == 0) 0f else 20f) }, "#000000", BrushType.FINELINER, 4f, 1f, 0)
        fun rough(s: Stroke) = s.points.zipWithNext().sumOf { abs(it.first.y - it.second.y).toDouble() }
        var out = listOf(zig)
        repeat(5) { out = V64VectorTools.brush(out, setOf("z"), Reshape.SMOOTH, 100f, 10f, 0f, 0f, 200f, 1f) }
        assertTrue(rough(out[0]) < rough(zig) * 0.6)
        assertEquals("uçlar yerinde", zig.points.first(), out[0].points.first())
    }

    @Test
    fun pathEraserSplitsAndJoinReconnects() {
        val prep = V64VectorTools.prepare(listOf(line("a")), setOf("a"))
        var n = 0
        val cut = V64VectorTools.brush(prep, setOf("a"), Reshape.PATH_ERASER, 100f, 100f, 0f, 0f, 15f, 1f) { "p${n++}" }
        assertEquals(2, cut.size)
        assertTrue(cut.all { s -> s.points.none { hypot(it.x - 100f, it.y - 100f) < 15f } })
        val joined = V64VectorTools.join(cut, cut.map { it.id }.toSet())!!
        assertEquals(1, joined.size)
        assertEquals(0f, joined[0].points.first().x, 0.01f)
        assertEquals(200f, joined[0].points.last().x, 0.01f)
        // Ters yönlü iki yol uç uca bağlanır
        val b = Stroke("b", listOf(StrokePoint(400f, 100f), StrokePoint(220f, 100f)), "#000000", BrushType.FINELINER, 4f, 1f, 0)
        val j2 = V64VectorTools.join(listOf(line("a"), b), setOf("a", "b"))!!
        assertEquals(1, j2.size)
        assertEquals(400f, j2[0].points.last().x, 0.01f)
        // Tek yol kapanır
        val closed = V64VectorTools.join(listOf(line("a")), setOf("a"))!![0]
        assertEquals(closed.points.first(), closed.points.last())
        assertNull(V64VectorTools.join(emptyList(), emptySet()))
    }

    @Test
    fun circleThroughThreePointsAndLassos() {
        val c = V64VectorTools.circleThrough(0f, 0f, 100f, 0f, 50f, 50f)!!
        assertEquals(50f, c[0], 0.01f); assertEquals(0f, c[1], 0.01f); assertEquals(50f, c[2], 0.01f)
        assertNull(V64VectorTools.circleThrough(0f, 0f, 10f, 10f, 20f, 20f))
        val poly = listOf(StrokePoint(0f, 0f), StrokePoint(100f, 0f), StrokePoint(100f, 100f), StrokePoint(0f, 100f))
        assertTrue(V64VectorTools.encloses(poly, 10f, 10f, 90f, 90f))
        assertFalse(V64VectorTools.encloses(poly, 10f, 10f, 120f, 90f))
        assertTrue(V64VectorTools.closesPolygon(poly, 3f, 2f, 8f))
        assertFalse(V64VectorTools.closesPolygon(poly.take(2), 3f, 2f, 8f))
    }

    @Test
    fun pencilSimplifiesShakyPath() {
        val shaky = (0..200).map { StrokePoint(it.toFloat(), if (it % 2 == 0) 0.6f else -0.6f) }
        val p = V64VectorTools.pencilPath(shaky, 1.2f)
        assertTrue(p.size < shaky.size / 3)
        assertTrue(p.all { abs(it.y) < 1f })
        assertEquals(0f, p.first().x, 0.01f); assertEquals(200f, p.last().x, 0.01f)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K2UiTest : V33EditorBase() {
    private fun open(name: String, kind: CanvasKind) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    private fun strokes() = vm().canvas.value!!.strokes

    private fun drag(t: VectorTool, vararg pts: Pair<Float, Float>) = compose.runOnIdle {
        val vt = vm().vectorTools
        if (vt.tool.value != t) vt.select(t)
        vt.begin(pts[0].first, pts[0].second)
        pts.toList().zipWithNext().forEach { (a, b) -> vt.drag(b.first, b.second, b.first - a.first, b.second - a.second) }
        vt.end()
    }

    @Test
    fun vectorToolsInEditRowAndWorkOnCanvas() {
        open("Vektör araçları", CanvasKind.ART)
        mode("Düzenle")
        // v64 K4b Düzenle satırının başında Şekillendir ve Yol (eski tek düğme yok)
        waitFor { has("Şekillendir") && has("Yol") }
        compose.runOnIdle { vm().openVectorTools() }
        waitFor { exists("v64_vector_tools") }
        // Kalem: titrek yol sadeleşip tek vektör çizgi olur
        drag(VectorTool.PENCIL, *(0..60).map { (200f + it * 5f) to (500f + if (it % 2 == 0) 1f else -1f) }.toTypedArray())
        waitFor { strokes().size == 1 }
        val pen = strokes()[0]
        assertTrue(pen.points.size < 61)
        assertTrue(vm().vectorTools.tool.value == VectorTool.PENCIL)
        waitFor { exists("v64_vt_overlay") }
        // Genişlik aracı: tek geri alma adımı
        compose.runOnIdle { vm().clearSelection() }
        drag(VectorTool.WIDTH, 350f to 500f, 352f to 500f, 354f to 500f)
        waitFor { V64VectorTools.hasWidthProfile(strokes()[0]) }
        compose.runOnIdle { vm().undo() }
        waitFor { !V64VectorTools.hasWidthProfile(strokes()[0]) }
        // Yol silgisi ortadan böler, birleştir yeniden tek yol yapar
        compose.runOnIdle { vm().vectorTools.setRadius(20f) }
        drag(VectorTool.PATH_ERASER, 350f to 480f, 350f to 500f, 350f to 520f)
        waitFor { strokes().size == 2 }
        compose.runOnIdle { vm().selectAll(); vm().joinPaths() }
        waitFor { strokes().size == 1 }
        // Eğrilik çemberi: üç dokunma bir daire şekli ekler
        compose.runOnIdle {
            val vt = vm().vectorTools
            vt.select(VectorTool.CURVATURE_CIRCLE)
            vt.tap(100f, 100f, 5f); vt.tap(300f, 100f, 5f); vt.tap(200f, 200f, 5f)
        }
        waitFor { strokes().size == 2 }
        assertNotNull(strokes().last().shape)
        // İçine alan kement: yalnız bütünüyle içindeki daire seçilir
        compose.runOnIdle { vm().clearSelection() }
        drag(VectorTool.ENCLOSE_LASSO, 50f to -50f, 350f to -50f, 350f to 260f, 50f to 260f, 50f to -40f)
        waitFor { vm().selectedIds.value.isNotEmpty() }
        assertEquals(setOf(strokes().last().id), vm().selectedIds.value)
        // Çokgen kement: dokunmalarla; ilk noktaya dokununca kapanır
        compose.runOnIdle {
            vm().clearSelection()
            val vt = vm().vectorTools
            vt.select(VectorTool.POLY_LASSO)
            vt.tap(150f, 400f, 10f); vt.tap(900f, 400f, 10f); vt.tap(900f, 600f, 10f); vt.tap(150f, 600f, 10f); vt.tap(152f, 401f, 10f)
        }
        waitFor { vm().selectedIds.value.isNotEmpty() }
        assertEquals(setOf(strokes()[0].id), vm().selectedIds.value)
        // Panel kapanınca araç da kalkar
        compose.runOnIdle { vm().vectorTools.closePanel() }
        waitFor { !exists("v64_vector_tools") && !exists("v64_vt_overlay") }
    }

    private fun labelled(l: String) = androidx.compose.ui.test.hasText(l) or androidx.compose.ui.test.hasContentDescription(l)
    private fun has(l: String) = compose.onAllNodes(labelled(l), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    /** Satır ekrandan taşabilir: dokunma yerine düğmenin tıklama eylemi. */
    private fun tap(l: String) {
        compose.onAllNodes(labelled(l) and androidx.compose.ui.test.hasClickAction(), useUnmergedTree = true)[0]
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    /** v64 K4b araçlar menülere dağıtıldı: Düzenle › Şekillendir ve Yol, Çiz ve Seç satırlarında araçlar. */
    @Test
    fun vectorToolsAreSplitIntoMenus() {
        open("Vektör menüleri", CanvasKind.ART)
        mode("Düzenle")
        waitFor { has("Şekillendir") }
        tap("Şekillendir")
        waitFor { exists("v64_vector_tools") && exists("v64_vt_width") }
        assertFalse(exists("v64_vt_join"))
        assertEquals(com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.RESHAPE, vm().vectorTools.group.value)
        tap("Yol")
        waitFor { exists("v64_vt_join") && !exists("v64_vt_width") }
        // Çiz menüsü: vektör kalem, elips, daire, eğrilik çemberi
        mode("Çiz")
        waitFor { exists("tool_v64_vt_pencil") && exists("tool_v64_vt_curvature_circle") && exists("tool_v64_vt_ellipse") && exists("tool_v64_vt_circle") }
        compose.onNodeWithTag("tool_v64_vt_pencil").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitFor { vm().vectorTools.tool.value == VectorTool.PENCIL }
        assertEquals(com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.DRAW, vm().vectorTools.group.value)
        waitFor { exists("v64_vt_active") }
        // Seç menüsü: çokgen ve içine alan kement
        mode("Seç")
        waitFor { has("Çokgen kement") && has("İçine alan kement") }
        tap("İçine alan kement")
        waitFor { vm().vectorTools.tool.value == VectorTool.ENCLOSE_LASSO }
        assertEquals(com.karapp.drawguidance.ui.screens.canvasedit.state.VectorToolGroup.SELECT, vm().vectorTools.group.value)
    }

    @Test
    fun artisticDrawingHasNoVectorTools() {
        open("Sanatsal araçsız", CanvasKind.SIMPLE_ART)
        compose.runOnIdle { vm().openVectorTools() }
        assertFalse(vm().vectorTools.panel.value)
        runCatching { mode("Düzenle") }
        assertFalse(has("Şekillendir") || has("Yol"))
    }
}
