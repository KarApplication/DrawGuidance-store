import SwiftUI

/// v59 K24 Seç menüsü vektörel çizimdeki gibi taşınabilir, sekmeli alt panelde (Android: Seç çubuğu alt panel sekmesi);
/// sanatsal çizimde (Düzenle satırı yok) seçimi düzenleyen araçlar (Dönüştür: bozma, çarpıtma, döndürme; yansıma,
/// sıvılaştır, desen, renk ayarı, Nesne) ve dolgu/gradyan da burada.
struct V59SelectPanel: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore

    private var hasSelection: Bool { !store.selectedIds.isEmpty }
    private var artistic: Bool { store.canvas?.kind.simpleChrome == true && store.canvas?.kind != .KIDS }

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 4) {
                ChromeButton(icon: "plus.square.on.square", label: L("duplicate_selection"), enabled: hasSelection, id: "sp_duplicate") { vm.selection.duplicate() }
                ChromeButton(icon: "rotate.right", label: L("mode_rotate"), selected: vm.mode == .ROTATE, enabled: hasSelection, id: "sp_rotate") { vm.chooseMode(.ROTATE) }
                if artistic && vm.v56(.TRANSFORM_PANEL) {
                    ChromeButton(icon: "drop.halffull", label: L("v59_fill_gradient"), enabled: hasSelection, id: "sp_fill_gradient") { vm.fillGradientOpen = true }
                    V56InkEditItems(vm: vm, store: store)
                    V56SelectionEditItems(vm: vm, store: store)
                }
                ChromeButton(icon: "square.stack.3d.up", label: L("group_selection"), enabled: hasSelection, id: "sp_group") { vm.selection.group() }
                ChromeButton(icon: "square.2.layers.3d.top.filled", label: L("order_forward"), enabled: hasSelection, id: "sp_forward") { vm.selection.reorder(1) }
                ChromeButton(icon: "square.2.layers.3d.bottom.filled", label: L("order_backward"), enabled: hasSelection, id: "sp_backward") { vm.selection.reorder(-1) }
                ChromeButton(icon: "eye.slash", label: L("hide_elements"), enabled: hasSelection, id: "sp_hide") { vm.hideElements() }
                ChromeButton(icon: "trash", label: L("delete_selection"), enabled: hasSelection, danger: true, id: "sp_delete") { vm.selection.delete() }
            }
            .padding(.horizontal, 6)
        }
        .accessibilityIdentifier("v59_select_panel")
    }
}

/// v59 K24 seçime (seçim yoksa kağıda) düz renk ya da gradyan dolgu: açılır alanda.
struct V59FillGradientSheet: View {
    @ObservedObject var vm: EditorViewModel
    @Environment(\.inlineClose) private var inlineClose
    @State private var color: Color = .blue

    static let presets: [GradientSpec] = [
        GradientSpec(colors: ["#FFB88C", "#DE6262"]), GradientSpec(colors: ["#43CEA2", "#185A9D"]),
        GradientSpec(colors: ["#F7971E", "#FFD200"]), GradientSpec(colors: ["#8E2DE2", "#4A00E0"]),
        GradientSpec(colors: ["#FFFFFF", "#90CAF9"], angle: 0), GradientSpec(colors: ["#FDFC47", "#24FE41"], radial: true),
        GradientSpec(colors: ["#000000", "#434343"]), GradientSpec(colors: ["#FF5F6D", "#FFC371", "#2193B0"]),
    ]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    ColorPicker(L("fill_tab_color"), selection: Binding(get: { color }, set: { color = $0; vm.style.applyFill($0.hexRGB) }), supportsOpacity: false)
                        .accessibilityIdentifier("fill_tab_color")
                    Text(L("fill_tab_gradient")).font(.subheadline.weight(.semibold))
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 56), spacing: 10)], spacing: 10) {
                        ForEach(Array(Self.presets.enumerated()), id: \.offset) { i, g in
                            Button { vm.applyFillGradient(g) } label: {
                                RoundedRectangle(cornerRadius: 10)
                                    .fill(g.radial
                                          ? AnyShapeStyle(RadialGradient(colors: g.colors.map { Color(hex: $0) ?? .clear }, center: .center, startRadius: 2, endRadius: 30))
                                          : AnyShapeStyle(LinearGradient(colors: g.colors.map { Color(hex: $0) ?? .clear }, startPoint: .leading, endPoint: .trailing)))
                                    .frame(height: 40)
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("fill_gradient_\(i)")
                        }
                    }
                }
                .padding()
            }
            .navigationTitle(L("v59_fill_gradient"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("close")) { if let c = inlineClose { c() } else { vm.fillGradientOpen = false } } } }
        }
        .accessibilityIdentifier("v59_fill_gradient_sheet")
    }
}
