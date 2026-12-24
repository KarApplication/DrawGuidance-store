package com.karapp.drawguidance.ui.screens.canvasedit.tutorial

import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.comic.ComicLinesKind
import com.karapp.drawguidance.content.comic.ComicTones
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.DiagramKind
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.data.model.LayerBlend
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TextFont
import com.karapp.drawguidance.data.model.ToneFill
import com.karapp.drawguidance.data.model.V56Selection
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import com.karapp.drawguidance.ui.screens.canvasedit.components.ToolDescriptions
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Araç araç eğitim adımları: adımın adı ve açıklaması düğmenin kendi adı ve açıklamasıdır ([ToolDescriptions]); vurgu
 * düğmeyi adından bulur ([TutorialAnchor.tool]). Web sitesindeki belgeler de aynı gruplardan ve metinlerden üretilir
 * (`tools/web-docs`). Gösterimler her adımda kendi küçük sahnesini kurar. iOS karşılığı `TutorialTools.swift`.
 */
internal object TutorialTools {
    private const val INK = "#2B2F4A"
    private const val SUN = "#FFB74D"
    private const val PINE = "#2E7D5B"
    private const val SKY = "#4FC3F7"
    private const val ROSE = "#E05C7E"

    fun step(@StringRes name: Int, mode: EditMode? = null, kind: Kind = Kind.DRAWING): TutorialStep = TutorialStep(
        anchorOf(name, kind), name, ToolDescriptions.helpOf(name) ?: error("açıklaması yok"), mode = mode,
    ) {
        fresh()
        val anchor = anchorOf(name, kind)
        if (name in SELECTION_TOOLS) { scene(kind); pause(250); tapAnchor(anchor); selection(name) }
        else if (name in EDIT_TOOLS) { scene(kind); val s = pick(); pause(250); tapAnchor(anchor); edit(name, s) }
        else { tapAnchor(anchor); create(name, kind) }
        pause(350)
    }

    /** Not almanın tek menüsündeki düğmeler kimlikleriyle bulunur; ötekiler ekrandaki adlarıyla. */
    private fun anchorOf(@StringRes name: Int, kind: Kind): String = when {
        name == R.string.undo -> TutorialAnchor.UNDO
        kind == Kind.NOTES -> TutorialAnchor.simple(NOTE_IDS.getValue(name))
        else -> TutorialAnchor.tool(name)
    }

    private val NOTE_IDS = mapOf(
        R.string.brush_select to "brush", R.string.v63_color to "color", R.string.brush_eraser to "eraser", R.string.v53_quick_text to "textbox",
        R.string.add_text to "text", R.string.add_formula to "formula", R.string.v52_graph_short to "graph", R.string.v52_table_short to "table",
        R.string.add_diagram to "diagram", R.string.add_shape to "shape", R.string.add_background to "background", R.string.add_image to "image",
        R.string.add_model3d to "model3d", R.string.v44_select_rect_simple to "rect_select", R.string.mode_paint to "paint",
    )

    /** Sahnenin türü: çizim ve çizgi romanda manzara, notta sade şekiller. */
    enum class Kind { DRAWING, NOTES }

    // ------------------------------------------------------------------ sahne

    private suspend fun TutorialDemo.fresh() {
        host.select(emptySet())
        host.setPaperGradient(null)
        if (host.canvas()?.strokes?.isNotEmpty() == true) host.mutate { emptyList() }
    }

    private fun Stroke?.list() = listOfNotNull(this)

    private fun TutorialDemo.shape(kind: String, l: Float, t: Float, r: Float, b: Float, line: String, fill: String?, vararg colors: String): Stroke? =
        TutorialArt.shape(kind, p(l, t), p(r, b), shapeStyle(line, u * 0.004f, fill = fill, gradient = if (colors.isEmpty()) null else GradientSpec(colors.toList(), 90f)))

    private suspend fun TutorialDemo.scene(kind: Kind) {
        val items = if (kind == Kind.NOTES) listOf(
            shape("CIRCLE", .16f, .2f, .42f, .4f, "#1E3A8A", "#DBEAFE"),
            shape("TRIANGLE", .54f, .2f, .84f, .4f, "#B45309", "#FEF3C7"),
            shape("ROUNDED_RECT", .3f, .5f, .7f, .66f, "#047857", "#D1FAE5"),
        ) else listOf(
            shape("ELLIPSE", -.2f, .66f, .9f, 1.2f, "#3C7A4E", "#7CC98A", "#A7E0AE", "#3E8E5A"),
            shape("CIRCLE", .56f, .14f, .84f, .36f, SUN, SUN, "#FFF3B0", "#FF9F43"),
            shape("CLOUD", .1f, .14f, .42f, .28f, "#90A4AE", "#FFFFFF"),
            shape("PINE", .14f, .46f, .34f, .82f, "#16382A", PINE),
            shape("PINE", .4f, .52f, .56f, .82f, "#16382A", PINE),
        )
        place(null, items.filterNotNull())
    }

    private fun TutorialDemo.pick(): Stroke? = host.canvas()?.strokes?.let { l -> l.firstOrNull { it.shape?.kind == "CIRCLE" } ?: l.lastOrNull() }

    private fun box(s: Stroke) = Rect(s.points.minOf { it.x }, s.points.minOf { it.y }, s.points.maxOf { it.x }, s.points.maxOf { it.y })

    private fun box(l: List<Stroke>): Rect = l.map(::box).reduce { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }

    private fun corners(r: Rect) = listOf(r.topLeft, r.topRight, r.bottomRight, r.bottomLeft, r.topLeft)

    private fun ellipse(r: Rect, n: Int = 48) = (0..n).map { i -> val a = 2.0 * PI * i / n; Offset(r.center.x + r.width / 2f * cos(a).toFloat(), r.center.y + r.height / 2f * sin(a).toFloat()) }

    private fun ink(path: List<Offset>, brush: BrushType, color: String, size: Float, opacity: Float = 1f) =
        Stroke(UUID.randomUUID().toString(), path.map { StrokePoint(it.x, it.y) }, color, brush, size, opacity, 0)

    /** İnce mavi iz canlı gösterilir (seçim alanı, kement); tuvale girmez. */
    private suspend fun TutorialDemo.trace(path: List<Offset>, frames: Int = 24) {
        if (fast || path.size < 2) return
        for (f in 1..frames) {
            if (fast) break
            val n = (path.size * f / frames).coerceIn(2, path.size)
            live(TutorialLive(listOf(ink(path.subList(0, n), BrushType.FINELINER, "#1E88E5", u * 0.004f)), pointer = path[n - 1], pressed = true))
            pause(TutorialDemo.FRAME_MS)
        }
        live(TutorialLive())
    }

    private fun dense(path: List<Offset>, n: Int = 12): List<Offset> =
        path.zipWithNext().flatMap { (a, b) -> (0 until n).map { a + (b - a) * (it / n.toFloat()) } } + path.last()

    /** Seçili eleman(lar)ı kare kare değiştirir: [f] başlangıç hali ve 0..1 ilerlemeden yeni hali verir. */
    private suspend fun TutorialDemo.animate(ids: Set<String>, frames: Int = 14, f: (Stroke, Float) -> Stroke) {
        val base = host.canvas()?.strokes?.filter { it.id in ids }?.associateBy { it.id } ?: return
        if (base.isEmpty()) return
        val n = if (fast) 1 else frames
        for (k in 1..n) {
            val t = if (fast) 1f else k / n.toFloat()
            host.mutate { list -> list.map { s -> base[s.id]?.let { f(it, t) } ?: s } }
            pause(34)
        }
    }

    private fun moved(s: Stroke, m: (Offset) -> Offset) = s.copy(points = s.points.map { q -> m(Offset(q.x, q.y)).let { q.copy(x = it.x, y = it.y) } })

    private fun fresh(s: Stroke, d: Offset = Offset.Zero) = moved(s) { it + d }.copy(id = UUID.randomUUID().toString())

    private fun recolor(s: Stroke, fill: String?, gradient: GradientSpec? = null, line: String? = null): Stroke =
        s.copy(shape = s.shape?.let { it.copy(style = it.style.copy(fillColorHex = fill, fillGradient = gradient, strokeColorHex = line ?: it.style.strokeColorHex)) })

    // ------------------------------------------------------------------ seçim

    private val SELECTION_TOOLS = setOf(
        R.string.v43_select_rect, R.string.v44_select_rect_simple, R.string.v43_select_lasso, R.string.v64_kr_select_ellipse, R.string.v64_kr_select_polygon,
        R.string.v64_kr_select_magnetic, R.string.v64_kr_select_contiguous, R.string.v64_kr_select_similar, R.string.v56_magic_wand,
        R.string.v64_vt_poly_lasso, R.string.v64_vt_enclose_lasso, R.string.v43_eyedropper,
    )

    private suspend fun TutorialDemo.selection(@StringRes name: Int) {
        val all = host.canvas()?.strokes.orEmpty()
        val pines = all.filter { it.shape?.kind == "PINE" }.ifEmpty { all.take(2) }
        val one = pick() ?: return
        val pair = box(pines).inflate(u * 0.03f); val single = box(one).inflate(u * 0.03f)
        when (name) {
            R.string.v43_select_rect, R.string.v44_select_rect_simple -> { trace(dense(corners(pair))); host.select(pines.mapTo(HashSet()) { it.id }) }
            R.string.v64_kr_select_ellipse -> { trace(ellipse(single)); host.select(setOf(one.id)) }
            R.string.v64_kr_select_polygon, R.string.v64_vt_poly_lasso -> {
                val q = listOf(Offset(pair.center.x, pair.top - u * .03f), pair.topRight, pair.bottomRight, pair.bottomLeft, Offset(pair.left, pair.center.y), Offset(pair.center.x, pair.top - u * .03f))
                q.dropLast(1).forEach { tap(it) }
                trace(dense(q)); host.select(pines.mapTo(HashSet()) { it.id })
            }
            R.string.v64_kr_select_contiguous, R.string.v56_magic_wand -> { tap(box(one).center); host.select(setOf(one.id)) }
            R.string.v64_kr_select_similar -> { tap(box(pines.first()).center); host.select(pines.mapTo(HashSet()) { it.id }) }
            R.string.v43_eyedropper -> {
                tap(box(one).center)
                stroke(TutorialArt.smooth(listOf(p(.12f, .9f), p(.3f, .86f), p(.5f, .92f), p(.7f, .86f), p(.88f, .9f))), BrushType.MARKER, SUN, u * 0.03f)
            }
            else -> { trace(ellipse(single, 60)); host.select(setOf(one.id)) }
        }
        pause(500)
    }

    // ------------------------------------------------------------------ düzenleme

    private val EDIT_TOOLS = setOf(
        R.string.duplicate_selection, R.string.v56_clip_cut, R.string.v56_clip_copy, R.string.v56_clip_paste, R.string.hide_elements, R.string.delete_selection,
        R.string.mode_rotate, R.string.mode_scale, R.string.mode_crop, R.string.mode_move, R.string.v56_transform, R.string.v56_reflection, R.string.v56_liquify,
        R.string.v56_pattern, R.string.v56_color_adjust, R.string.v56_object_menu, R.string.v56_clone, R.string.v56_opacity_mask, R.string.v64_gradient_tool,
        R.string.v64_fx_open, R.string.edit_nodes, R.string.edit_lines, R.string.fill_color, R.string.tool_region_fill, R.string.mode_paint, R.string.mode_expand,
        R.string.v43_harmonize, R.string.v43_place,
    )

    private suspend fun TutorialDemo.edit(@StringRes name: Int, target: Stroke?) {
        val s = target ?: return
        val r = box(s); val c = r.center; val ids = setOf(s.id)
        if (name != R.string.mode_expand) { tap(c); host.select(ids); pause(300) }
        when (name) {
            R.string.duplicate_selection -> place(null, fresh(s, Offset(-w * .3f, h * .1f)).list())
            R.string.v56_clip_cut -> host.mutate { l -> l.filterNot { it.id == s.id } }
            R.string.v56_clip_copy, R.string.v56_clip_paste -> { val at = p(.3f, .4f); place(at, fresh(s, at - c).list()) }
            R.string.hide_elements -> { host.mutate { l -> l.map { if (it.id == s.id) it.copy(hidden = true) else it } }; pause(700); host.mutate { l -> l.map { if (it.id == s.id) it.copy(hidden = false) else it } } }
            R.string.delete_selection -> host.mutate { l -> l.filterNot { it.id == s.id } }
            R.string.mode_rotate -> {
                val pine = host.canvas()?.strokes?.firstOrNull { it.shape?.kind == "PINE" } ?: s
                val o = box(pine).center; host.select(setOf(pine.id))
                animate(setOf(pine.id)) { b, t -> val a = t * .6f; moved(b) { q -> val d = q - o; o + Offset(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a)) } }
            }
            R.string.mode_scale -> animate(ids) { b, t -> moved(b) { c + (it - c) * (1f + .45f * t) } }
            R.string.mode_crop -> animate(ids) { b, t ->
                val k = 1f - .5f * t
                b.copy(clip = listOf(r.topLeft, r.topRight, Offset(r.right, r.top + r.height * k), Offset(r.left, r.top + r.height * k)).map { StrokePoint(it.x, it.y) })
            }
            R.string.mode_move -> animate(ids) { b, t -> moved(b) { it + Offset(-w * .3f * t, h * .12f * t) } }
            R.string.v56_transform -> animate(ids) { b, t -> moved(b) { q -> val v = (q.y - r.top) / r.height; Offset(c.x + (q.x - c.x) * (1f + (v - .5f) * 1.1f * t), q.y) } }
            R.string.v56_reflection -> {
                val copy = moved(fresh(s)) { Offset(it.x, 2 * r.bottom + u * .02f - it.y) }.copy(opacity = .35f)
                place(null, copy.list())
            }
            R.string.v56_liquify -> animate(ids) { b, t -> moved(b) { q -> Offset(q.x + sin((q.y - r.top) / r.height * 2 * PI.toFloat()) * r.width * .14f * t, q.y) } }
            R.string.v56_pattern -> {
                val k = .3f; val cells = (0 until 12).map { i -> Offset(w * (.14f + (i % 4) * .24f), h * (.24f + (i / 4) * .24f)) }
                host.mutate { emptyList() }
                cells.forEach { at -> place(null, moved(fresh(s)) { at + (it - c) * k }.list()); pause(45) }
            }
            R.string.v56_color_adjust -> { val l = host.canvas()?.strokes.orEmpty(); host.select(l.mapTo(HashSet()) { it.id }); for (h in listOf("#B39DDB", "#F48FB1", "#80CBC4")) { host.mutate { list -> list.map { recolor(it, h, null) } }; pause(420) } }
            R.string.v56_object_menu -> {
                val pines = host.canvas()?.strokes?.filter { it.shape?.kind == "PINE" }.orEmpty(); host.select(pines.mapTo(HashSet()) { it.id })
                val top = pines.minOfOrNull { box(it).top } ?: return
                val base = pines.associate { it.id to box(it).top }
                animate(base.keys) { b, t -> moved(b) { it + Offset(0f, (top - base.getValue(b.id)) * t) } }
            }
            R.string.v56_clone -> {
                val a = fresh(s, Offset(-w * .28f, h * .14f)); val b = fresh(s, Offset(-w * .02f, h * .28f)); place(null, listOf(a, b)); pause(400)
                val g = GradientSpec(listOf("#F8BBD0", ROSE), 90f); val set = setOf(s.id, a.id, b.id)
                host.mutate { l -> l.map { if (it.id in set) recolor(it, ROSE, g) else it } }
            }
            R.string.v56_opacity_mask -> animate(ids) { b, t -> b.copy(opacity = 1f - .7f * t) }
            R.string.v64_gradient_tool -> {
                trace(dense(listOf(Offset(c.x, r.top), Offset(c.x, r.bottom)), 24))
                host.mutate { l -> l.map { if (it.id == s.id) recolor(it, SUN, GradientSpec(listOf("#FFF59D", "#FF7043", "#8E24AA"), 90f)) else it } }
            }
            R.string.v64_fx_open -> {
                val glow = (3 downTo 1).map { k -> moved(fresh(s)) { c + (it - c) * (1f + k * .14f) }.copy(opacity = .16f) }
                host.mutate { l -> val i = l.indexOfFirst { it.id == s.id }.coerceAtLeast(0); l.take(i) + glow + l.drop(i) }
            }
            R.string.edit_nodes -> { val tip = Offset(c.x, r.top); trace(dense(listOf(tip, tip - Offset(0f, r.height * .4f)), 14)); animate(ids) { b, t -> moved(b) { q -> val d = (q - tip).getDistance() / r.height; q - Offset(0f, r.height * .45f * t * (1f - d * 2.2f).coerceAtLeast(0f)) } } }
            R.string.edit_lines -> animate(ids) { b, t -> moved(b) { q -> if (q.x > c.x) Offset(c.x + (q.x - c.x) * (1f - .55f * t), q.y) else q } }
            R.string.fill_color, R.string.tool_region_fill, R.string.mode_paint -> for ((i, h) in listOf(ROSE, "#7E57C2", SKY).withIndex()) {
                val t = host.canvas()?.strokes?.getOrNull(i + 1) ?: host.canvas()?.strokes?.getOrNull(i) ?: break
                tap(box(t).center); host.mutate { l -> l.map { if (it.id == t.id) recolor(it, h) else it } }; pause(250)
            }
            R.string.mode_expand -> { host.select(emptySet()); trace(dense(corners(Rect(w * .06f, h * .05f, w * .94f, h * .95f)), 10)); animate(host.canvas()?.strokes.orEmpty().mapTo(HashSet()) { it.id }) { b, t -> val o = p(.5f, .5f); moved(b) { o + (it - o) * (1f - .22f * t) } } }
            R.string.v43_harmonize, R.string.v43_place -> {
                val shade = V56Selection.lassoFill(UUID.randomUUID().toString(), ellipse(Rect(r.left, r.bottom - r.height * .08f, r.right + r.width * .2f, r.bottom + r.height * .12f)).map { StrokePoint(it.x, it.y) }, INK, .25f, 0)
                host.mutate { l -> val i = l.indexOfFirst { it.id == s.id }.coerceAtLeast(0); l.take(i) + shade + l.drop(i) }
            }
        }
        pause(400)
        host.select(emptySet())
    }

    // ------------------------------------------------------------------ çizme ve ekleme

    private suspend fun TutorialDemo.create(@StringRes name: Int, kind: Kind) {
        val pen = u * 0.007f
        when (name) {
            R.string.undo, R.string.redo -> {
                stroke(wave(.3f), BrushType.INK_PEN, INK, pen); stroke(wave(.45f), BrushType.INK_PEN, ROSE, pen)
                tapAnchor(TutorialAnchor.UNDO); host.undo(); pause(600); tapAnchor(TutorialAnchor.REDO); host.redo()
            }
            R.string.brush_select -> {
                val set = if (kind == Kind.NOTES) listOf(BrushType.NOTE_BALLPOINT, BrushType.NOTE_FOUNTAIN, BrushType.NOTE_PENCIL, BrushType.NOTE_HIGHLIGHTER)
                else listOf(BrushType.PENCIL, BrushType.INK_PEN, BrushType.MARKER, BrushType.PASTEL, BrushType.SOFT_ROUND)
                val colors = listOf(INK, "#1E3A8A", ROSE, "#FB8C00", SKY)
                set.forEachIndexed { i, b -> stroke(wave(.2f + i * .14f), b, colors[i], u * (if (i < 2) .008f else .028f), opacity = if (b == BrushType.NOTE_HIGHLIGHTER) .5f else 1f, speed = 1.5f) }
            }
            R.string.v64_brush_color, R.string.v63_color -> listOf("#E53935", "#FB8C00", "#FDD835", "#43A047", "#1E88E5", "#5E35B1").forEachIndexed { i, col ->
                val rr = u * (.42f - i * .045f); val o = p(.5f, .68f)
                stroke((0..40).map { k -> val a = PI + PI * k / 40; o + Offset((rr * cos(a)).toFloat(), (rr * sin(a)).toFloat()) }, BrushType.MARKER, col, u * 0.04f, taper = false, speed = 2.6f)
            }
            R.string.brush_eraser -> {
                for (i in 0..4) stroke(listOf(p(.14f, .3f + i * .07f), p(.86f, .32f + i * .07f)), BrushType.MARKER, SKY, u * .07f, taper = false, speed = 3f)
                stroke(TutorialArt.smooth(listOf(p(.2f, .3f), p(.4f, .5f), p(.6f, .34f), p(.8f, .56f))), BrushType.ERASER, "#000000", u * .05f, taper = false)
            }
            R.string.add_pen, R.string.v64_at_bezier, R.string.v64_vt_pencil, R.string.v64_at_freehand -> {
                val q = listOf(p(.14f, .6f), p(.32f, .3f), p(.5f, .56f), p(.68f, .28f), p(.86f, .58f))
                if (name == R.string.add_pen || name == R.string.v64_at_bezier) q.forEach { tap(it) }
                stroke(TutorialArt.smooth(q, 14), BrushType.INK_PEN, INK, pen, taper = false)
                if (name == R.string.v64_vt_pencil || name == R.string.v64_at_freehand) stroke(TutorialArt.smooth(q.map { it + Offset(0f, h * .18f) }, 14), BrushType.INK_PEN, ROSE, pen, taper = false)
            }
            R.string.v64_at_line -> listOf(Triple(.16f, .3f, .84f), Triple(.16f, .45f, .7f), Triple(.16f, .6f, .56f)).forEachIndexed { i, (l, t, e) ->
                drag(p(l, t), p(e, t + .06f * (i - 1)), 420) { a, b -> TutorialArt.shape("LINE", a, b, shapeStyle(listOf(INK, ROSE, SKY)[i], u * .008f)).list() }
            }
            R.string.v64_at_ellipse -> { dragShape("ELLIPSE", .14f, .24f, .86f, .52f, INK, "#DCEBFF"); dragShape("ELLIPSE", .3f, .56f, .7f, .8f, ROSE, null) }
            R.string.v64_vt_circle, R.string.v64_vt_curvature_circle -> {
                if (name == R.string.v64_vt_curvature_circle) listOf(p(.24f, .5f), p(.5f, .26f), p(.76f, .5f)).forEach { tap(it) }
                dragShape("CIRCLE", .22f, .26f, .78f, .72f, INK, "#DCEBFF")
            }
            R.string.v64_at_rect -> { dragShape("RECTANGLE", .14f, .24f, .6f, .5f, INK, "#DCEBFF"); dragShape("RECTANGLE", .44f, .42f, .86f, .72f, ROSE, "#FCE4EC") }
            R.string.v64_at_polygon -> { dragShape("PENTAGON", .12f, .26f, .46f, .54f, INK, "#DCEBFF"); dragShape("HEXAGON", .52f, .4f, .88f, .7f, PINE, "#E3F4E6") }
            R.string.v64_at_polyline -> {
                val q = listOf(p(.14f, .64f), p(.28f, .34f), p(.42f, .58f), p(.58f, .28f), p(.72f, .56f), p(.86f, .36f))
                q.forEach { tap(it) }; stroke(dense(q), BrushType.INK_PEN, INK, pen, taper = false)
            }
            R.string.v64_at_dynamic -> { stroke(wave(.34f), BrushType.INK_PEN, INK, u * .022f, speed = 2.6f); stroke(wave(.58f), BrushType.INK_PEN, ROSE, u * .036f, speed = .7f) }
            R.string.v56_glitter_brush -> { stroke(wave(.36f), BrushType.STAMP_STAR, "#F5B301", u * .05f); stroke(wave(.6f), BrushType.STAMP_HEART, ROSE, u * .05f) }
            R.string.v56_shadow_layer, R.string.v56_light_layer -> {
                scene(kind); val dark = name == R.string.v56_shadow_layer
                val layer = host.demoLayer(if (dark) LayerBlend.MULTIPLY else LayerBlend.SCREEN)
                val spots = if (dark) listOf(Rect(w * .2f, h * .56f, w * .36f, h * .84f), Rect(w * .46f, h * .6f, w * .58f, h * .84f), Rect(w * .7f, h * .16f, w * .86f, h * .37f)) else listOf(Rect(w * .52f, h * .1f, w * .8f, h * .32f), Rect(w * .12f, h * .44f, w * .26f, h * .74f))
                spots.forEach { r -> place(r.center, listOf(V56Selection.lassoFill(UUID.randomUUID().toString(), ellipse(r).map { StrokePoint(it.x, it.y) }, if (dark) "#6A5ACD" else "#FFE9A8", .5f, 0, layerId = layer))) }
            }
            R.string.v56_add_texture -> for (i in 0..6) stroke(listOf(p(.12f, .24f + i * .08f), p(.88f, .25f + i * .08f)), BrushType.TEXTURE_CANVAS, "#B07B4F", u * .1f, taper = false, speed = 3f)
            R.string.tab_layers, R.string.v64_layer_add_paint -> {
                scene(kind); val layer = host.demoLayer(LayerBlend.NORMAL)
                val s = stroke(wave(.88f), BrushType.SOFT_ROUND, "#8E24AA", u * .06f, opacity = .8f)
                host.mutate { l -> l.map { if (it.id == s.id) it.copy(layerId = layer) else it } }
            }
            R.string.tab_elements, R.string.brush_settings_toggle -> scene(kind)
            R.string.v64_kr_colorize -> {
                val o = p(.5f, .46f); val petals = (0 until 6).map { i -> val a = 2 * PI * i / 6; ellipse(Rect(o + Offset((u * .2f * cos(a)).toFloat(), (u * .2f * sin(a)).toFloat()), u * .1f)) }
                petals.forEach { stroke(it, BrushType.INK_PEN, INK, pen, taper = false, speed = 3f) }; stroke(ellipse(Rect(o, u * .1f)), BrushType.INK_PEN, INK, pen, taper = false, speed = 3f)
                val marks = petals.map { val m = Rect(it.minOf { q -> q.x }, it.minOf { q -> q.y }, it.maxOf { q -> q.x }, it.maxOf { q -> q.y }).center; stroke(listOf(m - Offset(u * .03f, 0f), m + Offset(u * .03f, 0f)), BrushType.MARKER, ROSE, u * .02f, speed = .6f) }
                pause(300)
                val fills = petals.map { V56Selection.lassoFill(UUID.randomUUID().toString(), it.map { q -> StrokePoint(q.x, q.y) }, "#F48FB1", 1f, 0) } +
                    V56Selection.lassoFill(UUID.randomUUID().toString(), ellipse(Rect(o, u * .1f)).map { q -> StrokePoint(q.x, q.y) }, "#FFD54F", 1f, 0)
                val drop = marks.mapTo(HashSet()) { it.id }; host.mutate { l -> fills + l.filterNot { it.id in drop } }
            }
            R.string.v64_kr_smart_patch -> {
                for (i in 0..6) stroke(listOf(p(.1f, .26f + i * .07f), p(.9f, .27f + i * .07f)), BrushType.MARKER, "#A5D6A7", u * .09f, taper = false, speed = 3f)
                val spot = Rect(p(.52f, .5f), u * .035f); val flaw = stroke(ellipse(spot), BrushType.MARKER, "#6D4C41", u * .03f, taper = false, speed = .8f)
                val area = ellipse(spot.inflate(u * .05f)); trace(area)
                host.mutate { l -> l.filterNot { it.id == flaw.id } + V56Selection.lassoFill(UUID.randomUUID().toString(), area.map { StrokePoint(it.x, it.y) }, "#A5D6A7", 1f, 0) }
            }
            R.string.v64_kr_measure -> {
                dragShape("ROUNDED_RECT", .16f, .36f, .84f, .66f, INK, "#DCEBFF"); val a = p(.16f, .74f); val b = p(.84f, .74f)
                drag(a, b, 700) { x, y -> TutorialArt.shape("DOUBLE_ARROW", x, y, shapeStyle(ROSE, u * .005f)).list() }
                place(null, listOf(TutorialArt.text("${(b.x - a.x).toInt()} px · 0°", w * .36f, h * .77f, u * .045f, ROSE, bold = true)))
            }
            R.string.v64_kr_reference, R.string.v53_struct_short, R.string.v50_practice, R.string.add_model3d, R.string.editor_more, R.string.save_as_image, R.string.save_now, R.string.page_add -> pause(500)
            R.string.add_background -> for (g in listOf(listOf("#FFF8E1", "#FFE0B2"), listOf("#E3F2FD", "#90CAF9"), listOf("#F3E5F5", "#CE93D8"))) { host.setPaperGradient(GradientSpec(g, 90f)); pause(550) }
            R.string.add_guide -> for (i in 1..7) { place(null, listOf(ink(listOf(p(0f, i / 8f), p(1f, i / 8f)), BrushType.FINELINER, "#B0BEC5", u * .002f), ink(listOf(p(i / 8f, 0f), p(i / 8f, 1f)), BrushType.FINELINER, "#B0BEC5", u * .002f))); pause(40) }
            R.string.add_perspective -> {
                val v = p(.5f, .38f); for (i in 0..10) { val a = 2 * PI * i / 11; place(null, listOf(ink(listOf(v, v + Offset((w * cos(a)).toFloat(), (w * sin(a)).toFloat())), BrushType.FINELINER, "#90A4AE", u * .002f))) }
                listOf(p(.1f, .9f), p(.34f, .9f), p(.66f, .9f), p(.9f, .9f)).forEach { a -> stroke(listOf(a, a + (v - a) * .7f), BrushType.INK_PEN, INK, pen, speed = 2f) }
            }
            R.string.add_shape -> { dragShape("STAR", .1f, .2f, .44f, .46f, "#F59E0B", "#FFD54F"); dragShape("HEART", .54f, .2f, .88f, .46f, ROSE, "#F48FB1"); dragShape("HOUSE", .26f, .52f, .74f, .84f, INK, "#FFE0B2") }
            R.string.add_text, R.string.v53_quick_text -> {
                place(p(.3f, .3f), listOf(TutorialArt.text("DrawGuidance", w * .1f, h * .24f, u * .1f, INK, TextFont.POPPINS, bold = true)))
                pause(300); place(p(.3f, .46f), listOf(TutorialArt.text("Aa Bb Cc 123", w * .1f, h * .42f, u * .07f, ROSE, TextFont.CAVEAT)))
            }
            R.string.add_formula -> { place(p(.3f, .3f), TutorialArt.formula("geometry.circle_area", w * .16f, h * .24f, u * .09f, INK).list()); place(p(.3f, .5f), TutorialArt.formula("physics.newton2", w * .16f, h * .46f, u * .09f, "#1E3A8A").list()) }
            R.string.v52_graph_short -> { dragShape("PARABOLA", .14f, .2f, .86f, .48f, "#1E3A8A", null); dragShape("SINE", .14f, .54f, .86f, .8f, ROSE, null) }
            R.string.v52_table_short -> dragShape("GRID", .14f, .28f, .86f, .66f, INK, "#F8FAFC")
            R.string.add_diagram -> { val a = p(.1f, .3f); val b = p(.9f, .55f); drag(a, b, 650) { x, y -> if (abs(y.x - x.x) < u * .1f) emptyList() else listOf(TutorialArt.diagram(DiagramKind.CYCLE, Rect(x, y), shapeStyle(INK, u * .003f), com.karapp.drawguidance.ui.drawing.DiagramThemes.EDITORIAL)) } }
            R.string.v53_tones, R.string.v53_patterns -> {
                val keys = if (name == R.string.v53_tones) listOf("soft_shadow", "sky", "hatch") else listOf("sparkle", "hearts", "stars")
                keys.forEachIndexed { i, k ->
                    val pre = ComicTones.find(k) ?: return@forEachIndexed
                    val s = TutorialArt.shape("RECTANGLE", p(.1f, .12f + i * .27f), p(.9f, .36f + i * .27f), shapeStyle("#111111", u * .006f, fill = "#FFFFFF")) ?: return@forEachIndexed
                    place(null, listOf(s)); pause(200)
                    host.mutate { l -> l.map { if (it.id == s.id) it.copy(shape = it.shape?.let { sp -> sp.copy(style = sp.style.copy(tone = ToneFill(pre.id, density = pre.density, scale = pre.scale, angle = pre.angle))) }) else it } }
                    pause(300)
                }
            }
            R.string.effects_tab_lines -> { val area = Rect(w * .06f, h * .1f, w * .94f, h * .8f); place(null, host.comicLines(ComicLinesKind.FOCUS, .7f, area, "#111111")) }
            R.string.v64_vt_grp_reshape, R.string.v64_vt_grp_path -> {
                if (name == R.string.v64_vt_grp_path) {
                    val a = stroke(listOf(p(.14f, .6f), p(.48f, .36f)), BrushType.INK_PEN, INK, pen, taper = false); val b = stroke(listOf(p(.52f, .36f), p(.86f, .6f)), BrushType.INK_PEN, INK, pen, taper = false)
                    host.select(setOf(a.id, b.id)); pause(400)
                    host.mutate { l -> l.filterNot { it.id == a.id || it.id == b.id } + ink(dense(listOf(p(.14f, .6f), p(.5f, .35f), p(.86f, .6f))), BrushType.INK_PEN, ROSE, pen) }
                } else {
                    val s = stroke(dense(listOf(p(.12f, .5f), p(.88f, .5f)), 60), BrushType.INK_PEN, INK, u * .012f, taper = false); host.select(setOf(s.id))
                    animate(setOf(s.id)) { b, t -> moved(b) { q -> val d = (q.x - w * .5f) / (w * .16f); Offset(q.x, q.y - h * .16f * t * kotlin.math.exp(-d * d)) } }
                }
            }
            else -> pause(400)
        }
    }

    private fun TutorialDemo.wave(y: Float) = TutorialArt.smooth((0..6).map { k -> p(.12f + k * .127f, y + if (k % 2 == 0) .02f else -.03f) })

    private suspend fun TutorialDemo.dragShape(kind: String, l: Float, t: Float, r: Float, b: Float, line: String, fill: String?) {
        drag(p(l, t), p(r, b), 480) { x, y -> TutorialArt.shape(kind, x, y, shapeStyle(line, u * .006f, fill = fill)).list() }
        pause(120)
    }
}
