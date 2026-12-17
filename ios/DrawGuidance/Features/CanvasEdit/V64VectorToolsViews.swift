import SwiftUI

/*
 * v64 K2 (Android `V64VectorToolsUi.kt`): vektörel çizimde Düzenle satırının başındaki Vektör araçları düğmesi, alt
 * panel sekmesi (Şekillendir, Çiz, Seç, Yol) ve araç açıkken tuvalin üstündeki katman.
 */

extension VectorTool {
    var labelKey: String {
        switch self {
        case .WIDTH: return "v64_vt_width"
        case .WARP: return "v64_vt_warp"
        case .TWIRL: return "v64_vt_twirl"
        case .PUCKER: return "v64_vt_pucker"
        case .BLOAT: return "v64_vt_bloat"
        case .SCALLOP: return "v64_vt_scallop"
        case .CRYSTALLIZE: return "v64_vt_crystallize"
        case .WRINKLE: return "v64_vt_wrinkle"
        case .SMOOTH: return "v64_vt_smooth"
        case .PATH_ERASER: return "v64_vt_path_eraser"
        case .PENCIL: return "v64_vt_pencil"
        case .CURVATURE_CIRCLE: return "v64_vt_curvature_circle"
        case .POLY_LASSO: return "v64_vt_poly_lasso"
        case .ENCLOSE_LASSO: return "v64_vt_enclose_lasso"
        }
    }

    var icon: String {
        switch self {
        case .WIDTH: return "lineweight"
        case .WARP: return "hand.draw"
        case .TWIRL: return "tornado"
        case .PUCKER: return "arrow.down.right.and.arrow.up.left"
        case .BLOAT: return "arrow.up.left.and.arrow.down.right"
        case .SCALLOP: return "camera.macro"
        case .CRYSTALLIZE: return "snowflake"
        case .WRINKLE: return "scribble"
        case .SMOOTH: return "water.waves"
        case .PATH_ERASER: return "eraser.line.dashed"
        case .PENCIL: return "pencil"
        case .CURVATURE_CIRCLE: return "smallcircle.filled.circle"
        case .POLY_LASSO: return "pentagon"
        case .ENCLOSE_LASSO: return "lasso"
        }
    }
}

/// v64 K4b vektörel çizimde Düzenle satırının başındaki Şekillendir ve Yol düğmeleri (eski tek düğme kalktı).
struct V64VectorToolsButton: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var vt: VectorToolsController

    var body: some View {
        if vm.v56(.VECTOR_TOOLS) {
            ChromeButton(icon: "scribble.variable", label: L("v64_vt_grp_reshape"), selected: vt.panel && vt.group == .RESHAPE, id: "v64_reshape_open") { vm.openVectorTools(.RESHAPE) }
            ChromeButton(icon: "point.topleft.down.to.point.bottomright.curvepath", label: L("v64_vt_grp_path"), selected: vt.panel && vt.group == .PATH, id: "v64_path_open") { vm.openVectorTools(.PATH) }
        }
    }
}

/// v64 K4b Çiz menüsündeki vektör araçları: vektör kalem, elips, daire, eğrilik çemberi (yalnız vektörel çizim).
struct V64VectorDrawTools: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var vt: VectorToolsController

    var body: some View {
        if vm.v56(.VECTOR_TOOLS) {
            ChromeButton(icon: VectorTool.PENCIL.icon, label: L("v64_vt_pencil"), selected: vt.tool == .PENCIL, id: "tool_v64_vt_pencil") { vm.selectVectorTool(.PENCIL) }
            ChromeButton(icon: "oval", label: L("v64_vt_ellipse"), id: "tool_v64_vt_ellipse") { vm.vectorToolShape(.ELLIPSE) }
            ChromeButton(icon: "circle", label: L("v64_vt_circle"), id: "tool_v64_vt_circle") { vm.vectorToolShape(.CIRCLE) }
            ChromeButton(icon: VectorTool.CURVATURE_CIRCLE.icon, label: L("v64_vt_curvature_circle"), selected: vt.tool == .CURVATURE_CIRCLE, id: "tool_v64_vt_curvature_circle") { vm.selectVectorTool(.CURVATURE_CIRCLE) }
        }
    }
}

/// v64 K4b Seç menüsündeki vektör kementleri (kement ve sihirli değnek Seç satırında zaten var).
struct V64VectorSelectTools: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var vt: VectorToolsController

    var body: some View {
        if vm.v56(.VECTOR_TOOLS) {
            ChromeButton(icon: VectorTool.POLY_LASSO.icon, label: L("v64_vt_poly_lasso"), selected: vt.tool == .POLY_LASSO, id: "v64_vt_poly_lasso") { vm.selectVectorTool(.POLY_LASSO) }
            ChromeButton(icon: VectorTool.ENCLOSE_LASSO.icon, label: L("v64_vt_enclose_lasso"), selected: vt.tool == .ENCLOSE_LASSO, id: "v64_vt_enclose_lasso") { vm.selectVectorTool(.ENCLOSE_LASSO) }
        }
    }
}

/// Düzenle › Vektör araçları alt paneli.
struct V64VectorToolsPanel: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var vt: VectorToolsController
    @State private var joinMessage: String?

    private func item(_ t: VectorTool) -> PanelAction {
        PanelAction(id: "v64_vt_\(t.rawValue.lowercased())", icon: t.icon, label: L(t.labelKey), selected: vt.tool == t) { vt.select(t) }
    }

    /// v64 K4b yalnız açılan menünün grubu: Şekillendir (fırçalar) ya da Yol (birleştir); Çiz ve Seç araçları menüde.
    private var groups: [PanelGroup] {
        switch vt.group {
        case .RESHAPE:
            return [PanelGroup(title: L("v64_vt_grp_reshape"), icon: "scribble.variable", actions: VectorTool.allCases.filter(\.isBrush).map(item))]
        case .PATH:
            let path = [PanelAction(id: "v64_vt_join", icon: "link", label: L("v64_vt_join")) { joinMessage = vm.joinPaths() ? nil : L("v64_vt_join_need") }]
            return [PanelGroup(title: L("v64_vt_grp_path"), icon: "point.topleft.down.to.point.bottomright.curvepath", actions: path)]
        default:
            return []
        }
    }

    private var hintKey: String? {
        guard let t = vt.tool else { return nil }
        if t.isBrush { return "v64_vt_hint_brush" }
        switch t {
        case .PENCIL: return "v64_vt_hint_pencil"
        case .CURVATURE_CIRCLE: return "v64_vt_hint_circle"
        case .POLY_LASSO: return "v64_vt_hint_poly"
        case .ENCLOSE_LASSO: return "v64_vt_hint_enclose"
        default: return nil
        }
    }

    private var footer: [PanelAction] {
        var a: [PanelAction] = []
        if (vt.tool == .POLY_LASSO || vt.tool == .CURVATURE_CIRCLE) && !vt.points.isEmpty {
            a.append(PanelAction(id: "v64_vt_undo_point", icon: "arrow.uturn.backward", label: L("v64_vt_undo_point")) { vt.undoPoint() })
        }
        if vt.tool == .POLY_LASSO && vt.points.count >= 3 {
            a.append(PanelAction(id: "v64_vt_close_polygon", icon: "checkmark", label: L("v64_vt_close_polygon"), selected: true) { vt.closePolygon() })
        }
        if vt.tool != nil { a.append(PanelAction(id: "v64_vt_stop", icon: "xmark", label: L("v64_vt_stop")) { vt.stopTool() }) }
        return a
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if groups.isEmpty {
                if let t = vt.tool { Text(L(t.labelKey)).font(.subheadline.weight(.semibold)).accessibilityIdentifier("v64_vt_active") }
            } else {
                PanelGroupsView(groups: groups)
            }
            if let h = hintKey { Text(L(h)).font(.caption).foregroundStyle(.secondary) }
            if let m = joinMessage { Text(m).font(.caption).foregroundStyle(.red).accessibilityIdentifier("v64_vt_join_msg") }
            if vt.tool?.isBrush == true {
                HStack(spacing: 8) {
                    Text(L("v64_vt_size")).font(.caption)
                    Slider(value: Binding(get: { Double(vt.radius) }, set: { vt.setRadius(Float($0)) }), in: 5...400).accessibilityIdentifier("v64_vt_size")
                    Text(L("v64_vt_strength")).font(.caption)
                    Slider(value: Binding(get: { Double(vt.strength) }, set: { vt.setStrength(Float($0)) }), in: 0.05...1).accessibilityIdentifier("v64_vt_strength")
                }
                if vt.tool == .WIDTH || vt.tool == .TWIRL {
                    Toggle(L(vt.tool == .WIDTH ? "v64_vt_invert_width" : "v64_vt_invert_twirl"), isOn: Binding(get: { vt.invert }, set: { vt.setInvert($0) }))
                        .font(.caption).accessibilityIdentifier("v64_vt_invert")
                }
            }
            if !footer.isEmpty { PanelFooterView(actions: footer) }
        }
        .accessibilityIdentifier("v64_vector_tools")
    }
}

/// Vektör aracı açıkken tuvalin üstündeki katman: fırça dairesi, kalem/kement noktaları, eğrilik çemberi önizlemesi.
struct V64VectorToolOverlay: View {
    @ObservedObject var vt: VectorToolsController
    @ObservedObject var viewport: ViewportState
    @State private var cursor: CGPoint?
    @State private var last: CGPoint?
    @State private var moved = false

    private func canvasPoint(_ p: CGPoint) -> P { viewport.toCanvas(P(Float(p.x), Float(p.y))) }
    private func screen(_ p: StrokePoint) -> CGPoint { let s = viewport.toScreen(P(p.x, p.y)); return CGPoint(x: CGFloat(s.x), y: CGFloat(s.y)) }

    var body: some View {
        if let t = vt.tool {
            Canvas { ctx, _ in
                let accent = GraphicsContext.Shading.color(.accentColor)
                if t.isBrush, let c = cursor {
                    let r = CGFloat(vt.radius * viewport.scale)
                    ctx.stroke(Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r)), with: accent, lineWidth: 1.5)
                }
                let pts = vt.points.map(screen)
                if t != .CURVATURE_CIRCLE && pts.count >= 2 {
                    var path = Path()
                    path.addLines(pts)
                    if t == .ENCLOSE_LASSO { path.closeSubpath() }
                    ctx.stroke(path, with: accent, style: StrokeStyle(lineWidth: 1.5, dash: t == .PENCIL ? [] : [8, 6]))
                }
                if t == .POLY_LASSO || t == .CURVATURE_CIRCLE {
                    for (i, p) in pts.enumerated() {
                        let r: CGFloat = i == 0 && t == .POLY_LASSO ? 8 : 5
                        ctx.stroke(Path(ellipseIn: CGRect(x: p.x - r, y: p.y - r, width: 2 * r, height: 2 * r)), with: accent, lineWidth: 1.5)
                    }
                }
                if let c = vt.circlePreview {
                    let s = viewport.toScreen(P(c[0], c[1]))
                    let r = CGFloat(c[2] * viewport.scale)
                    ctx.stroke(Path(ellipseIn: CGRect(x: CGFloat(s.x) - r, y: CGFloat(s.y) - r, width: 2 * r, height: 2 * r)), with: accent,
                               style: StrokeStyle(lineWidth: 1.5, dash: [8, 6]))
                }
            }
            .contentShape(Rectangle())
            .gesture(DragGesture(minimumDistance: 0)
                .onChanged { v in
                    let k = viewport.scale
                    if last == nil {
                        // Dokunma mı sürükleme mi: ilk hareket 4 noktayı geçince sürükleme başlar
                        if hypot(v.location.x - v.startLocation.x, v.location.y - v.startLocation.y) < 4 { return }
                        let s = canvasPoint(v.startLocation)
                        vt.begin(s.x, s.y)
                        last = v.startLocation; moved = true
                    }
                    let prev = last ?? v.startLocation
                    last = v.location; cursor = v.location
                    let c = canvasPoint(v.location)
                    vt.drag(c.x, c.y, Float(v.location.x - prev.x) / k, Float(v.location.y - prev.y) / k)
                }
                .onEnded { v in
                    if moved { vt.end() } else {
                        let c = canvasPoint(v.location)
                        vt.tap(c.x, c.y, tolerance: 14 / viewport.scale)
                    }
                    last = nil; cursor = nil; moved = false
                })
            .accessibilityIdentifier("v64_vt_overlay")
        }
    }
}
