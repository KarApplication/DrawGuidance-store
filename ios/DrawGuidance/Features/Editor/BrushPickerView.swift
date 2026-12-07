import PhotosUI
import SwiftUI
import UIKit

/// Fırça seçici (Android fırça menüsü): tuval türünün kategorileri, her fırçanın canlı önizlemesi, boyut,
/// akışkanlık ve opaklık.
struct BrushPickerView: View {
    let kind: CanvasKind
    @Binding var brush: BrushType
    @Binding var size: Double
    @Binding var flow: Double
    @Binding var opacity: Double
    let color: UInt32
    /// v51 gelişmiş ayarlar için seçili fırçanın denetleyicisi (yoksa gelişmiş bölümler gösterilmez).
    var controller: BrushController? = nil
    /// v56 K9 madde 10: fırça seçilince yan sekmede o fırçanın bütün ayarları (verilmezse seçim pencereyi kapatır).
    /// Parametre: ayarlardaki "Değiştir" fırça listesine döner.
    var settingsContent: ((Binding<Bool>) -> AnyView)? = nil
    /// v59 K24 2B fırça ön ayarları (sanatsal ve vektörel çizim): seçili ön ayar ve seçim (nil: gösterilmez).
    var presetSelected: String? = nil
    var onPreset: ((String) -> Void)? = nil
    /// v59 K14e kişisel fırçalar: seçim ve "Bu fırçayı kaydet" (nil: gösterilmez).
    var onPersonal: ((PersonalBrushes2D.Brush) -> Void)? = nil
    var saveCurrent: ((String) -> Void)? = nil
    /// v59 son teslim: yeni fırça ve resimden fırça (ad, resim verisi; kişisel fırça olarak kaydedilir). nil: düğme yok.
    var onNewBrush: (() -> Void)? = nil
    var onImageBrush: ((String, Data) -> Void)? = nil
    @ObservedObject var library: PersonalBrushStore = .shared
    @State private var imageNaming = false
    @State private var imageItem: PhotosPickerItem?
    @State private var savedAs = false
    @Environment(\.dismiss) private var dismiss
    @State private var settingsTab = false
    @State private var query = ""
    @State private var naming = false
    @State private var newName = ""

    var body: some View {
        // v53 fırça penceresi yalnız fırça seçimi içindir: fırçalar kategorilerde, örnek iziyle kart olarak; boy, akış,
        // örtücülük ve gelişmiş ayarlar Özellikler panelinde
        NavigationStack {
            VStack(spacing: 0) {
                if let settingsContent {
                    Picker("", selection: $settingsTab) {
                        Text(L("v56_tab_brushes")).tag(false).accessibilityIdentifier("brush_tab_list")
                        Text(L("v56_tab_brush_settings")).tag(true).accessibilityIdentifier("brush_tab_settings")
                    }
                    .pickerStyle(.segmented)
                    .padding(.horizontal, 16).padding(.top, 8)
                    .accessibilityIdentifier("brush_picker_tabs")
                    if settingsTab {
                        ScrollView {
                            VStack(alignment: .leading, spacing: 14) {
                                // v59 son teslim: ayarları değişen fırça farklı (kişisel) fırça olarak kaydedilir
                                if saveCurrent != nil { saveAsBar }
                                settingsContent(Binding(get: { false }, set: { if $0 { settingsTab = false } }))
                            }
                            .padding(14)
                        }
                        .accessibilityIdentifier("brush_picker_settings")
                    } else { list }
                } else { list }
            }
            .navigationTitle(L("brush_picker_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("close")) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
    }

    private var list: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                // v59 K14e fırça kütüphanesinde arama
                TextField(L("v59_brush_search"), text: $query)
                    .textFieldStyle(.roundedBorder).autocorrectionDisabled()
                    .accessibilityIdentifier("brush_search")
                if !query.trimmingCharacters(in: .whitespaces).isEmpty {
                    searchResults
                } else {
                    browse
                }
            }
            .padding(16)
        }
    }

    @ViewBuilder private var searchResults: some View {
        let personal = onPersonal == nil ? [] : library.brushes.filter { PersonalBrushes2D.matches($0.name, query) }
        let presets = onPreset == nil ? [] : BrushPresets2D.all.filter { PersonalBrushes2D.matches(L($0.nameKey), query) || PersonalBrushes2D.matches($0.id.replacingOccurrences(of: "_", with: " "), query) }
        var seen = Set<BrushType>()
        let types = BrushCategory.forKind(kind).flatMap(\.brushes).filter { seen.insert($0).inserted && PersonalBrushes2D.matches(L($0.titleKey), query) }
        VStack(alignment: .leading, spacing: 10) {
            if personal.isEmpty && presets.isEmpty && types.isEmpty {
                Text(L("v59_brush_search_none")).foregroundStyle(.secondary).accessibilityIdentifier("brush_search_none")
            }
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 10)], spacing: 10) {
                ForEach(personal) { b in personalCard(b) }
                ForEach(presets) { p in presetCard(p) }
                ForEach(types, id: \.self) { t in card(t) }
            }
        }
        .accessibilityIdentifier("brush_search_results")
    }

    /// v59 son teslim: ayarlar sekmesinin üstünde "Farklı fırça olarak kaydet".
    @ViewBuilder private var saveAsBar: some View {
        HStack {
            if naming {
                TextField(L("v59_brush_personal_name"), text: $newName).textFieldStyle(.roundedBorder)
                    .accessibilityIdentifier("brush_save_as_name")
                Button(L("v59_tl_save")) { saveCurrent?(newName); naming = false; savedAs = true }
                    .buttonStyle(.borderedProminent).accessibilityIdentifier("brush_save_as_ok")
            } else {
                if savedAs { Text(L("v59b_brush_saved")).font(.caption).foregroundStyle(Color.accentColor) }
                Spacer()
                Button(L("v59b_brush_save_as")) { naming = true; newName = ""; savedAs = false }
                    .buttonStyle(.bordered).controlSize(.small).accessibilityIdentifier("brush_save_as")
            }
        }
        .accessibilityIdentifier("brush_save_as_bar")
    }

    @ViewBuilder private var personalSection: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L("v59_brush_personal")).font(.subheadline.weight(.semibold))
            // v59 son teslim: yeni fırça, farklı kaydet ve resimden fırça
            if !naming && !imageNaming {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        if let onNewBrush {
                            Button(L("v59b_brush_new")) { onNewBrush(); if settingsContent != nil { settingsTab = true } }
                                .buttonStyle(.borderedProminent).controlSize(.small).accessibilityIdentifier("brush_personal_new")
                        }
                        if saveCurrent != nil {
                            Button(L("v59b_brush_save_as")) { naming = true; newName = "" }
                                .buttonStyle(.bordered).controlSize(.small).accessibilityIdentifier("brush_personal_save")
                        }
                        if onImageBrush != nil {
                            Button(L("v56_image_brush")) { imageNaming = true; newName = "" }
                                .buttonStyle(.bordered).controlSize(.small).accessibilityIdentifier("brush_personal_image")
                        }
                    }
                }
            }
            if naming {
                HStack {
                    TextField(L("v59_brush_personal_name"), text: $newName).textFieldStyle(.roundedBorder)
                        .accessibilityIdentifier("brush_personal_name")
                    Button(L("v59_tl_save")) { saveCurrent?(newName); naming = false }
                        .buttonStyle(.borderedProminent).accessibilityIdentifier("brush_personal_save_ok")
                }
            }
            if imageNaming {
                HStack {
                    TextField(L("v59_brush_personal_name"), text: $newName).textFieldStyle(.roundedBorder)
                        .accessibilityIdentifier("brush_personal_name")
                    PhotosPicker(selection: $imageItem, matching: .images) { Text(L("v59b_brush_pick_image")) }
                        .buttonStyle(.borderedProminent).accessibilityIdentifier("brush_personal_save_ok")
                }
                .onChangeCompat(of: imageItem) { _, it in
                    guard let it else { return }
                    let name = newName
                    Task {
                        if let data = try? await it.loadTransferable(type: Data.self) { onImageBrush?(name, data) }
                        imageItem = nil
                        imageNaming = false
                    }
                }
            }
            if library.brushes.isEmpty {
                Text(L("v59_brush_personal_empty")).font(.caption).foregroundStyle(.secondary)
            }
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 10)], spacing: 10) {
                ForEach(library.brushes) { b in personalCard(b) }
            }
        }
        .accessibilityIdentifier("brush_personal_section")
    }

    private func personalCard(_ b: PersonalBrushes2D.Brush) -> some View {
        let selected = presetSelected == "personal:" + b.id
        return Button {
            onPersonal?(b)
            if settingsContent != nil { settingsTab = true } else { dismiss() }
        } label: {
            VStack(alignment: .leading, spacing: 6) {
                Image(uiImage: BrushPreview.image(b.base, color: color))
                    .resizable().aspectRatio(240 / 72, contentMode: .fit)
                    .frame(maxWidth: .infinity)
                HStack {
                    Image(systemName: BrushSymbols.of(b.base)).font(.caption)
                    Text(b.name).font(.footnote.weight(.medium)).foregroundStyle(.primary).lineLimit(1)
                    Spacer(minLength: 2)
                    Button { library.remove(b.id) } label: { Image(systemName: "xmark.circle") }
                        .buttonStyle(.plain).accessibilityLabel(L("v59_brush_personal_delete"))
                        .accessibilityIdentifier("brush_personal_delete_\(b.id)")
                }
            }
            .padding(10)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(selected ? Color.accentColor.opacity(0.14) : Color(uiColor: .secondarySystemGroupedBackground)))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(selected ? Color.accentColor : .clear, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("brush_personal_\(b.id)")
    }

    @ViewBuilder private var browse: some View {
                if settingsContent == nil {
                    Label(L("v53_brush_settings_in_properties"), systemImage: "slider.horizontal.3")
                        .font(.footnote).foregroundStyle(.secondary)
                }
                if onPersonal != nil { personalSection }
                // v59 K24 ön ayar bölümleri (fırça listesinin üstünde)
                if onPreset != nil {
                    ForEach(BrushPresets2D.Category.allCases, id: \.self) { pc in
                        VStack(alignment: .leading, spacing: 8) {
                            Text(L("v59_bpc_" + pc.rawValue)).font(.subheadline.weight(.semibold))
                                .accessibilityIdentifier("brush_preset_section_\(pc.rawValue)")
                            LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 10)], spacing: 10) {
                                ForEach(BrushPresets2D.of(pc)) { p in presetCard(p) }
                            }
                        }
                    }
                }
                ForEach(BrushCategory.forKind(kind), id: \.self) { cat in
                    VStack(alignment: .leading, spacing: 8) {
                        Text(L(cat.titleKey)).font(.subheadline.weight(.semibold))
                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 10)], spacing: 10) {
                            ForEach(cat.brushes, id: \.self) { type in card(type) }
                        }
                    }
                }
    }

    private func presetCard(_ p: BrushPresets2D.Preset) -> some View {
        let selected = p.id == presetSelected
        return Button {
            onPreset?(p.id)
            if settingsContent != nil { settingsTab = true } else { dismiss() }
        } label: {
            VStack(alignment: .leading, spacing: 6) {
                Image(uiImage: BrushPreview.presetImage(p, color: color))
                    .resizable().aspectRatio(240 / 72, contentMode: .fit)
                    .frame(maxWidth: .infinity)
                HStack {
                    Image(systemName: BrushSymbols.of(p.base)).font(.caption)
                    Text(L(p.nameKey)).font(.footnote.weight(.medium)).foregroundStyle(.primary).lineLimit(1)
                    Spacer(minLength: 2)
                    if selected { Image(systemName: "checkmark.circle.fill").foregroundStyle(Color.accentColor) }
                }
            }
            .padding(10)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(selected ? Color.accentColor.opacity(0.14) : Color(uiColor: .secondarySystemGroupedBackground)))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(selected ? Color.accentColor : .clear, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("brush_preset_\(p.id)")
    }

    private func card(_ type: BrushType) -> some View {
        let selected = presetSelected == nil && type == brush
        return Button {
            brush = type
            size = Double(type.defaultSize)
            if settingsContent != nil { settingsTab = true } else { dismiss() }
        } label: {
            VStack(alignment: .leading, spacing: 6) {
                Image(uiImage: BrushPreview.image(type, color: color))
                    .resizable().aspectRatio(240 / 72, contentMode: .fit)
                    .frame(maxWidth: .infinity)
                HStack {
                    Text(L(type.titleKey)).font(.footnote.weight(.medium)).foregroundStyle(.primary).lineLimit(1)
                    Spacer(minLength: 2)
                    if selected { Image(systemName: "checkmark.circle.fill").foregroundStyle(Color.accentColor) }
                }
            }
            .padding(10)
            .background(RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(selected ? Color.accentColor.opacity(0.14) : Color(uiColor: .secondarySystemGroupedBackground)))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(selected ? Color.accentColor : .clear, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("brush_\(type.rawValue)")
    }
}

/// Seçicideki fırça önizlemesi: dalgalı örnek çizgi, gerçek fırça motoruyla.
enum BrushPreview {
    private static let cache: NSCache<NSString, UIImage> = {
        let c = NSCache<NSString, UIImage>()
        c.countLimit = 80
        MemoryHygiene.register(editor: false) { c.removeAllObjects() }
        return c
    }()

    /// v59 K24 ön ayarın örnek izi (ön ayarın boyut, opaklık, uç, dinamik ve gren ayarlarıyla).
    static func presetImage(_ p: BrushPresets2D.Preset, color: UInt32) -> UIImage {
        let key = "preset-\(p.id)-\(color)" as NSString
        if let img = cache.object(forKey: key) { return img }
        let w: CGFloat = 240, h: CGFloat = 72
        let pts = (0...40).map { i -> StrokePoint in
            let t = Float(i) / 40
            return StrokePoint(16 + t * Float(w - 32), Float(h) / 2 + sin(t * 2 * .pi) * 14, pressure: 0.35 + 0.65 * sin(t * .pi))
        }
        let s = Stroke(id: "preset-" + p.id, points: pts, colorHex: ArgbColor.hexRGB(color), brushType: p.base, sizePx: min(p.size, 26),
                       opacity: p.opacity, order: 0, flow: p.flow, strength: p.strength, params: p.params)
        let cg = Bitmaps.draw(Int(w), Int(h)) { c in StrokeRenderer.drawStrokeList(c, [s]) }
        let img = UIImage(cgImage: cg)
        cache.setObject(img, forKey: key)
        return img
    }

    static func image(_ type: BrushType, color: UInt32) -> UIImage {
        let key = "\(type.rawValue)-\(color)" as NSString
        if let img = cache.object(forKey: key) { return img }
        let w: CGFloat = 240, h: CGFloat = 72
        var xs: [Float] = [], ys: [Float] = []
        for i in 0...40 {
            let t = Float(i) / 40
            xs.append(16 + t * Float(w - 32)); ys.append(Float(h) / 2 + sin(t * 2 * .pi) * 14)
        }
        let size = min(type.defaultSize, 26)
        let cg = Bitmaps.draw(Int(w), Int(h)) { c in
            if type.isHelper {
                // v51 yardımcı fırça: renkli bir zemin çizilir, fırça onun üstünde etkisini gösterir
                StrokeRenderer.drawStrokeList(c, helperSample(type, color: color, xs: xs, ys: ys, w: Float(w), h: Float(h)))
            } else {
                BrushPainter.paint(c, xs: xs, ys: ys, color: color, type: type, sizePx: size, opacity: 1, seed: type.rawValue.javaHashCode,
                                   flow: 1, strength: 1)
            }
        }
        let img = UIImage(cgImage: cg)
        cache.setObject(img, forKey: key)
        return img
    }

    /// v51 yardımcı fırça örneği: üç renkli şerit ve üstünde dalga biçiminde yardımcı fırça izi.
    private static func helperSample(_ type: BrushType, color: UInt32, xs: [Float], ys: [Float], w: Float, h: Float) -> [Stroke] {
        func line(_ id: String, _ y: Float, _ hex: String) -> Stroke {
            Stroke(id: id, points: (0...20).map { StrokePoint(12 + Float($0) * (w - 24) / 20, y) }, colorHex: hex, brushType: .MARKER,
                   sizePx: 13, opacity: 1, order: 0)
        }
        let ink = String(format: "#%06X", color & 0xFFFFFF)
        let fx = Stroke(id: "pv-fx-\(type.rawValue)", points: zip(xs, ys).map { StrokePoint($0, $1) }, colorHex: ink, brushType: type,
                        sizePx: 22, opacity: 1, order: 1)
        return [line("pv-a", h * 0.28, "#E4572E"), line("pv-b", h * 0.5, ink), line("pv-c", h * 0.72, "#2E86AB"), fx]
    }
}
