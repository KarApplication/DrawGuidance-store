package com.karapp.drawguidance.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * v59 K24 2B fırça ön ayarları (sanatsal ve vektörel çizim): Infinite Painter'daki fırça ailelerinden esinlenen
 * kurşun kalem, mürekkep, kaligrafi, marker ve boyama fırçaları. Her ön ayar var olan bir fırça türünün ([base]) üstüne
 * boyut, opaklık, akışkanlık, güç ve görünüm ayarlarıdır ([params]); çizilen iz sıradan bir fırça izidir (kayıt
 * biçimi değişmez). Tablo tek kaynaktır: `brush-presets-2d.json` (iOS'ta aynı dosya, testle eşitlenir). Adlar
 * `v59_bp_<id>` metinleriyle dile göre gösterilir.
 */
object BrushPresets2D {
    enum class Category { PENCILS, INKING, CALLIGRAPHY, MARKERS, PAINTING }

    @Serializable
    data class Preset(
        val id: String,
        val cat: Category,
        val base: BrushType,
        val size: Float,
        val opacity: Float = 1f,
        val flow: Float = 1f,
        val strength: Float = 1f,
        val params: BrushParams? = null,
    ) {
        /** Metin anahtarı (dile göre ad). */
        val nameKey: String get() = "v59_bp_$id"
    }

    @Serializable
    private data class Table(val version: Int, val presets: List<Preset>)

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** Kaynak dosyanın metni (testlerde iOS kopyasıyla karşılaştırılır). */
    fun rawJson(): String = BrushPresets2D::class.java.getResourceAsStream("/brush-presets-2d.json")!!.use { it.readBytes().toString(Charsets.UTF_8) }

    val all: List<Preset> by lazy { parse(rawJson()) }

    fun parse(text: String): List<Preset> = json.decodeFromString(Table.serializer(), text).presets

    fun byId(id: String?): Preset? = id?.let { k -> all.firstOrNull { it.id == k } }

    fun of(category: Category): List<Preset> = all.filter { it.cat == category }
}
