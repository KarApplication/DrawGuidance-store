import Foundation

/// v59 K14e 2B fırça kütüphanesi (Android `PersonalBrushes2D`): kullanıcının kaydettiği kişisel fırçalar ve arama.
enum PersonalBrushes2D {
    struct Brush: Codable, Equatable, Identifiable {
        var id: String
        var name: String
        var base: BrushType
        var size: Float
        var opacity: Float = 1
        var flow: Float = 1
        var strength: Float = 1
        var params: BrushParams? = nil

        init(id: String, name: String, base: BrushType, size: Float, opacity: Float = 1, flow: Float = 1, strength: Float = 1, params: BrushParams? = nil) {
            self.id = id; self.name = name; self.base = base; self.size = size
            self.opacity = opacity; self.flow = flow; self.strength = strength; self.params = params
        }

        init(from decoder: Decoder) throws {
            let c = try decoder.container(keyedBy: AnyKey.self)
            id = try c.req("id"); name = c.v("name", ""); base = c.v("base", .fallback); size = try c.req("size")
            opacity = c.v("opacity", 1); flow = c.v("flow", 1); strength = c.v("strength", 1); params = c.o("params")
        }

        func encode(to encoder: Encoder) throws {
            var c = encoder.container(keyedBy: AnyKey.self)
            try c.r(id, "id"); try c.r(name, "name"); try c.r(base, "base"); try c.r(size, "size")
            try c.e(opacity, "opacity", 1); try c.e(flow, "flow", 1); try c.e(strength, "strength", 1); try c.o(params, "params")
        }
    }

    static let MAX = 60
    static let MAX_NAME = 40

    static func encode(_ list: [Brush]) -> String {
        (try? JSONEncoder().encode(list)).flatMap { String(data: $0, encoding: .utf8) } ?? "[]"
    }

    static func decode(_ text: String?) -> [Brush] {
        guard let text, !text.isEmpty, let data = text.data(using: .utf8) else { return [] }
        return (try? JSONDecoder().decode([Brush].self, from: data)) ?? []
    }

    static func cleanName(_ name: String, _ fallback: String) -> String {
        let t = name.trimmingCharacters(in: .whitespacesAndNewlines)
        return String((t.isEmpty ? fallback.trimmingCharacters(in: .whitespacesAndNewlines) : t).prefix(MAX_NAME))
    }

    static func add(_ list: [Brush], _ brush: Brush) -> [Brush] {
        Array(([brush] + list.filter { $0.id != brush.id && key($0.name) != key(brush.name) }).prefix(MAX))
    }

    /// Büyük/küçük harf ayrımı olmadan aynı ad (Kotlin `equals(ignoreCase = true)`: İ, I, ı ve i bir sayılır).
    private static func key(_ s: String) -> String { s.lowercased().replacingOccurrences(of: "i\u{307}", with: "i").replacingOccurrences(of: "ı", with: "i") }

    static func remove(_ list: [Brush], _ id: String) -> [Brush] { list.filter { $0.id != id } }

    static func rename(_ list: [Brush], _ id: String, _ name: String) -> [Brush] {
        list.map { b in var c = b; if b.id == id { c.name = cleanName(name, b.name) }; return c }
    }

    static func matches(_ label: String, _ query: String) -> Bool {
        let q = fold(query.trimmingCharacters(in: .whitespacesAndNewlines))
        return q.isEmpty || fold(label).contains(q)
    }

    static func fold(_ s: String) -> String {
        var r = s.lowercased()
        for (a, b) in [("ı", "i"), ("i̇", "i"), ("ş", "s"), ("ğ", "g"), ("ü", "u"), ("ö", "o"), ("ç", "c")] { r = r.replacingOccurrences(of: a, with: b) }
        return r
    }
}
