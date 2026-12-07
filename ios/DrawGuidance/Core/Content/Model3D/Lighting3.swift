import Foundation

/// v58 B6.1 ışık stüdyosu (Android `Lighting3` ile aynı): ana ışık (`SceneSettings.light`; gölgeyi o düşürür) ve en çok üç
/// ek ışık; hazır ortamlar; pozlama; fazla şiddette parlak yerlerin patlamaması için yumuşak üst sınır. Bütün çiziciler
/// (yazılım, Metal) ek ışıkları buradan alır.
enum Lighting3 {
    static let MAX_EXTRA = 3
    /// Yumuşak sınırın başladığı parlaklık.
    static let KNEE: Float = 0.8

    /// Ek ışığın çiziciye hazır hâli: ışığa doğru birim yön ve şiddetle çarpılmış renk.
    struct Extra {
        let dir: V3
        let r: Float, g: Float, b: Float
    }

    static func extras(_ scene: SceneSettings) -> [Extra] {
        scene.lights.prefix(MAX_EXTRA).map { l in
            let k = min(max(l.intensity, 0), 2)
            let c = Int(l.color)
            return Extra(dir: l.direction, r: Float((c >> 16) & 0xFF) / 255 * k, g: Float((c >> 8) & 0xFF) / 255 * k, b: Float(c & 0xFF) / 255 * k)
        }
    }

    /// Stüdyo ayarı kullanılıyor mu (değilse çiziciler v57 ile aynı pikselleri verir).
    static func studio(_ scene: SceneSettings) -> Bool { !scene.lights.isEmpty || scene.exposure != 1 || scene.light.intensity > 1 }

    /// Yumuşak üst sınır: `KNEE` altı aynen, üstü 1'e yaklaşır ama geçmez.
    static func cap(_ x: Float) -> Float { x <= KNEE ? x : KNEE + (1 - KNEE) * (1 - exp(-(x - KNEE) / (1 - KNEE))) }

    /// Hazır ortam: ana ışık, ek ışıklar ve pozlama.
    struct Preset {
        let id: String
        let light: Light
        let extras: [Light]
        var exposure: Float = 1
    }

    private static func light(_ yaw: Float, _ pitch: Float, _ intensity: Float, _ ambient: Float, _ color: UInt32) -> Light {
        Light(yaw: yaw, pitch: pitch, intensity: intensity, ambient: ambient, color: Int32(bitPattern: color))
    }

    static let PRESETS: [Preset] = [
        Preset(id: "daylight", light: light(35, 55, 1, 0.38, 0xFFFF_FAF0), extras: [light(215, 30, 0.25, 0, 0xFFBF_D8FF)]),
        Preset(id: "sunset", light: light(290, 12, 1.15, 0.22, 0xFFFF_B070), extras: [light(110, 35, 0.3, 0, 0xFF7A_8CFF)]),
        Preset(id: "night", light: light(200, 50, 0.45, 0.12, 0xFF9D_B4FF), extras: [light(20, 20, 0.35, 0, 0xFF6F_8BFF)], exposure: 0.9),
        Preset(id: "studio", light: light(45, 40, 1.1, 0.25, 0xFFFF_FFFF),
               extras: [light(315, 25, 0.45, 0, 0xFFFF_FFFF), light(180, 50, 0.6, 0, 0xFFFF_FFFF)]),
        Preset(id: "overcast", light: light(0, 80, 0.55, 0.6, 0xFFF0_F4F8), extras: []),
        Preset(id: "indoor", light: light(60, 65, 0.85, 0.3, 0xFFFF_E2B8), extras: [light(240, 35, 0.3, 0, 0xFFFF_F1DC)]),
        // v59 C4 beş yeni ortam (toplam 11)
        Preset(id: "golden", light: light(260, 18, 1.1, 0.28, 0xFFFF_C879), extras: [light(80, 30, 0.25, 0, 0xFFFF_E0B0)]),
        Preset(id: "moonlight", light: light(150, 40, 0.5, 0.1, 0xFFB8_C8FF), extras: [light(330, 15, 0.2, 0, 0xFF50_60A0)], exposure: 0.95),
        Preset(id: "neon", light: light(30, 35, 0.6, 0.15, 0xFFFF_4FD8),
               extras: [light(210, 35, 0.7, 0, 0xFF35_E0FF), light(120, 70, 0.25, 0, 0xFF8A_5CFF)]),
        Preset(id: "rim", light: light(180, 30, 1.2, 0.18, 0xFFFF_FFFF),
               extras: [light(20, 25, 0.35, 0, 0xFFEF_F4FF), light(340, 25, 0.35, 0, 0xFFEF_F4FF)]),
        Preset(id: "candle", light: light(70, 25, 0.8, 0.14, 0xFFFF_9A40), extras: [light(250, 20, 0.15, 0, 0xFFFF_C080)], exposure: 0.95),
    ]

    /// v59 C4 zeminin yarı boyu (ızgara, dolu zemin): sahnenin büyüklüğüne göre.
    static func floorSize(_ extent: Float) -> Float { max(2, (extent * 2.5).rounded(.up)) }

    /// v59 C4 dolu zeminin malzemesi (açık gri, mat).
    static let FLOOR_MATERIAL = Material(color: Int32(bitPattern: 0xFFE4_E1DA), kind: .MATTE, shine: 0)

    static func preset(_ id: String) -> Preset? { PRESETS.first { $0.id == id } }

    /// Hazır ortamı sahneye uygular (gölge, kenar, arka plan aynen kalır).
    static func apply(_ scene: SceneSettings, _ id: String) -> SceneSettings {
        guard let p = preset(id) else { return scene }
        var s = scene
        s.light = p.light; s.lights = p.extras; s.exposure = p.exposure
        return s
    }

    /// Renk tonu (0..360) ve doygunluktan (0..1) tam parlak ışık rengi.
    static func color(_ hue: Float, _ sat: Float) -> Int32 { Dynamics3.hsvToRgb(hue / 360, min(max(sat, 0), 1), 1, 0xFF) }

    /// Işık renginin tonu (0..360) ve doygunluğu.
    static func hueSat(_ color: Int32) -> (Float, Float) {
        let h = Dynamics3.rgbToHsv(color)
        return (h.0 * 360, h.1)
    }
}
