package com.karapp.drawguidance.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.telephony.TelephonyManager
import java.util.Locale

/**
 * v34 uygulamanın dilleri. [nativeName] dil seçicide dilin kendi adı, [english] İngilizce adı (aramada ve sistemin adını
 * bilmediği dillerde). v66: girdiler `tools/i18n/languages.json` kataloğundan `generate.py` ile yazılır; yalnız çevirisi
 * tam olan diller bulunur. Elle düzenlemeyin.
 */
enum class AppLanguage(val code: String, val nativeName: String, val english: String, tag: String, val rtl: Boolean = false) {
    // <diller>
    TR("tr", "Türkçe", "Turkish", "tr-TR"),
    EN("en", "English", "English", "en-US"),
    ZH("zh", "中文（简体）", "Chinese (Simplified)", "zh-CN"),
    JA("ja", "日本語", "Japanese", "ja-JP"),
    RU("ru", "Русский", "Russian", "ru-RU"),
    KO("ko", "한국어", "Korean", "ko-KR"),
    HI("hi", "हिन्दी", "Hindi", "hi-IN"),
    KK("kk", "Қазақша", "Kazakh", "kk-KZ"),
    AR("ar", "العربية", "Arabic", "ar", rtl = true),
    AB("ab", "аԥсшәа", "Abkhaz", "ab"),
    ACE("ace", "Bahsa Acèh", "Acehnese", "ace"),
    ACH("ach", "Lwo", "Acholi", "ach"),
    AF("af", "Afrikaans", "Afrikaans", "af"),
    SQ("sq", "Shqip", "Albanian", "sq"),
    ALZ("alz", "Dho Alur", "Alur", "alz"),
    AM("am", "አማርኛ", "Amharic", "am"),
    HY("hy", "Հայերեն", "Armenian", "hy"),
    AS("as", "অসমীয়া", "Assamese", "as"),
    AWA("awa", "अवधी", "Awadhi", "awa"),
    AY("ay", "Aymar aru", "Aymara", "ay"),
    AZ("az", "Azərbaycanca", "Azerbaijani", "az"),
    BAN("ban", "Basa Bali", "Balinese", "ban"),
    BM("bm", "Bamanankan", "Bambara", "bm"),
    BA("ba", "Башҡортса", "Bashkir", "ba"),
    EU("eu", "Euskara", "Basque", "eu"),
    BTX("btx", "Batak Karo", "Batak Karo", "btx"),
    BTS("bts", "Batak Simalungun", "Batak Simalungun", "bts"),
    BBC("bbc", "Batak Toba", "Batak Toba", "bbc"),
    BE("be", "Беларуская", "Belarusian", "be"),
    BEM("bem", "Ichibemba", "Bemba", "bem"),
    BN("bn", "বাংলা", "Bengali", "bn"),
    BEW("bew", "Betawi", "Betawi", "bew"),
    BHO("bho", "भोजपुरी", "Bhojpuri", "bho"),
    BIK("bik", "Bikol", "Bikol", "bik"),
    BS("bs", "Bosanski", "Bosnian", "bs"),
    BR("br", "Brezhoneg", "Breton", "br"),
    BG("bg", "Български", "Bulgarian", "bg"),
    MY("my", "မြန်မာ", "Burmese", "my"),
    BUA("bua", "Буряад", "Buryat", "bua"),
    YUE("yue", "粵語", "Cantonese", "yue"),
    CA("ca", "Català", "Catalan", "ca"),
    CEB("ceb", "Cebuano", "Cebuano", "ceb"),
    NY("ny", "Chichewa", "Chichewa", "ny"),
    ZH_TW("zh-TW", "中文（繁體）", "Chinese (Traditional)", "zh-Hant-TW"),
    CV("cv", "Чӑвашла", "Chuvash", "cv"),
    CO("co", "Corsu", "Corsican", "co"),
    CRH("crh", "Qırımtatarca", "Crimean Tatar", "crh"),
    HR("hr", "Hrvatski", "Croatian", "hr"),
    CS("cs", "Čeština", "Czech", "cs"),
    DA("da", "Dansk", "Danish", "da"),
    DV("dv", "ދިވެހި", "Dhivehi", "dv", rtl = true),
    DIN("din", "Thuɔŋjäŋ", "Dinka", "din"),
    DOI("doi", "डोगरी", "Dogri", "doi"),
    DOV("dov", "Dombe", "Dombe", "dov"),
    NL("nl", "Nederlands", "Dutch", "nl"),
    DZ("dz", "རྫོང་ཁ", "Dzongkha", "dz"),
    EO("eo", "Esperanto", "Esperanto", "eo"),
    ET("et", "Eesti", "Estonian", "et"),
    EE("ee", "Eʋegbe", "Ewe", "ee"),
    FJ("fj", "Na Vosa Vakaviti", "Fijian", "fj"),
    FIL("fil", "Filipino", "Filipino", "fil"),
    FI("fi", "Suomi", "Finnish", "fi"),
    FR("fr", "Français", "French", "fr"),
    FR_CA("fr-CA", "Français (Canada)", "French (Canada)", "fr-CA"),
    FY("fy", "Frysk", "Frisian", "fy"),
    FF("ff", "Fulfulde", "Fulani", "ff"),
    GAA("gaa", "Gã", "Ga", "gaa"),
    GL("gl", "Galego", "Galician", "gl"),
    LG("lg", "Luganda", "Ganda", "lg"),
    KA("ka", "ქართული", "Georgian", "ka"),
    DE("de", "Deutsch", "German", "de"),
    EL("el", "Ελληνικά", "Greek", "el"),
    GN("gn", "Avañe’ẽ", "Guarani", "gn"),
    GU("gu", "ગુજરાતી", "Gujarati", "gu"),
    HT("ht", "Kreyòl ayisyen", "Haitian Creole", "ht"),
    CNH("cnh", "Laiholh", "Hakha Chin", "cnh"),
    HA("ha", "Hausa", "Hausa", "ha"),
    HAW("haw", "ʻŌlelo Hawaiʻi", "Hawaiian", "haw"),
    HE("he", "עברית", "Hebrew", "he", rtl = true),
    HIL("hil", "Hiligaynon", "Hiligaynon", "hil"),
    HMN("hmn", "Hmoob", "Hmong", "hmn"),
    HU("hu", "Magyar", "Hungarian", "hu"),
    HRX("hrx", "Hunsrik", "Hunsrik", "hrx"),
    IS("is", "Íslenska", "Icelandic", "is"),
    IG("ig", "Igbo", "Igbo", "ig"),
    ILO("ilo", "Ilokano", "Ilocano", "ilo"),
    ID("id", "Bahasa Indonesia", "Indonesian", "id"),
    GA("ga", "Gaeilge", "Irish", "ga"),
    IT("it", "Italiano", "Italian", "it"),
    JV("jv", "Basa Jawa", "Javanese", "jv"),
    KN("kn", "ಕನ್ನಡ", "Kannada", "kn"),
    PAM("pam", "Kapampangan", "Kapampangan", "pam"),
    KM("km", "ខ្មែរ", "Khmer", "km"),
    CGG("cgg", "Rukiga", "Kiga", "cgg"),
    RW("rw", "Ikinyarwanda", "Kinyarwanda", "rw"),
    KTU("ktu", "Kituba", "Kituba", "ktu"),
    GOM("gom", "कोंकणी", "Konkani", "gom"),
    KRI("kri", "Krio", "Krio", "kri"),
    KU("ku", "Kurdî (Kurmancî)", "Kurdish (Kurmanji)", "ku"),
    CKB("ckb", "کوردی (سۆرانی)", "Kurdish (Sorani)", "ckb", rtl = true),
    KY("ky", "Кыргызча", "Kyrgyz", "ky"),
    LO("lo", "ລາວ", "Lao", "lo"),
    LTG("ltg", "Latgalīšu", "Latgalian", "ltg"),
    LA("la", "Latina", "Latin", "la"),
    LV("lv", "Latviešu", "Latvian", "lv"),
    LIJ("lij", "Ligure", "Ligurian", "lij"),
    LI("li", "Limburgs", "Limburgish", "li"),
    LN("ln", "Lingála", "Lingala", "ln"),
    LT("lt", "Lietuvių", "Lithuanian", "lt"),
    LMO("lmo", "Lombard", "Lombard", "lmo"),
    LUO("luo", "Dholuo", "Luo", "luo"),
    LB("lb", "Lëtzebuergesch", "Luxembourgish", "lb"),
    MK("mk", "Македонски", "Macedonian", "mk"),
    MAI("mai", "मैथिली", "Maithili", "mai"),
    MAK("mak", "Basa Mangkasaraʼ", "Makassar", "mak"),
    MG("mg", "Malagasy", "Malagasy", "mg"),
    MS("ms", "Bahasa Melayu", "Malay", "ms"),
    MS_ARAB("ms-Arab", "بهاس ملايو (جاوي)", "Malay (Jawi)", "ms-Arab", rtl = true),
    ML("ml", "മലയാളം", "Malayalam", "ml"),
    MT("mt", "Malti", "Maltese", "mt"),
    MI("mi", "Te Reo Māori", "Maori", "mi"),
    MR("mr", "मराठी", "Marathi", "mr"),
    CHM("chm", "Олык марий", "Meadow Mari", "chm"),
    MNI_MTEI("mni-Mtei", "ꯃꯩꯇꯩꯂꯣꯟ", "Meiteilon (Manipuri)", "mni-Mtei"),
    MIN("min", "Baso Minang", "Minang", "min"),
    LUS("lus", "Mizo ṭawng", "Mizo", "lus"),
    MN("mn", "Монгол", "Mongolian", "mn"),
    NR("nr", "isiNdebele", "Ndebele (South)", "nr"),
    NEW("new", "नेपाल भाषा", "Nepalbhasa (Newari)", "new"),
    NE("ne", "नेपाली", "Nepali", "ne"),
    NSO("nso", "Sepedi", "Northern Sotho", "nso"),
    NB("nb", "Norsk", "Norwegian", "nb"),
    NUS("nus", "Thok Naath", "Nuer", "nus"),
    OC("oc", "Occitan", "Occitan", "oc"),
    OR("or", "ଓଡ଼ିଆ", "Odia", "or"),
    OM("om", "Afaan Oromoo", "Oromo", "om"),
    PAG("pag", "Pangasinan", "Pangasinan", "pag"),
    PAP("pap", "Papiamento", "Papiamento", "pap"),
    PS("ps", "پښتو", "Pashto", "ps", rtl = true),
    FA("fa", "فارسی", "Persian", "fa", rtl = true),
    PL("pl", "Polski", "Polish", "pl"),
    PT("pt", "Português (Brasil)", "Portuguese (Brazil)", "pt-BR"),
    PT_PT("pt-PT", "Português (Portugal)", "Portuguese (Portugal)", "pt-PT"),
    PA("pa", "ਪੰਜਾਬੀ", "Punjabi", "pa"),
    PA_ARAB("pa-Arab", "پنجابی (شاہ مکھی)", "Punjabi (Shahmukhi)", "pa-Arab", rtl = true),
    QU("qu", "Runasimi", "Quechua", "qu"),
    ROM("rom", "Romani čhib", "Romani", "rom"),
    RO("ro", "Română", "Romanian", "ro"),
    RN("rn", "Ikirundi", "Rundi", "rn"),
    SM("sm", "Gagana Samoa", "Samoan", "sm"),
    SG("sg", "Sängö", "Sango", "sg"),
    SA("sa", "संस्कृतम्", "Sanskrit", "sa"),
    GD("gd", "Gàidhlig", "Scots Gaelic", "gd"),
    SR("sr", "Српски", "Serbian", "sr"),
    ST("st", "Sesotho", "Sesotho", "st"),
    CRS("crs", "Kreol Seselwa", "Seychellois Creole", "crs"),
    SHN("shn", "လိၵ်ႈတႆး", "Shan", "shn"),
    SN("sn", "chiShona", "Shona", "sn"),
    SCN("scn", "Sicilianu", "Sicilian", "scn"),
    SZL("szl", "Ślōnski", "Silesian", "szl"),
    SD("sd", "سنڌي", "Sindhi", "sd", rtl = true),
    SI("si", "සිංහල", "Sinhala", "si"),
    SK("sk", "Slovenčina", "Slovak", "sk"),
    SL("sl", "Slovenščina", "Slovenian", "sl"),
    SO("so", "Soomaali", "Somali", "so"),
    ES("es", "Español", "Spanish", "es"),
    SU("su", "Basa Sunda", "Sundanese", "su"),
    SW("sw", "Kiswahili", "Swahili", "sw"),
    SS("ss", "siSwati", "Swati", "ss"),
    SV("sv", "Svenska", "Swedish", "sv"),
    TG("tg", "Тоҷикӣ", "Tajik", "tg"),
    TA("ta", "தமிழ்", "Tamil", "ta"),
    TT("tt", "Татарча", "Tatar", "tt"),
    TE("te", "తెలుగు", "Telugu", "te"),
    TET("tet", "Tetun", "Tetum", "tet"),
    TH("th", "ไทย", "Thai", "th"),
    TI("ti", "ትግርኛ", "Tigrinya", "ti"),
    TS("ts", "Xitsonga", "Tsonga", "ts"),
    TN("tn", "Setswana", "Tswana", "tn"),
    TK("tk", "Türkmençe", "Turkmen", "tk"),
    AK("ak", "Twi", "Twi (Akan)", "ak"),
    UK("uk", "Українська", "Ukrainian", "uk"),
    UR("ur", "اردو", "Urdu", "ur", rtl = true),
    UG("ug", "ئۇيغۇرچە", "Uyghur", "ug", rtl = true),
    UZ("uz", "Oʻzbekcha", "Uzbek", "uz"),
    VI("vi", "Tiếng Việt", "Vietnamese", "vi"),
    CY("cy", "Cymraeg", "Welsh", "cy"),
    XH("xh", "isiXhosa", "Xhosa", "xh"),
    YI("yi", "ייִדיש", "Yiddish", "yi", rtl = true),
    YO("yo", "Yorùbá", "Yoruba", "yo"),
    YUA("yua", "Màaya Tʼàan", "Yucatec Maya", "yua"),
    ZU("zu", "isiZulu", "Zulu", "zu");
    // </diller>

    val locale: Locale = Locale.forLanguageTag(tag)

    companion object {
        fun of(code: String?): AppLanguage = byCode(code) ?: TR

        fun byCode(code: String?): AppLanguage? = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }

        /** Aynı dilin sistemde kullanılan öteki kodları (eski ISO kodları ve kapsayan diller). */
        private val ALIASES = mapOf(
            "iw" to "he", "in" to "id", "ji" to "yi", "jw" to "jv", "tl" to "fil", "no" to "nb", "nn" to "nb", "tw" to "ak",
            "sh" to "sr", "prs" to "fa", "arb" to "ar", "cmn" to "zh",
        )

        /** v66 yerel ayar etiketinin (`pt-PT`, `zh-Hant-TW`, `iw`) uygulamadaki dili: önce yazı/bölge, sonra dilin kendisi. */
        fun match(tag: String?): AppLanguage? {
            val parts = tag?.replace('_', '-')?.split('-')?.filter { it.isNotBlank() }.orEmpty()
            val lang = parts.firstOrNull()?.lowercase(Locale.ROOT)?.let { ALIASES[it] ?: it } ?: return null
            val rest = parts.drop(1)
            fun has(vararg s: String) = rest.any { r -> s.any { it.equals(r, ignoreCase = true) } }
            if (lang == "zh" && !has("Hans") && has("Hant", "TW", "HK", "MO")) byCode("zh-TW")?.let { return it }
            for (r in rest) byCode("$lang-$r")?.let { return it }
            return byCode(lang)
        }

        /** Ülkeden dil (sistem dili desteklenmiyorsa). */
        private val COUNTRIES: Map<String, AppLanguage> = buildMap {
            put("TR", TR); put("CY", TR)
            listOf("CN", "TW", "HK", "MO", "SG").forEach { put(it, ZH) }
            put("JP", JA)
            listOf("RU", "BY", "KG").forEach { put(it, RU) }
            listOf("KR", "KP").forEach { put(it, KO) }
            put("IN", HI)
            put("KZ", KK)
            listOf("SA", "AE", "EG", "IQ", "JO", "KW", "LB", "LY", "MA", "OM", "QA", "SY", "TN", "YE", "BH", "DZ", "SD", "PS", "MR")
                .forEach { put(it, AR) }
            listOf("US", "GB", "AU", "CA", "NZ", "IE").forEach { put(it, EN) }
        }

        /**
         * İlk açılışta dil: önce sistemin dili bu dillerden biriyse o; değilse sistemin (ya da SIM kartın/şebekenin)
         * ülkesinin dili; ikisi de eşleşmezse İngilizce.
         */
        fun detect(systemLanguage: String?, vararg countries: String?): AppLanguage {
            match(systemLanguage)?.let { return it }
            for (c in countries) {
                val country = c?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 } ?: continue
                COUNTRIES[country]?.let { return it }
            }
            return EN
        }
    }
}

/**
 * v34 dilin uygulanması: seçili dil ayar dosyasında da tutulur (veritabanındaki `language_settings` satırının
 * aynası) çünkü etkinlik ve uygulama bağlamı veritabanı açılmadan önce (`attachBaseContext`) kurulur.
 */
object LanguageManager {
    private const val PREFS = "dg_language"
    const val KEY_CODE = "code"
    const val KEY_AUTO = "auto"
    const val KEY_SYS_LANG = "system_language"
    const val KEY_SYS_COUNTRY = "system_country"

    /** Testler: ilk açılışta algılama yerine bu dil (null: sistemden algıla). */
    @Volatile
    var initialOverride: String? = null

    /** Sistemin (uygulamanın değil) dili ve ülkesi. */
    fun systemLocale(): Locale {
        val config = Resources.getSystem().configuration
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= 24) config.locales[0] ?: Locale.getDefault() else config.locale ?: Locale.getDefault()
    }

    private fun simCountries(context: Context): List<String?> = runCatching {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        listOf(tm?.simCountryIso, tm?.networkCountryIso)
    }.getOrDefault(emptyList())

    /**
     * Etkin dil: ayar dosyasında yoksa (ilk açılış) sistemden algılanır ve yazılır. Veritabanına uygulama açılınca
     * [com.karapp.drawguidance.data.settings.LanguageRepository.ensureStored] yazar.
     */
    fun current(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY_CODE, null)?.let { return AppLanguage.of(it) }
        val sys = systemLocale()
        val detected = initialOverride?.let { AppLanguage.of(it) } ?: AppLanguage.detect(sys.toLanguageTag(), sys.country, *simCountries(context).toTypedArray())
        prefs.edit()
            .putString(KEY_CODE, detected.code).putBoolean(KEY_AUTO, true)
            .putString(KEY_SYS_LANG, sys.language).putString(KEY_SYS_COUNTRY, sys.country)
            .commit()
        return detected
    }

    /** Ayar dosyasındaki kayıt (veritabanına aktarmak için). */
    data class Stored(val code: String, val auto: Boolean, val systemLanguage: String?, val systemCountry: String?)

    fun stored(context: Context): Stored {
        val lang = current(context)
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Stored(lang.code, p.getBoolean(KEY_AUTO, true), p.getString(KEY_SYS_LANG, null), p.getString(KEY_SYS_COUNTRY, null))
    }

    /** Ayar dosyasına yazar (seçim kullanıcıdansa auto = false). */
    fun write(context: Context, code: String, auto: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CODE, AppLanguage.of(code).code).putBoolean(KEY_AUTO, auto).commit()
    }

    /**
     * Etkinliğin üstüne yazılan yapılandırma (`applyOverrideConfiguration`): yalnız dil ve yön tanımlı, öteki
     * alanlar (yazı boyutu, yön, gece modu) sistemden gelir. Etkinlik kendi yapılandırma değişikliklerini işlese de
     * dil korunur.
     */
    fun overrideConfiguration(lang: AppLanguage): Configuration = Configuration().apply {
        fontScale = 0f
        setLocale(lang.locale)
        setLayoutDirection(lang.locale)
    }

    /** Bağlamın yapılandırmasına dil (ve sağdan sola yön) uygulanır; koddaki metin tablosu da seçilir. */
    fun wrap(base: Context): Context {
        val lang = current(base)
        // v66 koddaki metinlerin tabloları dil bölmesinde (`raw-xx/i18n_content`); uygulamanın kendi bağlamından okunur
        if (I18n.source == null) I18n.source = { code -> openContent(base, code) }
        I18n.setLanguage(lang.code)
        val config = Configuration(base.resources.configuration)
        config.setLocale(lang.locale)
        config.setLayoutDirection(lang.locale)
        return base.createConfigurationContext(config)
    }

    /** Dilin kod metinleri tablosu (dil paketi cihazda yoksa Android taban tabloyu, İngilizceyi verir). */
    private fun openContent(context: Context, code: String): java.io.InputStream? = runCatching {
        val config = Configuration(context.resources.configuration).apply { setLocale(AppLanguage.of(code).locale) }
        context.createConfigurationContext(config).resources.openRawResource(com.karapp.drawguidance.R.raw.i18n_content)
    }.getOrNull()
}
