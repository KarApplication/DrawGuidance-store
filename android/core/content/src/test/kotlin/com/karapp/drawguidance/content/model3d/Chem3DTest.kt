package com.karapp.drawguidance.content.model3d

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.library.science.chem.KnownMolecules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos

/** v64 K13 (kimya Madde 4) formülden 3B model ve kristal örgüleri. iOS eşi `Chem3DTests`. */
class Chem3DTest {
    private fun angle(p: List<Embed3D.V>, a: Int, c: Int, b: Int) = acos(((p[a] - p[c]).norm() dot (p[b] - p[c]).norm()).coerceIn(-1.0, 1.0)) * 180 / PI
    private fun mol(s: String) = Chem.read(s).mol.explicitH()
    /** Dört atomun burulma açısı (derece, 0–180). */
    private fun torsion(p: List<Embed3D.V>, a: Int, b: Int, c: Int, d: Int): Double { val x = p[c] - p[b]; val u = ((p[a] - p[b]) cross x).norm(); val w = ((p[d] - p[c]) cross x).norm(); return acos((u dot w).coerceIn(-1.0, 1.0)) * 180 / PI }

    @Test
    fun cyclohexaneChairAndBoat() {
        val m = mol("C1CCCCC1"); val r = m.rings()[0]
        val chair = Embed3D.embedFull(m); for (i in 0..5) { assertEquals(109.5, angle(chair, r[i], r[(i + 1) % 6], r[(i + 2) % 6]), 3.0); assertEquals("sandalye burulması", 55.0, torsion(chair, r[i], r[(i + 1) % 6], r[(i + 2) % 6], r[(i + 3) % 6]), 6.0) }
        val boat = Embed3D.embedFull(m, boat = true); val t = (0..5).map { torsion(boat, r[it], r[(it + 1) % 6], r[(it + 2) % 6], r[(it + 3) % 6]) }.sorted()
        assertTrue("kayıkta iki burulma 0'a yakın: $t", t[1] < 12 && t[2] > 40)
        // düzlem moleküller değişmez
        val b = mol("c1ccccc1"); assertEquals(Embed3D.embed(b), Embed3D.embedFull(b)); assertTrue(Embed3D.planar(Embed3D.embedFull(b)))
    }

    /** Bilinen bütün moleküllerde bağ boyları doğru, atomlar üst üste değil. */
    @Test
    fun allKnownMoleculesAreSound() {
        val bad = ArrayList<String>(); var n = 0
        for (k in KnownMolecules.all) {
            val m = Chem.tryRead(k.name).first?.mol?.explicitH() ?: continue; if (m.atoms.size > Chem3D.MAX_ATOMS) continue; n++
            val p = Embed3D.embedFull(m)
            for (b in m.bonds) { val l = (p[b.a] - p[b.b]).len(); val e = Embed3D.bondLength(m, b.a, b.b, b.order); if (abs(l - e) > 0.22 * e) bad += "${k.name} bağ ${m.atoms[b.a].el}${m.atoms[b.b].el} %.2f/%.2f".format(Locale.ROOT, l, e) }
            for (i in p.indices) for (j in i + 1 until p.size) if (m.bondBetween(i, j) == null && (p[i] - p[j]).len() < 0.95) bad += "${k.name} çakışma ${m.atoms[i].el}$i-${m.atoms[j].el}$j %.2f".format(Locale.ROOT, (p[i] - p[j]).len())
        }
        assertTrue("$n molekül", n > 100); assertEquals(bad.take(40).joinToString("\n"), 0, bad.size)
    }

    @Test
    fun itemsAndViews() {
        for (v in Chem3D.views) { val i = Catalog3D.byId(Catalog3D.PREFIX + Chem3D.molId(v, "H2O"))!!; val m = i.build(); assertTrue(m.parts.any { it.name == "Oksijen" }); assertTrue(m.parts.any { it.name == "Hidrojen" }); assertEquals(v == Chem3D.BALL, m.parts.any { it.name == "Bağlar" }); assertTrue("zeminde", ModelEdit.modelBounds(m)!!.min.y > -0.02f) }
        assertNull(Catalog3D.byId("mol:ball:Xx9")); assertNull(Catalog3D.byId("mol:foo:H2O")); assertNull(Catalog3D.byId("lat:yok:ball:1")); assertNotNull(Catalog3D.byId("mol:ball:C1=CC=CC=C1"))
        // çift bağ iki, üçlü bağ üç silindir
        fun faces(s: String) = Catalog3D.byId("mol:ball:$s")!!.build().parts.first { it.name == "Bağlar" }.mesh.faceCount
        assertEquals(faces("HCl") * 3, faces("N2"));
        for (c in Catalog3D.all.filter { it.category == Catalog3D.CHEMISTRY }) assertTrue(c.id, c.build().parts.isNotEmpty())
    }

    @Test
    fun latticeCounts() {
        fun atoms(kind: String, n: Int, name: String): Int { val p = Catalog3D.byId("lat:$kind:ball:$n")!!.build().parts.first { it.name == name }; val seg = p.mesh; return components(seg) }
        assertEquals(14, atoms("nacl", 1, "Klor (Cl⁻)")); assertEquals(13, atoms("nacl", 1, "Sodyum (Na⁺)")); assertEquals(8, atoms("cscl", 1, "Klor (Cl⁻)")); assertEquals(1, atoms("cscl", 1, "Sezyum (Cs⁺)"))
        assertEquals(18, atoms("diamond", 1, "Karbon")); assertEquals(9, atoms("bcc", 1, "Metal atomu")); assertEquals(14, atoms("fcc", 1, "Metal atomu")); assertEquals(17, atoms("hcp", 1, "Metal atomu")); assertEquals(72, atoms("graphite", 1, "Karbon")); assertEquals(35, atoms("bcc", 2, "Metal atomu"))
        for (l in Chem3D.lattices) for (v in listOf(Chem3D.BALL, Chem3D.FILL)) for (n in 1..3) assertTrue("${l.kind} $v $n", Catalog3D.byId(Chem3D.latId(l.kind, v, n))!!.build().parts.sumOf { it.mesh.faceCount } in 50..90_000)
    }

    /** Birbirine bağlı olmayan ağ parçası sayısı (küre sayısı). */
    private fun components(m: Mesh): Int { val f = IntArray(m.vertexCount) { it }; fun g(i: Int): Int { var x = i; while (f[x] != x) { f[x] = f[f[x]]; x = f[x] }; return x }; for (k in 0 until m.faceCount) { val q = m.faces[k]; for (z in q) f[g(z)] = g(q[0]) }; return (0 until m.vertexCount).count { g(it) == it } }

    /** Önizleme ve iOS karşılaştırması (-PpreviewDir). */
    @Test
    fun preview() {
        val dir = com.karapp.drawguidance.content.Preview.dir ?: return
        val ids = listOf("mol:ball:H2O", "mol:ball:CO2", "mol:ball:C6H6", "chem.benzene", "mol:ball:etanol", "chem.chair", "chem.boat", "mol:ball:glikoz", "mol:fill:kafein", "mol:wire:kafein", "mol:ball:aspirin", "mol:fill:CH4", "mol:ball:N2", "mol:ball:SF6", "mol:wire:kolesterol", "mol:ball:kolesterol") +
            Chem3D.lattices.flatMap { listOf(Chem3D.latId(it.kind, Chem3D.BALL, 1), Chem3D.latId(it.kind, Chem3D.FILL, 1)) } + listOf("lat:nacl:ball:2", "lat:hcp:ball:2", "lat:graphite:ball:2", "lat:diamond:ball:2")
        val img = java.awt.image.BufferedImage(6 * 330, 6 * 330, java.awt.image.BufferedImage.TYPE_INT_RGB); val g = img.createGraphics(); g.color = java.awt.Color.WHITE; g.fillRect(0, 0, img.width, img.height); val o = StringBuilder()
        ids.forEachIndexed { i, id -> val item = Catalog3D.byId(id) ?: return@forEachIndexed; val t0 = System.nanoTime(); val m = item.build(); val dt = (System.nanoTime() - t0) / 1_000_000
            val f = Renderer.render(m, View3.fit(m, m.camera, 300, 300, 0.05f), RenderOptions(textures = { null }, supersample = 2, ground = false, background = 0xFFFFFFFF.toInt()))
            for (y in 0 until 300) for (x in 0 until 300) img.setRGB(10 + i % 6 * 330 + x, 22 + i / 6 * 330 + y, f.color[y * 300 + x]); g.color = java.awt.Color.BLUE; g.drawString("$id ${m.parts.sumOf { it.mesh.faceCount }} $dt ms", 10 + i % 6 * 330, 16 + i / 6 * 330)
            for (p in m.parts) { o.append("$id|${p.name}|${Integer.toHexString(p.material.color)}|${p.mesh.faceCount}|"); for (k in 0 until p.mesh.vertexCount step 97) { val v = p.position + p.mesh.vertex(k); o.append(String.format(Locale.ROOT, "%.3f,%.3f,%.3f ", v.x, v.y, v.z)) }; o.append("\n") } }
        javax.imageio.ImageIO.write(img, "png", java.io.File(dir, "chem3d.png")); java.io.File(dir, "chem3d.txt").writeText(o.toString())
    }
}

/** v64 K13 (kimya Madde 5) 118 elementin adı 9 dilde aranır. */
class ElementNamesTest {
    @Test
    fun findInEveryLanguage() {
        val pt = com.karapp.drawguidance.content.library.science.chem.PeriodicTable; val en = com.karapp.drawguidance.content.library.science.chem.ElementNames
        for ((n, z) in listOf("sodyum" to 11, "Sodium" to 11, "натрий" to 11, "钠" to 11, "ナトリウム" to 11, "나트륨" to 11, "صوديوم" to 11, "सोडियम" to 11, "tungsten" to 74, "oganesson" to 118)) assertEquals(n, z, pt.find(n)?.z)
        for (e in pt.all) for (l in listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) { val n = en.name(e.symbol, l); assertNotNull("${e.symbol} $l", n); assertEquals("${e.symbol} $l $n", e.z, pt.find(n!!)?.z) }
    }

    /** Ekrandaki adlar (element, model ve örgü yazıları) 8 dile çevrili. */
    @Test
    fun shownNamesAreTranslated() {
        val need = com.karapp.drawguidance.content.library.science.chem.PeriodicTable.all.map { it.name } + Chem3D.lattices.flatMap { listOf(it.title, it.description, it.facts) } + Chem3D.views.map { Chem3D.viewTitle(it) } +
            Catalog3D.all.filter { it.category == Catalog3D.CHEMISTRY }.flatMap { c -> listOf(c.name, c.description) + c.build().parts.map { it.name } }
        for (l in listOf("en", "ar", "hi", "ja", "kk", "ko", "ru", "zh")) { val have = java.io.File("../../app/src/main/resources/i18n/$l.tsv").readLines().map { it.substringBefore('\t') }.toSet(); assertEquals(l, emptyList<String>(), need.distinct().filter { it !in have }) }
    }
}
