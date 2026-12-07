package com.karapp.drawguidance

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.DualBrush
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K14e 2B fırça kütüphanesi: arama, kişisel fırça kaydetme, seçme ve silme; çift fırça ayarıyla birlikte. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K14eLibraryUiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun open(name: String, kind: CanvasKind) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { repo().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    @Test
    fun searchFindsPresetsAndBrushes() {
        open("Arama", CanvasKind.ART)
        compose.runOnIdle { vm().setMode(EditMode.DRAW); vm().openBrushPicker() }
        waitFor { exists("brush_search") }
        compose.onNodeWithTag("brush_search").performTextInput("kaba")
        waitFor { exists("brush_search_results") && exists("brush_preset_pencil_coarse") }
        assertTrue(!exists("brush_preset_section_PENCILS"))
        compose.onNodeWithTag("brush_preset_pencil_coarse").performClick()
        waitFor { vm().brushPreset.value == "pencil_coarse" }
    }

    @Test
    fun personalBrushSaveSelectDelete() {
        open("Kişisel", CanvasKind.SIMPLE_ART)
        compose.runOnIdle {
            vm().setMode(EditMode.DRAW)
            vm().selectBrush(BrushType.MARKER)
            vm().updateBrushSize(33f)
            vm().updateBrushTuning { it.copy(dual = DualBrush(scatter = 1f)) }
            vm().openBrushPicker()
        }
        waitFor { exists("brush_personal_save") }
        compose.onNodeWithTag("brush_personal_save").performScrollTo().performClick()
        waitFor { exists("brush_personal_name") }
        compose.onNodeWithTag("brush_personal_name").performScrollTo().performTextInput("Benim markerım")
        compose.onNodeWithTag("brush_personal_save_ok").performScrollTo().performClick()
        waitFor { vm().personalBrushes.value.size == 1 }
        val saved = vm().personalBrushes.value[0]
        assertEquals("Benim markerım", saved.name)
        assertEquals(BrushType.MARKER, saved.base)
        assertEquals(33f, saved.size, 0.01f)
        assertEquals(1f, saved.params?.dual?.scatter)
        // Başka fırçaya geç, kişisel fırçayı seç: ayarlar geri gelir
        compose.runOnIdle { vm().selectBrush(BrushType.PENCIL); vm().openBrushPicker() }
        waitFor { exists("brush_personal_${saved.id}") }
        compose.onNodeWithTag("brush_personal_${saved.id}").performScrollTo().performClick()
        waitFor { vm().brushSettings.value.brushType == BrushType.MARKER }
        assertEquals(33f, vm().brushSettings.value.sizePx, 0.01f)
        assertEquals(1f, vm().brushSettings.value.tuning.dual?.scatter)
        // Sil (v59 son teslim: seçimden sonra pencere ayarlar sekmesinde açık kalır; listeye dönülür)
        compose.runOnIdle { vm().openBrushPicker() }
        if (exists("brush_tab_list")) compose.onNodeWithTag("brush_tab_list").performClick()
        waitFor { exists("brush_personal_delete_${saved.id}") }
        compose.onNodeWithTag("brush_personal_delete_${saved.id}").performScrollTo().performClick()
        waitFor { vm().personalBrushes.value.isEmpty() }
    }
}
