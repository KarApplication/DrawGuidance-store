package com.karapp.drawguidance.content.library.science.chem

/*
 * v64 K13 (fen planı Madde 7) "Başka yapı": kapalı formülü aynı olan yapılar. Bir yapıdan başlanır; değerlikleri ve
 * hidrojen sayısını koruyan bağ taşımalarıyla komşu yapılara geçilir (sınırlı arama). Sıra: bilinen moleküller (tablo
 * sırasıyla), sonra ders kitabında görülme olasılığı yüksek olanlar. iOS `Isomers.swift` aynı sonucu verir.
 */
object Isomers {
    /** Bu sayıdan çok ağır atomda yalnız bilinen yapılar listelenir. */
    const val MAX_HEAVY = 12
    /** En çok listelenen yapı. */
    const val LIMIT = 40
    /** En çok denenen aday (telefonda süre sınırı). */
    const val BUDGET = 3000
    /** Bu puandan kötü yapılar (küçük halkada üçlü bağ gibi) listelenmez. */
    private const val IMPOSSIBLE = 20

    class Entry(val mol: Molecule, val known: KnownMolecule?) {
        val smiles: String by lazy { SmilesWriter.write(mol) }
    }

    /** [mol] ile aynı kapalı formüldeki yapılar ([mol] dahil); iyon ve tuzlarda boş. */
    fun of(mol: Molecule): List<Entry> {
        val start = mol.collapsedH()
        if (start.atoms.any { it.charge != 0 || Elements[it.el]?.metal != false } || start.components().size != 1) return emptyList()
        val hill = start.hill()
        val seen = LinkedHashMap<String, Molecule>()
        val queue = ArrayDeque<Molecule>()
        fun visit(m: Molecule) { val s = m.signature(); if (s !in seen) { seen[s] = m; queue.add(m) } }
        visit(start)
        val known = KnownMolecules.all.filter { it.hill == hill && it.molecule().let { k -> k.charge == 0 && k.atoms.all { a -> a.charge == 0 } } }
        for (k in known) visit(k.molecule())
        if (start.atoms.count { it.el != "H" } <= MAX_HEAVY) {
            var left = BUDGET
            while (queue.isNotEmpty() && left > 0) for (n in neighbors(queue.removeFirst())) { visit(n); if (--left <= 0) break }
        }
        val rank = known.withIndex().associate { (i, k) -> k.signature to i }
        val own = start.signature()
        return seen.entries
            .map { (sig, m) -> Triple(sig, m, rank[sig]?.let { it - 1000 } ?: score(m)) }
            .filter { it.third < IMPOSSIBLE || it.first == own }
            .sortedBy { it.third }.take(LIMIT)
            .let { l -> if (l.any { it.first == own }) l else l.dropLast(1) + Triple(own, start, 0) }
            .map { (sig, m, _) -> Entry(m, KnownMolecules.bySignature(m)?.takeIf { sig in rank }) }
    }

    /** Tek bağ taşımasıyla ulaşılan yapılar (H'ler atomda sayı olarak durur). */
    private fun neighbors(m: Molecule): List<Molecule> {
        val out = ArrayList<Molecule>()
        fun add(c: Molecule, i: Int, j: Int): Boolean {
            val b = c.bondBetween(i, j)
            if (b == null) c.bond(i, j) else { if (b.order >= 3) return false; b.order++ }
            return true
        }
        fun cut(c: Molecule, i: Int, j: Int) { val b = c.bondBetween(i, j)!!; if (b.order > 1) b.order-- else c.bonds.remove(b) }
        for (bd in m.bonds) for ((a, b) in listOf(bd.a to bd.b, bd.b to bd.a)) {
            // a–b bağı a–c'ye taşınır, c'nin hidrojeni b'ye geçer
            for (c in m.atoms.indices) {
                if (c == a || c == b || m.atoms[c].h == 0) continue
                val n = m.copy()
                cut(n, a, b)
                if (!add(n, a, c)) continue
                n.atoms[b].h++; n.atoms[c].h--
                if (n.components().size == 1) out += n
            }
        }
        // iki bağın uçları değişir: a–b, c–d → a–c, b–d ve a–d, b–c
        for (i in m.bonds.indices) for (j in i + 1 until m.bonds.size) {
            val p = m.bonds[i]; val q = m.bonds[j]
            if (p.has(q.a) || p.has(q.b)) continue
            for ((c, d) in listOf(q.a to q.b, q.b to q.a)) {
                val n = m.copy()
                cut(n, p.a, p.b); cut(n, c, d)
                if (add(n, p.a, c) && add(n, p.b, d) && n.components().size == 1) out += n
            }
        }
        return out
    }

    /** Alışılmadıklık puanı: 0 sıradan; peroksit, enol, birikmiş çift bağ, küçük halka… puanı artırır. */
    internal fun score(m: Molecule): Int {
        var s = 0
        fun el(i: Int) = m.atoms[i].el
        val hetero = setOf("O", "N", "S", "P", "Se")
        val halogen = setOf("F", "Cl", "Br", "I")
        for (b in m.bonds) {
            if (el(b.a) in hetero && el(b.b) in hetero) s += 5
            if ((el(b.a) in halogen && el(b.b) != "C") || (el(b.b) in halogen && el(b.a) != "C")) s += 6
        }
        for (i in m.atoms.indices) {
            val bs = m.bondsOf(i)
            val doubles = bs.count { it.order == 2 }
            if (el(i) == "C") {
                if (doubles >= 2 && bs.none { el(it.other(i)) != "C" }) s += 4
                if (doubles >= 2 && bs.any { el(it.other(i)) != "C" }) s += 6
                val oh = bs.count { it.order == 1 && el(it.other(i)) in hetero && m.atoms[it.other(i)].h > 0 }
                val single = bs.count { it.order == 1 && el(it.other(i)) in hetero }
                val multiC = bs.any { it.order >= 2 && el(it.other(i)) == "C" }
                val carbonyl = bs.any { it.order == 2 && el(it.other(i)) != "C" }
                if (oh > 0 && multiC) s += 4
                if (single >= 2 && !carbonyl) s += 4
                if (bs.any { it.order == 2 && el(it.other(i)) == "N" }) s += 2
            }
        }
        for (r in m.rings()) {
            val rb = m.bonds.filter { b -> b.a in r && b.b in r }
            if (r.size == 3) s += 4 else if (r.size == 4) s += 3 else if (r.size > 7) s += 3
            if (r.size <= 4 && rb.any { it.order == 2 }) s += 6
            if (r.size < 8 && rb.any { it.order == 3 }) s += IMPOSSIBLE
            // küçük halkada birikmiş çift bağ
            if (r.size < 8 && r.any { i -> rb.count { it.has(i) && it.order == 2 } >= 2 }) s += IMPOSSIBLE
        }
        return s
    }
}

/** Molekülü okunabilir SMILES yazar ([Smiles.parse] ile aynı yapıya döner). */
object SmilesWriter {
    private val ORGANIC = setOf("B", "C", "N", "O", "P", "S", "F", "Cl", "Br", "I")

    fun write(m: Molecule): String {
        val seen = BooleanArray(m.atoms.size)
        val ring = arrayOfNulls<Int>(m.bonds.size)
        val children = Array(m.atoms.size) { ArrayList<Int>() }
        var count = 0
        fun explore(i: Int, via: Int) {
            seen[i] = true
            for (k in m.bonds.indices) {
                val b = m.bonds[k]
                if (k == via || !b.has(i) || ring[k] != null) continue
                val o = b.other(i)
                if (seen[o]) { ring[k] = ++count } else { children[i] += k; explore(o, k) }
            }
        }
        fun sign(order: Int) = when (order) { 2 -> "="; 3 -> "#"; else -> "" }
        fun atom(i: Int): String {
            val a = m.atoms[i]
            val used = m.bondSum(i)
            val implicit = Elements.valences(a.el, 0).firstOrNull { it >= used }?.let { it - used }
            if (a.charge == 0 && a.el in ORGANIC && implicit == a.h) return a.el
            val h = when (a.h) { 0 -> ""; 1 -> "H"; else -> "H${a.h}" }
            val c = when { a.charge == 0 -> ""; a.charge == 1 -> "+"; a.charge == -1 -> "-"; a.charge > 0 -> "+${a.charge}"; else -> "${a.charge}" }
            return "[${a.el}$h$c]"
        }
        fun emit(i: Int): String {
            val sb = StringBuilder(atom(i))
            for (k in m.bonds.indices) if (m.bonds[k].has(i)) ring[k]?.let { n -> sb.append(sign(m.bonds[k].order)).append(if (n < 10) "$n" else "%$n") }
            children[i].forEachIndexed { x, k ->
                val part = sign(m.bonds[k].order) + emit(m.bonds[k].other(i))
                if (x < children[i].size - 1) sb.append('(').append(part).append(')') else sb.append(part)
            }
            return sb.toString()
        }
        val parts = ArrayList<String>()
        for (i in m.atoms.indices) if (!seen[i]) { explore(i, -1); parts += emit(i) }
        return parts.joinToString(".")
    }
}
