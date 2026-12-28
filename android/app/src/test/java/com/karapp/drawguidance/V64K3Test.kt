package com.karapp.drawguidance

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.EffectKind
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.ShapeSpec
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.SubPath
import com.karapp.drawguidance.data.model.V56Bool
import com.karapp.drawguidance.data.model.V56PathOps
import com.karapp.drawguidance.data.model.V56Vector
import com.karapp.drawguidance.data.model.V64CorelFx
import com.karapp.drawguidance.data.model.V64CorelFx.Kind
import com.karapp.drawguidance.data.repository.CanvasRepository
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

/** v64 K3: CorelDRAW tarzı vektör efektleri (Nesne › Vektör efektleri). */
class V64K3RulesTest {
    private var n = 0
    private val newId = { "n${n++}" }

    private fun rect(id: String, l: Float, t: Float, r: Float, b: Float, fill: String = "#FF0000", order: Int = 0) = Stroke(
        id, listOf(StrokePoint(l, t), StrokePoint(r, t), StrokePoint(r, b), StrokePoint(l, b)), fill, BrushType.SHAPE, 4f, 1f, order,
        shape = ShapeSpec("RECTANGLE", listOf(SubPath(4, closed = true)), ShapeStyle(strokeColorHex = "#000000", strokeWidth = 2f, fillColorHex = fill)),
    )

    private fun area(s: Stroke) = abs(V56PathOps.ringArea(V56PathOps.rings(s)))

    @Test
    fun blendMakesIntermediatesWithMixedColors() {
        val a = rect("a", 0f, 0f, 100f, 100f, "#FF0000")
        val b = rect("b", 300f, 0f, 340f, 40f, "#0000FF", 1)
        val out = V64CorelFx.apply(listOf(a, b), setOf("a", "b"), Kind.BLEND, V64CorelFx.Params(steps = 3), newId)!!
        assertEquals(5, out.size)
        assertEquals(listOf("a"), out.take(1).map { it.id }); assertEquals("b", out.last().id)
        val mid = out[2]
        assertEquals("#800080", mid.shape!!.style.fillColorHex)
        assertTrue(out.map { it.groupId }.toSet().size == 1 && out[0].groupId != null)
        // Ara şekil iki kutunun arasında, boyutu ikisinin arasında
        val bb = V56Vector.pointBounds(listOf(mid))!!
        assertTrue(bb[0] > 50f && bb[2] < 330f)
        assertTrue(area(mid) < area(a) && area(mid) > area(b))
        assertEquals(out.indices.toList(), out.map { it.order })
        assertNull(V64CorelFx.apply(listOf(a), setOf("a"), Kind.BLEND, V64CorelFx.Params(), newId))
    }

    @Test
    fun contourOutwardBelowInwardAbove() {
        val a = rect("a", 0f, 0f, 100f, 100f)
        val out = V64CorelFx.apply(listOf(a), setOf("a"), Kind.CONTOUR, V64CorelFx.Params(steps = 3, distance = 10f, colorHex = "#FFFFFF"), newId)!!
        assertEquals(4, out.size); assertEquals("a", out.last().id)
        assertTrue(area(out[0]) > area(out[1]) && area(out[1]) > area(out[2]) && area(out[2]) > area(a))
        assertEquals("#FFFFFF", out[0].shape!!.style.fillColorHex)
        val inward = V64CorelFx.apply(listOf(a), setOf("a"), Kind.CONTOUR, V64CorelFx.Params(steps = 10, distance = 10f, inward = true), newId)!!
        assertEquals("a", inward.first().id)
        // İçe kontur şekil kapanınca durur (100 px kare, 10 px adım: en çok 4)
        assertTrue(inward.size in 2..5)
        assertTrue(inward.drop(1).zipWithNext().all { (x, y) -> area(x) > area(y) })
    }

    @Test
    fun shadowsAndDepth() {
        val a = rect("a", 0f, 0f, 100f, 100f)
        val shadow = V64CorelFx.apply(listOf(a), setOf("a"), Kind.DROP_SHADOW, V64CorelFx.Params(dx = 10f, dy = 10f), newId)!!
        assertEquals(listOf("n0", "a").size, shadow.size); assertEquals("a", shadow.last().id)
        assertEquals(110f, V56Vector.pointBounds(listOf(shadow[0]))!![2], 0.5f)
        val soft = V64CorelFx.apply(listOf(a), setOf("a"), Kind.DROP_SHADOW, V64CorelFx.Params(feather = 12f), newId)!!
        assertEquals(6, soft.size)
        val inner = V64CorelFx.apply(listOf(a), setOf("a"), Kind.INNER_SHADOW, V64CorelFx.Params(dx = 10f, dy = 10f), newId)!!
        assertEquals("a", inner.first().id)
        assertEquals(1900.0, area(inner[1]), 2.0)
        val block = V64CorelFx.apply(listOf(a), setOf("a"), Kind.BLOCK_SHADOW, V64CorelFx.Params(dx = 30f, dy = 30f), newId)!!
        assertEquals(2, block.size)
        val bb = V56Vector.pointBounds(listOf(block[0]))!!
        assertEquals(0f, bb[0], 0.5f); assertEquals(130f, bb[2], 0.5f)
        val ext = V64CorelFx.apply(listOf(a), setOf("a"), Kind.EXTRUDE, V64CorelFx.Params(dx = 20f, dy = 20f), newId)!!
        assertTrue(ext.size >= 3); assertEquals("a", ext.last().id)
        val bev = V64CorelFx.apply(listOf(a), setOf("a"), Kind.BEVEL, V64CorelFx.Params(distance = 8f), newId)!!
        assertTrue(bev.size >= 2); assertEquals("a", bev.first().id)
    }

    @Test
    fun liveDistortionsAreRemovableEffects() {
        val a = rect("a", 0f, 0f, 100f, 100f)
        for ((k, e) in listOf(Kind.PUSH_PULL to EffectKind.PUSH_PULL, Kind.TWISTER to EffectKind.TWISTER, Kind.ZIPPER to EffectKind.ZIGZAG)) {
            val out = V64CorelFx.apply(listOf(a), setOf("a"), k, V64CorelFx.Params(amount = 0.5f), newId)!!
            assertEquals(1, out.size)
            assertEquals(e, out[0].style2!!.effects.single().kind)
            assertTrue(out[0].points != a.points)
            // Efekt kaldırılınca özgün geometri
            assertEquals(a.points, V56PathOps.withEffects(out[0], emptyList()).points)
        }
    }

    @Test
    fun lensAndTransparency() {
        val bg = rect("bg", 0f, 0f, 200f, 200f, "#00FF00")
        val lens = rect("l", 50f, 50f, 150f, 150f, "#FFFFFF", 1)
        val tint = V64CorelFx.apply(listOf(bg, lens), setOf("l"), Kind.LENS, V64CorelFx.Params(lens = V64CorelFx.Lens.TINT, colorHex = "#FF0000"), newId)!!
        assertEquals(LayerBlend.MULTIPLY, tint[1].style2!!.blend)
        assertEquals("#FF0000", tint[1].shape!!.style.fillColorHex)
        val inv = V64CorelFx.apply(listOf(bg, lens), setOf("l"), Kind.LENS, V64CorelFx.Params(lens = V64CorelFx.Lens.INVERT), newId)!!
        assertEquals(LayerBlend.DIFFERENCE, inv[1].style2!!.blend)
        val mag = V64CorelFx.apply(listOf(bg, lens), setOf("l"), Kind.LENS, V64CorelFx.Params(lens = V64CorelFx.Lens.MAGNIFY, magnify = 2f), newId)!!
        assertEquals(3, mag.size)
        assertNotNull(mag[2].mask)
        assertEquals(400f, V56Vector.pointBounds(listOf(mag[2]))!!.let { it[2] - it[0] }, 0.5f)
        val uni = V64CorelFx.apply(listOf(bg), setOf("bg"), Kind.TRANSPARENCY, V64CorelFx.Params(fade = V64CorelFx.Fade.UNIFORM, opacity = 0.4f), newId)!!
        assertEquals(0.6f, uni[0].opacity, 0.001f)
        val lin = V64CorelFx.apply(listOf(bg), setOf("bg"), Kind.TRANSPARENCY, V64CorelFx.Params(fade = V64CorelFx.Fade.LINEAR, opacity = 1f), newId)!!
        assertEquals(1, lin.size)
        val mask = lin[0].style2!!.opacityMask!!.single()
        assertEquals(listOf("#FFFFFF", "#000000"), mask.shape!!.style.fillGradient!!.colors)
    }

    @Test
    fun helpers() {
        assertEquals("#808080", V64CorelFx.mix("#000000", "#FFFFFF", 0.5f))
        val r = V64CorelFx.resampleRing(listOf(V56Bool.P(0.0, 0.0), V56Bool.P(100.0, 0.0), V56Bool.P(100.0, 100.0), V56Bool.P(0.0, 100.0)), 8)
        assertEquals(8, r.size)
        assertEquals(50.0, r[1].x, 0.01)
        assertFalse(V64CorelFx.canApply(Kind.BLEND, listOf(rect("a", 0f, 0f, 1f, 1f))))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K3UiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun tap(tag: String) {
        waitFor { exists(tag) }
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        // Alt panel yüksekliği sınırlı (kaydırılır): tıklama anlamsal eylemle
        compose.onNodeWithTag(tag).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    }

    @Test
    fun vectorEffectsPanelAppliesDropShadow() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val shape = Stroke(
            "kare", listOf(StrokePoint(100f, 100f), StrokePoint(300f, 100f), StrokePoint(300f, 300f), StrokePoint(100f, 300f)), "#FF0000", BrushType.SHAPE, 4f, 1f, 0,
            shape = ShapeSpec("RECTANGLE", listOf(SubPath(4, closed = true)), ShapeStyle(fillColorHex = "#FF0000")),
        )
        runBlocking {
            val c = repo().createCanvas("Efektler", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.ART)
            repo().saveStrokes(c.localId, listOf(listOf(shape)))
        }
        waitForText("Efektler")
        compose.onAllNodes(hasText("Efektler"))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.strokes?.size == 1 }
        compose.runOnIdle { vm().setMode(EditMode.SELECT); vm().selectAll(); vm().chooseMode(EditMode.EDIT_PICK) }
        waitFor { exists("tool_row_context") && vm().selectedIds.value.size == 1 }
        val nesne = hasContentDescription("Nesne") and hasAnyAncestor(hasTestTag("tool_row_context"))
        waitFor { compose.onAllNodes(nesne).fetchSemanticsNodes().isNotEmpty() }
        runCatching { compose.onNode(nesne).performScrollTo() }
        compose.onNode(nesne).performClick()
        tap("v56_objcat_vector_fx")
        waitFor { exists("v64_corel_fx") }
        // Gölge ve derinlik grubu
        tap("v56_grp_tab_2")
        tap("v64_fx_drop_shadow")
        waitFor { exists("v64_fx_params") }
        tap("v64_fx_apply")
        waitFor { vm().canvas.value!!.strokes.size == 2 }
        assertEquals("kare", vm().canvas.value!!.strokes.last().id)
        compose.waitForIdle()
        compose.runOnIdle { vm().undo() }
        compose.waitForIdle()
        waitFor { vm().canvas.value!!.strokes.size == 1 }
        // Karışım iki nesne ister
        tap("v56_grp_tab_0")
        tap("v64_fx_blend")
        waitFor { exists("v64_fx_msg") }
    }

    @Test
    fun artisticDrawingHasVectorEffects() {
        // v64 K19: vektör efektleri sanatsal çizimde de (vektör katmanındaki şekiller için)
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { repo().createCanvas("Sanatsal", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.SIMPLE_ART) }
        waitForText("Sanatsal")
        compose.onAllNodes(hasText("Sanatsal"))[0].performClick()
        waitFor { exists("drawing_canvas") }
        assertTrue(com.karapp.drawguidance.ui.screens.canvasedit.components.V56ObjectCategory.VECTOR_FX in
            com.karapp.drawguidance.ui.screens.canvasedit.components.v56ObjectCategories(vm()))
    }
}
