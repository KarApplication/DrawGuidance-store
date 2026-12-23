package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.PeriodicTable
import com.karapp.drawguidance.content.library.science.chem.PtElement
import com.karapp.drawguidance.content.vector.VectorBuilder

/**
 * v64 K12 (fen planı Madde 5) tam periyodik tablo: 118 hücre; seçilen element, grup ("grup 2", "g2"), periyot
 * ("periyot 3", "p3") ya da blok ("s", "p", "d", "f") vurgulanır, ötekiler soluklaşır. Renk: element türü ya da
 * elektronegatiflik ısı haritası. Tek element seçilince köşede ad, atom numarası, kütle, elektron dizilimi ve EN.
 */
internal object PeriodicTableModel : ParamModel(
    "sci.chem.periodic_table", "Periyodik tablo", 2.0f, 1.3f,
    tags = listOf("periyodik tablo", "element", "grup", "periyot", "blok", "elektronegatiflik", "elektron dizilimi", "kimya"),
) {
    const val KIND = "kind"
    const val EN = "en"

    override val defs = listOf(
        ParamDef("highlight", "", "Vurgu", ParamKind.TEXT, defaultText = ""),
        ParamDef("color", "", "Renk", ParamKind.TEXT, defaultText = KIND, choices = listOf(KIND, EN)),
    )

    override fun editText(raw: Map<String, String>?): String = values(raw).text("highlight")

    /** Vurgu: tek element, grup, periyot ya da blok (boşsa hepsi). */
    sealed class Pick {
        data class One(val e: PtElement) : Pick()
        data class Group(val g: Int) : Pick()
        data class Period(val p: Int) : Pick()
        data class Block(val b: Char) : Pick()
    }

    fun pick(text: String): Pick? {
        val t = text.trim().lowercase(java.util.Locale.ROOT)
        if (t.isEmpty()) return null
        Regex("^(?:g|grup|group|gr)\\s*:?\\s*(\\d{1,2})$").find(t)?.let { m -> m.groupValues[1].toInt().takeIf { it in 1..18 }?.let { return Pick.Group(it) } }
        Regex("^(?:p|periyot|period)\\s*:?\\s*(\\d)$").find(t)?.let { m -> m.groupValues[1].toInt().takeIf { it in 1..7 }?.let { return Pick.Period(it) } }
        Regex("^([spdf])(?:\\s*-?\\s*(?:blok|block))?$").find(t)?.let { return Pick.Block(it.groupValues[1][0]) }
        return PeriodicTable.find(text)?.let { Pick.One(it) }
    }

    private fun lit(p: Pick?, e: PtElement): Boolean = when (p) {
        null -> true
        is Pick.One -> p.e.z == e.z
        is Pick.Group -> PeriodicTable.position(e.z).first == p.g
        is Pick.Period -> PeriodicTable.position(e.z).second == p.p
        is Pick.Block -> PeriodicTable.block(e.z) == p.b
    }

    override fun apply(raw: Map<String, String>?, text: String): ParamApply {
        val t = text.trim()
        if (t.isNotEmpty() && pick(t) == null) return ParamApply.Failed(ParamError(ParamError.Code.NO_MATCH, t))
        return ParamApply.Ok(raw.orEmpty() + ("highlight" to t))
    }

    override fun label(v: ParamValues): List<String> {
        val p = pick(v.text("highlight")) as? Pick.One ?: return emptyList()
        val e = p.e
        val en = PeriodicTable.electronegativity(e.z)
        return listOf(
            "${e.symbol} — ${e.name}",
            "Z = ${e.z}; A = ${num(e.mass, 2)}",
            PeriodicTable.configuration(e.z) + if (en > 0) "; EN = ${num(en, 2)}" else "",
        )
    }
    override val labelRight = true
    override val labelSize = 0.05f

    private const val CW = 0.105f
    private const val X0 = 0.055f
    private const val Y0 = 0.24f

    /** Hücrenin sol üst köşesi. */
    fun cellAt(z: Int): Pair<Float, Float> {
        val (g, p) = PeriodicTable.position(z)
        return if (g == 0) {
            val row = if (p == 6) 0 else 1
            val start = if (p == 6) 57 else 89
            (X0 + (2 + z - start) * CW) to (Y0 + 7.35f * CW + row * CW)
        } else (X0 + (g - 1) * CW) to (Y0 + (p - 1) * CW)
    }

    private fun heat(en: Double): String {
        if (en <= 0) return "#ECEFF1"
        val t = ((en - 0.7) / (3.98 - 0.7)).coerceIn(0.0, 1.0)
        val a = intArrayOf(0xE3, 0xF2, 0xFD); val b = intArrayOf(0xC6, 0x28, 0x28)
        return "#" + (0..2).joinToString("") { i -> "%02X".format((a[i] + (b[i] - a[i]) * t).toInt()) }
    }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val p = pick(v.text("highlight"))
        val mode = v.text("color").takeIf { it == EN } ?: KIND
        for (e in PeriodicTable.all) {
            val (x, y) = cellAt(e.z)
            val on = lit(p, e)
            val fill = if (mode == EN) heat(PeriodicTable.electronegativity(e.z)) else e.kind.color
            val cell = b.rect(x, y, CW * 0.94f, CW * 0.94f).fill(fill).width(if (p is Pick.One && on) 1.8f else 0.5f).tag("cell:${e.z}")
            if (!on) cell.alpha(0.25f)
            lb.t(x + 0.006f, y + 0.004f, e.z.toString(), 0.018f).let { if (!on) it.alpha(0.3f) }
            lb.c(x + CW * 0.47f, y + CW * 0.56f, e.symbol, 0.042f).let { if (!on) it.alpha(0.3f) }
        }
        // grup numaraları ve lantanit/aktinit işaretleri
        for (g in 1..18) lb.c(X0 + (g - 1) * CW + CW * 0.47f, Y0 - 0.025f, g.toString(), 0.022f, "#78909C")
        for (pp in 1..7) lb.c(X0 - 0.03f, Y0 + (pp - 1) * CW + CW * 0.47f, pp.toString(), 0.022f, "#78909C")
        lb.c(X0 + 2 * CW + CW * 0.47f, Y0 + 5 * CW + CW * 0.47f, "*", 0.04f, "#78909C")
        lb.c(X0 + 2 * CW + CW * 0.47f, Y0 + 6 * CW + CW * 0.47f, "**", 0.04f, "#78909C")
        lb.c(X0 + 1 * CW + CW * 0.47f, Y0 + 7.35f * CW + CW * 0.47f, "*", 0.04f, "#78909C")
        lb.c(X0 + 1 * CW + CW * 0.47f, Y0 + 8.35f * CW + CW * 0.47f, "**", 0.04f, "#78909C")
    }
}
