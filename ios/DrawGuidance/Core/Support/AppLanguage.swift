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
        AppLanguage(code: "bts", name: "Batak Simalungun", english: "Batak Simalungun", tag: "bts", pack: "bts", rtl: false),
        AppLanguage(code: "bbc", name: "Batak Toba", english: "Batak Toba", tag: "bbc", pack: "bbc", rtl: false),
        AppLanguage(code: "be", name: "Беларуская", english: "Belarusian", tag: "be", pack: "be", rtl: false),
        AppLanguage(code: "bem", name: "Ichibemba", english: "Bemba", tag: "bem", pack: "bem", rtl: false),
        AppLanguage(code: "bn", name: "বাংলা", english: "Bengali", tag: "bn", pack: "bn", rtl: false),
        AppLanguage(code: "bew", name: "Betawi", english: "Betawi", tag: "bew", pack: "bew", rtl: false),
        AppLanguage(code: "bho", name: "भोजपुरी", english: "Bhojpuri", tag: "bho", pack: "bho", rtl: false),
        AppLanguage(code: "bik", name: "Bikol", english: "Bikol", tag: "bik", pack: "bik", rtl: false),
        AppLanguage(code: "bs", name: "Bosanski", english: "Bosnian", tag: "bs", pack: "bs", rtl: false),
        AppLanguage(code: "br", name: "Brezhoneg", english: "Breton", tag: "br", pack: "br", rtl: false),
        AppLanguage(code: "bg", name: "Български", english: "Bulgarian", tag: "bg", pack: "bg", rtl: false),
        AppLanguage(code: "my", name: "မြန်မာ", english: "Burmese", tag: "my", pack: "my", rtl: false),
        AppLanguage(code: "bua", name: "Буряад", english: "Buryat", tag: "bua", pack: "bua", rtl: false),
        AppLanguage(code: "yue", name: "粵語", english: "Cantonese", tag: "yue", pack: "yue", rtl: false),
        AppLanguage(code: "ca", name: "Català", english: "Catalan", tag: "ca", pack: "ca", rtl: false),
        AppLanguage(code: "ceb", name: "Cebuano", english: "Cebuano", tag: "ceb", pack: "ceb", rtl: false),
        AppLanguage(code: "ny", name: "Chichewa", english: "Chichewa", tag: "ny", pack: "ny", rtl: false),
        AppLanguage(code: "zh-TW", name: "中文（繁體）", english: "Chinese (Traditional)", tag: "zh-Hant-TW", pack: "zh-Hant", rtl: false),
        AppLanguage(code: "cv", name: "Чӑвашла", english: "Chuvash", tag: "cv", pack: "cv", rtl: false),
        AppLanguage(code: "co", name: "Corsu", english: "Corsican", tag: "co", pack: "co", rtl: false),
        AppLanguage(code: "crh", name: "Qırımtatarca", english: "Crimean Tatar", tag: "crh", pack: "crh", rtl: false),
        AppLanguage(code: "hr", name: "Hrvatski", english: "Croatian", tag: "hr", pack: "hr", rtl: false),
        AppLanguage(code: "cs", name: "Čeština", english: "Czech", tag: "cs", pack: "cs", rtl: false),
        AppLanguage(code: "da", name: "Dansk", english: "Danish", tag: "da", pack: "da", rtl: false),
        AppLanguage(code: "dv", name: "ދިވެހި", english: "Dhivehi", tag: "dv", pack: "dv", rtl: true),
        AppLanguage(code: "din", name: "Thuɔŋjäŋ", english: "Dinka", tag: "din", pack: "din", rtl: false),
        AppLanguage(code: "doi", name: "डोगरी", english: "Dogri", tag: "doi", pack: "doi", rtl: false),
        AppLanguage(code: "dov", name: "Dombe", english: "Dombe", tag: "dov", pack: "dov", rtl: false),
        AppLanguage(code: "nl", name: "Nederlands", english: "Dutch", tag: "nl", pack: "nl", rtl: false),
        AppLanguage(code: "dz", name: "རྫོང་ཁ", english: "Dzongkha", tag: "dz", pack: "dz", rtl: false),
        AppLanguage(code: "eo", name: "Esperanto", english: "Esperanto", tag: "eo", pack: "eo", rtl: false),
        AppLanguage(code: "et", name: "Eesti", english: "Estonian", tag: "et", pack: "et", rtl: false),
        AppLanguage(code: "ee", name: "Eʋegbe", english: "Ewe", tag: "ee", pack: "ee", rtl: false),
        AppLanguage(code: "fj", name: "Na Vosa Vakaviti", english: "Fijian", tag: "fj", pack: "fj", rtl: false),
        AppLanguage(code: "fil", name: "Filipino", english: "Filipino", tag: "fil", pack: "fil", rtl: false),
        AppLanguage(code: "fi", name: "Suomi", english: "Finnish", tag: "fi", pack: "fi", rtl: false),
        AppLanguage(code: "fr", name: "Français", english: "French", tag: "fr", pack: "fr", rtl: false),
        AppLanguage(code: "fr-CA", name: "Français (Canada)", english: "French (Canada)", tag: "fr-CA", pack: "fr-CA", rtl: false),
        AppLanguage(code: "fy", name: "Frysk", english: "Frisian", tag: "fy", pack: "fy", rtl: false),
        AppLanguage(code: "ff", name: "Fulfulde", english: "Fulani", tag: "ff", pack: "ff", rtl: false),
        AppLanguage(code: "gaa", name: "Gã", english: "Ga", tag: "gaa", pack: "gaa", rtl: false),
        AppLanguage(code: "gl", name: "Galego", english: "Galician", tag: "gl", pack: "gl", rtl: false),
        AppLanguage(code: "lg", name: "Luganda", english: "Ganda", tag: "lg", pack: "lg", rtl: false),
        AppLanguage(code: "ka", name: "ქართული", english: "Georgian", tag: "ka", pack: "ka", rtl: false),
        AppLanguage(code: "de", name: "Deutsch", english: "German", tag: "de", pack: "de", rtl: false),
        AppLanguage(code: "el", name: "Ελληνικά", english: "Greek", tag: "el", pack: "el", rtl: false),
        AppLanguage(code: "gn", name: "Avañe’ẽ", english: "Guarani", tag: "gn", pack: "gn", rtl: false),
        AppLanguage(code: "gu", name: "ગુજરાતી", english: "Gujarati", tag: "gu", pack: "gu", rtl: false),
        AppLanguage(code: "ht", name: "Kreyòl ayisyen", english: "Haitian Creole", tag: "ht", pack: "ht", rtl: false),
        AppLanguage(code: "cnh", name: "Laiholh", english: "Hakha Chin", tag: "cnh", pack: "cnh", rtl: false),
        AppLanguage(code: "ha", name: "Hausa", english: "Hausa", tag: "ha", pack: "ha", rtl: false),
        AppLanguage(code: "haw", name: "ʻŌlelo Hawaiʻi", english: "Hawaiian", tag: "haw", pack: "haw", rtl: false),
        AppLanguage(code: "he", name: "עברית", english: "Hebrew", tag: "he", pack: "he", rtl: true),
        AppLanguage(code: "hil", name: "Hiligaynon", english: "Hiligaynon", tag: "hil", pack: "hil", rtl: false),
        AppLanguage(code: "hmn", name: "Hmoob", english: "Hmong", tag: "hmn", pack: "hmn", rtl: false),
        AppLanguage(code: "hu", name: "Magyar", english: "Hungarian", tag: "hu", pack: "hu", rtl: false),
        AppLanguage(code: "hrx", name: "Hunsrik", english: "Hunsrik", tag: "hrx", pack: "hrx", rtl: false),
        AppLanguage(code: "is", name: "Íslenska", english: "Icelandic", tag: "is", pack: "is", rtl: false),
        AppLanguage(code: "ig", name: "Igbo", english: "Igbo", tag: "ig", pack: "ig", rtl: false),
        AppLanguage(code: "ilo", name: "Ilokano", english: "Ilocano", tag: "ilo", pack: "ilo", rtl: false),
        AppLanguage(code: "id", name: "Bahasa Indonesia", english: "Indonesian", tag: "id", pack: "id", rtl: false),
        AppLanguage(code: "ga", name: "Gaeilge", english: "Irish", tag: "ga", pack: "ga", rtl: false),
        AppLanguage(code: "it", name: "Italiano", english: "Italian", tag: "it", pack: "it", rtl: false),
        AppLanguage(code: "jv", name: "Basa Jawa", english: "Javanese", tag: "jv", pack: "jv", rtl: false),
        AppLanguage(code: "kn", name: "ಕನ್ನಡ", english: "Kannada", tag: "kn", pack: "kn", rtl: false),
        AppLanguage(code: "pam", name: "Kapampangan", english: "Kapampangan", tag: "pam", pack: "pam", rtl: false),
        AppLanguage(code: "km", name: "ខ្មែរ", english: "Khmer", tag: "km", pack: "km", rtl: false),
        AppLanguage(code: "cgg", name: "Rukiga", english: "Kiga", tag: "cgg", pack: "cgg", rtl: false),
        AppLanguage(code: "rw", name: "Ikinyarwanda", english: "Kinyarwanda", tag: "rw", pack: "rw", rtl: false),
        AppLanguage(code: "ktu", name: "Kituba", english: "Kituba", tag: "ktu", pack: "ktu", rtl: false),
        AppLanguage(code: "gom", name: "कोंकणी", english: "Konkani", tag: "gom", pack: "gom", rtl: false),
        AppLanguage(code: "kri", name: "Krio", english: "Krio", tag: "kri", pack: "kri", rtl: false),
        AppLanguage(code: "ku", name: "Kurdî (Kurmancî)", english: "Kurdish (Kurmanji)", tag: "ku", pack: "ku", rtl: false),
        AppLanguage(code: "ckb", name: "کوردی (سۆرانی)", english: "Kurdish (Sorani)", tag: "ckb", pack: "ckb", rtl: true),
        AppLanguage(code: "ky", name: "Кыргызча", english: "Kyrgyz", tag: "ky", pack: "ky", rtl: false),
        AppLanguage(code: "lo", name: "ລາວ", english: "Lao", tag: "lo", pack: "lo", rtl: false),
        AppLanguage(code: "ltg", name: "Latgalīšu", english: "Latgalian", tag: "ltg", pack: "ltg", rtl: false),
        AppLanguage(code: "la", name: "Latina", english: "Latin", tag: "la", pack: "la", rtl: false),
        AppLanguage(code: "lv", name: "Latviešu", english: "Latvian", tag: "lv", pack: "lv", rtl: false),
        AppLanguage(code: "lij", name: "Ligure", english: "Ligurian", tag: "lij", pack: "lij", rtl: false),
        AppLanguage(code: "li", name: "Limburgs", english: "Limburgish", tag: "li", pack: "li", rtl: false),
        AppLanguage(code: "ln", name: "Lingála", english: "Lingala", tag: "ln", pack: "ln", rtl: false),
        AppLanguage(code: "lt", name: "Lietuvių", english: "Lithuanian", tag: "lt", pack: "lt", rtl: false),
        AppLanguage(code: "lmo", name: "Lombard", english: "Lombard", tag: "lmo", pack: "lmo", rtl: false),
        AppLanguage(code: "luo", name: "Dholuo", english: "Luo", tag: "luo", pack: "luo", rtl: false),
        AppLanguage(code: "lb", name: "Lëtzebuergesch", english: "Luxembourgish", tag: "lb", pack: "lb", rtl: false),
        AppLanguage(code: "mk", name: "Македонски", english: "Macedonian", tag: "mk", pack: "mk", rtl: false),
        AppLanguage(code: "mai", name: "मैथिली", english: "Maithili", tag: "mai", pack: "mai", rtl: false),
        AppLanguage(code: "mak", name: "Basa Mangkasaraʼ", english: "Makassar", tag: "mak", pack: "mak", rtl: false),
        AppLanguage(code: "mg", name: "Malagasy", english: "Malagasy", tag: "mg", pack: "mg", rtl: false),
        AppLanguage(code: "ms", name: "Bahasa Melayu", english: "Malay", tag: "ms", pack: "ms", rtl: false),
        AppLanguage(code: "ms-Arab", name: "بهاس ملايو (جاوي)", english: "Malay (Jawi)", tag: "ms-Arab", pack: "ms-Arab", rtl: true),
        AppLanguage(code: "ml", name: "മലയാളം", english: "Malayalam", tag: "ml", pack: "ml", rtl: false),
        AppLanguage(code: "mt", name: "Malti", english: "Maltese", tag: "mt", pack: "mt", rtl: false),
        AppLanguage(code: "mi", name: "Te Reo Māori", english: "Maori", tag: "mi", pack: "mi", rtl: false),
        AppLanguage(code: "mr", name: "मराठी", english: "Marathi", tag: "mr", pack: "mr", rtl: false),
        AppLanguage(code: "chm", name: "Олык марий", english: "Meadow Mari", tag: "chm", pack: "chm", rtl: false),
        AppLanguage(code: "mni-Mtei", name: "ꯃꯩꯇꯩꯂꯣꯟ", english: "Meiteilon (Manipuri)", tag: "mni-Mtei", pack: "mni-Mtei", rtl: false),
        AppLanguage(code: "min", name: "Baso Minang", english: "Minang", tag: "min", pack: "min", rtl: false),
        AppLanguage(code: "lus", name: "Mizo ṭawng", english: "Mizo", tag: "lus", pack: "lus", rtl: false),
        AppLanguage(code: "mn", name: "Монгол", english: "Mongolian", tag: "mn", pack: "mn", rtl: false),
        AppLanguage(code: "nr", name: "isiNdebele", english: "Ndebele (South)", tag: "nr", pack: "nr", rtl: false),
        AppLanguage(code: "new", name: "नेपाल भाषा", english: "Nepalbhasa (Newari)", tag: "new", pack: "new", rtl: false),
        AppLanguage(code: "ne", name: "नेपाली", english: "Nepali", tag: "ne", pack: "ne", rtl: false),
        AppLanguage(code: "nso", name: "Sepedi", english: "Northern Sotho", tag: "nso", pack: "nso", rtl: false),
        AppLanguage(code: "nb", name: "Norsk", english: "Norwegian", tag: "nb", pack: "nb", rtl: false),
        AppLanguage(code: "nus", name: "Thok Naath", english: "Nuer", tag: "nus", pack: "nus", rtl: false),
        AppLanguage(code: "oc", name: "Occitan", english: "Occitan", tag: "oc", pack: "oc", rtl: false),
        AppLanguage(code: "or", name: "ଓଡ଼ିଆ", english: "Odia", tag: "or", pack: "or", rtl: false),
        AppLanguage(code: "om", name: "Afaan Oromoo", english: "Oromo", tag: "om", pack: "om", rtl: false),
        AppLanguage(code: "pag", name: "Pangasinan", english: "Pangasinan", tag: "pag", pack: "pag", rtl: false),
        AppLanguage(code: "pap", name: "Papiamento", english: "Papiamento", tag: "pap", pack: "pap", rtl: false),
        AppLanguage(code: "ps", name: "پښتو", english: "Pashto", tag: "ps", pack: "ps", rtl: true),
        AppLanguage(code: "fa", name: "فارسی", english: "Persian", tag: "fa", pack: "fa", rtl: true),
        AppLanguage(code: "pl", name: "Polski", english: "Polish", tag: "pl", pack: "pl", rtl: false),
        AppLanguage(code: "pt", name: "Português (Brasil)", english: "Portuguese (Brazil)", tag: "pt-BR", pack: "pt", rtl: false),
        AppLanguage(code: "pt-PT", name: "Português (Portugal)", english: "Portuguese (Portugal)", tag: "pt-PT", pack: "pt-PT", rtl: false),
        AppLanguage(code: "pa", name: "ਪੰਜਾਬੀ", english: "Punjabi", tag: "pa", pack: "pa", rtl: false),
        AppLanguage(code: "pa-Arab", name: "پنجابی (شاہ مکھی)", english: "Punjabi (Shahmukhi)", tag: "pa-Arab", pack: "pa-Arab", rtl: true),
        AppLanguage(code: "qu", name: "Runasimi", english: "Quechua", tag: "qu", pack: "qu", rtl: false),
        AppLanguage(code: "rom", name: "Romani čhib", english: "Romani", tag: "rom", pack: "rom", rtl: false),
        AppLanguage(code: "ro", name: "Română", english: "Romanian", tag: "ro", pack: "ro", rtl: false),
        AppLanguage(code: "rn", name: "Ikirundi", english: "Rundi", tag: "rn", pack: "rn", rtl: false),
        AppLanguage(code: "sm", name: "Gagana Samoa", english: "Samoan", tag: "sm", pack: "sm", rtl: false),
        AppLanguage(code: "sg", name: "Sängö", english: "Sango", tag: "sg", pack: "sg", rtl: false),
        AppLanguage(code: "sa", name: "संस्कृतम्", english: "Sanskrit", tag: "sa", pack: "sa", rtl: false),
        AppLanguage(code: "gd", name: "Gàidhlig", english: "Scots Gaelic", tag: "gd", pack: "gd", rtl: false),
        AppLanguage(code: "sr", name: "Српски", english: "Serbian", tag: "sr", pack: "sr", rtl: false),
        AppLanguage(code: "st", name: "Sesotho", english: "Sesotho", tag: "st", pack: "st", rtl: false),
        AppLanguage(code: "crs", name: "Kreol Seselwa", english: "Seychellois Creole", tag: "crs", pack: "crs", rtl: false),
        AppLanguage(code: "shn", name: "လိၵ်ႈတႆး", english: "Shan", tag: "shn", pack: "shn", rtl: false),
        AppLanguage(code: "sn", name: "chiShona", english: "Shona", tag: "sn", pack: "sn", rtl: false),
        AppLanguage(code: "scn", name: "Sicilianu", english: "Sicilian", tag: "scn", pack: "scn", rtl: false),
        AppLanguage(code: "szl", name: "Ślōnski", english: "Silesian", tag: "szl", pack: "szl", rtl: false),
        AppLanguage(code: "sd", name: "سنڌي", english: "Sindhi", tag: "sd", pack: "sd", rtl: true),
        AppLanguage(code: "si", name: "සිංහල", english: "Sinhala", tag: "si", pack: "si", rtl: false),
        AppLanguage(code: "sk", name: "Slovenčina", english: "Slovak", tag: "sk", pack: "sk", rtl: false),
        AppLanguage(code: "sl", name: "Slovenščina", english: "Slovenian", tag: "sl", pack: "sl", rtl: false),
        AppLanguage(code: "so", name: "Soomaali", english: "Somali", tag: "so", pack: "so", rtl: false),
        AppLanguage(code: "es", name: "Español", english: "Spanish", tag: "es", pack: "es", rtl: false),
        AppLanguage(code: "su", name: "Basa Sunda", english: "Sundanese", tag: "su", pack: "su", rtl: false),
        AppLanguage(code: "sw", name: "Kiswahili", english: "Swahili", tag: "sw", pack: "sw", rtl: false),
        AppLanguage(code: "ss", name: "siSwati", english: "Swati", tag: "ss", pack: "ss", rtl: false),
        AppLanguage(code: "sv", name: "Svenska", english: "Swedish", tag: "sv", pack: "sv", rtl: false),
        AppLanguage(code: "tg", name: "Тоҷикӣ", english: "Tajik", tag: "tg", pack: "tg", rtl: false),
        AppLanguage(code: "ta", name: "தமிழ்", english: "Tamil", tag: "ta", pack: "ta", rtl: false),
        AppLanguage(code: "tt", name: "Татарча", english: "Tatar", tag: "tt", pack: "tt", rtl: false),
        AppLanguage(code: "te", name: "తెలుగు", english: "Telugu", tag: "te", pack: "te", rtl: false),
        AppLanguage(code: "tet", name: "Tetun", english: "Tetum", tag: "tet", pack: "tet", rtl: false),
        AppLanguage(code: "th", name: "ไทย", english: "Thai", tag: "th", pack: "th", rtl: false),
        AppLanguage(code: "ti", name: "ትግርኛ", english: "Tigrinya", tag: "ti", pack: "ti", rtl: false),
        AppLanguage(code: "ts", name: "Xitsonga", english: "Tsonga", tag: "ts", pack: "ts", rtl: false),
        AppLanguage(code: "tn", name: "Setswana", english: "Tswana", tag: "tn", pack: "tn", rtl: false),
        AppLanguage(code: "tk", name: "Türkmençe", english: "Turkmen", tag: "tk", pack: "tk", rtl: false),
        AppLanguage(code: "ak", name: "Twi", english: "Twi (Akan)", tag: "ak", pack: "ak", rtl: false),
        AppLanguage(code: "uk", name: "Українська", english: "Ukrainian", tag: "uk", pack: "uk", rtl: false),
        AppLanguage(code: "ur", name: "اردو", english: "Urdu", tag: "ur", pack: "ur", rtl: true),
        AppLanguage(code: "ug", name: "ئۇيغۇرچە", english: "Uyghur", tag: "ug", pack: "ug", rtl: true),
        AppLanguage(code: "uz", name: "Oʻzbekcha", english: "Uzbek", tag: "uz", pack: "uz", rtl: false),
        AppLanguage(code: "vi", name: "Tiếng Việt", english: "Vietnamese", tag: "vi", pack: "vi", rtl: false),
        AppLanguage(code: "cy", name: "Cymraeg", english: "Welsh", tag: "cy", pack: "cy", rtl: false),
        AppLanguage(code: "xh", name: "isiXhosa", english: "Xhosa", tag: "xh", pack: "xh", rtl: false),
        AppLanguage(code: "yi", name: "ייִדיש", english: "Yiddish", tag: "yi", pack: "yi", rtl: true),
        AppLanguage(code: "yo", name: "Yorùbá", english: "Yoruba", tag: "yo", pack: "yo", rtl: false),
        AppLanguage(code: "yua", name: "Màaya Tʼàan", english: "Yucatec Maya", tag: "yua", pack: "yua", rtl: false),
        AppLanguage(code: "zu", name: "isiZulu", english: "Zulu", tag: "zu", pack: "zu", rtl: false),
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
