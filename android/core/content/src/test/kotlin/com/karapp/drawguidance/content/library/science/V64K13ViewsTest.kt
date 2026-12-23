package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.library.science.chem.KnownMolecules
import com.karapp.drawguidance.content.library.science.chem.MoleculeInfo
import com.karapp.drawguidance.content.library.science.chem.MoleculeNames
import com.karapp.drawguidance.content.vector.VPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v64 K13 (fen planı Madde 3): Lewis, kama-kesikli, dolu küre, tel kafes görünümleri ve bilgi katmanları. iOS eşi `V64K13ViewsTests`. */
class V64K13ViewsTest {
    @After fun reset() { MoleculeNames.language = "tr" }

    private val m = Molecules.any2d
    private fun paths(f: String, view: String, vararg on: String): List<VPath> = m.paths(mapOf("formula" to f, "view" to view) + on.associateWith { it })
    private fun List<VPath>.tagged(p: String) = filter { it.tag?.startsWith(p) == true }
    private fun keys(f: String) = MoleculeInfo.groups(Chem.read(f).mol).map { it.key }

    @Test
    fun lewisShowsEveryLonePair() {
        // iki nokta = bir çift: su 2, amonyak 1, CO2 4, HCl 3, metan 0
        for ((f, n) in listOf("H2O" to 2, "NH3" to 1, "CO2" to 4, "HCl" to 3, "CH4" to 0, "N2" to 2)) assertEquals(f, 2 * n, paths(f, MolView.LEWIS).tagged("lone:").size)
    }

    @Test
    fun wedgeShowsDepthAndPlanarStaysFlat() {
        val ch4 = paths("CH4", MolView.WEDGE)
        assertTrue(ch4.tagged("wedge").isNotEmpty()); assertTrue(ch4.tagged("dash").isNotEmpty())
        for (f in listOf("H2O", "C6H6", "CO2")) { assertTrue(f, paths(f, MolView.WEDGE).tagged("wedge").isEmpty()); assertTrue(f, paths(f, MolView.WEDGE).tagged("dash").isEmpty()) }
    }

    @Test
    fun spaceFillingAndWire() {
        assertTrue(paths("CH4", MolView.CPK).tagged("bond").isEmpty())
        assertEquals("4 bağ × 2 yarı", 8, paths("CH4", MolView.WIRE).tagged("wire").size)
        assertEquals("2 çift bağ × 2 çizgi × 2 yarı", 8, paths("CO2", MolView.WIRE).tagged("wire").size)
    }

    @Test
    fun functionalGroups() {
        for ((f, g) in listOf(
            "etanol" to listOf("hydroxyl"), "asetik asit" to listOf("carboxyl"), "etil asetat" to listOf("ester"), "aseton" to listOf("ketone"),
            "asetaldehit" to listOf("aldehyde"), "dietil eter" to listOf("ether"), "metilamin" to listOf("amine"), "asetamit" to listOf("amide"),
            "asetonitril" to listOf("nitrile"), "nitrobenzen" to listOf("aromatic", "nitro"), "kloroform" to listOf("halide", "halide", "halide"),
            "eten" to listOf("alkene"), "etin" to listOf("alkyne"), "fenol" to listOf("aromatic", "hydroxyl"), "naftalin" to listOf("aromatic", "aromatic"),
            "aspirin" to listOf("aromatic", "ester", "carboxyl"), "sistein" to listOf("carboxyl", "thiol", "amine"), "CO2" to emptyList(), "su" to emptyList(), "siklohekzan" to emptyList(),
        )) assertEquals(f, g.sorted(), keys(f).sorted())
    }

    @Test
    fun geometryAnglesMatchTextbooks() {
        for ((f, key, ang) in listOf(
            Triple("H2O", "bent", 104.5), Triple("NH3", "pyramid", 107.0), Triple("CH4", "tetrahedral", 109.5), Triple("CO2", "linear", 180.0),
            Triple("BF3", "trigonal", 120.0), Triple("PCl5", "bipyramid", 90.0),
        )) {
            val x = Chem.read(f).mol.explicitH()
            val g = MoleculeInfo.geometries(x, Embed3D.embed(x)).single()
            assertEquals(f, key, g.key); assertEquals(f, ang, g.angle, 0.6)
        }
    }

    @Test
    fun polarityAndComposition() {
        val w = Chem.read("H2O").mol.explicitH()
        assertEquals(listOf(-1, 1, 1), w.atoms.indices.map { MoleculeInfo.partial(w, it) })
        assertTrue(Chem.read("CH4").mol.let { c -> c.atoms.indices.all { MoleculeInfo.partial(c, it) == 0 } })
        val c = MoleculeInfo.composition(Chem.read("C2H6O").mol)
        assertEquals(listOf("C", "H", "O"), c.map { it.first })
        assertEquals(52.14, c[0].second, 0.05); assertEquals(100.0, c.sumOf { it.second }, 1e-9)
    }

    @Test
    fun layersToggleAndKeepDefaultDrawingUnchanged() {
        val plain = paths("C2H6O", MolView.STRUCTURAL)
        assertTrue(plain.none { t -> listOf("info:", "num:", "delta:", "group:", "lone:").any { t.tag?.startsWith(it) == true } })
        val all = paths("C2H6O", MolView.STRUCTURAL, *MolView.layers.toTypedArray())
        assertEquals("yalnız ağır atomlar", listOf("1", "2", "3"), all.tagged("num:").map { it.label })
        assertTrue(all.tagged("delta:").any { it.label == "δ⁻" })
        val info = all.tagged("info:").mapNotNull { it.label }
        assertTrue("$info", "● hidroksil" in info && "C %52,1" in info && info.any { it.startsWith("O: kırık doğru") })
        MoleculeNames.language = "en"
        assertTrue(paths("C2H6O", MolView.STRUCTURAL, "groups").tagged("info:").any { it.label == "● hydroxyl" })
    }

    /** Her bilinen molekül her görünümde ve bütün katmanlarla çizilir; çizim kutunun içinde kalır. */
    @Test
    fun everyMoleculeDrawsInsideTheBox() {
        for (k in KnownMolecules.all) for (view in MolView.all) for (on in listOf(emptyList(), MolView.layers)) {
            val ps = paths(k.name, view, *on.toTypedArray())
            assertTrue("${k.name} $view", ps.size > 3)
            for (p in ps) for (q in p.points) assertTrue("${k.name} $view ${p.tag} ${q.x},${q.y}", q.x.isFinite() && q.y.isFinite() && q.x in -0.06f..1.06f && q.y in -0.06f..1.06f)
        }
    }

    @Test
    fun namesCoverNineLanguagesAndMatchIos() {
        for (l in listOf("tr", "en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) for (k in listOf("carboxyl", "alkyne", "linear", "squareplanar")) assertTrue(MoleculeInfo.name(k, l).isNotBlank())
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "ios/DrawGuidance").isDirectory }
        fun rows(p: String) = File(root, p).readText().substringAfter("TABLE = \"\"\"").substringBefore("\"\"\"").trim()
        assertEquals(rows("android/core/content/src/main/kotlin/com/karapp/drawguidance/content/library/science/chem/MoleculeInfo.kt"), rows("ios/DrawGuidance/Core/Content/Science/Chem/MoleculeInfo.swift"))
    }

    /** -PpreviewDir ile önizleme sayfası (v64-molekul-gorunumleri.png). */
    @Test
    fun preview() {
        if (com.karapp.drawguidance.content.Preview.dir == null) return
        val rows = listOf("H2O", "CH4", "NH3", "C2H6O", "asetik asit", "fenol", "alanin", "PCl5")
        val cw = 420; val ch = 300; val cols = MolView.all + "+"
        val img = java.awt.image.BufferedImage(cw * cols.size, ch * rows.size, java.awt.image.BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, img.width, img.height)
        rows.forEachIndexed { r, f -> cols.forEachIndexed { c, v ->
            val on = if (v == "+") MolView.layers else emptyList()
            com.karapp.drawguidance.content.Preview.draw(g, paths(f, if (v == "+") MolView.STRUCTURAL else v, *on.toTypedArray()), c * cw + 5f, r * ch + 5f, cw - 10f, ch - 10f)
        } }
        com.karapp.drawguidance.content.Preview.write(img, "v64-molekul-gorunumleri")
    }

    /** Android–iOS karşılaştırması için bütün çizimlerin dökümü (-PpreviewDir ile). */
    @Test
    fun dumpForParity() {
        val dir = com.karapp.drawguidance.content.Preview.dir ?: return
        File(dir, "views-android.txt").bufferedWriter().use { o ->
            val names = KnownMolecules.all.map { it.name } + listOf("N[C@@H](C)C(=O)O", "C/C=C\\C", "OC[C@H]1O[C@@H](O)[C@H](O)[C@@H](O)[C@@H]1O", "O=C[C@H](O)[C@@H](O)[C@@H](O)[C@H](O)CO", "CC[C@](C)(O)C=C")
            for (k in names) for (v in MolView.all) for (on in listOf(emptyList(), MolView.layers)) for (p in paths(k, v, *on.toTypedArray()))
                o.write("$k|$v|${on.size}|${p.tag ?: ""}|${p.label ?: ""}|" + p.points.joinToString(" ") { "%.3f,%.3f".format(java.util.Locale.ROOT, it.x, it.y) } + "\n")
        }
    }
}
