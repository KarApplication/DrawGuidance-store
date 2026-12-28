package com.karapp.drawguidance

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.PanelTab
import com.karapp.drawguidance.ui.screens.canvasedit.components.V64Scrub
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 K4d kaydırma tutamacının adımı: yavaşta ince, hızlıda kaba ayar; yön işareti korunur. */
class V64K4dRulesTest {
    @Test
    fun stepGrowsWithSpeed() {
        assertEquals(0.25f, V64Scrub.factor(0.05f))
        assertEquals(1f, V64Scrub.factor(0.3f))
        assertEquals(3f, V64Scrub.factor(1f))
        assertEquals(8f, V64Scrub.factor(3f))
        // 10 dp: 100 ms'de (yavaş) 2,5; 10 ms'de (hızlı) 30
        assertEquals(2.5f, V64Scrub.delta(10f, 100), 1e-4f)
        assertEquals(30f, V64Scrub.delta(10f, 10), 1e-4f)
        assertEquals(-2.5f, V64Scrub.delta(-10f, 100), 1e-4f)
        assertEquals(3f, V64Scrub.round(2.6f))
    }
}

/**
 * v64 K4d Özellikler penceresi en küçük telefonda iki yönde: konum ve boyut alanları ile kaydırma tutamaçları görünür,
 * yeterince büyük ve üst üste binmez; tutamaç sağa artırır, sola azaltır ve sürükleme başına tek geri alma adımıdır.
 */
abstract class V64K4dPropsBase : V33EditorBase() {
    /** Kaydırmayla kırpılmamış kutu (konum + boyut). */
    private fun bounds(n: SemanticsNode): Rect = Rect(n.positionInRoot, androidx.compose.ui.geometry.Size(n.size.width.toFloat(), n.size.height.toFloat()))

    private fun openWithShape(name: String) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val ink = Stroke("ink", listOf(StrokePoint(100f, 100f), StrokePoint(300f, 200f)), "#000000", BrushType.INK_PEN, 6f, 1f, 0)
        runBlocking {
            val repo = GlobalContext.get().get<CanvasRepository>()
            val c = repo.createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.ART)
            repo.saveStrokes(c.localId, listOf(listOf(ink)))
        }
        waitForText(name)
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.strokes?.size == 1 }
        mode("Seç")
        compose.runOnIdle { vm().selectAll() }
        waitFor { vm().selectedIds.value.size == 1 }
        compose.runOnIdle { if (vm().panel.value != PanelTab.BRUSH) vm().togglePanel(PanelTab.BRUSH) }
        runCatching { waitFor { exists("v64_props_transform") } }.onFailure {
            println("DBG panel=" + vm().panel.value + " mode=" + vm().mode.value + " sel=" + exists("properties_selection") + " tags=" +
                compose.onAllNodes(androidx.compose.ui.test.isRoot().not(), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null } }.joinToString(",").take(3000))
            throw it
        }
        // Bölüm panelde aşağıdaysa kaydırılarak görünür alana gelir
        compose.onNodeWithTag("v64_tf_h_scrub", useUnmergedTree = true).performScrollTo()
        compose.onNodeWithTag("v64_tf_x", useUnmergedTree = true).performScrollTo()
        compose.waitForIdle()
    }

    protected fun checkPropertiesReadable(name: String) {
        openWithShape(name)
        val density = compose.activity.resources.displayMetrics.density
        val tags = listOf("v64_tf_x", "v64_tf_y", "v64_tf_w", "v64_tf_h")
        val rects = tags.flatMap { t -> listOf(t, "${t}_scrub") }.map { t ->
            val n = compose.onNodeWithTag(t, useUnmergedTree = true).fetchSemanticsNode()
            val r = bounds(n)
            // Dokunma alanı en az 40 dp; alanlar en az 72 dp genişlikte (sayı okunur)
            assertTrue("$t çok küçük: ${r.width / density}×${r.height / density} dp", r.height / density >= 40f && r.width / density >= (if (t.endsWith("_scrub")) 36f else 72f))
            t to r
        }
        // Hiçbiri üst üste binmez
        rects.forEachIndexed { i, (a, ra) ->
            rects.drop(i + 1).forEach { (b, rb) ->
                val o = ra.intersect(rb)
                assertTrue("$a ile $b üst üste", o.width <= 1f || o.height <= 1f)
            }
        }
        // Özellikler panelindeki bütün düğmeler birbirinden ayrı (üst üste binen yok)
        val clickable = compose.onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag("v64_props_transform")), useUnmergedTree = true)
            .fetchSemanticsNodes().map { bounds(it) }.filter { it.width > 0f && it.height > 0f }
        clickable.forEachIndexed { i, a -> clickable.drop(i + 1).forEach { b -> val o = a.intersect(b); assertTrue("düğmeler üst üste: $a $b", o.width <= 1f || o.height <= 1f) } }
    }

    protected fun checkScrubHandle(name: String) {
        openWithShape(name)
        val w0 = vm().selectionBox()!!.let { it[2] - it[0] }
        compose.onNodeWithTag("v64_tf_w_scrub").performTouchInput { swipeRight(durationMillis = 400) }
        waitFor { vm().selectionBox()!!.let { it[2] - it[0] } > w0 + 1f }
        val w1 = vm().selectionBox()!!.let { it[2] - it[0] }
        // Tek geri alma adımı ilk genişliğe döner
        compose.runOnIdle { vm().undo() }
        waitFor { kotlin.math.abs(vm().selectionBox()!!.let { it[2] - it[0] } - w0) < 0.5f }
        // Sola: azaltır
        compose.onNodeWithTag("v64_tf_x_scrub").performTouchInput { swipeLeft(durationMillis = 400) }
        waitFor { vm().selectionBox()!![0] < 100f - 1f }
        assertTrue(w1 > w0)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w320dp-h568dp-port-xhdpi")
class V64K4dSmallPortraitTest : V64K4dPropsBase() {
    @Test fun propertiesReadable() = checkPropertiesReadable("Küçük dikey")
    @Test fun scrubHandle() = checkScrubHandle("Tutamaç")
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w568dp-h320dp-land-xhdpi")
class V64K4dSmallLandscapeTest : V64K4dPropsBase() {
    @Test fun propertiesReadable() = checkPropertiesReadable("Küçük yatay")
}
