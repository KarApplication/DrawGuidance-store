package com.karapp.drawguidance.data.fx

import com.karapp.drawguidance.data.fx.Fx.a
import com.karapp.drawguidance.data.fx.Fx.b
import com.karapp.drawguidance.data.fx.Fx.g
import com.karapp.drawguidance.data.fx.Fx.r
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** v64 K5 kategori 1 (renk ve ton), 3 (keskinleştirme ve detay), 4 (gürültü ve doku). */
internal object FxColor {
    private const val AMOUNT = "Miktar"
    private const val RADIUS = "Yarıçap"

    /** Gradyan haritası ve renk aktarımı hazırları. */
    val gradientMaps: List<IntArray> = listOf(
        intArrayOf(0x000000, 0xFFFFFF), intArrayOf(0x1A0B2E, 0xE24A8A, 0xFFD166), intArrayOf(0x0B132B, 0x1C7ED6, 0xC5F6FA),
        intArrayOf(0x2B1B0E, 0xA0522D, 0xF5DEB3), intArrayOf(0x003C3C, 0x00A896, 0xF0F3BD), intArrayOf(0x240046, 0xFF006E, 0xFFBE0B),
    )

    private fun ramp(stops: IntArray, t: Float): Int {
        val x = t.coerceIn(0f, 1f) * (stops.size - 1)
        val i = min(stops.size - 2, x.toInt()); val f = x - i
        val p = stops[i]; val q = stops[i + 1]
        return (Fx.clampF(Fx.mix(r(p).toFloat(), r(q).toFloat(), f)) shl 16) or (Fx.clampF(Fx.mix(g(p).toFloat(), g(q).toFloat(), f)) shl 8) or Fx.clampF(Fx.mix(b(p).toFloat(), b(q).toFloat(), f))
    }

    /** Hazır LUT görünümleri (her biri RGB → RGB). */
    private fun lutLook(k: Int, r0: Int, g0: Int, b0: Int): Int {
        val r = r0 / 255f; val g = g0 / 255f; val b = b0 / 255f
        val o = when (k) {
            0 -> floatArrayOf(r * 1.08f + 0.02f, g * 1.0f + 0.01f, b * 0.85f) // sıcak
            1 -> floatArrayOf(r * 0.88f, g * 0.98f + 0.01f, b * 1.1f + 0.03f) // soğuk
            2 -> floatArrayOf(0.12f + r * 0.8f, 0.12f + g * 0.78f, 0.15f + b * 0.75f) // soluk film
            3 -> { val l = Fx.lumF(r, g, b); floatArrayOf(Fx.mix(0.05f, 1.0f, l) + (r - l) * 0.6f, Fx.mix(0.35f, 0.78f, l) + (g - l) * 0.6f, Fx.mix(0.45f, 0.55f, l) + (b - l) * 0.6f) } // turkuaz-turuncu
            4 -> { val l = Fx.lumF(r, g, b); val c = ((l - 0.5f) * 1.5f + 0.5f); floatArrayOf(c, c, c) } // sert siyah-beyaz
            else -> { val l = Fx.lumF(r, g, b); floatArrayOf(l * 1.07f + 0.05f, l * 0.9f + 0.03f, l * 0.7f) } // sepya
        }
        return (Fx.clampF(o[0] * 255f) shl 16) or (Fx.clampF(o[1] * 255f) shl 8) or Fx.clampF(o[2] * 255f)
    }

    private fun stats(src: FxImage): Pair<FloatArray, FloatArray> {
        val mean = FloatArray(3); val sd = FloatArray(3); var n = 0
        for (c in src.px) if (a(c) > 0) { mean[0] += r(c).toFloat(); mean[1] += g(c).toFloat(); mean[2] += b(c).toFloat(); n++ }
        if (n == 0) return mean to floatArrayOf(1f, 1f, 1f)
        for (k in 0..2) mean[k] /= n
        for (c in src.px) if (a(c) > 0) { sd[0] += (r(c) - mean[0]).pow(2); sd[1] += (g(c) - mean[1]).pow(2); sd[2] += (b(c) - mean[2]).pow(2) }
        for (k in 0..2) sd[k] = max(1f, sqrt(sd[k] / n))
        return mean to sd
    }

    /** Parlaklığa göre (0..255) yüzde [clip] kırpılmış en küçük/en büyük. */
    private fun range(src: FxImage, clip: Float, ch: (Int) -> Int): Pair<Int, Int> {
        val hist = IntArray(256); var n = 0
        for (c in src.px) if (a(c) > 0) { hist[ch(c)]++; n++ }
        if (n == 0) return 0 to 255
        val cut = (n * clip / 100f).toInt()
        var lo = 0; var s = 0; while (lo < 255 && s + hist[lo] <= cut) { s += hist[lo]; lo++ }
        var hi = 255; s = 0; while (hi > 0 && s + hist[hi] <= cut) { s += hist[hi]; hi-- }
        return if (hi <= lo) 0 to 255 else lo to hi
    }

    fun stretch(src: FxImage, clip: Float, perChannel: Boolean): FxImage {
        return if (perChannel) {
            val (rl, rh) = range(src, clip) { r(it) }; val (gl, gh) = range(src, clip) { g(it) }; val (bl, bh) = range(src, clip) { b(it) }
            Fx.lut(src, Fx.table { (it - rl) * 255f / (rh - rl) }, Fx.table { (it - gl) * 255f / (gh - gl) }, Fx.table { (it - bl) * 255f / (bh - bl) })
        } else {
            val (lo, hi) = range(src, clip) { Fx.lum(it) }
            Fx.lut(src, Fx.table { (it - lo) * 255f / (hi - lo) })
        }
    }

    private fun hsl(src: FxImage, f: (FloatArray) -> Unit): FxImage = Fx.map(src) { r, g, b -> val h = Fx.toHsl(r, g, b); f(h); Fx.fromHsl(h[0], h[1].coerceIn(0f, 1f), h[2].coerceIn(0f, 1f)) }

    /** Keskinlik maskesi: kaynak + miktar × (kaynak − bulanık), eşik altındaki farklar atlanır. */
    fun unsharp(src: FxImage, amount: Float, radius: Float, threshold: Int = 0): FxImage {
        val bl = Fx.gauss(src, radius)
        val out = IntArray(src.px.size)
        for (i in out.indices) {
            val c = src.px[i]; val d = bl.px[i]
            fun ch(s: Int): Float { val v = (c shr s) and 0xFF; val diff = v - ((d shr s) and 0xFF); return if (abs(diff) < threshold) v.toFloat() else v + amount * diff }
            out[i] = Fx.argbF(a(c), ch(16), ch(8), ch(0))
        }
        return FxImage(src.w, src.h, out)
    }

    private fun noise(src: FxImage, amount: Float, mono: Boolean, seed: Int, gen: (Rng) -> Float): FxImage {
        val rng = Rng(seed); val out = IntArray(src.px.size)
        for (i in out.indices) {
            val c = src.px[i]
            val n0 = gen(rng) * amount
            val nr = n0; val ng = if (mono) n0 else gen(rng) * amount; val nb = if (mono) n0 else gen(rng) * amount
            out[i] = Fx.argbF(a(c), r(c) + nr, g(c) + ng, b(c) + nb)
        }
        return FxImage(src.w, src.h, out)
    }

    /** Doku (0..1 yükseklik) ile çarparak bindirir. */
    fun texture(src: FxImage, amount: Float, tex: (Int, Int) -> Float): FxImage {
        val out = IntArray(src.px.size)
        for (y in 0 until src.h) for (x in 0 until src.w) {
            val i = y * src.w + x; val c = src.px[i]; val t = 1f - amount * (1f - tex(x, y))
            out[i] = Fx.argbF(a(c), r(c) * t, g(c) * t, b(c) * t)
        }
        return FxImage(src.w, src.h, out)
    }

    val defs: List<FxDef> = listOf(
        // ------------------------------------------------ 1 Renk ve ton
        fx("brightness", 1, "Parlaklık", "Brightness", p("amount", AMOUNT, -100f, 100f, 20f)) { s, p -> val d = p["amount"] * 2.55f; Fx.lut(s, Fx.table { it + d }) },
        fx("contrast", 1, "Kontrast", "Contrast", p("amount", AMOUNT, -100f, 100f, 25f)) { s, p ->
            val k = (100f + p["amount"]) / 100f; val f = k * k; Fx.lut(s, Fx.table { (it - 128f) * f + 128f })
        },
        fx("auto_contrast", 1, "Otomatik kontrast", "Auto Contrast", p("clip", "Kırpma %", 0f, 5f, 0.5f)) { s, p -> stretch(s, p["clip"], false) },
        fx("exposure", 1, "Pozlama", "Exposure", p("stops", "Durak", -3f, 3f, 0.7f)) { s, p -> val m = 2f.pow(p["stops"]); Fx.lut(s, Fx.table { it * m }) },
        fx("gamma", 1, "Gama düzeltme", "Gamma Correction", p("gamma", "Gama", 0.2f, 5f, 1.4f)) { s, p -> val g = 1f / p["gamma"]; Fx.lut(s, Fx.table { 255f * (it / 255f).pow(g) }) },
        fx("levels", 1, "Düzeyler", "Levels",
            pi("in_black", "Giriş siyahı", 0, 254, 20), pi("in_white", "Giriş beyazı", 1, 255, 235), p("gamma", "Gama", 0.2f, 5f, 1f),
            pi("out_black", "Çıkış siyahı", 0, 255, 0), pi("out_white", "Çıkış beyazı", 0, 255, 255),
        ) { s, p ->
            val ib = p["in_black"]; val iw = max(ib + 1f, p["in_white"]); val gm = 1f / p["gamma"]; val ob = p["out_black"]; val ow = p["out_white"]
            Fx.lut(s, Fx.table { ob + (ow - ob) * ((it - ib) / (iw - ib)).coerceIn(0f, 1f).pow(gm) })
        },
        fx("curves", 1, "Eğriler", "Curves", p("shadows", "Gölgeler", -100f, 100f, -15f), p("mids", "Orta tonlar", -100f, 100f, 0f), p("highs", "Vurgular", -100f, 100f, 15f)) { s, p ->
            val y1 = 64f + p["shadows"] * 0.6f; val y2 = 128f + p["mids"] * 0.6f; val y3 = 192f + p["highs"] * 0.6f
            val xs = floatArrayOf(0f, 64f, 128f, 192f, 255f); val ys = floatArrayOf(0f, y1, y2, y3, 255f)
            Fx.lut(s, Fx.table { v -> val k = min(3, (v / 64)); val t = (v - xs[k]) / (xs[k + 1] - xs[k]); val tt = t * t * (3 - 2 * t); Fx.mix(ys[k], ys[k + 1], (t + tt) / 2f) })
        },
        fx("color_balance", 1, "Renk dengesi", "Color Balance", p("cyan_red", "Camgöbeği–Kırmızı", -100f, 100f, 15f), p("magenta_green", "Eflatun–Yeşil", -100f, 100f, 0f),
            p("yellow_blue", "Sarı–Mavi", -100f, 100f, -10f), pi("range", "Ton aralığı", 0, 2, 1)) { s, p ->
            val rr = p.i("range")
            Fx.map(s) { r, g, b ->
                val l = (r * 299 + g * 587 + b * 114) / 255000f
                val w = when (rr) { 0 -> (1f - l * 2f).coerceIn(0f, 1f); 2 -> (l * 2f - 1f).coerceIn(0f, 1f); else -> 1f - abs(l - 0.5f) * 2f }
                (Fx.clampF(r + p["cyan_red"] * w * 0.8f) shl 16) or (Fx.clampF(g + p["magenta_green"] * w * 0.8f) shl 8) or Fx.clampF(b + p["yellow_blue"] * w * 0.8f)
            }
        },
        fx("hue", 1, "Ton", "Hue", p("shift", "Kaydırma", -180f, 180f, 30f)) { s, p -> hsl(s) { it[0] += p["shift"] } },
        fx("saturation", 1, "Doygunluk", "Saturation", p("amount", AMOUNT, -100f, 100f, 30f)) { s, p -> val k = 1f + p["amount"] / 100f; hsl(s) { it[1] *= k } },
        fx("vibrance", 1, "Canlılık", "Vibrance", p("amount", AMOUNT, -100f, 100f, 40f)) { s, p -> val k = p["amount"] / 100f; hsl(s) { it[1] += k * (1f - it[1]) * it[1].coerceAtLeast(0.15f) } },
        fx("temperature", 1, "Sıcaklık", "Temperature", p("amount", AMOUNT, -100f, 100f, 25f)) { s, p ->
            val t = p["amount"] * 0.5f; Fx.lut(s, Fx.table { it + t }, Fx.table { it + t * 0.15f }, Fx.table { it - t })
        },
        fx("tint", 1, "Renk tonu", "Tint", p("amount", AMOUNT, -100f, 100f, 20f)) { s, p ->
            val t = p["amount"] * 0.4f; Fx.lut(s, Fx.table { it + t * 0.5f }, Fx.table { it - t }, Fx.table { it + t * 0.5f })
        },
        fx("invert", 1, "Renkleri ters çevir", "Invert Colors") { s, _ -> Fx.map(s) { r, g, b -> ((255 - r) shl 16) or ((255 - g) shl 8) or (255 - b) } },
        fx("grayscale", 1, "Gri tonlama", "Grayscale") { s, _ -> Fx.map(s) { r, g, b -> val l = (r * 299 + g * 587 + b * 114 + 500) / 1000; (l shl 16) or (l shl 8) or l } },
        fx("desaturate", 1, "Rengi sök", "Desaturate", pi("method", "Yöntem", 0, 2, 0)) { s, p ->
            val m = p.i("method")
            Fx.map(s) { r, g, b -> val l = when (m) { 1 -> (r + g + b) / 3; 2 -> (max(r, max(g, b)) + min(r, min(g, b))) / 2; else -> (r * 2126 + g * 7152 + b * 722) / 10000 }; (l shl 16) or (l shl 8) or l }
        },
        fx("threshold", 1, "Eşik", "Threshold", pi("level", "Düzey", 0, 255, 128)) { s, p -> val t = p.i("level"); Fx.map(s) { r, g, b -> if ((r * 299 + g * 587 + b * 114) / 1000 >= t) 0xFFFFFF else 0 } },
        fx("posterize", 1, "Posterleştir", "Posterize", pi("levels", "Düzey sayısı", 2, 16, 5)) { s, p ->
            val n = p.i("levels") - 1; Fx.lut(s, Fx.table { Math.round(it / 255f * n) * 255f / n })
        },
        fx("colorize", 1, "Renklendir", "Colorize", p("hue", "Ton", 0f, 360f, 30f), p("saturation", "Doygunluk", 0f, 100f, 50f), p("lightness", "Açıklık", -100f, 100f, 0f)) { s, p ->
            Fx.map(s) { r, g, b -> val l = (r * 299 + g * 587 + b * 114) / 255000f; Fx.fromHsl(p["hue"], p["saturation"] / 100f, (l + p["lightness"] / 200f).coerceIn(0f, 1f)) }
        },
        fx("gradient_map", 1, "Gradyan haritası", "Gradient Map", pi("preset", "Gradyan", 0, gradientMaps.size - 1, 1)) { s, p ->
            val st = gradientMaps[p.i("preset").coerceIn(0, gradientMaps.size - 1)]; Fx.map(s) { r, g, b -> ramp(st, (r * 299 + g * 587 + b * 114) / 255000f) }
        },
        fx("lut", 1, "Renk arama tablosu (LUT)", "Color Lookup (LUT)", pi("look", "Görünüm", 0, 5, 3), p("amount", AMOUNT, 0f, 100f, 100f)) { s, p ->
            val k = p.i("look"); Fx.blend(s, Fx.map(s) { r, g, b -> lutLook(k, r, g, b) }, p["amount"] / 100f)
        },
        fx("selective_color", 1, "Seçici renk", "Selective Color", pi("range", "Renk aralığı", 0, 5, 0), p("cyan", "Camgöbeği", -100f, 100f, -20f),
            p("magenta", "Eflatun", -100f, 100f, 0f), p("yellow", "Sarı", -100f, 100f, 10f), p("black", "Siyah", -100f, 100f, 0f)) { s, p ->
            val center = p.i("range") * 60f
            Fx.map(s) { r, g, b ->
                val h = Fx.toHsl(r, g, b); val d = abs(((h[0] - center + 540f) % 360f) - 180f)
                val w = (1f - d / 45f).coerceIn(0f, 1f) * h[1]
                val k = p["black"] / 100f * w
                (Fx.clampF((r - p["cyan"] * 2.55f * w) * (1f - k)) shl 16) or (Fx.clampF((g - p["magenta"] * 2.55f * w) * (1f - k)) shl 8) or Fx.clampF((b - p["yellow"] * 2.55f * w) * (1f - k))
            }
        },
        fx("channel_mixer", 1, "Kanal karıştırıcı", "Channel Mixer",
            p("rr", "Kırmızı ← K", -200f, 200f, 100f), p("rg", "Kırmızı ← Y", -200f, 200f, 0f), p("rb", "Kırmızı ← M", -200f, 200f, 0f),
            p("gr", "Yeşil ← K", -200f, 200f, 0f), p("gg", "Yeşil ← Y", -200f, 200f, 100f), p("gb", "Yeşil ← M", -200f, 200f, 0f),
            p("br", "Mavi ← K", -200f, 200f, 0f), p("bg", "Mavi ← Y", -200f, 200f, 30f), p("bb", "Mavi ← M", -200f, 200f, 70f)) { s, p ->
            Fx.map(s) { r, g, b ->
                (Fx.clampF((r * p["rr"] + g * p["rg"] + b * p["rb"]) / 100f) shl 16) or (Fx.clampF((r * p["gr"] + g * p["gg"] + b * p["gb"]) / 100f) shl 8) or
                    Fx.clampF((r * p["br"] + g * p["bg"] + b * p["bb"]) / 100f)
            }
        },
        fx("color_transfer", 1, "Renk aktarımı", "Color Transfer", pi("target", "Hedef", 0, 4, 0), p("amount", AMOUNT, 0f, 100f, 80f)) { s, p ->
            // Hedef renk dağılımları (ortalama, sapma): gün batımı, okyanus, orman, gece, sonbahar
            val targets = arrayOf(floatArrayOf(200f, 120f, 90f, 55f, 45f, 50f), floatArrayOf(60f, 130f, 170f, 40f, 45f, 50f), floatArrayOf(70f, 120f, 60f, 40f, 45f, 35f),
                floatArrayOf(40f, 45f, 90f, 30f, 30f, 45f), floatArrayOf(170f, 110f, 50f, 50f, 40f, 35f))
            val t = targets[p.i("target").coerceIn(0, 4)]
            val (m, sd) = stats(s)
            Fx.blend(s, Fx.map(s) { r, g, b ->
                (Fx.clampF((r - m[0]) / sd[0] * t[3] + t[0]) shl 16) or (Fx.clampF((g - m[1]) / sd[1] * t[4] + t[1]) shl 8) or Fx.clampF((b - m[2]) / sd[2] * t[5] + t[2])
            }, p["amount"] / 100f)
        },
        fx("color_to_alpha", 1, "Rengi saydamlığa çevir", "Color to Alpha", pi("red", "Kırmızı", 0, 255, 255), pi("green", "Yeşil", 0, 255, 255), pi("blue", "Mavi", 0, 255, 255),
            p("tolerance", "Tolerans", 0f, 100f, 30f)) { s, p ->
            val tr = p.i("red"); val tg = p.i("green"); val tb = p.i("blue"); val tol = max(1f, p["tolerance"] * 4.41f)
            FxImage(s.w, s.h, IntArray(s.px.size) { i ->
                val c = s.px[i]; val d = sqrt(((r(c) - tr) * (r(c) - tr) + (g(c) - tg) * (g(c) - tg) + (b(c) - tb) * (b(c) - tb)).toFloat())
                val al = (d / tol).coerceIn(0f, 1f)
                (Fx.clampF(a(c) * al) shl 24) or (c and 0xFFFFFF)
            })
        },

        // ------------------------------------------------ 3 Keskinleştirme ve detay
        fx("sharpen", 3, "Keskinleştir", "Sharpen", p("amount", AMOUNT, 0f, 200f, 60f)) { s, p ->
            val k = p["amount"] / 100f; Fx.conv3(s, floatArrayOf(0f, -k, 0f, -k, 1 + 4 * k, -k, 0f, -k, 0f))
        },
        fx("unsharp_mask", 3, "Keskinlik maskesi", "Unsharp Mask", p("amount", AMOUNT, 0f, 300f, 120f), p("radius", RADIUS, 0.5f, 20f, 2f), pi("threshold", "Eşik", 0, 50, 2)) { s, p ->
            unsharp(s, p["amount"] / 100f, p["radius"], p.i("threshold"))
        },
        fx("high_pass", 3, "Yüksek geçiren", "High Pass", p("radius", RADIUS, 0.5f, 30f, 4f)) { s, p ->
            val bl = Fx.gauss(s, p["radius"])
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val d = bl.px[i]; Fx.argb(a(c), r(c) - r(d) + 128, g(c) - g(d) + 128, b(c) - b(d) + 128) })
        },
        fx("clarity", 3, "Netlik", "Clarity", p("amount", AMOUNT, -100f, 100f, 40f)) { s, p -> unsharp(s, p["amount"] / 150f, max(8f, s.w / 60f)) },
        fx("texture_enhance", 3, "Doku güçlendirme", "Texture Enhancement", p("amount", AMOUNT, 0f, 200f, 80f)) { s, p -> unsharp(s, p["amount"] / 100f, 2.5f, 1) },
        fx("detail_enhance", 3, "Detay güçlendirme", "Detail Enhancement", p("amount", AMOUNT, 0f, 200f, 70f)) { s, p -> unsharp(unsharp(s, p["amount"] / 200f, 1f), p["amount"] / 300f, 4f) },
        fx("edge_enhance", 3, "Kenar güçlendirme", "Edge Enhancement", p("amount", AMOUNT, 0f, 200f, 80f)) { s, p ->
            val k = p["amount"] / 100f; Fx.conv3(s, floatArrayOf(-k, -k, -k, -k, 1 + 8 * k, -k, -k, -k, -k))
        },
        fx("local_contrast", 3, "Yerel kontrast", "Local Contrast", p("amount", AMOUNT, 0f, 100f, 40f), p("radius", RADIUS, 2f, 60f, 15f)) { s, p -> unsharp(s, p["amount"] / 100f, p["radius"]) },
        fx("high_frequency", 3, "Yüksek frekans güçlendirme", "High Frequency Enhancement", p("amount", AMOUNT, 0f, 200f, 100f), p("radius", RADIUS, 0.5f, 8f, 1.5f)) { s, p ->
            unsharp(s, p["amount"] / 100f, p["radius"])
        },
        fx("mean_removal", 3, "Ortalama çıkarma", "Mean Removal") { s, _ -> Fx.conv3(s, floatArrayOf(-1f, -1f, -1f, -1f, 9f, -1f, -1f, -1f, -1f)) },

        // ------------------------------------------------ 4 Gürültü ve doku
        fx("add_noise", 4, "Gürültü ekle", "Add Noise", p("amount", AMOUNT, 0f, 100f, 20f), pi("mono", "Tek renk", 0, 1, 0)) { s, p ->
            noise(s, p["amount"] * 1.28f, p.i("mono") == 1, 11) { it.signed() }
        },
        fx("gaussian_noise", 4, "Gauss gürültüsü", "Gaussian Noise", p("sigma", "Sapma", 0f, 60f, 15f), pi("mono", "Tek renk", 0, 1, 0)) { s, p ->
            noise(s, p["sigma"], p.i("mono") == 1, 12) { it.gauss() }
        },
        fx("uniform_noise", 4, "Düzgün gürültü", "Uniform Noise", p("amount", AMOUNT, 0f, 100f, 25f)) { s, p -> noise(s, p["amount"] * 1.28f, false, 13) { it.signed() } },
        fx("salt_pepper", 4, "Tuz-biber gürültüsü", "Salt and Pepper Noise", p("density", "Yoğunluk %", 0f, 30f, 4f)) { s, p ->
            val rng = Rng(14); val d = p["density"] / 100f
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val u = rng.unit(); val c = s.px[i]; if (u < d / 2) c and 0xFF000000.toInt() else if (u < d) c or 0xFFFFFF else c })
        },
        fx("film_grain", 4, "Film greni", "Film Grain", p("amount", AMOUNT, 0f, 100f, 30f), p("size", "Tane boyu", 1f, 6f, 1.5f)) { s, p ->
            val sz = p["size"]; val amt = p["amount"] * 0.9f
            texture(s, 0f) { _, _ -> 1f }.let { base ->
                FxImage(s.w, s.h, IntArray(s.px.size) { i ->
                    val x = i % s.w; val y = i / s.w; val n = (Fx.valueNoise(x / sz, y / sz, 21) - 0.5f) * amt
                    val c = base.px[i]; Fx.argbF(a(c), r(c) + n, g(c) + n, b(c) + n)
                })
            }
        },
        fx("paper_texture", 4, "Kâğıt dokusu", "Paper Texture", p("amount", AMOUNT, 0f, 100f, 35f), p("scale", "Ölçek", 1f, 20f, 4f)) { s, p ->
            val sc = p["scale"]; texture(s, p["amount"] / 100f) { x, y -> 0.6f + 0.4f * Fx.fbm(x / sc, y / sc, 31) }
        },
        fx("canvas_texture", 4, "Tuval dokusu", "Canvas Texture", p("amount", AMOUNT, 0f, 100f, 35f), p("scale", "Ölçek", 2f, 20f, 5f)) { s, p ->
            val sc = p["scale"]
            texture(s, p["amount"] / 100f) { x, y ->
                val wx = kotlin.math.sin(x / sc * Math.PI.toFloat()); val wy = kotlin.math.sin(y / sc * Math.PI.toFloat())
                0.65f + 0.35f * (abs(wx) * 0.5f + abs(wy) * 0.5f) * (0.8f + 0.2f * Fx.valueNoise(x / 3f, y / 3f, 32))
            }
        },
        fx("watercolor_paper", 4, "Suluboya kâğıdı dokusu", "Watercolor Paper Texture", p("amount", AMOUNT, 0f, 100f, 40f), p("scale", "Ölçek", 2f, 30f, 8f)) { s, p ->
            val sc = p["scale"]; texture(s, p["amount"] / 100f) { x, y -> 0.5f + 0.5f * Fx.fbm(x / sc, y / sc, 33, 5) * (0.85f + 0.15f * Fx.valueNoise(x / 1.5f, y / 1.5f, 34)) }
        },
        fx("noise_reduction", 4, "Gürültü azaltma", "Noise Reduction", p("strength", "Güç", 0f, 100f, 50f)) { s, p -> FxBlur.bilateral(s, 2, 10f + p["strength"] * 0.6f) },
        fx("gaussian_nr", 4, "Gauss gürültü azaltma", "Gaussian Noise Reduction", p("radius", RADIUS, 0.5f, 10f, 1.5f)) { s, p -> Fx.gauss(s, p["radius"]) },
        fx("median_denoise", 4, "Medyan gürültü giderme", "Median Denoise", pi("radius", RADIUS, 1, 5, 1)) { s, p -> Fx.median(s, p.i("radius")) },
        fx("wavelet_denoise", 4, "Dalgacık gürültü giderme", "Wavelet Denoise", p("threshold", "Eşik", 0f, 40f, 8f)) { s, p ->
            // İki ölçekte ayrıntı katmanlarının küçük genlikleri sıfırlanır (yumuşak eşik)
            val t = p["threshold"]; val l1 = Fx.boxBlur(s, 1); val l2 = Fx.boxBlur(l1, 2)
            FxImage(s.w, s.h, IntArray(s.px.size) { i ->
                val c = s.px[i]; val a1 = l1.px[i]; val a2 = l2.px[i]
                fun ch(sh: Int): Float {
                    fun soft(v: Float) = if (abs(v) <= t) 0f else v - Math.signum(v) * t
                    val v0 = ((c shr sh) and 0xFF).toFloat(); val v1 = ((a1 shr sh) and 0xFF).toFloat(); val v2 = ((a2 shr sh) and 0xFF).toFloat()
                    return v2 + soft(v1 - v2) + soft(v0 - v1)
                }
                Fx.argbF(a(c), ch(16), ch(8), ch(0))
            })
        },
        fx("dust_scratches", 4, "Toz ve çizikler", "Dust and Scratches", pi("radius", RADIUS, 1, 5, 2), pi("threshold", "Eşik", 0, 128, 30)) { s, p ->
            val m = Fx.median(s, p.i("radius")); val t = p.i("threshold")
            FxImage(s.w, s.h, IntArray(s.px.size) { i -> val c = s.px[i]; val d = m.px[i]; if (abs(Fx.lum(c) - Fx.lum(d)) > t) d else c })
        },
    )

    @Suppress("unused") private fun sigmoid(x: Float) = 1f / (1f + exp(-x))
}
