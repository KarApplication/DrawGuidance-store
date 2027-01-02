package com.karapp.drawguidance.perf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.TestDrawGuidanceApp
import com.karapp.drawguidance.content.comic.ComicTones
import com.karapp.drawguidance.data.fx.V64Effects
import com.karapp.drawguidance.data.model.BalloonStyle
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.Layer
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.ToneFill
import com.karapp.drawguidance.data.model.V64CorelFx
import com.karapp.drawguidance.data.model.isObject
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.drawing.StrokeRenderer
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.max

/**
 * v68 çizim motorunun altın görüntüleri: bütün fırçalar, efektler, karışım modları, tramlar, balonlar, CorelDRAW tarzı
 * efektler, birleştirme kuralları ve performans sahneleri. Performans işleri görüntüyü değiştirmemeli.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class GoldenRenderTest {
    @After fun tearDown() = stopKoin()

    /** Düzenleyicideki gibi arka planda çizilir (ana iş parçacığında canlı efektler hesaplanmaz, efektsiz görünür). */
    private fun render(strokes: List<Stroke>, w: Int, h: Int, scale: Float = 1f, layers: List<Layer> = emptyList(), offset: Offset = Offset.Zero): Bitmap =
        background { StrokeRenderer.renderViewportCache(strokes, w, h, scale, offset, Rect(0f, 0f, w.toFloat(), h.toFloat()), layers = layers).asAndroidBitmap() }

    private fun render(s: PerfScenes.Scene, side: Int, page: Int = 0): Bitmap {
        val k = side / max(s.width, s.height).toFloat()
        return render(s.pages[page], (s.width * k).toInt(), (s.height * k).toInt(), k, s.layers)
    }

    /** Hücre hücre levha (her hücre [cw]×[ch]). */
    private fun sheet(n: Int, cols: Int, cw: Int, ch: Int, cell: (Int) -> Bitmap?): Bitmap {
        val rows = (n + cols - 1) / cols
        val out = Bitmap.createBitmap(cols * cw, rows * ch, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.WHITE)
        for (i in 0 until n) {
            val b = cell(i) ?: continue
            val x = (i % cols) * cw.toFloat(); val y = (i / cols) * ch.toFloat()
            c.drawBitmap(b, null, RectF(x, y, x + cw, y + ch), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return out
    }

    @Test fun compose() {
        val s = PerfScenes.compose()
        Golden.check("compose-1x", render(s, 800))
        Golden.check("compose-025x", render(s, 200))
        // Yakınlaştırılmış ve kaydırılmış görünüm: ara katman sınırları ekranın dışına taşar
        Golden.check("compose-3x", render(s.strokes, 600, 600, 3f, s.layers, Offset(-1250f, -1700f)))
        Golden.check("compose-mask-3x", render(s.strokes, 600, 600, 3f, s.layers, Offset(-180f, -300f)))
    }

    @Test fun brushes() {
        val types = BrushType.entries.filter { !it.isObject && it != BrushType.ERASER }
        Golden.check("brushes", sheet(types.size, 8, 140, 90) { i ->
            val r = PerfScenes.Rnd(50 + i)
            val under = PerfScenes.scribble(r, "u$i", 20f, 60f, 24, 5f, BrushType.MARKER, 20f, "#EDAE49", 0)
            val s = PerfScenes.scribble(PerfScenes.Rnd(90 + i), "b$i", 30f, 45f, 30, 4f, types[i], 18f, "#30638E", 1)
            render(listOf(under, s), 140, 90)
        })
    }

    @Test fun effects() {
        for (cat in 1..12) {
            val list = V64Effects.of(cat)
            Golden.check("effects-$cat", sheet(list.size, 7, 130, 130) { i ->
                val s = PerfScenes.shape(ShapeKind.HEART, "e$cat-$i", 25f, 25f, 80f, 80f, "#D1495B", 0)
                render(listOf(PerfScenes.fx(s, list[i].id)), 130, 130)
            })
        }
    }

    @Test fun blendModes() {
        Golden.check("blend", sheet(LayerBlend.entries.size, 6, 120, 120) { i ->
            val a = PerfScenes.shape(ShapeKind.RECTANGLE, "a$i", 10f, 10f, 70f, 70f, "#EDAE49", 0)
            val b = PerfScenes.shape(ShapeKind.CIRCLE, "b$i", 35f, 35f, 75f, 75f, "#30638E", 1, "t")
            render(listOf(a, b), 120, 120, layers = listOf(Layer.Default, Layer("t", "t", opacity = 0.8f, blend = LayerBlend.entries[i])))
        })
    }

    @Test fun corelEffects() {
        val kinds = V64CorelFx.Kind.entries.filter { it !in V64CorelFx.delegated }
        Golden.check("corel", sheet(kinds.size, 4, 200, 200) { i ->
            val a = PerfScenes.shape(ShapeKind.HEART, "a", 30f, 30f, 80f, 80f, "#D1495B", 0)
            val b = PerfScenes.shape(ShapeKind.RECTANGLE, "b", 110f, 110f, 60f, 60f, "#00798C", 1)
            var n = 0
            val ids = if (kinds[i] == V64CorelFx.Kind.BLEND) setOf("a", "b") else setOf("a")
            val out = V64CorelFx.apply(listOf(a, b), ids, kinds[i], V64CorelFx.Params(feather = 6f)) { "n${n++}" }
            render(out ?: listOf(a, b), 200, 200)
        })
    }

    @Test fun tones() {
        val all = ComicTones.ALL
        Golden.check("tones", sheet(all.size, 6, 150, 150) { i ->
            val t = all[i]
            render(listOf(PerfScenes.shape(ShapeKind.CIRCLE, "t$i", 5f, 5f, 140f, 140f, "#FFFFFF", 0, tone = ToneFill(t.id, t.density, t.scale, t.angle))), 150, 150)
        })
    }

    @Test fun balloons() {
        val styles = BalloonStyle.entries
        Golden.check("balloons", sheet(styles.size, 4, 240, 200) { i ->
            render(listOf(PerfScenes.balloon("b$i", "Nereye gidiyoruz kaptan?", 20f, 20f, 190f, 20f, styles[i], 0)), 240, 200)
        })
    }

    @Test fun scenes() {
        Golden.check("s1", render(PerfScenes.s1(), 700))
        Golden.check("s2", render(PerfScenes.s2(20), 700))
        val comic = PerfScenes.s3(2)
        Golden.check("s3-p1", render(comic, 800, 0)); Golden.check("s3-p2", render(comic, 800, 1))
        Golden.check("s4", render(PerfScenes.s4(3000), 700))
        Golden.check("s8", render(PerfScenes.s8(2500), 700))
        Golden.check("s9", render(PerfScenes.s9(60), 700))
        Golden.check("s10", render(PerfScenes.s10(), 500))
        Golden.check("raster", render(PerfScenes.raster(), 600))
    }
}
