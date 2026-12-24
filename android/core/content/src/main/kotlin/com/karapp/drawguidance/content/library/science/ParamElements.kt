package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.science.chem.PeriodicTable
import com.karapp.drawguidance.content.library.science.chem.PtElement
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.max
import kotlin.math.min

/*
 * v46 (4) yazılan elemente göre yeniden çizilen element şekilleri: periyodik tablo hücresi ve Bohr atom modeli.
 * Formül alanına sembol ("Na"), Türkçe ad ("sodyum"), atom numarası ("11") ya da "Z = 11" yazılır. Kimlikler eski
 * sabit çizimlerle aynıdır; eski kayıtlar varsayılan elementle (karbon hücresi, sodyum atomu) aynı görünür.
 */

internal abstract class ElementModel(id: String, title: String, w: Float, h: Float, fit: Fit, tags: List<String>, private val defaultZ: Int) :
    ParamModel(id, title, w, h, fit, tags + listOf("element", "formül", "kimya")) {
    override val defs = listOf(
        ParamDef("z", "Z", "Atom numarası", ParamKind.INT, default = defaultZ.toDouble(), min = 1.0, max = 118.0, step = 1.0),
        // v64 K12 (Madde 5) iyon yükü ve izotop kütle numarası (0: en yaygın); formülle yazılır ("Na+", "C-14")
        ParamDef("q", "q", "Yük", ParamKind.INT, default = 0.0, min = -4.0, max = 8.0, step = 1.0, advanced = true),
        ParamDef("A", "A", "Kütle numarası", ParamKind.INT, default = 0.0, min = 0.0, max = 300.0, step = 1.0, advanced = true),
    )

    fun element(v: ParamValues): PtElement = PeriodicTable[v.num("z").toInt()] ?: PeriodicTable[defaultZ]!!

    /** v64 K12 iyon yükü. */
    fun charge(v: ParamValues): Int = v.num("q").toInt().coerceAtMost(element(v).z)

    /** v64 K12 kütle numarası (izotop yazılmadıysa en yaygın). */
    fun massNumber(v: ParamValues): Int = v.num("A").toInt().takeIf { it >= element(v).z } ?: element(v).massNumber

    /** v64 K12 iyonun katmanları: katyonda en dış katmandan elektron alınır, anyonda dış katmana eklenir. */
    fun ionShells(v: ParamValues): List<Int> {
        val sh = element(v).shells.toMutableList()
        var q = charge(v)
        if (q < 0) sh[sh.lastIndex] -= q
        while (q > 0 && sh.isNotEmpty()) {
            val take = minOf(q, sh.last())
            sh[sh.lastIndex] -= take; q -= take
            if (sh.last() == 0) sh.removeAt(sh.lastIndex)
        }
        return sh.ifEmpty { listOf(0) }
    }

    /** v64 K12 gösterim: "²³Na⁺", "¹⁴C", "O²⁻". */
    fun pretty(v: ParamValues): String {
        val sup = "⁰¹²³⁴⁵⁶⁷⁸⁹"
        fun up(n: Int) = n.toString().map { sup[it - '0'] }.joinToString("")
        val a = v.num("A").toInt().takeIf { it >= element(v).z }
        val q = charge(v)
        val c = if (q == 0) "" else (if (kotlin.math.abs(q) == 1) "" else up(kotlin.math.abs(q))) + if (q > 0) "⁺" else "⁻"
        return (a?.let { up(it) } ?: "") + element(v).symbol + c
    }

    override fun editText(raw: Map<String, String>?): String {
        val v = values(raw)
        val a = v.num("A").toInt().takeIf { it >= element(v).z }
        val q = charge(v)
        val c = if (q == 0) "" else (if (a != null) "^" else "") + (if (kotlin.math.abs(q) == 1) "" else "${kotlin.math.abs(q)}") + if (q > 0) "+" else "-"
        return element(v).symbol + (a?.let { "-$it" } ?: "") + c
    }

    override fun apply(raw: Map<String, String>?, text: String): ParamApply {
        // "Z = 11" ya da yalın "11", "Na", "sodyum" ("Zn" sembolü atama sayılmaz)
        val t = Regex("^[Zz]\\s*=\\s*(.+)$").find(text.trim())?.groupValues?.get(1) ?: text.trim()
        val e = PeriodicTable.find(t)
        if (e != null) return ParamApply.Ok(withValue(withValue(withValue(raw, "z", e.z.toDouble()), "q", 0.0), "A", 0.0))
        // v64 K12 iyon ve izotop: "Na+", "O2-", "Fe3+", "Fe^3+", "C-14", "¹⁴C", "235U", "Cl-37^-"
        parseIon(t)?.let { (el, a, q) ->
            if (q > el.z) return ParamApply.Failed(ParamError(ParamError.Code.OUT_OF_RANGE, "q", key = "q"))
            if (a != 0 && (a < el.z || a > 300)) return ParamApply.Failed(ParamError(ParamError.Code.OUT_OF_RANGE, "A", key = "A"))
            return ParamApply.Ok(withValue(withValue(withValue(raw, "z", el.z.toDouble()), "q", q.toDouble()), "A", a.toDouble()))
        }
        // "Z = 5 + 6" gibi hesaplı yazım: genel yola bırak
        return super.apply(raw, text)
    }
}

/** v64 K12 iyon/izotop yazımı → (element, kütle numarası (0: yok), yük). */
internal fun parseIon(text: String): Triple<PtElement, Int, Int>? {
    val sup = "⁰¹²³⁴⁵⁶⁷⁸⁹"
    val t = text.trim().map { c -> sup.indexOf(c).takeIf { it >= 0 }?.let { '0' + it } ?: when (c) { '⁺' -> '+'; '⁻' -> '-'; else -> c } }.joinToString("")
    val m = Regex("^(\\d+)?\\s*([\\p{L}\\p{M}]+)\\s*(?:-\\s*(\\d+))?\\s*(\\^?\\d*[+-])?$").find(t) ?: return null
    val el = PeriodicTable.find(m.groupValues[2]) ?: return null
    val a = (m.groupValues[1].ifEmpty { m.groupValues[3] }).toIntOrNull() ?: 0
    val ch = m.groupValues[4].removePrefix("^")
    val q = if (ch.isEmpty()) 0 else (ch.dropLast(1).toIntOrNull() ?: 1) * (if (ch.last() == '+') 1 else -1)
    if (a == 0 && q == 0) return null
    return Triple(el, a, q)
}

/** Periyodik tablo hücresi: atom numarası, sembol, ad, atom kütlesi ve grup rengi. */
internal object PeriodicCellModel : ElementModel(
    "sci.chem.periodic_cell", "Periyodik tablo hücresi", 0.9f, 1f, Fit.BOX,
    listOf("periyodik tablo", "atom numarası", "kütle numarası", "sembol"), defaultZ = 6,
) {
    /** Köşede elementin grubu (hücrenin sağ üstünde). */
    override fun label(v: ParamValues): List<String> = listOf(element(v).kind.title)
    override val labelRight = true
    override val labelSize = 0.045f

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues): Unit = with(b) {
        val e = element(v)
        roundRect(0.05f, 0.1f, 0.8f, 0.85f, 0.04f).fill(e.kind.color).width(1.5f).tag("cell")
        lb.t(0.11f, 0.15f, "${e.z}", 0.12f).tag("z")
        // uzun semboller (Og) ve adlar sığsın
        val symSize = if (e.symbol.length > 1) 0.3f else 0.36f
        lb.c(0.45f, 0.49f, e.symbol, symSize).tag("symbol")
        val nameSize = min(0.1f, 0.62f / max(1, e.name.length) / 0.56f)
        lb.c(0.45f, 0.75f, e.name, nameSize).tag("name")
        val mass = if (e.stable) ParamModel.num(e.mass, 3) else "(${e.massNumber})"
        lb.c(0.45f, 0.87f, mass, 0.085f).tag("mass")
    }
}

/** Bohr atom modeli: çekirdekte proton/nötron sayısı, katmanlarda elektronlar. */
internal object BohrAtomModel : ElementModel(
    "sci.chem.bohr_atom", "Bohr atom modeli", 1f, 1f, Fit.SQUARE,
    listOf("atom", "elektron", "çekirdek", "katman", "yörünge", "proton", "nötron"), defaultZ = 11,
) {
    override fun label(v: ParamValues): List<String> {
        return listOf("${pretty(v)}: ${ionShells(v).joinToString(", ")}")
    }
    override val labelSize = 0.06f

    /** v64 K13 (F6) elektronlar döner: iç katman hızlı; bir turda her katman tam sayıda dolanır. */
    override fun motionPeriod(v: ParamValues): Double? = if (ionShells(v).sum() > 0) 8.0 else null

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues): Unit = with(b) {
        val e = element(v)
        val shells = ionShells(v)
        val c = 0.5f
        val nucR = 0.085f
        val outer = 0.41f
        val gap = (outer - nucR - 0.03f) / shells.size
        val radii = shells.indices.map { nucR + 0.03f + gap * (it + 1) }
        for (r in radii) circle(c, c, r).width(0.9f).tag("shell")
        // çekirdek
        circle(c, c, nucR).fill("#FFCDD2").width(1f).tag("nucleus")
        lb.c(c, c - 0.025f, "${e.z}p", 0.042f, "#C62828")
        lb.c(c, c + 0.03f, "${massNumber(v) - e.z}n", 0.042f, "#455A64")
        // elektronlar: katman başına eşit aralıkla (kalabalık katmanda küçülür)
        for (k in shells.indices) {
            val n = shells[k]
            if (n == 0) continue
            val r = radii[k]
            val turn = v.time?.let { (-360 * it / 8 * (shells.size - k)).toFloat() } ?: 0f
            val er = min(0.022f, (2 * Math.PI.toFloat() * r / n) * 0.32f)
            for (i in 0 until n) {
                val p = onCircle(c, c, r, -90f + 360f * i / n + k * 17f + turn)
                circle(p.x, p.y, er).fill(Sc.BLUE).width(0.6f).tag("electron")
            }
        }
        lb.c(c, 0.96f, e.name, 0.05f)
    }
}
