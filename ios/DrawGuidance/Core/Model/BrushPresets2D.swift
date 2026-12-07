import Foundation

/// v59 K24 2B fırça ön ayarları (Android `BrushPresets2D` ile aynı tablo: `brush-presets-2d.json`). Her ön ayar var olan
/// bir fırça türünün (`base`) üstüne boyut, opaklık, akışkanlık, güç ve görünüm ayarlarıdır; adlar `v59_bp_<id>`.
enum BrushPresets2D {
    enum Category: String, CaseIterable, Codable { case PENCILS, INKING, CALLIGRAPHY, MARKERS, PAINTING }

    struct Preset: Codable, Equatable, Identifiable {
        let id: String
        let cat: Category
        let base: BrushType
        let size: Float
        var opacity: Float = 1
        var flow: Float = 1
        var strength: Float = 1
        var params: BrushParams? = nil

        var nameKey: String { "v59_bp_\(id)" }

        enum CodingKeys: String, CodingKey { case id, cat, base, size, opacity, flow, strength, params }

        init(from decoder: Decoder) throws {
            let c = try decoder.container(keyedBy: CodingKeys.self)
            id = try c.decode(String.self, forKey: .id)
            cat = try c.decode(Category.self, forKey: .cat)
            base = try c.decode(BrushType.self, forKey: .base)
            size = try c.decode(Float.self, forKey: .size)
            opacity = try c.decodeIfPresent(Float.self, forKey: .opacity) ?? 1
            flow = try c.decodeIfPresent(Float.self, forKey: .flow) ?? 1
            strength = try c.decodeIfPresent(Float.self, forKey: .strength) ?? 1
            params = try c.decodeIfPresent(BrushParams.self, forKey: .params)
        }
    }

    private struct Table: Decodable { let version: Int; let presets: [Preset] }

    static func parse(_ data: Data) -> [Preset] { (try? JSONDecoder().decode(Table.self, from: data))?.presets ?? [] }

    static let all: [Preset] = {
        guard let url = Bundle.main.url(forResource: "brush-presets-2d", withExtension: "json") ?? Bundle(for: Marker.self).url(forResource: "brush-presets-2d", withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return [] }
        return parse(data)
    }()

    static func byId(_ id: String?) -> Preset? { id.flatMap { k in all.first { $0.id == k } } }

    static func of(_ c: Category) -> [Preset] { all.filter { $0.cat == c } }

    private final class Marker {}
}
