package com.karapp.drawguidance

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.library.ShapeLibrary
import com.karapp.drawguidance.content.library.general.GeneralShapes
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.ui.drawing.ShapeRegistry
import com.karapp.drawguidance.ui.screens.canvasedit.components.ShapePickerModal
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot

/**
 * v59 K18 (C13) basit ve gelişmiş çizimde yeni çizim yardımcıları ve "Öne çıkanlar": şekiller çiziliyor ve kutudan
 * taşmıyor, altın spiral kesintisiz, öne çıkanlar resim tuvallerinde en üstte (not alma ve çocukta yok), iOS listesi ve
 * içerik verisi aynı, adlar 8 dilde çevrili, seçicide "Yeni" etiketi görünüyor.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V59K18Test {
    @get:Rule val compose = createComposeRule()

    @After fun tearDown() = org.koin.core.context.stopKoin()

    private val aids get() = GeneralShapes.categories.single { it.id == GeneralShapes.DRAWING_AIDS }.shapes

    @Test
    fun drawingAidsBuildInsideTheirBox() {
        assertEquals(13, aids.size)
        assertEquals(aids.map { it.id }.toSet(), GeneralShapes.NEW_IDS)
        for (s in aids) {
            val paths = s.paths()
            assertTrue("${s.id} boş", paths.isNotEmpty() && paths.all { it.points.isNotEmpty() })
            val pts = paths.flatMap { it.points }
            assertTrue("${s.id} kutudan taşıyor", pts.all { it.x in -0.05f..1.05f && it.y in -0.05f..1.05f })
            assertTrue("${s.id} kimliği", s.id.startsWith(GeneralShapes.ID_PREFIX))
            assertTrue("${s.id} etiketsiz", s.tags.isNotEmpty())
        }
    }

    @Test
    fun goldenSpiralIsContinuousAndConverges() {
        val w = 1.618034f
        val (squares, spiral) = GeneralShapes.goldenSpiral(w, 1f)
        assertTrue(squares.size >= 8)
        for (i in 1 until spiral.size) {
            val d = hypot(spiral[i].x - spiral[i - 1].x, spiral[i].y - spiral[i - 1].y)
            assertTrue("spiral kopuk: $i ($d)", d < 0.15f)
        }
        // Kareler altın oranla küçülür
        for (i in 1 until 5) assertEquals(squares[i - 1][2] / 1.618034f, squares[i][2], 1e-3f)
        assertTrue(spiral.all { it.x in -1e-3f..w + 1e-3f && it.y in -1e-3f..1.001f })
    }

    @org.junit.Ignore("v64 K4: sanatsal çizim gelişmiş menü düzenine ve yeni şekil kütüphanelerine geçti; yeni kurallar V64K4Test'te")

    @Test
    fun featuredFirstOnlyOnArtCanvases() {
        for (k in listOf(CanvasKind.ART, CanvasKind.SIMPLE_ART)) {
            val cats = ShapeRegistry.categories(k)
            assertEquals(ShapeRegistry.FEATURED, cats.first().id)
            assertEquals(GeneralShapes.FEATURED.map { ShapeLibrary.PREFIX + it }, cats.first().items)
            // Çizim yardımcıları kategorisi de seçicide
            assertTrue(cats.any { it.id == GeneralShapes.DRAWING_AIDS })
        }
        for (k in listOf(CanvasKind.NOTES, CanvasKind.KIDS, CanvasKind.COMIC)) {
            assertFalse(ShapeRegistry.categories(k).any { it.id == ShapeRegistry.FEATURED })
        }
        // Öne çıkanların hepsi kütüphanede ve çiziliyor; yenilerin hepsi öne çıkanlarda
        GeneralShapes.FEATURED.forEach { id -> assertNotNull(id, ShapeLibrary.find(ShapeLibrary.PREFIX + id)); assertTrue(ShapeRegistry.canBuild(ShapeLibrary.PREFIX + id)) }
        assertTrue(GeneralShapes.FEATURED.containsAll(GeneralShapes.NEW_IDS))
        assertTrue(ShapeRegistry.isNew(ShapeLibrary.PREFIX + "gen.thirds_grid"))
        assertFalse(ShapeRegistry.isNew(ShapeLibrary.PREFIX + "gen.cloud"))
    }

    @Test
    fun iosListAndBundleMatch() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "ios/DrawGuidance").isDirectory }
        val swift = File(root, "ios/DrawGuidance/Features/Editor/ShapePickerView.swift").readText()
        val block = swift.substringAfter("static let FEATURED: [String] = [").substringBefore("]")
        val ios = Regex("\"([^\"]+)\"").findAll(block).map { it.groupValues[1] }.toList()
        assertEquals(GeneralShapes.FEATURED, ios)
        assertTrue(swift.contains("static let DRAWING_AIDS = \"${GeneralShapes.DRAWING_AIDS}\""))
        // iOS içerik verisi yeni kategoriyi taşıyor (ios/tools/content-export ile üretildi)
        val cats = File(root, "ios/DrawGuidance/Resources/Content/catalog-categories.json").readText()
        assertTrue(cats.contains("\"id\":\"${GeneralShapes.DRAWING_AIDS}\"") && cats.contains("\"count\":13"))
    }

    @Test
    fun namesTranslatedIn8Languages() {
        val titles = aids.map { it.title } + listOf(ShapeRegistry.FEATURED_TITLE, "Çizim yardımcıları")
        for (lang in listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) {
            val tsv = javaClass.classLoader!!.getResource("i18n/$lang.tsv")!!.readText().lines().map { it.substringBefore('\t') }.toSet()
            titles.forEach { t -> assertTrue("$lang: $t", t in tsv) }
        }
    }

    @Test
    fun pickerShowsFeaturedWithNewBadges() {
        compose.setContent {
            DrawGuidanceTheme(darkTheme = false) { ShapePickerModal(CanvasKind.SIMPLE_ART, null, onDismiss = {}, onSelect = {}) }
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("shape_new_lib.gen.thirds_grid").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodesWithTag("shape_new_lib.gen.golden_spiral").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithTag("shape_new_lib.gen.cloud").fetchSemanticsNodes().isEmpty())
    }
}
