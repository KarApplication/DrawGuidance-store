import Foundation

/// v59 C7 3B Çizim'in tek örnek çizimi: "Büyü köşesi" (Android `Sketch3Example`). Çizim Android'in içerik çekirdeğinde
/// yazılır ve `sketch3-example.d3` olarak uygulamaya gömülür (Android testi dosyanın güncel olduğunu denetler); böylece
/// iki platformda bayt bayt aynıdır. Yalnız 3B Çizim ekranından (⋮ › Örnek çizim) ve 3B Çizimlerim'den açılır.
enum Sketch3Example {
    static let ID = "example-witch-corner"
    static let NAME_KEY = "v59_example_name"
    /// İçerik sürümü (Android ile aynı; değişince 3B Çizimlerim'deki örnek yenilenir).
    static let VERSION = 1
    /// Katman kimlikleri (adları `v59_ex_layer_<kimlik>`).
    static let LAYERS = ["base", "cauldron", "potions", "plants", "details"]

    static let data: Data? = load(Bundle.main)

    static func load(_ bundle: Bundle) -> Data? {
        guard let url = bundle.url(forResource: "sketch3-example", withExtension: "d3") else { return nil }
        return try? Data(contentsOf: url)
    }

    /// Örneğin modeli: [name] çizimin adı, [layerNames] katman kimliğinden arayüz dilindeki ada.
    static func model(name: String? = nil, layerNames: [String: String] = [:], from data: Data? = Sketch3Example.data) -> Model3D? {
        guard let data, var m = try? Model3DCodec.decode(data) else { return nil }
        if let name { m.name = name }
        m.layers = m.layers.map { l in var n = l; if let t = layerNames[l.id] { n.name = t }; return n }
        return m
    }

    /// Uygulamanın dilinde ad ve katman adları.
    static func localizedModel() -> Model3D? {
        model(name: L(NAME_KEY), layerNames: Dictionary(uniqueKeysWithValues: LAYERS.map { ($0, L("v59_ex_layer_\($0)")) }))
    }
}
