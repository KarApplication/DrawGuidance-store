package com.karapp.drawguidance.data.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * v59 K14e 2B çift fırça: ikinci bir uç iz boyunca (saçılarak) damgalanır ve ana iz yalnız bu damgaların değdiği yerde
 * görünür (ana iz × ikinci uç). Kuru, kırık, süngerimsi kenarlar verir. Damga konumları çizgi kimliğinden tohumlanan
 * rastgele diziyle bulunur: aynı çizim her açılışta ve Android/iOS'ta aynı görünür. Saf (Swift `DualBrush`).
 *
 * [size] ikinci ucun çapı (ana boyutun katı), [spacing] damga aralığı (ikinci uç çapının katı), [scatter] çizgiye dik
 * saçılma (ana boyutun katı), [count] her adımdaki damga sayısı, [sizeJitter] boyut rastgeleliği.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class DualBrush(
    @EncodeDefault(EncodeDefault.Mode.NEVER) val shape: TipShape = TipShape.SPONGE,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val size: Float = 0.5f,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val spacing: Float = 0.3f,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val scatter: Float = 0.4f,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val count: Int = 1,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val sizeJitter: Float = 0.3f,
) {
    fun normalized(): DualBrush = copy(
        size = size.coerceIn(0.1f, 2f), spacing = spacing.coerceIn(0.05f, 2f), scatter = scatter.coerceIn(0f, 1.5f),
        count = count.coerceIn(1, 4), sizeJitter = sizeJitter.coerceIn(0f, 1f),
    )

    /** Bir damga: merkez, yarıçap, açı (derece). */
    data class Stamp(val x: Float, val y: Float, val r: Float, val angle: Float)

    companion object {
        /** Seçilebilen ikinci uç şekilleri. */
        val SHAPES = listOf(TipShape.ROUND, TipShape.SQUARE, TipShape.SPONGE, TipShape.SPLATTER, TipShape.CLOUD, TipShape.BRISTLE)

        /** Bir çizgideki en çok damga (uzun izlerde aralık büyütülür). */
        const val MAX_STAMPS = 6000

        /**
         * Şeklin birim (yarıçap 1) dairelerden oluşan biçimi: (dx, dy, r). Kare tek "daire" olarak döner, çizen kare çizer.
         */
        fun blobs(shape: TipShape): List<FloatArray> = when (shape) {
            TipShape.SPONGE -> listOf(
                floatArrayOf(0f, 0f, 0.45f), floatArrayOf(0.5f, 0.1f, 0.35f), floatArrayOf(-0.45f, 0.25f, 0.3f),
                floatArrayOf(0.1f, -0.55f, 0.32f), floatArrayOf(-0.3f, -0.4f, 0.25f), floatArrayOf(0.35f, 0.55f, 0.28f),
            )
            TipShape.SPLATTER -> listOf(
                floatArrayOf(0f, 0f, 0.35f), floatArrayOf(0.7f, 0.2f, 0.15f), floatArrayOf(-0.6f, 0.5f, 0.12f),
                floatArrayOf(0.2f, -0.75f, 0.14f), floatArrayOf(-0.5f, -0.5f, 0.1f), floatArrayOf(0.55f, -0.45f, 0.09f),
            )
            TipShape.CLOUD -> listOf(floatArrayOf(-0.4f, 0.1f, 0.55f), floatArrayOf(0.35f, 0.15f, 0.6f), floatArrayOf(0f, -0.35f, 0.5f))
            TipShape.BRISTLE -> List(7) { i -> floatArrayOf(-0.9f + i * 0.3f, if (i % 2 == 0) 0.1f else -0.1f, 0.12f) }
            else -> listOf(floatArrayOf(0f, 0f, 1f))
        }

        /** Kimlikten tohum (FNV-1a 32, UTF-8). */
        fun seedOf(id: String): Int {
            var h = 0x811C9DC5.toInt()
            for (b in id.toByteArray(Charsets.UTF_8)) { h = h xor (b.toInt() and 0xFF); h *= 0x01000193 }
            return h
        }

        /** İz boyunca ikinci ucun damgaları (tuval birimi). */
        fun stamps(points: List<StrokePoint>, sizePx: Float, spec: DualBrush, seed: Int): List<Stamp> {
            if (points.isEmpty()) return emptyList()
            val d = spec.normalized()
            var x = if (seed == 0) 0x9E3779B9.toInt() else seed
            fun next(): Float {
                x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5)
                return (x ushr 8) / 16777216f
            }
            val base = max(1f, sizePx)
            val dia = max(1f, base * d.size)
            var length = 0f
            for (i in 1 until points.size) length += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
            var step = max(1f, dia * d.spacing)
            if ((length / step + 1) * d.count > MAX_STAMPS) step = length * d.count / (MAX_STAMPS - d.count)
            val out = ArrayList<Stamp>()
            fun emit(px: Float, py: Float, nx: Float, ny: Float, pressure: Float) {
                val p = pressure.coerceIn(0.3f, 1.5f)
                repeat(d.count) {
                    val off = (next() * 2f - 1f) * d.scatter * base * 0.5f
                    val along = (next() * 2f - 1f) * step * 0.25f
                    val r = dia * 0.5f * (1f - d.sizeJitter * next()) * p
                    val angle = next() * 360f
                    out += Stamp(px + nx * off - ny * along, py + ny * off + nx * along, max(0.5f, r), angle)
                }
            }
            if (points.size == 1) { emit(points[0].x, points[0].y, 0f, 1f, points[0].pressure); return out }
            var carry = 0f
            for (i in 1 until points.size) {
                val a = points[i - 1]
                val b = points[i]
                val len = hypot(b.x - a.x, b.y - a.y)
                if (len <= 0f) continue
                val tx = (b.x - a.x) / len
                val ty = (b.y - a.y) / len
                var t = carry
                while (t <= len) {
                    val k = t / len
                    emit(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k, -ty, tx, a.pressure + (b.pressure - a.pressure) * k)
                    t += step
                }
                carry = t - len
            }
            return out
        }

        /** Damganın birim şekil dairelerinin döndürülmüş ve ölçeklenmiş merkezleri ve yarıçapları. */
        fun circles(stamp: Stamp, shape: TipShape): List<FloatArray> {
            val rad = Math.toRadians(stamp.angle.toDouble())
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            return blobs(shape).map { b ->
                floatArrayOf(stamp.x + (b[0] * c - b[1] * s) * stamp.r, stamp.y + (b[0] * s + b[1] * c) * stamp.r, b[2] * stamp.r)
            }
        }
    }
}
