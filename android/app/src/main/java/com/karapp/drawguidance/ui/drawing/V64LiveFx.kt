package com.karapp.drawguidance.ui.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.karapp.drawguidance.data.fx.FxImage
import com.karapp.drawguidance.data.fx.V64Effects
import com.karapp.drawguidance.data.images.CanvasImageCache
import com.karapp.drawguidance.data.model.RasterFxOps
import com.karapp.drawguidance.data.model.Stroke
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * v64 K19 canlı raster efektleri: eleman efektsiz çizilip resme dönüştürülür, efektler sırayla uygulanır ve sonuç
 * [CanvasImageCache]'te tutulur ("fx:" anahtarlı; gelince çizim yüzeyleri yeniden çizilir). Ana iş parçacığında
 * hesaplanmaz: sonuç gelene kadar eleman efektsiz görünür. Dışa aktarma gibi arka plan çizimlerinde aynı anda hesaplanır.
 */
object V64LiveFx {
    /** Efekt payı (gölge, parıltı, bulanıklık elemanın dışına taşar). */
    private const val PAD = 32f
    /** Hesaplanan resmin en uzun kenarı (bellek ve süre sınırı); büyük elemanlar küçültülüp çizimde büyütülür. */
    const val MAX_SIDE = 1600

    private val rects = ConcurrentHashMap<String, Rect>()
    private val pending: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "dg-livefx").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 } }

    /** Elemanın görüntüsünü belirleyen her şey (kimlik ve sıra dışında). */
    fun key(s: Stroke): String {
        val fx = s.style2?.rasterFx.orEmpty()
        return "fx:" + RasterFxOps.plain(s).copy(id = "", order = 0, layerId = null).hashCode() + ":" + fx.hashCode()
    }

    /** Hazır sonuç (resim ve tuvaldeki yeri) ya da null. */
    fun cached(s: Stroke): Pair<ImageBitmap, Rect>? {
        val k = key(s)
        val r = rects[k] ?: return null
        val b = CanvasImageCache.peek(k) ?: return null
        return b to r
    }

    /** Sonuç yoksa arka planda hesaplatır (aynı anahtar bir kez). */
    fun request(s: Stroke) {
        val k = key(s)
        if (!pending.add(k)) return
        worker.execute {
            try { compute(s, k) } catch (_: Throwable) { } finally { pending.remove(k) }
        }
    }

    /** Hemen hesaplar (arka plan çizimleri ve testler için). */
    fun now(s: Stroke): Pair<ImageBitmap, Rect>? = cached(s) ?: compute(s, key(s))

    private fun compute(s: Stroke, k: String): Pair<ImageBitmap, Rect>? {
        val fx = s.style2?.rasterFx.orEmpty()
        if (fx.isEmpty()) return null
        val plain = RasterFxOps.plain(s)
        val b = StrokeRenderer.paintBounds(plain) ?: return null
        val pad = PAD + 0.15f * maxOf(b.width, b.height)
        val r = Rect(b.left - pad, b.top - pad, b.right + pad, b.bottom + pad)
        val scale = minOf(1f, MAX_SIDE / maxOf(r.width, r.height))
        val w = kotlin.math.ceil(r.width * scale).toInt().coerceAtLeast(1)
        val h = kotlin.math.ceil(r.height * scale).toInt().coerceAtLeast(1)
        val img = StrokeRenderer.renderViewportCache(listOf(plain), w, h, scale, Offset(-r.left * scale, -r.top * scale), Rect(0f, 0f, w.toFloat(), h.toFloat()))
        val bmp = com.karapp.drawguidance.platform.Compat.readable(img.asAndroidBitmap())
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        var cur = FxImage(w, h, px)
        for (f in fx) if (V64Effects.find(f.id) != null) cur = V64Effects.apply(f.id, cur, f.values)
        val out = android.graphics.Bitmap.createBitmap(cur.px, cur.w, cur.h, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
        rects[k] = r
        CanvasImageCache.put(k, out)
        return out to r
    }

    /** Ana iş parçacığında mı (orada hesaplanmaz). */
    fun onMain(): Boolean = android.os.Looper.myLooper() == android.os.Looper.getMainLooper()
}
