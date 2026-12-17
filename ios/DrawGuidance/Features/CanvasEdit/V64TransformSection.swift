import SwiftUI

/// v64 K3 Özellikler (Android `V64TransformSection.kt`): seçimin konumu ve boyutu sayıyla (oranı koru), döndürme ve
/// hızlı hizalama (tek nesne kâğıda, birden çok nesne seçime göre).
struct V64TransformSection: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @State private var keep = true

    var body: some View {
        if let b = vm.selectionBox() {
            let x = b[0], y = b[1], w = b[2] - b[0], h = b[3] - b[1]
            VStack(alignment: .leading, spacing: 6) {
                Text(L("v64_tf_title")).font(.subheadline.weight(.semibold)).foregroundStyle(Color.accentColor)
                // v64 K4d dar panelde her alan kendi satırında; genişte ikişerli. Her alanın yanında kaydırma tutamacı
                let fx = field(L("v64_tf_x"), x, "v64_tf_x") { v, k in vm.setSelectionBox(v, y, w, h, coalesce: k) }
                let fy = field(L("v64_tf_y"), y, "v64_tf_y") { v, k in vm.setSelectionBox(x, v, w, h, coalesce: k) }
                let fw = field(L("v64_tf_w"), w, "v64_tf_w") { nw0, k in
                    let nw = max(nw0, 1); vm.setSelectionBox(x, y, nw, keep && w > 0.01 ? h * nw / w : h, coalesce: k)
                }
                let fh = field(L("v64_tf_h"), h, "v64_tf_h") { nh0, k in
                    let nh = max(nh0, 1); vm.setSelectionBox(x, y, keep && h > 0.01 ? w * nh / h : w, nh, coalesce: k)
                }
                ViewThatFits(in: .horizontal) {
                    VStack(spacing: 6) {
                        HStack(spacing: 6) { fx; fy }
                        HStack(spacing: 6) { fw; fh }
                    }
                    VStack(spacing: 6) { fx; fy; fw; fh }
                }
                Toggle(L("v64_tf_keep_ratio"), isOn: $keep).font(.caption).accessibilityIdentifier("v64_tf_keep")
                PanelGroupsView(groups: [
                    PanelGroup(title: L("v64_tf_rotate"), icon: "rotate.right", actions: [
                        PanelAction(id: "v64_tf_rot_m90", icon: "rotate.left", label: "−90°") { vm.rotateSelectionBy(-90) },
                        PanelAction(id: "v64_tf_rot_m15", icon: "rotate.left", label: "−15°") { vm.rotateSelectionBy(-15) },
                        PanelAction(id: "v64_tf_rot_p15", icon: "rotate.right", label: "+15°") { vm.rotateSelectionBy(15) },
                        PanelAction(id: "v64_tf_rot_p90", icon: "rotate.right", label: "+90°") { vm.rotateSelectionBy(90) },
                    ]),
                    PanelGroup(title: L("v56_align_title"), icon: "align.horizontal.center", actions: [
                        PanelAction(id: "v64_tf_align_left", icon: "align.horizontal.left", label: L("v56_align_left")) { vm.alignQuick(.LEFT) },
                        PanelAction(id: "v64_tf_align_hcenter", icon: "align.horizontal.center", label: L("v56_align_hcenter")) { vm.alignQuick(.HCENTER) },
                        PanelAction(id: "v64_tf_align_right", icon: "align.horizontal.right", label: L("v56_align_right")) { vm.alignQuick(.RIGHT) },
                        PanelAction(id: "v64_tf_align_top", icon: "align.vertical.top", label: L("v56_align_top")) { vm.alignQuick(.TOP) },
                        PanelAction(id: "v64_tf_align_vcenter", icon: "align.vertical.center", label: L("v56_align_vcenter")) { vm.alignQuick(.VCENTER) },
                        PanelAction(id: "v64_tf_align_bottom", icon: "align.vertical.bottom", label: L("v56_align_bottom")) { vm.alignQuick(.BOTTOM) },
                    ]),
                ])
                Text(L("v64_tf_align_hint")).font(.caption).foregroundStyle(.secondary)
            }
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("v64_props_transform")
        }
    }

    private func field(_ label: String, _ value: Float, _ id: String, _ apply: @escaping (Float, String) -> Void) -> some View {
        HStack(alignment: .bottom, spacing: 2) {
            V64NumberField(label: label, value: value, id: id) { apply($0, "v64-props-box") }
                .frame(minWidth: 72)
            V64ScrubHandle(label: label, value: value, id: id, apply: apply)
        }
    }
}

/// v64 K4d kaydırma tutamacının adımı (Android `V64Scrub`): yavaşta ince, hızlıda kaba ayar.
enum V64Scrub {
    static func factor(_ speedPtPerMs: Float) -> Float {
        if speedPtPerMs < 0.15 { return 0.25 }
        if speedPtPerMs < 0.6 { return 1 }
        if speedPtPerMs < 1.5 { return 3 }
        return 8
    }
    static func delta(_ dx: Float, _ dtMs: Int64) -> Float { dx * factor(abs(dx) / Float(max(dtMs, 1))) }
    static func round(_ v: Float) -> Float { v.rounded() }
}

/// Alanın yanındaki kaydırma tutamacı: sağa sürükleyince artırır, sola azaltır; sürükleme başına tek geri alma adımı.
private struct V64ScrubHandle: View {
    let label: String
    let value: Float
    let id: String
    let apply: (Float, String) -> Void
    @State private var key = ""
    @State private var target: Float = 0
    @State private var lastX: CGFloat = 0
    @State private var lastTime = Date()

    var body: some View {
        Image(systemName: "arrow.left.and.right")
            .font(.body.weight(.semibold))
            .foregroundStyle(Color.accentColor)
            .frame(width: 40, height: 44)
            .background(RoundedRectangle(cornerRadius: 10).fill(Color.accentColor.opacity(0.12)))
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 2)
                    .onChanged { g in
                        if key.isEmpty {
                            key = "v64-scrub-\(id)-\(UUID().uuidString)"; target = value; lastX = 0; lastTime = Date()
                        }
                        let now = Date()
                        let dx = Float(g.translation.width - lastX)
                        let dt = Int64(now.timeIntervalSince(lastTime) * 1000)
                        lastX = g.translation.width; lastTime = now
                        target += V64Scrub.delta(dx, dt)
                        apply(V64Scrub.round(target), key)
                    }
                    .onEnded { _ in key = "" }
            )
            .accessibilityLabel(label + " ↔")
            .accessibilityIdentifier("\(id)_scrub")
            .accessibilityAdjustableAction { dir in
                apply(value + (dir == .increment ? 1 : -1), "v64-props-box")
            }
    }
}

/// Sayı alanı: Bitti'ye basınca ya da odak çıkınca değer uygulanır.
private struct V64NumberField: View {
    let label: String
    let value: Float
    let id: String
    let apply: (Float) -> Void
    @State private var text = ""
    @FocusState private var focused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label).font(.caption2).foregroundStyle(.secondary)
            TextField(label, text: $text)
                .keyboardType(.numbersAndPunctuation)
                .textFieldStyle(.roundedBorder)
                .focused($focused)
                .onSubmit(commit)
                .accessibilityIdentifier(id)
        }
        .onAppear { text = "\(Int(value.rounded()))" }
        .onChangeCompat(of: value) { _, v in if !focused { text = "\(Int(v.rounded()))" } }
        .onChangeCompat(of: focused) { _, f in if !f { commit() } }
    }

    private func commit() {
        guard let v = Float(text.replacingOccurrences(of: ",", with: ".")), v != value else { return }
        apply(v)
    }
}
