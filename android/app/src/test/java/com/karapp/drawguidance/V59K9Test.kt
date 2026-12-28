package com.karapp.drawguidance

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.PrimitiveKind
import com.karapp.drawguidance.content.model3d.Sketch3Example
import com.karapp.drawguidance.data.library.Model3DRepository
import com.karapp.drawguidance.data.library.TextureRepository
import com.karapp.drawguidance.data.local.AppDatabase
import com.karapp.drawguidance.data.local.Model3DEntity
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v59 C7 tek örnek çizim: 3B Çizimlerim'e eklenmesi, 3B Çizim ekranından açılması, eski örneklerin silinmesi. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59ExampleViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val tex = TextureRepository(db.texture3DDao())

    @After fun close() { db.close(); org.koin.core.context.stopKoin() }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle() }

    private fun waitIdle(cond: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 20_000
        while (!cond() && System.currentTimeMillis() < deadline) { idle(); Thread.sleep(20) }
        idle()
    }

    @Test
    fun seedingReplacesOldSamplesWithTheSingleExample() {
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        runBlocking {
            // Eski örnekler (v56 manzaralar) ve kullanıcının kendi çizimi
            for (id in listOf("sk-camp", "sk-harbor", "sk-village")) {
                repo.upsert(Sketch3Example.model().copy(id = id, name = id), Model3DEntity.SAMPLE, 1L, 1L)
            }
            repo.save(Sketch3Example.model().copy(id = "benim", name = "Benim çizimim"))
        }
        context.getSharedPreferences("models3d", android.content.Context.MODE_PRIVATE).edit().putInt("samples_version", 2).commit()
        repo.warmUp()
        waitIdle { runBlocking { db.model3DDao().idsBySource(Model3DEntity.SAMPLE) } == listOf(Sketch3Example.ID) }
        runBlocking {
            assertEquals(listOf(Sketch3Example.ID), db.model3DDao().idsBySource(Model3DEntity.SAMPLE))
            val ex = repo.load(Sketch3Example.ID)!!
            assertEquals(context.getString(R.string.v59_example_name), ex.name)
            assertEquals(Sketch3Example.LAYERS.map { context.getString(context.resources.getIdentifier("v59_ex_layer_$it", "string", context.packageName)) }, ex.layers.map { it.name })
            // Kullanıcının çizimi kalır
            assertEquals("Benim çizimim", repo.load("benim")!!.name)
        }
    }

    @Test
    fun openExampleStartsANewUnsavedDrawingWithItsOwnId() {
        val repo = Model3DRepository(context, db.model3DDao(), tex)
        val vm = Sketch3DViewModel(repo, tex, null, null)
        idle()
        vm.setViewport(600, 600)
        vm.addPrimitive(PrimitiveKind.CUBE)
        assertTrue(vm.canUndo.value)
        vm.openExample()
        val m = vm.model.value!!
        assertNotEquals(Sketch3Example.ID, m.id)
        assertEquals(context.getString(R.string.v59_example_name), m.name)
        assertEquals(Sketch3Example.model().parts.size, m.parts.size)
        assertEquals(Sketch3Example.LAYERS, m.layers.map { it.id })
        assertEquals("base", vm.activeLayer.value)
        assertFalse(vm.canUndo.value)
        assertTrue(vm.dirty.value)
        // Kaydet ve aç: önceki çizim kaydedilir, sonra örnek açılır
        vm.openExample(saveFirst = true)
        waitIdle { vm.model.value!!.id != m.id }
        assertTrue(runBlocking { db.model3DDao().allIds() }.contains(m.id))
        assertNotEquals(m.id, vm.model.value!!.id)
    }
}

/** v59 C7 arayüz: "3B çizim oluştur" penceresinde örnek yok; 3B Çizim ekranındaki ⋮ menüsünden açılır. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w411dp-h891dp-xxhdpi")
class V59ExampleUiTest : V23EditorBase() {
    @Test
    fun createDialogHasNoSamplesAndMenuOpensTheExample() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        compose.runOnUiThread {
            compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { com.karapp.drawguidance.ui.components.New3dSheet(onCreate = {}, onDismiss = {}) } }
        }
        waitFor { exists("new_3d_sheet") }
        assertFalse(exists("new_3d_sample_none") || exists("new_3d_cat_forms"))
        assertTrue(exists("new_3d_plane_FRONT") && exists("new_3d_create"))

        val k = GlobalContext.get()
        val vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        vm.addPrimitive(PrimitiveKind.CUBE)
        // Değişiklik varken sorar; "Kaydetmeden aç" örneği açar
        compose.onNodeWithTag("sketch3d_more").performClick()
        waitFor { exists("sketch3d_open_example") }
        compose.onNodeWithTag("sketch3d_open_example").performClick()
        waitFor { exists("example_discard_open") }
        shot("v59-example-ask")
        compose.onNodeWithTag("example_discard_open").performClick()
        waitFor { vm.model.value?.layers?.map { it.id } == Sketch3Example.LAYERS }
        assertEquals(Sketch3Example.LAYERS.size, vm.model.value!!.layers.size)
        settleFor(600)
        shot("v59-example-open")
    }
}
