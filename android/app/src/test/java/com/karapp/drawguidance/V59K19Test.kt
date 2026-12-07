package com.karapp.drawguidance

import com.karapp.drawguidance.content.comic.ComicLinesKind
import com.karapp.drawguidance.data.billing.PremiumFeature
import com.karapp.drawguidance.data.billing.PremiumRules
import com.karapp.drawguidance.data.comicassets.ComicAssetKind
import com.karapp.drawguidance.data.comicassets.ComicAssets
import com.karapp.drawguidance.data.comicassets.ComicProp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v59 K19 (C14) çizgi roman modunda Premium nesnelerin, karakterlerin ve odak çizgilerinin 1/3'ü Free: her Premium
 * nesne kategorisinde ⌈n/3⌉, karakterlerde 9/26, odak çizgilerinde 8/24; efektler, tonlar ve desenler değişmedi;
 * iOS kuralları aynı listeleri taşıyor.
 */
class V59K19Test {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "ios/DrawGuidance").isDirectory }
    private val catalog = ComicAssets.parse(File(root, "android/app/src/main/assets/comic/catalog.json").readText())

    private fun ceil3(n: Int) = (n + 2) / 3

    @Test
    fun oneThirdOfPremiumObjectsPerCategoryAreFree() {
        val objects = catalog.objects
        val premiumBefore = objects.filter { it.category !in PremiumRules.FREE_OBJECT_CATEGORIES && it.id !in PremiumRules.FREE_OBJECTS }
        val free = PremiumRules.freeThirdObjects(objects)
        for ((cat, list) in premiumBefore.groupBy { it.category }) {
            val freed = list.count { it.id in free }
            assertEquals(cat, ceil3(list.size), freed)
        }
        PremiumRules.objectsProvider = { objects }
        try {
            val locked = objects.count { PremiumRules.propFeature(ComicAssetKind.OBJECT, it) != null }
            assertEquals(premiumBefore.size - free.size, locked)
            assertTrue("en az 1/3", free.size * 3 >= premiumBefore.size)
            // Efektler değişmedi
            val fx = catalog.effects.count { PremiumRules.propFeature(ComicAssetKind.EFFECT, it) != null }
            val fxBefore = catalog.effects.count { it.category !in PremiumRules.FREE_EFFECT_CATEGORIES && it.id !in PremiumRules.FREE_EFFECTS }
            assertEquals(fxBefore, fx)
        } finally {
            PremiumRules.objectsProvider = { runCatching { ComicAssets.catalog.objects }.getOrDefault(emptyList()) }
        }
    }

    @Test
    fun downloadedPackObjectsJoinTheRule() {
        fun p(id: String, cat: String) = ComicProp(id, listOf("manga"), cat, file = "f", thumb = "t", w = 1, h = 1)
        val list = listOf(p("x3", "yeni"), p("x1", "yeni"), p("x2", "yeni"), p("x4", "yeni"), p("b1", "belge"))
        assertEquals(setOf("x1", "x4"), PremiumRules.freeThirdObjects(list))
    }

    @Test
    fun oneThirdOfPremiumCharactersAreFree() {
        assertTrue(PremiumRules.PREMIUM_CHARACTERS.containsAll(PremiumRules.FREE_THIRD_CHARACTERS))
        assertEquals(ceil3(PremiumRules.PREMIUM_CHARACTERS.size), PremiumRules.FREE_THIRD_CHARACTERS.size)
        // Sahibin listesinde her üçünden ilki
        assertEquals(PremiumRules.PREMIUM_CHARACTERS.filterIndexed { i, _ -> i % 3 == 0 }.toSet(), PremiumRules.FREE_THIRD_CHARACTERS)
        val byId = catalog.characters.associateBy { it.id }
        PremiumRules.FREE_THIRD_CHARACTERS.forEach { id -> assertNull(id, PremiumRules.characterFeature(byId.getValue(id))) }
        val stillPremium = catalog.characters.count { PremiumRules.characterFeature(it) == PremiumFeature.COMIC_CHARACTERS_ADVANCED }
        assertEquals(PremiumRules.PREMIUM_CHARACTERS.size - PremiumRules.FREE_THIRD_CHARACTERS.size, stillPremium)
    }

    @Test
    fun oneThirdOfPremiumFocusLinesAreFree() {
        val advancedBefore = ComicLinesKind.entries.filter { it.ordinal > ComicLinesKind.BURST.ordinal }
        assertEquals(24, advancedBefore.size)
        assertEquals(advancedBefore.filterIndexed { i, _ -> i % 3 == 0 }.toSet(), PremiumRules.FREE_THIRD_LINES)
        assertEquals(16, ComicLinesKind.entries.count { PremiumRules.isAdvancedLines(it) })
        // İlk dört tür yine Free
        listOf(ComicLinesKind.SPEED_H, ComicLinesKind.SPEED_V, ComicLinesKind.FOCUS, ComicLinesKind.BURST).forEach { assertTrue(!PremiumRules.isAdvancedLines(it)) }
    }

    @Test
    fun iosRulesMatch() {
        val swift = File(root, "ios/DrawGuidance/Data/Comic/ComicPremiumRules.swift").readText()
        fun set(name: String) = Regex("\"([^\"]+)\"").findAll(swift.substringAfter("static let $name").substringBefore("]")).map { it.groupValues[1] }.toSet()
        assertEquals(PremiumRules.FREE_THIRD_CHARACTERS, set("FREE_THIRD_CHARACTERS"))
        val lines = Regex("\\.([A-Z_]+)").findAll(swift.substringAfter("static let FREE_THIRD_LINES").substringBefore("]")).map { it.groupValues[1] }.toSet()
        assertEquals(PremiumRules.FREE_THIRD_LINES.map { it.name }.toSet(), lines)
        assertTrue(swift.contains("ComicPremiumRules.isAdvancedLines") || swift.contains("static func isAdvancedLines"))
        assertTrue(File(root, "ios/DrawGuidance/Features/CanvasEdit/V53ComicWindows.swift").readText().contains("ComicPremiumRules.isAdvancedLines(k)"))
    }
}
