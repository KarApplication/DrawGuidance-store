package com.karapp.drawguidance

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.library.science.PageAnim
import com.karapp.drawguidance.data.export.DocFormat
import com.karapp.drawguidance.data.images.CbzOptions
import com.karapp.drawguidance.data.images.CmykFormat
import com.karapp.drawguidance.data.images.ImageSharer
import com.karapp.drawguidance.data.images.ImagesRepository
import com.karapp.drawguidance.data.images.PageAnimExport
import com.karapp.drawguidance.data.images.SavedImageDao
import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.CanvasUi
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.TimeLapse
import com.karapp.drawguidance.data.print.CmykOptions
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/** v66 bütün kaydetme biçimleri cihazda: dosya gerçekten yazılır (galeri / İndirilenler), okunur ve Kaydedilenler'e girer. */
@RunWith(AndroidJUnit4::class)
class V66SaveDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun shape(id: String, kind: String, x: Float, y: Float, w: Float, h: Float): Stroke = ShapeFactory.build(
        ShapeLibrary.PREFIX + kind, Offset(x, y), Offset(x + w, y + h), ShapeStyle(strokeColorHex = "#263238", strokeWidth = 3f), id = id, order = 0,
    )!!

    @Test
    fun everyFormatIsWrittenAndListed() = runBlocking {
        val repo = GlobalContext.get().get<ImagesRepository>(); val dao = GlobalContext.get().get<SavedImageDao>()
        dao.observeAll().first().forEach { repo.delete(it.id) }
        val a = shape("a", "sci.phys.pendulum", 40f, 40f, 300f, 300f); val b = shape("b", "sci.chem.ph_scale", 60f, 100f, 300f, 190f)
        val c = CanvasUi("c", "Not", 600, 848, "#FFFFFF", false, listOf(listOf(a), listOf(b)), 0, 0)
        val o = repo.defaultOptions(c)
        repo.saveCanvasAsImage(c, o)
        repo.saveCanvasAsImage(c, o.copy(format = com.karapp.drawguidance.data.settings.ImageFormat.JPEG, allPages = true))
        for (f in listOf(CmykFormat.TIFF, CmykFormat.PDF)) repo.exportCmykDocument(c, o.copy(cmyk = CmykOptions(), cmykFormat = f))
        repo.exportPdf(c)
        repo.exportCbz(c, CbzOptions("roman"))
        for (f in DocFormat.entries) repo.exportDoc(c, f, "belge")
        val item = PageAnim.item("a", ShapeRegistry.paramModel(a.shape!!.kind)!!, a.shape!!.params.orEmpty())!!
        val layered = c.copy(layers = listOf(Layer("L1", "1"), Layer("L2", "2")), pages = listOf(listOf(a.copy(layerId = "L1"), b.copy(layerId = "L2"))))
        for (f in TimeLapse.Format.entries) {
            assertNotNull(repo.exportPageAnim(c, PageAnimExport.Options(f, 480, 10, 1, items = mapOf(0 to listOf(item)), fileName = "canli"), progress = {}, cancelled = { false }))
            assertNotNull(repo.exportTimeLapse(c, TimeLapse.Options(seconds = 1, format = f, maxSide = 480, holdSeconds = 0f), "kurulus", progress = {}, cancelled = { false }))
            assertNotNull(repo.exportAnimation(layered, AnimationAssist.Settings(), f, 480, "film", progress = {}, cancelled = { false }))
        }
        val glb = File(context.cacheDir, "kule.glb").apply { writeBytes(ByteArray(64) { 1 }) }
        repo.saveVideo(glb, "Kule", "model3d:x", "model/gltf-binary", 0, 0)
        val list = dao.observeAll().first()
        assertEquals(
            listOf("CBZ", "DXF", "GIF", "GIF", "GIF", "GLB", "JPEG", "JPEG", "MP4", "MP4", "MP4", "PDF", "PDF", "PNG", "PSD", "SVG", "TIFF"), list.map { it.typeLabel }.sorted(),
        )
        for (i in list) {
            val n = context.contentResolver.openInputStream(ImageSharer.shareUri(context, i.uri))!!.use { it.readBytes().size.toLong() }
            android.util.Log.i("DGSAVE", "${i.typeLabel} ${i.location} $n")
            assertEquals(i.location, i.sizeBytes, n); assertTrue(i.location, n > 0 && i.defaultLocation)
            if (i.typeLabel == "MP4") {
                val m = MediaMetadataRetriever().apply { setDataSource(context, Uri.parse(i.uri)) }
                assertTrue(i.location, m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() > 100); m.release()
            }
        }
        list.forEach { repo.delete(it.id) }
        assertTrue(dao.observeAll().first().isEmpty())
    }
}
