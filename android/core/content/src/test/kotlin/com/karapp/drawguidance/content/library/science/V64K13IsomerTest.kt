package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.ChemError
import com.karapp.drawguidance.content.library.science.chem.Isomers
import com.karapp.drawguidance.content.library.science.chem.KnownMolecules
import com.karapp.drawguidance.content.library.science.chem.MoleculeNames
import com.karapp.drawguidance.content.library.science.chem.SmilesWriter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v64 K13 (fen planı Madde 7 kalanı): 9 dilde molekül adları ve "Başka yapı" (izomerler). iOS eşi `V64K13Tests`. */
class V64K13IsomerTest {
    @After fun reset() { MoleculeNames.language = "tr" }

    private fun list(f: String) = Isomers.of(Chem.read(f).mol)

    @Test
    fun smilesRoundTripsForEveryKnownMolecule() {
        for (k in KnownMolecules.all) {
            val s = SmilesWriter.write(k.molecule())
            assertEquals("${k.name}: $s", k.signature, Chem.readSmiles(s)?.mol?.signature())
        }
    }

    @Test
    fun alkaneIsomerCountsMatchTextbooks() {
        for ((f, n) in listOf("C3H8" to 1, "C4H10" to 2, "C5H12" to 3, "C6H14" to 5, "C7H16" to 9, "C8H18" to 18)) assertEquals(f, n, list(f).size)
        assertEquals("alkol 4 + eter 3", 7, list("C4H10O").size)
        assertEquals(2, list("C2H6O").size)
    }

    @Test
    fun everyIsomerKeepsFormulaAndValence() {
        for (f in listOf("C3H6O", "C4H8O2", "C3H7NO", "C6H6", "C2H4Cl2", "C5H10")) {
            val l = list(f)
            assertTrue(f, l.size in 2..Isomers.LIMIT)
            for (e in l) {
                assertEquals(f, Chem.read(f).mol.hill(), e.mol.hill())
                assertEquals("$f ${e.smiles}", -1, e.mol.valenceError())
                assertEquals(e.mol.signature(), Chem.readSmiles(e.smiles)?.mol?.signature())
            }
            assertEquals("tekrar yok", l.size, l.map { it.mol.signature() }.toSet().size)
        }
    }

    @Test
    fun knownStructuresComeFirst() {
        assertEquals(listOf("1-bütanol", "dietil eter"), list("C4H10O").take(2).map { it.known?.name })
        assertEquals("aseton", list("C3H6O").first().known?.name)
        assertTrue(list("NaCl").isEmpty())
    }

    @Test
    fun chosenStructureIsStoredAndClearedByNewFormula() {
        val m = Molecules.any2d
        val raw = mapOf("formula" to "C4H10O")
        val v = m.variants(raw)!!
        assertEquals(0, v.current)
        val ether = m.withText(raw, v.key, v.items[1].first)
        assertEquals(1, m.variants(ether)!!.current)
        assertTrue(m.label(m.values(ether))[1].startsWith("dietil eter"))
        assertEquals("C₄H₁₀O", m.label(m.values(ether))[0])
        val unnamed = m.withText(raw, v.key, v.items[2].first)
        assertTrue(m.label(m.values(unnamed))[1].startsWith("örnek yapı"))
        assertEquals(listOf("EXAMPLE_ISOMER"), m.notes(m.values(unnamed)))
        // kısa SMILES kapalı formülle karışmaz: "CO" metanoldür
        assertEquals("metanol", Chem.readSmiles("CO")?.known?.name)
        val next = (m.apply(ether, "C2H6O") as ParamApply.Ok).params
        assertTrue(v.key !in next)
        // tutmayan (başka formülün) yapısı yok sayılır; ad ve yarı açık formül tek yapıdır
        assertTrue(m.label(m.values(mapOf("formula" to "C2H6O", v.key to "CCC")))[1].startsWith("etanol"))
        assertNull(m.variants(mapOf("formula" to "etanol")))
        assertNull(m.variants(mapOf("formula" to "CH3CH2OH")))
    }

    @Test
    fun namesInNineLanguages() {
        val langs = listOf("ar", "hi", "ja", "kk", "ko", "ru", "zh")
        for (k in KnownMolecules.all) for (l in langs) {
            val n = MoleculeNames.name(k, l)
            assertTrue("${k.name} $l", n.isNotBlank() && n != k.en)
        }
        // her ad kendi molekülünü bulur (iki molekül aynı adı taşımaz)
        for (k in KnownMolecules.all) for (n in MoleculeNames.all(k)) assertEquals(n, k.name, KnownMolecules.byName(n)?.name)
        for ((n, tr) in listOf("水" to "su", "вода" to "su", "에탄올" to "etanol", "エタノール" to "etanol", "إيثانول" to "etanol", "एथेनॉल" to "etanol", "葡萄糖" to "glikoz", "сірке қышқылы" to "asetik asit"))
            assertEquals(n, tr, Chem.read(n).known?.name)
        MoleculeNames.language = "ru"
        val m = Molecules.any2d
        assertTrue(m.label(m.values(mapOf("formula" to "C2H6O")))[1].startsWith("этанол"))
        val e = Chem.tryRead("этанал").second!!
        assertEquals(ChemError.Code.UNKNOWN_NAME, e.code)
        assertTrue(e.hint, "этанол" in e.hint)
        MoleculeNames.language = "ja"
        assertEquals(ChemError.Code.UNKNOWN_NAME, Chem.tryRead("エタノル").second!!.code)
    }

    @Test
    fun iosTableIsIdentical() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "ios/DrawGuidance").isDirectory }
        fun rows(p: String) = File(root, p).readText().substringAfter("TABLE = \"\"\"").substringBefore("\"\"\"").trim()
        assertEquals(
            rows("android/core/content/src/main/kotlin/com/karapp/drawguidance/content/library/science/chem/MoleculeNames.kt"),
            rows("ios/DrawGuidance/Core/Content/Science/Chem/MoleculeNames.swift"),
        )
    }

    /** Hesap süresi: en geniş aramada bile kısa (telefonda arka planda). */
    @Test
    fun searchIsBounded() {
        val t = System.nanoTime()
        assertEquals(Isomers.LIMIT, list("C9H10O3").size)
        assertTrue((System.nanoTime() - t) / 1_000_000 < 8000)
        assertTrue(list("C16H32O2").size >= 1)
    }

    /** iOS testiyle aynı liste (sıra dahil). */
    @Test
    fun parityFixture() {
        val out = listOf("C4H10O", "C3H6O", "C5H10", "C3H7NO", "C6H6", "C4H8O2").joinToString("\n") { f -> f + " " + list(f).joinToString(" ") { it.smiles } }
        System.getProperty("java.io.tmpdir")?.let { File(it, "iso-android.txt").writeText(out + "\n") }
    }
}
