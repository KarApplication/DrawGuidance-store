package com.karapp.drawguidance

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.comicassets.ComicAssets
import com.karapp.drawguidance.data.model.BackgroundSpec
import com.karapp.drawguidance.data.model.BalloonStyle
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.TextFont
import com.karapp.drawguidance.ui.drawing.ShapeFactory
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.drawing.TailDirection
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.ModeKind
import com.karapp.drawguidance.ui.screens.canvasedit.components.BucketPaint
import com.karapp.drawguidance.ui.screens.canvasedit.state.BalloonTextOptions
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialArt
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class DocsApp : TestDrawGuidanceApp() {
    override val initialLanguage: String? get() = System.getenv("DG_DOCS_LANG")?.takeIf { it.isNotBlank() } ?: "tr"
}

/**
 * v64 K21 web dokümantasyonundaki dört örnek çalışma: uygulamanın gerçek ekranında adım adım çizilir, her karesi
 * `DG_DOCS/video/<bölüm>/<dil>` klasörüne yazılır (`docs-video.py` videoya çevirir), her adımın sonunda tam boy görüntü.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DocsApp::class, qualifiers = "w411dp-h891dp-xxhdpi")
class V64DocsExamples : V64DocsBase() {
    private var section = ""
    private var n = 0
    private var clock = 0.0
    private val list = StringBuilder()
    private val steps = StringBuilder()
    private val dir get() = File(out, "video/$section/$lang").apply { mkdirs() }
    private fun t(tr: String, en: String) = if (lang == "tr") tr else en

    private fun begin(kind: CanvasKind, name: String, w: Int, h: Int, pages: Int = 1, id: String) {
        assumeTrue(System.getenv("DG_DOCS") != null)
        section = id; dir.listFiles()?.forEach { it.delete() }
        open(kind, name, w, h, pages); settle(8)
        frame(1.2)
    }

    /** Ekranın yarı boyda karesi; [finger] verilirse parmak izi çizilir (çizim alanı koordinatı). */
    private fun frame(seconds: Double = 1 / 12.0, finger: Offset? = null) {
        val root = compose.activity.window.decorView
        val w = 540; val k = w / root.width.toFloat(); val h = (root.height * k).toInt() / 2 * 2
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val at = finger?.let { p -> compose.onNodeWithTag("drawing_canvas").fetchSemanticsNode().positionInRoot + p }
        compose.runOnUiThread {
            val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST")
            val views = (global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<View>).toList()
            val c = Canvas(bmp); c.scale(k, k)
            views.filter { it.width > 0 && it.isShown }.forEach { v ->
                val o = IntArray(2); v.getLocationOnScreen(o); c.save(); c.translate(o[0].toFloat(), o[1].toFloat()); v.draw(c); c.restore()
            }
            if (at != null) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = 0x55FF5A1F; c.drawCircle(at.x, at.y, 46f, p); p.color = 0xCCFF5A1F.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = 6f; c.drawCircle(at.x, at.y, 46f, p)
            }
        }
        val f = File(dir, "f%05d.jpg".format(n++)); f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 93, it) }; bmp.recycle()
        list.append("file '${f.name}'\nduration ${"%.4f".format(java.util.Locale.US, seconds)}\n"); clock += seconds
        File(dir, "list.txt").writeText(list.toString())
    }

    private fun step(key: String, hold: Double = 1.4, block: () -> Unit) {
        val from = clock; block(); settle(3); frame(hold); save("$section/$lang/step-$key")
        steps.append("$key\t${"%.2f".format(java.util.Locale.US, from)}\t${"%.2f".format(java.util.Locale.US, clock)}\n"); File(dir, "steps.tsv").writeText(steps.toString())
    }

    private fun ending() { save("$section/$lang/result"); frame(2.0) }
    private fun ui(block: () -> Unit) { compose.runOnIdle(block); compose.waitForIdle() }
    private fun strokes() = vm().canvas.value!!.strokes

    /** Gerçek parmak hareketi: tuval noktalarından geçen çizgi, [frames] kareyle. */
    private fun draw(points: List<Offset>, frames: Int = 12) {
        val s = points.map(::fittedScreen); val node = compose.onNodeWithTag("drawing_canvas")
        node.performTouchInput { down(s.first()) }
        val per = maxOf(1, s.size / frames.coerceAtLeast(1))
        s.drop(1).chunked(per).forEach { part ->
            node.performTouchInput { part.forEach { moveTo(it, delayMillis = 6) } }; compose.waitForIdle(); frame(finger = part.last())
        }
        node.performTouchInput { up() }; compose.waitForIdle(); settle(1)
    }

    private fun brush(type: BrushType, color: String, size: Float, opacity: Float = 1f) = ui {
        vm().selectBrush(type); vm().updateBrushColor(color); vm().updateBrushSize(size); vm().updateBrushOpacity(opacity)
    }

    private fun dense(p: List<Offset>, step: Float = 14f): List<Offset> {
        val o = ArrayList<Offset>()
        for (i in 0 until p.size - 1) { val a = p[i]; val b = p[i + 1]; val m = maxOf(1, ((b - a).getDistance() / step).toInt()); for (k in 0 until m) o += a + (b - a) * (k / m.toFloat()) }
        return o + p.last()
    }

    /** Kapalı dış çizgi çizilir, boya kutusuyla ([colors] tek renk ya da gradyan) içi doldurulur. */
    private fun region(outline: List<Offset>, colors: List<String>, inside: Offset, line: String = colors.last(), width: Float = 4f, angle: Float = 90f, frames: Int = 10, radial: Boolean = false) {
        brush(BrushType.INK_PEN, line, width)
        val before = strokes().size
        draw(dense(outline + outline.first()), frames)
        waitFor { strokes().size > before }
        ui { vm().startBucket(if (colors.size == 1) BucketPaint(colors[0]) else BucketPaint(gradient = GradientSpec(colors, angle, radial))) }
        ui { vm().bucketAt(inside.x, inside.y, 6f); vm().stopBucket(); vm().clearSelection() }
        ui { vm().chooseMode(EditMode.DRAW) }
        frame(0.25, finger = fittedScreen(inside))
    }

    private fun circle(c: Offset, rx: Float, ry: Float = rx, m: Int = 60) = (0 until m).map { Offset(c.x + rx * cos(it * 2 * PI / m).toFloat(), c.y + ry * sin(it * 2 * PI / m).toFloat()) }
    private fun o(vararg v: Int) = v.toList().chunked(2).map { Offset(it[0].toFloat(), it[1].toFloat()) }

    private fun pine(x: Float, base: Float, h: Float, color: String) {
        val w = h * 0.2f; val tiers = 6; val right = ArrayList<Offset>(); val left = ArrayList<Offset>()
        for (i in 0 until tiers) {
            val y = base - h + h * 0.93f * (i + 1) / tiers; val r = w * (i + 1.2f) / tiers
            right += Offset(x + r, y); right += Offset(x + r * 0.52f, y - h * 0.012f); left += Offset(x - r, y); left += Offset(x - r * 0.52f, y - h * 0.012f)
        }
        val outline = listOf(Offset(x, base - h)) + right + listOf(Offset(x + w * 0.09f, base - h * 0.07f), Offset(x + w * 0.09f, base), Offset(x - w * 0.09f, base), Offset(x - w * 0.09f, base - h * 0.07f)) + left.asReversed()
        region(outline, listOf(color), Offset(x, base - h * 0.35f), width = 3f, frames = 4)
    }

    // --- 1. Sanatsal çizim: göl kıyısında gün batımı ---

    @Test
    fun artistic() {
        begin(CanvasKind.SIMPLE_ART, t("Gün batımı", "Sunset"), 1080, 1440, id = "artistic")
        ui { vm().chooseMode(EditMode.DRAW) }
        step("sky") {
            ui { vm().startBucket(BucketPaint(gradient = GradientSpec(listOf("#232A5C", "#5A3D8C", "#C9537F", "#FF9A5C", "#FFD9A0"), 90f))) }
            ui { vm().bucketAt(540f, 300f, 6f); vm().stopBucket() }
            ui { vm().chooseMode(EditMode.DRAW) }
        }
        step("sun") {
            brush(BrushType.AIRBRUSH, "#FFE2A8", 420f, 0.35f); draw(dense(o(520, 690, 600, 690), 6f), 4)
            region(circle(Offset(560f, 690f), 88f), listOf("#FFF6D8", "#FFDF9A"), Offset(560f, 690f), line = "#FFE7B0", radial = true)
        }
        step("clouds") {
            brush(BrushType.AIRBRUSH, "#FFD3C0", 46f, 0.35f)
            listOf(o(90, 420, 260, 408, 430, 422), o(300, 470, 520, 462, 700, 474), o(690, 330, 860, 320, 1010, 332), o(620, 545, 820, 538, 980, 548)).forEach { draw(dense(TutorialArt.smooth(it), 16f), 6) }
        }
        step("mountains") {
            ui { vm().addLayer() }
            region(o(0, 832, 0, 640, 70, 596, 120, 560, 180, 606, 230, 628, 300, 520, 340, 498, 390, 556, 440, 596, 520, 648, 600, 610, 670, 552, 740, 498, 790, 462, 840, 520, 900, 582, 960, 548, 1010, 528, 1050, 574, 1080, 600, 1080, 832), listOf("#5F4590", "#C06A90"), Offset(320f, 700f))
            region(o(0, 846, 0, 726, 90, 668, 150, 646, 220, 700, 280, 734, 360, 700, 420, 684, 500, 752, 600, 772, 700, 736, 780, 676, 830, 652, 900, 704, 970, 730, 1040, 672, 1080, 650, 1080, 846), listOf("#372A63", "#84497F"), Offset(200f, 790f))
        }
        step("lake") {
            region(o(0, 840, 1080, 840, 1080, 1440, 0, 1440), listOf("#FFB478", "#C65F86", "#5A3D84", "#1D2352"), Offset(540f, 1150f), frames = 8)
            brush(BrushType.SOFT_ROUND, "#FFF0C4", 12f, 0.75f)
            val rnd = java.util.Random(7)
            for (i in 0 until 14) { val y = 866f + i * 24f; val half = 120f * (1f - i / 20f) * (0.55f + rnd.nextFloat() * 0.5f); val cx = 560f + (rnd.nextFloat() - 0.5f) * 40f; draw(listOf(Offset(cx - half, y), Offset(cx, y + 1f), Offset(cx + half, y)), 2) }
        }
        step("boat") {
            region(o(690, 1010, 850, 1010, 822, 1046, 716, 1046), listOf("#1A1838"), Offset(770f, 1028f), width = 3f, frames = 5)
            region(o(766, 1000, 766, 838, 690, 1000), listOf("#FFF3DC", "#F5B98C"), Offset(748f, 960f), width = 3f, frames = 5)
            region(o(778, 1000, 778, 862, 836, 1000), listOf("#FFE3C2", "#E59A80"), Offset(792f, 970f), width = 3f, frames = 5)
            brush(BrushType.INK_PEN, "#1A1838", 6f); draw(dense(o(772, 1012, 772, 826)), 4)
            brush(BrushType.SOFT_ROUND, "#FFE7C6", 7f, 0.55f); draw(o(700, 1062, 770, 1064, 844, 1062), 2); draw(o(724, 1082, 770, 1083, 816, 1082), 2)
        }
        step("trees") {
            ui { vm().addLayer() }
            region(o(0, 1210, 90, 1196, 190, 1222, 300, 1284, 420, 1330, 560, 1362, 720, 1366, 880, 1340, 1000, 1300, 1080, 1286, 1080, 1440, 0, 1440), listOf("#17163A", "#0D0D24"), Offset(300f, 1390f))
            pine(70f, 1240f, 560f, "#12122E"); pine(190f, 1262f, 440f, "#17173A"); pine(292f, 1310f, 320f, "#12122E"); pine(1010f, 1330f, 470f, "#12122E"); pine(908f, 1360f, 330f, "#17173A")
        }
        step("details") {
            brush(BrushType.INK_PEN, "#2A2352", 5f)
            listOf(330f to 250f, 400f to 290f, 455f to 236f, 262f to 300f).forEach { (x, y) -> draw(TutorialArt.smooth(listOf(Offset(x - 30f, y - 10f), Offset(x - 14f, y - 14f), Offset(x, y), Offset(x + 14f, y - 14f), Offset(x + 30f, y - 10f)), 5), 3) }
            brush(BrushType.INK_PEN, "#0D0D24", 5f)
            listOf(420f, 452f, 486f, 640f, 676f, 712f).forEachIndexed { i, x -> draw(TutorialArt.smooth(listOf(Offset(x, 1372f), Offset(x + 6f, 1310f - i % 3 * 14f), Offset(x + 20f, 1258f - i % 3 * 18f)), 6), 2) }
            brush(BrushType.SOFT_ROUND, "#FFFFFF", 6f, 0.9f)
            listOf(120f to 90f, 250f to 150f, 410f to 70f, 590f to 130f, 760f to 60f, 900f to 160f, 1000f to 90f, 680f to 210f).forEach { (x, y) -> draw(listOf(Offset(x, y), Offset(x + 1.5f, y)), 1) }
        }
        step("layers") { ui { vm().togglePanel(com.karapp.drawguidance.ui.screens.canvasedit.PanelTab.LAYERS) }; settle(6) }
        ui { vm().closePanel() }; settle(4); ending()
    }

    // --- 2. Vektörel çizim: kahve dükkânı logosu ---

    /** Şekil gerçek sürüklemeyle çizilir. */
    private fun shape(kind: ShapeKind, a: Offset, b: Offset, style: ShapeStyle, frames: Int = 8): String {
        val ids = strokes().map { it.id }.toSet()
        ui { vm().selectShape(kind); vm().updateShapeStyle(style); vm().setNewShapeFill(style.fillColorHex) }
        draw((0..16).map { a + (b - a) * (it / 16f) }, frames)
        waitFor { strokes().any { it.id !in ids } }
        ui { if (vm().mode.value.kind != ModeKind.BASE) vm().finishAction(); vm().clearSelection() }
        return strokes().first { it.id !in ids }.id
    }

    private fun add(s: Stroke, hold: Double = 0.5) { ui { vm().tutorialHost.commitElements(listOf(s)) }; frame(hold) }

    @Test
    fun vector() {
        begin(CanvasKind.ART, t("Kahve logosu", "Coffee logo"), 1200, 1200, id = "vector")
        val green = "#1F4B3A"; val cream = "#F7EFE2"; val copper = "#C0703A"; val dark = "#3A2418"
        step("badge") {
            ui { vm().setBackgroundColor(cream) }
            shape(ShapeKind.CIRCLE, Offset(110f, 110f), Offset(1090f, 1090f), ShapeStyle(green, 6f, green))
            shape(ShapeKind.CIRCLE, Offset(150f, 150f), Offset(1050f, 1050f), ShapeStyle(cream, 7f, null))
            shape(ShapeKind.CIRCLE, Offset(285f, 285f), Offset(915f, 915f), ShapeStyle(cream, 6f, cream))
        }
        step("cup") {
            shape(ShapeKind.ELLIPSE, Offset(395f, 742f), Offset(805f, 822f), ShapeStyle(green, 8f, "#E3D3BA"))
            region(o(450, 560, 456, 620, 472, 680, 500, 728, 540, 762, 600, 772, 660, 762, 700, 728, 728, 680, 744, 620, 750, 560), listOf(copper), Offset(600f, 660f), line = dark, width = 9f)
            shape(ShapeKind.ELLIPSE, Offset(450f, 530f), Offset(750f, 592f), ShapeStyle(dark, 9f, dark))
            brush(BrushType.INK_PEN, dark, 20f); draw(TutorialArt.smooth(o(744, 598, 806, 590, 828, 636, 792, 688, 716, 706), 12), 8)
        }
        step("steam") {
            brush(BrushType.INK_PEN, copper, 15f)
            listOf(520, 600, 680).forEachIndexed { i, x -> val y = if (i == 1) 340 else 372; draw(TutorialArt.smooth(o(x, 500, x - 24, 500 - (500 - y) / 3, x + 24, 500 - (500 - y) * 2 / 3, x, y), 12), 6) }
        }
        step("text") {
            fun arc(r: Float, from: Double, to: Double) = (0..48).map { val a = (from + (to - from) * it / 48) * PI / 180; Offset(600f + r * cos(a).toFloat(), 600f + r * sin(a).toFloat()) }
            fun ring(text: String, r: Float, from: Double, to: Double, size: Float) {
                val path = TutorialArt.shape("LINE", Offset(0f, 0f), Offset(1f, 1f), ShapeStyle(green, 1f))!!
                brush(BrushType.INK_PEN, green, 2f)
                val ids = strokes().map { it.id }.toSet(); draw(arc(r, from, to), 5); waitFor { strokes().any { it.id !in ids } }
                val host = strokes().first { it.id !in ids }; check(path.id != host.id)
                val s = TutorialArt.text(text, 300f, 200f, size, cream, TextFont.SANS, bold = true)
                val on = com.karapp.drawguidance.ui.drawing.TextOnPath.attach(s, host); add(on ?: error("yola yerleşmedi: ${host.points.size}"), 0.6)
            }
            ring(t("KAHVE DURAĞI", "COFFEE CORNER"), 350f, 205.0, 335.0, 78f)
            ring(t("TAZE KAVRULMUŞ", "FRESHLY ROASTED"), 412f, 150.0, 30.0, 52f)
        }
        step("stars") {
            shape(ShapeKind.STAR, Offset(196f, 566f), Offset(256f, 626f), ShapeStyle(copper, 2f, copper), 4)
            shape(ShapeKind.STAR, Offset(944f, 566f), Offset(1004f, 626f), ShapeStyle(copper, 2f, copper), 4)
        }
        step("elements") { ui { vm().togglePanel(com.karapp.drawguidance.ui.screens.canvasedit.PanelTab.ELEMENTS) }; settle(6) }
        ui { vm().closePanel() }; settle(4); ending()
    }

    // --- 3. Çizgi roman: dört sayfa ---

    private fun images() = strokes().filter { it.brushType == BrushType.IMAGE }
    private fun bounds(id: String) = strokes().first { it.id == id }.points.let { p -> Rect(p.minOf { it.x }, p.minOf { it.y }, p.maxOf { it.x }, p.maxOf { it.y }) }
    private fun panels() = vm().comicPanelRects().entries.sortedWith(compareBy({ (it.value.top / 40).toInt() }, { it.value.left }))

    private fun place(id: String, variant: String, p: Rect, x: Float, height: Float, bottom: Float = 1f) {
        val v = ComicAssets.catalog.characters.first { it.id == id }.variants.first { it.id == variant }
        val before = images().size
        ui { vm().addHere("characters", p.center); vm().insertCharacter(v) }; waitFor(20_000) { images().size == before + 1 }
        val s = images().last().id
        ui { val b = bounds(s); vm().selectOnlyAt(b.center.x, b.center.y, 4f); val f = p.height * height / b.height; vm().scaleSelected(f, f, b.center) }
        ui { val b = bounds(s); vm().moveSelectionTo(p.left + p.width * x - b.width / 2f, p.top + p.height * bottom - b.height) }
        ui { vm().clearSelection() }; settle(2); frame(0.4)
    }

    private fun scene(id: String, leaf: Int) {
        val b = ComicAssets.catalog.backgrounds.first { it.id == id }; val before = images().size
        ui { vm().insertLocationBackground(b, leaf) }; waitFor(20_000) { images().size == before + 1 }; settle(2); frame(0.4)
    }

    private fun say(p: Rect, x: Float, y: Float, text: String, tail: TailDirection = TailDirection.BOTTOM_LEFT, style: BalloonStyle = BalloonStyle.SPEECH, width: Float = 0.42f) {
        val before = strokes().size
        ui { vm().addHere("balloon", Offset(p.left + p.width * x, p.top + p.height * y)); vm().insertBalloon(style, 1, BalloonTextOptions(content = text, tail = tail, width = p.width * width)) }
        waitFor { strokes().size > before }; ui { vm().clearSelection() }; settle(2); frame(0.6)
    }

    private fun template(id: String) { ui { vm().insertTemplate(id) }; waitFor { panels().isNotEmpty() }; ui { vm().clearSelection() }; settle(3); frame(0.6) }
    private fun calm() { ui { vm().clearSelection(); if (vm().mode.value.kind != ModeKind.BASE) vm().finishAction() }; ui { vm().chooseMode(EditMode.DRAW) }; settle(4) }

    @Test
    fun comic() {
        begin(CanvasKind.COMIC, t("Kayıp Resim", "The Lost Drawing"), 1240, 1754, 4, id = "comic")
        val ece = "ogrenci_ece"; val arda = "ogrenci_arda"
        step("panels") { ui { vm().goToPage(0) }; settle(3); template("three_big") }
        step("scenes") { val p = panels(); scene("okul_koridor", p[0].key); scene("okul_koridor2", p[1].key); scene("okul_koridor", p[2].key) }
        step("characters") {
            val p = panels().map { it.value }
            place(ece, "poz_05", p[0], 0.62f, 0.86f); place(ece, "gunluk_02", p[1], 0.5f, 0.66f); place(ece, "ifade_04", p[2], 0.5f, 0.6f)
        }
        step("balloons") {
            val p = panels().map { it.value }
            say(p[0], 0.26f, 0.2f, t("Yine herkes çıkmış, koridor bomboş.", "Everyone has left. The hallway is empty."), TailDirection.BOTTOM_RIGHT, width = 0.36f)
            say(p[1], 0.5f, 0.14f, t("Yerde bir resim var!", "There's a drawing on the floor!"), width = 0.7f)
            say(p[2], 0.5f, 0.16f, t("Ne kadar güzel… Kimin acaba?", "It's beautiful… Whose is it?"), style = BalloonStyle.THOUGHT, width = 0.72f)
            calm(); save("comic/$lang/page-1")
        }
        step("page2") {
            ui { vm().goToPage(1) }; settle(5); template("three_rows"); val k = panels(); val p = k.map { it.value }
            scene("sinif", k[0].key); scene("sinif", k[1].key); scene("okul_koridor2", k[2].key)
            place(arda, "gunluk_01", p[0], 0.7f, 0.86f); place(arda, "ifade_06", p[1], 0.26f, 0.72f); place(ece, "ifade_03", p[1], 0.76f, 0.72f)
            place(ece, "poz_06", p[2], 0.7f, 0.96f); place(arda, "poz_01", p[2], 0.3f, 0.96f)
            say(p[0], 0.28f, 0.26f, t("Resmimi kaybettim. Yarın yarışma var!", "I lost my drawing. The contest is tomorrow!"), TailDirection.BOTTOM_RIGHT, width = 0.4f)
            say(p[1], 0.5f, 0.17f, t("Bunu mu arıyorsun?", "Is this what you're looking for?"), TailDirection.BOTTOM_RIGHT, width = 0.32f)
            say(p[2], 0.5f, 0.17f, t("Evet! Nerede buldun?", "Yes! Where did you find it?"), width = 0.3f)
            calm(); save("comic/$lang/page-2")
        }
        step("page3") {
            ui { vm().goToPage(2) }; settle(5); template("three_big_bottom"); val k = panels(); val p = k.map { it.value }
            scene("okul_cati", k[0].key); scene("okul_cati", k[1].key); scene("okul_cati", k[2].key)
            place(arda, "ifade_07", p[0], 0.5f, 0.64f); place(ece, "ifade_05", p[1], 0.5f, 0.64f); place(arda, "poz_04", p[2], 0.28f, 0.84f); place(ece, "poz_07", p[2], 0.68f, 0.8f)
            say(p[0], 0.5f, 0.16f, t("Göndermeye çekiniyorum…", "I'm nervous about sending it…"), width = 0.76f)
            say(p[1], 0.5f, 0.16f, t("Çekinme. Bu resim harika!", "Don't be. It's wonderful!"), TailDirection.BOTTOM_RIGHT, width = 0.76f)
            say(p[2], 0.5f, 0.13f, t("O zaman birlikte gidelim!", "Then let's go together!"), width = 0.4f)
            calm(); save("comic/$lang/page-3")
        }
        step("page4") {
            ui { vm().goToPage(3) }; settle(5); template("two_rows"); val k = panels(); val p = k.map { it.value }
            scene("sakura_sokak", k[0].key); scene("cati_teras", k[1].key)
            place(arda, "aksiyon_01", p[0], 0.3f, 0.8f, 0.98f); place(ece, "poz_06", p[0], 0.7f, 0.8f)
            place(arda, "ifade_04", p[1], 0.3f, 0.66f); place(ece, "ifade_02", p[1], 0.72f, 0.66f)
            say(p[0], 0.5f, 0.12f, t("Koş, yetişeceğiz!", "Run, we'll make it!"), width = 0.32f)
            say(p[1], 0.5f, 0.12f, t("Birinci olduk!", "We won first place!"), width = 0.32f)
            ui { vm().addHere("sfx", Offset(p[0].left + p[0].width * 0.14f, p[0].top + p[0].height * 0.2f)); vm().insertSfx(com.karapp.drawguidance.content.comic.ComicSfx.presets.first { it.text == "VUUUŞ" }) }
            calm(); save("comic/$lang/page-4")
        }
        ui { vm().goToPage(0) }; settle(5); ending()
    }

    // --- 4. Not alma: eğik atış ders notu ---

    @Test
    fun notes() {
        begin(CanvasKind.NOTES, t("Eğik atış", "Projectile motion"), 1080, 1440, id = "notes")
        val ink = "#1E2A44"; val accent = "#C2410C"; val blue = "#1D4ED8"
        step("paper") {
            val lined = com.karapp.drawguidance.content.paper.PaperCatalog.byId("note.ruled_plain")!!
            ui { vm().setBackgroundColor("#FFFDF7"); vm().setBackgroundSpec(BackgroundSpec(patternId = lined.id, patternOpacity = 0.6f)) }
        }
        step("title") {
            add(TutorialArt.text(t("Eğik atış", "Projectile motion"), 70f, 60f, 76f, ink, bold = true))
            add(TutorialArt.text(t("Fizik 11 · Kuvvet ve hareket", "Physics 11 · Force and motion"), 72f, 158f, 32f, accent))
            brush(BrushType.NOTE_HIGHLIGHTER, "#FDE047", 26f); draw(dense(o(70, 214, 560, 214), 18f), 8)
        }
        val box = Rect(80f, 262f, 1000f, 772f); val id = "docs-projectile"
        fun shot(v: Map<String, String>) = ShapeFactory.build("lib.sci.phys.projectile", box.topLeft, box.bottomRight, ShapeStyle(ink, 3f), null, id, 0, params = v)!!
        step("shape") { add(shot(mapOf("v" to "20", "theta" to "45")), 0.8) }
        step("values") {
            listOf(50, 55, 60, 55, 50, 45, 40, 35, 40, 45).forEach { a -> ui { vm().tutorialHost.mutate { l -> l.map { if (it.id == id) shot(mapOf("v" to "20", "theta" to "$a")).copy(order = it.order) else it } } }; frame(0.3) }
        }
        step("explain") {
            listOf(
                t("Yatayda hız sabittir, düşeyde yer çekimi etki eder.", "Horizontal speed is constant; gravity acts vertically."),
                t("Tepe noktasında düşey hız sıfırdır.", "At the highest point the vertical speed is zero."),
                t("45° açıyla atılan cisim en uzağa gider.", "An object launched at 45° travels farthest."),
            ).forEachIndexed { i, s -> add(TutorialArt.text("•  $s", 80f, 806f + i * 58f, 34f, ink)) }
        }
        step("formulas") {
            add(TutorialArt.text(t("Formüller", "Formulas"), 80f, 1008f, 42f, accent, bold = true))
            add(TutorialArt.formula("physics.velocity", 90f, 1080f, 48f, blue)!!); add(TutorialArt.formula("physics.position", 90f, 1170f, 48f, blue)!!)
        }
        step("handwriting") {
            brush(BrushType.NOTE_BALLPOINT, accent, 5f)
            draw(TutorialArt.roughCircle(Offset(300f, 1204f), 1f, 3).map { Offset(300f + (it.x - 300f) * 250f, 1204f + (it.y - 1204f) * 62f) }, 10)
            TutorialArt.handwriting(t("sinavda cikar", "on the exam"), 5, Rect(620f, 1150f, 1010f, 1230f)).forEach { draw(it, 3) }
            draw(dense(o(600, 1196, 566, 1200, 584, 1186)), 3)
        }
        ending()
    }
}
