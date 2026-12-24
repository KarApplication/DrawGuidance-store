package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.science.chem.Bond
import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.ChemResult
import com.karapp.drawguidance.content.library.science.chem.Elements
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.library.science.chem.Isomers
import com.karapp.drawguidance.content.library.science.chem.Layout2D
import com.karapp.drawguidance.content.library.science.chem.Molecule
import com.karapp.drawguidance.content.library.science.chem.MoleculeInfo
import com.karapp.drawguidance.content.library.science.chem.MoleculeNames
import com.karapp.drawguidance.content.library.science.chem.Stereo
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * v45 (8) formülden çizilen molekül şekilleri. Formül alanına element/molekül formülü, yarı açık formül ya da
 * SMILES yazılır; molekül yeniden çizilir, köşede formül (ve ad ya da "örnek yapı") yazar. Görünümler:
 * - structural: açık formül (bütün atomlar ve H'ler, ders kitabı biçimi),
 * - condensed: ağır atomlar H'leriyle (CH₃, OH),
 * - skeletal: iskelet (karbonlar köşe, yalnız heteroatomlar yazılı),
 * - 3d: top-çubuk model (VSEPR).
 */

/** Molekül görünümleri (kayıtta saklanan anahtarlar). */
object MolView {
    const val STRUCTURAL = "structural"
    const val CONDENSED = "condensed"
    const val SKELETAL = "skeletal"
    const val BALL = "3d"
    // v64 K13 (Madde 3)
    const val LEWIS = "lewis"
    const val WEDGE = "wedge"
    const val CPK = "cpk"
    const val WIRE = "wire"
    const val NEWMAN = "newman"
    const val FISCHER = "fischer"
    const val HAWORTH = "haworth"
    val all = listOf(STRUCTURAL, CONDENSED, SKELETAL, LEWIS, WEDGE, BALL, CPK, WIRE, NEWMAN, FISCHER, HAWORTH)
    /** v64 K13 yalnız uygun moleküllerde gösterilen izdüşümler. */
    val projections = listOf(NEWMAN, FISCHER, HAWORTH)

    /** v64 K13 açılıp kapanan bilgi katmanları (kayıt anahtarları). */
    const val NUMBERS = "numbers"
    const val GROUPS = "groups"
    const val GEOMETRY = "geometry"
    const val POLARITY = "polarity"
    const val COMPOSITION = "composition"
    const val STEREO = "stereo"
    val layers = listOf(NUMBERS, GROUPS, GEOMETRY, POLARITY, COMPOSITION, STEREO)
}

internal class MoleculeModel(
    id: String,
    title: String,
    private val defaultFormula: String,
    private val defaultView: String,
    w: Float,
    h: Float,
    fit: Fit = Fit.BOX,
    tags: List<String>,
) : ParamModel(id, title, w, h, fit, tags + listOf("molekül", "formül", "kimya")) {
    override val defs = listOf(
        ParamDef("formula", "", "Formül", ParamKind.TEXT, defaultText = defaultFormula),
        ParamDef("view", "", "Görünüm", ParamKind.TEXT, defaultText = defaultView, choices = MolView.all),
        // v64 K13 "Başka yapı": kapalı formülün seçilen yapısı (SMILES); boşsa formülden okunan yapı
        ParamDef(STRUCTURE, "", "Yapı", ParamKind.TEXT, advanced = true),
    ) + MolView.layers.map { ParamDef(it, "", it, ParamKind.TEXT, choices = listOf(it)) } + listOf( // tek seçenekli metin: aç/kapa
        // v64 K13 izdüşüm ayarları
        ParamDef(DIHEDRAL, "φ", "Dönme açısı", ParamKind.ANGLE, 180.0, 0.0, 360.0, 15.0, "°"),
        ParamDef(ANOMER, "", "Anomer", ParamKind.TEXT, defaultText = "beta", choices = listOf("alpha", "beta")),
    )

    /** v64 K13 görünüm bu moleküle uygulanabilir mi. */
    private fun fits(view: String, m: Molecule): Boolean = when (view) {
        MolView.NEWMAN -> MolProject.newman(m) != null
        MolView.FISCHER -> MolProject.fischer(m) != null
        MolView.HAWORTH -> Stereo.form(m)?.ring != null
        else -> true
    }

    private fun view(v: ParamValues): String = v.text("view").takeIf { it in MolView.all } ?: defaultView

    override fun shown(d: ParamDef, v: ParamValues): Boolean = when (d.key) {
        DIHEDRAL -> view(v) == MolView.NEWMAN && result(v)?.let { fits(MolView.NEWMAN, it.mol) } == true
        ANOMER -> view(v) == MolView.HAWORTH && result(v)?.let { fits(MolView.HAWORTH, it.mol) } == true
        // izdüşümlerde atom katmanları çizilmez
        in ATOM_LAYERS -> view(v) !in MolView.projections
        else -> true
    }

    /** v64 K13 (F6) 3B görünümlerde molekül düşey eksende döner. */
    override fun motionPeriod(v: ParamValues): Double? = if (view(v) in SPINNING) SPIN_PERIOD else null

    override fun choicesFor(d: ParamDef, v: ParamValues): List<String> =
        if (d.key != "view") d.choices else result(v)?.mol.let { m -> d.choices.filter { it !in MolView.projections || (m != null && fits(it, m)) } }

    override fun editText(raw: Map<String, String>?): String = values(raw).text("formula")

    /** Formül → okuma sonucu (son okunanlar önbellekte). */
    fun result(formula: String): ChemResult? = cache.getOrPut(formula) { Chem.tryRead(formula).first }

    /** v64 K13 seçilen yapı (kapalı formülü tutuyorsa) ya da formülün okunan yapısı. */
    fun result(v: ParamValues): ChemResult? {
        val base = result(v.text("formula")) ?: return null
        val chosen = v.text(STRUCTURE).ifEmpty { return base }
        val r = cache.getOrPut("=$chosen") { Chem.readSmiles(chosen) }?.takeIf { it.mol.hill() == base.mol.hill() } ?: return base
        val warn = base.warnings - ChemResult.Warning.EXAMPLE_ISOMER + listOfNotNull(ChemResult.Warning.EXAMPLE_ISOMER.takeIf { r.known == null })
        return ChemResult(r.mol, base.input, r.known, r.known == null, base.kind, warn)
    }

    /** v64 K13 kapalı formülle (ya da örnek yapıyla) çizilen molekülün izomerleri; ad, SMILES ve yarı açık formül tek yapıdır. */
    override fun variants(raw: Map<String, String>?): ParamVariants? {
        val v = values(raw)
        val r = result(v) ?: return null
        if (r.kind != ChemResult.Kind.FORMULA) return null
        val list = isomers.getOrPut(r.mol.hill()) { Isomers.of(result(v.text("formula"))!!.mol) }
        if (list.size < 2) return null
        val own = r.mol.signature()
        return ParamVariants(STRUCTURE, list.map { it.smiles to (it.known?.let { k -> MoleculeNames.name(k) } ?: "") }, list.indexOfFirst { it.mol.signature() == own }.coerceAtLeast(0))
    }

    override fun apply(raw: Map<String, String>?, text: String): ParamApply {
        val t = text.trim()
        val (res, err) = Chem.tryRead(t)
        if (res == null) return ParamApply.Failed(ParamError(ParamError.Code.CHEMISTRY, err?.toString() ?: "", chem = err))
        cache[t] = res
        return ParamApply.Ok(raw.orEmpty() - STRUCTURE + ("formula" to t))
    }

    override fun notes(v: ParamValues): List<String> = result(v)?.let { r -> r.warnings.map { it.name } + listOfNotNull("VIEW_NOT_APPLICABLE".takeIf { !fits(view(v), r.mol) }) }.orEmpty()

    override fun label(v: ParamValues): List<String> {
        val f = v.text("formula")
        val r = result(v) ?: return listOf(Chem.pretty(f))
        val hill = Chem.pretty(r.mol.hill())
        val first = Chem.pretty(f).let { if (r.kind == ChemResult.Kind.NAME || textWidth(it, labelSize) > w - 0.06f) hill else it } // v64 K13 sığmayan yazım yerine kapalı formül
        val name = when {
            r.example -> MoleculeNames.sample()
            r.known != null -> MoleculeNames.name(r.known)
            else -> ""
        }
        val second = listOfNotNull(name.ifEmpty { null }, if (hill != first) hill else null, "M = ${num(r.mol.mass(), 2)} g/mol").joinToString(" · ")
        return listOf(first, second)
    }

    override val labelSize: Float get() = 0.07f * min(w, h)

    private val top: Float get() = labelSize * 2.6f + 0.02f

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val r = result(v) ?: result(defaultFormula) ?: return
        val view = view(v).takeIf { fits(it, r.mol) } ?: MolView.STRUCTURAL
        val newman = if (view == MolView.NEWMAN) MolProject.newman(r.mol) else null
        val lead: List<String> = when (view) {
            MolView.NEWMAN -> listOf("φ = ${num(v[DIHEDRAL])}°" + MolProject.conformation(v[DIHEDRAL], newman!!.named).let { if (it.isEmpty()) "" else ": " + MoleculeInfo.name(it) })
            MolView.FISCHER -> listOfNotNull(MolProject.formName(r.mol, null), "* " + MoleculeInfo.name("unspecified")).let { l -> if (MolProject.fischer(r.mol)!!.rows.any { it.free }) l else l.dropLast(1) }
            MolView.HAWORTH -> listOfNotNull(MolProject.formName(r.mol, v.text(ANOMER)))
            else -> emptyList()
        }
        val x = MolExtras(r.mol, v, lead)
        x.drawFooter(b, lb)
        val low = h - 0.04f - x.footer
        when (view) {
            MolView.NEWMAN -> MolProject.drawNewman(b, lb, newman!!, v[DIHEDRAL], w, top, low)
            MolView.FISCHER -> MolProject.drawFischer(b, lb, MolProject.fischer(r.mol)!!, w, top, low)
            MolView.HAWORTH -> MolProject.drawHaworth(b, lb, Stereo.form(r.mol)!!.ring!!, v.text(ANOMER) != "alpha", w, top, low)
            MolView.LEWIS -> draw2D(b, lb, r.mol.explicitH(), MolView.LEWIS, x)
            MolView.WEDGE -> drawWedge(b, lb, r.mol, x)
            MolView.CPK -> drawBall(b, lb, r.mol, x, cpk = true)
            MolView.WIRE -> drawWire(b, lb, r.mol, x)
            MolView.BALL -> drawBall(b, lb, r.mol, x)
            MolView.CONDENSED -> draw2D(b, lb, r.mol, MolView.CONDENSED, x)
            MolView.SKELETAL -> draw2D(b, lb, r.mol, MolView.SKELETAL, x)
            else -> draw2D(b, lb, r.mol.explicitH(), MolView.STRUCTURAL, x)
        }
    }

    // ------------------------------------------------------------------ 2B

    private fun sup(charge: Int): String = when {
        charge == 0 -> ""
        abs(charge) == 1 -> if (charge > 0) "⁺" else "⁻"
        else -> "²³⁴⁵⁶".getOrNull(abs(charge) - 2)?.toString().orEmpty() + (if (charge > 0) "⁺" else "⁻")
    }

    private fun hs(n: Int) = when (n) { 0 -> ""; 1 -> "H"; else -> "H" + "₀₁₂₃₄₅₆₇₈₉"[n] }

    /** Atom yazısı (boşsa yazısız köşe). [left]: H'ler sola yazılır ("H₃C", "HO"). */
    private fun atomText(m: Molecule, i: Int, view: String, left: Boolean): String {
        val a = m.atoms[i]
        val c = sup(a.charge)
        return when (view) {
            MolView.STRUCTURAL, MolView.LEWIS -> a.el + c
            MolView.SKELETAL -> if (a.el == "C" && a.charge == 0 && m.degree(i) > 0) "" else if (left) hs(a.h) + a.el + c else a.el + hs(a.h) + c
            else -> if (left) hs(a.h) + a.el + c else a.el + hs(a.h) + c
        }
    }

    private fun textWidth(s: String, size: Float): Float = s.sumOf { ch -> if (ch in "₀₁₂₃₄₅₆₇₈₉⁺⁻²³") 0.4 else if (ch.isUpperCase()) 0.68 else 0.56 }.toFloat() * size

    private fun draw2D(b: VectorBuilder, lb: Lb, m: Molecule, view: String, x: MolExtras) {
        val full = view == MolView.STRUCTURAL || view == MolView.LEWIS
        val pts = Layout2D.layout(m, crossH = full)
        if (pts.isEmpty()) return
        val minX = pts.minOf { it.x }; val maxX = pts.maxOf { it.x }
        val minY = pts.minOf { it.y }; val maxY = pts.maxOf { it.y }
        val availW = w - 0.08f; val availH = h - top - 0.04f - x.footer
        val pad = if (view == MolView.LEWIS) 1.6 else if (x.annotated) 1.5 else 1.1
        val s = min(min(availW / (maxX - minX + pad), availH / (maxY - minY + pad)), 0.3 * min(w, h).toDouble()).toFloat()
        val ox = 0.04f + (availW - (maxX - minX).toFloat() * s) / 2f
        val oy = top + (availH - (maxY - minY).toFloat() * s) / 2f
        fun at(i: Int) = P(ox + ((pts[i].x - minX) * s).toFloat(), oy + ((maxY - pts[i].y) * s).toFloat())
        val fs = s * (if (full) 0.42f else 0.38f)
        val texts = m.atoms.indices.map { i ->
            val p = at(i)
            val nbs = m.neighbors(i)
            val left = nbs.isNotEmpty() && nbs.all { at(it).x > p.x + 0.01f }
            atomText(m, i, view, left)
        }
        fun gap(i: Int, dx: Float, dy: Float): Float {
            val t = texts[i]
            if (t.isEmpty()) return 0f
            val hw = textWidth(t, fs) / 2f + fs * 0.12f
            val hh = fs * 0.55f
            val ax = abs(dx); val ay = abs(dy)
            return min(if (ax < 1e-6f) 9f else hw / ax, if (ay < 1e-6f) 9f else hh / ay).coerceAtMost(0.45f * s)
        }
        val rings = m.rings()
        x.highlight(b, m, ::at) { s * 0.36f }
        val stereoBonds = stereoBonds(m, pts)
        for (bd in m.bonds) {
            val pa = at(bd.a); val pb = at(bd.b)
            val len = hypot(pb.x - pa.x, pb.y - pa.y)
            if (len < 1e-6f) continue
            val ux = (pb.x - pa.x) / len; val uy = (pb.y - pa.y) / len
            val ga = gap(bd.a, ux, uy); val gb = gap(bd.b, ux, uy)
            val a = P(pa.x + ux * ga, pa.y + uy * ga); val c = P(pb.x - ux * gb, pb.y - uy * gb)
            val nx = -uy; val ny = ux
            val off = s * 0.1f
            val ring = rings.firstOrNull { r -> r.contains(bd.a) && r.contains(bd.b) }
            when (bd.order) {
                1 -> stereoBonds[bd]?.let { (from, up) ->
                    // v64 K13 yapılandırması yazılmış merkezin bağı: dolu ya da kesikli kama (dar uç merkezde)
                    val (s0, s1) = if (from == bd.a) a to c else c to a
                    wedgeBond(b, s0, s1, s * 0.11f, up)
                } ?: b.line(a.x, a.y, c.x, c.y).width(1.3f).tag("bond")
                2 -> if (ring != null) {
                    // halkada: dış çizgi tam, iç çizgi halka merkezine doğru kısaltılmış
                    val cx = ring.map { at(it).x }.average().toFloat(); val cy = ring.map { at(it).y }.average().toFloat()
                    val side = if ((cx - (pa.x + pb.x) / 2f) * nx + (cy - (pa.y + pb.y) / 2f) * ny > 0) 1f else -1f
                    b.line(a.x, a.y, c.x, c.y).width(1.3f).tag("bond")
                    val sx = side * nx * off * 1.4f; val sy = side * ny * off * 1.4f
                    val k = 0.16f * len
                    b.line(a.x + sx + ux * k, a.y + sy + uy * k, c.x + sx - ux * k, c.y + sy - uy * k).width(1.3f).tag("bond")
                } else {
                    b.line(a.x + nx * off, a.y + ny * off, c.x + nx * off, c.y + ny * off).width(1.3f).tag("bond")
                    b.line(a.x - nx * off, a.y - ny * off, c.x - nx * off, c.y - ny * off).width(1.3f).tag("bond")
                }
                else -> {
                    b.line(a.x, a.y, c.x, c.y).width(1.2f).tag("bond")
                    val o3 = off * 1.3f
                    b.line(a.x + nx * o3, a.y + ny * o3, c.x + nx * o3, c.y + ny * o3).width(1.2f).tag("bond")
                    b.line(a.x - nx * o3, a.y - ny * o3, c.x - nx * o3, c.y - ny * o3).width(1.2f).tag("bond")
                }
            }
        }
        for (i in m.atoms.indices) {
            val t = texts[i]
            if (t.isEmpty()) continue
            val p = at(i)
            lb.c(p.x, p.y, t, fs, textColor(m.atoms[i].el)).tag("atom:$i")
        }
        // v64 K13 yalın çiftler (Lewis) ve bilgi yazıları: atomun boş yanlarına
        val free = m.atoms.indices.map { FreeSides(m, it, ::at) }
        fun edge(i: Int, a: Double, extra: Float): P {
            val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
            val t = texts[i]
            val hw = if (t.isEmpty()) 0f else textWidth(t, fs) / 2f; val hh = if (t.isEmpty()) 0f else fs * 0.5f
            val d = min(if (abs(dx) < 1e-6f) 9f else hw / abs(dx), if (abs(dy) < 1e-6f) 9f else hh / abs(dy)) + extra
            val p = at(i)
            return P(p.x + dx * d, p.y + dy * d)
        }
        if (view == MolView.LEWIS) for (i in m.atoms.indices) for (a in free[i].pick(m.lonePairs(i))) {
            val c = edge(i, a, fs * 0.2f)
            val ox2 = (-sin(a) * fs * 0.15).toFloat(); val oy2 = (cos(a) * fs * 0.15).toFloat()
            for (k in listOf(-1f, 1f)) b.circle(c.x + ox2 * k, c.y + oy2 * k, fs * 0.065f).solid("#37474F").width(0.3f).tag("lone:$i")
        }
        x.annotate(lb, m, fs * 0.62f) { i, size -> edge(i, free[i].next(), size * 0.75f) }
    }

    /** v64 K13 2B yerleşimde her kiral merkez için bir bağ: (merkez, öne mi). */
    private fun stereoBonds(m: Molecule, pts: List<Layout2D.Pt>): Map<Bond, Pair<Int, Boolean>> {
        if (m.chiral.isEmpty()) return emptyMap()
        val out = HashMap<Bond, Pair<Int, Boolean>>()
        val rings = m.rings()
        for ((c, l) in m.chiral.entries.sortedBy { it.key }) {
            fun ringBond(n: Int) = rings.any { r -> c in r && n in r }
            val order = l.filter { it >= 0 && m.bondBetween(c, it) !in out }
                .sortedWith(compareBy({ if (ringBond(it)) 1 else 0 }, { if (it in m.chiral) 1 else 0 }, { m.degree(it) }, { it }))
            for (n in order) {
                val v = l.map { if (it < 0) null else doubleArrayOf(pts[it].x - pts[c].x, pts[it].y - pts[c].y, if (it == n) 1.0 else 0.0) }
                val sum = DoubleArray(3); for (d in v) if (d != null) for (k in 0..2) sum[k] += d[k]
                val f = Stereo.sign(v.map { it ?: doubleArrayOf(-sum[0], -sum[1], -1.0) })
                if (abs(f) < 0.05) continue
                out[m.bondBetween(c, n)!!] = c to (f > 0)
                break
            }
        }
        return out
    }

    /** Dolu ([up]) ya da kesikli kama; dar uç [p]. */
    private fun wedgeBond(b: VectorBuilder, p: P, q: P, hw: Float, up: Boolean) {
        val u = unit(q.x - p.x, q.y - p.y)
        if (up) { b.poly(p.x, p.y, q.x - u.y * hw, q.y + u.x * hw, q.x + u.y * hw, q.y - u.x * hw, closed = true).solid("#37474F").width(0.5f).tag("wedge"); return }
        for (k in 0..5) {
            val t = (k + 0.5f) / 6f
            val x = p.x + (q.x - p.x) * t; val y = p.y + (q.y - p.y) * t; val o = hw * t
            b.line(x - u.y * o, y + u.x * o, x + u.y * o, y - u.x * o).width(1.2f).tag("dash")
        }
    }

    private fun textColor(el: String): String? = when (el) { "O" -> "#C62828"; "N" -> "#1565C0"; "S" -> "#9E7C00"; "Cl", "F" -> "#2E7D32"; "Br" -> "#6D4C41"; "P" -> "#E65100"; else -> null }

    /** v64 K13 atomun çevresinde bağlardan (ve önce yerleşenlerden) en uzak yönler. */
    private class FreeSides(m: Molecule, i: Int, at: (Int) -> P) {
        private val taken = ArrayList<Double>()
        init { val p = at(i); for (n in m.neighbors(i)) { val q = at(n); if (hypot(q.x - p.x, q.y - p.y) > 1e-5f) taken += atan2((q.y - p.y).toDouble(), (q.x - p.x).toDouble()) } }

        private fun apart(a: Double, b: Double): Double { val x = abs(a - b) % (2 * PI); return min(x, 2 * PI - x) }

        /** Bilgi yazısı için tek yön. */
        fun next(): Double {
            var best = 0.0; var score = -1.0
            for (d in DIAGONAL) {
                val a = d * PI / 180
                val near = taken.minOfOrNull { apart(a, it) } ?: PI
                if (near > score + 1e-6) { score = near; best = a }
            }
            taken += best
            return best
        }

        /** Birbirinden ve bağlardan en uzak [n] yön (en çok 4 yalın çift; 15° adımla, eşitlikte dik yönler önce). */
        fun pick(n: Int): List<Double> {
            if (n <= 0) return emptyList()
            var best: List<Double> = emptyList(); var score = -1.0
            fun go(from: Int, cur: List<Double>, near: Double) {
                if (near <= score + 1e-6) return
                if (cur.size == n) { score = near; best = cur; return }
                for (k in from until ALL.size) {
                    val a = ALL[k] * PI / 180
                    go(k + 1, cur + a, min(min(near, taken.minOfOrNull { apart(a, it) } ?: PI), cur.minOfOrNull { apart(a, it) } ?: PI))
                }
            }
            go(0, emptyList(), PI + 1)
            taken += best
            return best
        }

        companion object {
            /** Ekran açıları (y aşağı): dik yönler, çaprazlar, sonra 15° adımlar. */
            private val ALL = listOf(-90, 90, 180, 0, -45, 45, -135, 135) + (-165..165 step 15).filter { it % 45 != 0 }
            private val DIAGONAL = listOf(-45, -135, 45, 135, -90, 90, 0, 180) + ALL.drop(8)
        }
    }

    /** v64 K13 bilgi katmanları: vurgu, numara, kısmi yük ve alttaki açıklama satırları. */
    private inner class MolExtras(private val mol: Molecule, v: ParamValues, lead: List<String>) {
        private val on = MolView.layers.filter { v.text(it).isNotEmpty() }.toSet()
        val annotated = MolView.NUMBERS in on || MolView.POLARITY in on || MolView.STEREO in on
        private val size = labelSize * 0.72f
        private val rows: List<List<Triple<String, String?, Float>>>
        val footer: Float
        /** v64 K13 (F6) canlandırmada dönme açısı (durgunken null). */
        val spin: Double? = v.time?.takeIf { motionPeriod(v) != null }?.let { 360 * it / SPIN_PERIOD }

        init {
            val parts = ArrayList<List<Pair<String, String?>>>()
            if (lead.isNotEmpty()) parts += lead.map { it to null }
            if (MolView.GROUPS in on) parts += MoleculeInfo.groups(mol).distinctBy { it.key }.map { "● " + MoleculeInfo.name(it.key) to it.color }
            if (MolView.GEOMETRY in on) {
                val m = mol.explicitH()
                parts += MoleculeInfo.geometries(m, Embed3D.embed(m)).map { "${m.atoms[it.atom].el}: ${MoleculeInfo.name(it.key)}, ${num(it.angle, 1)}°" }.distinct().map { it to null }
            }
            if (MolView.COMPOSITION in on) {
                val tr = MoleculeNames.language == "tr"
                parts += MoleculeInfo.composition(mol).map { (el, p) -> (if (tr) "$el %${num(p, 1)}" else "$el ${num(p, 1)}%") to null }
            }
            if (MolView.STEREO in on && Stereo.centers(mol).any { it !in mol.chiral }) parts += listOf("* " + MoleculeInfo.name("unspecified") to "#AD1457")
            // satırlara sığdır (her katman yeni satırdan başlar)
            val out = ArrayList<List<Triple<String, String?, Float>>>()
            for (p in parts) {
                var row = ArrayList<Triple<String, String?, Float>>(); var used = 0f
                for ((t, c) in p) {
                    val wd = textWidthWide(t)
                    if (row.isNotEmpty() && used + wd > w - 0.08f) { out += row; row = ArrayList(); used = 0f }
                    row += Triple(t, c, wd); used += wd + size
                }
                if (row.isNotEmpty()) out += row
            }
            rows = out.take(MAX_ROWS)
            footer = rows.size * size * 1.35f
        }

        private fun textWidthWide(s: String): Float = s.sumOf { ch -> if (ch >= '\u1100') 1.05 else if (ch == ' ' || ch == ',' || ch == ':' || ch == 'i' || ch == 'l') 0.32 else if (ch.isUpperCase()) 0.72 else 0.58 }.toFloat() * size

        fun drawFooter(b: VectorBuilder, lb: Lb) {
            rows.forEachIndexed { r, row ->
                val y = h - 0.03f - footer + r * size * 1.35f
                var x = 0.04f
                for ((t, c, wd) in row) { lb.t(x, y, t, size, c ?: LABEL_COLOR).tag("info:$r"); x += wd + size }
            }
        }

        fun highlight(b: VectorBuilder, m: Molecule, at: (Int) -> P, radius: (Int) -> Float) {
            if (MolView.GROUPS !in on) return
            for (g in MoleculeInfo.groups(m)) {
                for (bd in m.bonds) if (bd.a in g.atoms && bd.b in g.atoms) {
                    val p = at(bd.a); val q = at(bd.b)
                    if (hypot(q.x - p.x, q.y - p.y) > 1e-5f) b.bar(p.x, p.y, q.x, q.y, min(radius(bd.a), radius(bd.b)) * 0.8f).fill(g.color).noStroke().alpha(0.3f).tag("group:${g.key}")
                }
                for (i in g.atoms) { val p = at(i); b.circle(p.x, p.y, radius(i)).fill(g.color).noStroke().alpha(0.3f).tag("group:${g.key}") }
            }
        }

        fun annotate(lb: Lb, m: Molecule, size: Float, place: (Int, Float) -> P) {
            if (MolView.STEREO in on) {
                val c = m.collapsedH() // ağır atomlar başta kaldığı için indeksler aynıdır (ayrı yazılmış H yoksa)
                if (c.atoms.size == m.atoms.count { it.el != "H" }) {
                    val heavy = m.atoms.indices.filter { m.atoms[it].el != "H" }
                    for (i in Stereo.centers(c)) { val p = place(heavy[i], size); lb.c(p.x, p.y, Stereo.rs(c, i)?.let { "($it)" } ?: "*", size, "#AD1457").tag("stereo:${heavy[i]}") }
                    for (g in c.geo) Stereo.ez(c, g)?.let { t -> val p = place(heavy[g.a], size); lb.c(p.x, p.y, "($t)", size, "#AD1457").tag("stereo:${heavy[g.a]}") }
                }
            }
            if (MolView.POLARITY in on) for (i in m.atoms.indices) {
                val d = MoleculeInfo.partial(m, i)
                if (d != 0) { val p = place(i, size); lb.c(p.x, p.y, if (d < 0) "δ⁻" else "δ⁺", size, if (d < 0) "#C62828" else "#1565C0").tag("delta:$i") }
            }
            if (MolView.NUMBERS in on) {
                var n = 0
                for (i in m.atoms.indices) if (m.atoms[i].el != "H") { n++; val p = place(i, size); lb.c(p.x, p.y, "$n", size, "#7B1FA2").tag("num:$i") }
            }
        }
    }

    // ------------------------------------------------------------------ v64 K13 3B konumlu görünümler

    private fun centered(p: List<Embed3D.V>): List<Embed3D.V> { val n = p.size.toDouble(); val c = Embed3D.V(p.sumOf { it.x } / n, p.sumOf { it.y } / n, p.sumOf { it.z } / n); return p.map { it - c } }

    /** Kutuya sığdırılmış 3B konumlar: [at] ekran yeri, [s] birim. */
    private inner class Placed(m: Molecule, wedge: Boolean, x: MolExtras, rad: List<Double>, cap: Double) {
        val raw = Embed3D.embed(m)
        val p = if (x.spin != null && !wedge) Embed3D.view(centered(raw), 22 + x.spin, 16.0) else if (Embed3D.planar(raw)) raw else if (wedge && m.atoms.size <= 60) flattest(m, raw) else Embed3D.view(raw, 22.0, 16.0)
        // dönerken ölçek değişmesin: bütün tur boyunca en geniş duruş
        private val turn = if (x.spin != null && !wedge) centered(raw).map { hypot(it.x, it.z) to it.y } else null
        private val minX = turn?.let { t -> -t.indices.maxOf { t[it].first + rad[it] } } ?: p.indices.minOf { p[it].x - rad[it] }
        private val maxX = turn?.let { -minX } ?: p.indices.maxOf { p[it].x + rad[it] }
        private val minY = turn?.let { t -> t.indices.minOf { t[it].second * TILT_C - t[it].first * TILT_S - rad[it] } } ?: p.indices.minOf { p[it].y - rad[it] }
        private val maxY = turn?.let { t -> t.indices.maxOf { t[it].second * TILT_C + t[it].first * TILT_S + rad[it] } } ?: p.indices.maxOf { p[it].y + rad[it] }
        private val availW = w - 0.08f
        private val availH = h - top - 0.04f - x.footer
        val s = min(min(availW / (maxX - minX), availH / (maxY - minY)), cap * min(w, h)).toFloat()
        private val ox = 0.04f + (availW - (maxX - minX).toFloat() * s) / 2f
        private val oy = top + (availH - (maxY - minY).toFloat() * s) / 2f
        fun at(i: Int) = P(ox + ((p[i].x - minX) * s).toFloat(), oy + ((maxY - p[i].y) * s).toFloat())
    }

    /** Atomların üst üste binmediği, bağların çoğunun (önce ağır atomlar arası) düzlemde kaldığı bakış açısı. */
    private fun flattest(m: Molecule, raw: List<Embed3D.V>): List<Embed3D.V> {
        var best = raw; var score = -1e9
        for (pitch in listOf(0, 15, -15, 30, -30, 45, -45, 60, -60)) for (yaw in listOf(0, 15, -15, 30, -30, 45, -45, 60, -60, 75, -75, 90)) {
            val p = Embed3D.view(raw, yaw.toDouble(), pitch.toDouble())
            var near = 0.75
            for (i in p.indices) for (j in i + 1 until p.size) near = min(near, hypot(p[i].x - p[j].x, p[i].y - p[j].y))
            var out = 0.0
            for (b in m.bonds) if (abs(p[b.a].z - p[b.b].z) > IN_PLANE * (p[b.a] - p[b.b]).len()) out += if (m.atoms[b.a].el == "H" || m.atoms[b.b].el == "H") 0.03 else 0.12
            val v = near - out - 0.0002 * (abs(pitch) + abs(yaw))
            if (v > score + 1e-9) { score = v; best = p }
        }
        return best
    }

    /** Kama-kesikli gösterim: öne gelen bağ dolu kama, arkaya giden kesikli kama, düzlemdeki düz çizgi. */
    private fun drawWedge(b: VectorBuilder, lb: Lb, mol: Molecule, x: MolExtras) {
        val m = mol.explicitH()
        val pl = Placed(m, true, x, m.atoms.map { if (x.annotated) 0.7 else 0.42 }, 0.3)
        val fs = pl.s * 0.42f
        x.highlight(b, m, pl::at) { pl.s * 0.42f }
        for (bd in m.bonds) {
            // dar uç: komşusu çok olan (merkez) atom
            val flip = m.degree(bd.b) > m.degree(bd.a)
            val i = if (flip) bd.b else bd.a; val j = if (flip) bd.a else bd.b
            val pa = pl.at(i); val pb = pl.at(j)
            val len = hypot(pb.x - pa.x, pb.y - pa.y)
            if (len < 1e-5f) continue
            val ux = (pb.x - pa.x) / len; val uy = (pb.y - pa.y) / len
            val g = min(fs * 0.62f, len * 0.36f)
            val ax = pa.x + ux * g; val ay = pa.y + uy * g; val cx = pb.x - ux * g; val cy = pb.y - uy * g
            val dz = pl.p[j].z - pl.p[i].z
            val real = (pl.p[j] - pl.p[i]).len()
            val hw = pl.s * 0.11f
            when {
                bd.order > 1 -> for (k in 0 until bd.order) {
                    val o = (k - (bd.order - 1) / 2f) * pl.s * 0.14f
                    b.line(ax - uy * o, ay + ux * o, cx - uy * o, cy + ux * o).width(1.3f).tag("bond")
                }
                abs(dz) > IN_PLANE * real -> wedgeBond(b, P(ax, ay), P(cx, cy), hw, dz > 0)
                else -> b.line(ax, ay, cx, cy).width(1.3f).tag("bond")
            }
        }
        for (i in m.atoms.indices.sortedBy { pl.p[it].z }) { val p = pl.at(i); lb.c(p.x, p.y, m.atoms[i].el + sup(m.atoms[i].charge), fs, textColor(m.atoms[i].el)).tag("atom:$i") }
        annotate3D(lb, m, x, pl, fs * 0.6f) { fs * 0.5f }
    }

    private fun annotate3D(lb: Lb, m: Molecule, x: MolExtras, pl: Placed, size: Float, radius: (Int) -> Float) {
        if (!x.annotated) return
        val free = m.atoms.indices.map { FreeSides(m, it, pl::at) }
        x.annotate(lb, m, size) { i, sz ->
            val a = free[i].next(); val p = pl.at(i); val d = radius(i) + sz * (0.6f + 0.35f * abs(cos(a)).toFloat())
            P(p.x + (cos(a) * d).toFloat(), p.y + (sin(a) * d).toFloat())
        }
    }

    /** Tel kafes: her bağın yarısı kendi atomunun renginde. */
    private fun drawWire(b: VectorBuilder, lb: Lb, mol: Molecule, x: MolExtras) {
        val m = mol.explicitH()
        val pl = Placed(m, false, x, m.atoms.map { if (x.annotated) 0.6 else 0.15 }, 0.34)
        fun col(i: Int) = when (m.atoms[i].el) { "H" -> "#90A4AE"; else -> Elements[m.atoms[i].el]?.color ?: "#9E9E9E" }
        x.highlight(b, m, pl::at) { pl.s * 0.3f }
        for (bd in m.bonds.sortedBy { (pl.p[it.a].z + pl.p[it.b].z) / 2 }) {
            val a = pl.at(bd.a); val c = pl.at(bd.b)
            val u = unit(c.x - a.x, c.y - a.y)
            for (k in 0 until bd.order) {
                val o = (k - (bd.order - 1) / 2f) * pl.s * 0.12f
                val mx = (a.x + c.x) / 2f - u.y * o; val my = (a.y + c.y) / 2f + u.x * o
                b.line(a.x - u.y * o, a.y + u.x * o, mx, my).stroke(col(bd.a)).width(2.2f).tag("wire")
                b.line(mx, my, c.x - u.y * o, c.y + u.x * o).stroke(col(bd.b)).width(2.2f).tag("wire")
            }
        }
        // bağsız atom (tek atomlu iyon) nokta
        for (i in m.atoms.indices) if (m.degree(i) == 0) { val p = pl.at(i); b.circle(p.x, p.y, pl.s * 0.12f).solid(col(i)).tag("atom:$i") }
        annotate3D(lb, m, x, pl, pl.s * 0.3f) { pl.s * 0.08f }
    }

    // ------------------------------------------------------------------ 3B top-çubuk

    private fun light(hex: String): Boolean {
        val c = hex.removePrefix("#").toInt(16)
        val r = (c shr 16) and 255; val g = (c shr 8) and 255; val bl = c and 255
        return 0.299 * r + 0.587 * g + 0.114 * bl > 150
    }

    private fun ballR(el: String): Double = 0.2 + 0.3 * (Elements[el]?.radius ?: 0.7)

    /**
     * v64 K13 dolu kürede [i] küresinin görünen kenarı (merkeze göre, Å): komşu kürelerle kesiştiği yerde kesişme eğrisini
     * izler. Küreler ön yüzlerine göre arkadan öne çizildiği için merkez hep görünür.
     */
    private fun cut(p: List<Embed3D.V>, rad: List<Double>, i: Int): List<Pair<Float, Float>> {
        val ri = rad[i]
        val near = p.indices.filter { it != i && p[it].z + rad[it] <= p[i].z + ri && (p[it] - p[i]).len() < ri + rad[it] }
        val n = if (p.size > 80) 36 else 72
        return (0 until n).map { k ->
            val th = 2 * PI * k / n
            var phi = PI / 2
            for (j in near) {
                val d = p[j] - p[i]
                val kk = ((d dot d) + ri * ri - rad[j] * rad[j]) / (2 * ri)
                val a = d.x * cos(th) + d.y * sin(th)
                val big = hypot(a, d.z)
                if (big <= abs(kk)) continue
                val f = atan2(a, d.z) - acos(kk / big)
                if (f > 0 && f < phi) phi = f
            }
            (ri * sin(phi) * cos(th)).toFloat() to (ri * sin(phi) * sin(th)).toFloat()
        }
    }

    /** v64 K13 van der Waals yarıçapı (Å). */
    private fun vdw(el: String): Double = VDW[el] ?: ((Elements[el]?.radius ?: 0.75) + 0.8)

    private fun drawBall(b: VectorBuilder, lb: Lb, mol: Molecule, x: MolExtras, cpk: Boolean = false) {
        val m = mol.explicitH()
        val rad = m.atoms.map { if (cpk) vdw(it.el) else ballR(it.el) }
        val pl = Placed(m, false, x, if (x.annotated) rad.map { it + 0.35 } else rad, 0.34)
        val p = pl.p; val s = pl.s
        val zMax = max(1.0, p.maxOf { abs(it.z) })
        fun at(i: Int) = pl.at(i)
        fun persp(i: Int) = (1 + 0.08 * p[i].z / zMax).toFloat()
        // önce bağlar (uçlar kürelerin içinde kalır), sonra atomlar uzaktan yakına
        x.highlight(b, m, ::at) { (rad[it] * s).toFloat() + s * (if (cpk) 0.1f else 0.16f) }
        if (!cpk) for (bd in m.bonds.sortedBy { (p[it.a].z + p[it.b].z) / 2 }) {
            val a = at(bd.a); val c = at(bd.b)
            val hw = s * 0.07f
            if (bd.order == 1) b.bar(a.x, a.y, c.x, c.y, hw).fill("#B8BEC6").width(0.8f).tag("bond")
            else {
                val u = unit(c.x - a.x, c.y - a.y)
                val k = bd.order
                for (j in 0 until k) {
                    val o = (j - (k - 1) / 2f) * hw * 1.9f
                    b.bar(a.x - u.y * o, a.y + u.x * o, c.x - u.y * o, c.y + u.x * o, hw * 0.6f).fill("#B8BEC6").width(0.7f).tag("bond")
                }
            }
        }
        val order = m.atoms.indices.sortedBy { if (cpk) p[it].z + rad[it] else p[it].z }
        order.forEachIndexed { k, i ->
            val col = Elements[m.atoms[i].el]?.color ?: "#9E9E9E"
            val c = at(i)
            val r = (rad[i] * s * (if (cpk) 1f else persp(i))).toFloat()
            val text = m.atoms[i].el + sup(m.atoms[i].charge)
            if (cpk) {
                val e = cut(p, rad, i)
                b.points(e.map { (dx, dy) -> P(c.x + dx * s, c.y - dy * s) }, closed = true).fill(col).width(1f).tag("atom:$i")
                // parlama ve harf yalnız kesilmemiş ve öndeki kürelerle örtülmeyen yerde
                if (e.indices.all { q -> q * 8 / e.size !in 2..3 || hypot(e[q].first, e[q].second) > 0.7f * rad[i] }) b.shine(c.x, c.y, r)
                val need = 0.42 * rad[i]
                val open = e.all { (dx, dy) -> hypot(dx, dy) > need } &&
                    order.drop(k + 1).none { o -> hypot(p[o].x - p[i].x, p[o].y - p[i].y) < rad[o] + need }
                if (open) lb.c(c.x, c.y + r * 0.04f, text, r * 0.6f, if (light(col)) null else "#FFFFFF")
            } else {
                b.circle(c.x, c.y, r).fill(col).width(1f).tag("atom:$i")
                b.shine(c.x, c.y, r)
                lb.c(c.x, c.y + r * 0.04f, text, r * 0.95f, if (light(col)) null else "#FFFFFF")
            }
        }
        annotate3D(lb, m, x, pl, s * 0.34f) { (rad[it] * s).toFloat() }
    }

    companion object {
        const val DIHEDRAL = "dihedral"
        const val ANOMER = "anomer"
        private val ATOM_LAYERS = setOf(MolView.NUMBERS, MolView.POLARITY, MolView.STEREO)
        private const val MAX_ROWS = 5
        private val SPINNING = setOf(MolView.BALL, MolView.CPK, MolView.WIRE)
        private const val SPIN_PERIOD = 8.0
        private val TILT_C = cos(16 * PI / 180)
        private val TILT_S = sin(16 * PI / 180)
        /** Bağın iki ucunun derinlik farkı / bağ boyu bundan küçükse bağ düzlemde sayılır. */
        private const val IN_PLANE = 0.35
        private val VDW = mapOf("H" to 1.2, "C" to 1.7, "N" to 1.55, "O" to 1.52, "F" to 1.47, "P" to 1.8, "S" to 1.8, "Cl" to 1.75, "Br" to 1.85, "I" to 1.98)

        /** v64 K13 seçilen yapının (SMILES) kayıt anahtarı. */
        const val STRUCTURE = "structure"
        private val isomers: MutableMap<String, List<Isomers.Entry>> = java.util.Collections.synchronizedMap(object : LinkedHashMap<String, List<Isomers.Entry>>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Isomers.Entry>>?) = size > 16
        })
        private val cache: MutableMap<String, ChemResult?> = java.util.Collections.synchronizedMap(object : LinkedHashMap<String, ChemResult?>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ChemResult?>?) = size > 64
        })
    }
}

/** Kimya kategorisindeki formülden çizilen moleküller (eski su/metan/benzen kimlikleri korunur). */
internal object Molecules {
    val water = MoleculeModel("sci.chem.water_molecule", "Su molekülü (H₂O)", "H2O", MolView.BALL, 1.2f, 1f,
        tags = listOf("su", "molekül", "top çubuk", "bağ açısı", "kovalent bağ"))
    val methane = MoleculeModel("sci.chem.methane", "Metan molekülü (CH₄)", "CH4", MolView.BALL, 1f, 1f, Fit.SQUARE,
        tags = listOf("metan", "molekül", "top çubuk", "tetrahedral", "organik", "karbon"))
    val benzene = MoleculeModel("sci.chem.benzene", "Benzen halkası (C₆H₆)", "C6H6", MolView.STRUCTURAL, 1f, 1f, Fit.SQUARE,
        tags = listOf("benzen", "aromatik", "halka", "organik", "kekule"))
    val any2d = MoleculeModel("sci.chem.molecule", "Molekül (formülden)", "C2H5OH", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("molekül", "yapı formülü", "açık formül", "organik", "smiles"))
    val any3d = MoleculeModel("sci.chem.molecule_3d", "Molekül modeli (3B)", "NH3", MolView.BALL, 1.2f, 1f,
        tags = listOf("molekül", "top çubuk", "vsepr", "molekül geometrisi", "3b"))
    val propane = MoleculeModel("sci.chem.org.propane", "Propan (alkan)", "CH3CH2CH3", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("alkan", "propan", "doymuş hidrokarbon", "organik"))
    val ethylene = MoleculeModel("sci.chem.org.ethylene", "Eten (alken)", "CH2=CH2", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("alken", "eten", "etilen", "çift bağ", "organik"))
    val ethanol = MoleculeModel("sci.chem.org.ethanol", "Etanol (alkol)", "CH3CH2OH", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("alkol", "etanol", "hidroksil", "organik"))
    val aceticAcid = MoleculeModel("sci.chem.org.acetic_acid", "Asetik asit (karboksilli asit)", "CH3COOH", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("karboksilli asit", "asetik asit", "sirke", "karboksil", "organik"))
    val phenol = MoleculeModel("sci.chem.org.phenol", "Fenol (benzen türevi)", "C6H5OH", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("benzen türevi", "fenol", "aromatik", "organik"))
    val toluene = MoleculeModel("sci.chem.org.toluene", "Toluen (benzen türevi)", "C6H5CH3", MolView.SKELETAL, 1.2f, 1f,
        tags = listOf("benzen türevi", "toluen", "aromatik", "iskelet formül", "organik"))
    val glycine = MoleculeModel("sci.chem.org.glycine", "Glisin (amino asit)", "NH2CH2COOH", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("amino asit", "glisin", "protein", "biyokimya", "organik"))
    val alanine = MoleculeModel("sci.chem.org.alanine", "Alanin (amino asit)", "CH3CH(NH2)COOH", MolView.STRUCTURAL, 1.4f, 1f,
        tags = listOf("amino asit", "alanin", "protein", "biyokimya", "organik"))
    val glucose = MoleculeModel("sci.chem.org.glucose", "Glikoz (C₆H₁₂O₆)", "C6H12O6", MolView.SKELETAL, 1.2f, 1f,
        tags = listOf("glikoz", "şeker", "karbonhidrat", "monosakkarit", "biyokimya", "organik"))

    val all: List<MoleculeModel> = listOf(water, methane, benzene, any2d, any3d, propane, ethylene, ethanol, aceticAcid, phenol, toluene, glycine, alanine, glucose)
}
