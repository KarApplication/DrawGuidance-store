package com.karapp.drawguidance.perf

import androidx.compose.ui.geometry.Offset
import com.karapp.drawguidance.content.comic.ComicLines
import com.karapp.drawguidance.content.comic.ComicLinesKind
import com.karapp.drawguidance.content.comic.ComicTones
import com.karapp.drawguidance.data.model.BalloonSpec
import com.karapp.drawguidance.data.model.BalloonStyle
import com.karapp.drawguidance.data.model.BrushParams
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.ClipMask
import com.karapp.drawguidance.data.model.DualBrush
import com.karapp.drawguidance.data.model.GrainSpec
import com.karapp.drawguidance.data.model.ImageWarp
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.RasterFx
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TextBox
import com.karapp.drawguidance.data.model.TextFont
import com.karapp.drawguidance.data.model.TextSpec
import com.karapp.drawguidance.data.model.ToneFill
import com.karapp.drawguidance.data.model.VectorStyle
import com.karapp.drawguidance.data.model.WaveSpec
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.drawing.TextRenderer

/**
 * v68 performans planı (O14, U7) test sahneleri. Hem birim testleri (altın görüntü, JVM ölçümü) hem öykünücü ölçümü aynı
 * sahneleri kullanır; rastgelelik sabit tohumludur, aynı sahne her yerde birebir aynıdır. iOS aynı sahneleri bu sınıfın
 * ürettiği `.bin` dosyalarından okur (`PerfSceneExport`).
 */
object PerfScenes {
    class Scene(val name: String, val title: String, val width: Int, val height: Int, val pages: List<List<Stroke>>, val layers: List<Layer> = listOf(Layer.Default)) {
        val strokes: List<Stroke> get() = pages.first()
    }

    /** Sabit tohumlu üreteç (java.util.Random'dan bağımsız; Swift'te de aynı yazılabilir). */
    class Rnd(seed: Int) {
        private var s = if (seed == 0) 1 else seed
        private fun next(): Int { var x = s; x = x xor (x shl 13); x = x xor (x ushr 17); x = x xor (x shl 5); s = x; return x }
        fun f(): Float = (next() ushr 8) / 16777216f
        fun f(a: Float, b: Float): Float = a + (b - a) * f()
        fun i(n: Int): Int = (f() * n).toInt().coerceIn(0, n - 1)
    }

    private val COLORS = listOf("#1E1E1E", "#D1495B", "#00798C", "#EDAE49", "#30638E", "#6A4C93", "#2A9D8F", "#8D6E63")
    private val INKS = listOf(
        BrushType.INK_PEN, BrushType.PENCIL, BrushType.MARKER, BrushType.SOFT_ROUND, BrushType.CALLIGRAPHY, BrushType.HARD_ROUND,
        BrushType.FINELINER, BrushType.CHARCOAL,
    )
    private val SHAPES = listOf(ShapeKind.RECTANGLE, ShapeKind.CIRCLE, ShapeKind.ROUNDED_RECT, ShapeKind.TRIANGLE, ShapeKind.HEART)

    private fun q(v: Float): Float = com.karapp.drawguidance.data.local.ContentCodec.quantize(v)

    /** Yürüyen kalem izi: [n] nokta, [step] aralık. */
    fun scribble(r: Rnd, id: String, x0: Float, y0: Float, n: Int, step: Float, type: BrushType, size: Float, color: String, order: Int, layer: String? = null): Stroke {
        var x = x0; var y = y0; var a = r.f(0f, 6.28f)
        val pts = ArrayList<StrokePoint>(n)
        repeat(n) {
            a += r.f(-0.35f, 0.35f)
            x += StrictMath.cos(a.toDouble()).toFloat() * step; y += StrictMath.sin(a.toDouble()).toFloat() * step
            pts += StrokePoint(q(x), q(y))
        }
        return Stroke(id, pts, color, type, size, 1f, order, layerId = layer)
    }

    fun shape(kind: ShapeKind, id: String, l: Float, t: Float, w: Float, h: Float, fill: String?, order: Int, layer: String? = null, stroke: Float = 3f, tone: ToneFill? = null): Stroke =
        ShapeFactory.build(kind, Offset(l, t), Offset(l + w, t + h), ShapeStyle(strokeColorHex = "#1E1E1E", strokeWidth = stroke, fillColorHex = fill, tone = tone), id = id, order = order)!!.copy(layerId = layer)

    fun fx(s: Stroke, vararg f: String): Stroke = s.copy(style2 = (s.style2 ?: VectorStyle()).copy(rasterFx = f.map { RasterFx(it) }))

    fun balloon(id: String, text: String, x: Float, y: Float, width: Float, size: Float, style: BalloonStyle, order: Int): Stroke {
        val spec = TextSpec(text, TextFont.SANS, box = TextBox(width = width, balloon = BalloonSpec(style)))
        return Stroke(id, TextRenderer.quadAt(spec, size, x, y), "#111111", BrushType.TEXT, size, 1f, order, text = spec)
    }

    /** S1: [inks] fırça izi + [objects] nesne, 8 katman (2'si çarpma modunda, 1'i kırpmalı). */
    fun s1(inks: Int = 2000, objects: Int = 300): Scene {
        val r = Rnd(11)
        val layers = List(8) { i ->
            val id = if (i == 0) Layer.BASE else "k$i"
            Layer(id, "Katman ${i + 1}", opacity = if (i == 6) 0.6f else 1f, blend = if (i == 2 || i == 5) LayerBlend.MULTIPLY else LayerBlend.NORMAL, clipToBelow = i == 4)
        }
        val out = ArrayList<Stroke>()
        for (li in layers.indices) {
            val lid = layers[li].id
            repeat(inks / 8) { out += scribble(r, "s1i$li-$it", r.f(0f, 2000f), r.f(0f, 2000f), 40, 7f, INKS[r.i(INKS.size)], r.f(3f, 22f), COLORS[r.i(COLORS.size)], out.size, lid) }
            repeat(objects / 8 + if (li < objects % 8) 1 else 0) {
                out += shape(SHAPES[r.i(SHAPES.size)], "s1o$li-$it", q(r.f(0f, 1800f)), q(r.f(0f, 1800f)), q(r.f(40f, 220f)), q(r.f(40f, 220f)), COLORS[r.i(COLORS.size)], out.size, lid)
            }
        }
        return Scene("S1", "$inks çizgi + $objects nesne, 8 katman", 2000, 2000, listOf(out), layers)
    }

    /** S2: [n] elemana gölge + Gauss bulanıklığı + dış parıltı (canlı efekt). */
    fun s2(n: Int = 50): Scene {
        val r = Rnd(22)
        val out = List(n) { i ->
            val s = shape(SHAPES[i % SHAPES.size], "s2-$i", q((i % 10) * 200f + r.f(0f, 40f)), q((i / 10) * 200f + r.f(0f, 40f)), q(r.f(90f, 260f)), q(r.f(90f, 260f)), COLORS[i % COLORS.size], i)
            fx(s, "gaussian_blur", "outer_glow", "drop_shadow")
        }
        return Scene("S2", "$n elemanda 3 canlı efekt", 2000, (n / 10 + 1) * 200 + 200, listOf(out))
    }

    /** S3: çizgi roman; sayfa başına 6 panel, [balloons] balon, hız çizgileri ve tram. */
    fun s3(pages: Int = 6, balloons: Int = 40): Scene {
        val styles = BalloonStyle.entries
        val list = List(pages) { p ->
            val r = Rnd(300 + p)
            val out = ArrayList<Stroke>()
            for (k in 0 until 6) {
                val x = 60f + (k % 2) * 740f; val y = 60f + (k / 2) * 740f
                out += shape(ShapeKind.RECTANGLE, "s3p$p-$k", x, y, 700f, 700f, "#FFFFFF", out.size, stroke = 8f, tone = if (k % 2 == 0) ComicTones.ALL[(p * 3 + k) % ComicTones.ALL.size].let { ToneFill(it.id, it.density, it.scale, it.angle) } else null)
            }
            val kinds = ComicLinesKind.entries
            val lines = ComicLines.generate(kinds[p % kinds.size], 800f, 60f, 1500f, 760f, seed = 5 + p, density = 1f)
            lines.forEachIndexed { i, l -> out += Stroke("s3l$p-$i", List(l.xs.size) { j -> StrokePoint(q(l.xs[j]), q(l.ys[j]), l.pressures[j], 0f) }, "#111111", BrushType.INK_PEN, 4f, 1f, out.size, groupId = "g$p") }
            repeat(balloons) { b -> out += balloon("s3b$p-$b", "Kaptan, ${b + 1}. sayfadaki harita nerede? Hemen gidelim!", q(r.f(60f, 1200f)), q(r.f(60f, 2050f)), 260f, 26f, styles[b % styles.size], out.size) }
            out
        }
        return Scene("S3", "$pages sayfa çizgi roman, sayfa başına $balloons balon", 1560, 2300, list)
    }

    /** El yazısı gibi kısa izler (satır satır). */
    private fun handwriting(prefix: String, seed: Int, n: Int, width: Float): List<Stroke> {
        val r = Rnd(seed)
        val perLine = (width / 22f).toInt()
        return List(n) { i -> scribble(r, "$prefix-$i", 20f + (i % perLine) * 22f, 40f + (i / perLine) * 44f, 18, 2.4f, BrushType.NOTE_BALLPOINT, 3f, "#1E3A5F", i) }
    }

    /** S4: [n] küçük eleman (not modu, el yazısı). */
    fun s4(n: Int = 10_000): Scene = Scene("S4", "$n el yazısı izi", 2200, 4600, listOf(handwriting("s4", 44, n, 2160f)))

    /** S5: [pages] sayfalık defter. */
    fun s5(pages: Int = 50, perPage: Int = 400): Scene = Scene("S5", "$pages sayfalık defter", 1200, 1700, List(pages) { handwriting("s5p$it", 500 + it, perPage, 1160f) })

    /** S8: tek sayfada [n] vektör çizgi. */
    fun s8(n: Int = 10_000): Scene {
        val r = Rnd(88)
        return Scene("S8", "$n vektör çizgi", 3000, 3000, listOf(List(n) { i ->
            shape(SHAPES[i % SHAPES.size], "s8-$i", q(r.f(0f, 2900f)), q(r.f(0f, 2900f)), q(r.f(12f, 80f)), q(r.f(12f, 80f)), if (i % 3 == 0) COLORS[i % COLORS.size] else null, i, stroke = 2f)
        }))
    }

    /** S9: [n] canlı efektli eleman. */
    fun s9(n: Int = 500): Scene {
        val kinds = listOf("drop_shadow", "outer_glow", "gaussian_blur", "emboss", "brightness", "halftone")
        val r = Rnd(99)
        return Scene("S9", "$n canlı efektli eleman", 3000, 3000, listOf(List(n) { i ->
            fx(shape(SHAPES[i % SHAPES.size], "s9-$i", q(r.f(0f, 2800f)), q(r.f(0f, 2800f)), q(r.f(40f, 160f)), q(r.f(40f, 160f)), COLORS[i % COLORS.size], i), kinds[i % kinds.size])
        }))
    }

    /** S10: maske ve karışım modlu [n] katman. */
    fun s10(n: Int = 64): Scene {
        val r = Rnd(10)
        val modes = LayerBlend.entries
        val layers = List(n) { i -> Layer(if (i == 0) Layer.BASE else "k$i", "K$i", opacity = 0.5f + 0.5f * ((i % 5) / 4f), blend = modes[i % modes.size], clipToBelow = i % 7 == 3) }
        val out = ArrayList<Stroke>()
        layers.forEachIndexed { i, l ->
            repeat(4) { out += scribble(r, "s10-$i-$it", r.f(200f, 1400f), r.f(200f, 1400f), 40, 12f, INKS[(i + it) % INKS.size], 40f, COLORS[(i + it) % COLORS.size], out.size, l.id) }
            out += shape(SHAPES[i % SHAPES.size], "s10o-$i", q(r.f(0f, 1300f)), q(r.f(0f, 1300f)), 260f, 260f, COLORS[i % COLORS.size], out.size, l.id)
            if (i % 2 == 0) out += scribble(r, "s10m-$i", r.f(200f, 1400f), r.f(200f, 1400f), 30, 14f, BrushType.MARKER, 90f, if (i % 4 == 0) "#000000" else "#808080", out.size, l.id).copy(params = BrushParams(layerMask = true))
        }
        return Scene("S10", "$n katman, maske ve karışım", 1600, 1600, listOf(out), layers)
    }

    /** R: [n] piksel fırçası izi (sulu boya, yağlı boya, karıştırma) fırça izlerinin üstünde (B9). */
    fun raster(n: Int = 40): Scene {
        val r = Rnd(77)
        val out = ArrayList<Stroke>()
        repeat(n * 4) { out += scribble(r, "ri-$it", r.f(0f, 1200f), r.f(0f, 1200f), 30, 8f, INKS[it % INKS.size], 14f, COLORS[it % COLORS.size], out.size) }
        val types = listOf(BrushType.ACRYLIC, BrushType.OIL_PAINT, BrushType.CLOUD_SMOKE, BrushType.FX_MIXER, BrushType.FX_BLUR, BrushType.FX_DODGE)
        repeat(n) { out += scribble(r, "rr-$it", r.f(100f, 1100f), r.f(100f, 1100f), 24, 8f, types[it % types.size], 34f, COLORS[it % COLORS.size], out.size) }
        return Scene("R", "$n piksel fırçası izi", 1200, 1200, listOf(out))
    }

    /**
     * Birleştirme kuralları: silgi, katman, kırpma, maske, alfa kilidi, yumuşak seçim maskesi, nesne karışımı, opaklık
     * maskesi, gren, çift fırça ve dalga (O5 ve O1'in bozmaması gereken her şey tek sahnede).
     */
    fun compose(): Scene {
        val layers = listOf(
            Layer.Default, Layer("mul", "Çarpma", blend = LayerBlend.MULTIPLY), Layer("half", "Yarım", opacity = 0.5f),
            Layer("base", "Taban"), Layer("clip", "Kırpılan", clipToBelow = true), Layer("masked", "Maskeli"), Layer("scr", "Ekran", blend = LayerBlend.SCREEN, opacity = 0.8f),
        )
        fun line(id: String, x0: Float, y0: Float, x1: Float, y1: Float, type: BrushType, size: Float, color: String, order: Int, layer: String? = null, params: BrushParams? = null) = Stroke(
            id, List(24) { i -> val t = i / 23f; StrokePoint(q(x0 + (x1 - x0) * t), q(y0 + (y1 - y0) * t + 14f * StrictMath.sin(t * 9.0).toFloat())) }, color, type, size, 1f, order, layerId = layer, params = params,
        )
        fun box(l: Float, t: Float, r: Float, b: Float) = listOf(StrokePoint(l, t), StrokePoint(r, t), StrokePoint(r, b), StrokePoint(l, b))
        val out = ArrayList<Stroke>()
        fun add(s: (Int) -> Stroke) { out += s(out.size) }
        // Silgi: yalnız kendi katmanının önceki izleri; nesne etkilenmez
        add { line("a1", 30f, 60f, 370f, 60f, BrushType.MARKER, 30f, "#D1495B", it) }
        add { shape(ShapeKind.CIRCLE, "a2", 170f, 20f, 80f, 80f, "#EDAE49", it) }
        add { line("a3", 200f, 20f, 230f, 110f, BrushType.ERASER, 26f, "#000000", it) }
        add { line("a4", 30f, 100f, 370f, 100f, BrushType.INK_PEN, 8f, "#00798C", it) }
        // Alfa kilidi
        add { line("b1", 430f, 60f, 620f, 60f, BrushType.HARD_ROUND, 44f, "#30638E", it) }
        add { line("b2", 430f, 50f, 770f, 70f, BrushType.MARKER, 18f, "#EDAE49", it, params = BrushParams(alphaLocked = true)) }
        // Yumuşak ve ters seçim maskesi
        add { line("c1", 30f, 180f, 370f, 180f, BrushType.MARKER, 50f, "#6A4C93", it).copy(mask = ClipMask(box(90f, 130f, 260f, 230f), feather = 18f)) }
        add { line("c2", 430f, 180f, 770f, 180f, BrushType.MARKER, 50f, "#2A9D8F", it).copy(mask = ClipMask(box(520f, 150f, 660f, 210f), feather = 14f, inverted = true)) }
        add { line("c3", 430f, 240f, 770f, 240f, BrushType.MARKER, 24f, "#8D6E63", it).copy(mask = ClipMask(box(520f, 210f, 660f, 260f), inverted = true)) }
        // Nesne karışımı ve opaklık maskesi
        add { shape(ShapeKind.RECTANGLE, "d1", 40f, 290f, 150f, 110f, "#EDAE49", it) }
        add { shape(ShapeKind.CIRCLE, "d2", 110f, 310f, 130f, 130f, "#30638E", it).copy(style2 = VectorStyle(blend = LayerBlend.MULTIPLY)) }
        add { i ->
            val m = listOf(shape(ShapeKind.CIRCLE, "m1", 270f, 290f, 90f, 90f, "#FFFFFF", 0), shape(ShapeKind.RECTANGLE, "m2", 320f, 340f, 60f, 60f, "#808080", 1))
            shape(ShapeKind.RECTANGLE, "d3", 260f, 280f, 130f, 130f, "#D1495B", i).copy(style2 = VectorStyle(opacityMask = m))
        }
        // Gren, çift fırça, dalga
        add { line("e1", 430f, 310f, 770f, 310f, BrushType.HARD_ROUND, 40f, "#1E1E1E", it, params = BrushParams(grain = GrainSpec("builtin:canvas", 1.5f, 0.9f))) }
        add { line("e2", 430f, 370f, 770f, 370f, BrushType.MARKER, 40f, "#D1495B", it, params = BrushParams(dual = DualBrush())) }
        add { line("e3", 430f, 430f, 770f, 430f, BrushType.MARKER, 30f, "#00798C", it).copy(warp = ImageWarp(wave = WaveSpec(8f, 60f, fadeFrom = 1f, fadeTo = 0.3f, top = 400f, bottom = 460f))) }
        // Katmanlar
        add { line("f1", 30f, 480f, 370f, 520f, BrushType.MARKER, 60f, "#EDAE49", it, "mul") }
        add { line("f2", 60f, 440f, 330f, 560f, BrushType.MARKER, 40f, "#2A9D8F", it, "mul") }
        add { shape(ShapeKind.HEART, "g1", 430f, 470f, 110f, 110f, "#D1495B", it, "half") }
        add { shape(ShapeKind.CIRCLE, "g2", 490f, 490f, 110f, 110f, "#30638E", it, "half") }
        add { shape(ShapeKind.CIRCLE, "h1", 60f, 600f, 170f, 150f, "#8D6E63", it, "base") }
        add { line("h2", 20f, 640f, 380f, 700f, BrushType.MARKER, 50f, "#EDAE49", it, "clip") }
        add { line("h3", 150f, 590f, 160f, 760f, BrushType.ERASER, 20f, "#000000", it, "clip") }
        add { shape(ShapeKind.RECTANGLE, "i1", 430f, 610f, 200f, 140f, "#6A4C93", it, "masked") }
        add { line("i2", 440f, 660f, 640f, 690f, BrushType.MARKER, 40f, "#000000", it, "masked", BrushParams(layerMask = true)) }
        add { line("i3", 520f, 620f, 540f, 740f, BrushType.SOFT_ROUND, 40f, "#A0A0A0", it, "masked", BrushParams(layerMask = true)) }
        add { line("j1", 20f, 420f, 780f, 740f, BrushType.SOFT_ROUND, 50f, "#00798C", it, "scr") }
        // Piksel fırçası alttakini okur
        add { line("k1", 640f, 560f, 780f, 600f, BrushType.ACRYLIC, 40f, "#D1495B", it, "scr") }
        return Scene("compose", "birleştirme kuralları", 800, 800, listOf(out), layers)
    }
}
