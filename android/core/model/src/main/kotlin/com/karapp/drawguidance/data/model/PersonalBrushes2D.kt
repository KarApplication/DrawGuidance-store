package com.karapp.drawguidance.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * v59 K14e 2B fırça kütüphanesi: kullanıcının kaydettiği kişisel fırçalar (taban fırça, boyut, opaklık, akış, güç ve
 * görünüm ayarları; çift fırça dahil) ve arama. Bütün tuvallerde ve modlarda ortaktır. Saf (Swift `PersonalBrushes2D`).
 */
object PersonalBrushes2D {
    @Serializable
    data class Brush(
        val id: String,
        val name: String,
        val base: BrushType,
        val size: Float,
        val opacity: Float = 1f,
        val flow: Float = 1f,
        val strength: Float = 1f,
        val params: BrushParams? = null,
    )

    const val MAX = 60
    const val MAX_NAME = 40

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; encodeDefaults = false }

    fun encode(list: List<Brush>): String = json.encodeToString(ListSerializer(Brush.serializer()), list)

    fun decode(text: String?): List<Brush> =
        if (text.isNullOrBlank()) emptyList() else runCatching { json.decodeFromString(ListSerializer(Brush.serializer()), text) }.getOrDefault(emptyList())

    /** Ad temizliği: kırpılır, boşsa [fallback], en çok [MAX_NAME] karakter. */
    fun cleanName(name: String, fallback: String): String = name.trim().ifEmpty { fallback.trim() }.take(MAX_NAME)

    /** Yeni fırça başa eklenir; aynı adlı fırçanın yerine geçer; en çok [MAX]. */
    fun add(list: List<Brush>, brush: Brush): List<Brush> =
        (listOf(brush) + list.filterNot { it.id == brush.id || it.name.equals(brush.name, ignoreCase = true) }).take(MAX)

    fun remove(list: List<Brush>, id: String): List<Brush> = list.filterNot { it.id == id }

    fun rename(list: List<Brush>, id: String, name: String): List<Brush> =
        list.map { if (it.id == id) it.copy(name = cleanName(name, it.name)) else it }

    /** Arama: ad (büyük/küçük harf ve Türkçe i/ı farkı gözetmeden) sorguyu içeriyor mu; boş sorgu her şeyi eşler. */
    fun matches(label: String, query: String): Boolean {
        val q = fold(query.trim())
        return q.isEmpty() || fold(label).contains(q)
    }

    fun fold(s: String): String = s.lowercase().replace("i\u0307", "i")
        .replace('ı', 'i').replace('İ', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
}
