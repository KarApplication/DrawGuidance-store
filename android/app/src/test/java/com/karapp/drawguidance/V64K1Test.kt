package com.karapp.drawguidance

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.data.model.isRaster
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.drawing.pickerBrushTypes
import com.karapp.drawguidance.ui.screens.canvaslist.components.CanvasSizing
import com.karapp.drawguidance.ui.screens.canvaslist.components.SizeUnit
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

/**
 * v64 K1: gelişmiş çizim yalnız vektörel (animasyon, sıvılaştır, raster fırçalar ve kaynaştırma sanatsal çizimde), foto
 * düzenleme kalktı (resim sanatsal çizimde düzenlenir), vektörel çizimin yeni tuval hazır boyutları, yön ve birim.
 */
class V64K1RulesTest {
    @Test
    fun vectorDrawingHasNoRasterTools() {
        assertFalse(V56Flags.enabled(V56Flags.Feature.ANIMATION, CanvasKind.ART))
        assertFalse(V56Flags.enabled(V56Flags.Feature.RASTER_TOOLS, CanvasKind.ART))
        assertTrue(V56Flags.enabled(V56Flags.Feature.ANIMATION, CanvasKind.SIMPLE_ART))
        assertTrue(V56Flags.enabled(V56Flags.Feature.RASTER_TOOLS, CanvasKind.SIMPLE_ART))
        assertTrue(V56Flags.enabled(V56Flags.Feature.RASTER_TOOLS, CanvasKind.COMIC))
        assertFalse(V56Flags.enabled(V56Flags.Feature.RASTER_TOOLS, CanvasKind.NOTES))
        // Vektörel araçlar gelişmiş çizimde kalır
        assertTrue(V56Flags.enabled(V56Flags.Feature.ADV_PATHFINDER, CanvasKind.ART))
    }

    @Test
    fun rasterBrushesOnlyInArtisticDrawing() {
        val vector = pickerBrushTypes(CanvasKind.ART)
        assertTrue(vector.isNotEmpty())
        assertTrue("vektörel çizimde raster fırça yok", vector.none { it.isRaster })
        assertTrue(BrushType.PENCIL in vector && BrushType.MARKER in vector)
        val artistic = pickerBrushTypes(CanvasKind.SIMPLE_ART)
        assertTrue(BrushType.ACRYLIC in artistic && BrushType.OIL_PAINT in artistic && BrushType.FX_BLUR in artistic && BrushType.FX_HEAL in artistic)
        assertTrue("sanatsal çizimde vektörel çizimin bütün fırçaları da var", artistic.containsAll(vector))
        assertTrue(BrushType.ACRYLIC in pickerBrushTypes(CanvasKind.COMIC))
    }

    @Test
    fun vectorPresetsOrientationAndUnits() {
        val keys = CanvasSizing.presets(CanvasKind.ART).map { it.key }
        assertTrue(keys.containsAll(listOf("letter_300", "a4_300", "web", "phone", "postcard", "square", "story", "business_card", "youtube_thumbnail")))
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(CanvasSizing.presets(CanvasKind.ART).size >= 20)
        CanvasSizing.presets(CanvasKind.ART).forEach { assertNull(it.key, CanvasSizing.validate(it.width, it.height, Long.MAX_VALUE)) }
        // Yön: yatay seçilince uzun kenar yatayda, kare değişmez
        assertEquals(3508 to 2480, CanvasSizing.oriented(2480, 3508, landscape = true))
        assertEquals(2480 to 3508, CanvasSizing.oriented(2480, 3508, landscape = false))
        assertEquals(1920 to 1080, CanvasSizing.oriented(1920, 1080, landscape = true))
        assertEquals(1080 to 1920, CanvasSizing.oriented(1920, 1080, landscape = false))
        assertEquals(1080 to 1080, CanvasSizing.oriented(1080, 1080, landscape = true))
        assertEquals("a4_300", CanvasSizing.match(CanvasKind.ART, 3508, 2480))
        // Birim: vektörel çizimde px, mm, inç
        assertEquals(listOf(SizeUnit.PX, SizeUnit.MM, SizeUnit.IN), CanvasSizing.units(CanvasKind.ART))
        assertEquals(listOf(SizeUnit.PX, SizeUnit.IN, SizeUnit.CM), CanvasSizing.units(CanvasKind.NOTES))
        assertEquals(2480, CanvasSizing.toPx(210.0, SizeUnit.MM, 300))
        assertEquals("297", CanvasSizing.format(CanvasSizing.fromPx(3508, SizeUnit.MM, 300), SizeUnit.MM).substringBefore('.'))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K1UiTest : V33EditorBase() {
    private fun open(name: String, kind: CanvasKind) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    @Test
    fun newVectorCanvasHasPresetsOrientationAndNoOtherOptions() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        compose.onNodeWithContentDescription("Yeni Tuval").performClick()
        waitForText("Yeni Tuval Oluştur")
        compose.onNodeWithTag("form_kind_ART").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("size_preset_letter_300") && exists("size_orientation") }
        // Arka plan rengi, desen ve yapay zekâ seçenekleri yok
        assertTrue(compose.onAllNodesWithText("Yapay zeka kullanılsın").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("size_preset_a4_300").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("size_orientation_landscape").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitFor { compose.onAllNodes(hasTestTag("size_result") and hasText("3508 × 2480 px")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("size_preset_custom").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("size_unit_mm") }
        assertFalse(exists("size_unit_cm"))
        compose.onNodeWithTag("canvas_form_submit").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("drawing_canvas") }
        assertEquals(3508 to 2480, vm().canvas.value!!.let { it.width to it.height })
    }

    @Test
    fun vectorImageEditGoesToArtisticDrawing() {
        open("Vektör resim", CanvasKind.ART)
        // Vektörel çizimde sıvılaştır ve animasyon yok
        compose.runOnIdle { vm().startLiquify() }
        assertFalse(vm().liquify.isOpen)
        assertFalse(vm().v56(V56Flags.Feature.ANIMATION))
        assertFalse(vm().v56(V56Flags.Feature.RASTER_TOOLS))
    }

    @Test
    fun artisticDrawingKeepsRasterToolsAndAnimation() {
        open("Sanatsal", CanvasKind.SIMPLE_ART)
        assertTrue(vm().v56(V56Flags.Feature.ANIMATION))
        assertTrue(vm().v56(V56Flags.Feature.RASTER_TOOLS))
        compose.runOnIdle { vm().selectBrush(BrushType.OIL_PAINT) }
        waitFor { vm().brushSettings.value.brushType == BrushType.OIL_PAINT }
        compose.runOnIdle { vm().animation.setEnabled(true) }
        waitFor { exists("v59_anim_bar") && exists("v59_anim_move") }
        compose.onNodeWithTag("v59_anim_close").performClick()
        waitFor { !exists("v59_anim_bar") }
    }
}
