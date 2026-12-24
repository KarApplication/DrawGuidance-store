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
            ContentCodec.decodeDocument(File(d, "content.bin").readBytes()).pages.flatten().mapNotNull { it.text?.content }
        }.toSet()
        assertTrue("şablon yazıları okunamadı", texts.size > 150)
        val open = texts.filter { t -> t !in same && t.any { it.isLetter() } && !t.startsWith("1. x²") }
        for (lang in listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) {
            val table = I18n.load(lang)
            assertEquals("$lang: çevrilmemiş şablon yazıları", emptyList<String>(), open.filter { it !in table })
        }
    }
}
