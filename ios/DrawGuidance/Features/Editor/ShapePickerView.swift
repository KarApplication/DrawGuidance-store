import SwiftUI
import UIKit

/// Seçicideki bir kategori (Android `ShapeRegistry.PickerCategory`).
struct PickerCategory: Identifiable {
    let id: String
    let title: String
    let section: String
    let items: [String]
}

enum ShapePicker {
    static let FLOWCHART = "gen_flowchart"
    /// v59 C13 çizim yardımcıları kategorisi (Android `GeneralShapes.DRAWING_AIDS`).
    static let DRAWING_AIDS = "gen_drawing_aids"
    static let FEATURED_ID = "featured"

    /// v59 C13 seçicinin en üstündeki "Öne çıkanlar" (Android `GeneralShapes.FEATURED` ile aynı sıra; Android testi
    /// `V59K18Test` iki listeyi karşılaştırır).
    static let FEATURED: [String] = [
        "gen.thirds_grid", "gen.golden_spiral", "gen.perspective_1pt", "gen.perspective_2pt_box", "gen.figure_mannequin",
        "gen.head_proportions", "gen.hand_guide", "gen.light_sphere", "gen.box_ellipse", "gen.cylinder_guide",
        "gen.flower_guide", "gen.tree_guide", "gen.rain_lines", "gen.callout_oval", "gen.callout_cloud", "gen.sparkle",
        "gen.cloud", "gen.sun", "gen.crescent", "gen.lightning", "gen.heart_outline", "gen.arrow_curved", "gen.frame",
    ]

    /// v59 C13 "Yeni" etiketli şekiller: çizim yardımcıları kategorisinin şekilleri (kayıt kimlikleriyle).
    static let newIds: Set<String> = Set(
        (ShapeLibrary.shared.categories.first { $0.id == DRAWING_AIDS }?.shapes ?? []).map { ShapeLibrary.PREFIX + $0.id }
    )

    static func isNew(_ id: String) -> Bool { newIds.contains(id) }

    /// Tuval türünün seçici kategorileri (Android `ShapeRegistry.categories` kütüphane bölümü).
    static func categories(_ kind: CanvasKind) -> [PickerCategory] {
        if kind == .SIMPLE_NOTES { return categories(.NOTES) }
        // v64 K4 madde 6.1 (Android `ShapeRegistry.artisticCategories` / `vectorCategories`)
        if kind == .SIMPLE_ART { return artisticCategories() }
        if kind == .ART { return vectorCategories() }
        // Yerleşik temel şekil kategorileri önce; not tuvalinde grafikler ve eğriler
        let builtins = ShapeCategory.forKind(kind).filter { $0 != .NOTE_GRAPHS }.map {
            PickerCategory(id: $0.rawValue, title: L($0.titleKey), section: "Temel", items: $0.shapes.map(\.rawValue))
        }
        var graphs: [PickerCategory] = []
        if kind == .NOTES {
            graphs.append(PickerCategory(id: "graphs", title: I18n.tr("Grafikler"), section: "Grafik", items: GraphShapes.graphItems))
            graphs.append(PickerCategory(id: "curves", title: I18n.tr("Grafik eğrileri"), section: "Grafik", items: GraphShapes.curveItems))
        }
        // v59 C13 resim tuvallerinde en üstte öne çıkanlar
        let featured: [PickerCategory] = (kind == .ART || kind == .SIMPLE_ART)
            ? [PickerCategory(id: FEATURED_ID, title: I18n.tr("Öne çıkanlar"), section: "Temel", items: FEATURED.map { ShapeLibrary.PREFIX + $0 })]
            : []
        return featured + builtins + graphs + libraryCategories(kind)
    }

    /// v64 K23 Temel not tuvalinde görünen kategoriler: ileri ders şekilleri çıkar, boş kalan kategori gizlenir.
    static func categories(_ kind: CanvasKind, basicLessons: Bool) -> [PickerCategory] {
        let all = categories(kind)
        if !basicLessons || !kind.isNotes { return all }
        return all.compactMap { c in
            let items = c.items.filter(LessonLevel.basic)
            return items.isEmpty ? nil : PickerCategory(id: c.id, title: c.title, section: c.section, items: items)
        }
    }

    static let ART_NATURE = "art_nature"
    static let ART_OBJECTS = "art_objects"
    static let LOGO = "gen_logo"
    static let TYPOGRAPHY = "gen_typography"

    private static func libItems(_ ids: [String]) -> [String] {
        ids.flatMap { id in (ShapeLibrary.shared.categories.first { $0.id == id }?.shapes ?? []).map { ShapeLibrary.PREFIX + $0.id } }
    }

    /// Sanatsal çizim: çizim kılavuzları, doğa, nesneler.
    static func artisticCategories() -> [PickerCategory] {
        let lib = ShapeLibrary.shared
        var out: [PickerCategory] = []
        if let aids = lib.categories.first(where: { $0.id == DRAWING_AIDS }) {
            out.append(PickerCategory(id: aids.id, title: I18n.tr(aids.title), section: "Temel", items: aids.shapes.map { ShapeLibrary.PREFIX + $0.id }))
        }
        func uniq(_ a: [String]) -> [String] { var seen = Set<String>(); return a.filter { seen.insert($0).inserted } }
        out.append(PickerCategory(id: ART_NATURE, title: I18n.tr("Doğa"), section: "Temel",
                                  items: uniq(ShapeCategory.SIMPLE_ART_NATURE.shapes.map(\.rawValue) + libItems(["draw_nature", "draw_animals"]))))
        out.append(PickerCategory(id: ART_OBJECTS, title: I18n.tr("Nesneler"), section: "Temel",
                                  items: uniq(ShapeCategory.SIMPLE_ART_THINGS.shapes.map(\.rawValue) + libItems(["draw_objects", "draw_food", "draw_vehicles", "draw_city"]))))
        return out
    }

    /// Vektörel çizim: temel şekiller ve genel tasarım öğeleri, logo, tipografi (çizim yardımcıları yok).
    static func vectorCategories() -> [PickerCategory] {
        var out = [PickerCategory(id: ShapeCategory.ART_GENERAL.rawValue, title: L(ShapeCategory.ART_GENERAL.titleKey), section: "Temel",
                                  items: ShapeCategory.ART_GENERAL.shapes.map(\.rawValue))]
        out += ShapeLibrary.shared.categories.filter { $0.id.hasPrefix("gen_") && $0.id != DRAWING_AIDS }.map {
            PickerCategory(id: $0.id, title: I18n.tr($0.title), section: "Temel", items: $0.shapes.map { ShapeLibrary.PREFIX + $0.id })
        }
        return out
    }

    private static func libraryCategories(_ kind: CanvasKind) -> [PickerCategory] {
        let lib = ShapeLibrary.shared
        func cat(_ c: LibCategory, _ fallback: String) -> PickerCategory {
            PickerCategory(id: c.id, title: I18n.tr(c.title), section: c.section.isEmpty ? fallback : c.section,
                           items: c.shapes.map { ShapeLibrary.PREFIX + $0.id })
        }
        switch kind {
        case .ART, .SIMPLE_ART:
            // v42 resim tuvallerinde yalnız genel şekiller; basit resimde akış şeması yok
            return lib.categories
                .filter { $0.id.hasPrefix("gen_") && (kind == .ART || $0.id != FLOWCHART) }
                .map { cat($0, "Temel") }
        case .KIDS:
            return lib.forAudience(.KIDS).filter(\.listed).map { cat($0, "Çocuklar") }
        default:
            let audience: Audience = kind.isNotes ? .NOTES : .ART
            return lib.categories
                .filter { $0.listed && ($0.audience == audience || $0.audience == .BOTH) }
                .map { cat($0, "Diğer") }
        }
    }

    private static let thumbs: NSCache<NSString, UIImage> = {
        let c = NSCache<NSString, UIImage>()
        c.countLimit = 240
        MemoryHygiene.register(editor: false) { c.removeAllObjects() }
        return c
    }()

    /// Seçicideki küçük resim (koyu kalemle, dolgusuz).
    static func thumbnail(_ id: String, side: CGFloat = 64) -> UIImage? {
        let key = "\(id)@\(side)" as NSString
        if let img = thumbs.object(forKey: key) { return img }
        let pad: Float = 6
        let s = Float(side)
        let start: P, end: P
        if ShapeFactory.fit(id) == .LINE {
            start = P(pad, s / 2); end = P(s - pad, s / 2)
        } else {
            let a = ShapeFactory.fit(id) == .SQUARE ? 1 : ShapeFactory.aspect(id)
            let w = a >= 1 ? s - 2 * pad : (s - 2 * pad) * a
            let h = a >= 1 ? (s - 2 * pad) / a : s - 2 * pad
            start = P((s - w) / 2, (s - h) / 2); end = P((s + w) / 2, (s + h) / 2)
        }
        guard let stroke = ShapeFactory.fromPaths(id, ShapeFactory.paths(id, start, end),
                                                  style: ShapeStyle(strokeColorHex: "#2A2A33", strokeWidth: 1.2),
                                                  graph: nil, id: "thumb-\(id)", order: 0) else { return nil }
        let img = UIGraphicsImageRenderer(size: CGSize(width: side, height: side)).image { r in
            ShapeRenderer.draw(r.cgContext, stroke, cache: false)
        }
        thumbs.setObject(img, forKey: key)
        return img
    }
}

/// Şekil seçici: kategoriler sekmeli, şekiller ızgarada (Android `ShapePickerModal` sadeleştirilmiş).
struct ShapePickerView: View {
    let kind: CanvasKind
    /// v52 not almada grafikler ayrı pencerede: true yalnız grafikler, false grafikler hariç, nil hepsi.
    var graphs: Bool? = nil
    /// v52 başlık (nil: Şekiller).
    var title: String? = nil
    /// v64 K23 Temel not tuvali: yalnız lise düzeyi ders şekilleri.
    var basicLessons = false
    let onPick: (String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var selected: String?
    @State private var query = ""

    static let GRAPH_CATEGORIES: Set<String> = ["graphs", "curves"]

    private var cats: [PickerCategory] {
        let all = ShapePicker.categories(kind, basicLessons: basicLessons)
        switch graphs {
        case nil: return all
        case true?: return all.filter { Self.GRAPH_CATEGORIES.contains($0.id) }
        case false?: return all.filter { !Self.GRAPH_CATEGORIES.contains($0.id) }
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(cats) { c in
                            Button(c.title) { selected = c.id }
                                .buttonStyle(.bordered)
                                .tint(c.id == current?.id ? .accentColor : .secondary)
                                .accessibilityIdentifier("shape_cat_\(c.id)")
                        }
                    }.padding(.horizontal, 12).padding(.vertical, 8)
                }
                .accessibilityIdentifier("shape_categories")
                ScrollView {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 72), spacing: 10)], spacing: 10) {
                        ForEach(items, id: \.self) { id in
                            Button {
                                onPick(id)
                                dismiss()
                            } label: {
                                VStack(spacing: 4) {
                                    if let img = ShapePicker.thumbnail(id) {
                                        Image(uiImage: img).resizable().scaledToFit().frame(width: 56, height: 56)
                                    }
                                    Text(ShapeFactory.title(id))
                                        .font(.caption2).lineLimit(2).multilineTextAlignment(.center)
                                }
                                .frame(maxWidth: .infinity, minHeight: 88)
                                .background(RoundedRectangle(cornerRadius: 10).fill(Color(white: 0.96)))
                                .overlay(alignment: .topTrailing) {
                                    // v59 C13 yeni şekil etiketi
                                    if ShapePicker.isNew(id) {
                                        Text(L("v59_shape_new")).font(.caption2.weight(.semibold)).foregroundStyle(.white)
                                            .padding(.horizontal, 5).padding(.vertical, 1)
                                            .background(Color.accentColor, in: RoundedRectangle(cornerRadius: 6)).padding(4)
                                            .accessibilityIdentifier("shape_new_\(id)")
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("shape_\(id)")
                        }
                    }.padding(12)
                }
            }
            .searchable(text: $query)
            .navigationTitle(title.map { Text($0) } ?? Text(LocalizedStringKey("shapes.title")))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(LocalizedStringKey("common.close")) { dismiss() } } }
        }
    }

    private var current: PickerCategory? { cats.first { $0.id == selected } ?? cats.first }

    /// Arama tüm kategorilerde ad ve etiketlerde yapılır (Android `ShapePickerFilter`).
    private var items: [String] {
        let q = query.trimmed.lowercased(with: Locale(identifier: "tr"))
        if q.isEmpty { return current?.items ?? [] }
        var seen = Set<String>()
        return cats.flatMap(\.items).filter { id in
            guard seen.insert(id).inserted else { return false }
            let tags = ShapeLibrary.shared.find(id)?.tags ?? []
            let text = ([ShapeFactory.title(id)] + tags).joined(separator: " ").lowercased(with: Locale(identifier: "tr"))
            return text.contains(q)
        }
    }
}
