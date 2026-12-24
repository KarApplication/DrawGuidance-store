package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Audience
import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.LibCategory
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Kimya: laboratuvar malzemeleri, düzenekler, atom ve molekül modelleri. */
internal object Chemistry {

    val category: LibCategory by lazy {
        LibCategory(
            id = "sci_chemistry",
            title = "Kimya",
            audience = Audience.NOTES,
            section = "Fen",
            shapes = listOf(
                beaker, erlenmeyerFlask, testTubes, volumetricFlask, graduatedCylinder, TitrationSetupModel.shape,
                bunsen, spiritLamp, filtration, separatoryFunnel, DistillationModel.shape,
                BohrAtomModel.shape, Molecules.water.shape, Molecules.methane.shape, Molecules.benzene.shape, NaclLatticeModel.shape, PeriodicCellModel.shape, PhScaleModel.shape,
                Molecules.any2d.shape, Molecules.any3d.shape, EquationModel.shape, PeriodicTableModel.shape,
                OrbitalDiagramModel.shape, LewisDotModel.shape,
                Molecules.propane.shape, Molecules.ethylene.shape, Molecules.ethanol.shape, Molecules.aceticAcid.shape,
                Molecules.phenol.shape, Molecules.toluene.shape, Molecules.glycine.shape, Molecules.alanine.shape, Molecules.glucose.shape,
            ),
        )
    }

    private const val PINK = "#F8BBD0"
    private const val OIL = "#FBE38E"
    private const val STAND = "#B0BEC5"

    // ------------------------------------------------------------------ Cam kap yardımcıları

    /**
     * Dönel cam kap profili: (yarı genişlik, y) kontrol noktaları yukarıdan aşağı, yumuşatılır.
     * Dış çizgi, sıvı bandı gibi parçalar bu profilden üretilir.
     */
    private class Vessel(val cx: Float, ctrl: List<P>) {
        val prof: List<P> = VectorBuilder.catmullRom(ctrl, closed = false, steps = 14)

        fun w(y: Float): Float {
            for (i in 1 until prof.size) {
                val a = prof[i - 1]; val b = prof[i]
                if ((y - a.y) * (y - b.y) <= 0f && a.y != b.y) return a.x + (b.x - a.x) * (y - a.y) / (b.y - a.y)
            }
            return if (y < prof.first().y) prof.first().x else prof.last().x
        }

        /** Açık ağızlı dış çizgi (sol üstten aşağı, sağ üste). */
        fun outline(): List<P> = prof.map { P(cx - it.x, it.y) } + prof.reversed().map { P(cx + it.x, it.y) }

        /** [ya]..[yb] arasındaki sıvı bölgesi (kapalı). */
        fun band(ya: Float, yb: Float = prof.last().y): List<P> {
            val inner = prof.filter { it.y > ya && it.y < yb }
            val left = listOf(P(cx - w(ya), ya)) + inner.map { P(cx - it.x, it.y) } + P(cx - w(yb), yb)
            val right = listOf(P(cx + w(yb), yb)) + inner.reversed().map { P(cx + it.x, it.y) } + P(cx + w(ya), ya)
            return left + right
        }
    }

    /** Erlenmeyer: boyun [nh] yarı genişlik, taban [bh] yarı genişlik, [liquid] sıvı seviyesi (null: boş). */
    private fun VectorBuilder.erlenmeyer(
        cx: Float, top: Float, shoulder: Float, bottom: Float, nh: Float, bh: Float,
        liquid: Float?, color: String = Sc.LIQUID, cr: Float = 0.04f,
    ) {
        fun wallX(y: Float, s: Float) = cx + s * (nh + (bh - nh) * (y - shoulder) / (bottom - shoulder))
        val len = sqrt((bh - nh) * (bh - nh) + (bottom - shoulder) * (bottom - shoulder))
        val ux = (bh - nh) / len; val uy = (bottom - shoulder) / len
        fun cornerA(s: Float) = P(cx + s * bh - s * ux * cr, bottom - uy * cr)
        fun cornerB(s: Float) = P(cx + s * (bh - cr), bottom)
        val body: com.karapp.drawguidance.content.vector.PathBuilder.(Float) -> Unit = { y0 ->
            moveTo(wallX(y0, -1f), y0)
            val a = cornerA(-1f); val b = cornerB(-1f)
            lineTo(a.x, a.y); quadTo(cx - bh, bottom, b.x, b.y)
            val b2 = cornerB(1f); val a2 = cornerA(1f)
            lineTo(b2.x, b2.y); quadTo(cx + bh, bottom, a2.x, a2.y)
            lineTo(wallX(y0, 1f), y0)
        }
        path(closed = true) { body(shoulder); lineTo(cx + nh, top); lineTo(cx - nh, top) }.fill(Sc.GLASS).noStroke()
        if (liquid != null) {
            path(closed = true) { body(liquid) }.fill(color).noStroke()
            line(wallX(liquid, -1f), liquid, wallX(liquid, 1f), liquid).stroke("#6FA8C8").width(0.6f)
        }
        path {
            moveTo(cx - nh, top); lineTo(cx - nh, shoulder)
            body(shoulder)
            lineTo(cx + nh, top)
        }.width(1.3f)
        // ağız kenarı
        line(cx - nh - 0.015f, top, cx + nh + 0.015f, top).width(1.3f)
    }

    /** Deney tüpü (yuvarlak dipli). */
    private fun VectorBuilder.testTube(x: Float, top: Float, bottom: Float, hw: Float, liquid: Float?, color: String) {
        path(closed = true) {
            moveTo(x - hw, top); lineTo(x - hw, bottom - hw); arcTo(x, bottom - hw, hw, hw, 180f, -180f); lineTo(x + hw, top)
        }.fill(Sc.GLASS).noStroke()
        if (liquid != null) {
            path(closed = true) {
                moveTo(x - hw, liquid); lineTo(x - hw, bottom - hw); arcTo(x, bottom - hw, hw, hw, 180f, -180f); lineTo(x + hw, liquid)
            }.fill(color).noStroke()
            line(x - hw, liquid, x + hw, liquid).stroke("#6FA8C8").width(0.6f)
        }
        path {
            moveTo(x - hw, top); lineTo(x - hw, bottom - hw); arcTo(x, bottom - hw, hw, hw, 180f, -180f); lineTo(x + hw, top)
        }.width(1.2f)
        ellipse(x, top, hw + 0.012f, 0.012f).width(1f)
    }

    /** Laboratuvar sporu (altlık + çubuk). */
    private fun VectorBuilder.stand(x: Float, top: Float, baseY: Float, baseL: Float, baseR: Float) {
        roundRect(baseL, baseY, baseR - baseL, 0.04f, 0.01f).fill(STAND).width(1f)
        rect(x - 0.013f, top, 0.026f, baseY - top).fill(Sc.METAL).width(0.9f)
    }

    /** Alev (dış turuncu, iç sarı): taban merkezi (x, y), yükseklik [h]. */
    private fun VectorBuilder.flame(x: Float, y: Float, h: Float, w: Float, outer: String = Sc.FLAME_OUT, inner: String = Sc.FLAME_IN) {
        path(closed = true) {
            moveTo(x - w, y)
            cubicTo(x - w * 1.6f, y - h * 0.35f, x - w * 0.2f, y - h * 0.6f, x, y - h)
            cubicTo(x + w * 0.2f, y - h * 0.6f, x + w * 1.6f, y - h * 0.35f, x + w, y)
            quadTo(x, y + w * 0.5f, x - w, y)
        }.fill(outer).width(0.8f)
        path(closed = true) {
            moveTo(x - w * 0.5f, y)
            cubicTo(x - w * 0.8f, y - h * 0.25f, x - w * 0.1f, y - h * 0.4f, x, y - h * 0.62f)
            cubicTo(x + w * 0.1f, y - h * 0.4f, x + w * 0.8f, y - h * 0.25f, x + w * 0.5f, y)
            quadTo(x, y + w * 0.25f, x - w * 0.5f, y)
        }.fill(inner).noStroke()
    }

    // ------------------------------------------------------------------ Cam malzemeler

    private val beaker = sci(
        "sci.chem.beaker", "Beherglas", 0.9f, 1f,
        tags = listOf("behar", "cam malzeme", "laboratuvar", "sıvı"),
    ) { _ ->
        val l = 0.16f; val r = 0.76f; val t = 0.1f; val b = 0.92f; val cr = 0.05f; val lvl = 0.46f
        fun PB(y0: Float): com.karapp.drawguidance.content.vector.PathBuilder.() -> Unit = {
            moveTo(l, y0); lineTo(l, b - cr); arcTo(l + cr, b - cr, cr, cr, 180f, -90f)
            lineTo(r - cr, b); arcTo(r - cr, b - cr, cr, cr, 90f, -90f); lineTo(r, y0)
        }
        path(closed = true, block = PB(t)).fill(Sc.GLASS).noStroke()
        path(closed = true, block = PB(lvl)).fill(Sc.LIQUID).noStroke()
        line(l, lvl, r, lvl).stroke("#6FA8C8").width(0.7f)
        // ölçek çizgileri
        for (i in 0..8) {
            val y = 0.26f + i * 0.07f
            line(l + 0.07f, y, l + if (i % 2 == 0) 0.22f else 0.14f, y).width(0.7f)
        }
        path {
            moveTo(l - 0.08f, t - 0.035f)
            quadTo(l - 0.01f, t - 0.02f, l, t + 0.05f)
            lineTo(l, b - cr); arcTo(l + cr, b - cr, cr, cr, 180f, -90f)
            lineTo(r - cr, b); arcTo(r - cr, b - cr, cr, cr, 90f, -90f)
            lineTo(r, t + 0.01f); quadTo(r, t - 0.015f, r + 0.025f, t - 0.025f)
        }.width(1.4f)
    }

    private val erlenmeyerFlask = sci(
        "sci.chem.erlenmeyer", "Erlenmeyer", 0.8f, 1f,
        tags = listOf("erlen", "cam malzeme", "laboratuvar", "sıvı"),
    ) { _ ->
        erlenmeyer(0.4f, 0.07f, 0.34f, 0.93f, 0.075f, 0.33f, liquid = 0.66f)
        for (i in 0..3) {
            val y = 0.5f + i * 0.09f
            line(0.34f, y, 0.46f, y).width(0.6f)
        }
    }

    private val testTubes = sci(
        "sci.chem.test_tubes", "Deney tüpü ve tüplük", 1.3f, 1f,
        tags = listOf("deney tüpü", "tüplük", "cam malzeme", "laboratuvar"),
    ) { _ ->
        val xs = listOf(0.33f, 0.54f, 0.75f, 0.96f)
        val lv = listOf(0.5f, 0.38f, 0.6f, null)
        val cols = listOf(Sc.LIQUID, "#B9E4A8", PINK, Sc.LIQUID)
        // arka ayaklar ve alt tabla
        roundRect(0.04f, 0.87f, 1.22f, 0.07f, 0.015f).fill(Sc.WOOD).width(1.1f)
        rect(0.09f, 0.34f, 0.06f, 0.53f).fill(Sc.WOOD).width(1.1f)
        rect(1.15f, 0.34f, 0.06f, 0.53f).fill(Sc.WOOD).width(1.1f)
        for (i in xs.indices) testTube(xs[i], 0.12f, 0.84f, 0.06f, lv[i], cols[i])
        // üst tabla (tüplerin önünde)
        rect(0.06f, 0.34f, 1.18f, 0.07f).fill(Sc.WOOD).width(1.1f)
        for (x in xs) ellipse(x, 0.345f, 0.07f, 0.012f).fill("#C9A87A").width(0.6f)
        rect(0.09f, 0.66f, 1.12f, 0.035f).fill(Sc.WOOD).width(1f)
    }

    private val volumetricFlask = sci(
        "sci.chem.volumetric_flask", "Balon joje", 0.7f, 1f,
        tags = listOf("ölçü balonu", "cam malzeme", "çözelti", "laboratuvar"),
    ) { _ ->
        val v = Vessel(
            0.35f,
            listOf(
                P(0.045f, 0.1f), P(0.045f, 0.4f), P(0.08f, 0.48f), P(0.19f, 0.54f), P(0.255f, 0.63f),
                P(0.27f, 0.74f), P(0.24f, 0.86f), P(0.16f, 0.94f),
            ),
        )
        points(v.outline(), closed = true).fill(Sc.GLASS).noStroke()
        points(v.band(0.24f), closed = true).fill(Sc.LIQUID).noStroke()
        points(v.outline(), closed = true).width(1.3f)
        // kalibrasyon çizgisi
        ellipse(0.35f, 0.24f, 0.045f, 0.01f).width(0.9f)
        // tıpa
        roundRect(0.29f, 0.03f, 0.12f, 0.09f, 0.02f).fill("#D7CCC8").width(1.1f)
    }

    private val graduatedCylinder = sci(
        "sci.chem.graduated_cylinder", "Dereceli silindir", 0.45f, 1f,
        tags = listOf("mezür", "dereceli kap", "hacim", "cam malzeme"),
    ) { _ ->
        val l = 0.13f; val r = 0.33f; val t = 0.07f; val b = 0.92f; val lvl = 0.45f
        rect(l, t, r - l, b - t).fill(Sc.GLASS).noStroke()
        path(closed = true) {
            moveTo(l, lvl); quadTo((l + r) / 2f, lvl + 0.05f, r, lvl); lineTo(r, b); lineTo(l, b)
        }.fill(Sc.LIQUID).noStroke()
        path { moveTo(l, lvl); quadTo((l + r) / 2f, lvl + 0.05f, r, lvl) }.stroke("#6FA8C8").width(0.8f)
        for (i in 0..24) {
            val y = 0.14f + i * 0.03f
            val major = i % 5 == 0
            line(l + 0.02f, y, l + if (major) 0.11f else 0.06f, y).width(if (major) 0.8f else 0.5f)
        }
        path {
            moveTo(l - 0.05f, t - 0.035f); quadTo(l - 0.005f, t - 0.02f, l, t + 0.035f)
            lineTo(l, b); moveTo(r, b); lineTo(r, t)
        }.width(1.3f)
        line(l, b, l, t + 0.035f).width(1.3f)
        line(r, t, r, b).width(1.3f)
        poly(0.05f, 0.975f, 0.41f, 0.975f, 0.36f, b, 0.1f, b, closed = true).fill("#DDE7EE").width(1.2f)
    }

    private val bunsen = sci(
        "sci.chem.bunsen", "Bunsen beki", 0.55f, 1f,
        tags = listOf("bunsen", "ısıtıcı", "alev", "laboratuvar"),
    ) { _ ->
        val cx = 0.26f
        // alev (mavi)
        path(closed = true) {
            moveTo(cx - 0.05f, 0.42f)
            cubicTo(cx - 0.1f, 0.3f, cx - 0.02f, 0.14f, cx, 0.04f)
            cubicTo(cx + 0.02f, 0.14f, cx + 0.1f, 0.3f, cx + 0.05f, 0.42f)
        }.fill("#BBD6FA").stroke("#5C8FE0").width(0.8f)
        path(closed = true) {
            moveTo(cx - 0.035f, 0.42f); quadTo(cx - 0.03f, 0.3f, cx, 0.24f); quadTo(cx + 0.03f, 0.3f, cx + 0.035f, 0.42f)
        }.fill("#3D7BE0").noStroke()
        // gaz girişi
        rect(cx + 0.1f, 0.855f, 0.16f, 0.032f).fill(Sc.METAL).width(0.9f)
        // taban
        path(closed = true) {
            moveTo(0.05f, 0.965f); lineTo(0.05f, 0.93f); quadTo(0.06f, 0.86f, cx, 0.855f); quadTo(0.46f, 0.86f, 0.47f, 0.93f); lineTo(0.47f, 0.965f)
        }.fill(Sc.METAL_DARK).width(1.1f)
        // gövde borusu
        rect(cx - 0.055f, 0.42f, 0.11f, 0.45f).fill(Sc.METAL).width(1.1f)
        line(cx - 0.03f, 0.44f, cx - 0.03f, 0.7f).stroke("#FFFFFF").width(1.6f).alpha(0.7f)
        // hava ayar bileziği
        rect(cx - 0.07f, 0.71f, 0.14f, 0.08f).fill(Sc.METAL_DARK).width(1f)
        roundRect(cx - 0.03f, 0.735f, 0.06f, 0.032f, 0.01f).fill("#37474F").noStroke()
    }

    private val spiritLamp = sci(
        "sci.chem.spirit_lamp", "İspirto ocağı", 0.7f, 1f,
        tags = listOf("ispirto", "ısıtıcı", "alev", "laboratuvar"),
    ) { _ ->
        val v = Vessel(
            0.35f,
            listOf(P(0.075f, 0.46f), P(0.1f, 0.5f), P(0.22f, 0.57f), P(0.29f, 0.7f), P(0.28f, 0.87f), P(0.24f, 0.95f)),
        )
        points(v.outline(), closed = true).fill(Sc.GLASS).noStroke()
        points(v.band(0.7f), closed = true).fill("#D9ECF7").noStroke()
        line(0.35f, 0.44f, 0.35f, 0.9f).stroke("#BDBDBD").width(2.4f)
        points(v.outline(), closed = true).width(1.3f)
        // fitil tutucu kapak
        roundRect(0.26f, 0.39f, 0.18f, 0.08f, 0.015f).fill(Sc.METAL).width(1.1f)
        rect(0.33f, 0.32f, 0.04f, 0.07f).fill("#F5F0E6").width(0.9f)
        flame(0.35f, 0.33f, 0.28f, 0.05f)
    }

    // ------------------------------------------------------------------ Düzenekler

    private val filtration = sci(
        "sci.chem.filtration", "Süzme (huni ve süzgeç kâğıdı)", 0.8f, 1.2f,
        tags = listOf("süzme", "huni", "süzgeç kağıdı", "karışım", "ayırma", "laboratuvar"),
    ) { _ ->
        val cx = 0.5f
        stand(0.1f, 0.04f, 1.14f, 0.02f, 0.3f)
        bar(0.113f, 0.24f, cx - 0.1f, 0.24f, 0.011f).fill(Sc.METAL).width(0.8f)
        arc(cx, 0.24f, 0.135f, 0.022f, 180f, 180f).width(1.4f)
        // beherglas
        val bl = 0.3f; val br = 0.74f; val bt = 0.7f; val bb = 1.14f
        rect(bl, bt, br - bl, bb - bt).fill(Sc.GLASS).noStroke()
        rect(bl, 1.0f, br - bl, bb - 1.0f).fill(Sc.LIQUID).noStroke()
        line(bl, 1.0f, br, 1.0f).stroke("#6FA8C8").width(0.7f)
        poly(bl - 0.03f, bt - 0.02f, bl, bt + 0.02f, bl, bb, br, bb, br, bt).width(1.3f)
        // huni
        path(closed = true) {
            moveTo(cx - 0.2f, 0.1f); lineTo(cx + 0.2f, 0.1f); lineTo(cx + 0.028f, 0.44f); lineTo(cx - 0.028f, 0.44f)
        }.fill(Sc.GLASS).width(1.3f)
        // süzgeç kâğıdı, karışım ve tortu
        poly(cx - 0.17f, 0.115f, cx, 0.42f, cx + 0.17f, 0.115f, closed = true).fill("#FFFFFF").width(0.8f)
        poly(cx - 0.11f, 0.22f, cx, 0.42f, cx + 0.11f, 0.22f, closed = true).fill("#D7C4A3").noStroke()
        poly(cx - 0.05f, 0.33f, cx, 0.42f, cx + 0.05f, 0.33f, closed = true).fill("#8D6E63").noStroke()
        line(cx, 0.42f, cx - 0.07f, 0.115f).width(0.6f)
        poly(cx - 0.17f, 0.115f, cx, 0.42f, cx + 0.17f, 0.115f, closed = true).width(0.8f)
        // sap
        path(closed = true) {
            moveTo(cx - 0.024f, 0.44f); lineTo(cx + 0.024f, 0.44f); lineTo(cx + 0.024f, 0.8f); lineTo(cx - 0.024f, 0.77f)
        }.fill(Sc.GLASS).width(1.2f)
        ellipse(cx, 0.1f, 0.2f, 0.022f).fill(Sc.GLASS).width(1.2f)
        // damla
        path(closed = true) {
            moveTo(cx + 0.02f, 0.83f); quadTo(cx + 0.034f, 0.855f, cx + 0.02f, 0.865f); quadTo(cx + 0.006f, 0.855f, cx + 0.02f, 0.83f)
        }.fill(Sc.LIQUID).width(0.6f)
    }

    private val separatoryFunnel = sci(
        "sci.chem.separatory_funnel", "Ayırma hunisi", 0.75f, 1.1f,
        tags = listOf("ayırma hunisi", "karışmayan sıvılar", "yoğunluk", "ayırma", "laboratuvar"),
    ) { _ ->
        val cx = 0.45f
        stand(0.1f, 0.04f, 1.04f, 0.02f, 0.3f)
        val v = Vessel(
            cx,
            listOf(
                P(0.035f, 0.1f), P(0.04f, 0.16f), P(0.15f, 0.24f), P(0.21f, 0.34f), P(0.19f, 0.45f),
                P(0.11f, 0.56f), P(0.045f, 0.64f), P(0.028f, 0.7f),
            ),
        )
        points(v.outline(), closed = true).fill(Sc.GLASS).noStroke()
        points(v.band(0.31f, 0.45f), closed = true).fill(OIL).noStroke()
        points(v.band(0.45f), closed = true).fill(Sc.LIQUID).noStroke()
        line(cx - v.w(0.31f), 0.31f, cx + v.w(0.31f), 0.31f).stroke("#C9A227").width(0.7f)
        line(cx - v.w(0.45f), 0.45f, cx + v.w(0.45f), 0.45f).stroke("#6FA8C8").width(0.7f)
        points(v.outline(), closed = true).width(1.3f)
        // kıskaç
        bar(0.113f, 0.4f, cx - v.w(0.4f), 0.4f, 0.011f).fill(Sc.METAL).width(0.8f)
        // tıpa
        roundRect(cx - 0.05f, 0.04f, 0.1f, 0.07f, 0.02f).fill("#D7CCC8").width(1.1f)
        // musluk ve sap
        rect(cx - 0.014f, 0.7f, 0.028f, 0.24f).fill(Sc.GLASS).width(1.1f)
        rect(cx - 0.035f, 0.72f, 0.07f, 0.045f).fill("#90A4AE").width(1f)
        roundRect(cx - 0.12f, 0.733f, 0.24f, 0.018f, 0.008f).fill("#607D8B").width(0.8f)
    }

    // ------------------------------------------------------------------ Atom ve moleküller

    // v46: bohrAtom, periodicCell → ParamElements.kt (yazılan elemente göre çizilir)
    // v45: su, metan ve benzen ParamChemistry.kt'de (formülden çizilen molekül; kimlikler aynı)
}
