package com.karapp.drawguidance.data.model

import kotlin.math.abs

/**
 * v64 K3 Özellikler › Dönüştür (madde 5.1): seçimin konumu ve boyutu sayıyla, döndürme. Saf; iOS `V64Props.swift` ile
 * aynı. Kutu: seçili elemanların noktalarının kutusu (sol, üst, sağ, alt).
 */
object V64Props {
    fun box(strokes: List<Stroke>, ids: Set<String>): FloatArray? = V56Vector.pointBounds(strokes.filter { it.id in ids && !it.hidden })

    /** Seçimi (x, y) köşeli [w]×[h] kutuya yerleştirir; değişmezse null. */
    fun setBox(strokes: List<Stroke>, ids: Set<String>, x: Float, y: Float, w: Float, h: Float): List<Stroke>? {
        val b = box(strokes, ids) ?: return null
        val bw = b[2] - b[0]; val bh = b[3] - b[1]
        val sx = if (bw < 1e-3f) 1f else (w.coerceAtLeast(1f) / bw)
        val sy = if (bh < 1e-3f) 1f else (h.coerceAtLeast(1f) / bh)
        if (abs(sx - 1f) < 1e-4f && abs(sy - 1f) < 1e-4f && abs(x - b[0]) < 1e-3f && abs(y - b[1]) < 1e-3f) return null
        val m = CloneLink(source = "", a = sx, d = sy, tx = x - b[0] * sx, ty = y - b[1] * sy)
        return strokes.map { if (it.id in ids && !it.hidden) V56Vector.apply(it, m) else it }
    }

    /** Seçimi kutusunun ortası çevresinde [deg] derece döndürür. */
    fun rotate(strokes: List<Stroke>, ids: Set<String>, deg: Float): List<Stroke>? {
        val b = box(strokes, ids) ?: return null
        if (abs(deg) < 1e-3f) return null
        val m = V56Vector.about((b[0] + b[2]) / 2f, (b[1] + b[3]) / 2f, deg, 1f, 0f, 0f)
        return strokes.map { if (it.id in ids && !it.hidden) V56Vector.apply(it, m) else it }
    }
}
