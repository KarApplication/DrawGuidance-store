package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.vector.INK_COLOR
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VPath
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round

/*
 * v64 K13 (fen planı F3, F5–F9, kimya Madde 8, biyoloji B1–B8) yeni parametreli şekillerin ortak araçları. Modeller
 * (`Sci*.kt`) yalnız burada tanımlı küçük kümeyle, Double koordinatlarla yazılır; iOS karşılıkları
 * `ios/tools/sci-port/port.py` ile üretilir (elle değiştirilmez). `SciKit.swift` bu dosyanın elle yazılmış eşidir.
 */

internal fun rd(d: Double): Double = d * PI / 180
internal fun dg(r: Double): Double = r * 180 / PI
internal fun nm(v: Double, d: Int = 2): String = ParamModel.num(v, d)
internal fun pw(a: Double, b: Double): Double = a.pow(b)
internal fun md(a: Double, b: Double): Double = a - b * floor(a / b)
internal fun rnd(a: Double): Double = round(a)
internal fun sc(x: Double, a: Double, b: Double): Double = x.coerceIn(a, b)
internal fun pick(c: Boolean, a: Double, b: Double): Double = if (c) a else b
internal fun sel(c: Boolean, a: String, b: String): String = if (c) a else b
internal fun mix(a: Double, b: Double, t: Double): Double = a + (b - a) * t
internal fun span(n: Int): List<Int> = List(max(n, 0)) { it }

/** Büyük/küçük sayılar: 4 anlamlı basamak, gerekirse "·10ⁿ". */
internal fun big(v: Double): String {
    if (!v.isFinite()) return nm(v)
    if (v == 0.0 || (abs(v) >= 0.01 && abs(v) < 100000)) return nm(v, if (abs(v) < 1) 4 else 2)
    val e = floor(kotlin.math.log10(abs(v)) + 1e-12).toInt()
    val sup = e.toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹".getOrElse(it - '0') { '⁻' } }.joinToString("")
    return "${nm(v / 10.0.pow(e))}·10$sup"
}

internal fun numP(key: String, symbol: String, title: String, def: Double, min: Double, max: Double, step: Double, unit: String = ""): ParamDef =
    ParamDef(key, symbol, title, default = def, min = min, max = max, step = step, unit = unit)
internal fun angP(key: String, symbol: String, title: String, def: Double, min: Double, max: Double, step: Double = 5.0): ParamDef =
    ParamDef(key, symbol, title, ParamKind.ANGLE, def, min, max, step, "°")
internal fun intP(key: String, symbol: String, title: String, def: Double, min: Double, max: Double, unit: String = ""): ParamDef =
    ParamDef(key, symbol, title, ParamKind.INT, def, min, max, 1.0, unit)
/** Seçenek: ilk seçenek varsayılandır; adları [SciChoices]'ta. */
internal fun optP(key: String, title: String, ids: List<String>): ParamDef = ParamDef(key, "", title, ParamKind.TEXT, defaultText = ids[0], choices = ids)
/** Aç/kapa. */
internal fun togP(key: String, title: String, id: String): ParamDef = ParamDef(key, "", title, ParamKind.TEXT, choices = listOf(id))
/** Serbest yazı (ör. DNA dizisi). */
internal fun txtP(key: String, title: String, def: String): ParamDef = ParamDef(key, "", title, ParamKind.TEXT, defaultText = def)

/** Metin araçları (iki platformda aynı): harfler, ayrılmış parçalar, büyük harf, son ek. */
internal fun chars(s: String): List<String> = s.map { it.toString() }
internal fun parts(s: String, sep: String): List<String> = s.split(sep).map { it.trim() }.filter { it != "" }
internal fun upr(s: String): String = s.uppercase(java.util.Locale.ROOT)
internal fun lwr(s: String): String = s.lowercase(java.util.Locale.ROOT)
internal fun has(s: String, x: String): Boolean = s.contains(x)
internal fun joined(l: List<String>, sep: String): String = l.joinToString(sep)

private fun hexOf(s: String): IntArray { val v = s.drop(1).take(6).toInt(16); return intArrayOf(v shr 16, (v shr 8) and 255, v and 255) }
private val mixed = java.util.concurrent.ConcurrentHashMap<String, String>()
/** İki rengin karışımı ([t] 0: [a], 1: [b]). */
internal fun mixC(a: String, b: String, t: Double): String = mixed.getOrPut("$a$b${(t * 1000).toInt()}") {
    val x = hexOf(a); val y = hexOf(b); val q = (t * 1000).toInt() / 1000.0
    "#" + (0..2).joinToString("") { val v = floor(x[it] + (y[it] - x[it]) * q + 0.5).toInt().coerceIn(0, 255); "0123456789ABCDEF"[v / 16].toString() + "0123456789ABCDEF"[v % 16] }
}

/** Etiket dili: uygulama [look]'u verir (dil kodu, boşsa uygulamanın dili; Türkçe ad → ad). Yazıya eklenen [KEEP] yeniden çevrilmesini önler. */
object SciLang {
    internal const val KEEP = "\u200B"
    @Volatile var look: (String, String) -> String = { _, s -> s }
    internal fun name(lang: String, s: String): String = look(lang, s)
    /** Ondalık işareti: Türkçe, Rusça ve Kazakçada virgül, öteki dillerde nokta. */
    @Volatile var decimal: Char = ','
    /** Şeklin içindeki yazı uygulamanın dilinde (tek harfli simgeler ve formüller olduğu gibi kalır). */
    internal fun drawn(s: String): String = if (s.endsWith(KEEP) || !hasWord(s)) s else look("", s)
    private fun hasWord(s: String): Boolean { var n = 0; for (c in s) { n = if (c.isLetter() && c.isLowerCase()) n + 1 else 0; if (n >= 3) return true }; return false }
}

/** Birim kutuya değil sanal tuvale Double koordinatlarla çizen kalem. */
internal class Pen(val b: VectorBuilder, val lb: Lb) {
    fun line(x1: Double, y1: Double, x2: Double, y2: Double): VectorBuilder.Part = b.line(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat())
    fun rect(x: Double, y: Double, w: Double, h: Double): VectorBuilder.Part = b.rect(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat())
    fun rrect(x: Double, y: Double, w: Double, h: Double, r: Double): VectorBuilder.Part = b.roundRect(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), r.toFloat())
    fun circle(x: Double, y: Double, r: Double): VectorBuilder.Part = b.circle(x.toFloat(), y.toFloat(), r.toFloat())
    fun oval(x: Double, y: Double, rx: Double, ry: Double, rot: Double = 0.0): VectorBuilder.Part = b.ellipse(x.toFloat(), y.toFloat(), rx.toFloat(), ry.toFloat(), rot.toFloat())
    /** Açılar derece; y aşağı olduğundan saat yönü pozitif. */
    fun arc(x: Double, y: Double, rx: Double, ry: Double, start: Double, sweep: Double): VectorBuilder.Part = b.arc(x.toFloat(), y.toFloat(), rx.toFloat(), ry.toFloat(), start.toFloat(), sweep.toFloat())
    /** Köşeler x1, y1, x2, y2… */
    fun poly(xy: List<Double>, closed: Boolean = false): VectorBuilder.Part = b.points(List(xy.size / 2) { P(xy[it * 2].toFloat(), xy[it * 2 + 1].toFloat()) }, closed)
    fun smooth(xy: List<Double>, closed: Boolean = false): VectorBuilder.Part = b.points(VectorBuilder.catmullRom(List(xy.size / 2) { P(xy[it * 2].toFloat(), xy[it * 2 + 1].toFloat()) }, closed), closed)
    fun dot(x: Double, y: Double, r: Double = 0.014, color: String = INK_COLOR): VectorBuilder.Part = circle(x, y, r).fill(color).noStroke()
    fun hatch(x1: Double, y1: Double, x2: Double, y2: Double, side: Double = 1.0) { b.hatch(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), side.toFloat()) }
    fun coil(x1: Double, y1: Double, x2: Double, y2: Double, turns: Int, r: Double) { b.coil(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), turns, r.toFloat()) }
    /** Yazının yaklaşık genişliği. */
    fun tw(s: String, size: Double): Double = lb.width(SciLang.drawn(s), size.toFloat()).toDouble()
    fun ray(xy: List<Double>, color: String = Sc.RAY) { b.ray(*FloatArray(xy.size) { xy[it].toFloat() }, color = color) }

    /** Ortalı ve sola dayalı yazı. */
    fun txt(x: Double, y: Double, s: String, size: Double = 0.055, color: String = INK_COLOR): VectorBuilder.Part = lb.c(x.toFloat(), y.toFloat(), s, size.toFloat(), if (color == INK_COLOR) null else color)
    fun txtL(x: Double, y: Double, s: String, size: Double = 0.055, color: String = INK_COLOR): VectorBuilder.Part = lb.t(x.toFloat(), (y - size * 0.52).toFloat(), s, size.toFloat(), if (color == INK_COLOR) null else color)

    /** Adı ucunda yazan vektör; boyu 0,02'den kısaysa çizilmez. */
    fun vec(x1: Double, y1: Double, x2: Double, y2: Double, name: String = "", color: String = INK_COLOR) {
        val l = hypot(x2 - x1, y2 - y1)
        if (l < 0.02) return
        b.vec(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), head = 0.035f, color = if (color == INK_COLOR) null else color, width = 1.2f)
        if (name.isNotEmpty()) b.arrowGroup { txt(x2 + (x2 - x1) / l * 0.05, y2 + (y2 - y1) / l * 0.05, name, 0.055, color) }
    }
    /** Ölçü çizgisi; adı ortada. */
    fun dim(x1: Double, y1: Double, x2: Double, y2: Double, name: String = "") {
        val l = hypot(x2 - x1, y2 - y1)
        if (l < 0.05) return
        b.dim(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), 0.028f)
        if (name.isNotEmpty()) txt((x1 + x2) / 2 + (y1 - y2) / l * 0.045, (y1 + y2) / 2 + (x2 - x1) / l * 0.045, name)
    }
    /** Üzerinde yazısı olan kutu. */
    fun box(cx: Double, cy: Double, w: Double, h: Double, s: String = "", color: String = Sc.BLOCK): VectorBuilder.Part {
        val r = rect(cx - w / 2, cy - h / 2, w, h).fill(color).width(1.1f)
        if (s.isNotEmpty()) txt(cx, cy, s)
        return r
    }
    /** Okun yalnız ucu. */
    fun head(x: Double, y: Double, dx: Double, dy: Double, color: String = INK_COLOR) { b.arrowHead(x.toFloat(), y.toFloat(), dx.toFloat(), dy.toFloat(), 0.035f, filled = true).fill(color).width(0.6f) }

    /** Eksenler: başlangıç sol altta ([x],[y]); genişlik [w], yükseklik [h] yukarı. */
    fun axes(x: Double, y: Double, w: Double, h: Double, xl: String, yl: String) {
        vec(x, y, x + w, y); vec(x, y, x, y - h)
        txt(x + w, y + 0.045, xl, 0.045); txt(x, y - h - 0.035, yl, 0.045)
    }
    /** y = f(t), t: 0..[xm]; [y0]..[y1] aralığı [h]'ye düşer, dışarısı kesilir. */
    fun graph(x: Double, y: Double, w: Double, h: Double, xm: Double, y0: Double, y1: Double, color: String, f: (Double) -> Double): VectorBuilder.Part {
        val n = 160
        val xy = ArrayList<Double>()
        for (i in 0..n) { val t = xm * i / n; val q = ((f(t) - y0) / (y1 - y0)).coerceIn(0.0, 1.0); xy += x + w * i / n; xy += y - h * q }
        return poly(xy).stroke(color).width(1.5f)
    }
    /** Yatay direnç (zikzak) [x1]..[x2], y. */
    fun resistor(x1: Double, x2: Double, y: Double, name: String = "") {
        val m = (x1 + x2) / 2; val a = 0.09
        line(x1, y, m - a, y); line(m + a, y, x2, y)
        val xy = ArrayList<Double>(); xy += m - a; xy += y
        for (i in 0 until 6) { xy += m - a + a * 2 * (i + 0.5) / 6; xy += y + if (i % 2 == 0) -0.035 else 0.035 }
        xy += m + a; xy += y
        poly(xy).width(1.2f)
        if (name.isNotEmpty()) txt(m, y - 0.075, name, 0.048)
    }
    /** Düşey direnç. */
    fun resistorV(x: Double, y1: Double, y2: Double, name: String = "") {
        val m = (y1 + y2) / 2; val a = 0.09
        line(x, y1, x, m - a); line(x, m + a, x, y2)
        val xy = ArrayList<Double>(); xy += x; xy += m - a
        for (i in 0 until 6) { xy += x + if (i % 2 == 0) -0.035 else 0.035; xy += m - a + a * 2 * (i + 0.5) / 6 }
        xy += x; xy += m + a
        poly(xy).width(1.2f)
        if (name.isNotEmpty()) txtL(x + 0.05, m, name, 0.048)
    }
    /** Düşey teldeki pil (artı ucu üstte). */
    fun cellV(x: Double, y1: Double, y2: Double, name: String = "") {
        val m = (y1 + y2) / 2
        line(x, y1, x, m - 0.02); line(x, m + 0.02, x, y2)
        line(x - 0.07, m - 0.02, x + 0.07, m - 0.02).width(1.3f); line(x - 0.035, m + 0.02, x + 0.035, m + 0.02).width(2.6f)
        txt(x + 0.075, m - 0.055, "+", 0.045)
        if (name.isNotEmpty()) txt(x - 0.12, m, name, 0.048)
    }
    /** Kondansatör (düşey telde). */
    fun capV(x: Double, y1: Double, y2: Double, name: String = "") {
        val m = (y1 + y2) / 2
        line(x, y1, x, m - 0.02); line(x, m + 0.02, x, y2)
        line(x - 0.07, m - 0.02, x + 0.07, m - 0.02).width(1.6f); line(x - 0.07, m + 0.02, x + 0.07, m + 0.02).width(1.6f)
        if (name.isNotEmpty()) txtL(x + 0.085, m, name, 0.048)
    }
    /** Daire içinde harfli ölçü aleti ya da ampul ("×"). */
    fun meter(x: Double, y: Double, s: String, r: Double = 0.06, color: String = "#FFFFFF"): VectorBuilder.Part { val c = circle(x, y, r).fill(color).width(1.2f); txt(x, y, s, r); return c }
}

internal fun VectorBuilder.Part.wd(w: Double): VectorBuilder.Part = width(w.toFloat())
internal fun VectorBuilder.Part.op(a: Double): VectorBuilder.Part = alpha(a.toFloat())

/** Yeni fen şekillerinin tabanı: çizimin tamamı [paint]'te; hareketliler [ParamValues.time]'ı (`v.time ?: 0.0`) kullanır. */
internal abstract class SciModel(id: String, title: String, w: Double, h: Double, tags: String, square: Boolean = false) :
    ParamModel(id, title, w.toFloat(), h.toFloat(), if (square) com.karapp.drawguidance.content.library.Fit.SQUARE else com.karapp.drawguidance.content.library.Fit.BOX, tags = tags.split(", ")) {
    override fun label(v: ParamValues): List<String> = emptyList()
    override fun steps(v: ParamValues): List<String> = emptyList()
    override val labelSize = 0.055f
    abstract fun paint(p: Pen, v: ParamValues)
    open fun grips(v: ParamValues): List<Grip> = emptyList()
    open fun pull(v: ParamValues, key: String, x: Double, y: Double): Map<String, Double> = emptyMap()
    final override fun draw(b: VectorBuilder, lb: Lb, v: ParamValues) = paint(Pen(b, lb), v)
    final override fun handles(v: ParamValues): List<ParamHandle> = grips(v).map { ParamHandle(it.key, it.x.toFloat(), it.y.toFloat()) }
    final override fun drag(v: ParamValues, key: String, x: Float, y: Float): Map<String, Double>? = pull(v, key, x.toDouble(), y.toDouble()).ifEmpty { null }
    /** [formula]'nın adımları. */
    fun st(formula: String, v: ParamValues): List<String> = stepsFor(formula, v)
}

/** Tutamak: Double koordinatlı. */
internal class Grip(val key: String, val x: Double, val y: Double)

/** Canlandırma süresi (durgunken 0). */
internal fun tm(v: ParamValues): Double = v.time ?: 0.0
internal fun gravP(): ParamDef = ParamDef("g", "g", "Yer çekimi ivmesi", default = 9.8, min = 0.5, max = 30.0, step = 0.1, unit = "m/s²", advanced = true)

/** v64 K13'te eklenen parametreli şekiller (kütüphanedeki sırayla). */
internal val SCI_PHYSICS: List<ParamModel> get() = SCI_MECHANICS + SCI_MATTER + SCI_ELECTRIC + SCI_WAVES
internal val SCI_BIOLOGY: List<ParamModel> get() = SCI_CELL + SCI_ECOLOGY + SCI_BODY
internal val SCI_MODELS: List<ParamModel> get() = SCI_PHYSICS + SCI_CHEMISTRY + SCI_BIOLOGY + SCI_ORGANS + SCI_SOLIDS + SCI_LAB + SCI_SPACE
internal fun <T> ArrayList<T>.dropLast1() { removeAt(size - 1) }
