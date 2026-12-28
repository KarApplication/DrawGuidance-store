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
    AR("ar", "العربية", "Arabic", "ar", rtl = true);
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
