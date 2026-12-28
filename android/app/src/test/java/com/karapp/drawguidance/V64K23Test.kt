package com.karapp.drawguidance

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.PageSettings
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.data.repository.decodePageSettings
import com.karapp.drawguidance.data.repository.withPageSettings
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v64 K23 not almada ders kapsamı: yeni not tuvali Temel, eski kayıtlar Gelişmiş; ayar tuvalden değişir, tek adımda geri alınır. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V64K23Test : V33EditorBase() {
    private fun has(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun click(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)

    private fun create(advanced: Boolean) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        compose.onNodeWithContentDescription("Yeni Tuval").performClick(); waitForText("Yeni Tuval Oluştur")
        compose.onNodeWithTag("form_kind_ART").performScrollTo().performClick(); compose.waitForIdle(); assertFalse(has("form_lessons_switch"))
        compose.onNodeWithTag("form_kind_NOTES").performScrollTo().performClick(); waitFor { has("form_lessons_switch") }
        if (advanced) compose.onNodeWithTag("form_lessons_switch").performScrollTo().performClick()
        compose.onNodeWithTag("canvas_form_submit").performScrollTo().performClick()
        waitFor { compose.onAllNodesWithTag("drawing_canvas").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun newNoteIsBasicAndSwitchIsUndoable() {
        create(advanced = false)
        waitFor { vm().canvas.value != null }
        assertTrue(vm().basicLessons()); assertTrue(canvas().pageSettings.basicLessons)
        // kütüphane: ileri şekiller yok, lise şekilleri var
        val basic = ShapeRegistry.categories(CanvasKind.NOTES, true).flatMap { it.items }; val all = ShapeRegistry.categories(CanvasKind.NOTES).flatMap { it.items }
        assertFalse(ShapeLibrary.PREFIX + "sci.phys.carnot" in basic); assertTrue(ShapeLibrary.PREFIX + "sci.phys.carnot" in all); assertTrue(ShapeLibrary.PREFIX + "sci.phys.projectile" in basic); assertTrue(basic.size < all.size)
        // sayfa ayarlarından Gelişmiş; tek geri alma adımı ve kayıt
        compose.runOnIdle { vm().v40.openPageSettings() }; waitFor { has("page_lessons_switch") }
        click("page_lessons_switch"); waitFor { !vm().basicLessons() }; waitFor { !canvas().pageSettings.basicLessons }
        compose.runOnIdle { vm().v40.closePageSettings(); assertTrue(vm().canUndo.value); vm().undo() }
        waitFor { vm().basicLessons() }; waitFor { canvas().pageSettings.basicLessons }
        compose.runOnIdle { assertFalse(vm().canUndo.value); vm().redo() }; waitFor { !canvas().pageSettings.basicLessons }
    }

    @Test
    fun advancedNoteAndOldRecords() {
        create(advanced = true); waitFor { vm().canvas.value != null }; assertFalse(vm().basicLessons())
        // eski kayıtta ayar yoktur: Gelişmiş; Temel ayarı sayfa yazısı olmadan da saklanır, sayfa yazısı çizdirmez
        assertFalse(decodePageSettings("").basicLessons); assertFalse(decodePageSettings("""{"pageSettings":{"pageNumbers":true}}""").basicLessons)
        val json = withPageSettings("", PageSettings(basicLessons = true)); assertTrue(decodePageSettings(json).basicLessons); assertTrue(PageSettings(basicLessons = true).isEmpty); assertEquals("", withPageSettings(json, PageSettings()))
        // depodan (aktarma, testler) doğrudan oluşturulan not tuvali eski davranışta
        val made = runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas("x", 100, 100, "#FFFFFF", false, kind = CanvasKind.ART, basicLessons = true) }; assertFalse(made.pageSettings.basicLessons)
    }
}
