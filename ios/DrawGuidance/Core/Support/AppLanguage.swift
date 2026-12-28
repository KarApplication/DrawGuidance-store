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
        AppLanguage(code: "tr", name: "Türkçe", english: "Turkish", tag: "tr-TR", pack: "tr", rtl: false),
        AppLanguage(code: "en", name: "English", english: "English", tag: "en-US", pack: "en", rtl: false),
        AppLanguage(code: "zh", name: "中文（简体）", english: "Chinese (Simplified)", tag: "zh-CN", pack: "zh-Hans", rtl: false),
        AppLanguage(code: "ja", name: "日本語", english: "Japanese", tag: "ja-JP", pack: "ja", rtl: false),
        AppLanguage(code: "ru", name: "Русский", english: "Russian", tag: "ru-RU", pack: "ru", rtl: false),
        AppLanguage(code: "ko", name: "한국어", english: "Korean", tag: "ko-KR", pack: "ko", rtl: false),
        AppLanguage(code: "hi", name: "हिन्दी", english: "Hindi", tag: "hi-IN", pack: "hi", rtl: false),
        AppLanguage(code: "kk", name: "Қазақша", english: "Kazakh", tag: "kk-KZ", pack: "kk", rtl: false),
        AppLanguage(code: "ar", name: "العربية", english: "Arabic", tag: "ar", pack: "ar", rtl: true),
        AppLanguage(code: "ab", name: "аԥсшәа", english: "Abkhaz", tag: "ab", pack: "ab", rtl: false),
        AppLanguage(code: "ace", name: "Bahsa Acèh", english: "Acehnese", tag: "ace", pack: "ace", rtl: false),
        AppLanguage(code: "ach", name: "Lwo", english: "Acholi", tag: "ach", pack: "ach", rtl: false),
        AppLanguage(code: "af", name: "Afrikaans", english: "Afrikaans", tag: "af", pack: "af", rtl: false),
        AppLanguage(code: "sq", name: "Shqip", english: "Albanian", tag: "sq", pack: "sq", rtl: false),
        AppLanguage(code: "alz", name: "Dho Alur", english: "Alur", tag: "alz", pack: "alz", rtl: false),
        AppLanguage(code: "am", name: "አማርኛ", english: "Amharic", tag: "am", pack: "am", rtl: false),
        AppLanguage(code: "hy", name: "Հայերեն", english: "Armenian", tag: "hy", pack: "hy", rtl: false),
        AppLanguage(code: "as", name: "অসমীয়া", english: "Assamese", tag: "as", pack: "as", rtl: false),
        AppLanguage(code: "awa", name: "अवधी", english: "Awadhi", tag: "awa", pack: "awa", rtl: false),
        AppLanguage(code: "ay", name: "Aymar aru", english: "Aymara", tag: "ay", pack: "ay", rtl: false),
        AppLanguage(code: "az", name: "Azərbaycanca", english: "Azerbaijani", tag: "az", pack: "az", rtl: false),
        AppLanguage(code: "ban", name: "Basa Bali", english: "Balinese", tag: "ban", pack: "ban", rtl: false),
        AppLanguage(code: "bm", name: "Bamanankan", english: "Bambara", tag: "bm", pack: "bm", rtl: false),
        AppLanguage(code: "ba", name: "Башҡортса", english: "Bashkir", tag: "ba", pack: "ba", rtl: false),
        AppLanguage(code: "eu", name: "Euskara", english: "Basque", tag: "eu", pack: "eu", rtl: false),
        AppLanguage(code: "btx", name: "Batak Karo", english: "Batak Karo", tag: "btx", pack: "btx", rtl: false),
        AppLanguage(code: "be", name: "Беларуская", english: "Belarusian", tag: "be", pack: "be", rtl: false),
        AppLanguage(code: "bn", name: "বাংলা", english: "Bengali", tag: "bn", pack: "bn", rtl: false),
        AppLanguage(code: "bs", name: "Bosanski", english: "Bosnian", tag: "bs", pack: "bs", rtl: false),
        AppLanguage(code: "bg", name: "Български", english: "Bulgarian", tag: "bg", pack: "bg", rtl: false),
        AppLanguage(code: "my", name: "မြန်မာ", english: "Burmese", tag: "my", pack: "my", rtl: false),
        AppLanguage(code: "yue", name: "粵語", english: "Cantonese", tag: "yue", pack: "yue", rtl: false),
        AppLanguage(code: "ca", name: "Català", english: "Catalan", tag: "ca", pack: "ca", rtl: false),
        AppLanguage(code: "ceb", name: "Cebuano", english: "Cebuano", tag: "ceb", pack: "ceb", rtl: false),
        AppLanguage(code: "zh-TW", name: "中文（繁體）", english: "Chinese (Traditional)", tag: "zh-Hant-TW", pack: "zh-Hant", rtl: false),
        AppLanguage(code: "hr", name: "Hrvatski", english: "Croatian", tag: "hr", pack: "hr", rtl: false),
        AppLanguage(code: "cs", name: "Čeština", english: "Czech", tag: "cs", pack: "cs", rtl: false),
        AppLanguage(code: "da", name: "Dansk", english: "Danish", tag: "da", pack: "da", rtl: false),
        AppLanguage(code: "dov", name: "Dombe", english: "Dombe", tag: "dov", pack: "dov", rtl: false),
        AppLanguage(code: "nl", name: "Nederlands", english: "Dutch", tag: "nl", pack: "nl", rtl: false),
        AppLanguage(code: "eo", name: "Esperanto", english: "Esperanto", tag: "eo", pack: "eo", rtl: false),
        AppLanguage(code: "et", name: "Eesti", english: "Estonian", tag: "et", pack: "et", rtl: false),
        AppLanguage(code: "fil", name: "Filipino", english: "Filipino", tag: "fil", pack: "fil", rtl: false),
        AppLanguage(code: "fi", name: "Suomi", english: "Finnish", tag: "fi", pack: "fi", rtl: false),
        AppLanguage(code: "fr", name: "Français", english: "French", tag: "fr", pack: "fr", rtl: false),
        AppLanguage(code: "fr-CA", name: "Français (Canada)", english: "French (Canada)", tag: "fr-CA", pack: "fr-CA", rtl: false),
        AppLanguage(code: "gl", name: "Galego", english: "Galician", tag: "gl", pack: "gl", rtl: false),
        AppLanguage(code: "ka", name: "ქართული", english: "Georgian", tag: "ka", pack: "ka", rtl: false),
        AppLanguage(code: "de", name: "Deutsch", english: "German", tag: "de", pack: "de", rtl: false),
        AppLanguage(code: "el", name: "Ελληνικά", english: "Greek", tag: "el", pack: "el", rtl: false),
        AppLanguage(code: "gu", name: "ગુજરાતી", english: "Gujarati", tag: "gu", pack: "gu", rtl: false),
        AppLanguage(code: "ht", name: "Kreyòl ayisyen", english: "Haitian Creole", tag: "ht", pack: "ht", rtl: false),
        AppLanguage(code: "ha", name: "Hausa", english: "Hausa", tag: "ha", pack: "ha", rtl: false),
        AppLanguage(code: "he", name: "עברית", english: "Hebrew", tag: "he", pack: "he", rtl: true),
        AppLanguage(code: "hu", name: "Magyar", english: "Hungarian", tag: "hu", pack: "hu", rtl: false),
        AppLanguage(code: "is", name: "Íslenska", english: "Icelandic", tag: "is", pack: "is", rtl: false),
        AppLanguage(code: "id", name: "Bahasa Indonesia", english: "Indonesian", tag: "id", pack: "id", rtl: false),
        AppLanguage(code: "ga", name: "Gaeilge", english: "Irish", tag: "ga", pack: "ga", rtl: false),
        AppLanguage(code: "it", name: "Italiano", english: "Italian", tag: "it", pack: "it", rtl: false),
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
