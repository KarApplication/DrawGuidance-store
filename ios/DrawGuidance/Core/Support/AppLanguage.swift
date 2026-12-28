import Foundation

/// v66 uygulamanın dilleri (Android `AppLanguage`). Girdiler `tools/i18n/languages.json` kataloğundan `generate.py` ile
/// yazılır; yalnız çevirisi tam olan diller bulunur. Elle düzenlemeyin.
struct AppLanguage: Hashable, Identifiable {
    /// Uygulamadaki kod (Android ile aynı).
    let code: String
    /// Dilin kendi adı.
    let name: String
    let english: String
    /// BCP-47 yerel ayarı.
    let tag: String
    /// Dil paketinin (ve varsa `.lproj` klasörünün) adı.
    let pack: String
    let rtl: Bool

    var id: String { code }
    var locale: Locale { Locale(identifier: tag) }

    static let all: [AppLanguage] = [
        // <diller>
        // </diller>
    ]

    private static let index: [String: AppLanguage] = Dictionary(uniqueKeysWithValues: all.map { ($0.code.lowercased(), $0) })

    static let english: AppLanguage = by("en")!
    static let turkish: AppLanguage = by("tr")!

    static func by(_ code: String?) -> AppLanguage? { code.flatMap { index[$0.lowercased()] } }
    static func by(pack: String) -> AppLanguage? { all.first { $0.pack == pack } }

    /// Aynı dilin sistemde kullanılan öteki kodları (eski ISO kodları ve kapsayan diller).
    private static let aliases = ["iw": "he", "in": "id", "ji": "yi", "jw": "jv", "tl": "fil", "no": "nb", "nn": "nb", "tw": "ak",
                                  "sh": "sr", "prs": "fa", "arb": "ar", "cmn": "zh"]

    /// Yerel ayar etiketinin (`pt-PT`, `zh-Hant-TW`, `iw`) uygulamadaki dili: önce yazı/bölge, sonra dilin kendisi.
    static func match(_ tag: String?) -> AppLanguage? {
        let parts = (tag ?? "").replacingOccurrences(of: "_", with: "-").split(separator: "-").map(String.init)
        guard let first = parts.first?.lowercased() else { return nil }
        let lang = aliases[first] ?? first
        let rest = parts.dropFirst().map { $0.lowercased() }
        if lang == "zh", !rest.contains("hans"), rest.contains(where: { ["hant", "tw", "hk", "mo"].contains($0) }), let t = by("zh-TW") { return t }
        for r in rest { if let v = by(lang + "-" + r) { return v } }
        return by(lang)
    }

    /// Kullanıcının istediği dil ve o an gösterilebilen dil: `wanted` tercih sırasındaki ilk desteklenen dil; paketi
    /// cihazda değilse uygulama paket inene kadar tercihlerdeki ilk kurulu dilde, o da yoksa İngilizce açılır.
    static func resolve(_ preferred: [String], available: (AppLanguage) -> Bool) -> (wanted: AppLanguage, active: AppLanguage) {
        let list = preferred.compactMap(match)
        let wanted = list.first ?? english
        return (wanted, available(wanted) ? wanted : list.first(where: available) ?? english)
    }
}
