package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.ChemError
import com.karapp.drawguidance.content.library.science.chem.Equation
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.min

/**
 * v64 K11 (fen planı Madde 6) kimyasal denklem şekli. Formül alanına denklem yazılır (`CH4 + O2 -> CO2 + H2O`);
 * katsayı yazılmadıysa denkleştirilir, yazıldıysa denetlenir (kütle ve yük korunumu; denk değilse hangi element,
 * iki taraftaki sayılar ve denk hali öneri olarak). Çizim: katsayılı formüller, hal işaretleri, ok (→ ya da ⇌) ve
 * okun üstünde koşul; altında element sayıları tablosu.
 */
internal object EquationModel : ParamModel(
    "sci.chem.equation", "Kimyasal denklem", 2.4f, 0.8f,
    tags = listOf("denklem", "tepkime", "denkleştirme", "katsayı", "kütlenin korunumu", "kimya", "formül"),
) {
    private const val DEFAULT = "CH4 + O2 -> CO2 + H2O"

    override val defs = listOf(ParamDef("equation", "", "Denklem", ParamKind.TEXT, defaultText = DEFAULT))

    override fun editText(raw: Map<String, String>?): String = values(raw).text("equation")

    private val cache = object : LinkedHashMap<String, Equation.Result?>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Equation.Result?>?) = size > 32
    }

    fun result(text: String): Equation.Result? = synchronized(cache) { cache.getOrPut(text) { Equation.trySolve(text).first } }

    override fun apply(raw: Map<String, String>?, text: String): ParamApply {
        val t = text.trim()
        val (res, err) = Equation.trySolve(t)
        if (res == null) return ParamApply.Failed(ParamError(ParamError.Code.CHEMISTRY, err?.toString() ?: "", chem = err ?: ChemError(ChemError.Code.SYNTAX)))
        synchronized(cache) { cache[t] = res }
        return ParamApply.Ok(raw.orEmpty() + ("equation" to t))
    }

    override fun label(v: ParamValues): List<String> = emptyList()

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val r = result(v.text("equation")) ?: result(DEFAULT) ?: return
        // parçalar: (yazı, hal) ve ok
        data class Tok(val text: String, val state: String?, val arrow: Boolean = false)
        val toks = ArrayList<Tok>()
        fun side(list: List<Equation.Species>, off: Int) = list.forEachIndexed { i, s ->
            if (i > 0) toks += Tok("+", null)
            val c = r.coefs[off + i]
            toks += Tok((if (c == 1) "" else "$c") + s.pretty(), s.state)
        }
        side(r.left, 0)
        toks += Tok("", null, arrow = true)
        side(r.right, r.left.size)
        val gap = 0.18f; val arrowLen = 1.6f; val stateScale = 0.55f
        fun unitWidth(t: Tok) = if (t.arrow) arrowLen else lb.width(t.text, 1f) + (t.state?.let { lb.width("($it)", stateScale) } ?: 0f)
        val total = toks.sumOf { unitWidth(it).toDouble() }.toFloat() + gap * (toks.size - 1)
        val size = min(0.2f, (w - 0.12f) / total)
        val y = 0.34f
        var x = (w - total * size) / 2f
        for (t in toks) {
            val tw = unitWidth(t) * size
            if (t.arrow) {
                if (r.parsed.arrow == "⇌") {
                    b.line(x, y - size * 0.12f, x + tw, y - size * 0.12f).width(1.2f).tag("arrow")
                    b.line(x + tw, y - size * 0.12f, x + tw - size * 0.25f, y - size * 0.3f).width(1.2f)
                    b.line(x, y + size * 0.12f, x + tw, y + size * 0.12f).width(1.2f)
                    b.line(x, y + size * 0.12f, x + size * 0.25f, y + size * 0.3f).width(1.2f)
                } else b.arrow(x, y, x + tw, y, head = size * 0.28f).width(1.3f).tag("arrow")
                r.parsed.condition?.let { lb.c(x + tw / 2f, y - size * 0.6f, it, size * 0.55f).tag("condition") }
            } else {
                val main = lb.width(t.text, size)
                lb.c(x + main / 2f, y, t.text, size).tag(if (t.text == "+") "plus" else "species")
                t.state?.let { lb.c(x + main + lb.width("($it)", size * stateScale) / 2f, y + size * 0.3f, "($it)", size * stateScale, "#607D8B").tag("state") }
            }
            x += tw + gap * size
        }
        // element sayıları: "C 1 = 1 · H 4 = 4 · O 4 = 4"
        val table = r.atomTable().joinToString("   ") { (e, a, c) -> "$e: $a = $c" }
        lb.c(w / 2f, 0.66f, table, min(0.075f, (w - 0.1f) / lb.width(table, 1f)), "#607D8B").tag("atoms")
    }
}
