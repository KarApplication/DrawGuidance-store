package com.karapp.drawguidance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v58 mod adları: gelişmiş çizimdeki resim modu "Vektörel Çizim", basit çizimdeki resim modu "Çizim" (9 dilde; ana
 * sayfa, tuval formu, geri bildirim formu aynı adı kullanır). iOS metinleri aynı kaynaktan üretilir (Android.strings).
 */
class V58ModeNamesTest {
    private val res = File("src/main/res")

    private fun value(dir: String, key: String): String {
        val re = Regex("<string name=\"$key\">([^<]*)</string>")
        return File(res, dir).listFiles { f -> f.extension == "xml" }!!.firstNotNullOf { f -> re.find(f.readText())?.groupValues?.get(1) }
    }

    @Test
    fun advancedArtIsVectorDrawingAndSimpleArtIsDrawing() {
        val art = mapOf(
            "values" to "Vektörel Çizim", "values-en" to "Vector Drawing", "values-ar" to "رسم متجهي", "values-hi" to "वेक्टर ड्रॉइंग",
            "values-ja" to "ベクター描画", "values-kk" to "Векторлық сурет салу", "values-ko" to "벡터 드로잉", "values-ru" to "Векторное рисование",
            "values-zh" to "矢量绘图",
        )
        // v64 K15: basit çizimin resim modu her yerde "Sanatsal Çizim"
        val simple = mapOf(
            "values" to "Sanatsal Çizim", "values-en" to "Artistic Drawing", "values-ar" to "الرسم الفني", "values-hi" to "कलात्मक ड्रॉइंग",
            "values-ja" to "アート描画", "values-kk" to "Көркем сурет салу", "values-ko" to "예술 그리기", "values-ru" to "Художественное рисование",
            "values-zh" to "艺术绘图",
        )
        for ((dir, name) in art) for (k in listOf("canvas_kind_art", "home_kind_art", "home_new_art", "v40_fb_mode_art")) assertEquals("$dir $k", name, value(dir, k))
        for ((dir, name) in simple) for (k in listOf("canvas_kind_simple_art", "home_kind_simple_art", "v40_fb_mode_simple_art")) assertEquals("$dir $k", name, value(dir, k))
        assertEquals("Sanatsal çizim", value("values", "home_new_simple"))
        assertEquals("Artistic drawing", value("values-en", "drawing_group_simple"))
        // İki mod her dilde ayrı adla görünür
        for (dir in art.keys) assertTrue(dir, value(dir, "canvas_kind_art") != value(dir, "canvas_kind_simple_art"))
    }

    @Test
    fun iosStringsAreRegenerated() {
        val ios = File("../../ios/DrawGuidance/Resources")
        val dirs = mapOf("tr" to "Vektörel Çizim", "en" to "Vector Drawing", "zh-Hans" to "矢量绘图", "kk" to "Векторлық сурет салу")
        for ((lang, name) in dirs) {
            val text = File(ios, "$lang.lproj/Android.strings").readText()
            assertTrue(lang, text.contains("\"canvas_kind_art\" = \"$name\";"))
        }
    }
}
