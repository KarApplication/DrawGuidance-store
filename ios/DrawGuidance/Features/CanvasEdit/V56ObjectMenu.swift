import SwiftUI

/// v56 K9 madde 9: Nesne menüsünün her kategorisi ayrı düğmeyle kendi alt panel sekmesinde açılır (Android `V56ObjectCategory`).
enum V56ObjectCategory: String, CaseIterable {
    case align, effects, pathfinder, path_edit, `repeat`
    /// v64 K3 CorelDRAW vektör efektleri (yalnız vektörel çizim)
    case vector_fx

    var icon: String {
        switch self {
        case .align: return "align.horizontal.center"
        case .effects: return "sparkles"
        case .pathfinder: return "square.on.square.intersection.dashed"
        case .path_edit: return "point.topleft.down.to.point.bottomright.curvepath"
        case .repeat: return "repeat"
        case .vector_fx: return "wand.and.rays"
        }
    }

    var titleKey: String {
        switch self {
        case .align: return "v56_align_title"
        case .effects: return "v56_effects_title"
        case .pathfinder: return "v56_pathfinder"
        case .path_edit: return "v56_path_edit"
        case .repeat: return "v56_repeat_title"
        case .vector_fx: return "v64_fx_title"
        }
    }

    /// Bu çizimde açık olan kategoriler.
    @MainActor static func available(_ vm: EditorViewModel) -> [V56ObjectCategory] {
        allCases.filter {
            switch $0 {
            case .align: return vm.v56(.ADV_ALIGN)
            case .effects: return vm.v56(.ADV_EFFECTS)
            case .pathfinder: return vm.v56(.ADV_PATHFINDER)
            case .path_edit: return vm.v56(.ADV_NODES)
            case .repeat: return vm.v56(.ADV_TRANSFORM) || vm.v56(.ADV_REPEAT)
            // v64 K19 sanatsal çizimde de (vektör katmanındaki şekiller için)
            case .vector_fx: return vm.v56(.VECTOR_TOOLS) || vm.store.canvas?.kind == .SIMPLE_ART
            }
        }
    }
}

/// Nesne sekmesi: kategori düğmeleri (simgeli ve yazılı); her biri ayrı sekme açar.
struct V56ObjectChooser: View {
    @ObservedObject var vm: EditorViewModel

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 74, maximum: 80), spacing: 6)], alignment: .leading, spacing: 6) {
            ForEach(V56ObjectCategory.available(vm), id: \.self) { c in
                PanelTile(a: PanelAction(id: "v56_objcat_\(c.rawValue)", icon: c.icon, label: L(c.titleKey), selected: vm.objectTabs.contains(c)) {
                    vm.openObjectCategory(c)
                })
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("v56_object_menu")
    }
}

/// Bir Nesne kategorisinin alt paneli.
struct V56ObjectCategoryPanel: View {
    @ObservedObject var vm: EditorViewModel
    let cat: V56ObjectCategory
    let done: () -> Void
    @State private var ref: V56Arrange.Ref = .SELECTION
    @State private var effect: V56Arrange.Effect?

    private func row<C: View>(@ViewBuilder _ content: () -> C) -> some View {
        ScrollView(.horizontal, showsIndicators: false) { HStack(spacing: 6) { content() } }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            switch cat {
            case .align: align
            case .effects:
                PanelGroupsView(groups: [PanelGroup(title: L("v56_effects_title"), icon: "sparkles", actions: effectActions)])
                row { V56EffectChips(vm: vm) { done() } }
            case .pathfinder: V56PathfinderSection(vm: vm) { done() }
            case .path_edit: V56PathEditSection(vm: vm) { done() }
            case .repeat:
                if vm.v56(.ADV_TRANSFORM) {
                    PanelGroupsView(groups: [PanelGroup(title: L("v56_repeat_title"), icon: "repeat", actions: [
                        PanelAction(id: "v56_obj_repeat", icon: "repeat", label: L("v56_tf_repeat")) { vm.repeatTransform(duplicate: false) },
                        PanelAction(id: "v56_obj_duplicate", icon: "plus.square.on.square", label: L("v56_tf_duplicate")) { vm.repeatTransform(duplicate: true) },
                    ])])
                }
                if vm.v56(.ADV_REPEAT) { V56RepeatSection(vm: vm) }
            case .vector_fx: V64CorelFxPanel(vm: vm)
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("v56_objpanel_\(cat.rawValue)")
        .sheet(item: Binding(get: { effect.map { EffectItem(effect: $0) } }, set: { effect = $0?.effect })) { item in
            V56EffectSheet(vm: vm, effect: item.effect)
        }
    }

    private var effectActions: [PanelAction] {
        var a: [PanelAction] = [
            PanelAction(id: "v56_fx_twirl", icon: "tornado", label: L("v56_fx_twirl")) { if vm.canEffect() { effect = .TWIRL } },
            PanelAction(id: "v56_fx_pucker", icon: "arrow.down.right.and.arrow.up.left", label: L("v56_fx_pucker")) { if vm.canEffect() { effect = .PUCKER } },
            PanelAction(id: "v56_fx_bloat", icon: "arrow.up.left.and.arrow.down.right", label: L("v56_fx_bloat")) { if vm.canEffect() { effect = .BLOAT } },
        ]
        if vm.v56(.REFLECTION_LIQUIFY) {
            a.append(PanelAction(id: "v56_fx_reflection", icon: "arrow.up.and.down.righttriangle.up.righttriangle.down", label: L("v56_reflection")) {
                vm.reflectSelection(); done()
            })
        }
        return a
    }

    private var alignActions: [PanelAction] {
        let items: [(V56Arrange.Align, String, String)] = [
            (.LEFT, "v56_align_left", "align.horizontal.left"), (.HCENTER, "v56_align_hcenter", "align.horizontal.center"),
            (.RIGHT, "v56_align_right", "align.horizontal.right"), (.TOP, "v56_align_top", "align.vertical.top"),
            (.VCENTER, "v56_align_vcenter", "align.vertical.center"), (.BOTTOM, "v56_align_bottom", "align.vertical.bottom"),
        ]
        let r = ref
        return items.map { item in
            PanelAction(id: "v56_align_\(item.0.rawValue.lowercased())", icon: item.2, label: L(item.1)) { vm.alignObjects(item.0, r) }
        }
    }

    private var distributeActions: [PanelAction] {
        let items: [(V56Arrange.Distribute, String, String)] = [
            (.HORIZONTAL, "v56_distribute_h", "distribute.horizontal.center"), (.VERTICAL, "v56_distribute_v", "distribute.vertical.center"),
            (.SPACE_H, "v56_space_h", "arrow.left.and.right"), (.SPACE_V, "v56_space_v", "arrow.up.and.down"),
        ]
        return items.map { item in
            PanelAction(id: "v56_distribute_\(item.0.rawValue.lowercased())", icon: item.2, label: L(item.1)) { vm.distributeObjects(item.0) }
        }
    }

    @ViewBuilder private var align: some View {
        row {
            ForEach([(V56Arrange.Ref.PAPER, "v56_align_ref_paper"), (.SELECTION, "v56_align_ref_selection"), (.KEY, "v56_align_ref_key")], id: \.0) { r, key in
                Button { ref = r } label: {
                    Text(L(key)).font(.footnote.weight(.medium)).lineLimit(1)
                        .padding(.horizontal, 10).padding(.vertical, 6)
                        .background(Capsule().fill(ref == r ? Color.accentColor.opacity(0.22) : Color.secondary.opacity(0.10)))
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("v56_align_ref_\(r.rawValue.lowercased())")
            }
        }
        if ref == .KEY { Text(L("v56_align_key_hint")).font(.caption).foregroundStyle(.secondary) }
        PanelGroupsView(groups: [
            PanelGroup(title: L("v56_align_title"), icon: "align.horizontal.center", actions: alignActions),
            PanelGroup(title: L("v56_grp_distribute"), icon: "distribute.horizontal.center", actions: distributeActions),
        ])
    }
}

private struct EffectItem: Identifiable { let effect: V56Arrange.Effect; var id: String { effect.rawValue } }

/// Efekt miktarı (önizlemeli): Uygula tek geri alma adımı, İptal belgeyi değiştirmez.
private struct V56EffectSheet: View {
    @ObservedObject var vm: EditorViewModel
    let effect: V56Arrange.Effect
    @Environment(\.dismiss) private var dismiss
    @State private var amount: Float = 0
    @State private var applied = false

    var body: some View {
        let label = L(effect == .TWIRL ? "v56_fx_twirl" : effect == .PUCKER ? "v56_fx_pucker" : "v56_fx_bloat")
        NavigationStack {
            Form {
                Section(L("v56_fx_amount") + " · " + (effect == .TWIRL ? "\(Int(amount.rounded()))°" : I18n.pct(Int((amount * 100).rounded())))) {
                    Slider(value: Binding(get: { Double(amount) }, set: { amount = Float($0); vm.previewEffect(effect, amount) }),
                           in: Double(V56Arrange.range(effect).lowerBound)...Double(V56Arrange.range(effect).upperBound))
                        .accessibilityIdentifier("v56_fx_amount")
                }
            }
            .navigationTitle(label)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancel_button")) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("ok_button")) { applied = true; vm.applyEffect(effect, amount); dismiss() }.accessibilityIdentifier("v56_fx_apply")
                }
            }
        }
        .presentationDetents([.height(240)])
        .onAppear { amount = V56Arrange.defaultAmount(effect); vm.previewEffect(effect, amount) }
        .onDisappear { if !applied { vm.cancelEffect() } }
    }
}
