package com.karapp.drawguidance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.V56Presets
import com.karapp.drawguidance.data.model.V56Textures
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v58 K0:
 * - A1.1 art arda açılan alıştırma seviyeleri (her biri yeni tuvalde) çökmeden açılır; tuval yüklemesi kurucu bittikten
 *   sonra başlar.
 * - B3 Çiz menüsündeki hazır ayarlar (parıltı, ışık, gölge, doku) açık kalır; tekrar dokununca fırça, kalınlık, renk,
 *   örtücülük, gren ve katman eski haline döner; açılıp kullanılmayan ışık/gölge katmanı kalmaz; başka fırça seçilince
 *   hazır ayar kapanır ve seçilen fırçaya geçilir (karar a).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V58K0Test : V33EditorBase() {
    private fun repo() = GlobalContext.get().get<CanvasRepository>()

    private fun openKind(name: String, kind: CanvasKind = CanvasKind.ART) {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        runBlocking { repo().createCanvas(name, 1000, 1000, "#FFFFFF", aiEnabled = false, kind = kind) }
        waitForText(name)
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    private fun scribble(y: Float = 0.5f) {
        val size = canvasSize()
        compose.onNodeWithTag("drawing_canvas").performTouchInput {
            down(Offset(size.x * 0.35f, size.y * y))
            moveTo(Offset(size.x * 0.45f, size.y * (y + 0.03f)))
            moveTo(Offset(size.x * 0.55f, size.y * (y + 0.05f)))
            moveTo(Offset(size.x * 0.65f, size.y * (y + 0.02f)))
            up()
        }
        compose.waitForIdle()
    }

    // --- A1.1 ---

    @Test
    fun loadStartsAfterConstructor() {
        // Main.immediate kurucunun içinde başlatırdı; yükleme her zaman kuyruğa atılan Main'de çalışır
        assertNotSame(Dispatchers.Main.immediate, CanvasEditViewModel.LOAD_DISPATCHER)
        assertEquals(Dispatchers.Main, CanvasEditViewModel.LOAD_DISPATCHER)
    }

    @Test
    fun consecutivePracticeLevelsOpenInNewCanvases() {
        openKind("Alıştırma")
        val open = vm().practice.levels().withIndex().filter { !vm().practice.isLocked(it.value) }.map { it.index }.take(4)
        assertTrue("en az 4 açık alıştırma olmalı", open.size == 4)
        compose.runOnIdle { assertTrue(vm().practice.open(open[0])) }
        waitFor { vm().practice.active }
        var previous = vm()
        for (k in 1 until open.size) {
            // Alıştırmada çizim var: sonraki alıştırma yeni tuvalde açılır (düzenleyici yeni tuvale geçer)
            scribble(0.45f)
            waitFor { vm().canvas.value!!.strokes.isNotEmpty() }
            compose.runOnIdle { assertTrue(vm().practice.open(open[k])) }
            waitFor(20_000) { vm() !== previous && vm().canvas.value != null && vm().practice.active }
            assertEquals(open[k], vm().practice.run.value?.index)
            assertTrue(vm().canvas.value!!.name.endsWith("· ${open[k] + 1}"))
            previous = vm()
        }
    }

    // --- B3 ---

    @Test
    fun texturePresetRestoresBrushSizeAndGrain() {
        openKind("Doku")
        // Greni desteklemeyen fırça (3B fırça): doku keçeli kaleme geçirir; kapatınca 3B fırçaya döner
        compose.runOnIdle {
            vm().selectBrush(BrushType.BRUSH_3D)
            vm().updateBrushSize(9f)
            vm().updateBrushColor("#123456")
        }
        val before = vm().brushSettings.value
        compose.runOnIdle { vm().useTextureBrush(V56Textures.BUILTIN[0]) }
        waitFor { vm().drawPreset.value == "texture" }
        assertEquals(BrushType.MARKER, vm().brushSettings.value.brushType)
        assertEquals(V56Textures.BUILTIN[0], vm().brushSettings.value.tuning.grain?.textureId)
        assertTrue(vm().brushSettings.value.sizePx >= 24f)
        // Başka moda geçip dönmek hazır ayarı kapatmaz
        compose.runOnIdle { vm().setMode(EditMode.SELECT); vm().setMode(EditMode.DRAW) }
        assertEquals("texture", vm().drawPreset.value)
        // Tekrar dokunma: fırça normal haline döner
        compose.runOnIdle { vm().cancelDrawPreset() }
        val after = vm().brushSettings.value
        assertNull(vm().drawPreset.value)
        assertEquals(before.brushType, after.brushType)
        assertEquals(before.sizePx, after.sizePx, 0.01f)
        assertEquals(before.colorHex, after.colorHex)
        assertEquals(before.opacity, after.opacity, 0.001f)
        // Keçeli kalemde doku kalmadı
        compose.runOnIdle { vm().selectBrush(BrushType.MARKER) }
        assertNull(vm().brushSettings.value.tuning.grain)
    }

    @Test
    fun textureOnGrainBrushKeepsBrushAndClearsGrain() {
        openKind("Kurşun doku")
        compose.runOnIdle { vm().selectBrush(BrushType.PENCIL); vm().updateBrushSize(6f) }
        compose.runOnIdle { vm().useTextureBrush(V56Textures.BUILTIN[1]) }
        assertEquals(BrushType.PENCIL, vm().brushSettings.value.brushType)
        assertEquals(V56Textures.BUILTIN[1], vm().brushSettings.value.tuning.grain?.textureId)
        compose.runOnIdle { vm().cancelDrawPreset() }
        assertEquals(BrushType.PENCIL, vm().brushSettings.value.brushType)
        assertEquals(6f, vm().brushSettings.value.sizePx, 0.01f)
        assertNull(vm().brushSettings.value.tuning.grain)
    }

    @Test
    fun unusedLightLayerIsRemovedUsedOneStays() {
        openKind("Işık")
        compose.runOnIdle { vm().selectBrush(BrushType.INK_PEN); vm().updateBrushColor("#000000") }
        val baseLayers = vm().layers.value.size
        val baseActive = vm().activeLayer.value
        // Açıp çizmeden kapatınca katman kalmaz
        compose.runOnIdle { vm().addPresetLayer(V56Presets.Kind.LIGHT) }
        waitFor { vm().layers.value.size == baseLayers + 1 && vm().drawPreset.value == "light" }
        compose.runOnIdle { vm().cancelDrawPreset() }
        waitFor { vm().layers.value.size == baseLayers }
        assertEquals(baseActive, vm().activeLayer.value)
        assertEquals(BrushType.INK_PEN, vm().brushSettings.value.brushType)
        assertEquals("#000000", vm().brushSettings.value.colorHex)
        // Gölgeden ışığa geçince boş gölge katmanı da kalmaz
        compose.runOnIdle { vm().addPresetLayer(V56Presets.Kind.SHADOW) }
        compose.runOnIdle { vm().addPresetLayer(V56Presets.Kind.LIGHT) }
        waitFor { vm().layers.value.size == baseLayers + 1 && vm().drawPreset.value == "light" }
        // Çizilen katman kapatınca kalır
        val lightLayer = vm().activeLayer.value
        scribble()
        waitFor { vm().canvas.value!!.strokes.isNotEmpty() }
        compose.runOnIdle { vm().cancelDrawPreset() }
        waitFor { vm().drawPreset.value == null }
        assertTrue(vm().layers.value.any { it.id == lightLayer })
        assertEquals(baseActive, vm().activeLayer.value)
    }

    @Test
    fun choosingAnotherBrushClosesPresetAndUsesThatBrush() {
        openKind("Gölge")
        compose.runOnIdle { vm().selectBrush(BrushType.PENCIL) }
        val baseLayers = vm().layers.value.size
        compose.runOnIdle { vm().addPresetLayer(V56Presets.Kind.SHADOW) }
        waitFor { vm().drawPreset.value == "shadow" }
        // Karar (a): fırça seçiciden başka fırça → hazır ayar kapanır, seçilen fırçaya geçilir, boş katman silinir
        compose.runOnIdle { vm().selectBrush(BrushType.MARKER) }
        assertNull(vm().drawPreset.value)
        assertEquals(BrushType.MARKER, vm().brushSettings.value.brushType)
        waitFor { vm().layers.value.size == baseLayers }
        // Parıltı da aynı
        compose.runOnIdle { vm().useGlitterBrush() }
        assertEquals("glitter", vm().drawPreset.value)
        compose.runOnIdle { vm().selectBrush(BrushType.INK_PEN) }
        assertNull(vm().drawPreset.value)
        assertEquals(BrushType.INK_PEN, vm().brushSettings.value.brushType)
    }
}
