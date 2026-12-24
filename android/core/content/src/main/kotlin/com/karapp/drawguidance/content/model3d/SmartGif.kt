package com.karapp.drawguidance.content.model3d

import java.io.ByteArrayOutputStream

/**
 * v64 K13 (fen planı F7) küçük dosyalı GIF yazıcısı (iOS `SmartGif`): sayfaya özel palet (en çok [colors] renk), yalnız değişen
 * bölgeyi yazan kareler (değişmeyen pikseller saydam), aynı karelerin birleştirilmesi (süre uzar), titreme yok.
 * Kullanım: birkaç kare [sample], sonra bütün kareler sırayla [add], en sonda [finish].
 */
class SmartGif(
    val width: Int, val height: Int, private val fps: Int,
    private val colors: Int = 255, private val loop: Boolean = true, private val transparent: Boolean = false,
) {
    private val out = ByteArrayOutputStream()
    private val counts = HashMap<Int, Int>()
    private var palette = IntArray(0)
    private var bits = 8
    private var clearIndex = 255
    private var started = false

    /** Eklenen ve dosyaya ayrı kare olarak yazılan kare sayısı. */
    var added = 0; private set
    var written = 0; private set
    /** Son eklenen karenin sıkıştırılmış boyu (boyut tahmini için). */
    var lastBytes = 0; private set

    private var shown = ByteArray(0)
    private var before: IntArray? = null
    private var pending: ByteArray? = null
    private var pendingFrom = 0
    private val lzw = GifLzw()

    init { require(width in 1..4096 && height in 1..4096 && colors in 2..255 && fps in 1..50) }

    /** Paletin çıkarılacağı örnek kare. */
    fun sample(argb: IntArray) {
        check(!started)
        for (c in argb) {
            if (transparent && (c ushr 24) < 128) continue
            val k = flat(c); val n = counts[k]
            // çok renkli resimlerde (fotoğraf) sözlük sınırlı kalır: yeni renkler kaba basamağa düşer
            if (n != null) counts[k] = n + 1 else if (counts.size < 60000) counts[k] = 1 else { val q = k and 0xF8F8F8; counts[q] = (counts[q] ?: 0) + 1 }
        }
    }

    private fun start() {
        started = true
        palette = GifPalette.build(counts, colors); counts.clear()
        clearIndex = palette.size
        bits = 2; while ((1 shl bits) < palette.size + 1) bits++
        out.write("GIF89a".toByteArray()); short(width); short(height)
        out.write(0x80 or 0x70 or (bits - 1)); out.write(0); out.write(0)
        for (i in 0 until (1 shl bits)) { val c = if (i < palette.size) palette[i] else 0; out.write((c shr 16) and 255); out.write((c shr 8) and 255); out.write(c and 255) }
        if (loop) { out.write(0x21); out.write(0xFF); out.write(11); out.write("NETSCAPE2.0".toByteArray()); out.write(3); out.write(1); short(0); out.write(0) }
        shown = ByteArray(width * height)
    }

    /** Sıradaki kare. */
    fun add(argb: IntArray) {
        require(argb.size == width * height)
        if (!started) { sample(argb); start() }
        lastBytes = 0
        val old = before
        var x0 = width; var x1 = -1; var y0 = height; var y1 = -1
        val next = ByteArray(argb.size)
        for (y in 0 until height) {
            var i = y * width
            for (x in 0 until width) {
                val c = argb[i]
                val v = if (old != null && old[i] == c) shown[i] else if (transparent && (c ushr 24) < 128) clearIndex.toByte() else nearest(flat(c)).toByte()
                next[i] = v
                if (if (transparent) v != clearIndex.toByte() else old == null || v != shown[i]) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y }
                i++
            }
        }
        val same = old != null && next.contentEquals(shown)
        if (!same) {
            if (x1 < 0) { x0 = 0; x1 = 0; y0 = 0; y1 = 0 } // saydam GIF'te boş kare
            val w = x1 - x0 + 1; val h = y1 - y0 + 1
            val data = ByteArray(w * h)
            for (y in 0 until h) for (x in 0 until w) { val i = (y0 + y) * width + x0 + x; data[y * w + x] = if (!transparent && old != null && next[i] == shown[i]) clearIndex.toByte() else next[i] }
            flush()
            val f = ByteArrayOutputStream()
            f.write(0x2C); for (v in intArrayOf(x0, y0, w, h)) { f.write(v and 255); f.write((v shr 8) and 255) }; f.write(0); f.write(bits)
            lzw.write(f, data, bits)
            pending = f.toByteArray(); pendingFrom = added; lastBytes = f.size() + 8; written++
            shown = next
        }
        before = argb.copyOf(); added++
    }

    /** Bekleyen kareyi bir sonraki değişikliğe kadarki süresiyle yazar. */
    private fun flush() {
        val f = pending ?: return
        val delay = Math.round(added * 100f / fps) - Math.round(pendingFrom * 100f / fps)
        out.write(0x21); out.write(0xF9); out.write(4); out.write(if (transparent) 0x09 else 0x05); short(delay.coerceIn(2, 65535)); out.write(clearIndex); out.write(0)
        out.write(f); pending = null
    }

    fun finish(): ByteArray { flush(); out.write(0x3B); return out.toByteArray() }

    private fun short(v: Int) { out.write(v and 255); out.write((v shr 8) and 255) }

    // Renk → palet sırası, doğrudan eşlenen önbellekle
    private val keys = IntArray(1 shl 16) { -1 }
    private val values = IntArray(1 shl 16)
    private fun nearest(c: Int): Int {
        val h = (c * -1640531535) ushr 16
        if (keys[h] == c) return values[h]
        val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
        var best = 0; var d = Int.MAX_VALUE
        for (i in palette.indices) {
            val p = palette[i]; val dr = r - ((p shr 16) and 255); val dg = g - ((p shr 8) and 255); val db = b - (p and 255)
            val q = 3 * dr * dr + 6 * dg * dg + db * db
            if (q < d) { d = q; best = i; if (q == 0) break }
        }
        keys[h] = c; values[h] = best
        return best
    }

    companion object {
        /** Yarı saydam renk beyaza karışır. */
        fun flat(c: Int): Int {
            val a = c ushr 24; if (a == 255) return c and 0xFFFFFF
            fun m(s: Int) = (((c shr s) and 255) * a + 255 * (255 - a)) / 255
            return (m(16) shl 16) or (m(8) shl 8) or m(0)
        }
    }
}

/** Renk sayımından palet: en sık renkler olduğu gibi, kalanı ortanca bölme (median cut) ile. */
object GifPalette {
    fun build(counts: Map<Int, Int>, colors: Int): IntArray {
        // sayıma göre çoktan aza, eşitse renge göre (iki platformda aynı sıra)
        val all = counts.entries.map { it.key to it.value }.sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
        if (all.isEmpty()) return intArrayOf(0xFFFFFF, 0)
        if (all.size <= colors) return IntArray(all.size) { all[it].first }
        val exact = colors / 4
        val out = ArrayList<Int>(colors); for (i in 0 until exact) out += all[i].first
        var boxes: MutableList<List<Pair<Int, Int>>> = mutableListOf(all.drop(exact))
        while (boxes.size < colors - exact) {
            // en geniş (ağırlıklı) kutu bölünür
            var at = -1; var score = 0.0; var shift = 0
            for ((i, b) in boxes.withIndex()) {
                if (b.size < 2) continue
                val n = b.sumOf { it.second.toDouble() }
                for (s in intArrayOf(16, 8, 0)) { val lo = b.minOf { (it.first shr s) and 255 }; val hi = b.maxOf { (it.first shr s) and 255 }; val v = (hi - lo) * (if (s == 8) 1.4 else if (s == 16) 1.0 else 0.7) * Math.sqrt(n); if (v > score) { score = v; at = i; shift = s } }
            }
            if (at < 0) break
            val b = boxes[at].sortedWith(compareBy({ (it.first shr shift) and 255 }, { it.first }))
            val half = b.sumOf { it.second.toLong() } / 2; var sum = 0L; var cut = 0
            while (cut < b.size - 1) { sum += b[cut].second; cut++; if (sum >= half) break }
            boxes = (boxes.take(at) + listOf(b.take(cut), b.drop(cut)) + boxes.drop(at + 1)).toMutableList()
        }
        for (b in boxes) {
            val n = b.sumOf { it.second.toLong() }
            fun m(s: Int) = ((b.sumOf { ((it.first shr s) and 255).toLong() * it.second } + n / 2) / n).toInt()
            out += (m(16) shl 16) or (m(8) shl 8) or m(0)
        }
        return out.toIntArray()
    }
}

/** GIF'in LZW sıkıştırması ([bits] en küçük kod uzunluğu). */
class GifLzw {
    // sözlük: (önek, renk) → kod; [round] ile silinmeden sıfırlanır
    private val dict = IntArray(4096 shl 8)
    private var round = 0

    fun write(out: ByteArrayOutputStream, data: ByteArray, bits: Int) {
        val clear = 1 shl bits; val eoi = clear + 1
        var buf = 0; var have = 0; var size = bits + 1
        val sub = ByteArray(255); var len = 0
        fun byte(b: Int) { sub[len++] = b.toByte(); if (len == 255) { out.write(255); out.write(sub, 0, 255); len = 0 } }
        fun emit(code: Int) { buf = buf or (code shl have); have += size; while (have >= 8) { byte(buf and 255); buf = buf ushr 8; have -= 8 } }
        if (++round >= 0x7FFFF) { dict.fill(0); round = 1 }
        var next = eoi + 1
        emit(clear)
        var prefix = data[0].toInt() and 255
        for (i in 1 until data.size) {
            val k = data[i].toInt() and 255; val key = (prefix shl 8) or k; val found = dict[key]
            if ((found ushr 12) == round) { prefix = found and 4095; continue }
            emit(prefix)
            if (next < 4096) { dict[key] = (round shl 12) or next++; if (next > (1 shl size) && size < 12) size++ } else { emit(clear); round++; next = eoi + 1; size = bits + 1 }
            prefix = k
        }
        emit(prefix); emit(eoi)
        if (have > 0) byte(buf and 255)
        if (len > 0) { out.write(len); out.write(sub, 0, len) }
        out.write(0)
    }
}
