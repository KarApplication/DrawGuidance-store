import SwiftUI

/*
 * v64 K3 (Android `V64CorelFxUi.kt`): Nesne › Vektör efektleri paneli. Dört grup (Şekil, Bozma, Gölge ve derinlik,
 * Görünüm); ayarlı efektler önizlenir, Uygula tek geri alma adımı. Zarf, perspektif ve PowerClip dokununca uygulanır.
 */

extension V64CorelFx.Kind {
    var labelKey: String {
        switch self {
        case .BLEND: return "v64_fx_blend"
        case .CONTOUR: return "v64_fx_contour"
        case .PUSH_PULL: return "v64_fx_push_pull"
        case .ZIPPER: return "v64_fx_zipper"
        case .TWISTER: return "v64_fx_twister"
        case .DROP_SHADOW: return "v64_fx_drop_shadow"
        case .INNER_SHADOW: return "v64_fx_inner_shadow"
        case .BLOCK_SHADOW: return "v64_fx_block_shadow"
        case .EXTRUDE: return "v64_fx_extrude"
        case .BEVEL: return "v64_fx_bevel"
        case .LENS: return "v64_fx_lens"
        case .TRANSPARENCY: return "v64_fx_transparency"
        case .ENVELOPE: return "v64_fx_envelope"
        case .PERSPECTIVE: return "v64_fx_perspective"
        case .POWERCLIP: return "v64_fx_powerclip"
        }
    }

    var icon: String {
        switch self {
        case .BLEND: return "circle.lefthalf.striped.horizontal"
        case .CONTOUR: return "circle.circle"
        case .PUSH_PULL: return "star"
        case .ZIPPER: return "waveform.path"
        case .TWISTER: return "tornado"
        case .DROP_SHADOW: return "square.2.layers.3d"
        case .INNER_SHADOW: return "square.inset.filled"
        case .BLOCK_SHADOW: return "cube"
        case .EXTRUDE: return "cube.transparent"
        case .BEVEL: return "square.dashed.inset.filled"
        case .LENS: return "magnifyingglass"
        case .TRANSPARENCY: return "circle.dotted"
        case .ENVELOPE: return "envelope"
        case .PERSPECTIVE: return "perspective"
        case .POWERCLIP: return "crop"
        }
    }
}

struct V64CorelFxPanel: View {
    @ObservedObject var vm: EditorViewModel
    @State private var kind: V64CorelFx.Kind?
    @State private var p = V64CorelFx.Params()
    @State private var message: String?

    private static let swatches = ["#000000", "#FFFFFF", "#7F7F7F", "#E53935", "#FB8C00", "#FDD835", "#43A047", "#1E88E5", "#8E24AA"]

    private func preview() {
        guard let k = kind else { vm.cancelCorelFx(); return }
        message = vm.previewCorelFx(k, p) ? nil : L(k == .BLEND ? "v64_fx_need_two" : "v64_fx_need_one")
    }

    private func pick(_ k: V64CorelFx.Kind) {
        guard vm.canCorelFx(k) else { message = L(k == .BLEND ? "v64_fx_need_two" : "v64_fx_need_one"); kind = nil; vm.cancelCorelFx(); return }
        message = nil
        if V64CorelFx.delegated.contains(k) { kind = nil; vm.applyCorelFx(k, p); return }
        kind = kind == k ? nil : k
        preview()
    }

    private func action(_ k: V64CorelFx.Kind) -> PanelAction {
        let key = k == .POWERCLIP && vm.selection.hasClipMask() ? "v64_fx_powerclip_release" : k.labelKey
        return PanelAction(id: "v64_fx_\(k.rawValue.lowercased())", icon: k.icon, label: L(key), selected: kind == k) { pick(k) }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            PanelGroupsView(groups: [
                PanelGroup(title: L("v64_fx_grp_shape"), icon: "square.on.circle", actions: [.BLEND, .CONTOUR, .ENVELOPE, .PERSPECTIVE, .POWERCLIP].map(action)),
                PanelGroup(title: L("v64_fx_grp_distort"), icon: "tornado", actions: [.PUSH_PULL, .ZIPPER, .TWISTER].map(action)),
                PanelGroup(title: L("v64_fx_grp_shadow"), icon: "square.2.layers.3d", actions: [.DROP_SHADOW, .INNER_SHADOW, .BLOCK_SHADOW, .EXTRUDE, .BEVEL].map(action)),
                PanelGroup(title: L("v64_fx_grp_look"), icon: "eye", actions: [.LENS, .TRANSPARENCY].map(action)),
            ])
            if let m = message { Text(m).font(.caption).foregroundStyle(.red).accessibilityIdentifier("v64_fx_msg") }
            if let k = kind {
                params(k)
                PanelFooterView(actions: [
                    PanelAction(id: "v64_fx_cancel", icon: "xmark", label: L("cancel_button")) { kind = nil; vm.cancelCorelFx() },
                    PanelAction(id: "v64_fx_apply", icon: "checkmark", label: L("v64_fx_apply"), selected: true) { if vm.applyCorelFx(k, p) { kind = nil } },
                ])
            }
        }
        .onChangeCompat(of: p) { _, _ in preview() }
        .onDisappear { vm.cancelCorelFx() }
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("v64_corel_fx")
    }

    private func slider(_ key: String, _ value: Float, _ range: ClosedRange<Double>, id: String, shown: String? = nil, _ set: @escaping (Float) -> Void) -> some View {
        HStack(spacing: 8) {
            Text(L(key) + " · " + (shown ?? "\(Int(value.rounded()))")).font(.caption).foregroundStyle(.secondary).frame(minWidth: 110, alignment: .leading)
            Slider(value: Binding(get: { Double(value) }, set: { set(Float($0)) }), in: range).accessibilityIdentifier(id)
        }
    }

    private var colors: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                Text(L("v64_fx_color")).font(.caption).foregroundStyle(.secondary)
                ForEach(Self.swatches, id: \.self) { hex in
                    Circle().fill(Color(hex: hex) ?? .black).frame(width: 26, height: 26)
                        .overlay(Circle().stroke(p.colorHex == hex ? Color.accentColor : .secondary, lineWidth: p.colorHex == hex ? 3 : 1))
                        .onTapGesture { p.colorHex = hex }
                        .accessibilityIdentifier("v64_fx_color_\(hex)")
                }
            }
        }
    }

    @ViewBuilder private var offsets: some View {
        slider("v64_fx_dx", p.dx, -80...80, id: "v64_fx_dx") { p.dx = $0.rounded() }
        slider("v64_fx_dy", p.dy, -80...80, id: "v64_fx_dy") { p.dy = $0.rounded() }
    }

    private var opacity: some View {
        slider("v64_fx_opacity", p.opacity, 0.05...1, id: "v64_fx_opacity", shown: I18n.pct(Int((p.opacity * 100).rounded()))) { p.opacity = $0 }
    }

    private var light: some View {
        slider("v64_fx_light", p.light, -180...180, id: "v64_fx_light", shown: "\(Int(p.light.rounded()))°") { p.light = $0.rounded() }
    }

    @ViewBuilder private func params(_ k: V64CorelFx.Kind) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            switch k {
            case .BLEND:
                slider("v64_fx_steps", Float(p.steps), 1...40, id: "v64_fx_steps") { p.steps = Int($0.rounded()) }
            case .CONTOUR:
                slider("v64_fx_steps", Float(p.steps), 1...20, id: "v64_fx_steps") { p.steps = Int($0.rounded()) }
                slider("v64_fx_distance", p.distance, 2...60, id: "v64_fx_distance") { p.distance = $0.rounded() }
                Toggle(L("v64_fx_inward"), isOn: $p.inward).font(.caption).accessibilityIdentifier("v64_fx_inward")
                colors
            case .PUSH_PULL, .ZIPPER, .TWISTER:
                slider("v64_fx_amount", p.amount, k == .ZIPPER ? 0...1 : -1...1, id: "v64_fx_amount", shown: I18n.pct(Int((p.amount * 100).rounded()))) { p.amount = $0 }
                if k != .TWISTER { slider("v64_fx_detail", p.detail, 2...30, id: "v64_fx_detail") { p.detail = $0.rounded() } }
                Text(L("v64_fx_live_hint")).font(.caption).foregroundStyle(.secondary)
            case .DROP_SHADOW:
                offsets
                opacity
                slider("v64_fx_feather", p.feather, 0...40, id: "v64_fx_feather") { p.feather = $0.rounded() }
                colors
            case .INNER_SHADOW, .BLOCK_SHADOW:
                offsets
                opacity
                colors
            case .EXTRUDE:
                offsets
                light
            case .BEVEL:
                slider("v64_fx_distance", p.distance, 1...40, id: "v64_fx_distance") { p.distance = $0.rounded() }
                light
            case .LENS:
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(V64CorelFx.Lens.allCases, id: \.self) { l in
                            chip(L("v64_fx_lens_\(l.rawValue.lowercased())"), selected: p.lens == l, id: "v64_fx_lens_\(l.rawValue.lowercased())") { p.lens = l }
                        }
                    }
                }
                switch p.lens {
                case .TINT: colors
                case .BRIGHTEN, .TRANSPARENT: opacity
                case .MAGNIFY: slider("v64_fx_magnify", p.magnify, 1.1...6, id: "v64_fx_magnify", shown: String(format: "×%.1f", p.magnify)) { p.magnify = $0 }
                case .INVERT: EmptyView()
                }
            case .TRANSPARENCY:
                HStack(spacing: 6) {
                    ForEach(V64CorelFx.Fade.allCases, id: \.self) { f in
                        chip(L("v64_fx_fade_\(f.rawValue.lowercased())"), selected: p.fade == f, id: "v64_fx_fade_\(f.rawValue.lowercased())") { p.fade = f }
                    }
                }
                opacity
                if p.fade == .LINEAR { slider("v64_fx_angle", p.angle, 0...360, id: "v64_fx_angle", shown: "\(Int(p.angle.rounded()))°") { p.angle = $0.rounded() } }
            default:
                EmptyView()
            }
        }
        .accessibilityIdentifier("v64_fx_params")
    }

    private func chip(_ text: String, selected: Bool, id: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(text).font(.caption.weight(.medium)).padding(.horizontal, 10).padding(.vertical, 6)
                .background(Capsule().fill(selected ? Color.accentColor.opacity(0.18) : Color.secondary.opacity(0.1)))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
    }
}
