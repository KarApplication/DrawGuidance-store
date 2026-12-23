package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Atom
import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.ChemError
import com.karapp.drawguidance.content.library.science.chem.Elements
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.library.science.chem.Equation
import com.karapp.drawguidance.content.library.science.chem.Ionic
import com.karapp.drawguidance.content.library.science.chem.Molecule
import com.karapp.drawguidance.content.library.science.chem.MoleculeInfo
import com.karapp.drawguidance.content.vector.P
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

    /** v64 K13 görünümler: formüller, formül + molekül çizimi, iyonik ve net iyonik denklem. */
    const val FORMULAS = "eq_formulas"
    const val STRUCTURES = "eq_structures"
    const val IONIC = "eq_ionic"
    const val NET = "eq_net"

    override val defs = listOf(
        ParamDef("equation", "", "Denklem", ParamKind.TEXT, defaultText = DEFAULT),
        ParamDef("view", "", "Görünüm", ParamKind.TEXT, defaultText = FORMULAS, choices = listOf(FORMULAS, STRUCTURES, IONIC, NET)),
    )

    override fun choicesFor(d: ParamDef, v: ParamValues): List<String> {
        if (d.key != "view") return d.choices
        val r = result(v.text("equation")) ?: return listOf(FORMULAS)
        return d.choices.filter { it == FORMULAS || (it == STRUCTURES && (r.left + r.right).any { s -> molecule(s) != null }) || (it != STRUCTURES && Ionic.of(r) != null) }
    }

    override fun notes(v: ParamValues): List<String> {
        val view = v.text("view")
        if (view != IONIC && view != NET) return emptyList()
        val i = result(v.text("equation"))?.let { Ionic.of(it) } ?: return listOf("EQ_NOT_IONIC")
        return listOfNotNull("EQ_STATES_ASSUMED".takeIf { i.assumed }, "EQ_NO_NET".takeIf { i.noReaction })
    }

    private val molecules = HashMap<String, Molecule?>()

    /** Türün çizilebilen molekülü (yüklü iyon ve okunamayan formülde null). */
    private fun molecule(s: Equation.Species): Molecule? = if (s.formula == "e" || s.charge != 0) null else synchronized(molecules) {
        molecules.getOrPut(s.formula) {
            if (s.counts.size == 1 && s.counts.values.single() == 1) Molecule(mutableListOf(Atom(s.counts.keys.single())))
            else (Ionic.model(s.formula) ?: Chem.tryRead(s.formula).first?.mol)?.explicitH()?.takeIf { it.atoms.size <= 60 }
        }
    }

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
        val view = v.text("view")
        val ionic = if (view == IONIC || view == NET) Ionic.of(r) else null
        fun terms(list: List<Equation.Species>, off: Int) = list.mapIndexed { i, s -> Tok(coef(r.coefs[off + i]) + s.pretty(), s.state) }
        when {
            ionic != null && view == IONIC -> {
                line(b, lb, r, ionic.left.map(::tok), ionic.right.map(::tok), 0.34f)
                footer(lb, spectators(ionic))
            }
            ionic != null && !ionic.noReaction -> {
                line(b, lb, r, ionic.netLeft.map(::tok), ionic.netRight.map(::tok), 0.34f)
                footer(lb, spectators(ionic))
            }
            ionic != null -> { line(b, lb, r, ionic.left.map(::tok), ionic.right.map(::tok), 0.34f); footer(lb, MoleculeInfo.name("nonet")) }
            view == STRUCTURES && drawStructures(b, lb, r) -> footer(lb, atoms(r), 0.74f)
            else -> { line(b, lb, r, terms(r.left, 0), terms(r.right, r.left.size), 0.34f); footer(lb, atoms(r)) }
        }
    }

    private class Tok(val text: String, val state: String?, val arrow: Boolean = false, val color: String? = null)

    private fun coef(c: Int) = if (c == 1) "" else "$c"
    /** Seyirci iyonlar gri. */
    private fun tok(t: Ionic.Term) = Tok(coef(t.coef) + t.pretty(), t.state, color = if (t.spectator) "#9E9E9E" else null)
    private fun spectators(i: Ionic.Result) = if (i.spectators.isEmpty()) "" else MoleculeInfo.name("spectators") + ": " + i.spectators.joinToString(", ") { it.pretty() }
    /** Element sayıları: "C: 1 = 1   H: 4 = 4". */
    private fun atoms(r: Equation.Result) = r.atomTable().joinToString("   ") { (e, a, c) -> "$e: $a = $c" }

    private fun footer(lb: Lb, text: String, y: Float = 0.66f) {
        if (text.isNotEmpty()) lb.c(w / 2f, y, text, min(0.075f, (w - 0.1f) / lb.width(text, 1f)), "#607D8B").tag("atoms")
    }

    private fun arrow(b: VectorBuilder, lb: Lb, r: Equation.Result, x: Float, y: Float, tw: Float, size: Float) {
        if (r.parsed.arrow == "⇌") {
            b.line(x, y - size * 0.12f, x + tw, y - size * 0.12f).width(1.2f).tag("arrow")
            b.line(x + tw, y - size * 0.12f, x + tw - size * 0.25f, y - size * 0.3f).width(1.2f)
            b.line(x, y + size * 0.12f, x + tw, y + size * 0.12f).width(1.2f)
            b.line(x, y + size * 0.12f, x + size * 0.25f, y + size * 0.3f).width(1.2f)
        } else b.arrow(x, y, x + tw, y, head = size * 0.28f).width(1.3f).tag("arrow")
        r.parsed.condition?.let { lb.c(x + tw / 2f, y - size * 0.6f, it, size * 0.55f).tag("condition") }
    }

    /** Tek satır denklem; [y] yüksekliğinde, kutuya sığan en büyük yazıyla. */
    private fun line(b: VectorBuilder, lb: Lb, r: Equation.Result, left: List<Tok>, right: List<Tok>, y: Float) {
        val toks = ArrayList<Tok>()
        fun side(list: List<Tok>) = list.forEachIndexed { i, t -> if (i > 0) toks += Tok("+", null); toks += t }
        side(left); toks += Tok("", null, arrow = true); side(right)
        val gap = 0.18f; val arrowLen = 1.6f; val stateScale = 0.55f
        fun unitWidth(t: Tok) = if (t.arrow) arrowLen else Lb.wide(t.text, 1f) + (t.state?.let { Lb.wide("($it)", stateScale) } ?: 0f)
        fun total(l: List<Tok>) = l.sumOf { unitWidth(it).toDouble() }.toFloat() + gap * (l.size - 1)
        // uzun denklem iki satır: üstte girenler, altta ok ve ürünler
        val at = toks.indexOfFirst { it.arrow }
        val rows = if ((w - 0.12f) / total(toks) >= 0.105f) listOf(toks) else listOf(toks.subList(0, at), toks.subList(at, toks.size))
        val size = min(if (rows.size == 1) 0.2f else 0.15f, (w - 0.12f) / rows.maxOf { total(it) })
        rows.forEachIndexed { k, row ->
            val ry = if (rows.size == 1) y else y + (k * 2 - 1) * 0.13f
            var x = (w - total(row) * size) / 2f
            for (t in row) {
                val tw = unitWidth(t) * size
                if (t.arrow) arrow(b, lb, r, x, ry, tw, size)
                else {
                    // lb.c genişliği kabaca hesaplar: yazı x'ten başlasın diye kendi yarı genişliğiyle kaydırılır
                    lb.c(x + lb.width(t.text, size) / 2f, ry, t.text, size, t.color).tag(if (t.text == "+") "plus" else "species")
                    t.state?.let { val ss = size * stateScale; lb.c(x + Lb.wide(t.text, size) + lb.width("($it)", ss) / 2f, ry + size * 0.3f, "($it)", ss, "#607D8B").tag("state") }
                }
                x += tw + gap * size
            }
        }
    }

    /** Her türün üstünde top-çubuk modeli (hepsi aynı ölçekte), altında katsayılı formül; hiç model yoksa false. */
    private fun drawStructures(b: VectorBuilder, lb: Lb, r: Equation.Result): Boolean {
        val all = r.left + r.right
        val models = all.map { s -> molecule(s)?.let { MiniMolecule(it) } }
        if (models.all { it == null }) return false
        val plus = 0.1f; val arrowW = 0.26f
        val slot = (w - 0.08f - plus * (all.size - 2) - arrowW) / all.size
        val s = models.filterNotNull().minOf { min((slot - 0.02f) / it.width, 0.42f / it.height) }.coerceAtMost(0.09f)
        val size = min(0.13f, all.indices.minOf { i -> (slot - 0.01f) / Lb.wide(coef(r.coefs[i]) + all[i].pretty(), 1f) })
        var x = 0.04f
        val my = 0.27f; val ty = 0.58f
        for (i in all.indices) {
            if (i == r.left.size) { arrow(b, lb, r, x + 0.03f, my, arrowW - 0.06f, 0.13f); x += arrowW }
            else if (i > 0) { lb.c(x + plus / 2f, my, "+", 0.12f).tag("plus"); x += plus }
            models[i]?.draw(b, lb, x + slot / 2f, my, s)
            val t = coef(r.coefs[i]) + all[i].pretty()
            lb.c(x + (slot - Lb.wide(t, size) + lb.width(t, size)) / 2f, ty, t, size).tag("species")
            x += slot
        }
        return true
    }
}

/** v64 K13 verilen merkez ve ölçekle küçük top-çubuk modeli (denklemde, bütün türler aynı ölçekte). */
internal class MiniMolecule(private val m: Molecule) {
    private val rad = m.atoms.map { 0.2 + 0.3 * (Elements[it.el]?.radius ?: 0.7) }
    private val p = Embed3D.embed(m).let { pack(if (Embed3D.planar(it)) it else Embed3D.view(it, 22.0, 16.0)) }

    /** Ayrı parçalar (iyonlar) yan yana sıkışık dizilir; üçten çoksa iki sıra. */
    private fun pack(q: List<Embed3D.V>): List<Embed3D.V> {
        val parts = m.components()
        if (parts.size < 2) return q
        val out = q.toMutableList()
        val perRow = if (parts.size > 3) (parts.size + 1) / 2 else parts.size
        parts.chunked(perRow).forEachIndexed { r, row ->
            var x = 0.0
            for (c in row) {
                val x0 = c.minOf { q[it].x - rad[it] }; val x1 = c.maxOf { q[it].x + rad[it] }
                val my = (c.minOf { q[it].y - rad[it] } + c.maxOf { q[it].y + rad[it] }) / 2
                for (i in c) out[i] = Embed3D.V(q[i].x - x0 + x + (if (r % 2 == 1) 0.35 else 0.0), q[i].y - my - r * 1.5, q[i].z)
                x += x1 - x0 + 0.1
            }
        }
        return out
    }
    private val x0 = p.indices.minOf { p[it].x - rad[it] }; private val x1 = p.indices.maxOf { p[it].x + rad[it] }
    private val y0 = p.indices.minOf { p[it].y - rad[it] }; private val y1 = p.indices.maxOf { p[it].y + rad[it] }
    val width: Float get() = (x1 - x0).toFloat()
    val height: Float get() = (y1 - y0).toFloat()

    fun draw(b: VectorBuilder, lb: Lb, cx: Float, cy: Float, s: Float) {
        fun at(i: Int) = P(cx + ((p[i].x - (x0 + x1) / 2) * s).toFloat(), cy - ((p[i].y - (y0 + y1) / 2) * s).toFloat())
        for (bd in m.bonds.sortedBy { (p[it.a].z + p[it.b].z) / 2 }) {
            val a = at(bd.a); val c = at(bd.b); val u = unit(c.x - a.x, c.y - a.y)
            for (j in 0 until bd.order) {
                val o = (j - (bd.order - 1) / 2f) * s * 0.14f
                b.bar(a.x - u.y * o, a.y + u.x * o, c.x - u.y * o, c.y + u.x * o, s * (if (bd.order == 1) 0.07f else 0.045f)).fill("#B8BEC6").width(0.6f).tag("bond")
            }
        }
        for (i in m.atoms.indices.sortedBy { p[it].z }) {
            val c = at(i); val r = (rad[i] * s).toFloat(); val col = Elements[m.atoms[i].el]?.color ?: "#9E9E9E"
            b.circle(c.x, c.y, r).fill(col).width(0.8f).tag("atom:$i")
            val v = col.drop(1).toInt(16)
            val light = 0.299 * ((v shr 16) and 255) + 0.587 * ((v shr 8) and 255) + 0.114 * (v and 255) > 150
            lb.c(c.x, c.y + r * 0.04f, m.atoms[i].el, r * 0.95f, if (light) null else "#FFFFFF").tag("atomText")
        }
    }
}
