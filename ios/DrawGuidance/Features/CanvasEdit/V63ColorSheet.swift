import SwiftUI

/// v63 Çiz menüsündeki (basit modlarda orta menüdeki) Renk penceresi (Android `V63ColorSheet`): iki sekme. "Çizim rengi"
/// fırçanın ve yeni şekillerin rengi; "Arka plan rengi" kâğıdın rengi. Hızlı renkler ve sistem renk seçici; seçilen renk
/// hemen uygulanır.
struct V63ColorSheet: View {
    enum Target: String, CaseIterable { case draw, background }

    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @ObservedObject var brush: BrushController
    @Environment(\.dismiss) private var dismiss
    @State private var target: Target = .draw
    /// v64 K4e sanatsal ve vektörel çizimde yalnız fırça rengi.
    private var brushOnly: Bool { V64BucketRules.applies(store.canvas?.kind) }

    static let quick = ["#1E1E1E", "#FFFFFF", "#E53935", "#FB8C00", "#FDD835", "#43A047", "#00897B", "#1E88E5", "#3949AB", "#8E24AA", "#D81B60", "#6D4C41"]

    private var current: String {
        target == .draw ? brush.settings.colorHex : (store.canvas?.pagePaperHex ?? "#FFFFFF")
    }

    private func apply(_ hex: String) {
        let h = hex.uppercased()
        if target == .draw {
            // Silgi seçiliyken renk seçilirse fırçaya dönülür (renk fırça ve şekil içindir)
            if brush.settings.brushType == .ERASER { brush.toggleEraser() }
            vm.updateBrushColor(h)
        } else {
            vm.setBackgroundColor(h, coalesce: "v63_bg_color")
        }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    if !brushOnly { Picker("", selection: $target) {
                        Text(L("v63_color_draw")).tag(Target.draw)
                        Text(L("v63_color_bg")).tag(Target.background)
                    }
                    .pickerStyle(.segmented)
                    .accessibilityIdentifier("v63_color_tabs") }
                    Text(L(target == .draw ? "v63_color_draw_hint" : "v63_color_bg_hint")).font(.caption).foregroundStyle(.secondary)
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 6), spacing: 10) {
                        ForEach(Self.quick, id: \.self) { hex in
                            let on = hex.caseInsensitiveCompare(current) == .orderedSame
                            Button { apply(hex) } label: {
                                Circle().fill(Color(hex: hex) ?? .black)
                                    .frame(width: 36, height: 36)
                                    .overlay(Circle().stroke(on ? Color.accentColor : Color.secondary.opacity(0.4), lineWidth: on ? 3 : 1))
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("v63_quick_\(hex.dropFirst())")
                        }
                    }
                    ColorPicker(L("v63_color_title"), selection: Binding(
                        get: { Color(hex: current) ?? .black },
                        set: { apply($0.hexRGB) }), supportsOpacity: false)
                        .accessibilityIdentifier("v63_color_picker")
                }
                .padding(16)
            }
            .navigationTitle(L(brushOnly ? "v64_brush_color" : "v63_color"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("close")) { vm.store.endCoalesce(); dismiss() } } }
        }
        .presentationDetents([.medium, .large])
        .accessibilityIdentifier("v63_color_sheet")
    }
}
