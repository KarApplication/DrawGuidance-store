package com.karapp.drawguidance

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.library.general.GeneralShapes
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorTool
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

/** v64 K4: şekil kütüphaneleri (6.1), sanatsal çizim araçları (7) ve sanatsal çizimin menü düzeni (8). */
class V64K4RulesTest {
    @Test
    fun artisticKeepsOnlyGuidesNatureObjects() {
        val cats = ShapeRegistry.categories(CanvasKind.SIMPLE_ART)
        assertEquals(listOf(GeneralShapes.DRAWING_AIDS, ShapeRegistry.ART_NATURE, ShapeRegistry.ART_OBJECTS), cats.map { it.id })
        val items = cats.flatMap { it.items }
        assertEquals(items.size, items.toSet().size)
        assertTrue(items.size >= 60)
        assertTrue("SUN" in items && "HOUSE" in items)
        assertTrue(items.none { it.startsWith("lib.gen.callout") || it.startsWith("lib.gen.logo") })
    }

    @Test
    fun vectorKeepsDesignLogoTypography() {
        val cats = ShapeRegistry.categories(CanvasKind.ART)
        val ids = cats.map { it.id }
        assertTrue(GeneralShapes.LOGO in ids && GeneralShapes.TYPOGRAPHY in ids && "gen_flowchart" in ids)
        assertFalse(GeneralShapes.DRAWING_AIDS in ids)
        assertFalse(ShapeRegistry.FEATURED in ids)
        val items = cats.flatMap { it.items }
        assertTrue(items.none { it in ShapeRegistry.categories(CanvasKind.SIMPLE_ART).first().items })
        // Yeni şekillerin hepsi çizilebilir
        val fresh = GeneralShapes.categories.filter { it.id == GeneralShapes.LOGO || it.id == GeneralShapes.TYPOGRAPHY }.flatMap { it.shapes }
        assertTrue(fresh.size >= 24)
        fresh.forEach { s -> assertTrue(s.id, s.paths().isNotEmpty()); assertTrue(s.id, ShapeLibrary.find(ShapeLibrary.PREFIX + s.id) != null) }
    }

    @Test
    fun flagsAndChrome() {
        assertTrue(V56Flags.enabled(V56Flags.Feature.ARTISTIC_TOOLS, CanvasKind.SIMPLE_ART))
        assertFalse(V56Flags.enabled(V56Flags.Feature.ARTISTIC_TOOLS, CanvasKind.ART))
        assertFalse(CanvasKind.SIMPLE_ART.simpleChrome)
        assertTrue(CanvasKind.SIMPLE_NOTES.simpleChrome && CanvasKind.KIDS.simpleChrome)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K4UiTest : V33EditorBase() {
    @Test
    fun artisticDrawingHasAdvancedMenuAndDrawTools() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas("Sanat menü", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.SIMPLE_ART) }
        waitForText("Sanat menü")
        compose.onAllNodes(hasText("Sanat menü"))[0].performClick()
        waitFor { exists("drawing_canvas") }
        // Gelişmiş çizimdeki gibi mod seçici (Seç, Çiz, Ekle, Düzenle) ve panel düğmeleri
        waitFor { exists("mode_selector") && exists("panel_btn_LAYERS") }
        compose.runOnIdle { vm().chooseMode(EditMode.DRAW) }
        waitFor { exists("v64_at_line") || exists("tool_v64_at_line") || compose.onAllNodes(hasText("Çizgi")).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { vm().artisticShape(com.karapp.drawguidance.ui.drawing.ShapeKind.ELLIPSE) }
        compose.runOnIdle { vm().artisticFreehand() }
        waitFor { vm().vectorTools.tool.value == VectorTool.PENCIL }
        assertFalse(vm().vectorTools.panel.value)
        compose.runOnIdle {
            val vt = vm().vectorTools
            vt.begin(100f, 100f); (1..30).forEach { vt.drag(100f + it * 6f, 100f + (it % 2), 6f, 0f) }; vt.end()
        }
        waitFor { vm().canvas.value!!.strokes.size == 1 }
        assertNull(vm().brushSettings.value.tuning.pen.velocity)
        compose.runOnIdle { vm().toggleDynamicBrush() }
        waitFor { vm().brushSettings.value.tuning.pen.velocity != null }
    }
}
