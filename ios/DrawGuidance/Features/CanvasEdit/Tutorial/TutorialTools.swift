import Foundation

/// Araç araç eğitim adımları (Android `TutorialTools`): adımın adı ve açıklaması düğmenin kendi adı ve açıklamasıdır;
/// vurgu düğmeyi ekranda yazan adından bulur (`TutorialAnchor.tool`). Web sitesindeki belgeler de aynı metinlerden
/// üretilir. Gösterimler her adımda kendi küçük sahnesini kurar.
@MainActor
enum TutorialTools {
    private static let INK = "#2B2F4A", SUN = "#FFB74D", PINE = "#2E7D5B", SKY = "#4FC3F7", ROSE = "#E05C7E"

    /// Sahnenin türü: çizim ve çizgi romanda manzara, notta sade şekiller.
    enum Kind { case DRAWING, NOTES }

    /// Düğmenin adı → açıklaması (Android `ToolDescriptions` ile aynı eşleşme).
    static let HELP: [String: String] = [
        "brush_select": "help_brush_select", "v64_brush_color": "v64_help_brush_color", "brush_eraser": "help_brush_eraser",
        "fill_color": "help_fill_color", "v64_at_dynamic": "v64_at_dynamic_hint", "v56_glitter_brush": "v56_help_glitter_brush",
        "undo": "help_undo", "v64_at_line": "v64_help_at_line", "v64_at_ellipse": "v64_help_at_ellipse",
        "v64_at_rect": "v64_help_at_rect", "v64_at_polygon": "v64_help_at_polygon", "v64_at_polyline": "v64_help_at_polyline",
        "v64_at_bezier": "v64_help_at_bezier", "v64_at_freehand": "v64_help_at_freehand", "add_pen": "help_add_pen",
        "v64_layer_add_paint": "v64_help_kr_paint_layer", "v56_shadow_layer": "v56_help_shadow_layer", "v56_light_layer": "v56_help_light_layer",
        "v56_add_texture": "v56_help_add_texture", "v64_kr_colorize": "v64_help_kr_colorize", "v64_kr_smart_patch": "v64_help_kr_smart_patch",
        "v43_select_rect": "v43_help_select_rect", "v43_select_lasso": "v43_help_select_lasso", "v64_kr_select_ellipse": "v64_help_kr_sel_ellipse",
        "v64_kr_select_polygon": "v64_help_kr_sel_polygon", "v64_kr_select_magnetic": "v64_help_kr_sel_magnetic", "v64_kr_select_contiguous": "v64_help_kr_sel_contiguous",
        "v64_kr_select_similar": "v64_help_kr_sel_similar", "v43_eyedropper": "v43_help_eyedropper", "duplicate_selection": "help_duplicate_selection",
        "v56_clip_cut": "v56_help_clip_cut", "v56_clip_copy": "v56_help_clip_copy", "v56_clip_paste": "v56_help_paste",
        "hide_elements": "help_hide_elements", "delete_selection": "help_delete_selection", "mode_move": "help_mode_move",
        "mode_rotate": "help_mode_rotate", "mode_scale": "help_mode_scale", "mode_crop": "help_crop",
        "v56_transform": "v56_help_transform", "v56_reflection": "v56_help_reflection", "v56_liquify": "v56_help_liquify",
        "mode_expand": "help_mode_expand", "v64_gradient_tool": "v64_help_gradient", "v64_fx_open": "v64_help_fx_open",
        "v56_color_adjust": "v56_help_color_adjust", "v56_pattern": "v56_help_pattern", "v56_object_menu": "v56_help_object_menu",
        "v56_clone": "v56_help_clone", "v56_opacity_mask": "v56_help_opacity_mask", "add_guide": "help_add_guide",
        "add_perspective": "help_add_perspective", "v64_kr_measure": "v64_help_kr_measure", "v64_kr_reference": "v64_help_kr_reference",
        "add_shape": "help_add_shape", "add_text": "help_add_text", "add_model3d": "help_add_model3d",
        "add_background": "help_add_background", "v64_vt_pencil": "v64_vt_hint_pencil", "v64_vt_circle": "v64_help_vt_circle",
        "v64_vt_curvature_circle": "v64_vt_hint_circle", "v64_vt_grp_reshape": "v64_help_vt_reshape", "v64_vt_grp_path": "v64_help_vt_path",
        "edit_nodes": "help_edit_nodes", "edit_lines": "help_edit_lines", "v56_magic_wand": "v56_help_magic_wand",
        "v64_vt_poly_lasso": "v64_vt_hint_poly", "v64_vt_enclose_lasso": "v64_vt_hint_enclose", "v53_struct_short": "v53_help_structure",
        "v50_practice": "v50_help_practice", "v42_add_objects": "v42_help_add_objects", "v43_harmonize": "v43_help_harmonize",
        "v43_place": "v43_help_place", "v53_tones": "v53_help_tones", "v53_patterns": "v53_help_patterns",
        "effects_tab_lines": "v53_help_lines", "v63_color": "v64_help_brush_color", "tool_region_fill": "help_tool_region_fill",
        "v53_quick_text": "v53_help_quick_text", "add_formula": "help_add_formula", "v52_graph_short": "v64_help_add_graph",
        "v52_table_short": "v52_help_table", "add_diagram": "help_add_diagram", "v44_select_rect_simple": "v43_help_select_rect",
        "mode_paint": "help_mode_paint", "add_image": "help_add_image",
    ]

    static func step(_ name: String, _ mode: EditMode? = nil, _ kind: Kind = .DRAWING) -> TutorialStep {
        let anchor = anchorOf(name, kind)
        return TutorialStep(anchor, name, HELP[name] ?? name, mode: mode) { d in
            fresh(d)
            if SELECTION_TOOLS.contains(name) {
                await scene(d, kind); await d.pause(250); await d.tapAnchor(anchor); await selection(d, name)
            } else if EDIT_TOOLS.contains(name) {
                await scene(d, kind); let s = pick(d); await d.pause(250); await d.tapAnchor(anchor); await edit(d, name, s)
            } else {
                await d.tapAnchor(anchor); await create(d, name, kind)
            }
            await d.pause(350)
        }
    }

    /// Not almanın tek menüsündeki düğmeler kimlikleriyle bulunur; ötekiler ekrandaki adlarıyla.
    private static func anchorOf(_ name: String, _ kind: Kind) -> String {
        if name == "undo" { return TutorialAnchor.UNDO }
        if kind == .NOTES { return TutorialAnchor.simple(NOTE_IDS[name] ?? name) }
        switch name {
        // iOS'ta boya katmanı Katmanlar panelinden, perspektif çizgileri kılavuz penceresinden açılır
        case "v64_layer_add_paint": return TutorialAnchor.LAYERS
        case "add_perspective": return TutorialAnchor.add("guide")
        case "add_image": return TutorialAnchor.add("image")
        case "brush_select": return TutorialAnchor.BRUSH
        case "brush_eraser": return TutorialAnchor.ERASER
        case "add_pen": return TutorialAnchor.PEN
        case "fill_color": return TutorialAnchor.FILL
        case "add_background": return TutorialAnchor.BACKGROUND
        case "edit_nodes": return TutorialAnchor.tool("tool_nodes")
        case "edit_lines": return TutorialAnchor.tool("tool_lines")
        default: return TutorialAnchor.tool(name)
        }
    }

    private static let NOTE_IDS: [String: String] = [
        "brush_select": "brush", "v63_color": "color", "brush_eraser": "eraser", "v53_quick_text": "textbox", "add_text": "text", "add_formula": "formula",
        "v52_graph_short": "graph", "v52_table_short": "table", "add_diagram": "diagram", "add_shape": "shape", "add_background": "background",
        "add_image": "image", "add_model3d": "model3d", "v44_select_rect_simple": "rect_select", "mode_paint": "paint",
    ]

    // MARK: - sahne

    private static func strokes(_ d: TutorialDemo) -> [Stroke] { d.host.tutorialCanvas()?.strokes ?? [] }

    private static func fresh(_ d: TutorialDemo) {
        d.host.select([])
        d.host.setPaperGradient(nil)
        if !strokes(d).isEmpty { d.host.mutate { _ in [] } }
    }

    private static func shape(_ d: TutorialDemo, _ kind: String, _ l: Float, _ t: Float, _ r: Float, _ b: Float, _ line: String, _ fill: String?, _ colors: [String] = []) -> Stroke? {
        TutorialArt.shape(kind, d.p(l, t), d.p(r, b), tutShapeStyle(line, d.u * 0.004, fill: fill, gradient: colors.isEmpty ? nil : GradientSpec(colors: colors, angle: 90)))
    }

    private static func scene(_ d: TutorialDemo, _ kind: Kind) async {
        let items: [Stroke?] = kind == .NOTES ? [
            shape(d, "CIRCLE", 0.16, 0.2, 0.42, 0.4, "#1E3A8A", "#DBEAFE"),
            shape(d, "TRIANGLE", 0.54, 0.2, 0.84, 0.4, "#B45309", "#FEF3C7"),
            shape(d, "ROUNDED_RECT", 0.3, 0.5, 0.7, 0.66, "#047857", "#D1FAE5"),
        ] : [
            shape(d, "ELLIPSE", -0.2, 0.66, 0.9, 1.2, "#3C7A4E", "#7CC98A", ["#A7E0AE", "#3E8E5A"]),
            shape(d, "CIRCLE", 0.56, 0.14, 0.84, 0.36, SUN, SUN, ["#FFF3B0", "#FF9F43"]),
            shape(d, "CLOUD", 0.1, 0.14, 0.42, 0.28, "#90A4AE", "#FFFFFF"),
            shape(d, "PINE", 0.14, 0.46, 0.34, 0.82, "#16382A", PINE),
            shape(d, "PINE", 0.4, 0.52, 0.56, 0.82, "#16382A", PINE),
        ]
        await d.place(nil, items.compactMap { $0 })
    }

    private static func pick(_ d: TutorialDemo) -> Stroke? { let l = strokes(d); return l.first { $0.shape?.kind == "CIRCLE" } ?? l.last }

    nonisolated private static func box(_ s: Stroke) -> FRect {
        guard let f = s.points.first else { return .zero }
        var r = FRect(f.x, f.y, f.x, f.y)
        for p in s.points { r.left = min(r.left, p.x); r.top = min(r.top, p.y); r.right = max(r.right, p.x); r.bottom = max(r.bottom, p.y) }
        return r
    }

    nonisolated private static func box(_ l: [Stroke]) -> FRect {
        guard let f = l.first else { return .zero }
        return l.dropFirst().reduce(box(f)) { a, s in let b = box(s); return FRect(min(a.left, b.left), min(a.top, b.top), max(a.right, b.right), max(a.bottom, b.bottom)) }
    }

    nonisolated private static func corners(_ r: FRect) -> [P] { [r.topLeft, r.topRight, r.bottomRight, r.bottomLeft, r.topLeft] }

    nonisolated private static func ellipse(_ r: FRect, _ n: Int = 48) -> [P] {
        (0...n).map { i in let a = 2 * Float.pi * Float(i) / Float(n); return P(r.center.x + r.width / 2 * cos(a), r.center.y + r.height / 2 * sin(a)) }
    }

    nonisolated private static func pts(_ path: [P]) -> [StrokePoint] { path.map { StrokePoint($0.x, $0.y) } }

    nonisolated private static func ink(_ path: [P], _ brush: BrushType, _ color: String, _ size: Float, _ opacity: Float = 1) -> Stroke {
        Stroke(id: UUID().uuidString, points: pts(path), colorHex: color, brushType: brush, sizePx: size, opacity: opacity, order: 0)
    }

    nonisolated private static func fill(_ path: [P], _ color: String, _ opacity: Float, layer: String? = nil) -> Stroke {
        V56Selection.lassoFill(id: UUID().uuidString, pts(path), colorHex: color, opacity: opacity, order: 0, layerId: layer)
    }

    /// İnce mavi iz canlı gösterilir (seçim alanı, kement); tuvale girmez.
    private static func trace(_ d: TutorialDemo, _ path: [P], _ frames: Int = 24) async {
        if d.fast || path.count < 2 { return }
        for f in 1...frames {
            if d.fast { break }
            let n = min(max(path.count * f / frames, 2), path.count)
            d.live(TutorialLive(strokes: [ink(Array(path[0..<n]), .FINELINER, "#1E88E5", d.u * 0.004)], pointer: path[n - 1], pressed: true))
            await d.pause(TutorialDemo.FRAME_MS)
        }
        d.live(TutorialLive())
    }

    nonisolated private static func dense(_ path: [P], _ n: Int = 12) -> [P] {
        guard path.count > 1 else { return path }
        var out: [P] = []
        for i in 0..<(path.count - 1) { for k in 0..<n { out.append(path[i] + (path[i + 1] - path[i]) * (Float(k) / Float(n))) } }
        out.append(path[path.count - 1])
        return out
    }

    /// Eleman(lar)ı kare kare değiştirir: [f] başlangıç hali ve 0..1 ilerlemeden yeni hali verir.
    private static func animate(_ d: TutorialDemo, _ ids: Set<String>, frames: Int = 14, _ f: (Stroke, Float) -> Stroke) async {
        var base: [String: Stroke] = [:]
        for s in strokes(d) where ids.contains(s.id) { base[s.id] = s }
        if base.isEmpty { return }
        let n = d.fast ? 1 : frames
        for k in 1...n {
            let t: Float = d.fast ? 1 : Float(k) / Float(n)
            d.host.mutate { list in list.map { s in base[s.id].map { f($0, t) } ?? s } }
            await d.pause(34)
        }
    }

    nonisolated private static func moved(_ s: Stroke, _ m: (P) -> P) -> Stroke {
        var c = s
        for i in c.points.indices { let q = m(P(c.points[i].x, c.points[i].y)); c.points[i].x = q.x; c.points[i].y = q.y }
        return c
    }

    nonisolated private static func copy(_ s: Stroke, _ by: P = P(0, 0)) -> Stroke { var c = moved(s) { $0 + by }; c.id = UUID().uuidString; return c }

    nonisolated private static func recolor(_ s: Stroke, _ fill: String?, _ gradient: GradientSpec? = nil) -> Stroke {
        var c = s; c.shape?.style.fillColorHex = fill; c.shape?.style.fillGradient = gradient; return c
    }

    private static func update(_ d: TutorialDemo, _ ids: Set<String>, _ f: (Stroke) -> Stroke) {
        d.host.mutate { list in list.map { ids.contains($0.id) ? f($0) : $0 } }
    }

    /// Elemanı [s]'nin hemen altına ekler.
    private static func below(_ d: TutorialDemo, _ s: Stroke, _ items: [Stroke]) {
        d.host.mutate { l in var o = l; o.insert(contentsOf: items, at: l.firstIndex { $0.id == s.id } ?? 0); return o }
    }

    // MARK: - seçim

    private static let SELECTION_TOOLS: Set<String> = [
        "v43_select_rect", "v44_select_rect_simple", "v43_select_lasso", "v64_kr_select_ellipse", "v64_kr_select_polygon", "v64_kr_select_magnetic",
        "v64_kr_select_contiguous", "v64_kr_select_similar", "v56_magic_wand", "v64_vt_poly_lasso", "v64_vt_enclose_lasso", "v43_eyedropper",
    ]

    private static func selection(_ d: TutorialDemo, _ name: String) async {
        let all = strokes(d)
        var pines = all.filter { $0.shape?.kind == "PINE" }
        if pines.isEmpty { pines = Array(all.prefix(2)) }
        guard let one = pick(d), let first = pines.first else { return }
        let ids = Set(pines.map(\.id))
        let pair = box(pines).inflate(d.u * 0.03), single = box(one).inflate(d.u * 0.03)
        switch name {
        case "v43_select_rect", "v44_select_rect_simple": await trace(d, dense(corners(pair))); d.host.select(ids)
        case "v64_kr_select_ellipse": await trace(d, ellipse(single)); d.host.select([one.id])
        case "v64_kr_select_polygon", "v64_vt_poly_lasso":
            let top = P(pair.center.x, pair.top - d.u * 0.03)
            let q = [top, pair.topRight, pair.bottomRight, pair.bottomLeft, P(pair.left, pair.center.y), top]
            for p in q.dropLast() { await d.tap(p) }
            await trace(d, dense(q)); d.host.select(ids)
        case "v64_kr_select_contiguous", "v56_magic_wand": await d.tap(box(one).center); d.host.select([one.id])
        case "v64_kr_select_similar": await d.tap(box(first).center); d.host.select(ids)
        case "v43_eyedropper":
            await d.tap(box(one).center)
            await d.stroke(TutorialArt.smooth([d.p(0.12, 0.9), d.p(0.3, 0.86), d.p(0.5, 0.92), d.p(0.7, 0.86), d.p(0.88, 0.9)]), .MARKER, SUN, d.u * 0.03)
        default: await trace(d, ellipse(single, 60)); d.host.select([one.id])
        }
        await d.pause(500)
    }

    // MARK: - düzenleme

    private static let EDIT_TOOLS: Set<String> = [
        "duplicate_selection", "v56_clip_cut", "v56_clip_copy", "v56_clip_paste", "hide_elements", "delete_selection", "mode_rotate", "mode_scale",
        "mode_crop", "mode_move", "v56_transform", "v56_reflection", "v56_liquify", "v56_pattern", "v56_color_adjust", "v56_object_menu", "v56_clone",
        "v56_opacity_mask", "v64_gradient_tool", "v64_fx_open", "edit_nodes", "edit_lines", "fill_color", "tool_region_fill", "mode_paint", "mode_expand",
    ]

    private static func edit(_ d: TutorialDemo, _ name: String, _ target: Stroke?) async {
        guard let s = target else { return }
        let r = box(s), c = r.center, ids: Set<String> = [s.id], w = d.w, h = d.h
        if name != "mode_expand" { await d.tap(c); d.host.select(ids); await d.pause(300) }
        switch name {
        case "duplicate_selection": await d.place(nil, [copy(s, P(-w * 0.3, h * 0.1))])
        case "v56_clip_cut", "delete_selection": d.host.mutate { $0.filter { $0.id != s.id } }
        case "v56_clip_copy", "v56_clip_paste": let at = d.p(0.3, 0.4); await d.place(at, [copy(s, at - c)])
        case "hide_elements":
            update(d, ids) { var x = $0; x.hidden = true; return x }; await d.pause(700)
            update(d, ids) { var x = $0; x.hidden = false; return x }
        case "mode_rotate":
            let pine = strokes(d).first { $0.shape?.kind == "PINE" } ?? s, o = box(pine).center
            d.host.select([pine.id])
            await animate(d, [pine.id]) { b, t in
                let a = t * 0.6
                return moved(b) { q in let e = q - o; return P(o.x + e.x * cos(a) - e.y * sin(a), o.y + e.x * sin(a) + e.y * cos(a)) }
            }
        case "mode_scale": await animate(d, ids) { b, t in moved(b) { c + ($0 - c) * (1 + 0.45 * t) } }
        case "mode_crop":
            await animate(d, ids) { b, t in
                let k = 1 - 0.5 * t
                var x = b; x.clip = pts([r.topLeft, r.topRight, P(r.right, r.top + r.height * k), P(r.left, r.top + r.height * k)]); return x
            }
        case "mode_move": await animate(d, ids) { b, t in moved(b) { $0 + P(-w * 0.3 * t, h * 0.12 * t) } }
        case "v56_transform":
            await animate(d, ids) { b, t in moved(b) { q in let v = (q.y - r.top) / r.height; return P(c.x + (q.x - c.x) * (1 + (v - 0.5) * 1.1 * t), q.y) } }
        case "v56_reflection":
            var m = moved(copy(s)) { P($0.x, 2 * r.bottom + d.u * 0.02 - $0.y) }; m.opacity = 0.35
            await d.place(nil, [m])
        case "v56_liquify":
            await animate(d, ids) { b, t in moved(b) { q in P(q.x + sin((q.y - r.top) / r.height * 2 * Float.pi) * r.width * 0.14 * t, q.y) } }
        case "v56_pattern":
            d.host.mutate { _ in [] }
            for i in 0..<12 {
                let at = P(w * (0.14 + Float(i % 4) * 0.24), h * (0.24 + Float(i / 4) * 0.24))
                await d.place(nil, [moved(copy(s)) { at + ($0 - c) * 0.3 }]); await d.pause(45)
            }
        case "v56_color_adjust":
            let all = Set(strokes(d).map(\.id)); d.host.select(all)
            for hex in ["#B39DDB", "#F48FB1", "#80CBC4"] { update(d, all) { recolor($0, hex) }; await d.pause(420) }
        case "v56_object_menu":
            let pines = strokes(d).filter { $0.shape?.kind == "PINE" }; d.host.select(Set(pines.map(\.id)))
            var tops: [String: Float] = [:]; for p in pines { tops[p.id] = box(p).top }
            guard let top = tops.values.min() else { return }
            await animate(d, Set(tops.keys)) { b, t in moved(b) { $0 + P(0, (top - (tops[b.id] ?? top)) * t) } }
        case "v56_clone":
            let a = copy(s, P(-w * 0.28, h * 0.14)), b = copy(s, P(-w * 0.02, h * 0.28))
            await d.place(nil, [a, b]); await d.pause(400)
            update(d, [s.id, a.id, b.id]) { recolor($0, ROSE, GradientSpec(colors: ["#F8BBD0", ROSE], angle: 90)) }
        case "v56_opacity_mask": await animate(d, ids) { b, t in var x = b; x.opacity = 1 - 0.7 * t; return x }
        case "v64_gradient_tool":
            await trace(d, dense([P(c.x, r.top), P(c.x, r.bottom)], 24))
            update(d, ids) { recolor($0, SUN, GradientSpec(colors: ["#FFF59D", "#FF7043", "#8E24AA"], angle: 90)) }
        case "v64_fx_open":
            below(d, s, [3, 2, 1].map { k in var g = moved(copy(s)) { c + ($0 - c) * (1 + Float(k) * 0.14) }; g.opacity = 0.16; return g })
        case "edit_nodes":
            let tip = P(c.x, r.top)
            await trace(d, dense([tip, P(tip.x, tip.y - r.height * 0.4)], 14))
            await animate(d, ids) { b, t in moved(b) { q in
                let e = q - tip, k = hypot(e.x, e.y) / r.height
                return P(q.x, q.y - r.height * 0.45 * t * max(1 - k * 2.2, 0))
            } }
        case "edit_lines": await animate(d, ids) { b, t in moved(b) { q in q.x > c.x ? P(c.x + (q.x - c.x) * (1 - 0.55 * t), q.y) : q } }
        case "fill_color", "tool_region_fill", "mode_paint":
            for (i, hex) in [ROSE, "#7E57C2", SKY].enumerated() {
                let l = strokes(d); guard !l.isEmpty else { break }
                let t = l[min(i + 1, l.count - 1)]
                await d.tap(box(t).center); update(d, [t.id]) { recolor($0, hex) }; await d.pause(250)
            }
        case "mode_expand":
            d.host.select([])
            await trace(d, dense(corners(FRect(w * 0.06, h * 0.05, w * 0.94, h * 0.95)), 10))
            let o = d.p(0.5, 0.5)
            await animate(d, Set(strokes(d).map(\.id))) { b, t in moved(b) { o + ($0 - o) * (1 - 0.22 * t) } }
        default: break
        }
        await d.pause(400)
        d.host.select([])
    }

    // MARK: - çizme ve ekleme

    private static func wave(_ d: TutorialDemo, _ y: Float) -> [P] {
        TutorialArt.smooth((0...6).map { k in d.p(0.12 + Float(k) * 0.127, y + (k % 2 == 0 ? 0.02 : -0.03)) })
    }

    private static func dragShape(_ d: TutorialDemo, _ kind: String, _ l: Float, _ t: Float, _ r: Float, _ b: Float, _ line: String, _ fill: String?) async {
        await d.drag(d.p(l, t), d.p(r, b), durationMs: 480) { x, y in [TutorialArt.shape(kind, x, y, tutShapeStyle(line, d.u * 0.006, fill: fill))].compactMap { $0 } }
        await d.pause(120)
    }

    private static func create(_ d: TutorialDemo, _ name: String, _ kind: Kind) async {
        let pen = d.u * 0.007, u = d.u, w = d.w, h = d.h
        switch name {
        case "undo":
            await d.stroke(wave(d, 0.3), .INK_PEN, INK, pen); await d.stroke(wave(d, 0.45), .INK_PEN, ROSE, pen)
            await d.tapAnchor(TutorialAnchor.UNDO); d.host.undo(); await d.pause(600)
            await d.tapAnchor(TutorialAnchor.REDO); d.host.redo()
        case "brush_select":
            let set: [BrushType] = kind == .NOTES ? [.NOTE_BALLPOINT, .NOTE_FOUNTAIN, .NOTE_PENCIL, .NOTE_HIGHLIGHTER] : [.PENCIL, .INK_PEN, .MARKER, .PASTEL, .SOFT_ROUND]
            let colors = [INK, "#1E3A8A", ROSE, "#FB8C00", SKY]
            for (i, b) in set.enumerated() {
                await d.stroke(wave(d, 0.2 + Float(i) * 0.14), b, colors[i], u * (i < 2 ? 0.008 : 0.028), opacity: b == .NOTE_HIGHLIGHTER ? 0.5 : 1, speed: 1.5)
            }
        case "v64_brush_color", "v63_color":
            for (i, col) in ["#E53935", "#FB8C00", "#FDD835", "#43A047", "#1E88E5", "#5E35B1"].enumerated() {
                let rr = u * (0.42 - Float(i) * 0.045), o = d.p(0.5, 0.68)
                let arc: [P] = (0...40).map { k in let a = Float.pi + Float.pi * Float(k) / 40; return P(o.x + rr * cos(a), o.y + rr * sin(a)) }
                await d.stroke(arc, .MARKER, col, u * 0.04, speed: 2.6, taper: false)
            }
        case "brush_eraser":
            for i in 0...4 { await d.stroke([d.p(0.14, 0.3 + Float(i) * 0.07), d.p(0.86, 0.32 + Float(i) * 0.07)], .MARKER, SKY, u * 0.07, speed: 3, taper: false) }
            await d.stroke(TutorialArt.smooth([d.p(0.2, 0.3), d.p(0.4, 0.5), d.p(0.6, 0.34), d.p(0.8, 0.56)]), .ERASER, "#000000", u * 0.05, taper: false)
        case "add_pen", "v64_at_bezier", "v64_vt_pencil", "v64_at_freehand":
            let q = [d.p(0.14, 0.6), d.p(0.32, 0.3), d.p(0.5, 0.56), d.p(0.68, 0.28), d.p(0.86, 0.58)]
            if name == "add_pen" || name == "v64_at_bezier" { for p in q { await d.tap(p) } }
            await d.stroke(TutorialArt.smooth(q, samples: 14), .INK_PEN, INK, pen, taper: false)
            if name == "v64_vt_pencil" || name == "v64_at_freehand" { await d.stroke(TutorialArt.smooth(q.map { $0 + P(0, h * 0.18) }, samples: 14), .INK_PEN, ROSE, pen, taper: false) }
        case "v64_at_line":
            for (i, e) in [(Float(0.3), Float(0.84)), (0.45, 0.7), (0.6, 0.56)].enumerated() {
                await d.drag(d.p(0.16, e.0), d.p(e.1, e.0 + 0.06 * Float(i - 1)), durationMs: 420) { a, b in
                    [TutorialArt.shape("LINE", a, b, tutShapeStyle([INK, ROSE, SKY][i], u * 0.008))].compactMap { $0 }
                }
            }
        case "v64_at_ellipse": await dragShape(d, "ELLIPSE", 0.14, 0.24, 0.86, 0.52, INK, "#DCEBFF"); await dragShape(d, "ELLIPSE", 0.3, 0.56, 0.7, 0.8, ROSE, nil)
        case "v64_vt_circle", "v64_vt_curvature_circle":
            if name == "v64_vt_curvature_circle" { for p in [d.p(0.24, 0.5), d.p(0.5, 0.26), d.p(0.76, 0.5)] { await d.tap(p) } }
            await dragShape(d, "CIRCLE", 0.22, 0.26, 0.78, 0.72, INK, "#DCEBFF")
        case "v64_at_rect": await dragShape(d, "RECTANGLE", 0.14, 0.24, 0.6, 0.5, INK, "#DCEBFF"); await dragShape(d, "RECTANGLE", 0.44, 0.42, 0.86, 0.72, ROSE, "#FCE4EC")
        case "v64_at_polygon": await dragShape(d, "PENTAGON", 0.12, 0.26, 0.46, 0.54, INK, "#DCEBFF"); await dragShape(d, "HEXAGON", 0.52, 0.4, 0.88, 0.7, PINE, "#E3F4E6")
        case "v64_at_polyline":
            let q = [d.p(0.14, 0.64), d.p(0.28, 0.34), d.p(0.42, 0.58), d.p(0.58, 0.28), d.p(0.72, 0.56), d.p(0.86, 0.36)]
            for p in q { await d.tap(p) }
            await d.stroke(dense(q), .INK_PEN, INK, pen, taper: false)
        case "v64_at_dynamic": await d.stroke(wave(d, 0.34), .INK_PEN, INK, u * 0.022, speed: 2.6); await d.stroke(wave(d, 0.58), .INK_PEN, ROSE, u * 0.036, speed: 0.7)
        case "v56_glitter_brush": await d.stroke(wave(d, 0.36), .STAMP_STAR, "#F5B301", u * 0.05); await d.stroke(wave(d, 0.6), .STAMP_HEART, ROSE, u * 0.05)
        case "v56_shadow_layer", "v56_light_layer":
            await scene(d, kind)
            let dark = name == "v56_shadow_layer"
            let layer = d.host.demoLayer(dark ? .MULTIPLY : .SCREEN)
            let spots = dark ? [FRect(w * 0.2, h * 0.56, w * 0.36, h * 0.84), FRect(w * 0.46, h * 0.6, w * 0.58, h * 0.84), FRect(w * 0.7, h * 0.16, w * 0.86, h * 0.37)]
                : [FRect(w * 0.52, h * 0.1, w * 0.8, h * 0.32), FRect(w * 0.12, h * 0.44, w * 0.26, h * 0.74)]
            for r in spots { await d.place(r.center, [fill(ellipse(r), dark ? "#6A5ACD" : "#FFE9A8", 0.5, layer: layer)]) }
        case "v56_add_texture":
            for i in 0...6 { await d.stroke([d.p(0.12, 0.24 + Float(i) * 0.08), d.p(0.88, 0.25 + Float(i) * 0.08)], .TEXTURE_CANVAS, "#B07B4F", u * 0.1, speed: 3, taper: false) }
        case "v64_layer_add_paint":
            await scene(d, kind)
            let layer = d.host.demoLayer(.NORMAL)
            let s = await d.stroke(wave(d, 0.88), .SOFT_ROUND, "#8E24AA", u * 0.06, opacity: 0.8)
            update(d, [s.id]) { var x = $0; x.layerId = layer; return x }
        case "v64_kr_colorize":
            let o = d.p(0.5, 0.46)
            let petals: [[P]] = (0..<6).map { i in let a = 2 * Float.pi * Float(i) / 6; return ellipse(FRect(center: P(o.x + u * 0.2 * cos(a), o.y + u * 0.2 * sin(a)), radius: u * 0.1)) }
            let core = ellipse(FRect(center: o, radius: u * 0.1))
            for p in petals { await d.stroke(p, .INK_PEN, INK, pen, speed: 3, taper: false) }
            await d.stroke(core, .INK_PEN, INK, pen, speed: 3, taper: false)
            var marks = Set<String>()
            for i in 0..<6 {
                let a = 2 * Float.pi * Float(i) / 6, m = P(o.x + u * 0.2 * cos(a), o.y + u * 0.2 * sin(a))
                marks.insert(await d.stroke([P(m.x - u * 0.03, m.y), P(m.x + u * 0.03, m.y)], .MARKER, ROSE, u * 0.02, speed: 0.6).id)
            }
            await d.pause(300)
            let fills = petals.map { fill($0, "#F48FB1", 1) } + [fill(core, "#FFD54F", 1)]
            d.host.mutate { l in fills + l.filter { !marks.contains($0.id) } }
        case "v64_kr_smart_patch":
            for i in 0...6 { await d.stroke([d.p(0.1, 0.26 + Float(i) * 0.07), d.p(0.9, 0.27 + Float(i) * 0.07)], .MARKER, "#A5D6A7", u * 0.09, speed: 3, taper: false) }
            let spot = FRect(center: d.p(0.52, 0.5), radius: u * 0.035)
            let flaw = await d.stroke(ellipse(spot), .MARKER, "#6D4C41", u * 0.03, speed: 0.8, taper: false)
            let area = ellipse(spot.inflate(u * 0.05))
            await trace(d, area)
            d.host.mutate { l in l.filter { $0.id != flaw.id } + [fill(area, "#A5D6A7", 1)] }
        case "v64_kr_measure":
            await dragShape(d, "ROUNDED_RECT", 0.16, 0.36, 0.84, 0.66, INK, "#DCEBFF")
            let a = d.p(0.16, 0.74), b = d.p(0.84, 0.74)
            await d.drag(a, b, durationMs: 700) { x, y in [TutorialArt.shape("DOUBLE_ARROW", x, y, tutShapeStyle(ROSE, u * 0.005))].compactMap { $0 } }
            await d.place(nil, [TutorialArt.text("\(Int(b.x - a.x)) px · 0°", w * 0.36, h * 0.77, u * 0.045, ROSE, bold: true)])
        case "add_background":
            for g in [["#FFF8E1", "#FFE0B2"], ["#E3F2FD", "#90CAF9"], ["#F3E5F5", "#CE93D8"]] { d.host.setPaperGradient(GradientSpec(colors: g, angle: 90)); await d.pause(550) }
        case "add_guide":
            for i in 1...7 {
                let k = Float(i) / 8
                await d.place(nil, [ink([d.p(0, k), d.p(1, k)], .FINELINER, "#B0BEC5", u * 0.002), ink([d.p(k, 0), d.p(k, 1)], .FINELINER, "#B0BEC5", u * 0.002)]); await d.pause(40)
            }
        case "add_perspective":
            let v = d.p(0.5, 0.38)
            for i in 0...10 { let a = 2 * Float.pi * Float(i) / 11; await d.place(nil, [ink([v, P(v.x + w * cos(a), v.y + w * sin(a))], .FINELINER, "#90A4AE", u * 0.002)]) }
            for x in [Float(0.1), 0.34, 0.66, 0.9] { let a = d.p(x, 0.9); await d.stroke([a, a + (v - a) * 0.7], .INK_PEN, INK, pen, speed: 2) }
        case "add_shape":
            await dragShape(d, "STAR", 0.1, 0.2, 0.44, 0.46, "#F59E0B", "#FFD54F"); await dragShape(d, "HEART", 0.54, 0.2, 0.88, 0.46, ROSE, "#F48FB1")
            await dragShape(d, "HOUSE", 0.26, 0.52, 0.74, 0.84, INK, "#FFE0B2")
        case "add_text", "v53_quick_text":
            await d.place(d.p(0.3, 0.3), [TutorialArt.text("DrawGuidance", w * 0.1, h * 0.24, u * 0.1, INK, font: .POPPINS, bold: true)]); await d.pause(300)
            await d.place(d.p(0.3, 0.46), [TutorialArt.text("Aa Bb Cc 123", w * 0.1, h * 0.42, u * 0.07, ROSE, font: .CAVEAT)])
        case "add_formula":
            await d.place(d.p(0.3, 0.3), [TutorialArt.formula("geometry.circle_area", w * 0.16, h * 0.24, u * 0.09, INK)].compactMap { $0 })
            await d.place(d.p(0.3, 0.5), [TutorialArt.formula("physics.newton2", w * 0.16, h * 0.46, u * 0.09, "#1E3A8A")].compactMap { $0 })
        case "v52_graph_short": await dragShape(d, "PARABOLA", 0.14, 0.2, 0.86, 0.48, "#1E3A8A", nil); await dragShape(d, "SINE", 0.14, 0.54, 0.86, 0.8, ROSE, nil)
        case "v52_table_short": await dragShape(d, "GRID", 0.14, 0.28, 0.86, 0.66, INK, "#F8FAFC")
        case "add_diagram":
            await d.drag(d.p(0.1, 0.3), d.p(0.9, 0.55), durationMs: 650) { x, y in
                abs(y.x - x.x) < u * 0.1 ? [] : [TutorialArt.diagram(.CYCLE, FRect(x.x, x.y, y.x, y.y), tutShapeStyle(INK, u * 0.003), DiagramThemes.EDITORIAL)]
            }
        case "v53_tones", "v53_patterns":
            let keys: [String] = name == "v53_tones" ? ["soft_shadow", "sky", "hatch"] : ["sparkle", "hearts", "stars"]
            for i in keys.indices {
                let k = keys[i]
                guard let pre = ComicTones.ALL.first(where: { $0.key == k }),
                      let s = TutorialArt.shape("RECTANGLE", d.p(0.1, 0.12 + Float(i) * 0.27), d.p(0.9, 0.36 + Float(i) * 0.27), tutShapeStyle("#111111", u * 0.006, fill: "#FFFFFF")) else { continue }
                await d.place(nil, [s]); await d.pause(200)
                let tone = ToneFill(id: pre.id, density: pre.density, scale: pre.scale, angle: pre.angle)
                update(d, [s.id]) { (old: Stroke) -> Stroke in var x = old; x.shape?.style.tone = tone; return x }
                await d.pause(300)
            }
        case "effects_tab_lines": await d.place(nil, d.host.comicLines(.FOCUS, density: 0.7, area: FRect(w * 0.06, h * 0.1, w * 0.94, h * 0.8), ink: "#111111"))
        case "v64_vt_grp_path":
            let a = await d.stroke([d.p(0.14, 0.6), d.p(0.48, 0.36)], .INK_PEN, INK, pen, taper: false)
            let b = await d.stroke([d.p(0.52, 0.36), d.p(0.86, 0.6)], .INK_PEN, INK, pen, taper: false)
            d.host.select([a.id, b.id]); await d.pause(400)
            let joined = ink(dense([d.p(0.14, 0.6), d.p(0.5, 0.35), d.p(0.86, 0.6)]), .INK_PEN, ROSE, pen)
            d.host.mutate { l in l.filter { $0.id != a.id && $0.id != b.id } + [joined] }
        case "v64_vt_grp_reshape":
            let s = await d.stroke(dense([d.p(0.12, 0.5), d.p(0.88, 0.5)], 60), .INK_PEN, INK, u * 0.012, taper: false)
            d.host.select([s.id])
            await animate(d, [s.id]) { b, t in moved(b) { q in let e = (q.x - w * 0.5) / (w * 0.16); return P(q.x, q.y - h * 0.16 * t * exp(-e * e)) } }
        default: await d.pause(500)
        }
    }
}
