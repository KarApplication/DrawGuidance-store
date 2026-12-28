package com.karapp.drawguidance

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.content.model3d.Model3D
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.ShapeSpec
import com.karapp.drawguidance.data.model.ShapeStyle
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.SubPath
import com.karapp.drawguidance.data.model.TextFont
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.data.templates.CanvasTemplates
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialAnchor
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialArt
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialCapture
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialDemo
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialGroup
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialLive
import com.karapp.drawguidance.ui.screens.canvasedit.tutorial.TutorialStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * v64 web sitesindeki örnek videoların kareleri: ayrıntılı çizimler (tools/web-docs/showcase klasörü), uygulamanın hazır
 * çizgi roman ve ders şablonları ve örnek 3B çizim, düzenleyicinin içinde baştan sona yapılır. Yalnız
 * `DG_SHOWCASE=<sahne klasörü>`, `DG_DOCS=<çıktı>` ve `DG_SCENE=<sahne>` ile çalışır; dil `DG_DOCS_LANG`.
 * `DG_PACKAGES=<klasör>` verilirse kare çekilmez: çizim bir kez kurulur ve paylaşım paketi (`<sahne>.dgpack`) olarak
 * yazılır; mağaza görüntüleri iki platformda bu paketten açılır.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DocsApp::class, qualifiers = "tr-w600dp-h840dp-xhdpi")
class V64ShowcaseTest : V32EditorBase() {
    private val lang: String get() = System.getenv("DG_DOCS_LANG") ?: "tr"
    private val scenes: File get() = File(System.getenv("DG_SHOWCASE") ?: ".")
    private val texts by lazy {
        File(scenes, "texts.txt").readLines().filter { it.isNotBlank() && it[0] != '#' }.associate { l -> l.split('|').let { it[0] to it[if (lang == "tr") 1 else 2] } }
    }
    private val out: File by lazy { File(System.getenv("DG_DOCS") ?: ".", "showcase/$lang/${System.getenv("DG_SCENE")}").apply { deleteRecursively(); mkdirs() } }
    private var frame = 0
    private var failure: Throwable? = null

    private fun grab(): Bitmap {
        val root = compose.activity.window.decorView
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(android.graphics.Canvas(b)) }
        return b
    }

    private val packages: File? get() = System.getenv("DG_PACKAGES")?.let(::File)

    private fun shoot(b: Bitmap = grab()) {
        File(out, "f%05d.jpg".format(frame++)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        b.recycle()
    }

    /** Bir kare (50 ms) ilerler ve çeker. */
    private fun tick() { advanceMain(FRAME); if (packages == null) shoot() }

    @Test
    fun record() {
        val id = System.getenv("DG_SCENE")
        assumeTrue(id != null && System.getenv("DG_SHOWCASE") != null)
        when {
            id!!.startsWith("template-") -> template(id.removePrefix("template-"))
            id == "sketch3d" -> sketch3d()
            else -> scene(JSONObject(File(scenes, "$id.json").readText()))
        }
    }

    // ------------------------------------------------------------------ çizilen sahneler

    private fun scene(d: JSONObject) {
        val kind = CanvasKind.valueOf(d.getString("kind"))
        open(kind, d.getInt("w"), d.getInt("h"))
        val paper = d.optJSONArray("paper")?.strings()
        play(kind, d.getJSONArray("steps").objects().mapIndexed { i, s ->
            Step(s.getString("key"), EditMode.valueOf(s.getString("mode")).takeIf { kind != CanvasKind.NOTES && kind != CanvasKind.KIDS }) {
                if (i == 0 && paper != null) { host.setPaperGradient(GradientSpec(paper, 90f)); pause(400) }
                items(s.getJSONArray("items").objects(), if (packages == null) s.getDouble("seconds") * 1000 else 0.0)
            }
        })
    }

    private class Step(val key: String, val mode: EditMode?, val demo: suspend TutorialDemo.() -> Unit)

    private suspend fun TutorialDemo.items(items: List<JSONObject>, ms: Double) {
        val total = items.sumOf { it.optDouble("weight", 1.0) }.coerceAtLeast(0.01)
        var debt = 0.0
        for (it in items) {
            debt += ms * it.optDouble("weight", 1.0) / total
            val frames = (debt / FRAME).toInt()
            debt -= frames * FRAME
            when (it.getString("t")) {
                "layer" -> host.demoLayer(LayerBlend.valueOf(it.getString("blend")))
                "brush" -> brush(it, frames)
                "shape" -> shape(it, frames)
                "text" -> { wait(frames, null); host.commitElements(listOf(label(it))) }
                "arc" -> arc(it, frames)
                "lib" -> lib(it, frames)
            }
        }
        live(TutorialLive())
    }

    private suspend fun TutorialDemo.wait(frames: Int, at: Offset?) {
        if (at != null && frames > 0) live(TutorialLive(pointer = at, pressed = true))
        if (frames > 0) pause(frames * FRAME)
    }

    private suspend fun TutorialDemo.brush(it: JSONObject, frames: Int) {
        val pts = it.getJSONArray("p").points()
        val path = TutorialDemo.resample(pts, 5f)
        val s = Stroke(
            id = id(), points = path.mapIndexed { i, o -> StrokePoint(o.x, o.y, (.4f + .6f * sin(PI.toFloat() * i / path.size.coerceAtLeast(1)))) },
            colorHex = it.getString("c"), brushType = BrushType.valueOf(it.getString("b")), sizePx = it.getDouble("s").toFloat(), opacity = it.optDouble("op", 1.0).toFloat(), order = 0,
        )
        for (f in 1..frames) {
            val n = (path.size * f / frames).coerceIn(1, path.size)
            live(TutorialLive(listOf(s.copy(points = s.points.subList(0, n))), pointer = path[n - 1], pressed = true)); pause(FRAME)
        }
        host.commitStroke(s, false)
    }

    private suspend fun TutorialDemo.shape(it: JSONObject, frames: Int) {
        val subs = it.getJSONArray("paths").objects()
        val pts = subs.map { q -> q.getJSONArray("p").points() }
        val stroke = it.text("stroke"); val fill = it.text("fill")
        val grad = it.optJSONArray("grad")?.strings()
        val op = it.optDouble("op", 1.0).toFloat()
        val sw = it.optDouble("sw", 0.0).toFloat()
        fun build(n: Int) = Stroke(
            id = id(), points = pts.take(n).flatten().map { o -> StrokePoint(o.x, o.y) }, colorHex = stroke ?: fill ?: grad!!.first(), brushType = BrushType.SHAPE, sizePx = sw, opacity = op, order = 0,
            shape = ShapeSpec(
                "path",
                subs.take(n).mapIndexed { i, q -> SubPath(pts[i].size, closed = q.optBoolean("closed", true), fillColorHex = q.text("fill"), strokeColorHex = q.text("stroke"), widthScale = if (stroke == null && q.text("stroke") == null) 0f else if (q.has("w")) q.getDouble("w").toFloat() else null) },
                ShapeStyle(strokeColorHex = stroke ?: fill ?: grad!!.first(), strokeWidth = sw, fillColorHex = fill ?: grad?.let { c -> c[c.size / 2] }, fillGradient = grad?.let { c -> GradientSpec(c, it.optDouble("angle", 90.0).toFloat(), it.optBoolean("radial")) }),
            ),
        )
        when (it.optString("how")) {
            "trace" -> {
                val path = TutorialDemo.resample(pts[0] + pts[0].first(), 6f)
                val ink = stroke ?: grad?.last() ?: fill!!
                val trace = maxOf(frames - 1, 0)
                for (f in 1..trace) {
                    val n = (path.size * f / trace).coerceIn(2, path.size)
                    val line = Stroke(
                        id = "trace", points = path.take(n).map { o -> StrokePoint(o.x, o.y) }, colorHex = ink, brushType = BrushType.SHAPE, sizePx = 4f, opacity = 1f, order = 0,
                        shape = ShapeSpec("path", listOf(SubPath(n)), ShapeStyle(strokeColorHex = ink, strokeWidth = maxOf(sw, 4f))),
                    )
                    live(TutorialLive(listOf(line), pointer = path[n - 1], pressed = true)); pause(FRAME)
                }
            }
            "reveal" -> for (f in 1..frames) {
                val n = (subs.size * f / frames).coerceIn(1, subs.size)
                live(TutorialLive(listOf(build(n)), pointer = center(pts[n - 1]), pressed = true)); pause(FRAME)
            }
            else -> wait(frames, center(pts.last()))
        }
        host.commitElements(listOf(build(subs.size)))
    }

    /** Uygulamanın kütüphanesinden ders şekli: köşesinden sürüklenerek büyür. */
    private suspend fun TutorialDemo.lib(it: JSONObject, frames: Int) {
        val at = Offset(it.getDouble("x").toFloat(), it.getDouble("y").toFloat()); val size = Offset(it.getDouble("w").toFloat(), it.getDouble("h").toFloat())
        val params = it.getJSONObject("params").let { p -> p.keys().asSequence().associateWith(p::getString) }.ifEmpty { null }
        fun build(k: Float) = com.karapp.drawguidance.ui.drawing.ShapeFactory.build(
            "lib." + it.getString("id"), at, at + size * k, ShapeStyle(strokeColorHex = "#1F2A44", strokeWidth = 2.6f), id = id(), order = 0, params = params,
        ) ?: error("şekil kurulamadı: ${it.getString("id")}")
        val drag = minOf(frames, 16)
        for (f in 1..drag) { val e = 1f - (1f - f / drag.toFloat()).let { v -> v * v }; val k = maxOf(e, .08f); live(TutorialLive(listOf(build(k)), pointer = at + size * k, pressed = true)); pause(FRAME) }
        host.commitElements(listOf(build(1f))); live(TutorialLive())
        if (frames > drag) pause((frames - drag) * FRAME)
    }

    private fun center(p: List<Offset>) = Offset(p.map { it.x }.average().toFloat(), p.map { it.y }.average().toFloat())

    private fun label(it: JSONObject): Stroke {
        val font = TextFont.valueOf(it.getString("font")); val size = it.getDouble("size").toFloat(); val s = texts.getValue(it.getString("key"))
        val (w, h) = TutorialArt.measure(s, size, font, it.optBoolean("bold"))
        val dx = if (it.optString("align") == "LEFT") 0f else w / 2
        return TutorialArt.text(s, it.getDouble("x").toFloat() - dx, it.getDouble("y").toFloat() - h / 2, size, it.getString("color"), font, bold = it.optBoolean("bold"))
    }

    /** Çember boyunca yazı: her harf kendi açısında (yazının ortası a0–a1'in ortasında). */
    private suspend fun TutorialDemo.arc(it: JSONObject, frames: Int) {
        val font = TextFont.valueOf(it.getString("font")); val size = it.getDouble("size").toFloat(); val s = texts.getValue(it.getString("key"))
        val c = Offset(it.getDouble("cx").toFloat(), it.getDouble("cy").toFloat()); val r = it.getDouble("r").toFloat()
        val a0 = it.getDouble("a0"); val a1 = it.getDouble("a1"); val dir = if (a1 > a0) 1 else -1
        val step = (a1 - a0) / s.length
        val letters = s.mapIndexedNotNull { i, ch ->
            if (ch == ' ') return@mapIndexedNotNull null
            val a = Math.toRadians(a0 + step * (i + .5)).toFloat(); val turn = a + dir * PI.toFloat() / 2
            val (w, h) = TutorialArt.measure(ch.toString(), size, font)
            val at = c + Offset(cos(a), sin(a)) * r
            val t = TutorialArt.text(ch.toString(), at.x - w / 2, at.y - h / 2, size, it.getString("color"), font)
            t.copy(points = t.points.map { p -> val x = p.x - at.x; val y = p.y - at.y; p.copy(x = at.x + x * cos(turn) - y * sin(turn), y = at.y + x * sin(turn) + y * cos(turn)) })
        }
        letters.forEachIndexed { i, t -> wait(frames * (i + 1) / letters.size - frames * i / letters.size, Offset(t.points.map { p -> p.x }.average().toFloat(), t.points.map { p -> p.y }.average().toFloat())); host.commitElements(listOf(t)) }
    }

    // ------------------------------------------------------------------ hazır şablonlar

    /** Şablonun ilk içerik sayfası arka plandan öne doğru yeniden kurulur. */
    private fun template(id: String) {
        val entry = CanvasTemplates.find(id)!!
        val kind = entry.canvasKind!!
        val name = CanvasTemplates.name(entry)
        waitFor { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val repo = GlobalContext.get().get<CanvasRepository>()
        runBlocking { repo.createFromTemplate(name, kind, false, CanvasTemplates.prepare(id, name)!!) }
        enter(name)
        Thread.sleep(1500); advanceMain(500)
        val all = live().strokes
        // Sıra: kâğıt ve paneller, resimler, tonlar ve çizgiler, balonlar ve yazılar; her küme kendi içinde yukarıdan aşağı
        fun rank(s: Stroke) = when (s.brushType) {
            BrushType.IMAGE -> 1; BrushType.TEXT -> if (s.text?.box?.balloon != null) 4 else 3; BrushType.FORMULA, BrushType.DIAGRAM -> 3
            BrushType.SHAPE -> if (s.shape?.panel != null || (s.shape?.kind ?: "").contains("RECT", true)) 0 else 2
            else -> 2
        }
        val groups = all.groupBy(::rank).toSortedMap()
        val keys = listOf("panels", "images", "drawings", "texts", "balloons")
        play(kind, groups.map { (k, list) ->
            Step(keys[k], if (kind == CanvasKind.COMIC) EditMode.ADD else null) {
                val sorted = list.sortedWith(compareBy({ s -> (s.points.minOf { it.y } / (h * .12f)).toInt() }, { s -> s.points.minOf { it.x } }))
                val each = (9_000L / sorted.size.coerceAtLeast(1)).coerceIn(150L, 900L)
                for (s in sorted) {
                    val at = Offset(s.points.map { it.x }.average().toFloat(), s.points.map { it.y }.average().toFloat())
                    live(TutorialLive(pointer = at, pressed = true))
                    // Çizim sırası (üst üste gelme) şablondaki gibi kalır
                    host.mutate { cur -> val ids = cur.mapTo(HashSet()) { it.id } + s.id; all.filter { it.id in ids } }
                    pause(each)
                }
                live(TutorialLive())
            }
        })
    }

    // ------------------------------------------------------------------ oynatma

    private fun enter(name: String) {
        waitFor { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
    }

    private fun open(kind: CanvasKind, w: Int, h: Int) {
        val name = texts.getValue("canvas.${System.getenv("DG_SCENE")}")
        waitFor { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().isNotEmpty() }
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, w, h, "#FFFFFF", aiEnabled = false, kind = kind) }
        enter(name)
    }

    private fun play(kind: CanvasKind, steps: List<Step>) {
        compose.runOnIdle { TutorialCapture.cardHidden = true }
        val group = TutorialGroup(
            "showcase", kind, R.string.tut_finish, R.string.tut_finish, Icons.Filled.Brush, false,
            steps.map { s -> TutorialStep(s.mode?.let(TutorialAnchor::mode) ?: TutorialAnchor.CANVAS, R.string.tut_finish, R.string.tut_finish, mode = s.mode, demo = { runCatching { s.demo(this) }.onFailure { e -> if (e is kotlinx.coroutines.CancellationException) throw e else failure = e } }) },
        )
        compose.runOnIdle { vm().tutorial.start(group) }
        repeat(10) { advanceMain(60) }
        val marks = ArrayList<String>()
        for ((i, s) in steps.withIndex()) {
            runUntil(60_000) { vm().tutorial.ui.value?.index == i }
            marks += "${s.key}\t$frame"
            val deadline = System.currentTimeMillis() + 900_000
            while (vm().tutorial.ui.value?.running == true && System.currentTimeMillis() < deadline) tick()
            failure?.let { e -> throw AssertionError("${s.key}: $e", e) }
            repeat(if (i == steps.lastIndex) 50 else 6) { Thread.sleep(20); tick() }
            packages?.let { dir -> if (i == steps.lastIndex) savePackage(dir) else compose.runOnIdle { vm().tutorial.next() }; continue }
            File(out, "step-${i + 1}.jpg").writeBytes(File(out, "f%05d.jpg".format(frame - 1)).readBytes())
            if (i < steps.lastIndex) compose.runOnIdle { vm().tutorial.next() }
        }
        File(out, "marks.tsv").writeText(marks.joinToString("\n"))
        compose.runOnIdle { TutorialCapture.cardHidden = false }
    }

    private fun savePackage(dir: File) {
        val snap = live()
        val k = GlobalContext.get()
        val repo = k.get<CanvasRepository>()
        val pkg = runBlocking {
            val c = repo.createCanvas(snap.name, snap.width, snap.height, "#FFFFFF", aiEnabled = false, kind = snap.kind)
            repo.saveDocument(c.localId, snap.pages, snap.width, snap.height, true, snap.backgroundColorHex, snap.currentPage, snap.layers)
            repo.saveBackgroundSpec(c.localId, snap.background, snap.pageBackgrounds)
            k.get<com.karapp.drawguidance.data.share.SharePackages>().canvasPackage(c.localId, com.karapp.drawguidance.data.share.ShareWire.TYPE_CANVAS, "p", "")!!
        }
        dir.mkdirs()
        File(dir, "${System.getenv("DG_SCENE")}.dgpack").writeBytes(pkg.encode(com.karapp.drawguidance.data.share.ShareWire.PACKAGE))
    }

    // ------------------------------------------------------------------ 3B çizim

    /** Örnek 3B çizim: cisimler ve çizgiler sırayla belirirken kamera çevresinde döner. */
    private fun sketch3d() {
        waitFor { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val k = GlobalContext.get()
        val vm = com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread {
            compose.activity.setContent {
                com.karapp.drawguidance.ui.theme.DrawGuidanceTheme(darkTheme = false) { com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) }
            }
        }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        compose.runOnIdle { vm.openExample() }; advanceMain(400)
        val full = vm.model.value!!
        @Suppress("UNCHECKED_CAST")
        val model = vm.javaClass.getDeclaredField("_model").apply { isAccessible = true }.get(vm) as MutableStateFlow<Model3D?>
        val yaw = full.camera.yaw; val marks = ArrayList<String>()
        // Görünüm modunda çizim düzlemi sahnenin önünde durmaz
        compose.runOnIdle { vm.setMode(com.karapp.drawguidance.ui.screens.sketch3d.SketchMode.VIEW) }
        fun show(parts: Int, strokes: Int, t: Float, zoom: Float = 1f) = compose.runOnIdle {
            model.value = full.copy(
                name = texts.getValue("canvas.sketch3d"), parts = full.parts.take(parts), strokes = full.strokes.take(strokes),
                camera = full.camera.copy(yaw = yaw + 360f * t, zoom = full.camera.zoom * 1.45f * zoom),
            )
        }
        fun mark(n: Int) = File(out, "step-$n.jpg").writeBytes(File(out, "f%05d.jpg".format(frame - 1)).readBytes())
        var t = 0f
        val np = full.parts.size; val ns = full.strokes.size
        if (np > 0) {
            marks += "solids\t0"
            for (f in 1..120) { t += .0015f; show(np * f / 120, 0, t); tick3d() }
            mark(1)
        }
        marks += "lines\t$frame"
        for (f in 1..360) { t += .0021f; show(np, ns * f / 360, t, 1f + .2f * sin(PI.toFloat() * f / 360)); tick3d() }
        mark(marks.size)
        marks += "orbit\t$frame"
        val from = t; val end = kotlin.math.ceil(t.toDouble()).toFloat() + 1f
        for (f in 1..220) { val e = f / 220f; val s = e * e * (3 - 2 * e); show(np, ns, from + (end - from) * s, 1f + .3f * sin(PI.toFloat() * e)); tick3d() }
        repeat(15) { tick() }
        mark(marks.size)
        File(out, "marks.tsv").writeText(marks.joinToString("\n"))
    }

    private var last = 0L

    /** 3B görüntü arka planda çizilir ve yeni kare gelince eskisi bırakılır: kare, görüntü yenilenince çekilir. */
    private fun tick3d() {
        advanceMain(FRAME)
        val until = System.currentTimeMillis() + 4_000
        while (true) {
            Thread.sleep(25); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); compose.waitForIdle()
            val b = grab()
            val px = IntArray(b.width / 8 * (b.height / 2 / 8)); var i = 0; var h = 17L
            for (y in 0 until b.height / 2 / 8) for (x in 0 until b.width / 8) { px[i] = b.getPixel(x * 8, b.height / 5 + y * 8); h = h * 31 + px[i++] }
            if (h != last || System.currentTimeMillis() > until) { last = h; shoot(b); return }
            b.recycle()
        }
    }

    private fun id() = UUID.randomUUID().toString()
    private fun JSONObject.text(k: String): String? = if (isNull(k)) null else optString(k).ifEmpty { null }
    private fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
    private fun JSONArray.strings() = (0 until length()).map(::getString)
    private fun JSONArray.points() = (0 until length() step 2).map { Offset(getDouble(it).toFloat(), getDouble(it + 1).toFloat()) }

    private companion object { const val FRAME = 50L }
}
