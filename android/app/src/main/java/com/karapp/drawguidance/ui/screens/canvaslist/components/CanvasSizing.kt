package com.karapp.drawguidance.ui.screens.canvaslist.components

import androidx.annotation.StringRes
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.CanvasKind
import kotlin.math.roundToInt

/** v40 özel boyut birimi: piksel, inç ya da santimetre (inç ve santimetre DPI ile piksele çevrilir). */
enum class SizeUnit(val symbol: String) { PX("px"), IN("in"), CM("cm"), MM("mm") }

/** v40 tuval türüne uygun hazır boyut ([width] × [height] piksel). */
data class SizePreset(val key: String, @StringRes val label: Int, val width: Int, val height: Int)

/** v40 özel boyut doğrulamasının sonucu. */
enum class SizeIssue { TOO_SMALL, TOO_LARGE, MEMORY }

/**
 * v40 yeni tuval boyutları: her türün kendi hazır boyutları (resimde kare, telefon duvar kâğıdı, 300 dpi A4; notta
 * A4/A5/Letter sayfaları; çizgi romanda ABD çizgi roman sayfası ve B5 manga; basit türlerde birkaç sade boyut) ve
 * "Özel" boyutun px / in / cm birimleriyle hesabı. Sınırlar: kenar [MIN_SIDE]–[MAX_SIDE] px (düzenleyicinin en büyük
 * tuvali) ve toplam piksel cihazın belleğine göre ([maxPixels]: bir katmanın ARGB bit eşlemi belleğin 1/16'sını aşmaz).
 */
object CanvasSizing {
    const val MIN_SIDE = 16
    const val MAX_SIDE = com.karapp.drawguidance.ui.screens.canvasedit.state.FrameController.MAX_CANVAS
    const val DEFAULT_DPI = 300
    const val MIN_DPI = 36
    const val MAX_DPI = 1200
    const val CUSTOM = "custom"

    private val square = SizePreset("square", R.string.v40_size_square, 1080, 1080)
    private val portrait = SizePreset("portrait", R.string.v40_size_portrait, 1080, 1920)
    private val landscape = SizePreset("landscape", R.string.v40_size_landscape, 1920, 1080)
    private val wallpaper = SizePreset("wallpaper", R.string.v40_size_wallpaper, 1080, 2400)
    private val a4Print = SizePreset("a4_300", R.string.v40_size_a4_300, 2480, 3508)
    // Not sayfaları 150 dpi (eski "Çalışma/Not (A4)" boyutu)
    private val a4 = SizePreset("a4", R.string.v40_size_a4, 1240, 1754)
    private val a5 = SizePreset("a5", R.string.v40_size_a5, 874, 1240)
    private val letter = SizePreset("letter", R.string.v40_size_letter, 1275, 1650)
    private val a4Landscape = SizePreset("a4_landscape", R.string.v40_size_a4_landscape, 1754, 1240)
    private val comicPage = SizePreset("comic_page", R.string.v40_size_comic_page, 1200, 1800)
    // ABD çizgi roman sayfası 6,625 × 10,25 in ve B5 manga (182 × 257 mm), 300 dpi
    private val usComic = SizePreset("us_comic", R.string.v40_size_us_comic, 1988, 3075)
    private val mangaB5 = SizePreset("manga_b5", R.string.v40_size_manga_b5, 2150, 3035)
    private val webtoon = SizePreset("webtoon", R.string.v40_size_webtoon, 800, 1280)

    // v64 K1 vektörel çizimin hazır boyutları (baskı boyutları 300 dpi; hepsi dikey yönüyle, Yatay seçilince döner)
    private val socialSquare = SizePreset("square", R.string.v64_size_social_square, 1080, 1080)
    private val socialPortrait = SizePreset("social_portrait", R.string.v64_size_social_portrait, 1080, 1350)
    private val story = SizePreset("story", R.string.v64_size_story, 1080, 1920)
    private val letter300 = SizePreset("letter_300", R.string.v64_size_letter, 2550, 3300)
    private val a3 = SizePreset("a3_300", R.string.v64_size_a3, 3508, 4961)
    private val a5Print = SizePreset("a5_300", R.string.v64_size_a5, 1748, 2480)
    private val legal = SizePreset("legal_300", R.string.v64_size_legal, 2550, 4200)
    private val tabloid = SizePreset("tabloid_300", R.string.v64_size_tabloid, 3300, 5100)
    private val web = SizePreset("web", R.string.v64_size_web, 1920, 1080)
    private val webSmall = SizePreset("web_small", R.string.v64_size_web_small, 1366, 768)
    private val phone = SizePreset("phone", R.string.v64_size_phone, 1170, 2532)
    private val tablet = SizePreset("tablet", R.string.v64_size_tablet, 1668, 2388)
    private val postcard = SizePreset("postcard", R.string.v64_size_postcard, 1200, 1800)
    private val businessCard = SizePreset("business_card", R.string.v64_size_business_card, 1050, 600)
    private val poster = SizePreset("poster_300", R.string.v64_size_poster, 5400, 7200)
    private val ytThumb = SizePreset("youtube_thumbnail", R.string.v64_size_youtube_thumbnail, 1280, 720)
    private val ytBanner = SizePreset("youtube_banner", R.string.v64_size_youtube_banner, 2560, 1440)
    private val fbCover = SizePreset("facebook_cover", R.string.v64_size_facebook_cover, 1640, 624)
    private val xHeader = SizePreset("x_header", R.string.v64_size_x_header, 1500, 500)
    private val linkedinBanner = SizePreset("linkedin_banner", R.string.v64_size_linkedin_banner, 1584, 396)
    private val appIcon = SizePreset("app_icon", R.string.v64_size_app_icon, 1024, 1024)

    /** Türün hazır boyutları; ilki türün öntanımlı boyutudur ([CanvasKind.defaultSize] ile aynı). */
    fun presets(kind: CanvasKind): List<SizePreset> = when (kind) {
        CanvasKind.ART -> listOf(
            socialSquare, socialPortrait, story, a4Print, letter300, a3, a5Print, legal, tabloid, web, webSmall, phone, wallpaper,
            tablet, postcard, businessCard, poster, ytThumb, ytBanner, fbCover, xHeader, linkedinBanner, appIcon,
        )
        CanvasKind.NOTES -> listOf(a4, a5, letter, a4Landscape)
        CanvasKind.COMIC -> listOf(comicPage, usComic, mangaB5, webtoon)
        CanvasKind.SIMPLE_ART -> listOf(square, portrait, landscape)
        CanvasKind.SIMPLE_NOTES -> listOf(a4, a5)
        CanvasKind.KIDS -> listOf(square, landscape)
    }

    /** [width] × [height] türün hazır boyutlarından biriyse onun anahtarı, değilse [CUSTOM]. */
    fun match(kind: CanvasKind, width: Int, height: Int): String =
        presets(kind).firstOrNull { it.width == width && it.height == height }?.key
            // v64 K1 vektörel çizimde döndürülmüş (yatay) hazır boyut da tanınır
            ?: presets(kind).firstOrNull { kind == CanvasKind.ART && it.width == height && it.height == width }?.key ?: CUSTOM

    /** v64 K1 türün özel boyut birimleri (vektörel çizimde px, mm, inç; ötekilerde px, inç, cm). */
    fun units(kind: CanvasKind): List<SizeUnit> =
        if (kind == CanvasKind.ART) listOf(SizeUnit.PX, SizeUnit.MM, SizeUnit.IN) else listOf(SizeUnit.PX, SizeUnit.IN, SizeUnit.CM)

    /** v64 K1 yön: [landscape] ise uzun kenar yatayda (kare değişmez). */
    fun oriented(width: Int, height: Int, landscape: Boolean): Pair<Int, Int> =
        if (landscape == (width >= height)) width to height else height to width

    /** Birimdeki değeri piksele çevirir (inç: × dpi, cm: ÷ 2,54 × dpi). */
    fun toPx(value: Double, unit: SizeUnit, dpi: Int): Int = when (unit) {
        SizeUnit.PX -> value.roundToInt()
        SizeUnit.IN -> (value * dpi).roundToInt()
        SizeUnit.CM -> (value / 2.54 * dpi).roundToInt()
        SizeUnit.MM -> (value / 25.4 * dpi).roundToInt()
    }

    /** Pikseli birime çevirir. */
    fun fromPx(px: Int, unit: SizeUnit, dpi: Int): Double = when (unit) {
        SizeUnit.PX -> px.toDouble()
        SizeUnit.IN -> px.toDouble() / dpi
        SizeUnit.CM -> px.toDouble() / dpi * 2.54
        SizeUnit.MM -> px.toDouble() / dpi * 25.4
    }

    /** Alanda gösterilecek değer: px tam sayı, in/cm en çok iki ondalık (sondaki sıfırlar atılır). */
    fun format(value: Double, unit: SizeUnit): String =
        if (unit == SizeUnit.PX) value.roundToInt().toString()
        else java.math.BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    /** Kullanıcının yazdığı sayı (virgül de ondalık ayırıcı sayılır); geçersizse null. */
    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }

    /** Bellekte güvenle açılabilecek en çok piksel. */
    fun maxPixels(maxMemory: Long = Runtime.getRuntime().maxMemory()): Long =
        minOf(MAX_SIDE.toLong() * MAX_SIDE, maxMemory / 16)

    /** Boyut uygun değilse sorunu (önce kenar sınırları, sonra bellek). */
    fun validate(width: Int, height: Int, maxPixels: Long = maxPixels()): SizeIssue? = when {
        width < MIN_SIDE || height < MIN_SIDE -> SizeIssue.TOO_SMALL
        width > MAX_SIDE || height > MAX_SIDE -> SizeIssue.TOO_LARGE
        width.toLong() * height > maxPixels -> SizeIssue.MEMORY
        else -> null
    }
}
