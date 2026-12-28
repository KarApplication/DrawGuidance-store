package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.components.V64Gradient
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.components.BucketPaint
import com.karapp.drawguidance.ui.screens.canvasedit.components.CanvasPick
import com.karapp.drawguidance.ui.screens.canvasedit.components.V64BucketRules
import com.karapp.drawguidance.ui.screens.canvasedit.editor.InkFill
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

/** v64 K4e: boya kutusu, gradyan aracı, fırça rengi, arka plan penceresi (sanatsal ve vektörel çizim). */
class V64K4eRulesTest {
    @Test
    fun gradientStops() {
        val g = GradientSpec(listOf("#000000", "#FFFFFF"))
        val (a, i) = V64Gradient.addStop(g, 0)
        assertEquals(listOf("#000000", "#000000", "#FFFFFF"), a.colors); assertEquals(1, i)
        val (m, j) = V64Gradient.moveStop(V64Gradient.setStop(a, 1, "#ff0000"), 1, 1)
        assertEquals(listOf("#000000", "#FFFFFF", "#FF0000"), m.colors); assertEquals(2, j)
        assertEquals(m, V64Gradient.moveStop(m, 2, 1).first)
        val (r, k) = V64Gradient.removeStop(m, 2)
        assertEquals(listOf("#000000", "#FFFFFF"), r.colors); assertEquals(1, k)
        assertEquals(r, V64Gradient.removeStop(r, 0).first) // en az iki durak
        var big = g
        repeat(10) { big = V64Gradient.addStop(big, 0).first }
        assertEquals(V64Gradient.MAX_STOPS, big.colors.size)
        assertEquals(listOf("#FFFFFF", "#000000"), V64Gradient.reverse(g).colors)
        assertEquals(350f, V64Gradient.angle(g.copy(radial = true), -10f).angle)
        assertFalse(V64Gradient.angle(g.copy(radial = true), 10f).radial)
    }

    @Test
    fun onlyArtisticAndVector() {
        assertTrue(V64BucketRules.applies(CanvasKind.ART) && V64BucketRules.applies(CanvasKind.SIMPLE_ART))
        assertFalse(V64BucketRules.applies(CanvasKind.NOTES) || V64BucketRules.applies(CanvasKind.COMIC) || V64BucketRules.applies(CanvasKind.KIDS))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K4eUiTest : V33EditorBase() {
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

    private fun rect(): Stroke = ShapeFactory.build(
        ShapeKind.RECTANGLE, Offset(100f, 100f), Offset(300f, 300f),
        ShapeStyle(strokeColorHex = "#000000", strokeWidth = 4f, fillColorHex = "#FFFFFF"), id = "rect", order = 0,
    )!!

    private fun ring(): Stroke {
        val pts = (0..60).map { i -> val a = i / 60.0 * 2 * Math.PI; StrokePoint(700f + 120f * cos(a).toFloat(), 700f + 120f * sin(a).toFloat()) }
        return Stroke("ring", pts, "#000000", BrushType.PENCIL, 6f, 1f, 1)
    }

    private fun node(tag: String, text: String? = null): SemanticsNodeInteraction {
        var m: SemanticsMatcher = hasTestTag(tag) or hasTestTag("tool_$tag")
        if (text != null) m = m or hasText(text) or hasContentDescription(text)
        return compose.onAllNodes(m, useUnmergedTree = true)[0]
    }

    @Test
    fun bucketSelectsThenPaintsShapeInkAndBackground() {
        open("Kova", CanvasKind.SIMPLE_ART, listOf(rect(), ring()))
        assertTrue(InkFill.isClosed(ring()))
        compose.runOnIdle { vm().startBucket(BucketPaint(colorHex = "#E53935")) }
        assertEquals(CanvasPick.BUCKET, vm().canvasPick.value)
        // Şeklin içi: önce seçilir, sonra boyanır
        compose.runOnIdle { assertEquals("element", vm().bucketAt(200f, 200f, 8f)) }
        assertEquals(setOf("rect"), vm().selectedIds.value)
        assertEquals("#E53935", vm().canvas.value!!.strokes.first { it.id == "rect" }.shape!!.style.fillColorHex)
        // Kapalı kalem çiziminin içi boyanır (dolgu parçası eklenir)
        compose.runOnIdle { assertEquals("element", vm().bucketAt(700f, 700f, 8f)) }
        assertTrue(vm().canvas.value!!.strokes.any { it.id == InkFill.PREFIX + "ring" })
        assertTrue("ring" in vm().selectedIds.value)
        // Boş yer: arka plan
        compose.runOnIdle { assertEquals("background", vm().bucketAt(900f, 100f, 8f)) }
        assertEquals("#E53935", vm().canvas.value!!.pagePaperHex.uppercase())
        assertTrue(vm().selectedIds.value.isEmpty())
        // Tek dokunuş tek geri alma adımı
        compose.runOnIdle { vm().undo() }
        waitFor { !vm().canvas.value!!.pagePaperHex.equals("#E53935", true) }
        // Gradyan: şekle dolgu gradyanı, boşta arka plana
        val g = GradientSpec(listOf("#1E88E5", "#8E24AA"), 45f)
        compose.runOnIdle { vm().startBucket(BucketPaint(gradient = g)) }
        compose.runOnIdle { assertEquals("element", vm().bucketAt(150f, 150f, 8f)) }
        assertEquals(g, vm().canvas.value!!.strokes.first { it.id == "rect" }.shape!!.style.fillGradient)
        compose.runOnIdle { assertEquals("background", vm().bucketAt(950f, 950f, 8f)) }
        assertEquals(g, vm().canvas.value!!.pageBackground.gradient)
        // Mod değişince (Ekle) boya kutusu kapanır
        compose.runOnIdle { vm().chooseMode(EditMode.ADD) }
        waitFor { vm().bucket.value == null && vm().canvasPick.value == CanvasPick.NONE }
    }

    @Test
    fun menusAndWindows() {
        open("Vektör kova", CanvasKind.ART)
        // Çiz: renk seçeneğinin adı "Fırça rengi", pencerede arka plan sekmesi yok
        compose.runOnIdle { vm().chooseMode(EditMode.DRAW) }
        waitFor { compose.onAllNodes(hasText("Fırça rengi") or hasContentDescription("Fırça rengi"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        // Çiz › Boya kutusu: önce pencere (renk seçici), sonra dokunulacak araç
        node("tool_fill", "Boya kutusu").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v64_bucket_sheet") }
        assertTrue(exists("color_channels"))
        node("v64_bucket_quick_43A047").performClick()
        node("v64_bucket_start").performClick()
        waitFor { vm().bucket.value?.colorHex == "#43A047" && !exists("v64_bucket_sheet") }
        assertEquals(EditMode.DRAW, vm().mode.value)
        // Düzenle: Alan boya yerine Boya kutusu ve Gradyan
        compose.runOnIdle { vm().stopBucket(); vm().chooseMode(EditMode.EDIT_PICK) }
        fun has(t: String) = compose.onAllNodes(hasText(t) or hasContentDescription(t), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        waitFor { has("Gradyan") && has("Boya kutusu") }
        assertFalse(has("Alan boya"))
        node("v64_edit_gradient", "Gradyan").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v64_gradient_sheet") && exists("v64_gradient_tool") }
        node("v64_grad_add").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v64_grad_stop_2") }
        node("v64_grad_radial").performSemanticsAction(SemanticsActions.OnClick)
        node("v64_bucket_start").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { vm().bucket.value?.gradient?.let { it.colors.size == 3 && it.radial } == true }
        assertEquals(EditMode.SELECT, vm().mode.value)
        // Renk penceresi: yalnız fırça rengi
        compose.runOnIdle { vm().stopBucket(); vm().chooseMode(EditMode.DRAW) }
        node("tool_color", "Fırça rengi").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v63_color_sheet") }
        assertFalse(exists("v63_color_tab_bg"))
    }

    @Test
    fun backgroundWindowHasColorPickerAndGradientTool() {
        open("Sanat arka plan", CanvasKind.SIMPLE_ART)
        compose.runOnIdle { vm().chooseMode(EditMode.DRAW) }
        waitFor { compose.onAllNodes(hasText("Arka plan") or hasContentDescription("Arka plan"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText("Arka plan") or hasContentDescription("Arka plan"), useUnmergedTree = true)[0].performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("background_sheet") }
        assertTrue(exists("v64_bg_color_picker"))
        assertTrue(exists("v64_gradient_tool"))
        assertFalse(exists("gradient_picker"))
        node("v64_grad_custom").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v64_grad_preview") }
        node("bg_apply").performSemanticsAction(SemanticsActions.OnClick)
        waitFor { vm().canvas.value!!.pageBackground.gradient == V64Gradient.DEFAULT }
        assertNotNull(vm().canvas.value)
        assertNull(vm().bucket.value)
    }
}
