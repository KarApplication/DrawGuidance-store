import Foundation

/// v64 K5–K7 efekt penceresinin efektleri (Android `V64Effects.kt`): 12 kategori, 194 efekt (Kabartma iki kategoride).
struct FxParam {
    let key: String
    let label: String
    let min: Float
    let max: Float
    let def: Float
    var step: Float = 0
    var integer: Bool { step >= 1 }
}

struct FxArgs {
    let def: FxDef
    let values: [String: Float]
    subscript(_ key: String) -> Float { values[key] ?? def.params.first { $0.key == key }?.def ?? 0 }
    func i(_ key: String) -> Int { Fx.round(self[key]) }
}

struct FxDef {
    let id: String
    let category: Int
    let tr: String
    let en: String
    let params: [FxParam]
    let fn: (FxImage, FxArgs) -> FxImage
}

func fxp(_ key: String, _ label: String, _ min: Float, _ max: Float, _ def: Float) -> FxParam { FxParam(key: key, label: label, min: min, max: max, def: def) }
func fxpi(_ key: String, _ label: String, _ min: Int, _ max: Int, _ def: Int) -> FxParam {
    FxParam(key: key, label: label, min: Float(min), max: Float(max), def: Float(def), step: 1)
}
func fxd(_ id: String, _ cat: Int, _ tr: String, _ en: String, _ params: [FxParam] = [], _ fn: @escaping (FxImage, FxArgs) -> FxImage) -> FxDef {
    FxDef(id: id, category: cat, tr: tr, en: en, params: params, fn: fn)
}

enum V64Effects {
    static let categories: [(String, String)] = [
        ("Renk ve ton", "Color & Tone"), ("Bulanıklaştırma", "Blur"), ("Keskinleştirme ve detay", "Sharpen & Detail"),
        ("Gürültü ve doku", "Noise & Texture"), ("Sanatsal efektler", "Artistic"), ("Kenar ve kontur", "Edges & Contours"),
        ("Deformasyon ve geometrik", "Distort & Geometry"), ("Işık ve gölge", "Light & Shadow"), ("Kabartma ve yüzey", "Emboss & Surface"),
        ("Piksel ve renk paleti", "Pixel & Palette"), ("Morfolojik ve şekil işleme", "Morphology"), ("Özel görüntü işleme", "Special"),
    ]

    static let all: [FxDef] = FxColor.defs + FxBlur.defs + FxArt.defs + FxGeo.defs + FxMisc.defs
    private static let byId: [String: FxDef] = Dictionary(uniqueKeysWithValues: all.map { ($0.id, $0) })

    static func find(_ id: String) -> FxDef? { byId[id] }

    static func of(_ category: Int) -> [FxDef] {
        all.filter { $0.category == category } + (category == 9 ? [find("emboss")].compactMap { $0 } : [])
    }

    static func apply(_ id: String, _ src: FxImage, _ values: [String: Float] = [:]) -> FxImage {
        guard let d = find(id), src.w > 0, src.h > 0 else { return src }
        return d.fn(src, FxArgs(def: d, values: values))
    }
}
