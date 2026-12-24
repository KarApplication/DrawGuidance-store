package com.karapp.drawguidance

import com.karapp.drawguidance.data.local.ContentCodec
import com.karapp.drawguidance.i18n.I18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Hazır şablonlardaki her yazının dokuz dilde karşılığı olmalı; yoksa tuval öteki dillerde Türkçe açılır. */
class V64TemplateLanguageTest {
    /** Her dilde aynı kalan yazılar: ses taklitleri, denklemler ve kelime defterinin örnek (İngilizce) satırları. */
    private val same = setOf(
        "HAHAHA", "WHOOSH!", "BAM!", "CH₄ + 2 O₂ → CO₂ + 2 H₂O", "6CO₂ + 6H₂O  →  C₆H₁₂O₆ + 6O₂",
        "R = 20 Ω, I = 3 A → V = I · R = 60 V", "P = V · I = 60 · 3 = 180 W",
        "journey", "curious", "improve", "borrow",
        "The journey took three days.", "Cats are curious animals.", "Practice helps you improve.", "Can I borrow your pen?",
    )

    @Test
    fun everyTemplateTextIsTranslated() {
        val dir = listOf(File("src/main/assets/templates"), File("app/src/main/assets/templates")).first { it.isDirectory }
        val texts = dir.listFiles()!!.filter { it.isDirectory }.flatMap { d ->
            ContentCodec.decodeDocument(File(d, "content.bin").readBytes()).pages.flatten().flatMap { s ->
                listOfNotNull(s.text?.content) + s.diagram?.nodes.orEmpty().map { it.text } +
                    s.shape?.subpaths.orEmpty().mapNotNull { it.label }.filter { l -> Regex("[a-zçğıöşü]{4}").containsMatchIn(l) }
            }
        }.toSet()
        assertTrue("şablon yazıları okunamadı", texts.size > 150)
        val open = texts.filter { t -> t !in same && t.any { it.isLetter() } && !t.contains("tanθ") && !t.startsWith("1. x²") }
        for (lang in listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) {
            val table = I18n.load(lang)
            assertEquals("$lang: çevrilmemiş şablon yazıları", emptyList<String>(), open.filter { it !in table })
        }
    }

    /** Belgede Türkçe saklanan ilk katmanın adı ("Katman 1") her dilde çevrilerek gösterilir. */
    @Test
    fun defaultLayerNameFollowsTheLanguage() {
        val lang = I18n.language
        try {
            val name = com.karapp.drawguidance.data.model.Layer.Default.name
            val shown = listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh").associateWith { I18n.setLanguage(it); I18n.tr(name) }
            assertEquals("Layer 1", shown["en"])
            assertTrue(shown.toString(), shown.values.none { it.contains("Katman") } && shown.values.all { it.contains("1") })
        } finally { I18n.setLanguage(lang) }
    }

    /** Şekil ve diyagram etiketleri de çevrilir; ondalık ayracı dile uyar. */
    @Test
    fun shapeAndDiagramLabelsFollowTheLanguage() {
        val dir = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        val opener = com.karapp.drawguidance.data.templates.CanvasTemplates.opener
        val lang = I18n.language
        try {
            com.karapp.drawguidance.data.templates.CanvasTemplates.opener = { File(dir, it).inputStream() }
            I18n.setLanguage("en")
            fun page(id: String) = ContentCodec.decodeDocument(com.karapp.drawguidance.data.templates.CanvasTemplates.prepare(id, "x")!!.content).pages.flatten()
            val chem = page("notes_chemistry").flatMap { it.shape?.subpaths.orEmpty() }.mapNotNull { it.label }
            assertTrue(chem.toString(), "acidic" in chem && "glucose · M = 180.16 g/mol" in chem && chem.none { it == "asidik" })
            assertTrue(page("notes_mindmap").flatMap { it.diagram?.nodes.orEmpty() }.any { it.text == "Photosynthesis" })
            assertTrue(page("notes_physics").flatMap { it.shape?.subpaths.orEmpty() }.any { it.label == "R = 40.8 m; h = 10.2 m" })
        } finally {
            com.karapp.drawguidance.data.templates.CanvasTemplates.opener = opener; I18n.setLanguage(lang)
        }
    }
}
