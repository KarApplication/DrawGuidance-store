package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.ShapeLibrary
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v64 ders şekillerinin içindeki yazılar uygulamanın dilinde çizilir; hepsinin 8 dilde karşılığı vardır. */
class V64DrawnLabelTest {
    @After
    fun reset() { SciLang.look = { _, s -> s }; SciLang.decimal = ',' }

    private fun table(l: String) = File("../../app/src/main/resources/i18n/$l.tsv").readLines().associate { it.substringBefore('\t') to it.substringAfter('\t') }

    @Test
    fun drawnWordsAreTranslated() {
        val asked = sortedSetOf<String>()
        SciLang.look = { _, s -> asked += s; s }
        ShapeLibrary.bundledCategories.flatMap { it.shapes }.filter { it.id.startsWith("sci.") }.forEach { it.paths(512f, null) }
        val need = asked.filter { s -> s.none { it == '=' || it.isDigit() } }
        System.getProperty("previewDir")?.let { File(it, "cizim-etiketi.txt").writeText(asked.joinToString("\n")) }
        val missing = listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh").flatMap { l -> val t = table(l); need.filter { it.trim() !in t && it.trim() !in SAME }.map { "$l: $it" } }
        assertEquals(missing.joinToString("\n"), 0, missing.size)
    }

    @Test
    fun scaleReadsInEnglish() {
        val en = table("en"); SciLang.look = { _, s -> en[s] ?: s }; SciLang.decimal = '.'
        val texts = ShapeLibrary.find("sci.chem.ph_scale")!!.paths(512f, null).mapNotNull { it.label }
        assertTrue(texts.toString(), texts.containsAll(listOf("acidic", "neutral", "basic")))
        assertEquals("180.16", ParamModel.num(180.16)); assertEquals("−2.5", ParamModel.num(-2.5))
    }

    private companion object {
        /** Her dilde aynı yazılan adlar ve formüller. */
        val SAME = setOf<String>()
    }
}
