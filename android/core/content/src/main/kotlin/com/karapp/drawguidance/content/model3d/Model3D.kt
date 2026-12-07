package com.karapp.drawguidance.content.model3d

import kotlin.math.sqrt

/**
 * v23 3B modelin veri yapıları (saf Kotlin, Android'e bağımlı değil). Dünya koordinatında Y yukarı, X sağa, Z bakana
 * doğru; zemin y = 0 düzlemidir. Bir model parçalardan (küp, küre, silindir… ya da köşe/yüz düzenlemesiyle değişmiş
 * ağlar), 3B düzlemlere çizilmiş çizgilerden, sahne ayarlarından (ışık, gölge, kenar çizgisi) ve kameradan oluşur.
 */
data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = V3(x * s, y * s, z * s)
    operator fun unaryMinus() = V3(-x, -y, -z)
    infix fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun mul(o: V3) = V3(x * o.x, y * o.y, z * o.z)
    val length: Float get() = sqrt(x * x + y * y + z * z)

    fun normalized(): V3 {
        val l = length
        return if (l < 1e-9f) this else V3(x / l, y / l, z / l)
    }

    fun get(axis: Int): Float = when (axis) { 0 -> x; 1 -> y; else -> z }

    fun with(axis: Int, v: Float): V3 = when (axis) { 0 -> copy(x = v); 1 -> copy(y = v); else -> copy(z = v) }

    companion object {
        val ZERO = V3(0f, 0f, 0f)
        val ONE = V3(1f, 1f, 1f)
        val UP = V3(0f, 1f, 0f)
    }
}

/** Hazır cisimler (parça eklerken seçilir; köşe/yüz düzenlemesinden sonra ağ serbestçe değişir). */
enum class PrimitiveKind {
    CUBE, SPHERE, CYLINDER, CONE, PYRAMID, PRISM3, PRISM6, TORUS, PLANE, DOME, CAPSULE, TUBE, WEDGE, STAR;

    /** Varsayılan olarak yumuşak gölgelenen (eğri yüzeyli) cisimler. */
    val smoothByDefault: Boolean get() = this == SPHERE || this == CYLINDER || this == CONE || this == TORUS ||
        this == DOME || this == CAPSULE || this == TUBE

    /** Doku eşlemesinin varsayılanı. */
    val uvByDefault: UvMode
        get() = when (this) {
            SPHERE, DOME, CAPSULE -> UvMode.SPHERE
            CYLINDER, CONE, TUBE, TORUS -> UvMode.CYLINDER
            else -> UvMode.BOX
        }
}

/**
 * Cismin üretim ayarları: [segments] çevredeki dilim sayısı, [rings] enlem/halka sayısı, [top] üst yarıçapın alt
 * yarıçapa oranı (kesik koni), [thickness] halka ve boru kalınlığı (0..1).
 */
data class PrimitiveSpec(
    val kind: PrimitiveKind,
    val segments: Int = 24,
    val rings: Int = 12,
    val top: Float = 1f,
    val thickness: Float = 0.3f,
)

/** Malzeme türü: ışığı nasıl yansıttığı. */
enum class MaterialKind { MATTE, PLASTIC, METAL, GLASS, GLOW }

/**
 * Yüzey: [color] ARGB (doku varsa onu tonlar; beyaz dokunun kendi rengi), [texture] doku kimliği, [textureScale] bir
 * dünya biriminde dokunun kaç kez tekrarlanacağının tersi (büyük = iri doku), [opacity] 0..1, [shine] parlaklık 0..1.
 */
data class Material(
    val color: Int = DEFAULT_COLOR,
    val texture: String? = null,
    val textureScale: Float = 1f,
    val opacity: Float = 1f,
    val kind: MaterialKind = MaterialKind.PLASTIC,
    val shine: Float = 0.5f,
    /**
     * v27 gradyan: ikinci renk (ARGB; null: tek renk). Renk [color]'dan buna parçanın kendi ekseni [gradientAxis]
     * (0 X, 1 Y, 2 Z) boyunca geçer; gradyanda doku kullanılmaz.
     */
    val gradient: Int? = null,
    val gradientAxis: Int = 1,
    /** v59 C5 pürüzlülük dokusu (gri; açık = pürüzlü, mat). */
    val roughnessMap: String? = null,
    /** v59 C5 metaliklik dokusu (gri; açık = metal). */
    val metallicMap: String? = null,
    /** v59 C5 normal dokusu (teğet uzayında; RGB = XYZ·0,5+0,5). */
    val normalMap: String? = null,
    /** v59 C5 ortam kapanması dokusu (gri; koyu = kapalı köşe). */
    val aoMap: String? = null,
) {
    val transparent: Boolean get() = opacity < 0.995f || kind == MaterialKind.GLASS

    /** v59 C5 malzemede ek doku var mı (yalnız yazılım çiziciler çizer). */
    val hasMaps: Boolean get() = roughnessMap != null || metallicMap != null || normalMap != null || aoMap != null

    companion object {
        const val DEFAULT_COLOR = 0xFF4F8BD6.toInt()
    }
}

/**
 * Doku eşlemesi: kutu (yüzün baktığı eksene göre), silindir, küre ya da düzlem (X–Z); v24 [MESH] ağın kendi doku
 * koordinatları (içe aktarılan modellerde; ağda yoksa kutu).
 */
enum class UvMode { BOX, CYLINDER, SPHERE, PLANAR, MESH }

/**
 * Modelin bir parçası: ağ ([mesh], nesne uzayında), konum, döndürme (derece; X, sonra Y, sonra Z), ölçek ve malzeme.
 * [faceMaterials] yüz başına farklı malzeme (yüz boyama). [primitive] null ise ağ elle düzenlenmiştir (cisim ayarları
 * değiştirilince ağ yeniden üretilmez).
 */
data class Part(
    val id: String,
    val name: String,
    val mesh: Mesh,
    val primitive: PrimitiveSpec?,
    val position: V3 = V3.ZERO,
    val rotation: V3 = V3.ZERO,
    val scale: V3 = V3.ONE,
    val material: Material = Material(),
    val faceMaterials: Map<Int, Material> = emptyMap(),
    val smooth: Boolean = false,
    val uv: UvMode = UvMode.BOX,
    val visible: Boolean = true,
    /** v26 parçanın grubu ([Model3D.groups] kimliği): gruptaki parçalar birlikte seçilir ve taşınır. */
    val group: String? = null,
    /** v56 kilitli cisim (eski 3B Şekillerim kaydından çevrilen parça): taşınır, üstüne çizilir, ağı düzenlenmez. */
    val locked: Boolean = false,
    /** v56 3B katmanı ([Model3D.layers] kimliği; null: ilk katman). */
    val layer: String? = null,
    /** v59 C5 boya katmanları (alttan üste; her biri renk, pürüzlülük, metalik dokusu taşır). */
    val paintLayers: List<PaintLayer3> = emptyList(),
) {
    fun materialOf(face: Int): Material = faceMaterials[face] ?: material
}

/** v26 parça grubu: kimlik ve ad (Parçalar panelinde başlık). */
data class Group3(val id: String, val name: String)

/**
 * 3B düzleme çizilmiş çizgi: dünya noktaları (x, y, z…), renk ve kalınlık (dünya birimi). v26 [time] çizildiği an
 * ("Son çizimi sil" için; silgiyle bölünen parçalar aynı anı taşır).
 */
class Stroke3(
    val id: String,
    val points: FloatArray,
    val color: Int,
    val width: Float,
    val time: Long = 0L,
    /** v56 nokta başına kalınlık çarpanı (kalem basıncı; 0..1+, null: düz kalınlık). Boyu [count] olur. */
    val widths: FloatArray? = null,
    /** v56 örtücülük 0..1. */
    val opacity: Float = 1f,
    /** v56 fırça türü ([Brush3D] sırası). */
    val brush: Int = 0,
    /** v56 çizildiği düzlemin ya da yüzün kimliği (bilgi; yapıştırmada kullanılır). */
    val plane: String? = null,
    /** v56 3B katmanı ([Model3D.layers] kimliği; null: ilk katman). */
    val layer: String? = null,
    /** v58 D3 v3 fırça ön ayarı ve varsayılandan farklı ayarları (null: v2 davranışı, [Brush3D]). */
    val style: String? = null,
    /** v58 nokta başına örtücülük (0..1; boyu [count]; null: düz [opacity]). */
    val opacities: FloatArray? = null,
    /** v58 nokta başına renk (ARGB; boyu [count]; null: düz [color]). */
    val colors: IntArray? = null,
    /** v58 şeridin yönü: [FACING_CAMERA] ya da [FACING_PLANE]. */
    val facing: Int = FACING_CAMERA,
    /** v58 simetri grup kimliği (kopyalar birlikte seçilir ve silinir). */
    val sym: String? = null,
    /** v58 rastgelelik tohumu (renk ve saçılma dinamikleri; iki platformda aynı). */
    val seed: Int = 0,
) {
    val count: Int get() = points.size / 3

    /** v58 D3 v3 alanlarından biri dolu mu (kayıt v3 yazılır). */
    val hasV3: Boolean get() = style != null || opacities != null || colors != null || facing != FACING_CAMERA || sym != null || seed != 0

    /** [i]. noktanın örtücülüğü. */
    fun opacityAt(i: Int): Float = opacity * (opacities?.getOrNull(i) ?: 1f)

    /** [i]. noktanın rengi. */
    fun colorAt(i: Int): Int = colors?.getOrNull(i) ?: color

    /** [i]. noktanın kalınlığı (dünya birimi). */
    fun widthAt(i: Int): Float = width * (widths?.getOrNull(i) ?: 1f)

    fun copy(
        points: FloatArray = this.points, color: Int = this.color, width: Float = this.width, widths: FloatArray? = this.widths,
        opacity: Float = this.opacity, layer: String? = this.layer, id: String = this.id,
        style: String? = this.style, opacities: FloatArray? = this.opacities, colors: IntArray? = this.colors, facing: Int = this.facing,
        sym: String? = this.sym, seed: Int = this.seed,
    ) = Stroke3(id, points, color, width, time, widths, opacity, brush, plane, layer, style, opacities, colors, facing, sym, seed)

    override fun equals(other: Any?): Boolean =
        other is Stroke3 && id == other.id && color == other.color && width == other.width && points.contentEquals(other.points) &&
            (widths?.contentEquals(other.widths ?: FloatArray(0)) ?: (other.widths == null)) && opacity == other.opacity &&
            brush == other.brush && plane == other.plane && layer == other.layer && style == other.style &&
            (opacities?.contentEquals(other.opacities ?: FloatArray(0)) ?: (other.opacities == null)) &&
            (colors?.contentEquals(other.colors ?: IntArray(0)) ?: (other.colors == null)) && facing == other.facing && sym == other.sym &&
            seed == other.seed

    companion object {
        const val FACING_CAMERA = 0
        const val FACING_PLANE = 1
    }

    override fun hashCode(): Int = (id.hashCode() * 31 + points.contentHashCode()) * 31 + color
}

/** v56 3B Çizim fırçaları (kalem, mürekkep, markör, geniş boya). */
enum class Brush3D { PEN, INK, MARKER, WIDE }

/** v56 3B katmanı: ad, görünür, kilitli. */
data class Layer3(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val locked: Boolean = false,
    /** v58 B6.2 katman örtücülüğü (0..1; öğelerin örtücülüğüyle çarpılır). */
    val opacity: Float = 1f,
    /** v58 B6.2 karışım modu (v59 C4: 2B'deki 17 modun hepsi; kodlar aşağıda). */
    val blend: Int = BLEND_NORMAL,
    /** v59 C4 üst grup katmanının kimliği (gruptaki katman). */
    val parent: String? = null,
    /** v59 C4 grup katmanı (öğesi olmaz; görünürlüğü, örtücülüğü ve karışım modu alt katmanlara geçer). */
    val isGroup: Boolean = false,
    /** v59 C4 kırpma maskesi: katman yalnız altındaki (kırpılmamış) katmanın göründüğü yerde görünür. */
    val clip: Boolean = false,
    /** v59 C4 katman maskesi: bu kimlikteki maske katmanının çizdiği yerde katman gizlenir. */
    val mask: String? = null,
    /** v59 C4 maske katmanı: öğeleri ekranda görünmez, yalnız maske olarak kullanılır. */
    val isMask: Boolean = false,
) {
    /** v58 D3 v3 katman alanı dolu mu. */
    val hasV3: Boolean get() = opacity != 1f || blend != BLEND_NORMAL || hasV4
    /** v59 C4 grup ve maske alanları dolu mu. */
    val hasV4: Boolean get() = parent != null || isGroup || clip || mask != null || isMask

    companion object {
        const val BLEND_NORMAL = 0
        const val BLEND_MULTIPLY = 1
        const val BLEND_SCREEN = 2
        const val BLEND_ADD = 3
        // v59 C4 2B'deki öteki modlar (3B kodları kayıtlı veriyle uyumlu kalsın diye 4'ten başlar)
        const val BLEND_OVERLAY = 4
        const val BLEND_DARKEN = 5
        const val BLEND_LIGHTEN = 6
        const val BLEND_COLOR_DODGE = 7
        const val BLEND_COLOR_BURN = 8
        const val BLEND_HARD_LIGHT = 9
        const val BLEND_SOFT_LIGHT = 10
        const val BLEND_DIFFERENCE = 11
        const val BLEND_EXCLUSION = 12
        const val BLEND_HUE = 13
        const val BLEND_SATURATION = 14
        const val BLEND_COLOR = 15
        const val BLEND_LUMINOSITY = 16
        const val BLEND_COUNT = 17

        /** GPU'nun sabit karışımıyla yapılabilen modlar (öteki modlarda yazılım çizici kullanılır). */
        fun gpuBlend(mode: Int): Boolean = mode in BLEND_NORMAL..BLEND_ADD
    }
}

/**
 * v56 çizim düzlemi: merkez [origin], düzlem içindeki birim eksenler [u] (sağ) ve [v] (yukarı). Normal u × v'dir.
 * [id] yapıştırıldığı yüzün ya da hazır yönün adı (bilgi).
 */
data class Plane3(val origin: V3, val u: V3, val v: V3, val id: String = "front") {
    val normal: V3 get() = (u cross v).normalized()

    /** Dünya noktasının düzlemdeki (u, v) koordinatı. */
    fun local(p: V3): Pair<Float, Float> { val d = p - origin; return (d dot u) to (d dot v) }

    fun world(a: Float, b: Float): V3 = origin + u * a + v * b
}

/** Işık: yatay ve dikey açı (derece; ışığın geldiği yön), güç, ortam ışığı ve rengi. */
data class Light(
    val yaw: Float = 35f,
    val pitch: Float = 55f,
    val intensity: Float = 1f,
    val ambient: Float = 0.38f,
    val color: Int = 0xFFFFFFFF.toInt(),
) {
    /** Işığa doğru birim yön. */
    val direction: V3
        get() {
            val y = Math.toRadians(yaw.toDouble()); val p = Math.toRadians(pitch.toDouble())
            return V3((kotlin.math.cos(p) * kotlin.math.sin(y)).toFloat(), kotlin.math.sin(p).toFloat(), (kotlin.math.cos(p) * kotlin.math.cos(y)).toFloat())
        }
}

/**
 * Sahne ayarları: ışık, zemine düşen gölge, kenar çizgileri (rengiyle), arka plan rengi (0: saydam) ve düzenleyicide
 * zemin ızgarası.
 */
data class SceneSettings(
    val light: Light = Light(),
    val shadow: Boolean = true,
    val edges: Boolean = true,
    val edgeColor: Int = 0xFF263238.toInt(),
    val background: Int = 0,
    val ground: Boolean = true,
    /** v58 B6.1 ek ışıklar (en çok 3; gölge düşürmez; ortam ışığı ana ışıkta). */
    val lights: List<Light> = emptyList(),
    /** v58 B6.1 pozlama (ışıkların ve ortamın çarpanı). */
    val exposure: Float = 1f,
    /** v59 C4 model ızgaralı zeminde durur (zemin dolu ve ızgaralı, gölge zemine düşer). */
    val floorGrid: Boolean = false,
) {
    /** v58 D3 v3 sahne alanı dolu mu. */
    val hasV3: Boolean get() = lights.isNotEmpty() || exposure != 1f || floorGrid
}

/**
 * Kamera: hedef noktanın çevresinde yatay dönüş ([yaw]) ve dikey eğim ([pitch], −89..89), perspektif (0 paralel … 1
 * güçlü) ve yakınlık.
 */
data class Camera3(
    val yaw: Float = 35f,
    val pitch: Float = 24f,
    val persp: Float = 0.35f,
    val zoom: Float = 1f,
    val target: V3 = V3(0f, 0.5f, 0f),
)

/** 3B model. */
data class Model3D(
    val id: String,
    val name: String,
    val parts: List<Part>,
    val strokes: List<Stroke3> = emptyList(),
    val scene: SceneSettings = SceneSettings(),
    val camera: Camera3 = Camera3(),
    /** v26 parça grupları. */
    val groups: List<Group3> = emptyList(),
    /** v56 3B katmanları (boşsa tek örtük katman). */
    val layers: List<Layer3> = emptyList(),
    /** v56 son kullanılan çizim düzlemi (null: ön düzlem). */
    val plane: Plane3? = null,
) {
    val isEmpty: Boolean get() = parts.none { it.visible } && strokes.isEmpty()

    /** v56 görünmez ya da kilitli katman (v59 C4: üst gruplarından biri gizli ya da kilitliyse de). */
    fun layerHidden(id: String?): Boolean = layerChain(id).any { !it.visible }
    fun layerLocked(id: String?): Boolean = layerChain(id).any { it.locked }

    /** v59 C4 katman ve üst grupları (kendisi önce; döngüye karşı en çok 16 düzey). */
    fun layerChain(id: String?): List<Layer3> {
        val out = ArrayList<Layer3>()
        var cur = layers.firstOrNull { it.id == (id ?: layers.firstOrNull()?.id) }
        while (cur != null && out.size < 16 && out.none { it.id == cur!!.id }) {
            out += cur
            val pid = cur.parent ?: break
            cur = layers.firstOrNull { it.id == pid && it.isGroup }
        }
        return out
    }

    /** v59 C4 katmanın etkin örtücülüğü (üst grupların örtücülükleriyle çarpılmış). */
    fun layerOpacity(id: String?): Float = layerChain(id).fold(1f) { a, l -> a * l.opacity }

    /** v56 çizimde görünenler: gizli katmanlardaki parça ve çizgiler çıkarılır. */
    fun visibleLayers(): Model3D = visibleLayers(null)

    /**
     * v58 görünen katmanlar: gizli katmanların öğeleri çıkar; [solo] verilirse (B6.3) yalnız o katman görünür; katman
     * örtücülüğü (B6.2) öğelerin örtücülüğüne katılır.
     */
    fun visibleLayers(solo: String?): Model3D {
        val soloId = solo?.takeIf { s -> layers.any { it.id == s } }
        fun hidden(id: String?): Boolean = layerHidden(id) || (soloId != null && (id ?: layers.firstOrNull()?.id) != soloId)
        fun opacityOf(id: String?): Float = layerOpacity(id)
        if (soloId == null && layers.none { !it.visible || it.opacity != 1f }) return this
        return copy(
            parts = parts.map { p ->
                when {
                    hidden(p.layer) -> p.copy(visible = false)
                    opacityOf(p.layer) < 1f -> {
                        val o = opacityOf(p.layer)
                        p.copy(material = p.material.copy(opacity = p.material.opacity * o), faceMaterials = p.faceMaterials.mapValues { (_, m) -> m.copy(opacity = m.opacity * o) })
                    }
                    else -> p
                }
            },
            strokes = strokes.filterNot { hidden(it.layer) }.map { s -> opacityOf(s.layer).let { o -> if (o < 1f) s.copy(opacity = s.opacity * o) else s } },
        )
    }

    /** v58 B6.2 öğenin katmanının karışım modu. */
    fun blendOf(layer: String?): Int = layerChain(layer).firstOrNull { it.blend != Layer3.BLEND_NORMAL }?.blend ?: Layer3.BLEND_NORMAL

    fun part(id: String): Part? = parts.firstOrNull { it.id == id }

    fun replacePart(part: Part): Model3D = copy(parts = parts.map { if (it.id == part.id) part else it })

    /** Toplam üçgen sayısı (bilgi satırı için). */
    val triangleCount: Int get() = parts.sumOf { p -> p.mesh.faces.sumOf { (it.size - 2).coerceAtLeast(0) } }

    /** v24 görünür parçaların toplam üçgen sayısı. */
    val visibleTriangles: Int get() = parts.filter { it.visible }.sumOf { p -> p.mesh.faces.sumOf { (it.size - 2).coerceAtLeast(0) } }
}

/** Dünya kutusu: en küçük ve en büyük köşe. */
data class Box3(val min: V3, val max: V3) {
    val center: V3 get() = (min + max) * 0.5f
    val size: V3 get() = max - min
    val radius: Float get() = size.length * 0.5f

    fun union(o: Box3) = Box3(
        V3(kotlin.math.min(min.x, o.min.x), kotlin.math.min(min.y, o.min.y), kotlin.math.min(min.z, o.min.z)),
        V3(kotlin.math.max(max.x, o.max.x), kotlin.math.max(max.y, o.max.y), kotlin.math.max(max.z, o.max.z)),
    )
}
