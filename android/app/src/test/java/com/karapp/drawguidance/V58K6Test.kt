package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.GifWriter
import com.karapp.drawguidance.content.model3d.Layer3
import com.karapp.drawguidance.content.model3d.Lighting3
import com.karapp.drawguidance.content.model3d.OrbitTrack
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.content.model3d.VideoSpec
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.ui.screens.sketch3d.SketchMode
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v58 B6.1 ışık stüdyosu, B6.2 katman örtücülüğü ve karışımı, B6.3 tek katman, B6.5 video seçenekleri. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V58StudioViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun vm(): Sketch3DViewModel {
        val tex = TextureRepository(db.texture3DDao())
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context, useGallery = false), CanvasAssetStore(db.canvasAssetDao()))
        val vm = Sketch3DViewModel(repo, tex, null, null, images = images)
        idle()
        vm.setViewport(600, 600)
        return vm
    }

    @Test
    fun lightsPresetsExposureAndUndo() {
        val vm = vm()
        assertEquals(1, vm.addLight())
        assertEquals(2, vm.addLight())
        assertEquals(3, vm.addLight())
        assertEquals(-1, vm.addLight())
        assertEquals(3, vm.model.value!!.scene.lights.size)
        vm.updateLight(2) { it.copy(intensity = 1.4f, color = Lighting3.color(200f, 0.6f)) }
        assertEquals(1.4f, vm.light(2)!!.intensity, 0.01f)
        vm.removeLight(1)
        assertEquals(2, vm.model.value!!.scene.lights.size)
        assertEquals(1.4f, vm.light(1)!!.intensity, 0.01f)
        vm.updateLight(0) { it.copy(yaw = 123f) }
        assertEquals(123f, vm.model.value!!.scene.light.yaw, 0f)
        vm.setExposure(5f)
        assertEquals(2f, vm.model.value!!.scene.exposure, 0f)
        vm.applyLightPreset("sunset")
        val s = vm.model.value!!.scene
        assertEquals(Lighting3.preset("sunset")!!.light, s.light)
        assertEquals(1, s.lights.size)
        assertEquals(1f, s.exposure, 0f)
        vm.undo()
        assertEquals(2f, vm.model.value!!.scene.exposure, 0f)
    }

    @Test
    fun layerOpacityBlendAndSolo() {
        val vm = vm()
        val first = vm.activeLayer.value
        vm.finishStroke(floatArrayOf(200f, 300f, 400f, 300f), null, true)
        vm.addLayer()
        val second = vm.activeLayer.value
        vm.finishStroke(floatArrayOf(200f, 350f, 400f, 350f), null, true)
        vm.setLayerOpacity(second, 0.25f)
        vm.setLayerBlend(second, Layer3.BLEND_SCREEN)
        val l = vm.model.value!!.layers.single { it.id == second }
        assertEquals(0.25f, l.opacity, 0f); assertEquals(Layer3.BLEND_SCREEN, l.blend)
        // v59 C4: 17 mod; aralık dışı değer son moda (Parlaklık) sıkışır
        vm.setLayerBlend(second, 99)
        assertEquals(Layer3.BLEND_LUMINOSITY, vm.model.value!!.layers.single { it.id == second }.blend)
        // Tek katman: yalnız o katman görünür ve etkin olur; seçim de yalnız onda
        vm.toggleSolo(first)
        assertEquals(first, vm.solo.value)
        assertEquals(first, vm.activeLayer.value)
        vm.setMode(SketchMode.SELECT)
        vm.selectAll()
        assertEquals(1, vm.selection.value.size)
        vm.toggleSolo(first)
        assertNull(vm.solo.value)
        vm.selectAll()
        assertEquals(2, vm.selection.value.size)
    }

    @Test
    fun videoSpecPathsAndTransparentGif() {
        val vm = vm()
        vm.addPrimitive(PrimitiveKind.CUBE)
        val base = vm.model.value!!.camera
        // Sallanma: başlangıç ve son kare aynı yerde döner; en çok ±yarım açı
        val swing = OrbitTrack.path(base, 40, 90f, VideoSpec.SWING, false, 0f)
        assertEquals(base.yaw, swing[0].yaw, 1e-4f)
        assertEquals(45f, swing.maxOf { it.yaw - base.yaw }, 0.5f)
        assertEquals(-45f, swing.minOf { it.yaw - base.yaw }, 0.5f)
        // Yumuşak hızlanma: ilk adım doğrusaldan küçük, son kare açıya varır
        val eased = OrbitTrack.path(base, 30, 180f, VideoSpec.SPIN, true, 0f)
        val linear = OrbitTrack.path(base, 30, 180f, VideoSpec.SPIN, false, 0f)
        assertTrue(eased[1].yaw - base.yaw < linear[1].yaw - base.yaw)
        assertEquals(base.yaw + 180f, eased.last().yaw, 1e-3f)
        // Yakınlaşma ortada en büyük, başta ve sonda aynı
        val zoom = OrbitTrack.path(base, 21, 360f, VideoSpec.SPIN, false, 0.4f)
        assertEquals(base.zoom * (1f + 0.4f * kotlin.math.sin(Math.PI * 10 / 21).toFloat()), zoom[10].zoom, 1e-4f)
        assertTrue(zoom.all { it.zoom <= zoom[10].zoom + 1e-6f })
        assertEquals(base.zoom, zoom[0].zoom, 1e-5f)
        // Boyutlar
        assertEquals(1280 to 720, VideoSpec(size = VideoSpec.SIZE_720).dimensions)
        assertEquals(3840 to 2160, VideoSpec(size = VideoSpec.SIZE_4K).dimensions)
        assertEquals(1080 to 1080, VideoSpec(size = VideoSpec.SIZE_SQUARE).dimensions)
        assertEquals(480 to 480, VideoSpec(gif = true, size = VideoSpec.SIZE_SQUARE).dimensions)
        assertFalse(VideoSpec(gif = false, transparent = true).transparentBackground)
        // Saydam GIF: grafik denetiminde saydamlık bayrağı ve sıra 255; saydam pikseller o sırayla
        val g = GifWriter(4, 4, 5, transparent = true)
        g.addFrame(IntArray(16) { if (it < 8) 0 else 0xFFFF0000.toInt() })
        val bytes = g.finish()
        val gce = (0 until bytes.size - 7).first { bytes[it] == 0x21.toByte() && bytes[it + 1] == 0xF9.toByte() }
        assertEquals(0x09, bytes[gce + 3].toInt() and 0xFF)
        assertEquals(GifWriter.TRANSPARENT, bytes[gce + 6].toInt() and 0xFF)
        // Gerçek dışa aktarım: kare GIF, saydam, sallanarak
        val out = java.io.File(context.cacheDir, "v58video").apply { deleteRecursively() }
        vm.exportVideo(VideoSpec(gif = true, degrees = 90, seconds = 1, motion = VideoSpec.SWING, transparent = true, size = VideoSpec.SIZE_SQUARE), out)
        val deadline = System.currentTimeMillis() + 60_000
        while (vm.videoProgress.value != null && System.currentTimeMillis() < deadline) { idle(); Thread.sleep(50) }
        idle()
        val file = out.listFiles()!!.single { it.name.endsWith(".gif") }
        val head = file.readBytes()
        assertEquals(480, (head[6].toInt() and 0xFF) or ((head[7].toInt() and 0xFF) shl 8))
        assertEquals(480, (head[8].toInt() and 0xFF) or ((head[9].toInt() and 0xFF) shl 8))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V58StudioUiTest : V23EditorBase() {
    @Test
    fun lightStudioLayerSettingsAndVideoOptions() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        vm.addPrimitive(PrimitiveKind.SPHERE)
        vm.setMode(SketchMode.VIEW)
        waitFor { exists("sketch3d_light") }
        compose.onNodeWithTag("sketch3d_light").performScrollTo().performClick()
        waitFor { exists("sketch3d_light_studio") }
        compose.onNodeWithTag("sketch3d_light_preset_studio").performScrollTo().performClick()
        waitFor { vm.model.value!!.scene.lights.size == 2 }
        compose.onNodeWithTag("sketch3d_light_add").performScrollTo().performClick()
        waitFor { vm.model.value!!.scene.lights.size == 3 && !exists("sketch3d_light_add") }
        // Yerleştirme alanına dokunmak seçili ışığı (yeni eklenen) taşır
        val before = vm.model.value!!.scene.lights[2]
        compose.onNodeWithTag("sketch3d_light_pad").performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.9f, height / 2f)) }
        waitFor { vm.model.value!!.scene.lights[2] != before }
        assertEquals(90f, vm.model.value!!.scene.lights[2].yaw, 3f)
        settleFor(300)
        shot("v58-sk3-light-studio")
        compose.onNodeWithTag("sketch3d_light_remove").performScrollTo().performClick()
        waitFor { vm.model.value!!.scene.lights.size == 2 }
        // Katman ayarları ve tek katman (uzun basma)
        compose.onNodeWithTag("sketch3d_layers").performClick()
        waitFor { exists("sketch3d_layer_settings") }
        compose.onNodeWithTag("sketch3d_blend_${Layer3.BLEND_MULTIPLY}").performScrollTo().performClick()
        waitFor { vm.model.value!!.layers.first().blend == Layer3.BLEND_MULTIPLY }
        val id = vm.model.value!!.layers.first().id
        compose.onNodeWithTag("sketch3d_layer_$id").performTouchInput { longClick(androidx.compose.ui.geometry.Offset(40f, height / 2f)) }
        waitFor { vm.solo.value == id }
        compose.onNodeWithTag("sketch3d_layer_solo").performScrollTo().performClick()
        waitFor { vm.solo.value == null }
        settleFor(300)
        shot("v58-sk3-layer-settings")
    }
}
