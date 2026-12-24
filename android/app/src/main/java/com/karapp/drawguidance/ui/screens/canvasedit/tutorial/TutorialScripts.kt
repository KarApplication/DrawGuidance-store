package com.karapp.drawguidance.ui.screens.canvasedit.tutorial

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Polyline
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.comic.ComicLinesKind
import com.karapp.drawguidance.content.comic.ComicPanels
import com.karapp.drawguidance.content.comic.ComicSfx
import com.karapp.drawguidance.data.model.BalloonStyle
import com.karapp.drawguidance.data.model.BrushType
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.data.model.StrokePoint
import com.karapp.drawguidance.data.model.TextFont
import com.karapp.drawguidance.ui.screens.canvasedit.EditMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Eğitimlerin içeriği. Her tuval türünde eğitimler amaçlarına göre ayrılır (örnek çalışma, fırça ve boyama, seçme,
 * dönüştürme, renk ve efekt …). Gruplarda uçtan uca gösterimler ve araç araç adımlar ([TutorialTools]) birlikte bulunur;
 * araç adımlarının adı ve açıklaması düğmenin kendi metnidir. Web sitesindeki belgeler bu gruplardan üretilir
 * (`tools/web-docs`), bu yüzden site ile uygulama aynı içeriği gösterir. iOS karşılığı `TutorialScripts.swift`.
 */
object TutorialScripts {

    fun groups(kind: CanvasKind): List<TutorialGroup> = when (kind) {
        CanvasKind.SIMPLE_ART -> artistic
        CanvasKind.ART -> vector
        CanvasKind.COMIC -> comic
        CanvasKind.NOTES, CanvasKind.SIMPLE_NOTES -> notes
        CanvasKind.KIDS -> kids
    }

    // --- grup kurma yardımcıları ---

    private val DRAW = EditMode.DRAW
    private val SELECT = EditMode.SELECT
    private val EDIT = EditMode.EDIT_PICK
    private val ADD = EditMode.ADD

    /** Araç adımları ([mode] satırındaki düğmeler sırayla). */
    private fun tools(mode: EditMode?, vararg names: Int, kind: TutorialTools.Kind = TutorialTools.Kind.DRAWING): List<TutorialStep> =
        names.map { TutorialTools.step(it, mode, kind) }

    private fun noteTools(vararg names: Int) = tools(null, *names, kind = TutorialTools.Kind.NOTES)

    /** Gösterimli adımlar arasından başlığıyla seçilenler. */
    private fun List<TutorialStep>.only(vararg titles: Int): List<TutorialStep> = titles.map { t -> first { it.title == t } }

    private fun group(kind: CanvasKind, id: String, title: Int, summary: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, vararg segments: List<TutorialStep>) =
        merge("${kind.name.lowercase()}_$id", kind, title, summary, icon, false, *segments)

    /** Bitmiş bir eğitim grubunu başka tuval türünde kullanır (aynı adımlar). */
    private fun TutorialGroup.on(kind: CanvasKind, id: String) = TutorialGroup("${kind.name.lowercase()}_$id", kind, title, summary, icon, ai, steps)

    // --- cetvel, kalıp, seçimle boyama: gösterimli adımlar ---

    private fun rulerSteps() = TutorialV40.art.steps.only(R.string.tut40_ruler, R.string.tut40_ruler_bar, R.string.tut40_ruler_draw)
    private fun stencilStep() = TutorialV40.art.steps.only(R.string.tut40_template)
    private fun holdStep() = TutorialV40.art.steps.only(R.string.tut40_hold)
    private fun saveStep() = TutorialV40.art.steps.only(R.string.tut40_save)
    private fun areaPaint(kind: CanvasKind) = TutorialV56.stepsFor(kind).only(R.string.v56_tut_lasso_t, R.string.v56_tut_area_t)
    private fun blendStep(kind: CanvasKind) = TutorialV56.stepsFor(kind).only(R.string.v56_tut_blend_t)
    private fun quickStep(kind: CanvasKind) = TutorialV56.stepsFor(kind).only(R.string.v56_tut_quick_t)

    // --- sanatsal çizim ---

    private val artistic: List<TutorialGroup> by lazy {
        val k = CanvasKind.SIMPLE_ART
        listOf(
            group(k, "example", R.string.v64_tg_example_art, R.string.v64_tg_example_art_s, Icons.Filled.Landscape, artBasics().steps + saveStep()),
            group(k, "paint", R.string.v64_tg_paint, R.string.v64_tg_paint_s, Icons.Filled.Brush,
                tools(DRAW, R.string.brush_select), quickStep(k),
                tools(DRAW, R.string.v64_brush_color, R.string.brush_eraser, R.string.fill_color, R.string.v64_at_dynamic, R.string.v56_glitter_brush, R.string.undo)),
            group(k, "lines", R.string.v64_tg_lines, R.string.v64_tg_lines_s, Icons.Filled.Timeline,
                tools(DRAW, R.string.v64_at_line, R.string.v64_at_ellipse, R.string.v64_at_rect, R.string.v64_at_polygon, R.string.v64_at_polyline, R.string.v64_at_bezier, R.string.v64_at_freehand, R.string.add_pen)),
            group(k, "layers", R.string.v64_tg_layers, R.string.v64_tg_layers_s, Icons.Filled.Layers,
                tools(DRAW, R.string.v64_layer_add_paint, R.string.v56_shadow_layer, R.string.v56_light_layer), blendStep(k),
                tools(DRAW, R.string.v56_add_texture, R.string.v64_kr_colorize, R.string.v64_kr_smart_patch)),
            group(k, "select", R.string.v64_tg_select, R.string.v64_tg_select_s, Icons.Filled.SelectAll,
                tools(SELECT, R.string.v43_select_rect, R.string.v43_select_lasso, R.string.v64_kr_select_ellipse, R.string.v64_kr_select_polygon, R.string.v64_kr_select_magnetic, R.string.v64_kr_select_contiguous, R.string.v64_kr_select_similar, R.string.v43_eyedropper),
                areaPaint(k),
                tools(SELECT, R.string.duplicate_selection, R.string.v56_clip_cut, R.string.v56_clip_copy, R.string.v56_clip_paste, R.string.hide_elements, R.string.delete_selection)),
            group(k, "transform", R.string.v64_tg_transform, R.string.v64_tg_transform_s, Icons.Filled.OpenWith,
                tools(EDIT, R.string.mode_move, R.string.mode_rotate, R.string.mode_scale, R.string.mode_crop, R.string.v56_transform, R.string.v56_reflection, R.string.v56_liquify, R.string.mode_expand), holdStep()),
            group(k, "color", R.string.v64_tg_color, R.string.v64_tg_color_s, Icons.Filled.Palette,
                tools(EDIT, R.string.v64_gradient_tool, R.string.v64_fx_open, R.string.v56_color_adjust, R.string.v56_pattern, R.string.v56_object_menu, R.string.v56_clone, R.string.v56_opacity_mask)),
            group(k, "guides", R.string.v64_tg_guides, R.string.v64_tg_guides_s, Icons.Filled.Straighten,
                rulerSteps(), stencilStep(), tools(ADD, R.string.add_guide, R.string.add_perspective), tools(DRAW, R.string.v64_kr_measure, R.string.v64_kr_reference)),
            group(k, "insert", R.string.v64_tg_insert, R.string.v64_tg_insert_s, Icons.Filled.Category,
                tools(ADD, R.string.add_shape, R.string.add_text, R.string.add_model3d), tools(DRAW, R.string.add_background)),
            TutorialV50.advanced(k).on(k, "trace"),
            artAi().on(k, "suggest"),
        )
    }

    // --- vektörel çizim ---

    private val vector: List<TutorialGroup> by lazy {
        val k = CanvasKind.ART
        listOf(
            group(k, "example", R.string.v64_tg_example_vec, R.string.v64_tg_example_vec_s, Icons.Filled.Landscape, artAdd().steps + saveStep()),
            group(k, "pens", R.string.v64_tg_vector, R.string.v64_tg_vector_s, Icons.Filled.Gesture,
                tools(DRAW, R.string.v64_vt_pencil, R.string.add_pen, R.string.v64_at_ellipse, R.string.v64_vt_circle, R.string.v64_vt_curvature_circle, R.string.brush_select, R.string.brush_eraser), quickStep(k), tools(DRAW, R.string.undo)),
            group(k, "nodes", R.string.v64_tg_nodes, R.string.v64_tg_nodes_s, Icons.Filled.Polyline,
                tools(EDIT, R.string.v64_vt_grp_reshape, R.string.v64_vt_grp_path, R.string.edit_nodes, R.string.edit_lines),
                TutorialV46.art.steps.only(R.string.v46_tut_addmenu, R.string.v46_tut_selmenu, R.string.v46_tut_scale, R.string.v46_tut_edit)),
            group(k, "color", R.string.v64_tg_color, R.string.v64_tg_color_s, Icons.Filled.Palette,
                tools(DRAW, R.string.v64_brush_color, R.string.fill_color),
                tools(EDIT, R.string.v64_gradient_tool, R.string.v64_fx_open, R.string.v56_color_adjust, R.string.v56_pattern, R.string.v56_object_menu, R.string.v56_clone, R.string.v56_opacity_mask)),
            group(k, "layers", R.string.v64_tg_layers, R.string.v64_tg_layers_s, Icons.Filled.Layers,
                tools(DRAW, R.string.v56_shadow_layer, R.string.v56_light_layer), blendStep(k), tools(DRAW, R.string.v56_add_texture, R.string.v56_glitter_brush)),
            group(k, "select", R.string.v64_tg_select, R.string.v64_tg_select_s, Icons.Filled.SelectAll,
                tools(SELECT, R.string.v43_select_rect, R.string.v43_select_lasso, R.string.v56_magic_wand, R.string.v64_vt_poly_lasso, R.string.v64_vt_enclose_lasso, R.string.v43_eyedropper),
                areaPaint(k),
                tools(SELECT, R.string.duplicate_selection, R.string.v56_clip_cut, R.string.v56_clip_copy, R.string.v56_clip_paste, R.string.hide_elements, R.string.delete_selection)),
            group(k, "transform", R.string.v64_tg_transform, R.string.v64_tg_transform_s, Icons.Filled.OpenWith,
                tools(EDIT, R.string.mode_move, R.string.mode_rotate, R.string.mode_scale, R.string.mode_crop, R.string.v56_transform, R.string.v56_reflection, R.string.mode_expand), holdStep()),
            group(k, "guides", R.string.v64_tg_guides, R.string.v64_tg_guides_s, Icons.Filled.Straighten,
                rulerSteps(), stencilStep(), tools(ADD, R.string.add_guide, R.string.add_perspective), tools(DRAW, R.string.v53_struct_short, R.string.v50_practice)),
            group(k, "insert", R.string.v64_tg_insert, R.string.v64_tg_insert_s, Icons.Filled.Category,
                tools(ADD, R.string.add_shape, R.string.add_text, R.string.add_model3d), tools(DRAW, R.string.add_background)),
            TutorialV50.advanced(k).on(k, "trace"),
            artAi().on(k, "suggest"),
        )
    }

    // --- çizgi roman ---

    private val comic: List<TutorialGroup> by lazy {
        val k = CanvasKind.COMIC
        val c40 = TutorialV40.comic.steps
        val c46 = TutorialV46.comic.steps
        listOf(
            group(k, "example", R.string.v64_tg_example_comic, R.string.v64_tg_example_comic_s, Icons.Filled.AutoStories, comicPanels().steps + comicText().steps),
            group(k, "panels", R.string.v64_tg_panels, R.string.v64_tg_panels_s, Icons.Filled.Dashboard,
                c46.only(R.string.v46_tut_tpl), c46.only(R.string.v46_tut_cover), c40.only(R.string.tut40_page_settings, R.string.tut40_comic_export)),
            group(k, "cast", R.string.v64_tg_cast, R.string.v64_tg_cast_s, Icons.Filled.Groups,
                c46.only(R.string.v46_tut_tpl, R.string.v46_tut_places, R.string.v46_tut_chars), tools(ADD, R.string.v42_add_objects), tools(EDIT, R.string.v43_harmonize, R.string.v43_place)),
            group(k, "balloons", R.string.v64_tg_balloon, R.string.v64_tg_balloon_s, Icons.Filled.ChatBubble,
                c46.only(R.string.v46_tut_tpl, R.string.v46_tut_places, R.string.v46_tut_chars, R.string.v46_tut_balloons, R.string.v46_tut_fx), tools(ADD, R.string.add_text)),
            group(k, "tones", R.string.v64_tg_tones, R.string.v64_tg_tones_s, Icons.Filled.Texture,
                tools(ADD, R.string.v53_tones, R.string.v53_patterns, R.string.effects_tab_lines), tools(DRAW, R.string.v56_shadow_layer, R.string.v56_light_layer, R.string.v56_add_texture), blendStep(k)),
            group(k, "paint", R.string.v64_tg_paint, R.string.v64_tg_paint_s, Icons.Filled.Brush,
                tools(DRAW, R.string.brush_select, R.string.v63_color, R.string.brush_eraser, R.string.fill_color, R.string.add_pen, R.string.v56_glitter_brush, R.string.undo), tools(EDIT, R.string.tool_region_fill)),
            group(k, "select", R.string.v64_tg_select, R.string.v64_tg_select_s, Icons.Filled.SelectAll,
                tools(SELECT, R.string.v43_select_rect, R.string.v43_select_lasso, R.string.v43_eyedropper), areaPaint(k),
                tools(SELECT, R.string.duplicate_selection, R.string.v56_clip_cut, R.string.v56_clip_copy, R.string.v56_clip_paste, R.string.hide_elements, R.string.delete_selection)),
            group(k, "transform", R.string.v64_tg_transform, R.string.v64_tg_transform_s, Icons.Filled.OpenWith,
                tools(EDIT, R.string.mode_move, R.string.mode_rotate, R.string.mode_scale, R.string.mode_crop, R.string.edit_nodes, R.string.edit_lines, R.string.v56_transform, R.string.v56_reflection, R.string.v56_liquify, R.string.v56_pattern, R.string.v56_color_adjust, R.string.mode_expand), holdStep()),
            group(k, "guides", R.string.v64_tg_guides, R.string.v64_tg_guides_s, Icons.Filled.Straighten,
                rulerSteps(), stencilStep(), tools(ADD, R.string.add_guide, R.string.add_perspective), tools(DRAW, R.string.v53_struct_short)),
            group(k, "insert", R.string.v64_tg_insert, R.string.v64_tg_insert_s, Icons.Filled.Category,
                tools(ADD, R.string.add_shape, R.string.add_model3d), tools(DRAW, R.string.add_background)),
            TutorialV50.advanced(k).on(k, "trace"),
            comicAi().on(k, "suggest"),
        )
    }

    // --- not alma ---

    private val notes: List<TutorialGroup> by lazy {
        val k = CanvasKind.NOTES
        val n40 = TutorialV40.simpleNotes.steps
        val n46 = TutorialV46.simpleNotes.steps
        listOf(
            group(k, "example", R.string.v64_tg_example_notes, R.string.v64_tg_example_notes_s, Icons.Filled.EditNote, n40),
            group(k, "write", R.string.v64_tg_write, R.string.v64_tg_write_s, Icons.Filled.Edit,
                noteTools(R.string.brush_select, R.string.v63_color, R.string.brush_eraser, R.string.v53_quick_text, R.string.add_text, R.string.undo)),
            group(k, "lesson", R.string.v64_tg_lesson, R.string.v64_tg_lesson_s, Icons.Filled.Functions,
                noteTools(R.string.add_formula), TutorialV52.notesScience.steps.only(R.string.v52_tut_calc, R.string.v52_tut_calc_edit),
                noteTools(R.string.v52_graph_short, R.string.v52_table_short, R.string.add_diagram)),
            group(k, "science", R.string.v64_tg_science_t, R.string.v64_tg_science_s, Icons.Filled.Science,
                noteTools(R.string.add_shape), TutorialV52.notesScience.steps.only(R.string.v52_tut_molecule, R.string.v52_tut_atom, R.string.v52_tut_projectile), n46),
            group(k, "pages", R.string.v64_tg_pages, R.string.v64_tg_pages_s, Icons.Filled.AutoStories,
                n46.only(R.string.v46_tut_panels), noteTools(R.string.add_background), n40.only(R.string.tut40_sn_pages, R.string.tut40_sn_pdf)),
            group(k, "select", R.string.v64_tg_select, R.string.v64_tg_select_s, Icons.Filled.SelectAll,
                noteTools(R.string.v44_select_rect_simple, R.string.mode_paint), n40.only(R.string.tut40_sn_diagram, R.string.tut40_hold_simple)),
            group(k, "guides", R.string.v64_tg_guides, R.string.v64_tg_guides_s, Icons.Filled.Straighten,
                n40.only(R.string.tut40_sn_ruler), TutorialV50.kids.steps),
            group(k, "insert", R.string.v64_tg_insert, R.string.v64_tg_insert_s, Icons.Filled.Category, noteTools(R.string.add_image, R.string.add_model3d)),
        )
    }

    // --- çocuk ---

    // v37 çocuklar için maskot Boyacık araçları tanıtır; sonraki araçlar (cetvel, taşıma, görev) tek grupta, kalıpla çizme
    // ayrı. Maskotun yüz ifadesi adım nesnesine bağlı olduğundan çocuk adımları sarılmaz (sayfa temizlenmez).
    private val kids: List<TutorialGroup> by lazy {
        listOf(
            TutorialKids.intro,
            TutorialGroup(
                "kids_v40", CanvasKind.KIDS, R.string.tut51_kids_more, R.string.tut51_kids_more_text, Icons.Filled.Straighten, false,
                TutorialKids.whatsNew.steps.drop(1) + TutorialV48.kids.steps,
            ),
            TutorialV50.kids,
        )
    }

    /**
     * v51 adım dizilerinden işlev grubu: ilk dizi grubun boş sayfasında başlar, sonraki her dizinin ilk adımı önce
     * sayfayı temizler (çizimler, kâğıt gradyanı, seçim) ki her dizinin gösterimi kendi sahnesinde çalışsın.
     */
    private fun merge(
        id: String, kind: CanvasKind, title: Int, summary: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, ai: Boolean,
        vararg segments: List<TutorialStep>,
    ): TutorialGroup = TutorialGroup(
        id, kind, title, summary, icon, ai || segments.any { seg -> seg.any { it.ai } },
        segments.filter { it.isNotEmpty() }.flatMapIndexed { i, seg -> if (i == 0) seg else listOf(cleared(seg.first())) + seg.drop(1) },
    )

    /** Adımın gösteriminden önce sayfayı boşaltır (cetvel/kalıp adımı önceki adıma bağlıysa sarılmaz). */
    private fun cleared(step: TutorialStep): TutorialStep {
        if (step.guide) return step
        val demo = step.demo
        return TutorialStep(step.anchor, step.title, step.body, ai = step.ai, mode = step.mode, guide = false) {
            host.select(emptySet())
            host.setPaperGradient(null)
            if (host.canvas()?.strokes?.isNotEmpty() == true) host.mutate { emptyList() }
            demo?.invoke(this)
        }
    }

    /** Eğitimlerin sürümü: eğitimler yenilenince eski kullanıcılara eğitim listesi bir kez gösterilir. */
    const val VERSION = 64

    // ------------------------------------------------------------------ ortak

    private const val INK = "#2B2F4A"
    private const val PENCIL_GREY = "#37474F"

    /** Kontrol noktalarından geçen kırık çizginin x'teki yüksekliği (oran). */
    private fun yAt(points: List<Pair<Float, Float>>, x: Float): Float {
        for (i in 0 until points.size - 1) {
            val (x0, y0) = points[i]; val (x1, y1) = points[i + 1]
            if (x in x0..x1) return y0 + (y1 - y0) * ((x - x0) / (x1 - x0).coerceAtLeast(1e-4f))
        }
        return points.last().second
    }

    private fun TutorialDemo.path(points: List<Pair<Float, Float>>) = points.map { (x, y) -> p(x, y) }

    /** Çizimin düzgün geometrisi (öneri gelmediyse). */
    private fun TutorialDemo.fixStroke(s: Stroke) {
        val f = host.fit(s) ?: return
        host.mutate { list -> list.map { if (it.id == s.id) it.copy(points = f.points) else it } }
    }

    /**
     * v38 birden çok çizgi: çizgi önerisi (her çizgi düzgün haline, yakın uçlar birleşir; tek düğmeyle hepsi). Tek
     * çizgiye öneri yapılmadığından çizimler en az iki çizgidir. Öneri gelmezse her çizgi kendi düzgün geometrisine.
     */
    private suspend fun TutorialDemo.aiLines(strokes: List<List<Offset>>, brush: BrushType, color: String, width: Float, speed: Float = 1.8f) {
        val drawn = strokes.map { stroke(it, brush, color, width, suggest = true, speed = speed) }
        val ids = drawn.mapTo(HashSet()) { it.id }
        aiLines(
            R.string.tut_hint_lines,
            accept = { sug -> sug.strokeIds.size >= 2 && sug.strokeIds.all(ids::contains) },
            fallback = { drawn.forEach { fixStroke(it) } },
        )
    }

    /** v39 tek ama büyük çizgi (elle çizilmiş çember): tek çizgi önerisi; gelmezse çizgi kendi düzgün geometrisine. */
    private suspend fun TutorialDemo.aiSingle(c: Offset, r: Float, brush: BrushType, color: String, width: Float, seed: Long) {
        val drawn = stroke(TutorialArt.roughCircle(c, r, seed), brush, color, width, suggest = true, speed = 1.4f)
        aiLines(R.string.tut40_hint_single, accept = { sug -> drawn.id in sug.strokeIds }, fallback = { fixStroke(drawn) })
    }

    /** Çemberin iki yayı (v38 çizgi önerisi örneği: iki çizgi, uçları birleşir). */
    private fun arcs(c: Offset, r: Float, seed: Long): List<List<Offset>> {
        val full = TutorialArt.roughCircle(c, r, seed, overshoot = 1f)
        val half = full.size / 2
        return listOf(full.subList(0, half + 1), full.subList(half + 2, full.size))
    }

    /** Dört ayrı kenar (köşelerde küçük boşluk ve taşmayla; v38 çizgi önerisi köşeleri birleştirir). */
    private fun sides(l: Float, t: Float, r: Float, b: Float, gap: Float): List<List<Offset>> = listOf(
        listOf(Offset(l + gap, t), Offset(r - gap * 0.4f, t + gap * 0.3f)),
        listOf(Offset(r + gap * 0.2f, t + gap), Offset(r, b - gap * 0.6f)),
        listOf(Offset(r - gap, b + gap * 0.2f), Offset(l + gap * 0.5f, b)),
        listOf(Offset(l - gap * 0.3f, b - gap), Offset(l, t + gap * 0.7f)),
    ).mapIndexed { i, (a, z) -> TutorialArt.roughPoly(listOf(a, z), 70L + i, closed = false, amp = gap * 0.25f) }

    /** Birkaç çizgiyle çizilen nesne: şablon önerisi ([key]); gelmezse şablonun düzgün çizgileri konur. */
    private suspend fun TutorialDemo.aiTemplate(key: String, center: Offset, size: Float, brush: BrushType, color: String, width: Float, seed: Long) {
        val drawn = TutorialArt.handDrawnTemplate(key, center, size, seed).map { stroke(it, brush, color, width, suggest = true, speed = 1.6f) }
        val ids = drawn.mapTo(HashSet()) { it.id }
        aiShape(
            R.string.tut_hint_template,
            accept = { sug -> sug.templates.any { it.key == key } },
            apply = { sug -> host.acceptTemplate(sug.templates.indexOfFirst { it.key == key }) },
            fallback = {
                val clean = TutorialArt.cleanTemplate(key, center, size)
                val base = drawn.first()
                val group = java.util.UUID.randomUUID().toString()
                host.mutate { list ->
                    list.filter { it.id !in ids } + clean.map { pts ->
                        base.copy(id = java.util.UUID.randomUUID().toString(), points = pts.map { StrokePoint(it.x, it.y) }, groupId = group)
                    }
                }
            },
        )
    }

    private fun triangle(c: Offset, hw: Float, hh: Float) = listOf(Offset(c.x, c.y - hh), Offset(c.x + hw, c.y + hh), Offset(c.x - hw, c.y + hh))

    /** Kuş: iki kanat yayı. */
    private fun bird(c: Offset, s: Float) = TutorialArt.smooth(
        listOf(Offset(c.x - s, c.y + 0.1f * s), Offset(c.x - 0.55f * s, c.y - 0.38f * s), Offset(c.x, c.y + 0.12f * s), Offset(c.x + 0.55f * s, c.y - 0.38f * s), Offset(c.x + s, c.y + 0.1f * s)),
        samples = 8,
    )

    // ------------------------------------------------------------------ Çizim: araçlar (gün batımı manzarası)

    private val ridge = listOf(0f to .60f, .10f to .50f, .18f to .54f, .30f to .38f, .40f to .50f, .50f to .44f, .62f to .30f, .74f to .46f, .86f to .40f, 1f to .50f)
    private val hillLine = listOf(0f to .74f, .18f to .68f, .36f to .72f, .55f to .66f, .75f to .71f, 1f to .66f)

    private fun artBasics() = TutorialGroup(
        id = "art_basics", kind = CanvasKind.ART, title = R.string.tut_art_basics, summary = R.string.tut_art_basics_text,
        icon = Icons.Filled.Brush, ai = false,
        steps = listOf(
            TutorialStep(TutorialAnchor.BRUSH, R.string.tut_art_b1, R.string.tut_art_b1_text) {
                val line = u * 0.0065f
                stroke(TutorialArt.smooth(TutorialArt.wobble(path(ridge), u * 0.0018f, 1)), BrushType.INK_PEN, INK, line)
                stroke(TutorialArt.smooth(path(listOf(.26f to .43f, .29f to .405f, .31f to .44f, .345f to .41f))), BrushType.INK_PEN, INK, line * 0.7f, speed = 0.8f)
                stroke(TutorialArt.smooth(path(listOf(.58f to .355f, .61f to .335f, .63f to .37f, .66f to .345f))), BrushType.INK_PEN, INK, line * 0.7f, speed = 0.8f)
                stroke(TutorialArt.smooth(TutorialArt.wobble(path(hillLine), u * 0.0015f, 2)), BrushType.INK_PEN, INK, line)
            },
            TutorialStep(TutorialAnchor.BRUSH_SETTINGS, R.string.tut_art_b2, R.string.tut_art_b2_text) {
                // Geniş, yarı saydam marker: dağlar ve tepeler açıktan koyuya katman katman (bindirmeler renkleri yumuşatır)
                val mountain = listOf("#A595DA", "#9483CF", "#8371C4", "#715FB6", "#624FA6", "#544394", "#473881", "#3B2F6E", "#30275D")
                mountain.forEachIndexed { i, color ->
                    val d = 0.02f + i * 0.034f
                    val pts = (0..24).map { k ->
                        val x = k / 24f
                        x to minOf(yAt(ridge, x) + d, yAt(hillLine, x) - 0.004f)
                    }
                    stroke(TutorialArt.smooth(path(pts), 4), BrushType.MARKER, color, u * 0.056f, opacity = 0.5f, speed = 2.6f, taper = false)
                }
                val hills = listOf("#8FD49A", "#78C487", "#62B275", "#4FA165", "#418F58", "#357D4C", "#2B6B41", "#235B38", "#1C4C2F", "#173F28")
                hills.forEachIndexed { i, color ->
                    val d = 0.018f + i * 0.036f
                    val pts = (0..24).map { k -> val x = k / 24f; x to minOf(yAt(hillLine, x) + d, 0.985f) }
                    stroke(TutorialArt.smooth(path(pts), 4), BrushType.MARKER, color, u * 0.07f, opacity = 0.58f, speed = 2.6f, taper = false)
                }
            },
            TutorialStep(TutorialAnchor.FILL, R.string.tut_art_b3, R.string.tut40_art_b3_text) {
                tap(p(.5f, .14f))
                host.setPaperGradient(GradientSpec(listOf("#2E2A6B", "#C2457A", "#FFB066"), 90f))
                pause(500)
            },
            TutorialStep(TutorialAnchor.ERASER, R.string.tut_art_b4, R.string.tut_art_b4_text) {
                val river = TutorialArt.smooth(path(listOf(.54f to .665f, .5f to .74f, .56f to .82f, .47f to .91f, .51f to 1f)), 10)
                stroke(river, BrushType.ERASER, "#000000", u * 0.032f, speed = 0.8f, taper = false)
            },
            TutorialStep(TutorialAnchor.PEN, R.string.tut_art_b5, R.string.tut_art_b5_text) {
                stroke(bird(p(.2f, .2f), u * 0.035f), BrushType.INK_PEN, INK, u * 0.005f, speed = 0.6f)
                stroke(bird(p(.29f, .15f), u * 0.026f), BrushType.INK_PEN, INK, u * 0.0045f, speed = 0.6f)
                stroke(bird(p(.35f, .23f), u * 0.02f), BrushType.INK_PEN, INK, u * 0.004f, speed = 0.6f)
            },
            TutorialStep(TutorialAnchor.UNDO, R.string.tut_art_b6, R.string.tut_art_b6_text) {
                tapAnchor(TutorialAnchor.UNDO)
                host.undo()
                pause(700)
                tapAnchor(TutorialAnchor.REDO)
                host.redo()
                pause(400)
            },
            TutorialStep(TutorialAnchor.LAYERS, R.string.tut_art_b7, R.string.tut_art_b7_text) {
                tapAnchor(TutorialAnchor.LAYERS)
            },
        ),
    )

    // ------------------------------------------------------------------ Çizim: şekil, yazı, düzenleme (vektör manzara)

    private fun Stroke?.list() = listOfNotNull(this)

    private fun artAdd() = TutorialGroup(
        id = "art_add", kind = CanvasKind.ART, title = R.string.tut_art_add, summary = R.string.tut_art_add_text,
        icon = Icons.Filled.Category, ai = false,
        steps = listOf(
            TutorialStep(TutorialAnchor.mode(EditMode.ADD), R.string.tut_art_a1, R.string.tut_art_a1_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.mode(EditMode.ADD))
            },
            TutorialStep(TutorialAnchor.add("shape"), R.string.tut_art_a2, R.string.tut_art_a2_text, mode = EditMode.ADD) {
                host.setPaperGradient(GradientSpec(listOf("#4B3A8C", "#C8578E", "#FF9F7A", "#FFD39A"), 90f))
                tapAnchor(TutorialAnchor.add("shape"))
                val w = u * 0.003f
                drag(p(.38f, .22f), p(.62f, .46f)) { a, b ->
                    TutorialArt.shape("CIRCLE", a, b, shapeStyle("#FFB74D", w, fill = "#FFB74D", gradient = GradientSpec(listOf("#FFF3B0", "#FFB74D", "#FF7043"), 90f))).list()
                }
                // Dağlar: gradyanlı üçgenler ve tepelerinde aynı açıyla kar
                val back = GradientSpec(listOf("#A897DD", "#6A58AE", "#3E3275"), 90f)
                val front = GradientSpec(listOf("#8B78CC", "#4F3F93", "#2B2358"), 90f)
                listOf(
                    Triple(Offset(-.05f, .36f), Offset(.55f, .78f), back),
                    Triple(Offset(.30f, .27f), Offset(.98f, .78f), front),
                    Triple(Offset(.70f, .42f), Offset(1.12f, .78f), back),
                ).forEach { (tl, br, g) ->
                    drag(p(tl.x, tl.y), p(br.x, br.y), 420) { a, b2 -> TutorialArt.shape("TRIANGLE", a, b2, shapeStyle("#3A2F6B", w, fill = g.colors[1], gradient = g)).list() }
                    val cx = (tl.x + br.x) / 2f; val hw = (br.x - tl.x) / 2f; val hh = br.y - tl.y
                    place(null, TutorialArt.shape("TRIANGLE", p(cx - hw * 0.24f, tl.y), p(cx + hw * 0.24f, tl.y + hh * 0.24f), shapeStyle("#FFFFFF", w * 0.5f, fill = "#F7F4FF")).list())
                }
                // Tepeler: gradyanlı elipsler
                drag(p(-.25f, .66f), p(.75f, 1.3f), 450) { a, b2 ->
                    TutorialArt.shape("ELLIPSE", a, b2, shapeStyle("#2E6B45", w, fill = "#5FAE6E", gradient = GradientSpec(listOf("#9BDBA0", "#4E9E63", "#2A6A43"), 90f))).list()
                }
                drag(p(.25f, .7f), p(1.3f, 1.32f), 450) { a, b2 ->
                    TutorialArt.shape("ELLIPSE", a, b2, shapeStyle("#24563A", w, fill = "#3E8E5A", gradient = GradientSpec(listOf("#7CC98A", "#3E8E5A", "#1F4D33"), 90f))).list()
                }
                drag(p(.06f, .10f), p(.32f, .22f), 450) { a, b -> TutorialArt.shape("CLOUD", a, b, shapeStyle("#FFFFFF", w, fill = "#FFFFFF", fillOpacity = 0.85f)).list() }
                drag(p(.66f, .14f), p(.86f, .23f), 450) { a, b -> TutorialArt.shape("CLOUD", a, b, shapeStyle("#FFFFFF", w, fill = "#FFFFFF", fillOpacity = 0.7f)).list() }
                drag(p(.10f, .70f), p(.19f, .92f), 380) { a, b -> TutorialArt.shape("PINE", a, b, shapeStyle("#16382A", w, fill = "#1F4D3A")).list() }
                drag(p(.80f, .68f), p(.90f, .90f), 380) { a, b -> TutorialArt.shape("PINE", a, b, shapeStyle("#16382A", w, fill = "#1F4D3A")).list() }
                drag(p(.42f, .16f), p(.50f, .20f), 300) { a, b -> TutorialArt.shape("BIRD", a, b, shapeStyle(INK, w * 1.4f)).list() }
            },
            TutorialStep(TutorialAnchor.add("text"), R.string.tut_art_a3, R.string.tut_art_a3_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.add("text"))
                val size = u * 0.075f
                place(p(.08f, .05f), listOf(TutorialArt.text(com.karapp.drawguidance.i18n.I18n.tr("Gün Batımı"), w * 0.06f, h * 0.035f, size, "#FFFFFF", TextFont.PLAYFAIR, bold = true)))
                pause(300)
            },
            TutorialStep(TutorialAnchor.mode(EditMode.SELECT), R.string.tut_art_a4, R.string.tut_art_a4_text, mode = EditMode.SELECT) {
                val sun = host.canvas()?.strokes?.firstOrNull { it.shape?.kind == "CIRCLE" } ?: return@TutorialStep
                tap(p(.5f, .34f))
                host.select(setOf(sun.id))
                pause(600)
            },
            TutorialStep(TutorialAnchor.mode(EditMode.EDIT_PICK), R.string.tut_art_a5, R.string.tut40_art_a5_text, mode = EditMode.MOVE) {
                val sun = host.canvas()?.strokes?.firstOrNull { it.shape?.kind == "CIRCLE" } ?: return@TutorialStep
                host.select(setOf(sun.id))
                val total = h * 0.14f
                val n = if (fast) 1 else 24
                repeat(n) { host.moveSelected(0f, total / n); pause(30) }
                pause(300)
            },
            TutorialStep(TutorialAnchor.mode(EditMode.EDIT_PICK), R.string.tut_art_a6, R.string.tut_art_a6_text, mode = EditMode.EDIT_PICK) {
                val sun = host.canvas()?.strokes?.firstOrNull { it.shape?.kind == "CIRCLE" } ?: return@TutorialStep
                host.select(setOf(sun.id))
                val n = if (fast) 1 else 16
                val step = Math.pow(1.3, 1.0 / n).toFloat()
                repeat(n) { host.scaleSelected(step); pause(35) }
                pause(300)
            },
        ),
    )

    // ------------------------------------------------------------------ Çizim: yapay zekâ

    private fun artAi() = TutorialGroup(
        id = "art_ai", kind = CanvasKind.ART, title = R.string.tut_art_ai, summary = R.string.tut40_art_ai_text,
        icon = Icons.Filled.AutoAwesome, ai = true,
        steps = listOf(
            TutorialStep(TutorialAnchor.MORE, R.string.tut_ai_more, R.string.tut_ai_more_text_v38, ai = true) {
                tapAnchor(TutorialAnchor.MORE)
            },
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut_art_ai2_v38, R.string.tut40_art_ai2_text, ai = true) {
                aiLines(arcs(p(.78f, .2f), u * 0.085f, 7), BrushType.PENCIL, PENCIL_GREY, u * 0.005f)
            },
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut_art_ai3, R.string.tut_art_ai3_text_v38, ai = true) {
                aiTemplate("yapi.ev.besik", p(.3f, .58f), u * 0.32f, BrushType.PENCIL, PENCIL_GREY, u * 0.005f, 21)
            },
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut_lines_v38, R.string.tut_art_ai4_text_v38, ai = true) {
                val hw = w * 0.055f; val hh = h * 0.075f
                val trees = listOf(p(.70f, .76f), p(.80f, .74f), p(.90f, .77f)).mapIndexed { i, c ->
                    TutorialArt.roughPoly(triangle(c, hw, hh), 40L + i, amp = u * 0.004f)
                }
                aiLines(trees, BrushType.PENCIL, "#2E5E3E", u * 0.005f)
            },
            // v39 tek ama büyük çizgiye de öneri gelir
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut40_single, R.string.tut40_single_text, ai = true) {
                aiSingle(p(.5f, .24f), u * 0.15f, BrushType.PENCIL, "#E07A1F", u * 0.005f, 31)
            },
            TutorialStep(TutorialAnchor.mode(EditMode.SELECT), R.string.tut_ai_select, R.string.tut_ai_select_text_v38, ai = true),
        ),
    )

    // ------------------------------------------------------------------ Not alma: yazı ve kalemler (fizik notu)

    private const val NOTE_INK = "#1C1B19"
    private const val BALLPOINT = "#1E3A8A"

    // ------------------------------------------------------------------ Çizgi roman

    private const val COMIC_INK = "#111111"

    /** Panel düzeninin kareleri (tuval koordinatı). */
    internal fun TutorialDemo.panelRects(layoutId: String): List<Rect> {
        val layout = ComicPanels.byId(layoutId) ?: return emptyList()
        return ComicPanels.rects(layout, w, h).map { Rect(it[0], it[1], it[2], it[3]) }
    }

    internal fun TutorialDemo.panels(layoutId: String): List<Stroke> {
        val line = (u * 0.006f).coerceIn(2f, 14f)
        return panelRects(layoutId).mapNotNull { r -> TutorialArt.shape("RECTANGLE", r.topLeft, r.bottomRight, shapeStyle(COMIC_INK, line, fill = "#FFFFFF")) }
    }

    /** Kahraman (pelerinli, yumruğu havada) — mürekkep kalemiyle. */
    private suspend fun TutorialDemo.hero(c: Offset, s: Float) {
        val wl = u * 0.006f
        fun o(x: Float, y: Float) = Offset(c.x + x * s, c.y + y * s)
        fun circle(cx: Float, cy: Float, rx: Float, ry: Float, n: Int = 40) = (0..n).map { i ->
            val a = i / n.toFloat() * 2 * PI.toFloat() - PI.toFloat() / 2
            o(cx + rx * cos(a), cy + ry * sin(a))
        }
        // Pelerin (arkada)
        stroke(TutorialArt.smooth(listOf(o(-.35f, -.25f), o(-.75f, .55f), o(-.95f, 1.25f), o(-.3f, 1.05f), o(.25f, 1.2f), o(.75f, 1.1f), o(.42f, .4f), o(.35f, -.25f))), BrushType.INK_PEN, "#C62828", wl * 1.1f)
        // Baş, saç, gözler, ağız
        stroke(circle(0f, -.75f, .42f, .46f), BrushType.INK_PEN, COMIC_INK, wl)
        stroke(
            TutorialArt.smooth(listOf(o(-.43f, -.82f), o(-.4f, -1.1f), o(-.26f, -1.0f), o(-.17f, -1.24f), o(-.05f, -1.04f), o(.06f, -1.28f), o(.17f, -1.05f), o(.3f, -1.2f), o(.34f, -1.0f), o(.45f, -1.06f), o(.43f, -.8f)), 5),
            BrushType.INK_PEN, COMIC_INK, wl, speed = 0.9f,
        )
        stroke(circle(-.16f, -.78f, .07f, .1f, 16), BrushType.INK_PEN, COMIC_INK, wl * 0.9f, speed = 0.6f)
        stroke(circle(.16f, -.78f, .07f, .1f, 16), BrushType.INK_PEN, COMIC_INK, wl * 0.9f, speed = 0.6f)
        stroke(TutorialArt.smooth(listOf(o(-.18f, -.55f), o(0f, -.45f), o(.18f, -.55f)), 8), BrushType.INK_PEN, COMIC_INK, wl, speed = 0.6f)
        // Gövde ve göğüs amblemi
        stroke(listOf(o(-.3f, -.3f), o(-.34f, .55f), o(.34f, .55f), o(.3f, -.3f), o(-.3f, -.3f)), BrushType.INK_PEN, COMIC_INK, wl)
        stroke(listOf(o(0f, -.12f), o(.13f, .08f), o(0f, .28f), o(-.13f, .08f), o(0f, -.12f)), BrushType.INK_PEN, "#FBC02D", wl * 1.2f, speed = 0.7f)
        // Kollar: sağ yumruk havada, sol bel
        stroke(TutorialArt.smooth(listOf(o(.3f, -.25f), o(.55f, -.7f), o(.62f, -1.1f)), 6), BrushType.INK_PEN, COMIC_INK, wl)
        stroke(circle(.63f, -1.2f, .1f, .1f, 16), BrushType.INK_PEN, COMIC_INK, wl, speed = 0.6f)
        stroke(TutorialArt.smooth(listOf(o(-.3f, -.25f), o(-.58f, .1f), o(-.32f, .35f)), 6), BrushType.INK_PEN, COMIC_INK, wl)
        // Bacaklar
        stroke(listOf(o(-.2f, .55f), o(-.28f, 1.25f), o(-.42f, 1.3f)), BrushType.INK_PEN, COMIC_INK, wl)
        stroke(listOf(o(.2f, .55f), o(.28f, 1.25f), o(.42f, 1.3f)), BrushType.INK_PEN, COMIC_INK, wl)
    }

    private fun comicPanels() = TutorialGroup(
        id = "comic_panels", kind = CanvasKind.COMIC, title = R.string.tut_comic_panels, summary = R.string.tut_comic_panels_text,
        icon = Icons.Filled.Dashboard, ai = false,
        steps = listOf(
            TutorialStep(TutorialAnchor.mode(EditMode.ADD), R.string.tut_comic_p1, R.string.tut40_comic_p1_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.mode(EditMode.ADD))
            },
            // v37 panel düzenleri Şablonlar'da
            TutorialStep(TutorialAnchor.add("templates"), R.string.tut_comic_p2, R.string.tut_comic_p2_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.add("templates"))
                panels("big_top").forEach { place(null, listOf(it)); pause(260) }
            },
            TutorialStep(TutorialAnchor.BRUSH, R.string.tut_comic_p3, R.string.tut_comic_p3_text) {
                val top = panelRects("big_top").firstOrNull() ?: Rect(0f, 0f, w, h * 0.5f)
                hero(Offset(top.center.x, top.center.y + top.height * 0.04f), top.height * 0.26f)
            },
            TutorialStep(TutorialAnchor.add("effects"), R.string.tut_comic_p4, R.string.tut_comic_p4_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.add("effects"))
                val top = panelRects("big_top").firstOrNull() ?: return@TutorialStep
                val inner = top.deflate(u * 0.012f)
                place(null, host.comicLines(ComicLinesKind.FOCUS, 0.7f, inner, COMIC_INK))
                pause(300)
            },
        ),
    )

    private fun comicText() = TutorialGroup(
        id = "comic_text", kind = CanvasKind.COMIC, title = R.string.tut_comic_text, summary = R.string.tut_comic_text_text,
        icon = Icons.Filled.ChatBubble, ai = false,
        steps = listOf(
            TutorialStep(TutorialAnchor.add("balloon"), R.string.tut_comic_t1, R.string.tut_comic_t1_text, mode = EditMode.ADD) {
                // Sahne: paneller ve kahraman hazır gelir
                if (host.canvas()?.strokes.isNullOrEmpty()) {
                    host.commitElements(panels("big_top"))
                    val top = panelRects("big_top").firstOrNull()
                    if (top != null) {
                        val wasFast = fast
                        hero(Offset(top.center.x - top.width * 0.12f, top.center.y + top.height * 0.04f), top.height * 0.24f)
                        if (!wasFast) pause(200)
                    }
                }
                tapAnchor(TutorialAnchor.add("balloon"))
                val top = panelRects("big_top").firstOrNull() ?: Rect(0f, 0f, w, h * 0.5f)
                val at = Offset(top.left + top.width * 0.74f, top.top + top.height * 0.24f)
                place(at, host.balloon(BalloonStyle.SPEECH, 1, at, com.karapp.drawguidance.i18n.I18n.tr("Bu şehir güvende!")).list())
                pause(300)
            },
            TutorialStep(TutorialAnchor.add("effects"), R.string.tut_comic_t2, R.string.tut_comic_t2_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.add("effects"))
                val top = panelRects("big_top").firstOrNull() ?: Rect(0f, 0f, w, h * 0.5f)
                val at = Offset(top.left + top.width * 0.78f, top.top + top.height * 0.72f)
                val preset = ComicSfx.presets.firstOrNull { it.text == "POW!" } ?: ComicSfx.presets.first()
                place(at, host.sfx(preset, at, u * 0.11f).list())
                pause(300)
            },
            TutorialStep(TutorialAnchor.add("balloon"), R.string.tut_comic_t3, R.string.tut_comic_t3_text, mode = EditMode.ADD) {
                tapAnchor(TutorialAnchor.add("balloon"))
                val rects = panelRects("big_top")
                val second = rects.getOrNull(1) ?: Rect(0f, h * 0.6f, w * 0.5f, h)
                val at = Offset(second.center.x, second.top + second.height * 0.2f)
                place(at, host.balloon(BalloonStyle.NARRATION, 0, at, com.karapp.drawguidance.i18n.I18n.tr("Bir gece, şehrin üstünde…")).list())
                pause(300)
            },
        ),
    )

    private fun comicAi() = TutorialGroup(
        id = "comic_ai", kind = CanvasKind.COMIC, title = R.string.tut_comic_ai, summary = R.string.tut40_comic_ai_text,
        icon = Icons.Filled.AutoAwesome, ai = true,
        steps = listOf(
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut_comic_ai1, R.string.tut_comic_ai1_text, ai = true) {
                aiTemplate("roman.konusma", p(.5f, .2f), u * 0.36f, BrushType.INK_PEN, COMIC_INK, u * 0.005f, 4)
            },
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut_comic_ai2, R.string.tut_comic_ai2_text, ai = true) {
                aiTemplate("yuz.ifade.gulen", p(.3f, .55f), u * 0.3f, BrushType.INK_PEN, COMIC_INK, u * 0.005f, 5)
            },
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut_lines_v38, R.string.tut_comic_ai3_text_v38, ai = true) {
                val r = u * 0.05f
                val y = h * 0.55f
                val bubbles = listOf(w * 0.64f, w * 0.64f + r * 1.7f, w * 0.64f + r * 3.4f).mapIndexed { i, x -> TutorialArt.roughCircle(Offset(x, y - i * r * 0.6f), r * (1f - i * 0.12f), 60L + i) }
                aiLines(bubbles, BrushType.INK_PEN, "#29B6F6", u * 0.005f)
            },
            TutorialStep(TutorialAnchor.CANVAS, R.string.tut40_single, R.string.tut40_single_text, ai = true) {
                aiSingle(Offset(w * 0.5f, h * 0.84f), u * 0.14f, BrushType.INK_PEN, COMIC_INK, u * 0.005f, 33)
            },
            TutorialStep(TutorialAnchor.MORE, R.string.tut_ai_more, R.string.tut_ai_more_text_v38, ai = true) {
                tapAnchor(TutorialAnchor.MORE)
            },
        ),
    )
}
