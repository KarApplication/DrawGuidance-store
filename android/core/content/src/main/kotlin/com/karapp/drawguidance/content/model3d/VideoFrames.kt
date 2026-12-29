package com.karapp.drawguidance.content.model3d

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

/**
 * v59 madde 5: dönen videonun kareleri cihazın bütün çekirdeklerinde aynı anda çizilir, kodlayıcıya sırayla verilir.
 * Her kare bağımsızdır (kamera yolu önceden hesaplanır, yazılımla çizici durumsuzdur). Aynı anda bellekte duran kare
 * sayısı ([window]) iş parçacığı sayısının bir fazlasıdır; iş parçacığı sayısı çekirdek sayısına ve boş belleğe göre
 * seçilir ([workersFor]): düşük bellekli cihazda tek iş parçacığına iner, güçlü cihazda en çok [MAX_WORKERS].
 */
object VideoFrames {

    const val MAX_WORKERS = 8

    /** Bir karenin çiziminde piksel başına yaklaşık bellek (renk, derinlik, örtme ve ara tamponlar; bayt). */
    const val BYTES_PER_PIXEL = 40L

    /**
     * Cihaza göre iş parçacığı sayısı: çekirdeklerin biri arayüze bırakılır; boş belleğin yarısına sığacak kadar kare
     * aynı anda çizilir.
     */
    fun workersFor(width: Int, height: Int, cores: Int = Runtime.getRuntime().availableProcessors(), freeBytes: Long = freeMemory()): Int {
        val perFrame = width.toLong() * height * BYTES_PER_PIXEL
        val byMemory = if (perFrame <= 0) 1L else (freeBytes / 2) / perFrame
        val byCores = (cores - 1).coerceAtLeast(1).toLong()
        return minOf(byMemory - 1, byCores, MAX_WORKERS.toLong()).coerceAtLeast(1).toInt()
    }

    /** v66 kodlayıcıya verilecek boyut: kareden küçük olmaz, kodlayıcının hizasına ([alignW], [alignH]; en az çift) ve en küçük boyutuna tamamlanır. */
    fun encoderSize(w: Int, h: Int, alignW: Int, alignH: Int, minW: Int, minH: Int): Pair<Int, Int> {
        fun up(v: Int, least: Int, align: Int): Int { val a = if (align % 2 == 0) align.coerceAtLeast(2) else align * 2; return (maxOf(v, least, 1) + a - 1) / a * a }
        return up(w, minW, alignW) to up(h, minH, alignH)
    }

    /** JVM'in daha alabileceği bellek (en çok yığın − kullanılan). */
    fun freeMemory(): Long {
        val rt = Runtime.getRuntime()
        return rt.maxMemory() - (rt.totalMemory() - rt.freeMemory())
    }

    /**
     * [count] kareyi [workers] iş parçacığında çizer ([frame]); sonuçları sırayla [consume]'a verir (çağıran iş
     * parçacığında). [cancelled] true dönerse kalan kareler bırakılır. Bir karede hata olursa aynı hata fırlatılır.
     */
    fun <T> render(count: Int, workers: Int, frame: (Int) -> T, cancelled: () -> Boolean = { false }, consume: (Int, T) -> Unit) {
        if (count <= 0) return
        val k = workers.coerceIn(1, MAX_WORKERS)
        if (k == 1) {
            for (i in 0 until count) { if (cancelled()) return; consume(i, frame(i)) }
            return
        }
        val seq = AtomicInteger()
        val pool: ExecutorService = Executors.newFixedThreadPool(k, ThreadFactory { r ->
            Thread(r, "video-frame-${seq.incrementAndGet()}").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
        })
        val window = k + 1
        val pending = ArrayDeque<Future<T>>()
        var next = 0
        try {
            while (next < count && pending.size < window) { val i = next++; pending.addLast(pool.submit(Callable { frame(i) })) }
            for (i in 0 until count) {
                if (cancelled()) return
                val f = pending.removeFirst()
                val value = try { f.get() } catch (e: java.util.concurrent.ExecutionException) { throw e.cause ?: e }
                if (next < count) { val j = next++; pending.addLast(pool.submit(Callable { frame(j) })) }
                consume(i, value)
            }
        } finally {
            pending.forEach { it.cancel(true) }
            pool.shutdownNow()
        }
    }
}
