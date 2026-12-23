package com.karapp.drawguidance.content.library.science

import com.karapp.drawguidance.content.library.Audience
import com.karapp.drawguidance.content.library.Fit
import com.karapp.drawguidance.content.library.LibCategory
import com.karapp.drawguidance.content.library.LibShape
import com.karapp.drawguidance.content.vector.INK_COLOR
import com.karapp.drawguidance.content.vector.P
import com.karapp.drawguidance.content.vector.VectorBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Fizik: optik, mekanik, elektrik, dalgalar ve ölçüm araçları. */
internal object Physics {

    val category: LibCategory by lazy {
        LibCategory(
            id = "sci_physics",
            title = "Fizik",
            audience = Audience.NOTES,
            section = "Fen",
            shapes = listOf(
                // optik sırası: ayna, mercekler, prizma (parametreli şekiller sunucudaki sabit kopyayla değişmez)
                PlaneMirrorModel.shape, ConvexLensModel.shape, ConcaveLensModel.shape, PrismModel.shape,
                InclineModel.shape, FreeBodyModel.shape, PendulumModel.shape, SpringModel.shape,
                FixedPulleyModel.shape, MovablePulleyModel.shape, LeverModel.shape, MagnetModel.shape,
                CircuitModel.shape, symCell, symResistor, symRheostat, symLamp, symSwitch, symAmmeter, symVoltmeter, symCapacitor,
                WaveModel.shape, LongitudinalWaveModel.shape, ProjectileModel.shape, OhmModel.shape, ThermometerModel.shape, ManometerModel.shape,
                // v64 K12 (F5)
                SnellModel.shape, CircularMotionModel.shape, VectorAddModel.shape,
            ),
        )
    }

    // ------------------------------------------------------------------ Optik

    /** Çift dışbükey mercek gövdesi: yarı yükseklik [h], merkez yarı kalınlığı [t]. */
    private fun VectorBuilder.convexLensShape(cx: Float, cy: Float, h: Float, t: Float) {
        val r = (h * h + t * t) / (2f * t)
        val a = deg(asin((h / r).toDouble()))
        path(closed = true) {
            arcTo(cx + t - r, cy, r, r, -a, 2f * a)
            arcTo(cx - t + r, cy, r, r, 180f - a, 2f * a)
        }.fill(Sc.LENS).width(1.2f)
    }

    /** Çift içbükey mercek: kenar yarı kalınlığı [e], merkez yarı kalınlığı [t]. */
    private fun VectorBuilder.concaveLensShape(cx: Float, cy: Float, h: Float, e: Float, t: Float) {
        val s = e - t
        val r = (h * h + s * s) / (2f * s)
        val a = deg(asin((h / r).toDouble()))
        path(closed = true) {
            moveTo(cx - e, cy - h)
            lineTo(cx + e, cy - h)
            arcTo(cx + t + r, cy, r, r, 180f + a, -2f * a)
            lineTo(cx - e, cy + h)
            arcTo(cx - t - r, cy, r, r, a, -2f * a)
        }.fill(Sc.LENS).width(1.2f)
    }

    // v45: convexLens → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // v45: concaveLens → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // v64 K13 (F4): planeMirror, prism → ParamPhysics3.kt

    // ------------------------------------------------------------------ Mekanik

    // v45: inclinedPlane → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // v46: freeBody, fixedPulley, movablePulley, lever → ParamMechanics.kt (formülle yeniden çizilir)
    // v45: pendulum → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // v45: springMass → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // ------------------------------------------------------------------ Manyetizma

    // v64 K13 (F4): barMagnet → ParamPhysics3.kt (tek ya da iki mıknatıs)

    // ------------------------------------------------------------------ Elektrik

    // v64 K13 (F4): circuit → ParamPhysics3.kt

    /** Devre elemanı (iki nokta arası): uçlar x=0 ve x=3, y=0.5. */
    private fun symbol(id: String, title: String, tags: List<String>, draw: VectorBuilder.(Lb) -> Unit): LibShape =
        sci(id, title, 3f, 1f, Fit.LINE, tags + listOf("devre elemanı", "sembol", "elektrik"), draw)

    private val symCell = symbol("sci.phys.sym_cell", "Pil (devre sembolü)", listOf("pil", "üreteç", "batarya")) { lb ->
        line(0f, 0.5f, 1.38f, 0.5f)
        line(1.38f, 0.1f, 1.38f, 0.9f).width(1.3f)
        line(1.62f, 0.3f, 1.62f, 0.7f).width(3f)
        line(1.62f, 0.5f, 3f, 0.5f)
        lb.c(1.16f, 0.2f, "+", 0.26f)
        lb.c(1.86f, 0.2f, "−", 0.26f)
    }

    private val symResistor = symbol("sci.phys.sym_resistor", "Direnç (devre sembolü)", listOf("direnç", "ohm")) { _ ->
        val pts = ArrayList<Float>()
        pts += listOf(0f, 0.5f, 0.9f, 0.5f)
        var x = 1.0f; var up = true
        while (x < 2.05f) { pts += listOf(x, if (up) 0.22f else 0.78f); up = !up; x += 0.2f }
        pts += listOf(2.1f, 0.5f, 3f, 0.5f)
        poly(*pts.toFloatArray()).width(1.2f)
    }

    private val symRheostat = symbol("sci.phys.sym_rheostat", "Reosta (devre sembolü)", listOf("reosta", "ayarlı direnç")) { _ ->
        val pts = ArrayList<Float>()
        pts += listOf(0f, 0.5f, 0.9f, 0.5f)
        var x = 1.0f; var up = true
        while (x < 2.05f) { pts += listOf(x, if (up) 0.3f else 0.7f); up = !up; x += 0.2f }
        pts += listOf(2.1f, 0.5f, 3f, 0.5f)
        poly(*pts.toFloatArray()).width(1.2f)
        vec(1.05f, 0.95f, 2.0f, 0.05f, 0.14f, width = 1f)
    }

    private val symLamp = symbol("sci.phys.sym_lamp", "Ampul (devre sembolü)", listOf("ampul", "lamba")) { _ ->
        val r = 0.38f; val d = r * 0.7071f
        line(0f, 0.5f, 1.5f - r, 0.5f)
        line(1.5f + r, 0.5f, 3f, 0.5f)
        circle(1.5f, 0.5f, r).width(1.2f)
        line(1.5f - d, 0.5f - d, 1.5f + d, 0.5f + d)
        line(1.5f - d, 0.5f + d, 1.5f + d, 0.5f - d)
    }

    private val symSwitch = symbol("sci.phys.sym_switch", "Anahtar (devre sembolü)", listOf("anahtar", "açık devre")) { _ ->
        line(0f, 0.5f, 1.04f, 0.5f)
        line(1.12f, 0.46f, 1.9f, 0.1f).width(1.3f)
        line(2.06f, 0.5f, 3f, 0.5f)
        circle(1.08f, 0.5f, 0.05f).fill("#FFFFFF")
        circle(2.02f, 0.5f, 0.05f).fill("#FFFFFF")
    }

    private fun VectorBuilder.meter(lb: Lb, letter: String) {
        val r = 0.38f
        line(0f, 0.5f, 1.5f - r, 0.5f)
        line(1.5f + r, 0.5f, 3f, 0.5f)
        circle(1.5f, 0.5f, r).width(1.2f)
        lb.c(1.5f, 0.52f, letter, 0.42f)
    }

    private val symAmmeter = symbol("sci.phys.sym_ammeter", "Ampermetre (devre sembolü)", listOf("ampermetre", "akım ölçer")) { lb -> meter(lb, "A") }

    private val symVoltmeter = symbol("sci.phys.sym_voltmeter", "Voltmetre (devre sembolü)", listOf("voltmetre", "gerilim ölçer")) { lb -> meter(lb, "V") }

    private val symCapacitor = symbol("sci.phys.sym_capacitor", "Kondansatör (devre sembolü)", listOf("kondansatör", "sığa")) { _ ->
        line(0f, 0.5f, 1.4f, 0.5f)
        line(1.6f, 0.5f, 3f, 0.5f)
        line(1.4f, 0.12f, 1.4f, 0.88f).width(1.6f)
        line(1.6f, 0.12f, 1.6f, 0.88f).width(1.6f)
    }

    // ------------------------------------------------------------------ Dalgalar

    // v45: transverseWave → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // v64 K13 (F4): longitudinalWave → ParamPhysics3.kt
    // v45: projectile → ParamPhysics.kt (formülle ve tutamakla düzenlenen model)
    // ------------------------------------------------------------------ Ölçüm araçları

    // v64 K13 (F4): thermometer, manometer → ParamPhysics3.kt
}
