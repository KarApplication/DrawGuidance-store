package com.karapp.drawguidance

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.data.repository.CanvasRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K14d animasyon çubuğu: kare ekleme, kare seçimi, soğan kabuğu, oynatma, ayarlar ve kaydetme alanı. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K14dAnimationUiTest : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun open(name: String, kind: CanvasKind) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { repo().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodesWithText(name)[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    @Test
    fun animationBarAddsFramesAndShowsOnionSkin() {
        open("Animasyon", CanvasKind.SIMPLE_ART)
        assertTrue(V56Flags.enabled(V56Flags.Feature.ANIMATION, CanvasKind.SIMPLE_ART))
        // v64 K1 animasyon yalnız sanatsal çizimde
        assertFalse(V56Flags.enabled(V56Flags.Feature.ANIMATION, CanvasKind.ART))
        assertFalse(V56Flags.enabled(V56Flags.Feature.ANIMATION, CanvasKind.KIDS))
        compose.runOnIdle { vm().animation.setEnabled(true) }
        waitFor { exists("v59_anim_bar") }
        compose.onNodeWithTag("v59_anim_add").performClick()
        compose.onNodeWithTag("v59_anim_add").performClick()
        waitFor { vm().layers.value.size == 3 }
        // Yeni kare etkin katmanın üstüne eklenir ve etkin olur; adı "Kare n"
        assertEquals(vm().layers.value.last().id, vm().activeLayer.value)
        assertTrue(vm().layers.value.last().name.startsWith("Kare"))
        waitFor { exists("v59_anim_frame_2") }
        // 2. kareye geç: soğan kabuğunda 1. ve 3. kare soluk görünür
        compose.onNodeWithTag("v59_anim_frame_1").performClick()
        waitFor { vm().animation.currentFrame() == 1 }
        val shown = vm().animation.displayLayers(vm().layers.value, vm().activeLayer.value, null)
        assertEquals(1f, shown[1].opacity, 1e-6f)
        assertTrue(shown[0].opacity < 1f && shown[2].opacity < 1f)
        assertTrue(shown.all { it.visible })
        // Önceki/sonraki
        compose.onNodeWithTag("v59_anim_next").performClick()
        waitFor { vm().animation.currentFrame() == 2 }
        compose.onNodeWithTag("v59_anim_prev").performClick()
        waitFor { vm().animation.currentFrame() == 1 }
        // Oynatma gösterilen kareyi değiştirir, katmanları değiştirmez; durdurunca biter
        compose.onNodeWithTag("v59_anim_play").performClick()
        waitFor { vm().animation.playFrame.value != null }
        val playingLayers = vm().animation.displayLayers(vm().layers.value, vm().activeLayer.value, vm().animation.playFrame.value)
        assertEquals("oynatırken soğan kabuğu yok", 1, playingLayers.count { it.visible })
        compose.onNodeWithTag("v59_anim_play").performClick()
        waitFor { vm().animation.playFrame.value == null }
        assertEquals(3, vm().layers.value.size)
    }

    @Test
    fun settingsAndExportSectionsOpenInline() {
        open("Animasyon ayar", CanvasKind.SIMPLE_ART)
        compose.runOnIdle { vm().animation.setEnabled(true); vm().animation.addFrame("Kare") }
        waitFor { exists("v59_anim_bar") }
        compose.onNodeWithTag("v59_anim_settings").performClick()
        waitFor { exists("v59_anim_settings_panel") }
        compose.onNodeWithTag("v59_anim_loop_PING_PONG").performScrollTo().performClick()
        waitFor { vm().animation.settings.value.loop == AnimationAssist.Loop.PING_PONG }
        compose.onNodeWithTag("v59_anim_bg").performScrollTo().performClick()
        waitFor { vm().animation.settings.value.background }
        // Arka plan açılınca iki katmanda tek kare kalır
        assertEquals(1, vm().animation.frameCount())
        compose.onNodeWithTag("v59_anim_export").performClick()
        waitFor { exists("v59_anim_export_panel") && !exists("v59_anim_settings_panel") }
        compose.onNodeWithTag("v59_anim_mp4").performClick()
        waitFor { exists("v59_anim_side_720") }
        compose.onNodeWithTag("v59_anim_close").performClick()
        waitFor { !exists("v59_anim_bar") && !vm().animation.enabled.value }
    }
}
