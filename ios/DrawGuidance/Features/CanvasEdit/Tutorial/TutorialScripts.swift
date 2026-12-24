import Foundation

/// Eğitimlerin içeriği (Android `TutorialScripts` ile aynı gruplar): her tuval türünde eğitimler amaçlarına göre ayrılır.
/// Gruplarda uçtan uca gösterimler ve araç araç adımlar (`TutorialTools`) birlikte bulunur. Web sitesindeki belgeler de bu
/// gruplardan üretilir.
@MainActor
enum TutorialScripts {

    static func groups(_ kind: CanvasKind) -> [TutorialGroup] {
        if let g = groupCache[kind] { return g }
        let g = makeGroups(kind)
        groupCache[kind] = g
        return g
    }

    private static var groupCache: [CanvasKind: [TutorialGroup]] = [:]

    private static func makeGroups(_ kind: CanvasKind) -> [TutorialGroup] {
        switch kind {
        case .SIMPLE_ART: return artistic()
        case .ART: return vector()
        case .COMIC: return comic()
        case .NOTES, .SIMPLE_NOTES: return notes()
        // v37 çocuklar için maskot Boyacık araçları tanıtır; sonraki araçlar tek grupta (maskot adımları sarılmaz)
        case .KIDS:
            return [
                TutorialKids.intro,
                TutorialGroup(id: "kids_v40", kind: kind, title: "tut51_kids_more", summary: "tut51_kids_more_text", icon: "ruler", ai: false,
                              steps: Array(TutorialKids.whatsNew.steps.dropFirst()) + TutorialV48.kids.steps),
                TutorialV50.kids,
            ]
        }
    }

    // MARK: - grup kurma yardımcıları

    private static func tools(_ mode: EditMode?, _ names: String...) -> [TutorialStep] { names.map { TutorialTools.step($0, mode) } }
    private static func noteTools(_ names: String...) -> [TutorialStep] { names.map { TutorialTools.step($0, nil, .NOTES) } }
    /// Gösterimli adımlar arasından başlığıyla seçilenler.
    private static func only(_ steps: [TutorialStep], _ titles: String...) -> [TutorialStep] { titles.compactMap { t in steps.first { $0.title == t } } }
    private static func kindId(_ k: CanvasKind) -> String { String(describing: k).lowercased() }
    private static func group(_ k: CanvasKind, _ id: String, _ title: String, _ summary: String, _ icon: String, _ segments: [TutorialStep]...) -> TutorialGroup {
        merge("\(kindId(k))_\(id)", k, title, summary, icon, segments)
    }
    /// Bitmiş bir eğitim grubunu başka tuval türünde kullanır (aynı adımlar).
    private static func on(_ g: TutorialGroup, _ k: CanvasKind, _ id: String) -> TutorialGroup {
        TutorialGroup(id: "\(kindId(k))_\(id)", kind: k, title: g.title, summary: g.summary, icon: g.icon, ai: g.ai, steps: g.steps)
    }
    private static func rulerSteps() -> [TutorialStep] { only(TutorialV40.art.steps, "tut40_ruler", "tut40_ruler_bar", "tut40_ruler_draw") }
    private static func stencilStep() -> [TutorialStep] { only(TutorialV40.art.steps, "tut40_template") }
    private static func holdStep() -> [TutorialStep] { only(TutorialV40.art.steps, "tut40_hold") }
    private static func saveStep() -> [TutorialStep] { only(TutorialV40.art.steps, "tut40_save") }
    private static func areaPaint(_ k: CanvasKind) -> [TutorialStep] { only(TutorialV56.stepsFor(k), "v56_tut_lasso_t", "v56_tut_area_t") }
    private static func blendStep(_ k: CanvasKind) -> [TutorialStep] { only(TutorialV56.stepsFor(k), "v56_tut_blend_t") }
    private static func quickStep(_ k: CanvasKind) -> [TutorialStep] { only(TutorialV56.stepsFor(k), "v56_tut_quick_t") }

    // MARK: - gruplar

    private static func artistic() -> [TutorialGroup] {
        let k = CanvasKind.SIMPLE_ART
        var g: [TutorialGroup] = []
        g.append(group(k, "example", "v64_tg_example_art", "v64_tg_example_art_s", "photo", artBasics.steps + saveStep()))
        g.append(group(k, "paint", "v64_tg_paint", "v64_tg_paint_s", "paintbrush", tools(.DRAW, "brush_select"), quickStep(k), tools(.DRAW, "v64_brush_color", "brush_eraser", "fill_color", "v64_at_dynamic", "v56_glitter_brush", "undo")))
        g.append(group(k, "lines", "v64_tg_lines", "v64_tg_lines_s", "line.diagonal", tools(.DRAW, "v64_at_line", "v64_at_ellipse", "v64_at_rect", "v64_at_polygon", "v64_at_polyline", "v64_at_bezier", "v64_at_freehand", "add_pen")))
        g.append(group(k, "layers", "v64_tg_layers", "v64_tg_layers_s", "square.3.layers.3d", tools(.DRAW, "v64_layer_add_paint", "v56_shadow_layer", "v56_light_layer"), blendStep(k), tools(.DRAW, "v56_add_texture", "v64_kr_colorize", "v64_kr_smart_patch")))
        g.append(group(k, "select", "v64_tg_select", "v64_tg_select_s", "selection.pin.in.out", tools(.SELECT, "v43_select_rect", "v43_select_lasso", "v64_kr_select_ellipse", "v64_kr_select_polygon", "v64_kr_select_magnetic", "v64_kr_select_contiguous", "v64_kr_select_similar", "v43_eyedropper"), areaPaint(k), tools(.SELECT, "duplicate_selection", "v56_clip_cut", "v56_clip_copy", "v56_clip_paste", "hide_elements", "delete_selection")))
        g.append(group(k, "transform", "v64_tg_transform", "v64_tg_transform_s", "arrow.up.and.down.and.arrow.left.and.right", tools(.EDIT_PICK, "mode_move", "mode_rotate", "mode_scale", "mode_crop", "v56_transform", "v56_reflection", "v56_liquify", "mode_expand"), holdStep()))
        g.append(group(k, "color", "v64_tg_color", "v64_tg_color_s", "paintpalette", tools(.EDIT_PICK, "v64_gradient_tool", "v64_fx_open", "v56_color_adjust", "v56_pattern", "v56_object_menu", "v56_clone", "v56_opacity_mask")))
        g.append(group(k, "guides", "v64_tg_guides", "v64_tg_guides_s", "ruler", rulerSteps(), stencilStep(), tools(.ADD, "add_guide", "add_perspective"), tools(.DRAW, "v64_kr_measure", "v64_kr_reference")))
        g.append(group(k, "insert", "v64_tg_insert", "v64_tg_insert_s", "square.on.circle", tools(.ADD, "add_shape", "add_text", "add_model3d"), tools(.DRAW, "add_background")))
        g.append(on(TutorialV50.advanced(k), k, "trace"))
        g.append(on(artAi, k, "suggest"))
        return g
    }

    private static func vector() -> [TutorialGroup] {
        let k = CanvasKind.ART
        var g: [TutorialGroup] = []
        g.append(group(k, "example", "v64_tg_example_vec", "v64_tg_example_vec_s", "photo", artAdd.steps + saveStep()))
        g.append(group(k, "pens", "v64_tg_vector", "v64_tg_vector_s", "scribble.variable", tools(.DRAW, "v64_vt_pencil", "add_pen", "v64_at_ellipse", "v64_vt_circle", "v64_vt_curvature_circle", "brush_select", "brush_eraser"), quickStep(k), tools(.DRAW, "undo")))
        g.append(group(k, "nodes", "v64_tg_nodes", "v64_tg_nodes_s", "point.topleft.down.to.point.bottomright.curvepath", tools(.EDIT_PICK, "v64_vt_grp_reshape", "v64_vt_grp_path", "edit_nodes", "edit_lines"), only(TutorialV46.art.steps, "v46_tut_addmenu", "v46_tut_selmenu", "v46_tut_scale", "v46_tut_edit")))
        g.append(group(k, "color", "v64_tg_color", "v64_tg_color_s", "paintpalette", tools(.DRAW, "v64_brush_color", "fill_color"), tools(.EDIT_PICK, "v64_gradient_tool", "v64_fx_open", "v56_color_adjust", "v56_pattern", "v56_object_menu", "v56_clone", "v56_opacity_mask")))
        g.append(group(k, "layers", "v64_tg_layers", "v64_tg_layers_s", "square.3.layers.3d", tools(.DRAW, "v56_shadow_layer", "v56_light_layer"), blendStep(k), tools(.DRAW, "v56_add_texture", "v56_glitter_brush")))
        g.append(group(k, "select", "v64_tg_select", "v64_tg_select_s", "selection.pin.in.out", tools(.SELECT, "v43_select_rect", "v43_select_lasso", "v56_magic_wand", "v64_vt_poly_lasso", "v64_vt_enclose_lasso", "v43_eyedropper"), areaPaint(k), tools(.SELECT, "duplicate_selection", "v56_clip_cut", "v56_clip_copy", "v56_clip_paste", "hide_elements", "delete_selection")))
        g.append(group(k, "transform", "v64_tg_transform", "v64_tg_transform_s", "arrow.up.and.down.and.arrow.left.and.right", tools(.EDIT_PICK, "mode_move", "mode_rotate", "mode_scale", "mode_crop", "v56_transform", "v56_reflection", "mode_expand"), holdStep()))
        g.append(group(k, "guides", "v64_tg_guides", "v64_tg_guides_s", "ruler", rulerSteps(), stencilStep(), tools(.ADD, "add_guide", "add_perspective"), tools(.DRAW, "v53_struct_short", "v50_practice")))
        g.append(group(k, "insert", "v64_tg_insert", "v64_tg_insert_s", "square.on.circle", tools(.ADD, "add_shape", "add_text", "add_model3d"), tools(.DRAW, "add_background")))
        g.append(on(TutorialV50.advanced(k), k, "trace"))
        g.append(on(artAi, k, "suggest"))
        return g
    }

    private static func comic() -> [TutorialGroup] {
        let k = CanvasKind.COMIC
        let c40 = TutorialV40.comic.steps, c46 = TutorialV46.comic.steps
        var g: [TutorialGroup] = []
        g.append(group(k, "example", "v64_tg_example_comic", "v64_tg_example_comic_s", "book", comicPanels.steps + comicText.steps))
        g.append(group(k, "panels", "v64_tg_panels", "v64_tg_panels_s", "rectangle.split.2x2", only(c46, "v46_tut_tpl"), only(c46, "v46_tut_cover"), only(c40, "tut40_page_settings", "tut40_comic_export")))
        g.append(group(k, "cast", "v64_tg_cast", "v64_tg_cast_s", "person.2", only(c46, "v46_tut_tpl", "v46_tut_places", "v46_tut_chars"), tools(.ADD, "v42_add_objects"), []))
        g.append(group(k, "balloons", "v64_tg_balloon", "v64_tg_balloon_s", "bubble.left", only(c46, "v46_tut_tpl", "v46_tut_places", "v46_tut_chars", "v46_tut_balloons", "v46_tut_fx"), tools(.ADD, "add_text")))
        g.append(group(k, "tones", "v64_tg_tones", "v64_tg_tones_s", "circle.grid.3x3.fill", tools(.ADD, "v53_tones", "v53_patterns", "effects_tab_lines"), tools(.DRAW, "v56_shadow_layer", "v56_light_layer", "v56_add_texture"), blendStep(k)))
        g.append(group(k, "paint", "v64_tg_paint", "v64_tg_paint_s", "paintbrush", tools(.DRAW, "brush_select", "v63_color", "brush_eraser", "fill_color", "add_pen", "v56_glitter_brush", "undo"), tools(.EDIT_PICK, "tool_region_fill")))
        g.append(group(k, "select", "v64_tg_select", "v64_tg_select_s", "selection.pin.in.out", tools(.SELECT, "v43_select_rect", "v43_select_lasso", "v43_eyedropper"), areaPaint(k), tools(.SELECT, "duplicate_selection", "v56_clip_cut", "v56_clip_copy", "v56_clip_paste", "hide_elements", "delete_selection")))
        g.append(group(k, "transform", "v64_tg_transform", "v64_tg_transform_s", "arrow.up.and.down.and.arrow.left.and.right", tools(.EDIT_PICK, "mode_move", "mode_rotate", "mode_scale", "mode_crop", "edit_nodes", "edit_lines", "v56_transform", "v56_reflection", "v56_liquify", "v56_pattern", "v56_color_adjust", "mode_expand"), holdStep()))
        g.append(group(k, "guides", "v64_tg_guides", "v64_tg_guides_s", "ruler", rulerSteps(), stencilStep(), tools(.ADD, "add_guide", "add_perspective"), tools(.DRAW, "v53_struct_short")))
        g.append(group(k, "insert", "v64_tg_insert", "v64_tg_insert_s", "square.on.circle", tools(.ADD, "add_shape", "add_model3d"), tools(.DRAW, "add_background")))
        g.append(on(TutorialV50.advanced(k), k, "trace"))
        g.append(on(comicAi, k, "suggest"))
        return g
    }

    private static func notes() -> [TutorialGroup] {
        let k = CanvasKind.NOTES
        let n40 = TutorialV40.simpleNotes.steps, n46 = TutorialV46.simpleNotes.steps
        var g: [TutorialGroup] = []
        g.append(group(k, "example", "v64_tg_example_notes", "v64_tg_example_notes_s", "square.and.pencil", n40))
        g.append(group(k, "write", "v64_tg_write", "v64_tg_write_s", "pencil", noteTools("brush_select", "v63_color", "brush_eraser", "v53_quick_text", "add_text", "undo")))
        g.append(group(k, "lesson", "v64_tg_lesson", "v64_tg_lesson_s", "function", noteTools("add_formula"), only(TutorialV52.notesScience.steps, "v52_tut_calc", "v52_tut_calc_edit"), noteTools("v52_graph_short", "v52_table_short", "add_diagram")))
        g.append(group(k, "science", "v64_tg_science_t", "v64_tg_science_s", "atom", noteTools("add_shape"), only(TutorialV52.notesScience.steps, "v52_tut_molecule", "v52_tut_atom", "v52_tut_projectile"), n46))
        g.append(group(k, "pages", "v64_tg_pages", "v64_tg_pages_s", "book", only(n46, "v46_tut_panels"), noteTools("add_background"), only(n40, "tut40_sn_pages", "tut40_sn_pdf")))
        g.append(group(k, "select", "v64_tg_select", "v64_tg_select_s", "selection.pin.in.out", noteTools("v44_select_rect_simple", "mode_paint"), only(n40, "tut40_sn_diagram", "tut40_hold_simple")))
        g.append(group(k, "guides", "v64_tg_guides", "v64_tg_guides_s", "ruler", only(n40, "tut40_sn_ruler"), TutorialV50.kids.steps))
        g.append(group(k, "insert", "v64_tg_insert", "v64_tg_insert_s", "square.on.circle", noteTools("add_image", "add_model3d")))
        return g
    }

    /// v51 adım dizilerinden işlev grubu: sonraki her dizinin ilk adımı önce sayfayı temizler.
    private static func merge(_ id: String, _ kind: CanvasKind, _ title: String, _ summary: String, _ icon: String,
                              _ segments: [[TutorialStep]]) -> TutorialGroup {
        let parts = segments.filter { !$0.isEmpty }
        var steps: [TutorialStep] = []
        for (i, seg) in parts.enumerated() {
            if i == 0 { steps += seg } else { steps.append(cleared(seg[0])); steps += seg.dropFirst() }
        }
        return TutorialGroup(id: id, kind: kind, title: title, summary: summary, icon: icon, ai: steps.contains { $0.ai }, steps: steps)
    }

    /// Adımın gösteriminden önce sayfayı boşaltır (önceki adıma bağlı cetvel adımı sarılmaz).
    private static func cleared(_ step: TutorialStep) -> TutorialStep {
        if step.guide { return step }
        let demo = step.demo
        var s = step
        s.demo = { d in
            d.host.select([])
            d.host.setPaperGradient(nil)
            if !(d.host.tutorialCanvas()?.strokes.isEmpty ?? true) { d.host.mutate { _ in [] } }
            await demo?(d)
        }
        return s
    }

    /// Eğitimlerin sürümü: eğitimler yenilenince eski kullanıcılara eğitim listesi bir kez gösterilir.
    static let VERSION = 64

    // MARK: - ortak

    static let INK = "#2B2F4A"
    static let PENCIL_GREY = "#37474F"
    static let NOTE_INK = "#1C1B19"
    static let BALLPOINT = "#1E3A8A"
    static let COMIC_INK = "#111111"

    /// Kontrol noktalarından geçen kırık çizginin x'teki yüksekliği (oran).
    nonisolated static func yAt(_ points: [(Float, Float)], _ x: Float) -> Float {
        for i in 0..<(points.count - 1) {
            let (x0, y0) = points[i], (x1, y1) = points[i + 1]
            if x >= x0 && x <= x1 { return y0 + (y1 - y0) * ((x - x0) / max(x1 - x0, 1e-4)) }
        }
        return points[points.count - 1].1
    }

    /// Çemberin iki yayı (v38 çizgi önerisi örneği: iki çizgi, uçları birleşir).
    nonisolated static func arcs(_ c: P, _ r: Float, seed: Int64) -> [[P]] {
        let full = TutorialArt.roughCircle(c, r, seed: seed, overshoot: 1)
        let half = full.count / 2
        return [Array(full[0...half]), Array(full[(half + 2)...])]
    }

    /// Dört ayrı kenar (köşelerde küçük boşluk ve taşmayla; v38 çizgi önerisi köşeleri birleştirir).
    nonisolated static func sides(_ l: Float, _ t: Float, _ r: Float, _ b: Float, _ gap: Float) -> [[P]] {
        let pairs: [(P, P)] = [
            (P(l + gap, t), P(r - gap * 0.4, t + gap * 0.3)),
            (P(r + gap * 0.2, t + gap), P(r, b - gap * 0.6)),
            (P(r - gap, b + gap * 0.2), P(l + gap * 0.5, b)),
            (P(l - gap * 0.3, b - gap), P(l, t + gap * 0.7)),
        ]
        return pairs.enumerated().map { i, ab in TutorialArt.roughPoly([ab.0, ab.1], seed: 70 + Int64(i), closed: false, amp: gap * 0.25) }
    }

    nonisolated static func triangle(_ c: P, _ hw: Float, _ hh: Float) -> [P] { [P(c.x, c.y - hh), P(c.x + hw, c.y + hh), P(c.x - hw, c.y + hh)] }

    /// Kuş: iki kanat yayı.
    nonisolated static func bird(_ c: P, _ s: Float) -> [P] {
        TutorialArt.smooth([P(c.x - s, c.y + 0.1 * s), P(c.x - 0.55 * s, c.y - 0.38 * s), P(c.x, c.y + 0.12 * s),
                            P(c.x + 0.55 * s, c.y - 0.38 * s), P(c.x + s, c.y + 0.1 * s)], samples: 8)
    }

    // MARK: - Çizim: araçlar (gün batımı manzarası)

    static let ridge: [(Float, Float)] = [(0, 0.60), (0.10, 0.50), (0.18, 0.54), (0.30, 0.38), (0.40, 0.50), (0.50, 0.44), (0.62, 0.30),
                                          (0.74, 0.46), (0.86, 0.40), (1, 0.50)]
    static let hillLine: [(Float, Float)] = [(0, 0.74), (0.18, 0.68), (0.36, 0.72), (0.55, 0.66), (0.75, 0.71), (1, 0.66)]

    static let artBasics = TutorialGroup(
        id: "art_basics", kind: .ART, title: "tut_art_basics", summary: "tut_art_basics_text", icon: "paintbrush.pointed", ai: false,
        steps: [
            TutorialStep(TutorialAnchor.BRUSH, "tut_art_b1", "tut_art_b1_text") { d in
                let line = d.u * 0.0065
                await d.stroke(TutorialArt.smooth(TutorialArt.wobble(d.path(ridge), amp: d.u * 0.0018, seed: 1)), .INK_PEN, INK, line)
                await d.stroke(TutorialArt.smooth(d.path([(0.26, 0.43), (0.29, 0.405), (0.31, 0.44), (0.345, 0.41)])), .INK_PEN, INK, line * 0.7, speed: 0.8)
                await d.stroke(TutorialArt.smooth(d.path([(0.58, 0.355), (0.61, 0.335), (0.63, 0.37), (0.66, 0.345)])), .INK_PEN, INK, line * 0.7, speed: 0.8)
                await d.stroke(TutorialArt.smooth(TutorialArt.wobble(d.path(hillLine), amp: d.u * 0.0015, seed: 2)), .INK_PEN, INK, line)
            },
            TutorialStep(TutorialAnchor.BRUSH_SETTINGS, "tut_art_b2", "tut_art_b2_text") { d in
                // Geniş, yarı saydam marker: dağlar ve tepeler açıktan koyuya katman katman
                let mountain = ["#A595DA", "#9483CF", "#8371C4", "#715FB6", "#624FA6", "#544394", "#473881", "#3B2F6E", "#30275D"]
                for (i, color) in mountain.enumerated() {
                    let dd = 0.02 + Float(i) * 0.034
                    let pts: [(Float, Float)] = (0...24).map { k in let x = Float(k) / 24; return (x, min(yAt(ridge, x) + dd, yAt(hillLine, x) - 0.004)) }
                    await d.stroke(TutorialArt.smooth(d.path(pts), samples: 4), .MARKER, color, d.u * 0.056, opacity: 0.5, speed: 2.6, taper: false)
                }
                let hills = ["#8FD49A", "#78C487", "#62B275", "#4FA165", "#418F58", "#357D4C", "#2B6B41", "#235B38", "#1C4C2F", "#173F28"]
                for (i, color) in hills.enumerated() {
                    let dd = 0.018 + Float(i) * 0.036
                    let pts: [(Float, Float)] = (0...24).map { k in let x = Float(k) / 24; return (x, min(yAt(hillLine, x) + dd, 0.985)) }
                    await d.stroke(TutorialArt.smooth(d.path(pts), samples: 4), .MARKER, color, d.u * 0.07, opacity: 0.58, speed: 2.6, taper: false)
                }
            },
            TutorialStep(TutorialAnchor.FILL, "tut_art_b3", "tut40_art_b3_text") { d in
                await d.tap(d.p(0.5, 0.14))
                d.host.setPaperGradient(GradientSpec(colors: ["#2E2A6B", "#C2457A", "#FFB066"], angle: 90))
                await d.pause(500)
            },
            TutorialStep(TutorialAnchor.ERASER, "tut_art_b4", "tut_art_b4_text") { d in
                let river = TutorialArt.smooth(d.path([(0.54, 0.665), (0.5, 0.74), (0.56, 0.82), (0.47, 0.91), (0.51, 1)]), samples: 10)
                await d.stroke(river, .ERASER, "#000000", d.u * 0.032, speed: 0.8, taper: false)
            },
            TutorialStep(TutorialAnchor.PEN, "tut_art_b5", "tut_art_b5_text") { d in
                await d.stroke(bird(d.p(0.2, 0.2), d.u * 0.035), .INK_PEN, INK, d.u * 0.005, speed: 0.6)
                await d.stroke(bird(d.p(0.29, 0.15), d.u * 0.026), .INK_PEN, INK, d.u * 0.0045, speed: 0.6)
                await d.stroke(bird(d.p(0.35, 0.23), d.u * 0.02), .INK_PEN, INK, d.u * 0.004, speed: 0.6)
            },
            TutorialStep(TutorialAnchor.UNDO, "tut_art_b6", "tut_art_b6_text") { d in
                await d.undoRedo()
            },
            TutorialStep(TutorialAnchor.LAYERS, "tut_art_b7", "tut_art_b7_text") { d in
                await d.tapAnchor(TutorialAnchor.LAYERS)
            },
        ])

    // MARK: - Çizim: şekil, yazı, düzenleme (vektör manzara)

    static let artAdd = TutorialGroup(
        id: "art_add", kind: .ART, title: "tut_art_add", summary: "tut_art_add_text", icon: "square.on.circle", ai: false,
        steps: [
            TutorialStep(TutorialAnchor.mode(.ADD), "tut_art_a1", "tut_art_a1_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.mode(.ADD))
            },
            TutorialStep(TutorialAnchor.add("shape"), "tut_art_a2", "tut_art_a2_text", mode: .ADD) { d in
                d.host.setPaperGradient(GradientSpec(colors: ["#4B3A8C", "#C8578E", "#FF9F7A", "#FFD39A"], angle: 90))
                await d.tapAnchor(TutorialAnchor.add("shape"))
                let w = d.u * 0.003
                await d.drag(d.p(0.38, 0.22), d.p(0.62, 0.46)) { a, b in
                    tutList(TutorialArt.shape("CIRCLE", a, b, tutShapeStyle("#FFB74D", w, fill: "#FFB74D",
                                                                           gradient: GradientSpec(colors: ["#FFF3B0", "#FFB74D", "#FF7043"]))))
                }
                // Dağlar: gradyanlı üçgenler ve tepelerinde aynı açıyla kar
                let back = GradientSpec(colors: ["#A897DD", "#6A58AE", "#3E3275"])
                let front = GradientSpec(colors: ["#8B78CC", "#4F3F93", "#2B2358"])
                let peaks: [(P, P, GradientSpec)] = [(P(-0.05, 0.36), P(0.55, 0.78), back), (P(0.30, 0.27), P(0.98, 0.78), front),
                                                     (P(0.70, 0.42), P(1.12, 0.78), back)]
                for (tl, br, g) in peaks {
                    await d.drag(d.p(tl.x, tl.y), d.p(br.x, br.y), durationMs: 420) { a, b2 in
                        tutList(TutorialArt.shape("TRIANGLE", a, b2, tutShapeStyle("#3A2F6B", w, fill: g.colors[1], gradient: g)))
                    }
                    let cx = (tl.x + br.x) / 2, hw = (br.x - tl.x) / 2, hh = br.y - tl.y
                    await d.place(nil, tutList(TutorialArt.shape("TRIANGLE", d.p(cx - hw * 0.24, tl.y), d.p(cx + hw * 0.24, tl.y + hh * 0.24),
                                                                 tutShapeStyle("#FFFFFF", w * 0.5, fill: "#F7F4FF"))))
                }
                // Tepeler: gradyanlı elipsler
                await d.drag(d.p(-0.25, 0.66), d.p(0.75, 1.3), durationMs: 450) { a, b2 in
                    tutList(TutorialArt.shape("ELLIPSE", a, b2, tutShapeStyle("#2E6B45", w, fill: "#5FAE6E",
                                                                             gradient: GradientSpec(colors: ["#9BDBA0", "#4E9E63", "#2A6A43"]))))
                }
                await d.drag(d.p(0.25, 0.7), d.p(1.3, 1.32), durationMs: 450) { a, b2 in
                    tutList(TutorialArt.shape("ELLIPSE", a, b2, tutShapeStyle("#24563A", w, fill: "#3E8E5A",
                                                                             gradient: GradientSpec(colors: ["#7CC98A", "#3E8E5A", "#1F4D33"]))))
                }
                await d.drag(d.p(0.06, 0.10), d.p(0.32, 0.22), durationMs: 450) { a, b in
                    tutList(TutorialArt.shape("CLOUD", a, b, tutShapeStyle("#FFFFFF", w, fill: "#FFFFFF", fillOpacity: 0.85)))
                }
                await d.drag(d.p(0.66, 0.14), d.p(0.86, 0.23), durationMs: 450) { a, b in
                    tutList(TutorialArt.shape("CLOUD", a, b, tutShapeStyle("#FFFFFF", w, fill: "#FFFFFF", fillOpacity: 0.7)))
                }
                await d.drag(d.p(0.10, 0.70), d.p(0.19, 0.92), durationMs: 380) { a, b in
                    tutList(TutorialArt.shape("PINE", a, b, tutShapeStyle("#16382A", w, fill: "#1F4D3A")))
                }
                await d.drag(d.p(0.80, 0.68), d.p(0.90, 0.90), durationMs: 380) { a, b in
                    tutList(TutorialArt.shape("PINE", a, b, tutShapeStyle("#16382A", w, fill: "#1F4D3A")))
                }
                await d.drag(d.p(0.42, 0.16), d.p(0.50, 0.20), durationMs: 300) { a, b in
                    tutList(TutorialArt.shape("BIRD", a, b, tutShapeStyle(INK, w * 1.4)))
                }
            },
            TutorialStep(TutorialAnchor.add("text"), "tut_art_a3", "tut_art_a3_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.add("text"))
                let size = d.u * 0.075
                await d.place(d.p(0.08, 0.05), [TutorialArt.text(I18n.tr("Gün Batımı"), d.w * 0.06, d.h * 0.035, size, "#FFFFFF", font: .PLAYFAIR, bold: true)])
                await d.pause(300)
            },
            TutorialStep(TutorialAnchor.mode(.SELECT), "tut_art_a4", "tut_art_a4_text", mode: .SELECT) { d in
                guard let sun = d.firstShape("CIRCLE") else { return }
                await d.tap(d.p(0.5, 0.34))
                d.host.select([sun.id])
                await d.pause(600)
            },
            TutorialStep(TutorialAnchor.mode(.EDIT_PICK), "tut_art_a5", "tut40_art_a5_text", mode: .MOVE) { d in
                guard let sun = d.firstShape("CIRCLE") else { return }
                d.host.select([sun.id])
                let total = d.h * 0.14
                let n = d.fast ? 1 : 24
                for _ in 0..<n { d.host.moveSelected(0, total / Float(n)); await d.pause(30) }
                await d.pause(300)
            },
            TutorialStep(TutorialAnchor.mode(.EDIT_PICK), "tut_art_a6", "tut_art_a6_text", mode: .EDIT_PICK) { d in
                guard let sun = d.firstShape("CIRCLE") else { return }
                d.host.select([sun.id])
                let n = d.fast ? 1 : 16
                let step = Float(pow(1.3, 1.0 / Double(n)))
                for _ in 0..<n { d.host.scaleSelected(step); await d.pause(35) }
                await d.pause(300)
            },
        ])

    // MARK: - Çizim: yapay zekâ

    static let artAi = TutorialGroup(
        id: "art_ai", kind: .ART, title: "tut_art_ai", summary: "tut40_art_ai_text", icon: "sparkles", ai: true,
        steps: [
            TutorialStep(TutorialAnchor.MORE, "tut_ai_more", "tut_ai_more_text_v38", ai: true) { d in
                await d.tapAnchor(TutorialAnchor.MORE)
            },
            TutorialStep(TutorialAnchor.CANVAS, "tut_art_ai2_v38", "tut40_art_ai2_text", ai: true) { d in
                await d.aiStrokes(arcs(d.p(0.78, 0.2), d.u * 0.085, seed: 7), .PENCIL, PENCIL_GREY, d.u * 0.005)
            },
            TutorialStep(TutorialAnchor.CANVAS, "tut_art_ai3", "tut_art_ai3_text_v38", ai: true) { d in
                await d.aiTemplate("yapi.ev.besik", d.p(0.3, 0.58), d.u * 0.32, .PENCIL, PENCIL_GREY, d.u * 0.005, seed: 21)
            },
            TutorialStep(TutorialAnchor.CANVAS, "tut_lines_v38", "tut_art_ai4_text_v38", ai: true) { d in
                let hw = d.w * 0.055, hh = d.h * 0.075
                let trees = [d.p(0.70, 0.76), d.p(0.80, 0.74), d.p(0.90, 0.77)].enumerated().map { i, c in
                    TutorialArt.roughPoly(triangle(c, hw, hh), seed: 40 + Int64(i), amp: d.u * 0.004)
                }
                await d.aiStrokes(trees, .PENCIL, "#2E5E3E", d.u * 0.005)
            },
            // v39 tek ama büyük çizgiye de öneri gelir
            TutorialStep(TutorialAnchor.CANVAS, "tut40_single", "tut40_single_text", ai: true) { d in
                await d.aiSingle(d.p(0.5, 0.24), d.u * 0.15, .PENCIL, "#E07A1F", d.u * 0.005, seed: 31)
            },
            TutorialStep(TutorialAnchor.mode(.SELECT), "tut_ai_select", "tut_ai_select_text_v38", ai: true),
        ])

    // MARK: - Not alma: yazı ve kalemler (fizik notu)

    // MARK: - Çizgi roman

    static let comicPanels = TutorialGroup(
        id: "comic_panels", kind: .COMIC, title: "tut_comic_panels", summary: "tut_comic_panels_text", icon: "rectangle.split.3x3", ai: false,
        steps: [
            TutorialStep(TutorialAnchor.mode(.ADD), "tut_comic_p1", "tut40_comic_p1_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.mode(.ADD))
            },
            // v37 panel düzenleri Şablonlar'da
            TutorialStep(TutorialAnchor.add("templates"), "tut_comic_p2", "tut_comic_p2_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.add("templates"))
                for s in d.panels("big_top") { await d.place(nil, [s]); await d.pause(260) }
            },
            TutorialStep(TutorialAnchor.BRUSH, "tut_comic_p3", "tut_comic_p3_text") { d in
                let top = d.panelRects("big_top").first ?? FRect(0, 0, d.w, d.h * 0.5)
                await d.hero(P(top.center.x, top.center.y + top.height * 0.04), top.height * 0.26)
            },
            TutorialStep(TutorialAnchor.add("effects"), "tut_comic_p4", "tut_comic_p4_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.add("effects"))
                guard let top = d.panelRects("big_top").first else { return }
                let inner = top.deflate(d.u * 0.012)
                await d.place(nil, d.host.comicLines(.FOCUS, density: 0.7, area: inner, ink: COMIC_INK))
                await d.pause(300)
            },
        ])

    static let comicText = TutorialGroup(
        id: "comic_text", kind: .COMIC, title: "tut_comic_text", summary: "tut_comic_text_text", icon: "bubble.left", ai: false,
        steps: [
            TutorialStep(TutorialAnchor.add("balloon"), "tut_comic_t1", "tut_comic_t1_text", mode: .ADD) { d in
                // Sahne: paneller ve kahraman hazır gelir
                if d.strokes.isEmpty {
                    d.host.commitElements(d.panels("big_top"))
                    if let top = d.panelRects("big_top").first {
                        let wasFast = d.fast
                        await d.hero(P(top.center.x - top.width * 0.12, top.center.y + top.height * 0.04), top.height * 0.24)
                        if !wasFast { await d.pause(200) }
                    }
                }
                await d.tapAnchor(TutorialAnchor.add("balloon"))
                let top = d.panelRects("big_top").first ?? FRect(0, 0, d.w, d.h * 0.5)
                let at = P(top.left + top.width * 0.74, top.top + top.height * 0.24)
                await d.place(at, tutList(d.host.balloon(.SPEECH, speakers: 1, center: at, text: I18n.tr("Bu şehir güvende!"))))
                await d.pause(300)
            },
            TutorialStep(TutorialAnchor.add("effects"), "tut_comic_t2", "tut_comic_t2_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.add("effects"))
                let top = d.panelRects("big_top").first ?? FRect(0, 0, d.w, d.h * 0.5)
                let at = P(top.left + top.width * 0.78, top.top + top.height * 0.72)
                let preset = ComicSfx.presets.first { $0.text == "POW!" } ?? ComicSfx.presets[0]
                await d.place(at, tutList(d.host.sfx(preset, center: at, size: d.u * 0.11)))
                await d.pause(300)
            },
            TutorialStep(TutorialAnchor.add("balloon"), "tut_comic_t3", "tut_comic_t3_text", mode: .ADD) { d in
                await d.tapAnchor(TutorialAnchor.add("balloon"))
                let rects = d.panelRects("big_top")
                let second = rects.count > 1 ? rects[1] : FRect(0, d.h * 0.6, d.w * 0.5, d.h)
                let at = P(second.center.x, second.top + second.height * 0.2)
                await d.place(at, tutList(d.host.balloon(.NARRATION, speakers: 0, center: at, text: I18n.tr("Bir gece, şehrin üstünde…"))))
                await d.pause(300)
            },
        ])

    static let comicAi = TutorialGroup(
        id: "comic_ai", kind: .COMIC, title: "tut_comic_ai", summary: "tut40_comic_ai_text", icon: "sparkles", ai: true,
        steps: [
            TutorialStep(TutorialAnchor.CANVAS, "tut_comic_ai1", "tut_comic_ai1_text", ai: true) { d in
                await d.aiTemplate("roman.konusma", d.p(0.5, 0.2), d.u * 0.36, .INK_PEN, COMIC_INK, d.u * 0.005, seed: 4)
            },
            TutorialStep(TutorialAnchor.CANVAS, "tut_comic_ai2", "tut_comic_ai2_text", ai: true) { d in
                await d.aiTemplate("yuz.ifade.gulen", d.p(0.3, 0.55), d.u * 0.3, .INK_PEN, COMIC_INK, d.u * 0.005, seed: 5)
            },
            TutorialStep(TutorialAnchor.CANVAS, "tut_lines_v38", "tut_comic_ai3_text_v38", ai: true) { d in
                let r = d.u * 0.05
                let y = d.h * 0.55
                let bubbles = [d.w * 0.64, d.w * 0.64 + r * 1.7, d.w * 0.64 + r * 3.4].enumerated().map { i, x in
                    TutorialArt.roughCircle(P(x, y - Float(i) * r * 0.6), r * (1 - Float(i) * 0.12), seed: 60 + Int64(i))
                }
                await d.aiStrokes(bubbles, .INK_PEN, "#29B6F6", d.u * 0.005)
            },
            TutorialStep(TutorialAnchor.CANVAS, "tut40_single", "tut40_single_text", ai: true) { d in
                await d.aiSingle(P(d.w * 0.5, d.h * 0.84), d.u * 0.14, .INK_PEN, COMIC_INK, d.u * 0.005, seed: 33)
            },
            TutorialStep(TutorialAnchor.MORE, "tut_ai_more", "tut_ai_more_text_v38", ai: true) { d in
                await d.tapAnchor(TutorialAnchor.MORE)
            },
        ])
}

/// Boş olmayan elemanı tek elemanlı listeye çevirir (Kotlin `listOfNotNull`).
func tutList(_ s: Stroke?) -> [Stroke] { s.map { [$0] } ?? [] }

// MARK: - Senaryoların ortak gösterimleri

extension TutorialDemo {
    var strokes: [Stroke] { host.tutorialCanvas()?.strokes ?? [] }
    func firstShape(_ kind: String) -> Stroke? { strokes.first { $0.shape?.kind == kind } }
    func firstOf(_ type: BrushType) -> Stroke? { strokes.first { $0.brushType == type } }
    func path(_ points: [(Float, Float)]) -> [P] { points.map { p($0.0, $0.1) } }

    /// Geri al ve yinele düğmelerine dokunulur.
    func undoRedo() async {
        await tapAnchor(TutorialAnchor.UNDO)
        host.undo()
        await pause(700)
        await tapAnchor(TutorialAnchor.REDO)
        host.redo()
        await pause(400)
    }

    /// Çizimin düzgün geometrisi (öneri gelmediyse).
    func fixStroke(_ s: Stroke) {
        guard let f = host.fit(s) else { return }
        host.mutate { list in list.map { var x = $0; if x.id == s.id { x.points = f.points }; return x } }
    }

    /// v38 birden çok çizgi: çizgi önerisi (her çizgi düzgün haline, yakın uçlar birleşir; tek düğmeyle hepsi). Öneri
    /// gelmezse her çizgi kendi düzgün geometrisine.
    func aiStrokes(_ paths: [[P]], _ brush: BrushType, _ color: String, _ width: Float, speed: Float = 1.8) async {
        var drawn: [Stroke] = []
        for s in paths { let made = await stroke(s, brush, color, width, suggest: true, speed: speed); drawn.append(made) }
        let ids = Set(drawn.map(\.id))
        await aiLines("tut_hint_lines", accept: { sug in sug.strokeIds.count >= 2 && sug.strokeIds.allSatisfy { ids.contains($0) } },
                      fallback: { for s in drawn { fixStroke(s) } })
    }

    /// v39 tek ama büyük çizgi (elle çizilmiş çember): tek çizgi önerisi; gelmezse çizgi kendi düzgün geometrisine.
    func aiSingle(_ c: P, _ r: Float, _ brush: BrushType, _ color: String, _ width: Float, seed: Int64) async {
        let drawn = await stroke(TutorialArt.roughCircle(c, r, seed: seed), brush, color, width, suggest: true, speed: 1.4)
        await aiLines("tut40_hint_single", accept: { $0.strokeIds.contains(drawn.id) }, fallback: { fixStroke(drawn) })
    }

    /// Birkaç çizgiyle çizilen nesne: şablon önerisi ([key]); gelmezse şablonun düzgün çizgileri konur.
    func aiTemplate(_ key: String, _ center: P, _ size: Float, _ brush: BrushType, _ color: String, _ width: Float, seed: Int64) async {
        var drawn: [Stroke] = []
        for s in TutorialArt.handDrawnTemplate(key, center, size, seed: seed) {
            let made = await stroke(s, brush, color, width, suggest: true, speed: 1.6)
            drawn.append(made)
        }
        guard let base = drawn.first else { return }
        let ids = Set(drawn.map(\.id))
        let host = self.host
        await aiShape("tut_hint_template",
                      accept: { sug in sug.templates.contains { $0.key == key } },
                      apply: { sug in host.acceptTemplate(sug.templates.firstIndex { $0.key == key } ?? 0) },
                      fallback: {
                          let clean = TutorialArt.cleanTemplate(key, center, size)
                          let group = UUID().uuidString
                          let made: [Stroke] = clean.map { pts in
                              var s = base
                              s.id = UUID().uuidString; s.points = pts.map { StrokePoint($0.x, $0.y) }; s.groupId = group
                              return s
                          }
                          host.mutate { list in list.filter { !ids.contains($0.id) } + made }
                      })
    }

    /// Panel düzeninin kareleri (tuval koordinatı).
    func panelRects(_ layoutId: String) -> [FRect] {
        guard let layout = ComicPanels.byId(layoutId) else { return [] }
        return ComicPanels.rects(layout, w, h).map { FRect($0[0], $0[1], $0[2], $0[3]) }
    }

    func panels(_ layoutId: String) -> [Stroke] {
        let line = min(max(u * 0.006, 2), 14)
        return panelRects(layoutId).compactMap { r in
            TutorialArt.shape("RECTANGLE", r.topLeft, r.bottomRight, tutShapeStyle(TutorialScripts.COMIC_INK, line, fill: "#FFFFFF"))
        }
    }

    /// Kahraman (pelerinli, yumruğu havada) — mürekkep kalemiyle.
    func hero(_ c: P, _ s: Float) async {
        let ink = TutorialScripts.COMIC_INK
        let wl = u * 0.006
        func o(_ x: Float, _ y: Float) -> P { P(c.x + x * s, c.y + y * s) }
        func circle(_ cx: Float, _ cy: Float, _ rx: Float, _ ry: Float, _ n: Int = 40) -> [P] {
            (0...n).map { i in
                let a = Float(i) / Float(n) * 2 * Float.pi - Float.pi / 2
                return o(cx + rx * cosf(a), cy + ry * sinf(a))
            }
        }
        // Pelerin (arkada)
        await stroke(TutorialArt.smooth([o(-0.35, -0.25), o(-0.75, 0.55), o(-0.95, 1.25), o(-0.3, 1.05), o(0.25, 1.2), o(0.75, 1.1),
                                         o(0.42, 0.4), o(0.35, -0.25)]), .INK_PEN, "#C62828", wl * 1.1)
        // Baş, saç, gözler, ağız
        await stroke(circle(0, -0.75, 0.42, 0.46), .INK_PEN, ink, wl)
        await stroke(TutorialArt.smooth([o(-0.43, -0.82), o(-0.4, -1.1), o(-0.26, -1.0), o(-0.17, -1.24), o(-0.05, -1.04), o(0.06, -1.28),
                                         o(0.17, -1.05), o(0.3, -1.2), o(0.34, -1.0), o(0.45, -1.06), o(0.43, -0.8)], samples: 5),
                     .INK_PEN, ink, wl, speed: 0.9)
        await stroke(circle(-0.16, -0.78, 0.07, 0.1, 16), .INK_PEN, ink, wl * 0.9, speed: 0.6)
        await stroke(circle(0.16, -0.78, 0.07, 0.1, 16), .INK_PEN, ink, wl * 0.9, speed: 0.6)
        await stroke(TutorialArt.smooth([o(-0.18, -0.55), o(0, -0.45), o(0.18, -0.55)], samples: 8), .INK_PEN, ink, wl, speed: 0.6)
        // Gövde ve göğüs amblemi
        await stroke([o(-0.3, -0.3), o(-0.34, 0.55), o(0.34, 0.55), o(0.3, -0.3), o(-0.3, -0.3)], .INK_PEN, ink, wl)
        await stroke([o(0, -0.12), o(0.13, 0.08), o(0, 0.28), o(-0.13, 0.08), o(0, -0.12)], .INK_PEN, "#FBC02D", wl * 1.2, speed: 0.7)
        // Kollar: sağ yumruk havada, sol bel
        await stroke(TutorialArt.smooth([o(0.3, -0.25), o(0.55, -0.7), o(0.62, -1.1)], samples: 6), .INK_PEN, ink, wl)
        await stroke(circle(0.63, -1.2, 0.1, 0.1, 16), .INK_PEN, ink, wl, speed: 0.6)
        await stroke(TutorialArt.smooth([o(-0.3, -0.25), o(-0.58, 0.1), o(-0.32, 0.35)], samples: 6), .INK_PEN, ink, wl)
        // Bacaklar
        await stroke([o(-0.2, 0.55), o(-0.28, 1.25), o(-0.42, 1.3)], .INK_PEN, ink, wl)
        await stroke([o(0.2, 0.55), o(0.28, 1.25), o(0.42, 1.3)], .INK_PEN, ink, wl)
    }
}
