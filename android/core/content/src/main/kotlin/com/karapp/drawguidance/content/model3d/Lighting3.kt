package com.karapp.drawguidance.content.model3d

import kotlin.math.exp

/**
 * v58 B6.1 ışık stüdyosu (Swift `Lighting3` ile aynı): ana ışık ([SceneSettings.light]; gölgeyi o düşürür) ve en çok üç ek
 * ışık; hazır ortamlar; pozlama; fazla şiddette parlak yerlerin patlamaması için yumuşak üst sınır. Bütün çiziciler
 * (yazılım, GLES, Metal) ek ışıkları buradan alır.
 */
object Lighting3 {
    const val MAX_EXTRA = 3
    /** Yumuşak sınırın başladığı parlaklık. */
    const val KNEE = 0.8f

    /** Ek ışığın çiziciye hazır hâli: ışığa doğru birim yön ve şiddetle çarpılmış renk. */
    class Extra(val dir: V3, val r: Float, val g: Float, val b: Float)

    fun extras(scene: SceneSettings): List<Extra> = scene.lights.take(MAX_EXTRA).map { l ->
        val k = l.intensity.coerceIn(0f, 2f)
        Extra(l.direction, (l.color shr 16 and 0xFF) / 255f * k, (l.color shr 8 and 0xFF) / 255f * k, (l.color and 0xFF) / 255f * k)
    }

    /** Stüdyo ayarı kullanılıyor mu (değilse çiziciler v57 ile aynı pikselleri verir). */
    fun studio(scene: SceneSettings): Boolean = scene.lights.isNotEmpty() || scene.exposure != 1f || scene.light.intensity > 1f

    /** Yumuşak üst sınır: [KNEE] altı aynen, üstü 1'e yaklaşır ama geçmez. */
    fun cap(x: Float): Float = if (x <= KNEE) x else KNEE + (1f - KNEE) * (1f - exp(-(x - KNEE) / (1f - KNEE)))

    /** Hazır ortam: ana ışık, ek ışıklar ve pozlama. */
    class Preset(val id: String, val light: Light, val extras: List<Light>, val exposure: Float = 1f)

    val PRESETS: List<Preset> = listOf(
        Preset("daylight", Light(35f, 55f, 1f, 0.38f, 0xFFFFFAF0.toInt()), listOf(Light(215f, 30f, 0.25f, 0f, 0xFFBFD8FF.toInt()))),
        Preset("sunset", Light(290f, 12f, 1.15f, 0.22f, 0xFFFFB070.toInt()), listOf(Light(110f, 35f, 0.3f, 0f, 0xFF7A8CFF.toInt()))),
        Preset("night", Light(200f, 50f, 0.45f, 0.12f, 0xFF9DB4FF.toInt()), listOf(Light(20f, 20f, 0.35f, 0f, 0xFF6F8BFF.toInt())), 0.9f),
        Preset(
            "studio", Light(45f, 40f, 1.1f, 0.25f, 0xFFFFFFFF.toInt()),
            listOf(Light(315f, 25f, 0.45f, 0f, 0xFFFFFFFF.toInt()), Light(180f, 50f, 0.6f, 0f, 0xFFFFFFFF.toInt())),
        ),
        Preset("overcast", Light(0f, 80f, 0.55f, 0.6f, 0xFFF0F4F8.toInt()), emptyList()),
        Preset("indoor", Light(60f, 65f, 0.85f, 0.3f, 0xFFFFE2B8.toInt()), listOf(Light(240f, 35f, 0.3f, 0f, 0xFFFFF1DC.toInt()))),
        // v59 C4 beş yeni ortam (toplam 11)
        Preset("golden", Light(260f, 18f, 1.1f, 0.28f, 0xFFFFC879.toInt()), listOf(Light(80f, 30f, 0.25f, 0f, 0xFFFFE0B0.toInt()))),
        Preset("moonlight", Light(150f, 40f, 0.5f, 0.1f, 0xFFB8C8FF.toInt()), listOf(Light(330f, 15f, 0.2f, 0f, 0xFF5060A0.toInt())), 0.95f),
        Preset(
            "neon", Light(30f, 35f, 0.6f, 0.15f, 0xFFFF4FD8.toInt()),
            listOf(Light(210f, 35f, 0.7f, 0f, 0xFF35E0FF.toInt()), Light(120f, 70f, 0.25f, 0f, 0xFF8A5CFF.toInt())),
        ),
        Preset(
            "rim", Light(180f, 30f, 1.2f, 0.18f, 0xFFFFFFFF.toInt()),
            listOf(Light(20f, 25f, 0.35f, 0f, 0xFFEFF4FF.toInt()), Light(340f, 25f, 0.35f, 0f, 0xFFEFF4FF.toInt())),
        ),
        Preset("candle", Light(70f, 25f, 0.8f, 0.14f, 0xFFFF9A40.toInt()), listOf(Light(250f, 20f, 0.15f, 0f, 0xFFFFC080.toInt())), 0.95f),
    )

    /** v59 C4 zeminin yarı boyu (ızgara, dolu zemin): sahnenin büyüklüğüne göre. */
    fun floorSize(extent: Float): Float = kotlin.math.max(2f, kotlin.math.ceil(extent * 2.5f))

    /** v59 C4 dolu zeminin malzemesi (açık gri, mat). */
    val FLOOR_MATERIAL = Material(color = 0xFFE4E1DA.toInt(), kind = MaterialKind.MATTE, shine = 0f)

    fun preset(id: String): Preset? = PRESETS.firstOrNull { it.id == id }

    /** Hazır ortamı sahneye uygular (gölge, kenar, arka plan aynen kalır). */
    fun apply(scene: SceneSettings, id: String): SceneSettings {
        val p = preset(id) ?: return scene
        return scene.copy(light = p.light, lights = p.extras, exposure = p.exposure)
    }

    /** Renk tonu (0..360) ve doygunluktan (0..1) tam parlak ışık rengi. */
    fun color(hue: Float, sat: Float): Int = Dynamics3.hsvToRgb(hue / 360f, sat.coerceIn(0f, 1f), 1f, 0xFF)

    /** Işık renginin tonu ve doygunluğu. */
    fun hueSat(color: Int): Pair<Float, Float> = Dynamics3.rgbToHsv(color).let { it[0] * 360f to it[1] }
}
