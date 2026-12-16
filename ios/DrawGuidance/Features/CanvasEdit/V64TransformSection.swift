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
                HStack(spacing: 6) {
                    field(L("v64_tf_x"), x, "v64_tf_x") { vm.setSelectionBox($0, y, w, h) }
                    field(L("v64_tf_y"), y, "v64_tf_y") { vm.setSelectionBox(x, $0, w, h) }
                }
                HStack(spacing: 6) {
                    field(L("v64_tf_w"), w, "v64_tf_w") { nw in vm.setSelectionBox(x, y, nw, keep && w > 0.01 ? h * nw / w : h) }
                    field(L("v64_tf_h"), h, "v64_tf_h") { nh in vm.setSelectionBox(x, y, keep && h > 0.01 ? w * nh / h : w, nh) }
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

    private func field(_ label: String, _ value: Float, _ id: String, _ apply: @escaping (Float) -> Void) -> some View {
        V64NumberField(label: label, value: value, id: id, apply: apply)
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
