import SwiftUI

/*
 * v56 K10 ek: iOS'ta formül ve diyagram düzenleme panelleri (Android `FormulaInlineEditor`, `DiagramFocusPanel`).
 * Önceden "Düzenle" formülde yalnız yuva işaretlerini, diyagramda yalnız düzenleme kipini açıyordu; yazı alanı ve
 * düğmeler yoktu. Paneller tuvalin altında açılır, klavye açılınca onunla birlikte yükselir; bütün tuval türlerinde
 * (not alma dahil) çalışır.
 */

/// Seçili formülün düzenleme paneli: yuva (katsayı/bilinmeyen) ya da formülün tamamı yazılır, yazdıkça tuval güncellenir.
struct V56FormulaEditPanel: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var formulas: FormulaController
    @ObservedObject var store: EditorStore
    @State private var text = ""
    @State private var loaded = ""
    @FocusState private var focused: Bool

    private var formula: Stroke? {
        guard let id = formulas.editing, vm.mode == .SELECT || vm.mode == .MOVE else { return nil }
        return store.canvas?.strokes.first { $0.id == id && $0.brushType == .FORMULA }
    }

    var body: some View {
        if let f = formula {
            let source = f.formula?.source ?? ""
            let slots = Formula.slots(source)
            let slot = formulas.activeSlot
            let index = slots.firstIndex { $0.name == slot }
            let hasNext = index.map { $0 + 1 < slots.count } ?? false
            VStack(alignment: .leading, spacing: 8) {
                if slots.count > 1 {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(slots, id: \.name) { s in
                                Button { formulas.focusSlot(s.name) } label: {
                                    Text(s.value.isEmpty ? s.name : s.value).italic().lineLimit(1)
                                        .padding(.horizontal, 10).padding(.vertical, 5)
                                        .background(Capsule().fill(s.name == slot ? Color.accentColor.opacity(0.2) : Color.secondary.opacity(0.12)))
                                }
                                .buttonStyle(.plain)
                                .accessibilityIdentifier("formula_slot_\(s.name)")
                            }
                        }
                    }
                }
                HStack(spacing: 8) {
                    TextField(slot == nil ? L("formula_source") : L("formula_write"), text: $text, axis: slot == nil ? .vertical : .horizontal)
                        .lineLimit(1...4)
                        .font(slot == nil ? .system(.body, design: .monospaced) : .system(.title3, design: .serif).italic())
                        .textFieldStyle(.roundedBorder)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.never)
                        .focused($focused)
                        .submitLabel(hasNext ? .next : .done)
                        .onSubmit { if hasNext { formulas.nextSlot() } else { formulas.closeEditor() } }
                        .accessibilityIdentifier("formula_inline_editor")
                        .onChangeCompat(of: text) { _, t in
                            // yalnız kullanıcının yazdığı değişiklik uygulanır (yükleme formülü değiştirmez)
                            if t == loaded { return }
                            loaded = t
                            if let s = formulas.activeSlot { formulas.setSlot(s, t) } else { formulas.setSource(t) }
                        }
                    if slot != nil {
                        Button { formulas.editSource() } label: { Image(systemName: "function").font(.title3) }
                            .accessibilityLabel(L("formula_source_show"))
                            .accessibilityIdentifier("formula_whole")
                        if hasNext {
                            Button { formulas.nextSlot() } label: { Image(systemName: "arrow.forward.circle").font(.title2) }
                                .accessibilityLabel(L("formula_next_slot"))
                                .accessibilityIdentifier("formula_next")
                        }
                    }
                    Button { formulas.closeEditor() } label: { Image(systemName: "checkmark.circle.fill").font(.title2) }
                        .accessibilityLabel(L("formula_done"))
                        .accessibilityIdentifier("formula_done")
                }
                if formulas.evalError != nil {
                    Text(I18n.tr("tanımsız")).font(.caption).foregroundStyle(.red)
                }
            }
            .padding(10).padding(.trailing, 22)
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 14))
            .overlay(alignment: .topTrailing) { CornerClose(id: "formula_close") { formulas.closeEditor() } }
            .padding(.horizontal, 8).padding(.bottom, 8)
            .onAppear { load(f, slot); focused = true }
            .onChangeCompat(of: slot) { _, s in load(f, s); focused = true }
            .onChangeCompat(of: f.id) { _, _ in load(f, formulas.activeSlot) }
        }
    }

    private func load(_ f: Stroke, _ slot: String?) {
        let source = f.formula?.source ?? ""
        let value = slot.flatMap { s in Formula.slots(source).first { $0.name == s }?.value } ?? (slot == nil ? Formula.plain(source) : "")
        loaded = value
        text = value
    }
}

/// Diyagram düzenleme paneli: odaktaki adımın ya da okun yazısı, adım ekle, bağla, öne çıkar, ok yönü, sil, bitti.
struct V56DiagramEditPanel: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var diagrams: DiagramController
    @ObservedObject var store: EditorStore
    @State private var text = ""
    @FocusState private var focused: Bool

    var body: some View {
        if vm.mode == .DIAGRAM_EDIT, let d = diagrams.selected, let spec = d.diagram {
            let node: DiagramNode? = { if case let .node(id)? = diagrams.focus { return spec.nodes.first { $0.id == id } }; return nil }()
            let edge: DiagramEdge? = { if case let .edge(i)? = diagrams.focus, spec.edges.indices.contains(i) { return spec.edges[i] }; return nil }()
            VStack(alignment: .leading, spacing: 8) {
                if diagrams.linking {
                    Text(L(node == nil ? "mode_hint_diagram_link_source" : "mode_hint_diagram_link")).font(.footnote).foregroundStyle(.secondary)
                } else if node == nil && edge == nil {
                    Text(L("mode_hint_diagram_edit")).font(.footnote).foregroundStyle(.secondary)
                } else {
                    HStack(spacing: 8) {
                        TextField(L(node != nil ? "diagram_steps" : "diagram_arrow_label"), text: $text, axis: .vertical)
                            .lineLimit(1...3)
                            .textFieldStyle(.roundedBorder)
                            .focused($focused)
                            .accessibilityIdentifier("diagram_focus_text")
                            .onChangeCompat(of: text) { _, t in
                                let current = node?.text ?? edge?.label ?? ""
                                if t != current { diagrams.renameFocused(t) }
                            }
                    }
                }
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        action("plus.rectangle", L("diagram_add_step"), "diagram_add_step") { diagrams.addStep() }
                        action("arrow.right", L(diagrams.linking ? "diagram_link_cancel" : "diagram_add_arrow"), "diagram_link", selected: diagrams.linking) { diagrams.startLink() }
                        if node != nil {
                            action("star", L("diagram_focal"), "diagram_focal", selected: diagrams.focusedFocal() == true) { diagrams.toggleFocusedFocal() }
                            action("trash", L("diagram_delete_step"), "diagram_delete_step", danger: true) { diagrams.deleteFocused() }
                        }
                        if edge != nil {
                            action("arrow.left.arrow.right", L("diagram_flip_edge"), "diagram_flip_edge") { diagrams.flipFocusedEdge() }
                            action("trash", L("diagram_delete_arrow"), "diagram_delete_arrow", danger: true) { diagrams.deleteFocused() }
                        }
                        action("checkmark", L("formula_done"), "diagram_done", selected: true) { vm.setMode(.SELECT) }
                    }
                }
            }
            .padding(10).padding(.trailing, 22)
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 14))
            .overlay(alignment: .topTrailing) { CornerClose(id: "diagram_close") { vm.finishAction() } }
            .padding(.horizontal, 8).padding(.bottom, 8)
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("diagram_edit_panel")
            .onAppear { text = node?.text ?? edge?.label ?? "" }
            .onChangeCompat(of: focusKey) { _, _ in text = node?.text ?? edge?.label ?? "" }
        }
    }

    private var focusKey: String {
        switch diagrams.focus {
        case .node(let id)?: return "n:" + id
        case .edge(let i)?: return "e:\(i)"
        case nil: return ""
        }
    }

    private func action(_ icon: String, _ label: String, _ id: String, selected: Bool = false, danger: Bool = false, _ run: @escaping () -> Void) -> some View {
        Button(action: run) {
            Label(label, systemImage: icon).font(.footnote).lineLimit(1)
                .padding(.horizontal, 10).padding(.vertical, 6)
                .foregroundStyle(danger ? Color.red : (selected ? Color.accentColor : Color.primary))
                .background(Capsule().fill(selected ? Color.accentColor.opacity(0.18) : Color.secondary.opacity(0.12)))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
    }
}

/// v56 K10 madde 10.1: alt panellerin köşesindeki küçük kapatma düğmesi.
struct CornerClose: View {
    let id: String
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Image(systemName: "xmark").font(.system(size: 11, weight: .bold)).foregroundStyle(.secondary)
                .frame(width: 26, height: 26).contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .padding(4)
        .accessibilityLabel(L("close"))
        .accessibilityIdentifier(id)
    }
}
