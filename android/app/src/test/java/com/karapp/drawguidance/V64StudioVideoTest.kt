package com.karapp.drawguidance

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.repository.CanvasRepository
import com.karapp.drawguidance.ui.screens.canvasedit.editor.ViewportState
import kotlinx.coroutines.runBlocking
import com.karapp.drawguidance.content.model3d.V3
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.IdentityHashMap
import kotlin.math.hypot

/**
 * v64 web sitesindeki örnek videoların çekimi: çizim, uygulamanın kendi düğmelerine dokunup tuvalde parmak sürükleyerek
 * yapılır (çizgi eklenmez, araç gösterilir gibi yapılmaz). Komutlar `tools/web-docs/studio` betiklerinden gelir.
 * `DG_STUDIO=<klasör>`: klasördeki `in.json` komut listesi çalışır, sonuç `out.txt` dosyasına yazılır; `quit` ile biter.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = DocsApp::class, qualifiers = "tr-w960dp-h820dp-land-xhdpi")
class V64StudioVideoTest : V32EditorBase() {
    private val dir: File get() = File(System.getenv("DG_STUDIO")!!)
    private var frames: File? = null
    private var frame = 0
    private var skip = 1
    private var tickNo = 0
    private var finger: Offset? = null
    private var pressed = false
    private val marks = ArrayList<String>()
    private val log = StringBuilder()
    private var view: ViewportState? = null
    private var sk: com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel? = null

    @Test
    fun studio() {
        assumeTrue(System.getenv("DG_STUDIO") != null)
        val input = File(dir, "in.json")
        val started = System.currentTimeMillis()
        while (System.currentTimeMillis() - started < 6 * 3_600_000L) {
            if (!input.exists()) { Thread.sleep(60); continue }
            Thread.sleep(20)
            val ops = JSONArray(input.readText()); input.delete()
            log.setLength(0)
            var quit = false
            for (i in 0 until ops.length()) {
                val o = ops.getJSONObject(i)
                if (o.getString("op") == "quit") { quit = true; break }
                val e = runCatching { run(o) }.exceptionOrNull() ?: continue
                log.append("HATA #$i $o\n${e.toString().take(700)}\n"); runCatching { save(File(dir, "hata.jpg")) }; break
            }
            File(dir, "out.tmp").writeText(log.toString() + "tamam kare=$frame\n"); File(dir, "out.tmp").renameTo(File(dir, "out.txt"))
            if (quit) return
        }
    }

    private fun run(o: JSONObject) {
        when (val op = o.getString("op")) {
            "open" -> open(o)
            "open3d" -> open3d()
            "drag3" -> drag3(o)
            "tap3" -> { val p = px3(v3(o.getJSONArray("p"))); glide(p); down(p); ticks(o.optInt("hold", 1)); up(); ticks(o.optInt("after", 4)) }
            "draw3" -> { val a = o.getJSONArray("p"); draw((0 until a.length() step 3).map { px3(V3(a.getDouble(it).toFloat(), a.getDouble(it + 1).toFloat(), a.getDouble(it + 2).toFloat())) }, o.optDouble("s", .6), true) }
            "log3" -> { val v = sk!!; log.append("seçim=${v.selectionCenter()} ${v.selectionCenter()?.let(::px3)}\n"); v.model.value?.parts?.forEach { log.append("  ${it.name} ${it.position} ${it.scale} ${px3(it.position)}\n") } }
            "rec" -> { frames = o.optString("dir").takeIf { it.isNotEmpty() }?.let { File(it).apply { deleteRecursively(); mkdirs() } }; frame = 0; tickNo = 0; marks.clear() }
            "speed" -> skip = o.getInt("n")
            "mark" -> { if (frame > 0) stepShot(); marks += "${o.getString("key")}\t$frame" }
            "done" -> { stepShot(); File(frames!!, "marks.tsv").writeText(marks.joinToString("\n")) }
            "note" -> frames?.let { File(it, "notes.tsv").appendText("$frame\t${o.getString("text")}\n") }
            "tap" -> tap(o)
            "draw" -> draw(points(o.getJSONArray("p")), o.optDouble("s", 1.0), o.optBoolean("screen"))
            "at" -> { val p = screen(Offset(o.getDouble("x").toFloat(), o.getDouble("y").toFloat())); glide(p); down(p); ticks(o.optInt("hold", 1)); up(); ticks(o.optInt("after", 3)) }
            "slide" -> slide(o)
            "type" -> { node(o).performTextReplacement(o.getString("value")); ticks(4) }
            "zoom" -> zoom(o)
            "hold" -> ticks((o.getDouble("s") * 20).toInt().coerceAtLeast(1))
            "back" -> { compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }; ticks(6) }
            "xy" -> { // pencerede bir yere dokunma (en üstteki pencere)
                val p = Offset(o.getDouble("x").toFloat(), o.getDouble("y").toFloat()); glide(p); pressed = true; ticks(2)
                val roots = compose.onAllNodes(isRoot()); val n = roots.fetchSemanticsNodes(); val i = n.lastIndex; val b = n[i].boundsInWindow
                roots[i].performTouchInput { down(p - Offset(b.left, b.top)); up() }; pressed = false; ticks(o.optInt("after", 5))
            }
            "swipe" -> { val p = points(o.getJSONArray("p")); draw(p, o.optDouble("s", .5), true) }
            "shot" -> save(File(dir, o.optString("file", "shot.jpg")), o.optBoolean("pointer", true))
            "tree" -> tree(o.optString("in"), o.optBoolean("all"))
            "state" -> { val c = vm().canvas.value!!; log.append("mod=${vm().mode.value} çizim=${c.strokes.size} katman=${c.layers.map { it.name }} seçim=${vm().selectedIds.value.size} ölçek=${viewport().scale}\n"); c.strokes.takeLast(o.optInt("n", 3)).forEach { log.append("  ${it.brushType} ${it.shape?.kind} renk=${it.colorHex} boy=${it.sizePx} op=${it.opacity} dolgu=${it.shape?.style?.fillColorHex} grad=${it.shape?.style?.fillGradient?.colors} nokta=${it.points.size}\n") } }
            else -> error("bilinmeyen komut $op")
        }
    }

    // ------------------------------------------------------------------ açılış

    private fun open(o: JSONObject) {
        waitFor { compose.onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val name = o.getString("name")
        runBlocking { GlobalContext.get().get<CanvasRepository>().createCanvas(name, o.getInt("w"), o.getInt("h"), "#FFFFFF", aiEnabled = false, kind = CanvasKind.valueOf(o.getString("kind"))) }
        waitFor { compose.onAllNodes(hasText(name)).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText(name))[0].performClick()
        waitFor { exists("drawing_canvas") && vm().canvas.value?.name == name }
        Thread.sleep(800); repeat(20) { advanceMain(60) }
        view = null
    }

    private fun open3d() {
        waitFor { compose.onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty() }
        val k = GlobalContext.get()
        val vm = com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        sk = vm
        compose.runOnUiThread {
            compose.activity.setContent {
                com.karapp.drawguidance.ui.theme.DrawGuidanceTheme(darkTheme = false) { com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) }
            }
        }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        repeat(20) { advanceMain(60) }
    }

    private fun v3(a: JSONArray) = V3(a.getDouble(0).toFloat(), a.getDouble(1).toFloat(), a.getDouble(2).toFloat())
    /** Sahnedeki noktanın ekrandaki yeri. */
    private fun px3(p: V3) = sk!!.currentView()!!.project(p).let { Offset(it[0], it[1]) }

    /** Seçili cismi sürükler: taşı ([d] sahne birimi), ölçekle ([k] kat), döndür ([deg]); [g] tutulan noktanın merkeze uzaklığı. */
    private fun drag3(o: JSONObject) {
        val c = sk!!.selectionCenter()!!; val g = o.optJSONArray("g")?.let(::v3) ?: V3(0f, 0f, 0f)
        val by = when (o.getString("do")) {
            "move" -> px3(c + v3(o.getJSONArray("d"))) - px3(c)
            "scale" -> (260 * kotlin.math.ln(o.getDouble("k")) / 2).toFloat().let { Offset(it, -it) }
            else -> Offset(o.getDouble("deg").toFloat() * 2, 0f)
        }
        // Sürüklemenin başlama payı sayılmaz: yol o kadar uzatılır
        val slop = android.view.ViewConfiguration.get(compose.activity).scaledTouchSlop.toFloat(); val s = o.optDouble("s", .8); val n = (s * 20).toInt()
        var k = 1f; repeat(30) { val m = (slop / (by.getDistance() * k / n) + 1e-4f).toInt(); if (m < n) k = n / (n - m).toFloat() }
        val from = px3(c + g); draw(listOf(from, from + by * k), s, true); ticks(o.optInt("after", 6))
    }

    /** Ekrandaki tuvalin görünümü (ölçek, kaydırma): çizim alanının düğümünden bulunur, uygulama kodu değişmez. */
    private fun viewport(): ViewportState = view ?: run {
        val seen = IdentityHashMap<Any, Boolean>(); val queue = ArrayDeque<Any>()
        compose.onNode(hasTestTag("drawing_canvas"), useUnmergedTree = true).fetchSemanticsNode().layoutInfo.getModifierInfo().forEach { queue += it.modifier }
        while (queue.isNotEmpty() && seen.size < 200_000) {
            val x = queue.removeFirst()
            if (x is ViewportState) { view = x; return@run x }
            if (seen.put(x, true) != null) continue
            if (x is Array<*>) { x.filterNotNull().forEach { queue += it }; continue }
            val n = x.javaClass.name
            if (!n.startsWith("com.karapp") && !n.startsWith("androidx.compose") && !n.startsWith("kotlin")) continue
            var c: Class<*>? = x.javaClass
            while (c != null && c != Any::class.java) {
                for (f in c.declaredFields) if (!java.lang.reflect.Modifier.isStatic(f.modifiers) && !f.type.isPrimitive) runCatching { f.isAccessible = true; f.get(x) }.getOrNull()?.let { queue += it }
                c = c.superclass
            }
        }
        error("görünüm bulunamadı")
    }

    private val canvasTag: String get() = if (exists("drawing_canvas")) "drawing_canvas" else "sketch3d_viewport"
    private fun canvasNode() = compose.onNode(hasTestTag(canvasTag), useUnmergedTree = true)
    private fun origin() = canvasNode().fetchSemanticsNode().positionInRoot

    /** Tuval koordinatı → pencere koordinatı. */
    private fun screen(p: Offset) = viewport().toScreen(p) + origin()

    // ------------------------------------------------------------------ dokunuş

    private fun node(o: JSONObject): SemanticsNodeInteraction {
        var m: SemanticsMatcher? = null
        fun and(x: SemanticsMatcher) { m = m?.let { it and x } ?: x }
        o.optString("tag").takeIf { it.isNotEmpty() }?.let { and(hasTestTag(it)) }
        o.optString("cd").takeIf { it.isNotEmpty() }?.let { and(hasContentDescription(it)) }
        o.optString("text").takeIf { it.isNotEmpty() }?.let { and(hasText(it)) }
        if (o.optBoolean("slider")) and(SemanticsMatcher("kaydırıcı") { it.config.getOrNull(SemanticsActions.SetProgress) != null })
        o.optString("in").takeIf { it.isNotEmpty() }?.let { and(androidx.compose.ui.test.hasAnyAncestor(hasTestTag(it))) }
        if (o.optBoolean("click", !o.has("tag") && !o.optBoolean("slider"))) and(hasClickAction())
        val all = compose.onAllNodes(m!!, useUnmergedTree = o.optBoolean("raw"))
        val until = System.currentTimeMillis() + 4_000
        while (all.fetchSemanticsNodes(atLeastOneRootRequired = false).size <= o.optInt("n")) { check(System.currentTimeMillis() < until) { "düğüm yok: $o" }; advanceMain(50); Thread.sleep(20) }
        return all[o.optInt("n")]
    }

    private fun tap(o: JSONObject) {
        val n = node(o)
        runCatching { n.performScrollTo() }; ticks(2)
        val s = n.fetchSemanticsNode(); val b = s.boundsInWindow
        glide(Offset(b.left + b.width * o.optDouble("fx", .5).toFloat(), b.top + b.height * o.optDouble("fy", .5).toFloat()))
        pressed = true; ticks(2)
        n.performTouchInput { down(Offset(width * o.optDouble("fx", .5).toFloat(), height * o.optDouble("fy", .5).toFloat())) }
        if (o.optBoolean("long")) { compose.mainClock.advanceTimeBy(700); ticks(6) }
        n.performTouchInput { up() }
        pressed = false; ticks(o.optInt("after", 4))
    }

    /** Kaydırıcı ya da alan içinde oransal sürükleme (0..1). */
    private fun slide(o: JSONObject) {
        val n = node(o); runCatching { n.performScrollTo() }; ticks(1)
        val b = n.fetchSemanticsNode().boundsInWindow
        val a = Offset(o.optDouble("x0", .5).toFloat(), o.optDouble("y0", .5).toFloat()); val z = Offset(o.optDouble("x1", .5).toFloat(), o.optDouble("y1", .5).toFloat())
        fun win(p: Offset) = Offset(b.left + b.width * p.x, b.top + b.height * p.y)
        glide(win(a)); pressed = true
        n.performTouchInput { down(Offset(width * a.x, height * a.y)) }
        val k = 10
        for (i in 1..k) { val p = a + (z - a) * (i / k.toFloat()); n.performTouchInput { moveTo(Offset(width * p.x, height * p.y)) }; finger = win(p); ticks(1) }
        n.performTouchInput { up() }; pressed = false; ticks(o.optInt("after", 3))
    }

    private fun down(p: Offset) { val q = p - origin(); canvasNode().performTouchInput { down(q) }; finger = p; pressed = true }
    private fun move(p: Offset) { val q = p - origin(); canvasNode().performTouchInput { moveTo(q) }; finger = p }
    private fun up() { canvasNode().performTouchInput { up() }; pressed = false }

    /** Parmak [p] boyunca sürüklenir: her karede yolun bir parçası; ara noktalar da gönderilir. */
    private fun draw(p: List<Offset>, seconds: Double, inWindow: Boolean) {
        val w = if (inWindow) p else p.map(::screen)
        glide(w.first())
        down(w.first())
        val len = w.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }
        val total = len.sum().coerceAtLeast(1f)
        val n = (seconds * 20).toInt().coerceAtLeast(2)
        var seg = 0; var before = 0f; var sent = 0f
        for (f in 1..n) {
            val goal = total * f / n
            // köşeler kaybolmasın: aradaki bütün yol noktaları gönderilir
            while (seg < len.size && before + len[seg] <= goal) { before += len[seg]; seg++; move(w[seg]); sent = before }
            if (seg < len.size && goal > sent) { move(w[seg] + (w[seg + 1] - w[seg]) * ((goal - before) / len[seg])); sent = goal }
            ticks(1)
        }
        up(); ticks(1)
    }

    /** İki parmakla yakınlaştırma: [k] kat, tuvaldeki (x, y) çevresinde. */
    private fun zoom(o: JSONObject) {
        val v = viewport()
        val c = v.toScreen(Offset(o.getDouble("x").toFloat(), o.getDouble("y").toFloat())); val k = o.getDouble("k").toFloat()
        val to = Offset(o.optDouble("tx", v.viewSize.width / 2.0).toFloat(), o.optDouble("ty", v.viewSize.height / 2.0).toFloat())
        val r0 = if (k > 1) 60f else 60f / k; val r1 = r0 * k
        val d = Offset(.8f, .6f)
        canvasNode().performTouchInput { down(0, c - d * r0); down(1, c + d * r0) }
        for (i in 1..14) { val t = i / 14f; val r = r0 + (r1 - r0) * t; val m = c + (to - c) * t; canvasNode().performTouchInput { updatePointerTo(0, m - d * r); updatePointerTo(1, m + d * r); move() }; finger = null; ticks(1) }
        canvasNode().performTouchInput { up(0); up(1) }; ticks(6)
    }

    /** Parmak göstergesi [to] noktasına kayar. */
    private fun glide(to: Offset) {
        val from = finger ?: to
        val d = hypot(to.x - from.x, to.y - from.y)
        val n = (d / 110f).toInt().coerceIn(1, 7)
        for (i in 1..n) { val t = i / n.toFloat(); val e = t * t * (3 - 2 * t); finger = from + (to - from) * e; ticks(1) }
    }

    // ------------------------------------------------------------------ kareler

    private fun ticks(n: Int) = repeat(n) {
        advanceMain(FRAME)
        if (frames != null && tickNo++ % skip == 0) save(File(frames!!, "f%05d.jpg".format(frame++)))
    }

    private fun stepShot() { frames?.let { save(File(it, "step-${marks.size}.jpg"), false) } }

    private fun save(f: File, pointer: Boolean = true) {
        val root = compose.activity.window.decorView
        val k = SCALE
        val b = Bitmap.createBitmap((root.width * k).toInt() / 2 * 2, (root.height * k).toInt() / 2 * 2, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b); c.scale(k, k)
        compose.runOnUiThread { root.draw(c); windows().filter { it !== root }.forEach { w -> val at = IntArray(2).also(w::getLocationOnScreen); c.save(); c.translate(at[0].toFloat(), at[1].toFloat()); w.draw(c); c.restore() } }
        val p = finger
        if (pointer && p != null) {
            val r = if (pressed) 19f else 24f
            c.drawCircle(p.x, p.y + 1.5f, r + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 })
            c.drawCircle(p.x, p.y, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (pressed) 0xF05A5BD8.toInt() else 0xCCFFFFFF.toInt() })
            c.drawCircle(p.x, p.y, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = if (pressed) 0xFFFFFFFF.toInt() else 0xFF5A5BD8.toInt() })
        }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        b.recycle()
    }

    /** Ana pencere ve üstündekiler (alt pencere, menü, iletişim kutusu). */
    private fun windows(): List<android.view.View> {
        val g = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
        val f = g.javaClass.getDeclaredField("mViews").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        return (f.get(g) as List<android.view.View>).filter { it.isShown && it.width > 0 }
    }

    // ------------------------------------------------------------------ inceleme

    private fun tree(inside: String, all: Boolean) {
        val roots = compose.onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false)
        fun label(n: SemanticsNode) = listOfNotNull(
            n.config.getOrNull(SemanticsProperties.TestTag)?.let { "#$it" }, n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("/")?.take(40)?.let { "cd:$it" },
            n.config.getOrNull(SemanticsProperties.Text)?.joinToString("/")?.take(40)?.let { "\"$it\"" }, if (n.config.getOrNull(SemanticsActions.OnClick) != null) "*" else null, if (n.config.getOrNull(SemanticsActions.SetProgress) != null) "~" else null,
        )
        fun walk(n: SemanticsNode, on: Boolean) {
            val t = n.config.getOrNull(SemanticsProperties.TestTag); val now = on || t == inside
            val l = label(n)
            if (now && l.isNotEmpty() && (all || "*" in l || "~" in l || t != null)) { val b = n.boundsInWindow; log.append("${l.joinToString(" ")} [${b.left.toInt()},${b.top.toInt()} ${b.width.toInt()}x${b.height.toInt()}]\n") }
            n.children.forEach { walk(it, now) }
        }
        roots.forEachIndexed { i, r -> log.append("— kök $i\n"); walk(r, inside.isEmpty()) }
    }

    private fun points(a: JSONArray) = (0 until a.length() step 2).map { Offset(a.getDouble(it).toFloat(), a.getDouble(it + 1).toFloat()) }

    private companion object { const val FRAME = 50L; const val SCALE = .625f }
}
