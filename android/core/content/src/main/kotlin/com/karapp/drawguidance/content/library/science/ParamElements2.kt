package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.science.chem.PeriodicTable
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.abs
import kotlin.math.min

/*
 * v64 K12 (fen planı Madde 5) yeni element şekilleri: orbital kutu diyagramı (Hund ve Pauli kurallarıyla) ve
 * Lewis nokta simgesi. İkisi de element, iyon ve izotop yazımını okur ("Fe", "Fe3+", "O2-").
 */

/** Orbital kutu diyagramı: soy gaz çekirdeğinden sonraki alt katmanlar; her kutuda en çok iki zıt spinli elektron. */
internal object OrbitalDiagramModel : ElementModel(
    "sci.chem.orbital_diagram", "Orbital kutu diyagramı", 1.8f, 0.7f, Fit.BOX,
    listOf("orbital", "hund kuralı", "pauli ilkesi", "elektron dizilimi", "spin"), defaultZ = 8,
) {
    override fun label(v: ParamValues): List<String> = listOf(pretty(v))
    override val labelSize = 0.07f

    /** Çizilecek alt katmanlar (soy gaz çekirdeği dışındakiler) ve çekirdek adı. */
    fun valence(v: ParamValues): Pair<String?, List<Triple<Int, Int, Int>>> {
        val z = element(v).z
        val occ = PeriodicTable.occupancy(z, charge(v))
        val core = listOf(86 to "[Rn]", 54 to "[Xe]", 36 to "[Kr]", 18 to "[Ar]", 10 to "[Ne]", 2 to "[He]").firstOrNull { it.first < z }
        if (core == null) return null to occ
        val coreOcc = PeriodicTable.occupancy(core.first).associate { (it.first to it.second) to it.third }
        val rest = occ.filter { (n, l, c) -> coreOcc[n to l] != c }
        // çekirdeğin altı dolu kalmadıysa (ör. katyon) çekirdek yazılmaz
        val intact = coreOcc.all { (k, c) -> occ.any { it.first == k.first && it.second == k.second && it.third == c } }
        return if (intact) core.second to rest.sortedWith(compareBy({ it.first }, { it.second })) else null to occ
    }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val (core, subs) = valence(v)
        val box = 0.11f
        val gap = 0.06f
        val total = (core?.let { lb.width(it, 0.08f) + gap } ?: 0f) + subs.sumOf { (2 * it.second + 1).toDouble() }.toFloat() * box + gap * (subs.size - 1).coerceAtLeast(0)
        val s = min(1f, (w - 0.1f) / total.coerceAtLeast(0.01f))
        var x = (w - total * s) / 2f
        val y = 0.32f
        val bs = box * s
        core?.let { lb.c(x + lb.width(it, 0.08f * s) / 2f, y + bs / 2f, it, 0.08f * s); x += (lb.width(it, 0.08f) + gap) * s }
        for ((n, l, c) in subs) {
            val k = 2 * l + 1
            for (i in 0 until k) {
                val bx = x + i * bs
                b.rect(bx, y, bs, bs).width(1.1f).tag("box")
                // Hund: önce her kutuya bir yukarı ok, sonra aşağı oklar
                val up = c > i
                val down = c > k + i
                if (up) b.arrow(bx + bs * (if (down) 0.32f else 0.5f), y + bs * 0.85f, bx + bs * (if (down) 0.32f else 0.5f), y + bs * 0.15f, head = bs * 0.22f).width(1.1f).tag("up")
                if (down) b.arrow(bx + bs * 0.68f, y + bs * 0.15f, bx + bs * 0.68f, y + bs * 0.85f, head = bs * 0.22f).width(1.1f).tag("down")
            }
            lb.c(x + k * bs / 2f, y + bs + 0.07f * s + 0.02f, "$n${"spdf"[l]}", 0.065f * s).tag("sub")
            x += k * bs + gap * s
        }
    }
}

/** Lewis nokta simgesi: sembolün dört yanında değerlik elektronları (önce birer, sonra çift); iyon köşeli parantezde. */
internal object LewisDotModel : ElementModel(
    "sci.chem.lewis_dot", "Lewis nokta simgesi", 1f, 1f, Fit.SQUARE,
    listOf("lewis", "değerlik elektronu", "nokta yapısı", "iyon", "oktet"), defaultZ = 8,
) {
    override fun label(v: ParamValues): List<String> = listOf("${pretty(v)}: ${dots(v)} e⁻")
    override val labelSize = 0.06f

    /** Gösterilecek değerlik elektronu: ana grup için grup kuralı, katyonda 0 (dış katman boşalır), anyonda eklenir. */
    fun dots(v: ParamValues): Int {
        val z = element(v).z
        val (g, _) = PeriodicTable.position(z)
        val valence = when {
            z == 2 -> 2
            g in 1..2 -> g
            g in 13..18 -> g - 10
            else -> PeriodicTable.occupancy(z).filter { it.first == element(v).period }.sumOf { it.third }
        }
        val q = charge(v)
        return if (q > 0) (valence - q).coerceAtLeast(0) else min(8, valence - q)
    }

    override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) {
        val sym = element(v).symbol
        val n = dots(v)
        val cx = 0.5f; val cy = 0.52f
        val size = if (sym.length > 1) 0.26f else 0.32f
        lb.c(cx, cy, sym, size).tag("symbol")
        val half = lb.width(sym, size) / 2f + 0.07f
        // yanlar: üst, sağ, alt, sol; önce birer nokta, sonra ikinci noktalar
        val per = IntArray(4)
        for (i in 0 until n) per[i % 4]++
        val r = 0.022f
        for (side in 0..3) {
            val cnt = per[side]
            for (j in 0 until cnt) {
                val off = if (cnt == 1) 0f else if (j == 0) -0.05f else 0.05f
                val (x, y) = when (side) {
                    0 -> cx + off to cy - size * 0.55f - 0.07f
                    1 -> cx + half to cy + off
                    2 -> cx + off to cy + size * 0.55f + 0.07f
                    else -> cx - half to cy + off
                }
                b.circle(x, y, r).fill("#263238").width(0f).tag("dot")
            }
        }
        val q = charge(v)
        if (q != 0) {
            val bx = half + 0.1f; val by = size * 0.55f + 0.14f
            b.poly(cx - bx + 0.05f, cy - by, cx - bx, cy - by, cx - bx, cy + by, cx - bx + 0.05f, cy + by).width(1.3f).tag("bracket")
            b.poly(cx + bx - 0.05f, cy - by, cx + bx, cy - by, cx + bx, cy + by, cx + bx - 0.05f, cy + by).width(1.3f).tag("bracket")
            val c = (if (abs(q) == 1) "" else abs(q).toString()) + if (q > 0) "+" else "−"
            lb.c(cx + bx + 0.07f, cy - by + 0.03f, c, 0.09f).tag("charge")
        }
    }
}
