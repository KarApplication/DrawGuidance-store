package com.karapp.drawguidance

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.LayerTree
import com.karapp.drawguidance.data.model.Layers
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.V56Vector
import com.karapp.drawguidance.data.model.V64Props
import com.karapp.drawguidance.data.repository.CanvasRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 K3: katman hiyerarşisi (5.2), sayıyla konum/boyut/döndürme (5.1) ve hızlı hizalama (5.3). */
class V64K3bRulesTest {
    private val a = Layer("a", "A"); private val b = Layer("b", "B"); private val c = Layer("c", "C")

    @Test
    fun groupUngroupLeaveEnterMove() {
        var ls = LayerTree.group(listOf(a, b, c), "b", "g", "Grup 1")
        assertEquals(listOf("a", "b", "g", "c"), ls.map { it.id })
        assertEquals("g", ls[1].parentId); assertTrue(ls[2].group)
        assertEquals(1, LayerTree.depth(ls, "b"))
        assertEquals(1..2, LayerTree.block(ls, "g"))
        assertEquals("b", LayerTree.drawable(ls, "g"))
        // Alttaki katman (a) üstteki gruba girer
        ls = LayerTree.enter(ls, "a", up = true)!!
        assertEquals(listOf("b", "a", "g", "c"), ls.map { it.id })
        assertEquals("g", ls[1].parentId)
        // Grup bloğuyla birlikte c'nin üstüne
        ls = LayerTree.move(ls, "g", 1)!!
        assertEquals(listOf("c", "b", "a", "g"), ls.map { it.id })
        assertNull(LayerTree.move(ls, "g", 1))
        // Alt katman yalnız grubun içinde yer değiştirir
        assertEquals(listOf("c", "a", "b", "g"), LayerTree.move(ls, "b", 1)!!.map { it.id })
        assertNull(LayerTree.move(ls, "a", 1))
        ls = LayerTree.leave(ls, "a")
        assertEquals(listOf("c", "b", "g", "a"), ls.map { it.id }); assertNull(ls[3].parentId)
        ls = LayerTree.ungroup(ls, "g")
        assertEquals(listOf("c", "b", "a"), ls.map { it.id }); assertTrue(ls.all { it.parentId == null && !it.group })
    }

    @Test
    fun groupVisibilityLockAndOpacityReachChildren() {
        val ls = LayerTree.group(listOf(a, b), "a", "g", "G").map { if (it.id == "g") it.copy(visible = false, locked = true, opacity = 0.5f) else it }
        val eff = LayerTree.effective(ls)
        val ea = eff.first { it.id == "a" }
        assertFalse(ea.visible); assertTrue(ea.locked); assertEquals(0.5f, ea.opacity, 1e-6f)
        assertTrue(eff.first { it.id == "b" }.visible)
        val s1 = Stroke("s1", listOf(StrokePoint(0f, 0f), StrokePoint(1f, 1f)), "#000000", BrushType.INK_PEN, 2f, 1f, 0, layerId = "a")
        val s2 = s1.copy(id = "s2", layerId = "b")
        assertEquals(listOf("s2"), Layers.visible(listOf(s1, s2), ls).map { it.id })
        assertEquals(setOf("s1"), Layers.lockedIds(listOf(s1, s2), ls))
        // Hiyerarşi yoksa aynı liste
        val flat = listOf(a, b)
        assertTrue(LayerTree.effective(flat) === flat)
        assertTrue(LayerTree.folded(ls.map { if (it.id == "g") it.copy(collapsed = true) else it }, "a"))
    }

    @Test
    fun numericBoxAndRotation() {
        val s = Stroke("s", listOf(StrokePoint(10f, 20f), StrokePoint(110f, 70f)), "#000000", BrushType.INK_PEN, 4f, 1f, 0)
        val out = V64Props.setBox(listOf(s), setOf("s"), 0f, 0f, 200f, 100f)!!
        val bb = V56Vector.pointBounds(out)!!
        assertEquals(0f, bb[0], 0.01f); assertEquals(0f, bb[1], 0.01f); assertEquals(200f, bb[2], 0.01f); assertEquals(100f, bb[3], 0.01f)
        assertNull(V64Props.setBox(out, setOf("s"), 0f, 0f, 200f, 100f))
        val rot = V64Props.rotate(listOf(s), setOf("s"), 90f)!!
        val rb = V56Vector.pointBounds(rot)!!
        // 100×50 kutu 90° dönünce 50×100, merkez (60, 45) aynı
        assertEquals(50f, rb[2] - rb[0], 0.05f); assertEquals(100f, rb[3] - rb[1], 0.05f)
        assertEquals(60f, (rb[0] + rb[2]) / 2f, 0.05f)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K3bUiTest : V33EditorBase() {
    @Test
    fun layerGroupsAndPropertiesTransform() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val repo = GlobalContext.get().get<CanvasRepository>()
        val ink = Stroke("ink", listOf(StrokePoint(100f, 100f), StrokePoint(300f, 200f)), "#000000", BrushType.INK_PEN, 6f, 1f, 0)
        runBlocking {
            val c = repo.createCanvas("Hiyerarşi", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.ART)
            repo.saveStrokes(c.localId, listOf(listOf(ink)))
        }
        waitForText("Hiyerarşi")
        compose.onAllNodes(hasText("Hiyerarşi"))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.strokes?.size == 1 }
        val tree = vm().layerTree()!!
        val first = vm().canvas.value!!.layers.first().id
        compose.runOnIdle { tree.onGroup(first) }
        waitFor { vm().canvas.value!!.layers.any { it.group } }
        val g = vm().canvas.value!!.layers.first { it.group }
        assertEquals(g.id, vm().canvas.value!!.layers.first { it.id == first }.parentId)
        // Grup gizlenince alt katmanın çizimi görünmez ve seçilemez
        compose.runOnIdle { vm().toggleLayerVisible(g.id) }
        waitFor { vm().canvas.value!!.layers.first { it.group }.let { !it.visible } }
        compose.runOnIdle { vm().selectAll() }
        assertTrue(vm().selectedIds.value.isEmpty())
        compose.runOnIdle { vm().toggleLayerVisible(g.id); tree.onUngroup(g.id) }
        waitFor { vm().canvas.value!!.layers.none { it.group } }
        // Özellikler › konum ve boyut
        compose.runOnIdle { vm().selectAll() }
        waitFor { vm().selectedIds.value.size == 1 }
        compose.runOnIdle { assertTrue(vm().setSelectionBox(0f, 0f, 400f, 200f)) }
        waitFor { vm().selectionBox()?.let { it[2] == 400f } == true }
        compose.runOnIdle { assertTrue(vm().alignQuick(com.karapp.drawguidance.data.model.V56Arrange.Align.RIGHT)) }
        // Kâğıdın sağ kenarına (kalem kalınlığı payıyla)
        waitFor { vm().selectionBox()?.let { it[2] > 980f && it[2] <= 1000.5f } == true }
    }
}
