package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.IMPLICIT_H
import com.karapp.drawguidance.content.library.science.chem.Molecule
import com.karapp.drawguidance.content.library.science.chem.MoleculeInfo
import com.karapp.drawguidance.content.library.science.chem.MoleculeNames
import com.karapp.drawguidance.content.library.science.chem.KnownMolecules
import com.karapp.drawguidance.content.library.science.chem.Stereo
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * v64 K13 (fen planı Madde 3) izdüşümler: Newman (C–C bağı boyunca), Fischer (açık zincir), Haworth (şeker halkası).
 * iOS `MoleculeProjections.swift` aynı çizimi yapar.
 */

/** Newman izdüşümünün verisi: bağ, ön/arka sübstitüentler (bakana göre saat yönünde; ilki en büyük grup). */
internal class Newman(val front: List<String>, val back: List<String>, val named: Boolean)

/** Fischer: üstten alta zincir; [rows] iç karbonların (sol, sağ) yazıları; [free] yapılandırması belirtilmemiş merkez. */
internal class Fischer(val topText: String, val bottomText: String, val rows: List<Row>) {
    class Row(val left: String, val right: String, val doubled: Boolean, val free: Boolean)
}

internal object MolProject {
    private fun subs(n: Int) = Chem.pretty("X$n").drop(1)

    /** [start]'tan başlayan dalın kısa yazısı ("CH₃", "OH", "COOH", "C₂H₅"); [left]: bağlanan atom sağda ("HO", "H₂N"). */
    fun group(m: Molecule, start: Int, without: Set<Int>, left: Boolean = false): String {
        if (start == IMPLICIT_H) return "H"
        val part = LinkedHashSet<Int>().apply { add(start) }
        val q = ArrayDeque<Int>().apply { add(start) }
        while (q.isNotEmpty()) for (y in m.neighbors(q.removeFirst())) if (y !in without && part.add(y)) q.add(y)
        val a = m.atoms[start]
        fun h(n: Int) = if (n == 0) "" else "H" + if (n > 1) subs(n) else ""
        if (part.size == 1) return if (left && a.h > 0) h(a.h) + a.el else a.el + h(a.h)
        val el = part.groupingBy { m.atoms[it].el }.eachCount()
        val hs = part.sumOf { m.atoms[it].h }
        val o = part.filter { m.atoms[it].el == "O" }
        if (a.el == "C" && el.size == 2 && el["C"] == 1) {
            if (o.size == 2 && a.h == 0 && hs == 1) return if (left) "HOOC" else "COOH"
            if (o.size == 1 && a.h == 1 && hs == 1) return if (left) "OHC" else "CHO"
            if (o.size == 1 && a.h == 2 && hs == 3) return if (left) "HOH₂C" else "CH₂OH"
        }
        val counts = LinkedHashMap<String, Int>(el); if (hs > 0) counts["H"] = (counts["H"] ?: 0) + hs
        return Chem.pretty(Chem.hill(counts))
    }

    // ------------------------------------------------------------------ Newman

    private fun sp3(m: Molecule, i: Int) = m.atoms[i].el == "C" && m.neighbors(i).size + m.atoms[i].h == 4

    fun newman(m: Molecule): Newman? {
        val inRing = m.rings().flatMap { r -> r.indices.map { setOf(r[it], r[(it + 1) % r.size]) } }.toSet()
        // en çok sübstitüentli, sonra zincirin ortasındaki C–C bağı
        val bond = m.bonds.filter { it.order == 1 && sp3(m, it.a) && sp3(m, it.b) && setOf(it.a, it.b) !in inRing }
            .maxByOrNull { b -> 1000 * min(m.degree(b.a), m.degree(b.b)) + min(Stereo.fragment(m, b.a, b.b).size, Stereo.fragment(m, b.b, b.a).size) } ?: return null
        val f = min(bond.a, bond.b); val b = bond.other(f)
        fun side(c: Int, other: Int, viewerOnOther: Boolean): List<Int> {
            val l = Stereo.ccwFrom(m, c, other) ?: (m.neighbors(c).filter { it != other } + List(m.atoms[c].h) { IMPLICIT_H })
            // ön atoma bakılan yön, bağın karşısındadır: tersten görülen sıra saat yönündedir
            val cw = if (viewerOnOther) l.reversed() else l
            val big = cw.indices.maxByOrNull { k -> weight(m, cw[k], c) } ?: 0
            return List(3) { cw[(big + it) % 3] }
        }
        val fs = side(f, b, false); val bs = side(b, f, true)
        val named = weight(m, fs[0], f) > 1 && weight(m, bs[0], b) > 1
        return Newman(fs.mapIndexed { k, n -> group(m, n, setOf(f), left = k == 2) }, bs.map { group(m, it, setOf(b)) }, named)
    }

    private fun weight(m: Molecule, n: Int, c: Int): Int = if (n == IMPLICIT_H) 1 else Stereo.fragment(m, n, c).sumOf { (KnownZ[m.atoms[it].el] ?: 30) + m.atoms[it].h }
    private val KnownZ = mapOf("H" to 1, "C" to 6, "N" to 7, "O" to 8, "F" to 9, "P" to 15, "S" to 16, "Cl" to 17, "Br" to 35, "I" to 53)

    /** [deg] açısındaki konformasyonun ad anahtarı (ara açılarda boş). */
    fun conformation(deg: Double, named: Boolean): String {
        val d = ((deg % 360) + 360) % 360
        return when {
            abs(d % 120) < 1 || abs(d % 120 - 120) < 1 -> "eclipsed"
            abs(d % 120 - 60) >= 1 -> ""
            !named -> "staggered"
            abs(d - 180) < 1 -> "anti"
            else -> "gauche"
        }
    }

    fun drawNewman(b: VectorBuilder, lb: Lb, n: Newman, deg: Double, w: Float, top: Float, bottom: Float) {
        val hh = bottom - top
        val cx = w / 2f; val cy = top + hh / 2f
        val r = min(hh, w * 0.8f) * 0.2f
        val fs = r * 0.46f
        // çakışık durumda arka çizgiler görünsün diye birkaç derece kaydırılır
        val near = ((deg % 120) + 120) % 120
        val shown = deg + if (near < 18) 18 - near else if (near > 102) -(near - 102) else 0.0
        fun dir(d: Double) = P(sin(d * PI / 180).toFloat(), -cos(d * PI / 180).toFloat())
        fun put(s: String, d: Double, dist: Float, tag: String) { val u = dir(d); lb.c(cx + u.x * dist * 1.12f, cy + u.y * dist, s, fs).tag(tag) }
        for (k in 0..2) {
            val d = shown + 120.0 * k; val u = dir(d)
            b.line(cx + u.x * r, cy + u.y * r, cx + u.x * r * 1.5f, cy + u.y * r * 1.5f).width(1.3f).tag("back")
            put(n.back[k], d, r * 1.86f, "backText:$k")
        }
        b.circle(cx, cy, r).fill("#ECEFF1").width(1.3f).tag("ring")
        for (k in 0..2) {
            val d = 120.0 * k; val u = dir(d)
            b.line(cx, cy, cx + u.x * r * 1.62f, cy + u.y * r * 1.62f).width(1.6f).tag("front")
            put(n.front[k], d, r * 1.98f, "frontText:$k")
        }
        b.circle(cx, cy, r * 0.06f).solid("#263238").tag("eye")
    }

    // ------------------------------------------------------------------ Fischer

    fun fischer(mol: Molecule): Fischer? {
        val m = Stereo.form(mol)?.molecule ?: mol
        if (m.components().size != 1) return null
        val cs = m.atoms.indices.filter { m.atoms[it].el == "C" }
        fun chain(i: Int) = m.neighbors(i).filter { m.atoms[it].el == "C" }
        fun oxid(i: Int) = m.bondsOf(i).filter { m.atoms[it.other(i)].el != "C" }.sumOf { it.order }
        val ringAtoms = m.rings().flatten().toSet()
        // en uzun karbon zinciri; eşitlikte iç karbonlarında en çok heteroatom, sonra en çok yükseltgenmiş uç üstte
        var best: List<Int>? = null
        fun better(a: List<Int>, b: List<Int>): Boolean {
            fun het(p: List<Int>) = p.drop(1).dropLast(1).count { oxid(it) > 0 }
            if (het(a) != het(b)) return het(a) > het(b)
            if (a.size != b.size) return a.size > b.size
            for (k in a.indices) { val d = oxid(a[k]) - oxid(b[k]); if (d != 0) return d > 0 }
            return false
        }
        fun walk(path: List<Int>) {
            if (path.size >= 3 && (best == null || better(path, best!!))) best = path
            for (n in chain(path.last())) if (n !in path && n !in ringAtoms) walk(path + n)
        }
        for (c in cs) if (c !in ringAtoms) walk(listOf(c))
        val p = best ?: return null
        val inner = p.drop(1).dropLast(1)
        if (inner.any { c -> m.bondsOf(c).any { it.other(c) in p && it.order != 1 } }) return null
        if (inner.none { sp3(m, it) && oxid(it) > 0 } || p.size > 10) return null
        val centers = Stereo.centers(m).toSet()
        val rows = inner.mapIndexed { k, c ->
            val up = p[k]; val down = p[k + 2]
            val s = m.neighbors(c).filter { it != up && it != down } + List(m.atoms[c].h) { IMPLICIT_H }
            if (s.size == 1) {
                val o = s[0]
                return@mapIndexed Fischer.Row("", if (m.bondBetween(c, o)?.order == 2) m.atoms[o].el else group(m, o, setOf(c)), m.bondBetween(c, o)?.order == 2, false)
            }
            // yatay bağlar bakana doğru, dikeyler arkaya; belirtilmemişse heteroatom sağda
            val ri = s.indices.maxByOrNull { k -> weight(m, s[k], c) + if (s[k] != IMPLICIT_H && m.atoms[s[k]].el != "C") 1000 else 0 }!!
            var right = s[ri]
            var left = s[1 - ri]
            m.chiral[c]?.let { l ->
                val at = mapOf(up to doubleArrayOf(0.0, 1.0, -1.0), down to doubleArrayOf(0.0, -1.0, -1.0), left to doubleArrayOf(-1.0, 0.0, 1.0), right to doubleArrayOf(1.0, 0.0, 1.0))
                if (Stereo.sign(l.map { at.getValue(it) }) < 0) { val t = left; left = right; right = t }
            }
            Fischer.Row(group(m, left, setOf(c), left = true), group(m, right, setOf(c)), false, c in centers && c !in m.chiral)
        }
        return Fischer(group(m, p.first(), setOf(p[1])), group(m, p.last(), setOf(p[p.size - 2])), rows)
    }

    fun drawFischer(b: VectorBuilder, lb: Lb, f: Fischer, w: Float, top: Float, bottom: Float) {
        val n = f.rows.size
        val step = min((bottom - top) / (n + 1.6f), w * 0.2f)
        val fs = min(step * 0.42f, w * 0.075f)
        val cx = w / 2f
        val y0 = (top + bottom) / 2f - step * (n + 1) / 2f
        val arm = step * 0.72f
        lb.c(cx, y0 + step * 0.1f, f.topText, fs).tag("end:0")
        lb.c(cx, y0 + step * (n + 1) - step * 0.1f, f.bottomText, fs).tag("end:1")
        b.line(cx, y0 + step * 0.1f + fs * 0.62f, cx, y0 + step * (n + 1) - step * 0.1f - fs * 0.62f).width(1.4f).tag("spine")
        f.rows.forEachIndexed { k, r ->
            val y = y0 + step * (k + 1)
            if (r.doubled) {
                for (o in listOf(-1f, 1f)) b.line(cx, y + o * step * 0.05f, cx + arm, y + o * step * 0.05f).width(1.3f).tag("arm")
            } else {
                if (r.left.isNotEmpty()) b.line(cx - arm, y, cx, y).width(1.4f).tag("arm")
                b.line(cx, y, cx + arm, y).width(1.4f).tag("arm")
            }
            if (r.left.isNotEmpty()) lb.c(cx - arm - fs * 0.2f - Lb.wide(r.left, fs) / 2f, y, r.left, fs).tag("left:$k")
            lb.c(cx + arm + fs * 0.2f + Lb.wide(r.right, fs) / 2f, y, r.right, fs).tag("right:$k")
            if (r.free) lb.c(cx + fs * 0.35f, y - fs * 0.42f, "*", fs, "#C62828").tag("free:$k")
        }
    }

    // ------------------------------------------------------------------ Haworth

    fun drawHaworth(b: VectorBuilder, lb: Lb, ring: Stereo.Ring, beta: Boolean, w: Float, top: Float, bottom: Float) {
        val hh = bottom - top
        val u = min(hh / 3.1f, w / 4.8f)
        val cx = w / 2f; val cy = top + hh / 2f
        // C1 sağda, saat yönünde numaralama (ekranda sağdan öne, sola); O arkada
        val pts = if (ring.size == 6) listOf(P(1.4f, 0f), P(0.7f, 0.8f), P(-0.7f, 0.8f), P(-1.4f, 0f), P(-0.7f, -0.8f), P(0.7f, -0.8f))
        else listOf(P(1.3f, -0.05f), P(0.7f, 0.75f), P(-0.7f, 0.75f), P(-1.3f, -0.05f), P(0f, -0.75f))
        val q = pts.map { P(cx + it.x * u, cy + it.y * u) }
        val n = q.size
        val o = n - 1
        val fs = u * 0.34f
        for (k in 0 until n) {
            val a = q[k]; val c = q[(k + 1) % n]
            val front = k in 0..2
            val cut = 0.2f
            val ax = if (k == o) a.x + (c.x - a.x) * cut else a.x; val ay = if (k == o) a.y + (c.y - a.y) * cut else a.y
            val bx = if ((k + 1) % n == o) c.x + (a.x - c.x) * cut else c.x; val by = if ((k + 1) % n == o) c.y + (a.y - c.y) * cut else c.y
            if (!front) b.line(ax, ay, bx, by).width(1.3f).tag("ringBond")
            else if (k == 1) b.bar(ax - u * 0.03f, ay, bx + u * 0.03f, by, u * 0.055f).solid("#263238").width(0.3f).tag("ringFront")
            else {
                // yan kenarlar öne doğru kalınlaşır
                val (thin, thick) = if (k == 0) P(ax, ay) to P(bx, by) else P(bx, by) to P(ax, ay)
                b.poly(thin.x, thin.y, thick.x, thick.y - u * 0.055f, thick.x, thick.y + u * 0.055f, closed = true).solid("#263238").width(0.3f).tag("ringFront")
            }
        }
        lb.c(q[o].x, q[o].y, "O", fs, "#C62828").tag("ringO")
        // anomerik karbon: β'da OH üstte
        val anomer = if (beta) ring.anomerDown to ring.anomerUp else ring.anomerUp to ring.anomerDown
        val all = listOf(anomer) + ring.carbons
        all.forEachIndexed { k, (up, down) ->
            val p = q[k]
            val len = u * 0.3f
            for ((s, dy) in listOf(up to -1f, down to 1f)) {
                b.line(p.x, p.y, p.x, p.y + dy * len).width(1.2f).tag("sub")
                // çok harfli yazıda bağ yapan atom (ilk harf) çizginin ucunda
                // halkanın içine bakan yazı ortalanır; en soldaki grup sola uzar ("HO", "HOH₂C")
                val inside = (k in 1..2 && dy < 0) || (ring.size == 6 && k == 4 && dy > 0)
                val shift = if (inside || s.length < 2) 0f else Lb.wide(s, fs) / 2f - fs * 0.34f
                val flip = s.length >= 2 && k == (if (ring.size == 5) all.size - 1 else 3)
                val t = if (!flip) s else if (s == "OH") "HO" else "HOH₂C"
                lb.c(p.x + (if (flip) -shift else shift), p.y + dy * (len + fs * 0.55f), t, fs).tag((if (dy < 0) "up:" else "down:") + k)
            }
        }
    }

    /** "β-D-glikoz" gibi ad (halka) ya da "D-glikoz" (açık zincir). */
    fun formName(m: Molecule, anomer: String?): String? {
        val f = Stereo.form(m) ?: return null
        val k = KnownMolecules.bySignature(m) ?: return null
        val a = when (anomer) { "alpha" -> "α-"; "beta" -> "β-"; else -> "" }
        val open = if (anomer == null && f.ring != null) ", " + MoleculeInfo.name("openchain") else ""
        return a + f.prefix + "-" + MoleculeNames.name(k) + open
    }
}
