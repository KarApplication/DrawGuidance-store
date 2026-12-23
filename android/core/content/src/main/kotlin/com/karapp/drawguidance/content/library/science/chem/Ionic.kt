package com.karapp.drawguidance.content.library.science.chem

/*
 * v64 K13 (fen planı Madde 6 kalanı) iyonik ve net iyonik denklem: suda iyonlaşan maddeler iyonlarına ayrılır, iki tarafta
 * değişmeyen (seyirci) iyonlar çıkarılır. Hal yazılmadıysa lise çözünürlük kurallarıyla varsayılır. Zayıf asit/bazlar ve
 * su molekül olarak kalır. iOS `Ionic.swift` aynı sonucu verir.
 */
object Ionic {
    /** Denklemdeki tek tür: [spectator] iki tarafta da aynı kalan iyon. */
    data class Term(val coef: Int, val formula: String, val charge: Int, val state: String?, val spectator: Boolean = false) {
        fun pretty(): String = (if (formula == "e") "e" else Chem.pretty(formula)) + Equation.chargeText(charge)
    }

    /** [assumed] haller varsayıldı; [spectators] seyirci iyonlar; net boşsa tepkime yoktur. */
    class Result(val left: List<Term>, val right: List<Term>, val netLeft: List<Term>, val netRight: List<Term>, val assumed: Boolean) {
        val spectators: List<Term> get() = left.filter { it.spectator }
        val noReaction: Boolean get() = netLeft.isEmpty() || netRight.isEmpty()
    }

    private val CATIONS: Map<String, List<Int>> = mapOf(
        "NH4" to listOf(1), "Li" to listOf(1), "Na" to listOf(1), "K" to listOf(1), "Rb" to listOf(1), "Cs" to listOf(1), "Ag" to listOf(1),
        "Mg" to listOf(2), "Ca" to listOf(2), "Sr" to listOf(2), "Ba" to listOf(2), "Zn" to listOf(2), "Cd" to listOf(2), "Ni" to listOf(2),
        "Co" to listOf(2, 3), "Mn" to listOf(2), "Pb" to listOf(2), "Sn" to listOf(2, 4), "Hg" to listOf(2), "Al" to listOf(3), "Cr" to listOf(3, 2),
        "Fe" to listOf(2, 3), "Cu" to listOf(2, 1),
    )
    private val ANIONS: Map<String, Int> = mapOf(
        "OH" to 1, "NO3" to 1, "NO2" to 1, "F" to 1, "Cl" to 1, "Br" to 1, "I" to 1, "SO4" to 2, "SO3" to 2, "HSO4" to 1, "HSO3" to 1, "CO3" to 2, "HCO3" to 1,
        "PO4" to 3, "HPO4" to 2, "H2PO4" to 1, "S" to 2, "HS" to 1, "CH3COO" to 1, "C2H3O2" to 1, "CN" to 1, "SCN" to 1, "ClO4" to 1, "ClO3" to 1, "ClO2" to 1,
        "ClO" to 1, "BrO3" to 1, "IO3" to 1, "MnO4" to 1, "CrO4" to 2, "Cr2O7" to 2, "C2O4" to 2, "S2O3" to 2,
    )
    private val STRONG_ACIDS: Map<String, Pair<Int, String>> = mapOf(
        "HCl" to (1 to "Cl"), "HBr" to (1 to "Br"), "HI" to (1 to "I"), "HNO3" to (1 to "NO3"), "HClO4" to (1 to "ClO4"), "HClO3" to (1 to "ClO3"), "H2SO4" to (2 to "SO4"),
    )
    private val ALKALI = setOf("NH4", "Li", "Na", "K", "Rb", "Cs")
    private val GASES = setOf("H2", "O2", "N2", "O3", "F2", "Cl2", "CO2", "CO", "SO2", "NO", "NO2", "N2O", "H2S", "NH3", "CH4", "He", "Ne", "Ar")
    private val WATER = setOf("aq", "suda")

    /** Tuz ya da baz: katyon, sayısı, yükü; anyon, sayısı. */
    private class Salt(val cation: String, val n: Int, val charge: Int, val anion: String, val k: Int)

    private fun salt(f: String): Salt? {
        // "CH3COONa" biçimi: anyon başta
        Regex("^(CH3COO|HCOO)([A-Z][a-z]?)$").find(f)?.let { m ->
            if (m.groupValues[1] == "CH3COO" && CATIONS[m.groupValues[2]]?.contains(1) == true) return Salt(m.groupValues[2], 1, 1, "CH3COO", 1)
        }
        Regex("^\\(CH3COO\\)(\\d)([A-Z][a-z]?)$").find(f)?.let { m ->
            val k = m.groupValues[1].toInt()
            if (CATIONS[m.groupValues[2]]?.contains(k) == true) return Salt(m.groupValues[2], 1, k, "CH3COO", k)
        }
        val m = Regex("^(?:\\((NH4)\\)(\\d+)|(NH4)|([A-Z][a-z]?)(\\d*))(.+)$").find(f) ?: return null
        val g = m.groupValues
        val cat = g[1].ifEmpty { g[3].ifEmpty { g[4] } }
        val n = (g[2].ifEmpty { g[5] }).toIntOrNull() ?: 1
        val charges = CATIONS[cat] ?: return null
        val rest = g[6]
        val pair: Pair<String, Int>? = Regex("^\\(([A-Za-z0-9]+)\\)(\\d+)$").find(rest)?.let { r -> r.groupValues[1] to r.groupValues[2].toInt() }
            ?: if (rest in ANIONS) rest to 1 else Regex("^([A-Z][a-z]?)(\\d+)$").find(rest)?.let { r -> r.groupValues[1] to r.groupValues[2].toInt() }
        val (an, k) = pair ?: return null
        val z = ANIONS[an] ?: return null
        if (z * k % n != 0 || z * k / n !in charges) return null
        return Salt(cat, n, z * k / n, an, k)
    }

    /** Anyonların yapısı (denklemde molekül görünümü için). */
    private val SHAPES: Map<String, String> = mapOf(
        "OH" to "[OH-]", "NO3" to "[O-][N+](=O)[O-]", "NO2" to "[O-]N=O", "SO4" to "[O-]S(=O)(=O)[O-]", "SO3" to "[O-]S(=O)[O-]", "HSO4" to "OS(=O)(=O)[O-]",
        "CO3" to "[O-]C(=O)[O-]", "HCO3" to "OC(=O)[O-]", "PO4" to "[O-]P(=O)([O-])[O-]", "HPO4" to "OP(=O)([O-])[O-]", "H2PO4" to "OP(=O)(O)[O-]",
        "CH3COO" to "CC(=O)[O-]", "C2H3O2" to "CC(=O)[O-]", "CN" to "[C-]#N", "C2O4" to "[O-]C(=O)C(=O)[O-]",
        "MnO4" to "[O-][Mn](=O)(=O)=O", "CrO4" to "[O-][Cr](=O)(=O)[O-]", "ClO4" to "[O-][Cl](=O)(=O)=O", "ClO3" to "[O-][Cl](=O)=O", "ClO" to "[O-]Cl",
    )

    /** Tuz, baz ya da metal oksidin iyonlardan oluşan modeli ("AgNO3" → Ag⁺ ve NO₃⁻); çizilemiyorsa null. */
    fun model(f: String): Molecule? {
        val oxide = Regex("^([A-Z][a-z]?)(\\d*)O(\\d*)$").find(f)?.groupValues
        val s: List<Pair<String, Int>> = salt(f)?.let { listOf((if (it.cation == "NH4") "[NH4+]" else "[${it.cation}]") to it.n, (SHAPES[it.anion] ?: if (Elements.known(it.anion)) "[${it.anion}]" else return null) to it.k) }
            ?: oxide?.takeIf { it[1] in CATIONS }?.let { listOf("[${it[1]}]" to (it[2].toIntOrNull() ?: 1), "[O]" to (it[3].toIntOrNull() ?: 1)) } ?: return null
        if (s.sumOf { it.second } > 6) return null
        // katyon ve anyonlar dönüşümlü dizilir
        val out = ArrayList<String>()
        for (k in 0 until s.maxOf { it.second }) for ((t, n) in s) if (k < n) out += t
        return try { Smiles.parse(out.joinToString(".")) } catch (e: ChemException) { null }
    }

    private fun soluble(s: Salt): Boolean {
        if (s.cation in ALKALI) return true
        return when (s.anion) {
            "NO3", "NO2", "CH3COO", "C2H3O2", "ClO4", "ClO3", "ClO2", "ClO", "MnO4", "HCO3", "HSO4", "HSO3", "H2PO4", "BrO3", "SCN" -> true
            "Cl", "Br", "I" -> !(s.cation == "Ag" || s.cation == "Pb" || (s.cation == "Cu" && s.charge == 1) || (s.cation == "Hg" && s.anion == "I"))
            "SO4" -> s.cation !in setOf("Ba", "Sr", "Pb", "Ca", "Ag")
            "OH" -> s.cation in setOf("Ba", "Sr", "Ca")
            "S", "HS" -> s.cation in setOf("Ca", "Sr", "Ba")
            "F" -> s.cation !in setOf("Mg", "Ca", "Sr", "Ba", "Pb")
            "CrO4" -> s.cation in setOf("Mg", "Ca", "Sr")
            "Cr2O7", "S2O3" -> s.cation !in setOf("Ag", "Pb", "Ba")
            else -> false // CO3, PO4, HPO4, SO3, C2O4, CN, IO3
        }
    }

    /** Suda iyonlar (formül, yük, adet); iyonlaşmıyorsa null. [checkSoluble] hal yazılmadıysa çözünürlüğe bakılır. */
    private fun ions(f: String, checkSoluble: Boolean): List<Triple<String, Int, Int>>? {
        STRONG_ACIDS[f]?.let { (n, an) -> return listOf(Triple("H", 1, n), Triple(an, -ANIONS.getValue(an), 1)) }
        val s = salt(f) ?: return null
        if (checkSoluble && !soluble(s)) return null
        return listOf(Triple(s.cation, s.charge, s.n), Triple(s.anion, -ANIONS.getValue(s.anion), s.k))
    }

    /** Yazılmamış hal: su (l), gaz (g), çözünmeyen tuz ve element (s), kalanı (aq). */
    private fun guess(f: String): String = when {
        f == "H2O" || f == "Br2" || f == "Hg" -> "l"
        f in GASES -> "g"
        STRONG_ACIDS.containsKey(f) -> "aq"
        else -> {
            val s = salt(f)
            if (s != null) (if (soluble(s)) "aq" else "s")
            else {
                val counts = try { Equation.countAtoms(f) } catch (e: ChemException) { emptyMap() }
                // tek element ya da oksit (metal oksitler) katı
                if (counts.size == 1 || (counts.size == 2 && "O" in counts && counts.keys.any { Elements[it]?.metal == true })) "s" else "aq"
            }
        }
    }

    fun of(r: Equation.Result): Result? {
        val all = r.left + r.right
        val assumed = all.none { it.state != null }
        fun split(list: List<Equation.Species>, off: Int): List<Term> {
            val out = LinkedHashMap<Triple<String, Int, String?>, Int>()
            fun add(f: String, c: Int, st: String?, n: Int) { val k = Triple(f, c, st); out[k] = (out[k] ?: 0) + n }
            list.forEachIndexed { i, s ->
                val c = r.coefs[off + i]
                if (s.charge != 0 || s.formula == "e") { add(s.formula, s.charge, if (s.formula == "e") null else s.state ?: "aq", c); return@forEachIndexed }
                val st = s.state ?: guess(s.formula)
                val parts = if (st in WATER) ions(s.formula, checkSoluble = s.state == null) else null
                if (parts == null) add(s.formula, 0, st, c) else for ((f, z, n) in parts) add(f, z, "aq", c * n)
            }
            return out.map { (k, n) -> Term(n, k.first, k.second, k.third) }
        }
        val left = split(r.left, 0); val right = split(r.right, r.left.size)
        // iyon yoksa ya da suda tepkime değilse (ör. 2Na + Cl2 → 2NaCl) iyonik gösterim anlamsızdır
        if (left.none { it.charge != 0 && it.formula != "e" } && !(r.left.size > 1 && r.left.any { it.formula == "H2O" } && right.any { it.charge != 0 })) return null
        if (r.left.size < 2 && r.left.none { it.charge != 0 || it.state in WATER }) return null
        fun same(a: Term, b: Term) = a.formula == b.formula && a.charge == b.charge && a.state == b.state
        fun rest(a: List<Term>, b: List<Term>) = a.mapNotNull { t -> val o = b.firstOrNull { same(it, t) }?.coef ?: 0; if (t.coef > o) t.copy(coef = t.coef - o) else null }
        val nl = rest(left, right); val nr = rest(right, left)
        var g = 0
        for (t in nl + nr) { var a = t.coef; var b = g; while (b != 0) { val x = a % b; a = b; b = x }; g = a }
        fun mark(a: List<Term>, b: List<Term>) = a.map { t -> t.copy(spectator = t.charge != 0 && b.any { same(it, t) && it.coef == t.coef }) }
        return Result(mark(left, right), mark(right, left), nl.map { it.copy(coef = it.coef / g) }, nr.map { it.copy(coef = it.coef / g) }, assumed)
    }
}
