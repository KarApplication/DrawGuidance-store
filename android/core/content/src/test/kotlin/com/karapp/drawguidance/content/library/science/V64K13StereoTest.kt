package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.ChemResult
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.library.science.chem.KnownMolecules
import com.karapp.drawguidance.content.library.science.chem.Layout2D
import com.karapp.drawguidance.content.library.science.chem.Molecule
import com.karapp.drawguidance.content.library.science.chem.MoleculeNames
import com.karapp.drawguidance.content.library.science.chem.Stereo
import com.karapp.drawguidance.content.vector.VPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v64 K13 (fen planı Madde 3): R/S, E/Z, Newman, Fischer, Haworth. iOS eşi `V64K13StereoTests`. */
class V64K13StereoTest {
    @After fun reset() { MoleculeNames.language = "tr" }

    private val m = Molecules.any2d
    private fun mol(s: String): Molecule = Chem.readSmiles(s)!!.mol
    private fun paths(f: String, vararg p: Pair<String, String>): List<VPath> = m.paths(mapOf("formula" to f) + p)
    private fun List<VPath>.text(tag: String) = filter { it.tag?.startsWith(tag) == true }.map { it.label }

    private fun names(x: Molecule): String =
        (x.atoms.indices.mapNotNull { i -> Stereo.rs(x, i)?.let { "$i$it" } } + x.geo.mapNotNull { g -> Stereo.ez(x, g)?.let { "${g.a}$it" } }).joinToString(",")

    /** Beklenen adlar RDKit 2026.09 (rdCIPLabeler) ile üretildi. */
    @Test
    fun cipNamesMatchRdkit() {
        for (row in RDKIT.trim().lines()) { val (s, want) = row.trim().split(' '); assertEquals(s, want, names(mol(s))) }
    }

    /** 3B konumlar ve 2B yerleşim yazılan yapılandırmayla uyumludur. */
    @Test
    fun coordinatesFollowTheConfiguration() {
        for (row in RDKIT.trim().lines()) {
            val s = row.trim().substringBefore(' ')
            val x = mol(s).explicitH(); val p = Embed3D.embed(x)
            for ((c, l) in x.chiral) assertTrue("$s merkez $c", Stereo.sign(l.map { val d = p[it] - p[c]; doubleArrayOf(d.x, d.y, d.z) }) > 0)
            for (g in x.geo) {
                val ax = (p[g.b] - p[g.a]).norm(); val u = p[g.x] - p[g.a]; val v = p[g.y] - p[g.b]
                assertEquals("$s 3B", g.cis, ((u - ax * (u dot ax)) dot (v - ax * (v dot ax))) > 0)
            }
            for (y in listOf(mol(s), x)) { val q = Layout2D.layout(y, crossH = y === x)
                for (g in y.geo) {
                    fun side(i: Int) = (q[g.b].x - q[g.a].x) * (q[i].y - q[g.a].y) - (q[g.b].y - q[g.a].y) * (q[i].x - q[g.a].x)
                    assertEquals("$s 2B", g.cis, side(g.x) * side(g.y) > 0)
                }
            }
        }
    }

    @Test
    fun mirrorImagesGetOppositeWedges() {
        fun kinds(s: String) = paths(s, "view" to MolView.SKELETAL).mapNotNull { it.tag }.filter { it == "wedge" || it == "dash" }.toSet()
        for ((a, b) in listOf("N[C@@H](C)C(=O)O" to "N[C@H](C)C(=O)O", "C[C@H](O)CC" to "C[C@@H](O)CC")) { assertEquals(1, kinds(a).size); assertEquals(setOf("wedge", "dash"), kinds(a) + kinds(b)) }
        assertTrue(kinds("NC(C)C(=O)O").isEmpty())
        assertFalse(ChemResult.Warning.STEREO_IGNORED in Chem.read("N[C@@H](C)C(=O)O").warnings)
        assertTrue(ChemResult.Warning.STEREO_IGNORED in Chem.read("C/CC").warnings)
    }

    @Test
    fun stereoLayerLabelsCentres() {
        assertEquals(listOf("(S)"), paths("N[C@@H](C)C(=O)O", "stereo" to "stereo").text("stereo:"))
        assertEquals(listOf("(E)"), paths("C/C=C/C", "stereo" to "stereo").text("stereo:"))
        assertEquals("belirtilmemiş merkez", listOf("*"), paths("alanin", "stereo" to "stereo").text("stereo:"))
        assertTrue(paths("etanol", "stereo" to "stereo").text("stereo:").isEmpty())
    }

    private fun fischer(f: String) = MolProject.fischer(Chem.read(f).mol)

    @Test
    fun fischerMatchesTextbooks() {
        fun side(f: String) = fischer(f)!!.rows.joinToString("") { if (it.doubled) "=" else if (it.right == "OH" || it.right == "NH₂") "R" else if (it.left == "HO" || it.left == "H₂N") "L" else "-" }
        assertEquals("D-glikoz", "RLRR", side("glikoz")); assertEquals("CHO", fischer("glikoz")!!.topText); assertEquals("CH₂OH", fischer("glikoz")!!.bottomText)
        assertEquals("D-fruktoz", "=LRR", side("fruktoz")); assertEquals("D-riboz", "RRR", side("riboz")); assertEquals("D-deoksiriboz", "-RR", side("deoksiriboz"))
        for (a in listOf("alanin", "serin", "lizin", "sistein", "fenilalanin", "triptofan")) { assertEquals("L-$a", "L", side(a).trimEnd('-')); assertEquals("COOH", fischer(a)!!.topText) }
        assertEquals("L-treonin", "LR", side("treonin"))
        // D-galaktoz (kullanıcının yazdığı yapılandırma) ve L-gliseraldehit
        assertEquals("RLLR", side("O=C[C@H](O)[C@@H](O)[C@@H](O)[C@H](O)CO"))
        assertEquals("L", side("OC[C@H](O)C=O"))
        assertTrue("belirtilmemiş merkez işaretli", fischer("laktik asit")!!.rows.single().free)
        for (f in listOf("benzen", "etan", "su", "asetik asit", "sakaroz")) assertEquals(f, null, fischer(f))
    }

    @Test
    fun newmanConformations() {
        val b = MolProject.newman(Chem.read("bütan").mol)!!
        assertEquals("CH₃", b.front[0]); assertEquals("CH₃", b.back[0]); assertTrue(b.named)
        for ((d, k) in listOf(0.0 to "eclipsed", 60.0 to "gauche", 120.0 to "eclipsed", 180.0 to "anti", 300.0 to "gauche", 360.0 to "eclipsed", 45.0 to "")) assertEquals("$d", k, MolProject.conformation(d, true))
        assertEquals("staggered", MolProject.conformation(60.0, MolProject.newman(Chem.read("etan").mol)!!.named))
        assertEquals(null, MolProject.newman(Chem.read("eten").mol)); assertEquals(null, MolProject.newman(Chem.read("siklohekzan").mol))
        // aynalı bileşikte sübstitüentlerin dönüş yönü tersine döner
        fun ring(s: String) = MolProject.newman(mol(s))!!.let { it.front + it.back }.map { it.replace("H₂N", "NH₂").replace("HO", "OH") }
        val a = ring("C[C@H](O)[C@H](F)Cl"); val c = ring("C[C@@H](O)[C@@H](F)Cl")
        assertEquals(listOf(a[0], a[2], a[1], a[3], a[5], a[4]), c)
    }

    @Test
    fun haworthAnomersAndChoices() {
        val beta = paths("glikoz", "view" to MolView.HAWORTH); val alpha = paths("glikoz", "view" to MolView.HAWORTH, "anomer" to "alpha")
        assertEquals(listOf("OH", "H", "OH", "H", "CH₂OH"), beta.text("up:")); assertEquals(listOf("H", "OH", "H", "HO", "H"), beta.text("down:"))
        assertEquals("H", alpha.text("up:")[0]); assertEquals("OH", alpha.text("down:")[0])
        assertTrue(beta.text("info:").any { it == "β-D-glikoz" })
        assertTrue(paths("glikoz", "view" to MolView.FISCHER).text("info:").any { it == "D-glikoz, açık zincir" })
        val d = m.defs.first { it.key == "view" }
        fun ch(f: String) = m.choicesFor(d, m.values(mapOf("formula" to f))).filter { it in MolView.projections }
        assertEquals(listOf("fischer", "haworth"), ch("glikoz").filter { it != "newman" })
        assertEquals(listOf("newman"), ch("etan")); assertEquals(emptyList<String>(), ch("su"))
        // uygun olmayan molekülde açık formül çizilir ve not düşülür
        val raw = mapOf("formula" to "su", "view" to MolView.HAWORTH)
        assertTrue("VIEW_NOT_APPLICABLE" in m.notes(m.values(raw))); assertTrue(m.paths(raw).any { it.tag == "bond" })
        // dönme açısı yalnız Newman'da görünür ve canlandırılabilir
        assertTrue(m.sweepable(m.values(mapOf("formula" to "etan"))).isEmpty())
        assertEquals(listOf("dihedral"), m.sweepable(m.values(mapOf("formula" to "etan", "view" to MolView.NEWMAN))).map { it.key })
    }

    @Test
    fun preview() {
        if (com.karapp.drawguidance.content.Preview.dir == null) return
        val items = listOf("glikoz" to "fischer", "glikoz" to "haworth", "fruktoz" to "fischer", "fruktoz" to "haworth", "riboz" to "haworth", "alanin" to "fischer", "laktik asit" to "fischer",
            "etan" to "newman", "bütan" to "newman", "etilen glikol" to "newman", "N[C@@H](C)C(=O)O" to "skeletal", "N[C@@H](C)C(=O)O" to "wedge", "N[C@@H](C)C(=O)O" to "structural",
            "C/C=C/C" to "skeletal", "C/C=C\\C" to "structural", "OC[C@H]1O[C@@H](O)[C@H](O)[C@@H](O)[C@@H]1O" to "skeletal", "treonin" to "fischer", "C/C=C\\C" to "3d")
        val cw = 460; val ch = 330; val cols = 6
        val img = java.awt.image.BufferedImage(cw * cols, ch * ((items.size + cols - 1) / cols), java.awt.image.BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, img.width, img.height)
        items.forEachIndexed { i, (f, v) ->
            val extra = when { f == "bütan" -> arrayOf("dihedral" to "60"); f == "etilen glikol" -> arrayOf("dihedral" to "0"); v in MolView.projections -> emptyArray(); else -> arrayOf("stereo" to "stereo") }
            com.karapp.drawguidance.content.Preview.draw(g, paths(f, "view" to v, *extra), (i % cols) * cw + 5f, (i / cols) * ch + 5f, cw - 10f, ch - 10f)
        }
        com.karapp.drawguidance.content.Preview.write(img, "v64-izdusumler")
    }

    private companion object {
        const val RDKIT = """
N[C@@H](C)C(=O)O 1S
C[C@H](N)C(=O)O 1S
N[C@@H](CS)C(=O)O 1R
CC[C@H](C)[C@H](N)C(=O)O 2S,4S
C[C@@H](O)[C@H](N)C(=O)O 1R,3S
O=C[C@H](O)[C@@H](O)[C@H](O)[C@H](O)CO 2R,4S,6R,8R
OCC(=O)[C@@H](O)[C@H](O)[C@H](O)CO 4S,6R,8R
O=C[C@H](O)[C@H](O)[C@H](O)CO 2R,4R,6R
O=CC[C@H](O)[C@H](O)CO 3S,5R
C[C@H](O)C(=O)O 1S
C[C@@H](O)C(=O)O 1R
OC[C@H](O)C=O 2S
C[C@](F)(Cl)Br 1S
[C@](F)(Cl)(Br)I 0S
F[C@@](Cl)(Br)C 1S
CC1=CC[C@H](CC1)C(=C)C 4S
CC1=CC[C@@H](CC1)C(=C)C 4R
C[C@@H]1CCCCC1=O 1R
C[C@H]1CCC(=O)C=C1 1S
O[C@H]1CCCC[C@@H]1O 1S,6S
O[C@@H]1CCCC[C@@H]1O 1R,6S
C[C@H]1CN1 1S
OC[C@H]1O[C@@H](O)[C@H](O)[C@@H](O)[C@@H]1O 2R,4R,6R,8S,10S
N[C@@H](CC1=CC=CC=C1)C(=O)O 1S
CC[C@@H](C)O 2R
CC[C@](C)(O)C=C 2S
C[C@H](CC)CCC 1R
OC(=O)[C@H](O)[C@@H](O)C(=O)O 3R,5R
CC(C)[C@H](N)C(=O)O 3S
CN1CCC[C@H]1C1=CN=CC=C1 5S
C[C@@H](C1=CC=C(CC(C)C)C=C1)C(=O)O 1S
C#C[C@H](C)C=C 2R
C[C@H](C#N)C=O 1R
C/C=C/C 1E
C/C=C\C 1Z
F/C(Cl)=C(Br)/I 1Z
F/C(Cl)=C(Br)\I 1E
C/C=C(C)/CC 1E
C/C(=C/C)CC 1Z
OC(=O)/C=C/C(=O)O 3E
OC(=O)/C=C\C(=O)O 3Z
CCCCCCCC/C=C\CCCCCCCC(=O)O 8Z
C/C(Cl)=C(/C)CO 1E
F\C=C\F 1E
C(\F)=C/F 0E
C/C=C/C=C\C 1E,3Z
O=C/C=C/C1=CC=CC=C1 2E
"""
    }
}
