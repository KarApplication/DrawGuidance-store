package com.karapp.drawguidance.content.library.science.chem

import java.math.BigInteger

/**
 * v64 K11 (fen planı Madde 6) kimyasal denklem: okuma, denkleştirme ve denetim.
 *
 * Yazım: `CH4 + O2 -> CO2 + H2O`. Ok: `->`, `→`, `=`, `<=>`, `⇌` (denge). Okun hemen ardından köşeli parantezde
 * koşul: `CaCO3 ->[ısı] CaO + CO2`. Her türün başında isteğe bağlı katsayı, sonunda isteğe bağlı hal: (s), (l), (g), (aq).
 * Yük: `Fe^3+`, `SO4^2-`, `Na+`, `Cl-`, `Fe3+` (sondaki rakam ve işaret yüktür) ya da üst simgeyle `Fe³⁺`; elektron `e-`.
 * Kristal suyu: `CuSO4·5H2O` ya da `CuSO4*5H2O`.
 */
object Equation {
    data class Species(
        /** Kullanıcının yazdığı katsayı (yazılmadıysa null). */
        val coef: Int?,
        val formula: String,
        val charge: Int,
        val state: String?,
        val counts: Map<String, Int>,
        /** Metindeki yeri (hata gösterimi). */
        val pos: Int,
        val end: Int,
    ) {
        /** Gösterim: alt simgeli formül ve üst simgeli yük ("SO₄²⁻"). */
        fun pretty(): String = (if (formula == "e") "e" else Chem.pretty(formula)) + chargeText(charge)
    }

    data class Parsed(val left: List<Species>, val right: List<Species>, val arrow: String, val condition: String?)

    /** Denkleştirilmiş (ya da doğrulanmış) denklem. */
    data class Result(val parsed: Parsed, val coefs: List<Int>, val userGiven: Boolean) {
        val left get() = parsed.left
        val right get() = parsed.right

        /** "CH4 + 2O2 -> CO2 + 2H2O" (yazım biçiminde; öneri olarak uygulanır). */
        fun text(): String {
            fun side(list: List<Species>, off: Int) = list.mapIndexed { i, s ->
                val c = coefs[off + i]
                (if (c == 1) "" else "$c") + s.formula + plainCharge(s.charge) + (s.state?.let { "($it)" } ?: "")
            }.joinToString(" + ")
            val arrow = if (parsed.arrow == "⇌") "<=>" else "->"
            return side(left, 0) + " $arrow" + (parsed.condition?.let { "[$it]" } ?: "") + " " + side(right, left.size)
        }

        /** Her element için iki taraftaki atom sayısı (sıralı: C, H, sonra alfabetik). */
        fun atomTable(): List<Triple<String, Int, Int>> {
            val els = (left + right).flatMap { it.counts.keys }.distinct().sortedWith(compareBy({ it != "C" }, { it != "H" }, { it }))
            return els.map { e ->
                Triple(e, left.indices.sumOf { coefs[it] * (left[it].counts[e] ?: 0) }, right.indices.sumOf { coefs[left.size + it] * (right[it].counts[e] ?: 0) })
            }
        }
    }

    private val ARROWS = listOf("<=>", "⇌", "<->", "->", "→", "=>", "=")
    private val STATES = setOf("s", "l", "g", "aq", "k", "sv", "suda")

    fun chargeText(c: Int): String = when {
        c == 0 -> ""
        else -> (if (kotlin.math.abs(c) == 1) "" else kotlin.math.abs(c).toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")) + if (c > 0) "⁺" else "⁻"
    }

    private fun plainCharge(c: Int): String = when {
        c == 0 -> ""
        kotlin.math.abs(c) == 1 -> if (c > 0) "+" else "-"
        else -> "^${kotlin.math.abs(c)}${if (c > 0) "+" else "-"}"
    }

    /** Okur ve denkleştirir; katsayılar yazıldıysa denetler. Hata [ChemException]. */
    fun solve(text: String): Result {
        val p = parse(text)
        val all = p.left + p.right
        val given = all.any { it.coef != null }
        if (given) {
            val coefs = all.map { it.coef ?: 1 }
            val r = Result(p, coefs, true)
            val bad = r.atomTable().firstOrNull { it.second != it.third }
            if (bad != null) throw ChemException(unbalanced(text, r, bad.first, "${bad.second}/${bad.third}"))
            val charge = chargeSums(p, coefs)
            if (charge.first != charge.second) throw ChemException(unbalanced(text, r, "±", "${charge.first}/${charge.second}"))
            return r
        }
        val coefs = balance(p) ?: throw ChemException(ChemError(ChemError.Code.CANNOT_BALANCE, pos = 0, end = text.length))
        return Result(p, coefs, false)
    }

    fun trySolve(text: String): Pair<Result?, ChemError?> = try { solve(text) to null } catch (e: ChemException) { null to e.error }

    private fun chargeSums(p: Parsed, coefs: List<Int>): Pair<Int, Int> =
        p.left.indices.sumOf { coefs[it] * p.left[it].charge } to p.right.indices.sumOf { coefs[p.left.size + it] * p.right[it].charge }

    private fun unbalanced(text: String, r: Result, el: String, detail: String): ChemError {
        val fixed = balance(r.parsed)?.let { Result(r.parsed, it, false).text() }
        return ChemError(ChemError.Code.UNBALANCED, el, 0, text.length, hint = fixed ?: "", detail = detail)
    }

    // ------------------------------------------------------------------ okuma

    fun parse(text: String): Parsed {
        val t = text.trim()
        if (t.isEmpty()) throw ChemException(ChemError(ChemError.Code.EMPTY))
        var arrowAt = -1; var arrow = ""
        for (a in ARROWS) {
            val i = t.indexOf(a)
            if (i >= 0 && (arrowAt < 0 || i < arrowAt)) { arrowAt = i; arrow = a }
        }
        if (arrowAt < 0) throw ChemException(ChemError(ChemError.Code.NO_ARROW, pos = t.length, end = t.length))
        var rightStart = arrowAt + arrow.length
        var condition: String? = null
        if (rightStart < t.length && t[rightStart] == '[') {
            val close = t.indexOf(']', rightStart)
            if (close < 0) throw ChemException(ChemError(ChemError.Code.PARENTHESIS, pos = rightStart, end = rightStart + 1))
            condition = t.substring(rightStart + 1, close).trim().ifEmpty { null }
            rightStart = close + 1
        }
        val left = side(t, 0, arrowAt)
        val right = side(t, rightStart, t.length)
        if (left.isEmpty() || right.isEmpty()) throw ChemException(ChemError(ChemError.Code.SYNTAX, pos = if (left.isEmpty()) 0 else t.length, end = t.length))
        val eq = if (arrow == "<=>" || arrow == "⇌" || arrow == "<->") "⇌" else "→"
        return Parsed(left, right, eq, condition)
    }

    /** Bir tarafın türleri: " + " ile ayrılır (yükteki "+" bölmez). */
    private fun side(t: String, from: Int, to: Int): List<Species> {
        val out = ArrayList<Species>()
        var start = from
        var i = from
        while (i <= to) {
            val sep = i == to || (t[i] == '+' && isSeparator(t, i, from, to))
            if (sep) {
                val raw = t.substring(start, i)
                if (raw.isNotBlank()) {
                    val lead = raw.length - raw.trimStart().length
                    out += species(raw.trim(), start + lead)
                } else if (i != to || out.isNotEmpty()) throw ChemException(ChemError(ChemError.Code.SYNTAX, pos = i, end = i + 1))
                start = i + 1
            }
            i++
        }
        return out
    }

    /**
     * "+" tür ayırıcı mı, yoksa yük mü? Önünde boşluk ya da başka bir yük işareti varsa ayırıcı; "^" sonrası ve ardından
     * boşluk/son geliyorsa yük ("Na+ + Cl-"); bitişik yazımda ("CH4+O2") ayırıcı.
     */
    private fun isSeparator(t: String, i: Int, from: Int, to: Int): Boolean {
        val before = if (i > from) t[i - 1] else ' '
        val after = if (i + 1 < to) t[i + 1] else ' '
        return when {
            before.isWhitespace() -> true
            before == '+' || before == '-' -> true
            before == '^' -> false
            after.isWhitespace() -> false
            else -> true
        }
    }

    private val SUPER_DIGITS = "⁰¹²³⁴⁵⁶⁷⁸⁹"

    private fun species(raw0: String, pos: Int): Species {
        var raw = raw0
        // katsayı
        var k = 0
        while (k < raw.length && raw[k].isDigit()) k++
        val coef = if (k > 0) raw.substring(0, k).toIntOrNull()?.takeIf { it > 0 } ?: throw ChemException(ChemError(ChemError.Code.SYNTAX, pos = pos, end = pos + k)) else null
        raw = raw.substring(k).trimStart()
        val bodyPos = pos + (raw0.length - raw.length)
        // hal
        var state: String? = null
        val st = Regex("\\(([a-zA-Z]+)\\)$").find(raw)
        if (st != null && st.groupValues[1].lowercase() in STATES) { state = st.groupValues[1].lowercase(); raw = raw.substring(0, st.range.first).trimEnd() }
        // yük
        var charge = 0
        var f = raw
        val sup = f.takeLastWhile { it in SUPER_DIGITS || it == '⁺' || it == '⁻' }
        if (sup.isNotEmpty() && (sup.last() == '⁺' || sup.last() == '⁻')) {
            val n = sup.dropLast(1).map { SUPER_DIGITS.indexOf(it) }.fold(0) { a, d -> a * 10 + d }.takeIf { it > 0 } ?: 1
            charge = if (sup.last() == '⁺') n else -n
            f = f.dropLast(sup.length)
        } else {
            val m = Regex("\\^?(\\d*)([+-])$").find(f)
            if (m != null) {
                val digits = m.groupValues[1]
                val hasCaret = m.value.startsWith("^")
                // "Fe3+" → Fe, 3+; "SO42-" → SO4, 2- (yalnız son rakam); "^" varsa bütün rakamlar
                val mag = when {
                    digits.isEmpty() -> 1
                    hasCaret -> digits.toInt()
                    else -> digits.last() - '0'
                }
                val cut = if (hasCaret || digits.isEmpty()) m.range.first else m.range.last - 1
                charge = if (m.groupValues[2] == "+") mag else -mag
                f = f.substring(0, cut)
            }
        }
        if (f.isEmpty()) throw ChemException(ChemError(ChemError.Code.SYNTAX, pos = bodyPos, end = pos + raw0.length))
        val counts = if (f == "e") emptyMap() else countAtoms(f, bodyPos)
        if (f == "e" && charge == 0) charge = -1
        return Species(coef, f, charge, state, counts, bodyPos, pos + raw0.length)
    }

    /** Formüldeki atom sayıları: parantez, köşeli parantez ve kristal suyu ("·5H2O"). */
    fun countAtoms(f: String, pos: Int = 0): Map<String, Int> {
        val parts = f.split('·', '*', '•')
        val total = HashMap<String, Int>()
        var off = 0
        for (part in parts) {
            var k = 0
            while (k < part.length && part[k].isDigit()) k++
            val mult = if (k > 0) part.substring(0, k).toInt() else 1
            val m = group(part, k, pos + off)
            for ((e, n) in m.first) total[e] = (total[e] ?: 0) + n * mult
            if (m.second != part.length) throw ChemException(ChemError(ChemError.Code.PARENTHESIS, pos = pos + off + m.second, end = pos + off + m.second + 1))
            off += part.length + 1
        }
        if (total.isEmpty()) throw ChemException(ChemError(ChemError.Code.SYNTAX, pos = pos, end = pos + f.length))
        return total
    }

    private fun group(s: String, start: Int, pos: Int): Pair<Map<String, Int>, Int> {
        val out = HashMap<String, Int>()
        var i = start
        fun num(): Int {
            var j = i
            while (j < s.length && s[j].isDigit()) j++
            val n = if (j > i) s.substring(i, j).toInt() else 1
            i = j
            return n
        }
        while (i < s.length) {
            val c = s[i]
            when {
                c == '(' || c == '[' -> {
                    val (inner, end) = group(s, i + 1, pos)
                    if (end >= s.length || s[end] != (if (c == '(') ')' else ']')) throw ChemException(ChemError(ChemError.Code.PARENTHESIS, pos = pos + i, end = pos + i + 1))
                    i = end + 1
                    val n = num()
                    for ((e, k) in inner) out[e] = (out[e] ?: 0) + k * n
                }
                c == ')' || c == ']' -> return out to i
                c.isUpperCase() -> {
                    var el = c.toString()
                    if (i + 1 < s.length && s[i + 1].isLowerCase()) el += s[i + 1]
                    if (!Elements.known(el)) {
                        if (el.length == 2 && Elements.known(c.toString())) el = c.toString()
                        else throw ChemException(ChemError(ChemError.Code.UNKNOWN_SYMBOL, el, pos + i, pos + i + el.length, hint = Elements.suggest(el).joinToString("|")))
                    }
                    i += el.length
                    val n = num()
                    out[el] = (out[el] ?: 0) + n
                }
                c.isLowerCase() -> {
                    // "cl", "na" gibi küçük harfle başlayan sembol: "Cl" önerilir
                    val two = if (i + 1 < s.length && s[i + 1].isLowerCase()) "${c.uppercaseChar()}${s[i + 1]}" else c.uppercaseChar().toString()
                    throw ChemException(ChemError(ChemError.Code.UNKNOWN_SYMBOL, s.substring(i, i + two.length), pos + i, pos + i + two.length, hint = two.takeIf { Elements.known(it) } ?: ""))
                }
                else -> throw ChemException(ChemError(ChemError.Code.SYNTAX, pos = pos + i, end = pos + i + 1))
            }
        }
        return out to i
    }

    // ------------------------------------------------------------------ denkleştirme

    /**
     * En küçük pozitif tam sayı katsayılar (kütle ve yük korunumu); çözüm yoksa ya da tek değilse (birbirinden
     * bağımsız iki tepkime) null.
     */
    fun balance(p: Parsed): List<Int>? {
        val all = p.left + p.right
        val n = all.size
        val els = all.flatMap { it.counts.keys }.distinct()
        val rows = ArrayList<Array<Frac>>()
        for (e in els) rows += Array(n) { j -> Frac.of((all[j].counts[e] ?: 0).toLong() * (if (j < p.left.size) 1 else -1)) }
        if (all.any { it.charge != 0 }) rows += Array(n) { j -> Frac.of(all[j].charge.toLong() * (if (j < p.left.size) 1 else -1)) }
        // indirgenmiş satır basamak biçimi
        val m = rows.map { it.copyOf() }.toMutableList()
        val pivots = ArrayList<Int>()
        var r = 0
        for (c in 0 until n) {
            val pr = (r until m.size).firstOrNull { !m[it][c].isZero() } ?: continue
            val tmp = m[pr]; m[pr] = m[r]; m[r] = tmp
            val inv = m[r][c]
            for (j in 0 until n) m[r][j] = m[r][j] / inv
            for (i in m.indices) if (i != r && !m[i][c].isZero()) {
                val f = m[i][c]
                for (j in 0 until n) m[i][j] = m[i][j] - f * m[r][j]
            }
            pivots += c; r++
            if (r == m.size) break
        }
        val free = (0 until n).filter { it !in pivots }
        if (free.size != 1) return null
        val fc = free.single()
        val x = Array(n) { Frac.ZERO }
        x[fc] = Frac.ONE
        for ((i, pc) in pivots.withIndex()) x[pc] = -m[i][fc]
        // tam sayıya çevir
        var lcm = BigInteger.ONE
        for (v in x) lcm = lcm / lcm.gcd(v.d) * v.d
        val ints = x.map { (it.n * (lcm / it.d)) }
        if (ints.any { it.signum() == 0 }) return null
        val sign = ints.first().signum()
        if (ints.any { it.signum() != sign }) return null
        var g = BigInteger.ZERO
        for (v in ints) g = g.gcd(v.abs())
        val out = ints.map { (it.abs() / g) }
        if (out.any { it > BigInteger.valueOf(10_000) }) return null
        return out.map { it.toInt() }
    }

    /** Kesir (BigInteger; payda hep pozitif). */
    private class Frac private constructor(val n: BigInteger, val d: BigInteger) {
        fun isZero() = n.signum() == 0
        operator fun minus(o: Frac) = of(n * o.d - o.n * d, d * o.d)
        operator fun times(o: Frac) = of(n * o.n, d * o.d)
        operator fun div(o: Frac) = of(n * o.d, d * o.n)
        operator fun unaryMinus() = of(-n, d)

        companion object {
            val ZERO = Frac(BigInteger.ZERO, BigInteger.ONE)
            val ONE = Frac(BigInteger.ONE, BigInteger.ONE)
            fun of(v: Long) = Frac(BigInteger.valueOf(v), BigInteger.ONE)
            fun of(n0: BigInteger, d0: BigInteger): Frac {
                var n = n0; var d = d0
                if (d.signum() < 0) { n = -n; d = -d }
                val g = n.gcd(d).takeIf { it.signum() != 0 } ?: BigInteger.ONE
                return Frac(n / g, d / g)
            }
        }
    }
}
