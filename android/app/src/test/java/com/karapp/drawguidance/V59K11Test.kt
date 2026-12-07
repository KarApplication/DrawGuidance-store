package com.karapp.drawguidance

import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.BrushStyle3
import com.karapp.drawguidance.content.model3d.Stroke3
import com.karapp.drawguidance.data.images.CanvasAssetStore
import com.karapp.drawguidance.data.images.ImageExporter
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.data.settings.Model3DPrefs
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3Pen
import com.karapp.drawguidance.ui.screens.sketch3d.SketchTool
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 K11: kişisel fırçalar ve kütüphane (C1.11), çift fırça (C1.9), 3B leke (C1.12), hareket tahmini (C2). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K11ViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun vm(prefs: Model3DPrefs?): Sketch3DViewModel {
        val tex = TextureRepository(db.texture3DDao())
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val images = ImagesRepository(db.savedImageDao(), ImageExporter(context, useGallery = false), CanvasAssetStore(db.canvasAssetDao()))
        val vm = Sketch3DViewModel(repo, tex, null, prefs, images = images)
        idle()
        vm.setViewport(900, 900)
        return vm
    }

    @Test
    fun personalBrushesAndDual() {
        val prefs = Model3DPrefs(context)
        val vm = vm(prefs)
        vm.setPreset(BrushStyle3.OIL)
        vm.updateBrushStyle { it.copy(hardness = 0.33f, dual = BrushStyle3.CHARCOAL) }
        val id = vm.savePersonalBrush("Yağlı kalın\tad")
        assertEquals(id, vm.personalId.value)
        assertEquals("Yağlı kalın ad", Model3DPrefs(context).personalBrushes().single().second)
        // Kişisel fırça seçiliyken ayar değişikliği kişisel fırçaya yazılır, ön ayar değişmez
        vm.updateBrushStyle { it.copy(hardness = 0.7f) }
        assertEquals(0.7f, vm.personal.value.single().style.hardness)
        vm.setPreset(BrushStyle3.OIL)
        assertNull(vm.personalId.value)
        assertEquals(0.33f, vm.brushStyle.value.hardness)
        // Yeniden açılınca kişisel fırça yerinde; seçilince ayarları ve çift fırçası gelir
        val vm2 = vm(prefs)
        assertEquals(1, vm2.personal.value.size)
        vm2.setPersonal(id)
        assertEquals(0.7f, vm2.brushStyle.value.hardness)
        assertEquals(BrushStyle3.CHARCOAL, vm2.brushStyle.value.dual)
        assertEquals(SketchTool.PEN, vm2.tool.value)
        // Çizilen çizgi çift fırçayı taşır
        val sid = vm2.finishStroke(FloatArray(40) { i -> if (i % 2 == 0) 200f + i * 6f else 400f }, null, false)!!
        assertEquals(BrushStyle3.CHARCOAL, BrushStyle3.decode(vm2.model.value!!.strokes.single { it.id == sid }.style)!!.dual)
        vm2.deletePersonal(id)
        assertTrue(vm2.personal.value.isEmpty() && Model3DPrefs(context).personalBrushes().isEmpty())
        assertNull(vm2.personalId.value)
    }

    @Test
    fun smudgeMixesStrokeColorsAndPredicts() {
        val vm = vm(null)
        vm.setPreset(BrushStyle3.PEN)
        vm.setColor(0xFFFF0000.toInt())
        val red = vm.finishStroke(FloatArray(40) { i -> if (i % 2 == 0) 200f + i * 6f else 400f }, null, false)!!
        vm.setColor(0xFF0000FF.toInt())
        val blue = vm.finishStroke(FloatArray(40) { i -> if (i % 2 == 0) 200f + i * 6f else 440f }, null, false)!!
        vm.setTool(SketchTool.SMUDGE)
        vm.setOpacity(1f)
        // Kırmızıdan maviye doğru leke: mavi çizginin rengi kırmızıya kayar
        vm.beginSmudge()
        for (k in 0..10) vm.smudgeAt(300f, 400f + k * 4f, 30f)
        vm.endSmudge()
        val m = vm.model.value!!
        val b = m.strokes.single { it.id == blue }
        assertTrue(b.colors != null && b.colors!!.any { (it shr 16 and 0xFF) > 0 })
        assertEquals(0xFFFF0000.toInt(), m.strokes.single { it.id == red }.colorAt(0))
        // Tek geri almayla leke geri alınır
        vm.undo()
        assertNull(vm.model.value!!.strokes.single { it.id == blue }.colors)
        // Hareket tahmini: son hızla bir adım ileri, sınırlı
        assertEquals(30f to 10f, Sketch3Pen.predict(listOf(10f, 20f), listOf(10f, 10f)))
        assertEquals(140f to 0f, Sketch3Pen.predict(listOf(0f, 100f), listOf(0f, 0f), maxPx = 40f))
        assertNull(Sketch3Pen.predict(listOf(5f, 5f), listOf(5f, 5f)))
        assertNotEquals(SketchTool.PEN, vm.tool.value)
        @Suppress("UNUSED_VARIABLE") val unused: Stroke3? = null
    }
}
