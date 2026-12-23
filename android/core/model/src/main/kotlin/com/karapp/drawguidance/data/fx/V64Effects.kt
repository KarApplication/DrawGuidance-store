package com.karapp.drawguidance.data.fx

/**
 * v64 K5–K7 efekt penceresinin efektleri (Ahmet'in 17 Aralık listesi, 12 kategori). Her efektin kimliği, kategorisi,
 * Türkçe adı (diğer diller `I18n` tablolarında), İngilizce karşılığı, ayarları ve işlevi. iOS `V64Effects.swift` aynı.
 */
class FxParam(val key: String, val label: String, val min: Float, val max: Float, val def: Float, val step: Float = 0f) {
    /** Tamsayı ayar (adım 1). */
    val integer: Boolean get() = step >= 1f
}

/** Efekt ayar değerleri (verilmeyen ayar varsayılanını alır). */
class FxArgs(private val def: FxDef, private val values: Map<String, Float>) {
    operator fun get(key: String): Float = values[key] ?: def.params.firstOrNull { it.key == key }?.def ?: 0f
    fun i(key: String): Int = Math.round(get(key))
}

class FxDef(
    val id: String,
    val category: Int,
    val tr: String,
    val en: String,
    val params: List<FxParam>,
    val fn: (FxImage, FxArgs) -> FxImage,
) {
    fun defaults(): Map<String, Float> = params.associate { it.key to it.def }
}

object V64Effects {
    /** Kategoriler (1..12): Türkçe ad, İngilizce. */
    val categories: List<Pair<String, String>> = listOf(
        "Renk ve ton" to "Color & Tone", "Bulanıklaştırma" to "Blur", "Keskinleştirme ve detay" to "Sharpen & Detail",
        "Gürültü ve doku" to "Noise & Texture", "Sanatsal efektler" to "Artistic", "Kenar ve kontur" to "Edges & Contours",
        "Deformasyon ve geometrik" to "Distort & Geometry", "Işık ve gölge" to "Light & Shadow", "Kabartma ve yüzey" to "Emboss & Surface",
        "Piksel ve renk paleti" to "Pixel & Palette", "Morfolojik ve şekil işleme" to "Morphology", "Özel görüntü işleme" to "Special",
    )

    val all: List<FxDef> by lazy { FxColor.defs + FxBlur.defs + FxArt.defs + FxGeo.defs + FxMisc.defs }

    private val byId: Map<String, FxDef> by lazy { all.associateBy { it.id } }

    fun find(id: String): FxDef? = byId[id]

    /** Kategorinin efektleri (Kabartma iki kategoride de görünür). */
    fun of(category: Int): List<FxDef> = all.filter { it.category == category } + (if (category == 9) listOfNotNull(find("emboss")) else emptyList())

    /** Efekti uygular (bilinmeyen kimlikte kaynak döner). */
    fun apply(id: String, src: FxImage, values: Map<String, Float> = emptyMap()): FxImage {
        val d = find(id) ?: return src
        if (src.w <= 0 || src.h <= 0) return src
        return d.fn(src, FxArgs(d, values))
    }
}

internal fun p(key: String, label: String, min: Float, max: Float, def: Float, step: Float = 0f) = FxParam(key, label, min, max, def, step)
internal fun pi(key: String, label: String, min: Int, max: Int, def: Int) = FxParam(key, label, min.toFloat(), max.toFloat(), def.toFloat(), 1f)
internal fun fx(id: String, cat: Int, tr: String, en: String, vararg params: FxParam, fn: (FxImage, FxArgs) -> FxImage) = FxDef(id, cat, tr, en, params.toList(), fn)
