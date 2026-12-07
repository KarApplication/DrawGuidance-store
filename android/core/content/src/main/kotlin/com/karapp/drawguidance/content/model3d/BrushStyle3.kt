package com.karapp.drawguidance.content.model3d

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * v58 B1 3B Çizim fırça ayarları (Swift `BrushStyle3` ile aynı alanlar ve ön ayarlar; değer aralıkları
 * `claude/v58-3b-cizim-algoritma.md` Bölüm 1 ve 3):
 *
 * - **Sabitleme (B1.3):** StreamLine, Stabilization, Motion filtering, ifade ([Stabilizer3]).
 * - **Uç incelmesi (B1.4):** başta ve sonda uzunluk (çizginin 0–0,5'i), en ince uç, incelmede örtücülük.
 * - **Kalem (B1.5):** basınç → boyut ve örtücülük; eğim eşiği, eğimle genişleme ve açılma; yassı uç (hat kalemi).
 * - **Çizgi yolu (B1.6):** yana saçılma, sona doğru solma.
 * - **Renk (B1.7):** çizgi ve nokta başına ton, doygunluk, açıklık titreşimi; basınçla koyulaşma (tohumlu, iki platformda aynı).
 * - **Hız (B1.8):** hızla boyut ve örtücülük.
 * - **İşleme (B1.9):** Normal, Sır (en çok örtücülük sınırı) ya da Karışım.
 * - **Özellikler (B1.11):** en küçük ve en büyük kalınlık çarpanı.
 * - **Yön (B1.12):** kameraya dönük ya da düzleme yatık.
 * - **v59 C1.1 uç şekli:** sertlik (kenar yumuşaklığı), yuvarlaklık ve açı (elips uç).
 * - **v59 C1.2 doku:** [Grain3] dokusu; hareketli, düzleme sabit ya da kamerayı izler; ölçek ve derinlik.
 * - **v59 C1.3 çizgi yolu:** damga aralığı ve boyuna saçılma ([Stroke3Geom.stamps]).
 * - **v59 C1.4 renk:** eğimle ikinci renge geçiş.
 * - **v59 C1.5 ıslak karışım:** ıslak kenar, yanık kenar, sulandırma, yük, ıslaklık titreşimi (boya sürükleme yok).
 * - **v59 C1.6 malzeme:** Toon, Mat, Saten, Parlak, Metal ve parlaklık ([Material3]).
 * - **v59 C1.7 damga:** nokta, yaprak, yıldız ([Stamp3]).
 *
 * Kayıtta (`Stroke3.style`) ön ayar kimliği ve yalnız ön ayardan farklı alanlar tutulur ([encode]).
 */
data class BrushStyle3(
    val preset: String,
    /** Çizimde kullanılan temel fırça (kalınlık ölçeği ve yüzeye boya için). */
    val base: Brush3D,
    /** Ekrandaki boyuttan dünya kalınlığına çarpan. */
    val sizeScale: Float = 1f,
    val streamline: Float = 0f,
    val stabilization: Float = 0f,
    val motion: Float = 0f,
    val expression: Float = 0f,
    val taperStart: Float = 0f,
    val taperEnd: Float = 0f,
    val minTip: Float = 0.35f,
    val taperOpacity: Float = 0f,
    val pressureSize: Float = 0f,
    val pressureOpacity: Float = 0f,
    val tiltThreshold: Float = 0f,
    val tiltWiden: Float = 0f,
    val tiltLighten: Float = 0f,
    /** Yassı ucun açısı (derece; < 0 kapalı). Kalem yön bildirirse kalemin yönü kullanılır. */
    val nibAngle: Float = -1f,
    val nibMin: Float = 0.25f,
    val jitterLateral: Float = 0f,
    val fallOff: Float = 0f,
    val strokeHue: Float = 0f,
    val strokeSat: Float = 0f,
    val strokeBri: Float = 0f,
    val stampHue: Float = 0f,
    val stampSat: Float = 0f,
    val stampBri: Float = 0f,
    val pressureShade: Float = 0f,
    val speedSize: Float = 0f,
    val speedOpacity: Float = 0f,
    val render: Int = RENDER_NORMAL,
    val maxOpacity: Float = 1f,
    val minSize: Float = 0.08f,
    val maxSize: Float = 1.6f,
    val facing: Int = Stroke3.FACING_CAMERA,
    /** v59 C1.1 kenar sertliği (1 keskin kenar, 0 çok yumuşak). */
    val hardness: Float = 1f,
    /** v59 C1.1 yuvarlaklık (0,1..1; 1'den küçükse elips uç: kalınlık çizginin yönüne göre değişir). */
    val roundness: Float = 1f,
    /** v59 C1.1 elips ucun açısı (derece 0..180; yassı uçta [nibAngle] kullanılır). */
    val tipAngle: Float = 0f,
    /** v59 C1.2 doku ([Grain3.NONE] ya da 1..[Grain3.COUNT]). */
    val grain: Int = Grain3.NONE,
    /** v59 C1.2 dokunun davranışı ([Grain3.MOVING], [Grain3.PLANE], [Grain3.SCREEN]). */
    val grainMode: Int = Grain3.MOVING,
    val grainScale: Float = 1f,
    val grainDepth: Float = 0.6f,
    /** v59 C1.3 damga aralığı (kalınlığın katı; 0 sürekli şerit). */
    val spacing: Float = 0f,
    /** v59 C1.3 boyuna saçılma (0..1, damga aralığının katı). */
    val jitterLong: Float = 0f,
    /** v59 C1.4 eğimle ikinci renge geçiş (0..1). */
    val tiltColor: Float = 0f,
    /** v59 C1.4 ikinci renk (ARGB; 0: ana rengin koyusu). */
    val secondColor: Int = 0,
    /** v59 C1.5 ıslak kenar, yanık kenar, sulandırma, yük (1: boya bitmez), ıslaklık titreşimi. */
    val wetEdge: Float = 0f,
    val burntEdge: Float = 0f,
    val dilution: Float = 0f,
    val load: Float = 1f,
    val wetJitter: Float = 0f,
    /** v59 C1.6 malzeme ([Material3]) ve parlaklık. */
    val material: Int = Material3.TOON,
    val gloss: Float = 0.5f,
    /** v59 C1.7 damga şekli ([Stamp3]) ve rastgele dönme (0..1). */
    val stamp: Int = Stamp3.NONE,
    val stampRotation: Float = 0f,
    /** v59 C1.9 çift fırça: ikinci fırçanın ön ayar kimliği (ucu bu fırçadan, dokusu ve damgası ikinciden); null: yok. */
    val dual: String? = null,
) {
    val stabilizer: Stabilizer3 get() = Stabilizer3(streamline, stabilization, motion, expression)
    val hasColorDynamics: Boolean get() = strokeHue > 0f || strokeSat > 0f || strokeBri > 0f || stampHue > 0f || stampSat > 0f || stampBri > 0f ||
        pressureShade != 0f || tiltColor > 0f

    /** v59 C1.4 eğimle geçilen ikinci renk ([secondColor] yoksa ana rengin %45'i). */
    fun secondOf(color: Int): Int = if (secondColor != 0) secondColor else {
        val a = color and 0xFF000000.toInt()
        fun ch(sh: Int) = ((((color shr sh) and 0xFF) * 0.45f) + 0.5f).toInt().coerceIn(0, 255) shl sh
        a or ch(16) or ch(8) or ch(0)
    }

    /** Kayıt metni: ön ayar ve ondan farklı alanlar ("p=suluboya;st=0.4"). */
    fun encode(): String {
        val def = preset(preset)
        val sb = StringBuilder("p=").append(preset)
        for ((key, get) in FIELDS) {
            val v = get(this); val d = get(def)
            if (v != d) sb.append(';').append(key).append('=').append(fmt(v))
        }
        // v59 C1.4 ikinci renk onaltılık (Float'a sığmaz)
        if (secondColor != def.secondColor) sb.append(";c2=").append(String.format("%08X", secondColor))
        if (dual != def.dual && dual != null) sb.append(";du=").append(dual)
        return sb.toString()
    }

    companion object {
        const val RENDER_NORMAL = 0
        const val RENDER_GLAZE = 1
        const val RENDER_BLEND = 2

        const val PEN = "pen"
        // v59 C1.11
        const val PASTEL = "pastel"
        const val FELT = "felt"
        const val OIL = "oil"
        const val BALLPOINT = "ballpoint"
        const val CHROME = "chrome"
        const val LEAVES = "leaves"
        const val STARS = "stars"
        const val INK = "ink"
        const val MARKER = "marker"
        const val WIDE = "wide"
        const val GRAPHITE = "graphite"
        const val CHARCOAL = "charcoal"
        const val GOUACHE = "gouache"
        const val WATERCOLOR = "watercolor"
        const val SPRAY = "spray"
        const val CALLIGRAPHY = "calligraphy"

        /** B1.13 ön ayarlar: mevcut 4 fırça yeni ayarlarla ve 6 yeni ön ayar (sıra panelde de bu). */
        val PRESETS: List<BrushStyle3> = listOf(
            BrushStyle3(PEN, Brush3D.PEN, streamline = 0.2f, taperStart = 0.05f, taperEnd = 0.1f, pressureSize = 0.7f, minTip = 0.35f),
            BrushStyle3(INK, Brush3D.INK, streamline = 0.35f, taperStart = 0.15f, taperEnd = 0.25f, pressureSize = 0.8f, minTip = 0.2f),
            // v59: yarı yumuşak uç, hafif hareketli doku
            BrushStyle3(MARKER, Brush3D.MARKER, sizeScale = 1.8f, streamline = 0.15f, pressureOpacity = 0.5f, render = RENDER_GLAZE, maxOpacity = 0.6f,
                hardness = 0.7f, grain = Grain3.NOISE, grainDepth = 0.2f),
            // v59: yassı, yumuşak uç
            BrushStyle3(WIDE, Brush3D.WIDE, sizeScale = 2.6f, streamline = 0.1f, taperEnd = 0.15f, pressureSize = 0.5f, render = RENDER_BLEND,
                facing = Stroke3.FACING_PLANE, hardness = 0.5f),
            // v59: grafit dokusu (hareketli)
            BrushStyle3(GRAPHITE, Brush3D.PEN, sizeScale = 0.6f, streamline = 0.1f, taperStart = 0.05f, taperEnd = 0.05f, pressureSize = 0.4f,
                pressureOpacity = 0.8f, tiltThreshold = 0.3f, tiltWiden = 1.5f, tiltLighten = 0.5f, render = RENDER_GLAZE,
                hardness = 0.85f, grain = Grain3.NOISE, grainDepth = 0.7f),
            // v59: kaba uç, kömür dokusu düzleme sabit
            BrushStyle3(CHARCOAL, Brush3D.INK, sizeScale = 1.4f, pressureOpacity = 0.7f, tiltWiden = 1f, stampBri = 0.03f, render = RENDER_BLEND,
                facing = Stroke3.FACING_PLANE, hardness = 0.6f, grain = Grain3.CHARCOAL, grainMode = Grain3.PLANE, grainDepth = 0.8f),
            // v59: kuru fırça dokusu (hareketli)
            BrushStyle3(GOUACHE, Brush3D.INK, sizeScale = 1.6f, streamline = 0.1f, taperEnd = 0.2f, pressureSize = 0.6f, strokeHue = 0.02f,
                render = RENDER_BLEND, facing = Stroke3.FACING_PLANE, hardness = 0.85f, grain = Grain3.DRYBRUSH, grainDepth = 0.5f),
            // v59: yumuşak uç, kağıt dokusu düzleme sabit, ıslak kenar, sulandırma ve ıslaklık titreşimi
            BrushStyle3(WATERCOLOR, Brush3D.INK, sizeScale = 2f, streamline = 0.2f, taperStart = 0.2f, taperEnd = 0.3f, pressureOpacity = 0.8f,
                taperOpacity = 0.6f, strokeHue = 0.03f, strokeSat = 0.1f, render = RENDER_GLAZE, maxOpacity = 0.5f, facing = Stroke3.FACING_PLANE,
                hardness = 0.4f, grain = Grain3.PAPER, grainMode = Grain3.PLANE, grainDepth = 0.5f, wetEdge = 0.6f, dilution = 0.2f, wetJitter = 0.25f),
            // v59: nokta damgası
            BrushStyle3(SPRAY, Brush3D.MARKER, sizeScale = 2.2f, pressureOpacity = 0.6f, jitterLateral = 0.8f, fallOff = 0.6f, render = RENDER_BLEND,
                maxOpacity = 0.45f, hardness = 0.3f, spacing = 0.6f, jitterLong = 0.5f, stamp = Stamp3.DOT),
            BrushStyle3(CALLIGRAPHY, Brush3D.INK, streamline = 0.5f, taperEnd = 0.1f, pressureSize = 0.7f, nibAngle = 30f, nibMin = 0.2f, maxSize = 2f),
            // v59 C1.11 fırça kütüphanesi: yedi yeni ön ayar
            BrushStyle3(PASTEL, Brush3D.INK, sizeScale = 1.5f, pressureOpacity = 0.6f, render = RENDER_BLEND, facing = Stroke3.FACING_PLANE,
                hardness = 0.55f, grain = Grain3.PAPER, grainMode = Grain3.PLANE, grainDepth = 0.85f),
            BrushStyle3(FELT, Brush3D.MARKER, sizeScale = 1.2f, streamline = 0.15f, render = RENDER_GLAZE, maxOpacity = 0.85f, hardness = 0.9f, wetEdge = 0.25f),
            BrushStyle3(OIL, Brush3D.INK, sizeScale = 1.8f, streamline = 0.1f, pressureSize = 0.5f, render = RENDER_BLEND, facing = Stroke3.FACING_PLANE,
                hardness = 0.8f, grain = Grain3.CANVAS, grainDepth = 0.35f, material = Material3.SATIN, gloss = 0.6f),
            BrushStyle3(BALLPOINT, Brush3D.PEN, sizeScale = 0.4f, streamline = 0.25f, pressureOpacity = 0.5f, hardness = 0.95f, grain = Grain3.NOISE,
                grainDepth = 0.25f),
            BrushStyle3(CHROME, Brush3D.INK, sizeScale = 1.4f, streamline = 0.3f, material = Material3.METAL, gloss = 0.9f),
            BrushStyle3(LEAVES, Brush3D.MARKER, sizeScale = 2.4f, jitterLateral = 0.3f, strokeHue = 0.04f, stampBri = 0.08f, hardness = 0.9f,
                spacing = 0.8f, jitterLong = 0.4f, stamp = Stamp3.LEAF, stampRotation = 0.35f),
            BrushStyle3(STARS, Brush3D.MARKER, sizeScale = 2f, jitterLateral = 0.5f, stampHue = 0.08f, hardness = 0.95f, spacing = 1.4f,
                jitterLong = 0.6f, stamp = Stamp3.STAR, stampRotation = 1f),
        )

        fun preset(id: String): BrushStyle3 = PRESETS.firstOrNull { it.preset == id } ?: PRESETS[0]

        /** Eski (v2) çizginin fırçası. */
        fun forBrush(b: Brush3D): BrushStyle3 = preset(when (b) { Brush3D.PEN -> PEN; Brush3D.INK -> INK; Brush3D.MARKER -> MARKER; Brush3D.WIDE -> WIDE })

        /** [encode] metninden ayarlar (bilinmeyen alanlar yok sayılır). */
        fun decode(text: String?): BrushStyle3? {
            if (text.isNullOrEmpty()) return null
            val parts = text.split(';')
            val id = parts.firstOrNull()?.takeIf { it.startsWith("p=") }?.substring(2) ?: return null
            var s = preset(id).copy(preset = id)
            for (kv in parts.drop(1)) {
                val i = kv.indexOf('=')
                if (i <= 0) continue
                if (kv.substring(0, i) == "du") {
                    val d = kv.substring(i + 1)
                    if (PRESETS.any { it.preset == d }) s = s.copy(dual = d)
                    continue
                }
                if (kv.substring(0, i) == "c2") {
                    kv.substring(i + 1).toLongOrNull(16)?.let { s = s.copy(secondColor = it.toInt()) }
                    continue
                }
                val v = kv.substring(i + 1).toFloatOrNull() ?: continue
                SETTERS[kv.substring(0, i)]?.let { s = it(s, v) }
            }
            return s
        }

        private fun fmt(v: Float): String = if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

        /** Kayıt anahtarları (Swift ile aynı). */
        private val FIELDS: List<Pair<String, (BrushStyle3) -> Float>> = listOf(
            "sz" to { it.sizeScale }, "sl" to { it.streamline }, "sb" to { it.stabilization }, "mf" to { it.motion }, "ex" to { it.expression },
            "ts" to { it.taperStart }, "te" to { it.taperEnd }, "mt" to { it.minTip }, "to" to { it.taperOpacity },
            "ps" to { it.pressureSize }, "po" to { it.pressureOpacity }, "tt" to { it.tiltThreshold }, "tw" to { it.tiltWiden }, "tl" to { it.tiltLighten },
            "na" to { it.nibAngle }, "nm" to { it.nibMin }, "jl" to { it.jitterLateral }, "fo" to { it.fallOff },
            "sh" to { it.strokeHue }, "ss" to { it.strokeSat }, "sv" to { it.strokeBri }, "dh" to { it.stampHue }, "ds" to { it.stampSat }, "dv" to { it.stampBri },
            "pc" to { it.pressureShade }, "vs" to { it.speedSize }, "vo" to { it.speedOpacity }, "rm" to { it.render.toFloat() }, "mo" to { it.maxOpacity },
            "mn" to { it.minSize }, "mx" to { it.maxSize }, "fc" to { it.facing.toFloat() },
            // v59 C1.1–C1.7
            "hd" to { it.hardness }, "rd" to { it.roundness }, "ta" to { it.tipAngle }, "gr" to { it.grain.toFloat() },
            "gm" to { it.grainMode.toFloat() }, "gs" to { it.grainScale }, "gd" to { it.grainDepth }, "sp" to { it.spacing },
            "jo" to { it.jitterLong }, "tc" to { it.tiltColor }, "we" to { it.wetEdge }, "be" to { it.burntEdge }, "di" to { it.dilution },
            "ld" to { it.load }, "wj" to { it.wetJitter }, "mk" to { it.material.toFloat() }, "gl" to { it.gloss }, "sk" to { it.stamp.toFloat() },
            "sr" to { it.stampRotation },
        )

        private val SETTERS: Map<String, (BrushStyle3, Float) -> BrushStyle3> = mapOf(
            "sz" to { s, v -> s.copy(sizeScale = v) }, "sl" to { s, v -> s.copy(streamline = v) }, "sb" to { s, v -> s.copy(stabilization = v) },
            "mf" to { s, v -> s.copy(motion = v) }, "ex" to { s, v -> s.copy(expression = v) }, "ts" to { s, v -> s.copy(taperStart = v) },
            "te" to { s, v -> s.copy(taperEnd = v) }, "mt" to { s, v -> s.copy(minTip = v) }, "to" to { s, v -> s.copy(taperOpacity = v) },
            "ps" to { s, v -> s.copy(pressureSize = v) }, "po" to { s, v -> s.copy(pressureOpacity = v) }, "tt" to { s, v -> s.copy(tiltThreshold = v) },
            "tw" to { s, v -> s.copy(tiltWiden = v) }, "tl" to { s, v -> s.copy(tiltLighten = v) }, "na" to { s, v -> s.copy(nibAngle = v) },
            "nm" to { s, v -> s.copy(nibMin = v) }, "jl" to { s, v -> s.copy(jitterLateral = v) }, "fo" to { s, v -> s.copy(fallOff = v) },
            "sh" to { s, v -> s.copy(strokeHue = v) }, "ss" to { s, v -> s.copy(strokeSat = v) }, "sv" to { s, v -> s.copy(strokeBri = v) },
            "dh" to { s, v -> s.copy(stampHue = v) }, "ds" to { s, v -> s.copy(stampSat = v) }, "dv" to { s, v -> s.copy(stampBri = v) },
            "pc" to { s, v -> s.copy(pressureShade = v) }, "vs" to { s, v -> s.copy(speedSize = v) }, "vo" to { s, v -> s.copy(speedOpacity = v) },
            "rm" to { s, v -> s.copy(render = v.toInt()) }, "mo" to { s, v -> s.copy(maxOpacity = v) }, "mn" to { s, v -> s.copy(minSize = v) },
            "mx" to { s, v -> s.copy(maxSize = v) }, "fc" to { s, v -> s.copy(facing = v.toInt()) },
            "hd" to { s, v -> s.copy(hardness = v) }, "rd" to { s, v -> s.copy(roundness = v) }, "ta" to { s, v -> s.copy(tipAngle = v) },
            "gr" to { s, v -> s.copy(grain = v.toInt()) }, "gm" to { s, v -> s.copy(grainMode = v.toInt()) }, "gs" to { s, v -> s.copy(grainScale = v) },
            "gd" to { s, v -> s.copy(grainDepth = v) }, "sp" to { s, v -> s.copy(spacing = v) }, "jo" to { s, v -> s.copy(jitterLong = v) },
            "tc" to { s, v -> s.copy(tiltColor = v) }, "we" to { s, v -> s.copy(wetEdge = v) }, "be" to { s, v -> s.copy(burntEdge = v) },
            "di" to { s, v -> s.copy(dilution = v) }, "ld" to { s, v -> s.copy(load = v) }, "wj" to { s, v -> s.copy(wetJitter = v) },
            "mk" to { s, v -> s.copy(material = v.toInt()) }, "gl" to { s, v -> s.copy(gloss = v) }, "sk" to { s, v -> s.copy(stamp = v.toInt()) },
            "sr" to { s, v -> s.copy(stampRotation = v) },
        )
    }
}

/**
 * v58 B1 dinamikler (Swift `Dynamics3` ile aynı hesap): örnek başına kalınlık çarpanı, örtücülük ve renk.
 *
 * Girdiler örnek başına (yeniden örneklenmiş çizginin noktaları): yay uzunluğu [s] (toplam [total]), basınç (parmakta
 * 1), eğim (0 dik, 1 yatık), hız (0..1), ekrandaki yön açısı (radyan) ve kalemin yönü (0..1; 0 bilinmiyor).
 */
object Dynamics3 {
    class Result(val widths: FloatArray, val opacities: FloatArray?, val colors: IntArray?)

    private fun smooth(edge: Float): Float { val t = edge.coerceIn(0f, 1f); return t * t * (3f - 2f * t) }

    /** v59 C1.5 yükün örtücülüğe etkisi: [load] arttıkça boya daha uzun yolda biter (kalınlığın 4..64 katı). */
    fun loadFactor(s: Float, width: Float, load: Float): Float {
        if (width <= 0f) return 1f
        val len = width * (4f + 60f * load.coerceIn(0f, 1f))
        return max(0.12f, 1f - smooth(s / len) * 0.88f)
    }

    private const val WET_SALT = 0x3E7A11C5

    fun apply(
        style: BrushStyle3, s: FloatArray, total: Float, pressures: FloatArray?, tilts: FloatArray?, speeds: FloatArray?,
        dirs: FloatArray?, orients: FloatArray?, color: Int, seed: Int, baseWidth: Float = 0f,
    ): Result {
        val n = s.size
        val widths = FloatArray(n)
        val ops = FloatArray(n)
        val ls = style.taperStart * total
        val le = style.taperEnd * total
        var anyOpacity = false
        for (i in 0 until n) {
            val p = pressures?.getOrNull(i)?.coerceIn(0f, 1f) ?: 1f
            val v = speeds?.getOrNull(i)?.coerceIn(0f, 1f) ?: 0f
            val tilt = tilts?.getOrNull(i)?.coerceIn(0f, 1f) ?: 0f
            val te = if (style.tiltThreshold >= 1f) 0f else max(0f, (tilt - style.tiltThreshold) / (1f - style.tiltThreshold))
            val ts = if (ls > 0f) smooth(s[i] / ls) else 1f
            val tend = if (le > 0f) smooth((total - s[i]) / le) else 1f
            val taper = ts * tend
            val tp = style.minTip + (1f - style.minTip) * taper
            var nib = 1f
            // B1.5 yassı uç; v59 C1.1 elips uç (yuvarlaklık < 1): kalınlık çizginin uca göre yönüyle değişir
            val flat = style.nibAngle >= 0f
            if ((flat || style.roundness < 0.999f) && dirs != null) {
                val o = orients?.getOrNull(i) ?: 0f
                val minor = if (flat) style.nibMin else style.roundness.coerceIn(0.1f, 1f)
                val deg = if (flat) style.nibAngle else style.tipAngle
                val nibRad = if (o > 0f) o * 2f * PI_F else deg * PI_F / 180f
                nib = minor + (1f - minor) * abs(sin(dirs[i] - nibRad))
            }
            val w = (1f + (p - 1f) * style.pressureSize) * (1f - v * style.speedSize) * (1f + style.tiltWiden * te) * tp * nib
            widths[i] = w.coerceIn(style.minSize, style.maxSize)
            val fall = if (total > 0f) 1f - style.fallOff * (s[i] / total) else 1f
            val o = (1f + (p - 1f) * style.pressureOpacity) * (1f - v * style.speedOpacity) * (1f - style.tiltLighten * te) * fall *
                (1f + (taper - 1f) * style.taperOpacity)
            // v59 C1.5 sulandırma (daha saydam) ve yük (uzun çizgide boya biter; 1: bitmez)
            val load = if (style.load < 0.999f) loadFactor(s[i], baseWidth, style.load) else 1f
            ops[i] = (o * (1f - 0.7f * style.dilution) * load).coerceIn(0f, 1f)
        }
        // v59 C1.5 ıslaklık titreşimi: örtücülükte yumuşak, tohumlu dalgalanma (renk dizisinden ayrı üreteç)
        if (style.wetJitter > 0f && n > 0) {
            val rng = Rng3(seed xor WET_SALT)
            val step = max(1, n / 12)
            val knots = FloatArray(n / step + 2) { 1f - style.wetJitter * 0.6f * rng.nextFloat() }
            for (i in 0 until n) {
                val f = i / step; val t = (i % step) / step.toFloat()
                ops[i] = (ops[i] * (knots[f] + (knots[f + 1] - knots[f]) * t)).coerceIn(0f, 1f)
            }
        }
        for (i in 0 until n) if (ops[i] < 0.999f) anyOpacity = true
        var colors: IntArray? = null
        if (style.hasColorDynamics) {
            val rng = Rng3(seed)
            val hsv = rgbToHsv(color)
            val h0 = hsv[0] + rng.nextSigned() * style.strokeHue
            val s0 = hsv[1] + rng.nextSigned() * style.strokeSat
            val v0 = hsv[2] + rng.nextSigned() * style.strokeBri
            val second = style.secondOf(color)
            colors = IntArray(n) { i ->
                val p = pressures?.getOrNull(i)?.coerceIn(0f, 1f) ?: 1f
                val h = h0 + rng.nextSigned() * style.stampHue
                val sat = s0 + rng.nextSigned() * style.stampSat
                val bri = v0 + rng.nextSigned() * style.stampBri + style.pressureShade * (p - 0.5f) * 2f
                val c = hsvToRgb(h, sat.coerceIn(0f, 1f), bri.coerceIn(0f, 1f), (color ushr 24) and 0xFF)
                // v59 C1.4 eğimle ikinci renge geçiş (eşikten sonraki eğim)
                if (style.tiltColor > 0f) {
                    val tilt = tilts?.getOrNull(i)?.coerceIn(0f, 1f) ?: 0f
                    val te = if (style.tiltThreshold >= 1f) 0f else max(0f, (tilt - style.tiltThreshold) / (1f - style.tiltThreshold))
                    mix(c, second, style.tiltColor * te)
                } else c
            }
        }
        return Result(widths, if (anyOpacity) ops else null, colors)
    }

    /** İki ARGB rengin karışımı (alfa ilk renginki). */
    fun mix(a: Int, b: Int, t0: Float): Int {
        val t = t0.coerceIn(0f, 1f)
        fun ch(sh: Int): Int { val x = (a shr sh) and 0xFF; val y = (b shr sh) and 0xFF; return ((x + (y - x) * t) + 0.5f).toInt().coerceIn(0, 255) shl sh }
        return (a and 0xFF000000.toInt()) or ch(16) or ch(8) or ch(0)
    }

    /** ARGB → (ton 0..1, doygunluk, açıklık). */
    fun rgbToHsv(c: Int): FloatArray {
        val r = ((c shr 16) and 0xFF) / 255f; val g = ((c shr 8) and 0xFF) / 255f; val b = (c and 0xFF) / 255f
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
        var h = 0f
        if (d > 1e-6f) {
            h = when (mx) {
                r -> ((g - b) / d) / 6f
                g -> ((b - r) / d + 2f) / 6f
                else -> ((r - g) / d + 4f) / 6f
            }
            if (h < 0f) h += 1f
        }
        return floatArrayOf(h, if (mx > 1e-6f) d / mx else 0f, mx)
    }

    /** (ton, doygunluk, açıklık) → ARGB (ton döner). */
    fun hsvToRgb(h0: Float, s: Float, v: Float, alpha: Int): Int {
        var h = h0 - kotlin.math.floor(h0)
        h *= 6f
        val i = h.toInt().coerceIn(0, 5)
        val f = h - i
        val p = v * (1f - s); val q = v * (1f - s * f); val t = v * (1f - s * (1f - f))
        val (r, g, b) = when (i) { 0 -> Triple(v, t, p); 1 -> Triple(q, v, p); 2 -> Triple(p, v, t); 3 -> Triple(p, q, v); 4 -> Triple(t, p, v); else -> Triple(v, p, q) }
        fun ch(x: Float) = (x * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (alpha shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }

    /** Yay uzunlukları (dünya noktaları, x y z üçlüleri). */
    fun arcLengths(points: FloatArray): FloatArray {
        val n = points.size / 3
        val out = FloatArray(n)
        for (i in 1 until n) {
            val dx = points[3 * i] - points[3 * i - 3]; val dy = points[3 * i + 1] - points[3 * i - 2]; val dz = points[3 * i + 2] - points[3 * i - 1]
            out[i] = out[i - 1] + sqrt(dx * dx + dy * dy + dz * dz)
        }
        return out
    }

    private const val PI_F = 3.1415927f
}
