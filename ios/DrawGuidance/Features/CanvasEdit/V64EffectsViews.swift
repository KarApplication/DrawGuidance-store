import SwiftUI

extension EditorViewModel {
    private var fxSingleImage: Bool { store.selection.count == 1 && store.selectedStroke { $0.brushType == .IMAGE } != nil }

    /// Efektin hedefi (Android `fxTargetIds`): seçili elemanlar; seçim yoksa sanatsal çizimde etkin katman, ötekilerde sayfa.
    func fxTargetIds() -> Set<String>? {
        guard let c = store.canvas else { return nil }
        if !store.selection.isEmpty { return store.selection }
        let artistic = c.kind == .SIMPLE_ART, active = store.activeLayer
        let ids = Set(c.strokes.filter { !$0.hidden && $0.brushType != .ERASER && (!artistic || Layers.of($0, c.layers) == active) }.map(\.id))
        return ids.isEmpty ? nil : ids
    }

    func fxPreviewSource(_ maxSide: Int) async -> Texture? {
        if fxSingleImage { return await images.selectedPreviewSource(maxSide) }
        guard let ids = fxTargetIds() else { return nil }
        return await images.preview(ids, maxSide)
    }

    /// Efekti uygular: seçili resme doğrudan; öteki elemanlar önce tek resme çevrilir, sonra efekt.
    @discardableResult
    func applyFx(_ id: String, _ values: [String: Float]) -> Bool {
        if fxSingleImage { images.fxSelected(id, values); return true }
        guard let ids = fxTargetIds() else { return false }
        Task { @MainActor in
            guard await images.rasterize(ids) != nil else { return }
            images.fxSelected(id, values)
        }
        return true
    }

    /// Palet çıkarma: hedefin baskın renkleri renk paletine eklenir.
    func extractPalette(_ colors: Int) {
        Task { @MainActor in
            guard let t = await fxPreviewSource(256) else { return }
            let pal = Fx.palette(FxImage(t.w, t.h, t.px), colors)
            for c in pal { deps.palette.add(String(format: "#%06X", c & 0xFFFFFF)) }
            emit(.message(I18n.trf("{0} renk palete eklendi", pal.count)))
        }
    }
}

/// v64 K5–K7 efekt seçme penceresi (Android `V64EffectsSheet`): 12 kategori, efektler, ayarlar, canlı önizleme; Uygula,
/// Sıfırla, İptal.
struct V64EffectsSheet: View {
    @ObservedObject var vm: EditorViewModel
    @Environment(\.dismiss) private var dismiss
    @State private var category = 1
    @State private var effectId = V64Effects.of(1)[0].id
    @State private var values: [String: Float] = [:]
    @State private var base: FxImage?
    @State private var preview: CGImage?
    @State private var missing = false
    @State private var busy = false

    private var key: String { effectId + values.sorted { $0.key < $1.key }.map { "\($0.key)=\($0.value)" }.joined(separator: ",") }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 14).fill(Color.secondary.opacity(0.12))
                        if let p = preview { Image(decorative: p, scale: 1).resizable().scaledToFit() }
                        if missing { Text(L("v64_fx_no_target")).foregroundStyle(.secondary) }
                        if busy { ProgressView() }
                    }
                    .frame(height: 200)
                    .accessibilityIdentifier("v64_fx_preview")
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(1...12, id: \.self) { i in
                                chip(I18n.tr(V64Effects.categories[i - 1].0), category == i, "v64_fx_cat_\(i)") {
                                    category = i; effectId = V64Effects.of(i)[0].id; values = [:]
                                }
                            }
                        }
                    }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(V64Effects.of(category), id: \.id) { d in
                                chip(I18n.tr(d.tr), effectId == d.id, "v64_fx_\(d.id)") { effectId = d.id; values = [:] }
                            }
                        }
                    }
                    if let d = V64Effects.find(effectId), !d.params.isEmpty {
                        Text(L("v64_fx_settings")).font(.caption.bold()).foregroundStyle(.secondary)
                        ForEach(d.params, id: \.key) { p in
                            let v = values[p.key] ?? p.def
                            HStack {
                                Text(I18n.tr(p.label)).font(.subheadline).frame(width: 110, alignment: .leading)
                                Slider(value: Binding(get: { Double(v) }, set: { x in values[p.key] = p.integer ? Float(Fx.round(Float(x))) : Float(x) }),
                                       in: Double(p.min)...Double(p.max))
                                    .accessibilityIdentifier("v64_fx_param_\(p.key)")
                                Text(p.integer ? "\(Int(v))" : String(format: "%.2f", v)).font(.caption).foregroundStyle(.secondary).frame(width: 48)
                            }
                        }
                    }
                    HStack {
                        Button(L("v64_fx_reset")) { values = [:] }.buttonStyle(.bordered).accessibilityIdentifier("v64_fx_reset")
                        Spacer()
                        Button(L("v64_fx_apply")) {
                            if effectId == "palette_extraction" { vm.extractPalette(Int(values["colors"] ?? 6)) }
                            vm.applyFx(effectId, values); dismiss()
                        }
                        .buttonStyle(.borderedProminent).disabled(missing).accessibilityIdentifier("v64_fx_apply")
                    }
                }
                .padding(16)
            }
            .navigationTitle(L("v64_fx_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(L("close")) { dismiss() } } }
        }
        .presentationDetents([.large])
        .accessibilityIdentifier("v64_fx_sheet")
        .task {
            guard let t = await vm.fxPreviewSource(320) else { missing = true; return }
            base = FxImage(t.w, t.h, t.px)
        }
        .task(id: key + (base == nil ? "" : "b")) {
            guard let src = base else { return }
            try? await Task.sleep(nanoseconds: 120_000_000)
            if Task.isCancelled { return }
            busy = true
            let id = effectId, vals = values, w = src.w, h = src.h, px = src.px
            let out: (w: Int, h: Int, px: [UInt32]) = await Task.detached(priority: .userInitiated) {
                let o = V64Effects.apply(id, FxImage(w, h, px), vals); return (o.w, o.h, o.px)
            }.value
            if Task.isCancelled { busy = false; return }
            preview = Bitmaps.image(argb: out.px, out.w, out.h)
            busy = false
        }
    }

    private func chip(_ text: String, _ on: Bool, _ id: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(text).font(.subheadline).padding(.horizontal, 12).padding(.vertical, 7)
                .background(Capsule().fill(on ? Color.accentColor.opacity(0.2) : Color.secondary.opacity(0.1)))
                .overlay(Capsule().stroke(on ? Color.accentColor : Color.clear, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
    }
}
