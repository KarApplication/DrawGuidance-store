package com.karapp.drawguidance.perf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlin.math.abs

/**
 * v68 altın görüntü karşılaştırması (U11, plan Riskler). Taban görüntüler `src/test/resources/golden/` altındadır ve
 * performans işlerinden ÖNCEKİ çizim kodundan alınmıştır. Yeniden yazmak: `-PgoldenOut=<klasör>` (yalnız görünüm bilerek
 * değiştiyse). Karşılaştırma ön çarpımlı kanallarda yapılır: saydam piksellerin rengi sayılmaz.
 */
object Golden {
    /** Sonuç: ortalama kanal farkı (0–255) ve [TOLERANCE]'ı aşan piksel oranı. */
    data class Diff(val mean: Double, val outliers: Double, val max: Int)

    private const val TOLERANCE = 12

    fun diff(a: Bitmap, b: Bitmap): Diff {
        require(a.width == b.width && a.height == b.height) { "boyut: ${a.width}×${a.height} / ${b.width}×${b.height}" }
        val n = a.width * a.height
        val pa = IntArray(n); val pb = IntArray(n)
        a.getPixels(pa, 0, a.width, 0, 0, a.width, a.height); b.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
        var sum = 0L; var out = 0; var max = 0
        for (i in 0 until n) {
            val x = pa[i]; val y = pb[i]
            if (x == y) continue
            val ax = x ushr 24; val ay = y ushr 24
            var worst = abs(ax - ay); sum += worst
            for (s in intArrayOf(16, 8, 0)) {
                val d = abs(((x shr s) and 0xFF) * ax / 255 - ((y shr s) and 0xFF) * ay / 255)
                sum += d; if (d > worst) worst = d
            }
            if (worst > max) max = worst
            if (worst > TOLERANCE) out++
        }
        return Diff(sum / (4.0 * n), out.toDouble() / n, max)
    }

    /** [mean] ortalama fark ve [outliers] aykırı piksel oranı sınırı. */
    fun check(name: String, bitmap: Bitmap, mean: Double = 0.35, outliers: Double = 0.004) {
        System.getProperty("goldenOut")?.let { dir ->
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            return
        }
        val expected = Golden::class.java.getResourceAsStream("/golden/$name.png")?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }) }
            ?: throw AssertionError("altın görüntü yok: $name (-PgoldenOut ile üretin)")
        val d = diff(expected, bitmap)
        println("ALTIN $name ortalama=%.3f aykırı=%.4f%% enBüyük=%d".format(d.mean, d.outliers * 100, d.max))
        if (d.mean > mean || d.outliers > outliers) {
            val dir = File("build/golden-fail").apply { mkdirs() }
            File(dir, "$name-yeni.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            File(dir, "$name-eski.png").outputStream().use { expected.compress(Bitmap.CompressFormat.PNG, 100, it) }
            throw AssertionError("$name görüntüsü değişti: $d (build/golden-fail)")
        }
    }
}

/** [block] arka plan iş parçacığında (düzenleyicinin önbellek üretimi gibi). */
fun <T> background(block: () -> T): T {
    var result: Result<T>? = null
    Thread { result = runCatching(block) }.apply { start(); join() }
    return result!!.getOrThrow()
}
