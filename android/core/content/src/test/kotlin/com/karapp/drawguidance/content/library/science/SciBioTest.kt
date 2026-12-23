package com.karapp.drawguidance.content.library.science

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K13 biyoloji şekilleri (B1–B8): hesaplar, hata iletileri ve etiketler. iOS eşi `SciBioTests`. */
class SciBioTest {
    private fun ParamModel.of(vararg p: Pair<String, Any>) = values(p.associate { it.first to it.second.toString() })
    private fun ParamModel.lab(vararg p: Pair<String, Any>) = label(of(*p))
    private fun ParamModel.note(vararg p: Pair<String, Any>) = notes(of(*p))
    private fun ParamModel.texts(vararg p: Pair<String, Any>) = paths(p.associate { it.first to it.second.toString() }).mapNotNull { it.label }

    @Test
    fun punnett() {
        val t = PunnettModel.texts(); assertTrue("$t", "AA : Aa : aa" in t && "1 : 2 : 1" in t && "3 : 1" in t)
        assertTrue("dihibrit 9:3:3:1", "9 : 3 : 3 : 1" in PunnettModel.texts("mother" to "AaBb", "father" to "AaBb"))
        assertTrue("geri çaprazlama", "1 : 1" in PunnettModel.texts("mother" to "Aa", "father" to "aa"))
        val x = PunnettModel.texts("kind" to "inh_sex", "mother" to "XAXa", "father" to "XAY"); assertTrue("$x", listOf("XAXA", "XAXa", "XAY", "XaY").all { it in x })
        assertEquals(listOf("GENO_SYNTAX"), PunnettModel.note("mother" to "Aab")); assertEquals(listOf("GENO_SYNTAX"), PunnettModel.note("mother" to "Ab")); assertEquals(listOf("GENO_MISMATCH"), PunnettModel.note("mother" to "Aa", "father" to "Bb"))
        assertEquals(listOf("GENO_SEX"), PunnettModel.note("kind" to "inh_sex", "father" to "AaBb")); assertEquals(emptyList<String>(), PunnettModel.note())
    }

    @Test
    fun pedigree() {
        assertEquals("P = 25 %", PedigreeModel.lab()[0]); assertEquals("P = 75 %", PedigreeModel.lab("kind" to "ped_dom")[0]); assertEquals("P(♂) = 50 %;  P(♀) = 0 %", PedigreeModel.lab("kind" to "ped_xrec")[0])
        assertEquals("X'e bağlıda sağlıklı babanın kızı hasta olamaz", listOf("PED_IMPOSSIBLE"), PedigreeModel.note("kind" to "ped_xrec")); assertEquals(emptyList<String>(), PedigreeModel.note())
        assertEquals("aa × aa: sağlıklı çocuk olamaz", listOf("PED_IMPOSSIBLE"), PedigreeModel.note("mother" to "gen_rr", "father" to "gen_rr")); assertEquals(listOf("PED_SYNTAX"), PedigreeModel.note("kids" to "Ali+"))
    }

    @Test
    fun proteinSynthesis() {
        assertEquals(listOf("Met", "Phe", "Gly", "■"), protein("AUGUUUGGCUAA".map { it.toString() }))
        // standart genetik şifre: 61 anlamlı, 3 bitir kodonu
        val b = listOf("U", "C", "A", "G"); val all = b.flatMap { i -> b.flatMap { j -> b.map { k -> i + j + k to aminoOf(i, j, k) } } }.toMap()
        assertEquals(setOf("UAA", "UAG", "UGA"), all.filterValues { it == "■" }.keys); assertEquals(20, all.values.toSet().size - 1); assertEquals(6, all.values.count { it == "Leu" }); assertEquals("Trp", all["UGG"]); assertEquals("Ile", all["AUA"]); assertEquals("Ser", all["AGC"]); assertEquals("Arg", all["CGA"])
        assertEquals(emptyList<String>(), ProteinModel.note()); assertEquals(listOf("DNA_LETTER"), ProteinModel.note("dna" to "TACXAA")); assertEquals(listOf("NOT_TRIPLE", "NO_STOP"), ProteinModel.note("dna" to "TACAAACC")); assertEquals(listOf("NO_START"), ProteinModel.note("dna" to "CCCAAA"))
        assertTrue("anlamlı zincir", "Met" in ProteinModel.texts("dna" to "ATGTTTTAA", "strand" to "str_coding")); assertEquals(listOf("CODON_SYNTAX"), CodonTableModel.note("codon" to "AU"))
    }

    @Test
    fun mutations() {
        assertTrue(MutationModel.lab()[0].startsWith("Yanlış anlamlı")); assertTrue(MutationModel.lab("base" to "nb_c")[0].startsWith("Sessiz")); assertTrue(MutationModel.lab("kind" to "mut_del")[0].startsWith("Çerçeve"))
        assertTrue("TTT→TAT değil, AAA→TAA", MutationModel.lab("pos" to 10, "base" to "nb_t")[0].startsWith("Anlamsız")); assertTrue(MutationModel.lab("pos" to 2, "base" to "nb_c")[0].startsWith("Başlangıç")); assertEquals(listOf("POS_RANGE"), MutationModel.note("pos" to 30))
    }

    @Test
    fun ecology() {
        val w = parseWeb("çim > çekirge > kurbağa; çim > tavşan; ayı"); assertEquals(listOf(0, 1, 2, 1, 0), w.level); assertFalse(w.cycle); assertTrue(parseWeb("a > b > c > a").cycle)
        assertEquals(listOf("FOOD_ALONE"), FoodWebModel.note("web" to "çim > tavşan; ayı")); assertEquals(listOf("FOOD_CYCLE"), FoodWebModel.note("web" to "a > b > a"))
        val t = EcoPyramidModel.texts(); assertTrue("$t", listOf("10000 kJ", "1000 kJ", "100 kJ", "10 kJ").all { it in t }); assertEquals(listOf("NOT_TEN_PERCENT"), EcoPyramidModel.note("k" to 40))
        assertEquals("N* = c/d = 30,8;  P* = a/b = 20", PredatorPreyModel.lab()[1]); assertTrue(PhotoRateModel.lab()[1].endsWith("karbondioksit")); assertTrue(PhotoRateModel.lab("L" to 5)[1].endsWith("ışık")); assertTrue(PhotoRateModel.lab("T" to 5)[1].endsWith("sıcaklık"))
        assertTrue(PhotoRespModel.lab("L" to 0)[1].startsWith("Solunum daha hızlı")); assertTrue("10 bakteri/20 dk: 3 kez ikiye katlanma", BacterialGrowthModel.lab("lag" to 0, "t" to 1)[1].endsWith("N = 800"))
        assertEquals("M = Mok·Mob = 400×", MagnificationModel.lab()[0]); assertTrue(MagnificationModel.lab()[1].contains("450 µm; d = D/n = 50 µm")); assertEquals(listOf("EMPTY_MAGNIFICATION"), MagnificationModel.note("ok" to 25, "ob" to 100))
    }

    @Test
    fun humanBody() {
        assertTrue(CirculationModel.lab()[0].endsWith("5,04 L/dk")); assertEquals(listOf("BP_HIGH"), CirculationModel.note("sys" to 150)); assertEquals(listOf("BP_ORDER"), CirculationModel.note("sys" to 70)); assertEquals("Sg = 180 L; İ = 1,8 L", NephronModel.lab()[0])
        assertEquals(listOf("O2_BACK"), AlveolusModel.note("ao" to 40)); assertEquals("F = 429 N", ArmModel.lab()[1]); assertTrue(EnzymeActivityModel.lab("enz" to "enz_pepsin", "h" to 2)[0].contains("100")); assertEquals(listOf("DENATURED"), EnzymeActivityModel.note("T" to 70))
        assertTrue(OsmosisModel.lab()[1].startsWith("Plazmoliz")); assertTrue(OsmosisModel.lab("cell" to "os_animal", "co" to 0.05)[1].startsWith("Hemoliz")); assertEquals("n = 2", CellDivisionModel.lab("kind" to "div_meiosis", "m2" to "ph_four")[1])
    }

    /** B1: her organın bütün adları yazılır, seçilenler ayrı yazılır, her bölümü (iç ya da dış görünümde) vurgulanır, seçilen dil uygulanır. */
    @Test
    fun organLabelsAndHighlights() {
        for (m in SCI_ORGANS) {
            assertTrue("${m.id}: gölgeli çizim", m.paths(null).size > 60); assertTrue("${m.id}: etiketler başta kapalı", m.paths(null).none { it.tag?.startsWith("label:") == true })
            val parts = m.defs.map { it.key }.filter { it.startsWith("bp_") }; val all = m.paths(mapOf("labels" to "lab_all")).mapNotNull { it.tag }.filter { it.startsWith("label:") }.toSet(); assertEquals(m.id, parts.map { "label:$it" }.toSet(), all)
            assertEquals(setOf("label:${parts[1]}"), m.paths(mapOf("labels" to "lab_pick", parts[1] to parts[1])).mapNotNull { it.tag }.filter { it.startsWith("label:") }.toSet())
            for (p in parts) assertTrue("${m.id} $p vurgulanmıyor", m.paths(mapOf("mark" to p)).any { it.tag == "mark" })
        }
        val saved = SciLang.look
        try { SciLang.look = { l, s -> "$l:$s" }; assertTrue(HeartModel.paths(mapOf("labels" to "lab_all", "lang" to "lang_en")).any { it.label == "en:Aort\u200B" }) } finally { SciLang.look = saved }
    }
}
