package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.ModelEdit
import com.karapp.drawguidance.content.model3d.PaintLayers3
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.content.model3d.Texture
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.inbox.InboxRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.screens.sketch3d.SketchTool
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K13 (C5) modele boyama: boya katmanları ve kanallar, 2B doku görünümü, fotoğraf, doku ayarları, dışa aktarma, paketler. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K13ViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private lateinit var tex: TextureRepository

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun vm(): Sketch3DViewModel {
        tex = TextureRepository(db.texture3DDao())
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context, useGallery = false), CanvasAssetStore(db.canvasAssetDao()))
        val vm = Sketch3DViewModel(repo, tex, null, null, images = images)
        idle()
        vm.setViewport(600, 600)
        return vm
    }

    private fun waitIdle(cond: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (!cond() && System.currentTimeMillis() < deadline) { idle(); Thread.sleep(20) }
        idle()
    }

    private fun cubeVm(): Pair<Sketch3DViewModel, FloatArray> {
        val vm = vm()
        vm.addPrimitive(PrimitiveKind.CUBE)
        vm.presetView(1)
        val cube = vm.model.value!!.parts.single()
        val c = vm.currentView()!!.project(ModelEdit.worldBounds(cube).center)
        vm.setTool(SketchTool.PAINT)
        vm.setOpacity(1f); vm.setSize(30f)
        return vm to c
    }

    @Test
    fun paintLayersAndChannels() {
        val (vm, c) = cubeVm()
        val lid = vm.addPaintLayer()
        idle()
        assertEquals(lid, vm.paintLayer.value)
        assertEquals(1, vm.paintLayers.value.size)
        vm.setColor(0xFF43A047.toInt())
        vm.paintStroke(floatArrayOf(c[0] - 30f, c[1], c[0] + 30f, c[1]))
        var part = vm.model.value!!.parts.single()
        assertNull("modelin kendi dokusu değişmez", part.material.texture)
        val layer = part.paintLayers.single()
        assertEquals(lid, layer.id)
        val lt = tex.cached(layer.color!!)!!
        assertTrue(lt.px.count { it == 0xFF43A047.toInt() } > 30)
        assertTrue("katman saydam başlar", lt.px.any { it ushr 24 == 0 })
        // Pürüzlülük kanalı aynı katmana
        vm.setPaintChannel(PaintLayers3.CHANNEL_ROUGH); vm.setPaintValue(0.1f)
        vm.paintStroke(floatArrayOf(c[0], c[1] - 30f, c[0], c[1] + 30f))
        part = vm.model.value!!.parts.single()
        assertNotNull(part.paintLayers.single().rough)
        // Katman görünmezse ve örtücülüğü değişince bütün parçalarda
        vm.setPaintLayerOpacity(lid, 0.4f)
        assertEquals(0.4f, vm.model.value!!.parts.single().paintLayers.single().opacity)
        vm.setPaintLayerVisible(lid, false)
        idle()
        assertFalse(vm.paintLayers.value.single().visible)
        vm.setPaintLayerVisible(lid, true)
        // Katman modelin dokusuna indirilir
        vm.mergePaintLayer(lid)
        part = vm.model.value!!.parts.single()
        assertTrue(part.paintLayers.isEmpty())
        assertNotNull(part.material.texture); assertNotNull(part.material.roughnessMap)
        assertFalse(part.material.texture!!.startsWith(PaintLayers3.COMP))
        assertNull(vm.paintLayer.value)
        // Metalik kanal modelin kendi malzemesine
        vm.setPaintChannel(PaintLayers3.CHANNEL_METAL); vm.setPaintValue(1f)
        vm.paintStroke(floatArrayOf(c[0] - 20f, c[1], c[0] + 20f, c[1]))
        assertNotNull(vm.model.value!!.parts.single().material.metallicMap)
        assertTrue(com.karapp.drawguidance.content.model3d.Layers3.needsSoftware(vm.model.value!!))
        // Katman silme
        val l2 = vm.addPaintLayer()
        vm.setPaintChannel(PaintLayers3.CHANNEL_COLOR)
        vm.paintStroke(floatArrayOf(c[0] - 20f, c[1], c[0] + 20f, c[1]))
        vm.deletePaintLayer(l2)
        assertTrue(vm.model.value!!.parts.single().paintLayers.isEmpty())
        vm.undo()
        assertEquals(1, vm.model.value!!.parts.single().paintLayers.size)
    }

    @Test
    fun uvViewPhotoAndAdjust() {
        val (vm, c) = cubeVm()
        vm.setColor(0xFFE53935.toInt())
        vm.paintStroke(floatArrayOf(c[0] - 20f, c[1], c[0] + 20f, c[1]))
        assertEquals(0, vm.uvTargetPart())
        val (t0, part) = vm.uvPreview()!!
        assertNotNull(t0); assertNotNull(part.mesh.uvs)
        // Doku görünümünde boyama: ilk yüzün ortasına
        val uv = part.mesh.uvs!![0]
        val cu = (uv[0] + uv[4]) / 2f; val cv = (uv[1] + uv[5]) / 2f
        vm.setColor(0xFF1E88E5.toInt())
        assertTrue(vm.paintUv(floatArrayOf(cu, cv), 6f))
        val t1 = tex.cached(vm.model.value!!.parts.single().material.texture!!)!!
        assertEquals(0xFF1E88E5.toInt(), t1.px[(cv * t1.h).toInt() * t1.w + (cu * t1.w).toInt()])
        assertNotNull(vm.miniPreview(64))
        // Fotoğraf yansıtma: tamamı yeşil fotoğraf görünen yüzleri boyar
        val photo = Texture(4, 4, IntArray(16) { 0xFF00FF00.toInt() })
        val before = vm.model.value!!.parts.single().material.texture
        assertEquals(1, vm.projectPhoto(photo, PaintLayers3.Placement(0.5f, 0.5f, 2f)))
        val t2 = tex.cached(vm.model.value!!.parts.single().material.texture!!)!!
        assertNotEquals(before, vm.model.value!!.parts.single().material.texture)
        assertTrue(t2.px.count { it == 0xFF00FF00.toInt() } > 1000)
        // Doku ayarı: ton 180° yeşili eflatuna çevirir
        assertEquals(1, vm.adjustTexture(PaintLayers3.Adjust(hue = 180f)))
        val t3 = tex.cached(vm.model.value!!.parts.single().material.texture!!)!!
        assertTrue(t3.px.count { it == 0xFFFF00FF.toInt() } > 1000)
        assertEquals(0, vm.adjustTexture(PaintLayers3.Adjust()))
    }

    @Test
    fun texturedExportsAndPackModels() {
        val (vm, c) = cubeVm()
        vm.setColor(0xFFE53935.toInt())
        vm.paintStroke(floatArrayOf(c[0] - 20f, c[1], c[0] + 20f, c[1]))
        val dir = java.io.File(context.cacheDir, "k13-export")
        vm.exportTextured(false, dir)
        waitIdle { java.io.File(dir, "Yeni 3B çizim.zip").exists() }
        // ZipFile yolu JVM dosya adı kodlamasına takılabilir; akıştan okunur
        val names = java.util.zip.ZipInputStream(java.io.File(dir, "Yeni 3B çizim.zip").inputStream()).use { z ->
            generateSequence { z.nextEntry }.map { it.name }.toList()
        }
        assertTrue(names.containsAll(listOf("model.obj", "model.mtl")) && names.any { it.startsWith("textures/color_") })
        vm.exportTextured(true, dir)
        waitIdle { java.io.File(dir, "Yeni 3B çizim.usdz").exists() }
        val usdz = java.io.File(dir, "Yeni 3B çizim.usdz").readBytes()
        assertTrue(InboxRepository.isModel(usdz))
        // Dışa aktarılan USDZ geri içe aktarılır (v59 madde 6: örnek modeller artık sunucu paketiyle değil, gömülü)
        val vm2 = vm()
        vm2.importModel(mapOf("kupa.usdz" to usdz))
        waitIdle { vm2.model.value?.parts?.isNotEmpty() == true }
        assertTrue(vm2.model.value!!.parts.isNotEmpty())
        // Model imzası: GLB ve USDZ kabul, resim ret
        assertFalse(InboxRepository.isModel(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte())))
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V59K13UiTest : V23EditorBase() {
    @Test
    fun paintLayerPanelAndUvView() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.runOnUiThread { vm.addPrimitive(PrimitiveKind.CUBE); vm.setTool(SketchTool.PAINT) }
        waitFor { exists("sketch3d_opt_paint") }
        compose.onNodeWithTag("sketch3d_opt_paint").performScrollTo().performClick()
        waitFor { exists("sketch3d_paint_layer_add") }
        compose.onNodeWithTag("sketch3d_paint_layer_add").performScrollTo().performClick()
        waitFor { vm.paintLayers.value.size == 1 && vm.paintLayer.value != null }
        compose.onNodeWithTag("sketch3d_paint_channel_${PaintLayers3.CHANNEL_ROUGH}").performScrollTo().performClick()
        waitFor { vm.paintChannel.value == PaintLayers3.CHANNEL_ROUGH && exists("sketch3d_paint_value") }
        // Doku ayarı penceresi (2B doku paneli açılmadan: panel düğmenin üstüne gelebilir)
        compose.onNodeWithTag("sketch3d_texture_adjust").performScrollTo().performClick()
        waitFor { exists("sketch3d_adjust_sheet") }
        settleFor(300)
        shot("v59-sk3-texture-adjust")
        compose.onNodeWithTag("sketch3d_adjust_apply").performClick()
        waitFor { !exists("sketch3d_adjust_sheet") }
        compose.onNodeWithTag("sketch3d_uv_view").performScrollTo().performClick()
        waitFor { vm.uvView.value && exists("sketch3d_uv_panel") && exists("sketch3d_uv_canvas") }
        settleFor(300)
        shot("v59-sk3-paint-layers")
    }
}
