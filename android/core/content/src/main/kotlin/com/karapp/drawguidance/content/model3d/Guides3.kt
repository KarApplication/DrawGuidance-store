package com.karapp.drawguidance.content.model3d

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * v58 B4.3 3B simetri (Swift `Symmetry3` ile aynı): X, Y ya da Z düzlemine göre ayna; dörtlü (X ve Z aynası); bir eksen
 * çevresinde N kopya (dönel; [mirrored] ise her dilimin aynası da). Dönüşümler [center] çevresinde uygulanır. Kopyalar
 * aynı simetri grup kimliğini (`Stroke3.sym`) taşır; birlikte seçilir ve silinir.
 */
data class Symmetry3(
    val kind: Int = NONE,
    val center: V3 = V3(0f, 0f, 0f),
    /** Dairesel simetride kopya sayısı (2–24). */
    val count: Int = 6,
    val mirrored: Boolean = false,
    /** Dairesel simetrinin ekseni (0 X, 1 Y, 2 Z). */
    val axis: Int = 1,
) {
    val active: Boolean get() = kind != NONE

    /** Asıl dahil bütün kopyaların 3×3 dönüşümleri (satır sıralı; ilki birim). */
    fun matrices(): List<FloatArray> = when (kind) {
        MIRROR_X -> listOf(IDENTITY, diag(-1f, 1f, 1f))
        MIRROR_Y -> listOf(IDENTITY, diag(1f, -1f, 1f))
        MIRROR_Z -> listOf(IDENTITY, diag(1f, 1f, -1f))
        QUAD -> listOf(IDENTITY, diag(-1f, 1f, 1f), diag(1f, 1f, -1f), diag(-1f, 1f, -1f))
        RADIAL -> {
            val n = count.coerceIn(2, 24)
            val rots = List(n) { k -> rotation(axis, 2.0 * Math.PI * k / n) }
            // Aynalı dairesel: eksenden geçen düzleme göre ayna (Y ekseninde X aynası), sonra her açıyla döndürme
            if (!mirrored) rots else rots + rots.map { mul(it, mirrorFor(axis)) }
        }
        else -> listOf(IDENTITY)
    }

    /** [points] (x y z üçlüleri) için kopyalar; ilki asıl noktalar. */
    fun copies(points: FloatArray): List<FloatArray> = matrices().map { m -> if (m === IDENTITY) points else transform(m, points) }

    fun transform(m: FloatArray, points: FloatArray): FloatArray {
        val out = FloatArray(points.size)
        var i = 0
        while (i + 2 < points.size) {
            val x = points[i] - center.x; val y = points[i + 1] - center.y; val z = points[i + 2] - center.z
            out[i] = m[0] * x + m[1] * y + m[2] * z + center.x
            out[i + 1] = m[3] * x + m[4] * y + m[5] * z + center.y
            out[i + 2] = m[6] * x + m[7] * y + m[8] * z + center.z
            i += 3
        }
        return out
    }

    companion object {
        const val NONE = 0
        const val MIRROR_X = 1
        const val MIRROR_Y = 2
        const val MIRROR_Z = 3
        const val QUAD = 4
        const val RADIAL = 5

        val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

        private fun diag(a: Float, b: Float, c: Float) = floatArrayOf(a, 0f, 0f, 0f, b, 0f, 0f, 0f, c)

        private fun mirrorFor(axis: Int) = when (axis) { 0 -> diag(1f, -1f, 1f); 1 -> diag(-1f, 1f, 1f); else -> diag(-1f, 1f, 1f) }

        fun rotation(axis: Int, rad: Double): FloatArray {
            val c = cos(rad).toFloat(); val s = sin(rad).toFloat()
            return when (axis) {
                0 -> floatArrayOf(1f, 0f, 0f, 0f, c, -s, 0f, s, c)
                1 -> floatArrayOf(c, 0f, s, 0f, 1f, 0f, -s, 0f, c)
                else -> floatArrayOf(c, -s, 0f, s, c, 0f, 0f, 0f, 1f)
            }
        }

        fun mul(a: FloatArray, b: FloatArray): FloatArray = FloatArray(9) { k ->
            val r = k / 3; val c = k % 3
            a[3 * r] * b[c] + a[3 * r + 1] * b[3 + c] + a[3 * r + 2] * b[6 + c]
        }
    }
}

/**
 * v58 B4.1/B4.2/B4.4 çizim kılavuzu yaslaması (Swift `Assist3` ile aynı): çizgi düzlemin yerel koordinatlarında en yakın
 * eksene (ızgara: düzlemin iki ekseni; izometrik: dünya X, Y ve Z eksenlerinin düzlemdeki izleri) yaslanır ve başlangıç
 * noktasından geçen düz çizgi olur.
 */
object Assist3 {
    const val OFF = 0
    const val GRID = 1
    const val ISO = 2

    /** Düzlemin yerel koordinatlarında (birim) eksen yönleri. */
    fun axes(plane: Plane3, mode: Int): List<FloatArray> = when (mode) {
        GRID -> listOf(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f))
        ISO -> {
            val out = ArrayList<FloatArray>()
            for (w in listOf(V3(1f, 0f, 0f), V3(0f, 1f, 0f), V3(0f, 0f, 1f))) {
                val a = w dot plane.u; val b = w dot plane.v
                val len = sqrt(a * a + b * b)
                if (len < 0.3f) continue
                val d = floatArrayOf(a / len, b / len)
                // Neredeyse aynı yöndekiler bir kez
                if (out.none { abs(it[0] * d[0] + it[1] * d[1]) > 0.995f }) out += d
            }
            out
        }
        else -> emptyList()
    }

    /** Yerel noktaları ([ab] a b çiftleri) başlangıçtan en yakın eksen boyunca düz çizgiye indirir; eksen yoksa aynen. */
    fun snap(ab: FloatArray, axes: List<FloatArray>): FloatArray {
        if (axes.isEmpty() || ab.size < 4) return ab
        val sa = ab[0]; val sb = ab[1]
        val da = ab[ab.size - 2] - sa; val db = ab[ab.size - 1] - sb
        val len = sqrt(da * da + db * db)
        if (len < 1e-6f) return ab
        val axis = axes.maxByOrNull { abs(it[0] * da + it[1] * db) / len }!!
        val out = FloatArray(ab.size)
        for (i in 0 until ab.size / 2) {
            val t = (ab[2 * i] - sa) * axis[0] + (ab[2 * i + 1] - sb) * axis[1]
            out[2 * i] = sa + axis[0] * t; out[2 * i + 1] = sb + axis[1] * t
        }
        return out
    }

    /** Dünya noktalarını düzlemde yaslar (düzlemden çıkmaz). */
    fun snapWorld(points: FloatArray, plane: Plane3, mode: Int): FloatArray {
        val axes = axes(plane, mode)
        if (axes.isEmpty() || points.size < 6) return points
        val n = points.size / 3
        val ab = FloatArray(n * 2)
        for (i in 0 until n) {
            val (a, b) = plane.local(V3(points[3 * i], points[3 * i + 1], points[3 * i + 2]))
            ab[2 * i] = a; ab[2 * i + 1] = b
        }
        val s = snap(ab, axes)
        val out = FloatArray(points.size)
        for (i in 0 until n) { val w = plane.world(s[2 * i], s[2 * i + 1]); out[3 * i] = w.x; out[3 * i + 1] = w.y; out[3 * i + 2] = w.z }
        return out
    }
}

/**
 * v59 C3 kılavuzların ekranda çizimi: ızgara/izometrik çizgileri (dünya parçaları) ve ufuk çizgisi. Swift `GuideLines3`
 * ile aynı sonuç.
 */
object GuideLines3 {
    /** Izgara görünüşü: aralık (dünya), renk (ARGB), örtücülük, kalınlık (piksel). */
    data class Style(val spacing: Float = 0.25f, val color: Int = 0xFF4A90E2.toInt(), val opacity: Float = 0.35f, val width: Float = 1f)

    /**
     * Etkin düzlemde, düzlemin merkezi çevresinde [extent] yarıçaplı kare içinde ızgara çizgileri: her çizgi iki uç
     * noktası (6 sayı). Izgara: düzlemin iki ekseni; izometrik: dünya eksenlerinin düzlemdeki izleri. En çok 400 çizgi.
     */
    fun lines(plane: Plane3, mode: Int, spacing: Float, extent: Float = 2f): FloatArray {
        if (mode == Assist3.OFF || spacing <= 0f) return FloatArray(0)
        val axes = Assist3.axes(plane, mode)
        val out = ArrayList<Float>()
        val n = minOf((extent / spacing).toInt(), 60)
        for (ax in axes) {
            // Çizgi yönü ax, çizgiler ax'a dik yönde aralıklı
            val px = -ax[1]; val py = ax[0]
            for (k in -n..n) {
                val off = k * spacing
                val a0 = px * off - ax[0] * extent; val b0 = py * off - ax[1] * extent
                val a1 = px * off + ax[0] * extent; val b1 = py * off + ax[1] * extent
                val p = plane.world(a0, b0); val q = plane.world(a1, b1)
                out += p.x; out += p.y; out += p.z; out += q.x; out += q.y; out += q.z
                if (out.size >= 400 * 6) return out.toFloatArray()
            }
        }
        return out.toFloatArray()
    }

    /**
     * Ufuk çizgisi: kameranın göz yüksekliğindeki yatay düzlemin sonsuzdaki izi (ekran x0 y0 x1 y1). Kamera dik
     * (yukarı/aşağı) bakıyorsa ya da ufuk görünmüyorsa null.
     */
    fun horizon(view: View3): FloatArray? {
        val t = view.toViewer
        val fx = -t.x; val fz = -t.z
        val fl = kotlin.math.sqrt(fx * fx + fz * fz)
        if (fl < 1e-3f) return null
        val f = V3(fx / fl, 0f, fz / fl)
        val r = V3(-f.z, 0f, f.x)
        val eye = if (view.perspective) view.eye else V3(0f, 0f, 0f)
        val d = 1e4f
        val a = FloatArray(4); val b = FloatArray(4)
        val pa = eye + f * d - r * (d * 2f); val pb = eye + f * d + r * (d * 2f)
        if (!view.perspective) {
            // Dik izdüşümde ufuk yok sayılır: göz yüksekliği hedefin yüksekliği
            val y = view.toViewer
            if (kotlin.math.abs(y.y) > 0.98f) return null
        }
        view.project(pa.x, pa.y, pa.z, a); view.project(pb.x, pb.y, pb.z, b)
        if (a[3] <= 0f || b[3] <= 0f) return null
        return floatArrayOf(a[0], a[1], b[0], b[1])
    }
}
