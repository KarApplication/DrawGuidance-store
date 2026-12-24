package com.karapp.drawguidance.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Kaydedilmiş tuvalin bu sürümde ne kadar okunabildiği. */
enum class DocHealth {
    OK,
    /** Kaydın sonu bozuk: okunabilen elemanlar açılır. */
    PARTIAL,
    /** Uygulamanın daha yeni sürümüyle yazılmış. */
    NEWER,
    UNREADABLE;

    /** Tuval açılıp düzenlenebilir mi. */
    val opens: Boolean get() = this == OK || this == PARTIAL
}

/**
 * v64 eski ve bozuk tuvallerle uyum: bu sürümde olmayan bir şekil, diyagram türü ya da yazı tipi tuvalin açılmasını
 * engellemez. Bilinmeyen değerler varsayılana döner; hiç okunamayan elemanın bilgisi olduğu gibi saklanır
 * ([Stroke.lost]) ve yerine yer tutucu çizilir. iOS karşılığı `Compat.swift`.
 */
object Compat {

    /** Şekil tanımı; okunamazsa null. Alt yol sayıları nokta sayısıyla uyuşmuyorsa tek yol sayılır. */
    fun shape(json: Json, raw: String, points: Int): ShapeSpec? {
        val spec = runCatching { json.decodeFromString(ShapeSpec.serializer(), raw) }.getOrNull()
            ?: runCatching { json.decodeFromJsonElement(ShapeSpec.serializer(), shapeCore(json.parseToJsonElement(raw))) }.getOrNull()
            ?: return null
        return if (spec.subpaths.any { it.count < 0 }) spec.copy(subpaths = listOf(SubPath(points))) else spec
    }

    /** Ek bilgilerden (grafik, panel, parametre) biri okunamıyorsa yalnız çizgiler ve biçim kalır. */
    private fun shapeCore(e: JsonElement): JsonElement {
        val o = e as? JsonObject ?: return e
        return JsonObject(o.filterKeys { it == "kind" || it == "subpaths" || it == "style" })
    }

    /** Diyagram tanımı; türü ya da bir düğümün biçimi bu sürümde yoksa varsayılanla okunur, hiç okunamazsa null. */
    fun diagram(json: Json, raw: String): DiagramSpec? =
        runCatching { json.decodeFromString(DiagramSpec.serializer(), raw) }.getOrNull()
            ?: runCatching { json.decodeFromJsonElement(DiagramSpec.serializer(), diagramKnown(json.parseToJsonElement(raw))) }.getOrNull()

    private val diagramKinds = DiagramKind.entries.mapTo(HashSet()) { it.name }

    private fun diagramKnown(e: JsonElement): JsonElement {
        val o = e as? JsonObject ?: return e
        val kind = (o["kind"] as? JsonPrimitive)?.content
        return if (kind in diagramKinds) o else JsonObject(o + ("kind" to JsonPrimitive(DiagramKind.FLOW.name)))
    }

    /** Liste JSON'u: okunamayan öğe atlanır, ötekiler korunur. */
    fun <T> list(json: Json, raw: String, serializer: kotlinx.serialization.KSerializer<T>): List<T> {
        val arr = runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { e -> runCatching { json.decodeFromJsonElement(serializer, e) }.getOrNull() }
    }

    /** Eleman bu sürümde çizilemiyor: yerine yer tutucu gösterilir. */
    fun isMissing(s: Stroke): Boolean = when (s.brushType) {
        BrushType.SHAPE -> s.shape == null || s.shape.subpaths.isEmpty()
        BrushType.DIAGRAM -> s.diagram == null
        BrushType.TEXT -> s.text == null
        BrushType.FORMULA -> s.formula == null
        else -> false
    }

    fun missingCount(pages: List<List<Stroke>>): Int = pages.sumOf { p -> p.count(::isMissing) }

    /**
     * Yer tutucunun kutusu (sol, üst, sağ, alt): elemanın noktalarının sınırı. Nokta yoksa null; tek nokta ya da çok
     * ince eleman görülebilecek kadar büyütülür.
     */
    fun box(s: Stroke): FloatArray? {
        if (s.points.isEmpty()) return null
        var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
        for (p in s.points) { l = minOf(l, p.x); t = minOf(t, p.y); r = maxOf(r, p.x); b = maxOf(b, p.y) }
        if (r - l < MIN_BOX) { val c = (l + r) / 2f; l = c - MIN_BOX / 2f; r = c + MIN_BOX / 2f }
        if (b - t < MIN_BOX) { val c = (t + b) / 2f; t = c - MIN_BOX / 2f; b = c + MIN_BOX / 2f }
        return floatArrayOf(l, t, r, b)
    }

    private const val MIN_BOX = 48f

    /**
     * Sayı olmayan ya da sonsuz değerler (bozuk kayıt) çizimi, sınır hesabını ve seçimi bozmasın: koordinat önceki
     * geçerli noktaya, öteki değerler varsayılana çekilir. Sorunsuz eleman aynı nesne olarak döner.
     */
    fun clean(s: Stroke): Stroke {
        val bad = s.points.any { !usable(it.x) || !usable(it.y) }
        val size = s.sizePx.isFinite() && s.sizePx in 0f..MAX_SIZE
        val opacity = s.opacity.isFinite(); val flow = s.flow.isFinite(); val strength = s.strength.isFinite()
        val clip = s.clip?.any { !usable(it.x) || !usable(it.y) } == true
        val color = validColor(s.colorHex)
        if (!bad && size && opacity && flow && strength && !clip && color) return s
        return s.copy(
            points = if (bad) cleanPoints(s.points) else s.points,
            sizePx = if (size) s.sizePx else 4f,
            opacity = if (opacity) s.opacity else 1f,
            flow = if (flow) s.flow else 1f,
            strength = if (strength) s.strength else 1f,
            clip = if (clip) null else s.clip,
            colorHex = if (color) s.colorHex else "#000000",
        )
    }

    private fun cleanPoints(points: List<StrokePoint>): List<StrokePoint> {
        val first = points.firstOrNull { usable(it.x) && usable(it.y) } ?: return emptyList()
        var x = first.x; var y = first.y
        return points.map { p ->
            val ok = usable(p.x) && usable(p.y)
            if (ok) { x = p.x; y = p.y; p } else p.copy(x = x, y = y)
        }
    }

    private fun usable(v: Float) = v.isFinite() && kotlin.math.abs(v) <= MAX_COORD

    private fun validColor(hex: String): Boolean =
        (hex.length == 7 || hex.length == 9) && hex[0] == '#' && (1 until hex.length).all { hex[it] in '0'..'9' || hex[it] in 'a'..'f' || hex[it] in 'A'..'F' }

    private const val MAX_COORD = 1e7f
    private const val MAX_SIZE = 1e5f
}
