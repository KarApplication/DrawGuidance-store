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

/// Vektörel çizimde Düzenle satırının başındaki Vektör araçları düğmesi.
struct V64VectorToolsButton: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var vt: VectorToolsController

    var body: some View {
        if vm.v56(.VECTOR_TOOLS) {
            ChromeButton(icon: "scribble.variable", label: L("v64_vt_title"), selected: vt.panel, id: "v64_vector_tools_open") { vm.openVectorTools() }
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

    private var groups: [PanelGroup] {
        let reshape = VectorTool.allCases.filter(\.isBrush).map(item)
        let draw = [
            item(.PENCIL),
            PanelAction(id: "v64_vt_ellipse", icon: "oval", label: L("v64_vt_ellipse")) { vm.vectorToolShape(.ELLIPSE) },
            PanelAction(id: "v64_vt_circle", icon: "circle", label: L("v64_vt_circle")) { vm.vectorToolShape(.CIRCLE) },
            item(.CURVATURE_CIRCLE),
        ]
        let select = [
            PanelAction(id: "v64_vt_lasso", icon: "lasso", label: L("v64_vt_lasso"), selected: vt.tool == nil && vm.canvasPick == .LASSO_SELECT) { vm.vectorToolPick(.LASSO_SELECT) },
            item(.POLY_LASSO),
            item(.ENCLOSE_LASSO),
            PanelAction(id: "v64_vt_magic_wand", icon: "wand.and.stars", label: L("v64_vt_magic_wand"), selected: vt.tool == nil && vm.canvasPick == .MAGIC_WAND) { vm.vectorToolPick(.MAGIC_WAND) },
        ]
        let path = [PanelAction(id: "v64_vt_join", icon: "link", label: L("v64_vt_join")) { joinMessage = vm.joinPaths() ? nil : L("v64_vt_join_need") }]
        return [
            PanelGroup(title: L("v64_vt_grp_reshape"), icon: "scribble.variable", actions: reshape),
            PanelGroup(title: L("v64_vt_grp_draw"), icon: "pencil", actions: draw),
            PanelGroup(title: L("v64_vt_grp_select"), icon: "lasso", actions: select),
            PanelGroup(title: L("v64_vt_grp_path"), icon: "point.topleft.down.to.point.bottomright.curvepath", actions: path),
        ]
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
            PanelGroupsView(groups: groups)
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
