package com.karapp.drawguidance.content.library.science.chem

/*
 * v64 K13 (fen planı Madde 2–3) stereokimya: CIP öncelikleri (atom numarası, küre küre), R/S ve E/Z adları, komşuların
 * görünüş sırası. iOS `Stereo.swift` aynı sonucu verir; sonuçlar RDKit ile karşılaştırıldı (`V64K13StereoTest`).
 */
object Stereo {
    /** Çift/üçlü bağ ve halka kapanışı için sanal kopyalarla açılan ağaç düğümü. */
    private class Node(val z: Int, val atom: Int, val path: Set<Int>, val parent: Int, val depth: Int) {
        var kids: List<Node>? = null
    }

    private const val MAX_DEPTH = 12

    private fun z(el: String): Int = PeriodicTable.find(el)?.z ?: 0

    /** [m]'de [center]'a bağlı dalların CIP karşılaştırması. */
    private class Ranker(val m: Molecule, val center: Int) {
        private var budget = 6000

        fun root(n: Int): Node = if (n == IMPLICIT_H) Node(1, -1, emptySet(), -1, 0) else Node(z(m.atoms[n].el), n, setOf(center, n), center, 0)

        private fun kids(n: Node): List<Node> {
            n.kids?.let { return it }
            if (n.atom < 0 || n.depth >= MAX_DEPTH || budget <= 0) return emptyList<Node>().also { n.kids = it }
            val out = ArrayList<Node>()
            fun ghost(o: Int) { out += Node(z(m.atoms[o].el), -1, emptySet(), -1, n.depth + 1) }
            for (b in m.bondsOf(n.atom)) {
                val o = b.other(n.atom)
                if (o == n.parent) repeat(b.order - 1) { ghost(o) }
                else if (o in n.path) repeat(b.order) { ghost(o) }
                else { out += Node(z(m.atoms[o].el), o, n.path + o, n.atom, n.depth + 1); repeat(b.order - 1) { ghost(o) } }
            }
            repeat(m.atoms[n.atom].h) { out += Node(1, -1, emptySet(), -1, n.depth + 1) }
            budget -= out.size
            return out.sortedWith { a, b -> compare(b, a) }.also { n.kids = it }
        }

        /** a > b ise artı. Küreler sırayla: her küredeki kümeler, üst düğümün önem sırasıyla karşılaştırılır. */
        fun compare(a: Node, b: Node): Int {
            if (a.z != b.z) return a.z - b.z
            var la = listOf(a); var lb = listOf(b)
            while (la.isNotEmpty() || lb.isNotEmpty()) {
                val ka = la.map { kids(it) }; val kb = lb.map { kids(it) }
                for (i in 0 until maxOf(ka.size, kb.size)) {
                    val x = ka.getOrElse(i) { emptyList() }; val y = kb.getOrElse(i) { emptyList() }
                    for (j in 0 until maxOf(x.size, y.size)) {
                        val d = (x.getOrNull(j)?.z ?: 0) - (y.getOrNull(j)?.z ?: 0)
                        if (d != 0) return d
                    }
                }
                la = ka.flatten(); lb = kb.flatten()
            }
            return 0
        }
    }

    /** [center]'ın [list] komşularını önceliğe göre sıralar (en yüksek önce); eşit iki dal varsa null. */
    fun ranked(m: Molecule, center: Int, list: List<Int>): List<Int>? {
        val r = Ranker(m, center)
        val nodes = list.map { it to r.root(it) }.sortedWith { a, b -> r.compare(b.second, a.second) }
        for (i in 1 until nodes.size) if (r.compare(nodes[i - 1].second, nodes[i].second) == 0) return null
        return nodes.map { it.first }
    }

    private fun even(from: List<Int>, to: List<Int>): Boolean {
        val p = to.map { from.indexOf(it) }
        var inv = 0
        for (i in p.indices) for (j in i + 1 until p.size) if (p[i] > p[j]) inv++
        return inv % 2 == 0
    }

    /** Atomun dört komşusu (sayılı H [IMPLICIT_H]); dört değilse ya da çift bağlıysa null. */
    private fun four(m: Molecule, c: Int): List<Int>? {
        val a = m.atoms[c]
        if (a.el != "C" || a.h > 1 || m.bondsOf(c).any { it.order != 1 }) return null
        return (m.neighbors(c) + List(a.h) { IMPLICIT_H }).takeIf { it.size == 4 }
    }

    /** Dört dalı da farklı karbonlar (yapılandırması yazılmamış olsa da). */
    fun centers(m: Molecule): List<Int> = m.atoms.indices.filter { c -> four(m, c)?.let { ranked(m, c, it) } != null }

    /** "R", "S" ya da null (merkez değil / belirtilmemiş). */
    fun rs(m: Molecule, c: Int): String? {
        val l = m.chiral[c] ?: return null
        val r = ranked(m, c, l) ?: return null
        // en düşükten bakınca a→b→c saat yönünün tersiyse karşıdan saat yönündedir: R
        return if (even(l, listOf(r[3], r[0], r[1], r[2]))) "R" else "S"
    }

    /** "E", "Z" ya da null. */
    fun ez(m: Molecule, g: DoubleGeo): String? {
        fun top(a: Int, other: Int): Int? {
            val l = m.neighbors(a).filter { it != other } + List(m.atoms[a].h) { IMPLICIT_H }
            if (l.size == 1) return l[0]
            return if (l.size == 2) ranked(m, a, l)?.first() else null
        }
        val p = top(g.a, g.b) ?: return null; val q = top(g.b, g.a) ?: return null
        val cis = if ((p == g.x) == (q == g.y)) g.cis else !g.cis
        return if (cis) "Z" else "E"
    }

    /** [from] komşusundan bakınca diğer üç komşu, saat yönünün tersine sırayla; yapılandırma yoksa null. */
    fun ccwFrom(m: Molecule, c: Int, from: Int): List<Int>? {
        val l = m.chiral[c] ?: return null
        val rest = l.filter { it != from }
        if (rest.size != 3) return null
        return if (even(l, listOf(from) + rest)) rest else listOf(rest[0], rest[2], rest[1])
    }

    /**
     * Konumlar ([v]: [Molecule.chiral] sırasındaki komşu yönleri, her biri x, y, z) yapılandırmayla uyumlu mu: artı uyumlu,
     * eksi ters, 0 düzlemsel.
     */
    fun sign(v: List<DoubleArray>): Double {
        fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
        val n = DoubleArray(3)
        for ((a, b) in listOf(1 to 2, 2 to 3, 3 to 1)) { val c = cross(v[a], v[b]); for (k in 0..2) n[k] += c[k] }
        return n[0] * v[0][0] + n[1] * v[0][1] + n[2] * v[0][2]
    }

    /** [start]'tan [without] atomuna uğramadan ulaşılan atomlar. */
    fun fragment(m: Molecule, start: Int, without: Int): Set<Int> {
        val seen = LinkedHashSet<Int>().apply { add(start) }
        val q = ArrayDeque<Int>().apply { add(start) }
        while (q.isNotEmpty()) for (y in m.neighbors(q.removeFirst())) if (y != without && seen.add(y)) q.add(y)
        return seen
    }

    // ------------------------------------------------------------------ doğal biçimler

    /** Şeker halkası: [carbons] halka karbonları (anomerik hariç) için (üst, alt) yazıları. */
    class Ring(val size: Int, val anomerDown: String, val anomerUp: String, val carbons: List<Pair<String, String>>)

    /** Bilinen molekülün doğal biçimi: [prefix] "D"/"L", açık zincirin SMILES'ı, şekerse halka biçimi. */
    class Form(val prefix: String, val smiles: String, val ring: Ring? = null) {
        val molecule: Molecule by lazy { Smiles.parse(smiles) }
    }

    private val FORMS: Map<String, Form> = mapOf(
        "glucose" to Form("D", "O=C[C@H](O)[C@@H](O)[C@H](O)[C@H](O)CO", Ring(6, "OH", "H", listOf("H" to "OH", "OH" to "H", "H" to "OH", "CH₂OH" to "H"))),
        "fructose" to Form("D", "OCC(=O)[C@@H](O)[C@H](O)[C@H](O)CO", Ring(5, "OH", "CH₂OH", listOf("OH" to "H", "H" to "OH", "CH₂OH" to "H"))),
        "ribose" to Form("D", "O=C[C@H](O)[C@H](O)[C@H](O)CO", Ring(5, "OH", "H", listOf("H" to "OH", "H" to "OH", "CH₂OH" to "H"))),
        "deoxyribose" to Form("D", "O=CC[C@H](O)[C@H](O)CO", Ring(5, "OH", "H", listOf("H" to "H", "H" to "OH", "CH₂OH" to "H"))),
    ) + listOf(
        "alanine" to "C", "valine" to "C(C)C", "leucine" to "CC(C)C", "phenylalanine" to "CC1=CC=CC=C1", "tryptophan" to "CC1=CNC2=CC=CC=C12",
        "methionine" to "CCSC", "serine" to "CO", "cysteine" to "CS", "tyrosine" to "CC1=CC=C(O)C=C1", "asparagine" to "CC(N)=O",
        "glutamine" to "CCC(N)=O", "aspartic acid" to "CC(=O)O", "glutamic acid" to "CCC(=O)O", "lysine" to "CCCCN",
        "arginine" to "CCCNC(N)=N", "histidine" to "CC1=CN=CN1",
    ).associate { (n, r) -> n to Form("L", "N[C@@H]($r)C(=O)O") } + mapOf(
        "isoleucine" to Form("L", "CC[C@H](C)[C@H](N)C(=O)O"), "threonine" to Form("L", "C[C@@H](O)[C@H](N)C(=O)O"),
    )

    /** Yapılandırması yazılmamış bilinen molekülün doğal biçimi (yazılmışsa kullanıcının yazdığı geçerlidir: null). */
    fun form(m: Molecule): Form? = if (m.chiral.isNotEmpty()) null else KnownMolecules.bySignature(m)?.let { FORMS[it.en] }
    internal val forms: Map<String, Form> get() = FORMS
}
