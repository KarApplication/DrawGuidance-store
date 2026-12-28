package com.karapp.drawguidance

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 K5–K7 efekt penceresi: Düzenle › Efektler, kategoriler ve efektler, önizleme, Uygula (izler resme çevrilir). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64EffectsUiTest : V33EditorBase() {
    @Test
    fun effectsWindowAppliesToActiveLayer() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val ink = Stroke("ink", (0..30).map { StrokePoint(100f + it * 20f, 300f + (it % 5) * 30f) }, "#E53935", BrushType.MARKER, 24f, 1f, 0)
        runBlocking {
            val repo = GlobalContext.get().get<CanvasRepository>()
            val c = repo.createCanvas("Efekt", 1000, 1000, "#FFFFFF", aiEnabled = false, kind = CanvasKind.SIMPLE_ART)
            repo.saveStrokes(c.localId, listOf(listOf(ink)))
        }
        waitForText("Efekt")
        compose.onAllNodes(hasText("Efekt"))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.strokes?.size == 1 }
        compose.runOnIdle { vm().chooseMode(EditMode.EDIT_PICK) }
        fun node(tag: String, text: String) = compose.onAllNodes(hasTestTag(tag) or hasTestTag("tool_$tag") or hasText(text) or hasContentDescription(text), useUnmergedTree = true)
        waitFor { node("v64_fx_open", "Efekt seç").fetchSemanticsNodes().isNotEmpty() }
        node("v64_fx_open", "Efekt seç")[0].performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v64_fx_sheet") }
        // 12 kategori düğmesi; Sanatsal kategorisinde Yağlı boya
        (1..12).forEach { assertTrue(exists("v64_fx_cat_$it")) }
        compose.onAllNodes(hasTestTag("v64_fx_cat_5"), useUnmergedTree = true)[0].performSemanticsAction(SemanticsActions.OnClick)
        waitFor { exists("v64_fx_oil_painting") }
        compose.onAllNodes(hasTestTag("v64_fx_cat_1"), useUnmergedTree = true)[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodes(hasTestTag("v64_fx_invert"), useUnmergedTree = true)[0].performSemanticsAction(SemanticsActions.OnClick)
        waitFor(15_000) { exists("v64_fx_preview") }
        compose.onAllNodes(hasTestTag("v64_fx_apply"), useUnmergedTree = true)[0].performSemanticsAction(SemanticsActions.OnClick)
        // Fırça izi resme çevrilip efekt uygulanır
        waitFor(20_000) { vm().canvas.value!!.strokes.let { s -> s.size == 1 && s[0].brushType == BrushType.IMAGE } && !vm().imageFiltering.value }
        assertTrue(!exists("v64_fx_sheet"))
    }
}
