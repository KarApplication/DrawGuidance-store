package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.Preview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO

/** v64 K13 yeni parametreli fen şekillerinin hepsi için ortak denetimler. iOS eşi `SciModelsTests`. */
class SciModelsTest {
    /** [d] varsayılan değerlerde gizliyse onu gösteren seçenek. */
    private fun reveal(m: ParamModel, d: ParamDef): Map<String, String> {
        if (m.shown(d, m.values(null))) return emptyMap()
        for (e in m.defs) for (c in e.choices) if (e !== d && m.shown(d, m.values(mapOf(e.key to c)))) return mapOf(e.key to c)
        return emptyMap()
    }

    /** Her değerin uçları, seçeneklerin hepsi ve iki canlandırma anı. */
    private fun cases(m: ParamModel): List<Map<String, String>> {
        val out = arrayListOf(emptyMap<String, String>())
        for (d in m.defs) { val r = reveal(m, d); if (d.kind == ParamKind.TEXT) d.choices.forEach { out += r + (d.key to it) } else for (x in listOf(d.min, d.min + (d.max - d.min) * 0.37, d.max)) out += r + (d.key to "$x") }
        val opts = m.defs.filter { it.choices.isNotEmpty() }
        for (c in out.toList().filter { it.keys.all { k -> opts.any { o -> o.key == k } } }) m.motionPeriod(m.values(c))?.let { p -> for (q in listOf(0.13, 0.62)) out += c + (ParamValues.TIME to "${p * q}") }
        return out
    }

    @Test
    fun idsAreUniqueAndListed() {
        val all = ScienceLibrary.categories.flatMap { it.shapes }.map { it.id }
        assertEquals(all.size, all.toSet().size)
        for (m in SCI_MODELS) assertTrue(m.id, m.id in all)
        val used = SCI_MODELS.flatMap { it.defs }.flatMap { it.choices }.toSet()
        for (c in used) assertTrue("seçenek adı yok: $c", c in SciChoices.names)
        assertEquals("kullanılmayan seçenek", emptySet<String>(), SciChoices.names.keys - used)
        val codes = SCI_MODELS.flatMap { m -> cases(m).flatMap { c -> m.notes(m.values(c)) } }.toSet() - setOf("NO_SLIDE", "TOTAL_REFLECTION", "NET_SYNTAX")
        for (c in codes) assertTrue("uyarı metni yok: $c", c in SciChoices.notes)
        for (m in SCI_MODELS) assertEquals(m.id, m.defs.size, m.defs.map { it.key }.toSet().size)
    }

    @Test
    fun drawingsAreFiniteAndInsideTheBox() {
        val bad = ArrayList<String>()
        for (m in SCI_MODELS) for (c in cases(m)) {
            for (p in m.paths(c)) for (q in p.points) if (!q.x.isFinite() || !q.y.isFinite() || q.x !in -0.04f..1.04f || q.y !in -0.04f..1.04f) { bad += "${m.id} $c ${p.tag ?: p.label} (%.2f, %.2f)".format(Locale.ROOT, q.x, q.y); break }
            for (h in m.unitHandles(c)) if (h.x !in -0.02f..1.02f || h.y !in -0.02f..1.02f) bad += "${m.id} $c tutamak ${h.key}"
        }
        assertEquals(bad.size.toString() + "\n" + bad.take(60).joinToString("\n"), 0, bad.size)
    }

    @Test
    fun everyWordIsTranslated() {
        val dir = File("../../app/src/main/resources/i18n")
        val word = Regex("[a-zçğıöşüâ]{3,}")
        val titles = SCI_MODELS.flatMap { m -> m.defs.map { it.title } + m.derived.map { it.title } + m.title } + SciChoices.names.values + SciChoices.notes.values
        val drawn = SCI_MODELS.flatMap { m -> cases(m).flatMap { c -> m.paths(c).mapNotNull { it.label } } }.filter { word.containsMatchIn(it) && !it.endsWith("\u200B") && it !in NOT_WORDS && it.none { c -> c == '=' || c.isDigit() } }
        val need = (titles + drawn).toSortedSet()
        System.getProperty("previewDir")?.let { File(it).mkdirs(); File(it, "ceviri.txt").writeText(need.filter { t -> t !in File(dir, "en.tsv").readLines().map { l -> l.substringBefore('\t') }.toSet() }.joinToString("\n")) }
        val missing = listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh").flatMap { l -> val keys = File(dir, "$l.tsv").readLines().map { it.substringBefore('\t') }.toSet(); need.filter { it !in keys }.map { "$l: $it" } }
        assertEquals(missing.take(40).joinToString("\n"), 0, missing.size)
    }

    /** Formül yazılıp türetilmiş değer değiştirilebilir: her türetilmiş değerin tersi çözülür ya da aralık hatası verir. */
    @Test
    fun derivedValuesAreFinite() {
        for (m in SCI_MODELS) for ((k, x) in m.derivedValues(null)) assertTrue("${m.id} $k = $x", x.isFinite())
    }

    @Test
    fun preview() {
        val dir = Preview.dir ?: return
        SCI_MODELS.chunked(20).forEachIndexed { page, list ->
            val img = BufferedImage(2000, 1560, BufferedImage.TYPE_INT_RGB); val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, 2000, 1560)
            list.forEachIndexed { i, m ->
                val k = minOf(380f / m.w, 330f / m.h); val x = 10f + (i % 5) * 398; val y = 40f + (i / 5) * 380
                Preview.draw(g, m.paths(null), x, y, m.w * k, m.h * k); g.color = java.awt.Color(0x1565C0); g.font = java.awt.Font("SansSerif", 1, 16); g.drawString(m.id.removePrefix("sci."), x, y - 12); g.color = java.awt.Color.LIGHT_GRAY; g.drawRect(x.toInt(), y.toInt(), (m.w * k).toInt(), (m.h * k).toInt())
            }
            g.dispose(); ImageIO.write(img, "png", File(dir, "sci-$page.png"))
        }
        // varsayılan dışındaki seçenekler
        SCI_MODELS.flatMap { m -> m.defs.flatMap { d -> d.choices.filter { it != d.defaultText && !it.startsWith("lang_") && it != d.key }.map { c -> Triple(m, d.key, c) } } }.chunked(48).forEachIndexed { page, list ->
            val img = BufferedImage(2000, 1500, BufferedImage.TYPE_INT_RGB); val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, 2000, 1500)
            list.forEachIndexed { i, (m, key, c) ->
                val k = minOf(235f / m.w, 215f / m.h); val x = 8f + (i % 8) * 249; val y = 28f + (i / 8) * 247
                Preview.draw(g, m.paths(reveal(m, m.def(key)!!) + (key to c)), x, y, m.w * k, m.h * k, 1.5f); g.color = java.awt.Color(0x1565C0); g.font = java.awt.Font("SansSerif", 1, 12); g.drawString("${m.id.substringAfterLast('.')} $c", x, y - 8)
            }
            g.dispose(); ImageIO.write(img, "png", File(dir, "opt-$page.png"))
        }
        // döküm: çok noktalı yollarda her dördüncü nokta
        File(dir, "sci-android.txt").bufferedWriter().use { o -> for (m in SCI_MODELS) for ((i, c) in cases(m).withIndex()) {
            val v = m.values(c); o.append("${m.id}|$i|${m.steps(v)}|${m.notes(v)}|${m.derivedValues(c).values.map { ParamModel.num(it, 3) }}\n")
            for (p in m.paths(c)) o.append("${m.id}|$i|${p.tag ?: ""}|${p.label ?: ""}|${p.fill ?: ""}|" + p.points.filterIndexed { j, _ -> p.points.size < 25 || j % 4 == 0 }.joinToString(" ") { String.format(Locale.ROOT, "%.3f,%.3f", it.x, it.y) } + "\n")
        } }
    }

    private companion object { val NOT_WORDS = setOf("mg", "sin", "cos") }
}
