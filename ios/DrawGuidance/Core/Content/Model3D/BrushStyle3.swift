import Foundation

/// v58 B1 3B Çizim fırça ayarları (Android `BrushStyle3` ile aynı alanlar, ön ayarlar ve kayıt metni). Değer aralıkları
/// `claude/v58-3b-cizim-algoritma.md` Bölüm 1 ve 3. Kayıtta (`Stroke3.style`) ön ayar kimliği ve yalnız ön ayardan
/// farklı alanlar tutulur ([encode]).
struct BrushStyle3: Equatable {
    var preset: String
    /// Çizimde kullanılan temel fırça (kalınlık ölçeği ve yüzeye boya için).
    var base: Brush3D
    var sizeScale: Float = 1
    var streamline: Float = 0
    var stabilization: Float = 0
    var motion: Float = 0
    var expression: Float = 0
    var taperStart: Float = 0
    var taperEnd: Float = 0
    var minTip: Float = 0.35
    var taperOpacity: Float = 0
    var pressureSize: Float = 0
    var pressureOpacity: Float = 0
    var tiltThreshold: Float = 0
    var tiltWiden: Float = 0
    var tiltLighten: Float = 0
    /// Yassı ucun açısı (derece; < 0 kapalı). Kalem yön bildirirse kalemin yönü kullanılır.
    var nibAngle: Float = -1
    var nibMin: Float = 0.25
    var jitterLateral: Float = 0
    var fallOff: Float = 0
    var strokeHue: Float = 0
    var strokeSat: Float = 0
    var strokeBri: Float = 0
    var stampHue: Float = 0
    var stampSat: Float = 0
    var stampBri: Float = 0
    var pressureShade: Float = 0
    var speedSize: Float = 0
    var speedOpacity: Float = 0
    var render: Int = BrushStyle3.RENDER_NORMAL
    var maxOpacity: Float = 1
    var minSize: Float = 0.08
    var maxSize: Float = 1.6
    var facing: Int = Stroke3.FACING_CAMERA
    /// v59 C1.1 kenar sertliği, yuvarlaklık (< 1 elips uç), elips ucun açısı (derece).
    var hardness: Float = 1
    var roundness: Float = 1
    var tipAngle: Float = 0
    /// v59 C1.2 doku (`Grain3`), davranışı, ölçeği ve derinliği.
    var grain: Int = Grain3.NONE
    var grainMode: Int = Grain3.MOVING
    var grainScale: Float = 1
    var grainDepth: Float = 0.6
    /// v59 C1.3 damga aralığı (kalınlığın katı; 0 sürekli şerit) ve boyuna saçılma.
    var spacing: Float = 0
    var jitterLong: Float = 0
    /// v59 C1.4 eğimle ikinci renge geçiş ve ikinci renk (ARGB; 0: ana rengin koyusu).
    var tiltColor: Float = 0
    var secondColor: Int32 = 0
    /// v59 C1.5 ıslak kenar, yanık kenar, sulandırma, yük (1: boya bitmez), ıslaklık titreşimi.
    var wetEdge: Float = 0
    var burntEdge: Float = 0
    var dilution: Float = 0
    var load: Float = 1
    var wetJitter: Float = 0
    /// v59 C1.6 malzeme (`Material3`) ve parlaklık.
    var material: Int = Material3.TOON
    var gloss: Float = 0.5
    /// v59 C1.7 damga şekli (`Stamp3`) ve rastgele dönme.
    var stamp: Int = Stamp3.NONE
    var stampRotation: Float = 0
    /// v59 C1.9 çift fırça: ikinci fırçanın ön ayar kimliği (ucu bu fırçadan, dokusu ve damgası ikinciden).
    var dual: String? = nil

    static let RENDER_NORMAL = 0, RENDER_GLAZE = 1, RENDER_BLEND = 2
    static let PEN = "pen", INK = "ink", MARKER = "marker", WIDE = "wide", GRAPHITE = "graphite", CHARCOAL = "charcoal",
               GOUACHE = "gouache", WATERCOLOR = "watercolor", SPRAY = "spray", CALLIGRAPHY = "calligraphy"
    // v59 C1.11
    static let PASTEL = "pastel", FELT = "felt", OIL = "oil", BALLPOINT = "ballpoint", CHROME = "chrome", LEAVES = "leaves", STARS = "stars"

    var stabilizer: Stabilizer3 { Stabilizer3(streamline: streamline, stabilization: stabilization, motion: motion, expression: expression) }
    var hasColorDynamics: Bool {
        strokeHue > 0 || strokeSat > 0 || strokeBri > 0 || stampHue > 0 || stampSat > 0 || stampBri > 0 || pressureShade != 0 || tiltColor > 0
    }

    /// v59 C1.4 eğimle geçilen ikinci renk ([secondColor] yoksa ana rengin %45'i).
    func secondOf(_ color: Int32) -> Int32 {
        if secondColor != 0 { return secondColor }
        let u = UInt32(bitPattern: color)
        func ch(_ sh: UInt32) -> UInt32 { UInt32(min(max(Int(Float((u >> sh) & 0xFF) * 0.45 + 0.5), 0), 255)) << sh }
        return Int32(bitPattern: (u & 0xFF00_0000) | ch(16) | ch(8) | ch(0))
    }

    /// B1.13 ön ayarlar: mevcut 4 fırça yeni ayarlarla ve 6 yeni ön ayar (sıra panelde de bu).
    static let PRESETS: [BrushStyle3] = [
        BrushStyle3(preset: PEN, base: .PEN, streamline: 0.2, taperStart: 0.05, taperEnd: 0.1, minTip: 0.35, pressureSize: 0.7),
        BrushStyle3(preset: INK, base: .INK, streamline: 0.35, taperStart: 0.15, taperEnd: 0.25, minTip: 0.2, pressureSize: 0.8),
        // v59: yarı yumuşak uç, hafif hareketli doku
        BrushStyle3(preset: MARKER, base: .MARKER, sizeScale: 1.8, streamline: 0.15, pressureOpacity: 0.5, render: RENDER_GLAZE, maxOpacity: 0.6,
                    hardness: 0.7, grain: Grain3.NOISE, grainDepth: 0.2),
        // v59: yassı, yumuşak uç
        BrushStyle3(preset: WIDE, base: .WIDE, sizeScale: 2.6, streamline: 0.1, taperEnd: 0.15, pressureSize: 0.5, render: RENDER_BLEND,
                    facing: Stroke3.FACING_PLANE, hardness: 0.5),
        // v59: grafit dokusu (hareketli)
        BrushStyle3(preset: GRAPHITE, base: .PEN, sizeScale: 0.6, streamline: 0.1, taperStart: 0.05, taperEnd: 0.05, pressureSize: 0.4,
                    pressureOpacity: 0.8, tiltThreshold: 0.3, tiltWiden: 1.5, tiltLighten: 0.5, render: RENDER_GLAZE,
                    hardness: 0.85, grain: Grain3.NOISE, grainDepth: 0.7),
        // v59: kaba uç, kömür dokusu düzleme sabit
        BrushStyle3(preset: CHARCOAL, base: .INK, sizeScale: 1.4, pressureOpacity: 0.7, tiltWiden: 1, stampBri: 0.03, render: RENDER_BLEND,
                    facing: Stroke3.FACING_PLANE, hardness: 0.6, grain: Grain3.CHARCOAL, grainMode: Grain3.PLANE, grainDepth: 0.8),
        // v59: kuru fırça dokusu (hareketli)
        BrushStyle3(preset: GOUACHE, base: .INK, sizeScale: 1.6, streamline: 0.1, taperEnd: 0.2, pressureSize: 0.6, strokeHue: 0.02,
                    render: RENDER_BLEND, facing: Stroke3.FACING_PLANE, hardness: 0.85, grain: Grain3.DRYBRUSH, grainDepth: 0.5),
        // v59: yumuşak uç, kağıt dokusu düzleme sabit, ıslak kenar, sulandırma ve ıslaklık titreşimi
        BrushStyle3(preset: WATERCOLOR, base: .INK, sizeScale: 2, streamline: 0.2, taperStart: 0.2, taperEnd: 0.3, taperOpacity: 0.6,
                    pressureOpacity: 0.8, strokeHue: 0.03, strokeSat: 0.1, render: RENDER_GLAZE, maxOpacity: 0.5, facing: Stroke3.FACING_PLANE,
                    hardness: 0.4, grain: Grain3.PAPER, grainMode: Grain3.PLANE, grainDepth: 0.5, wetEdge: 0.6, dilution: 0.2, wetJitter: 0.25),
        // v59: nokta damgası
        BrushStyle3(preset: SPRAY, base: .MARKER, sizeScale: 2.2, pressureOpacity: 0.6, jitterLateral: 0.8, fallOff: 0.6, render: RENDER_BLEND,
                    maxOpacity: 0.45, hardness: 0.3, spacing: 0.6, jitterLong: 0.5, stamp: Stamp3.DOT),
        BrushStyle3(preset: CALLIGRAPHY, base: .INK, streamline: 0.5, taperEnd: 0.1, pressureSize: 0.7, nibAngle: 30, nibMin: 0.2, maxSize: 2),
        // v59 C1.11 fırça kütüphanesi: yedi yeni ön ayar (Android ile aynı)
        BrushStyle3(preset: PASTEL, base: .INK, sizeScale: 1.5, pressureOpacity: 0.6, render: RENDER_BLEND, facing: Stroke3.FACING_PLANE,
                    hardness: 0.55, grain: Grain3.PAPER, grainMode: Grain3.PLANE, grainDepth: 0.85),
        BrushStyle3(preset: FELT, base: .MARKER, sizeScale: 1.2, streamline: 0.15, render: RENDER_GLAZE, maxOpacity: 0.85, hardness: 0.9, wetEdge: 0.25),
        BrushStyle3(preset: OIL, base: .INK, sizeScale: 1.8, streamline: 0.1, pressureSize: 0.5, render: RENDER_BLEND, facing: Stroke3.FACING_PLANE,
                    hardness: 0.8, grain: Grain3.CANVAS, grainDepth: 0.35, material: Material3.SATIN, gloss: 0.6),
        BrushStyle3(preset: BALLPOINT, base: .PEN, sizeScale: 0.4, streamline: 0.25, pressureOpacity: 0.5, hardness: 0.95, grain: Grain3.NOISE,
                    grainDepth: 0.25),
        BrushStyle3(preset: CHROME, base: .INK, sizeScale: 1.4, streamline: 0.3, material: Material3.METAL, gloss: 0.9),
        BrushStyle3(preset: LEAVES, base: .MARKER, sizeScale: 2.4, jitterLateral: 0.3, strokeHue: 0.04, stampBri: 0.08, hardness: 0.9,
                    spacing: 0.8, jitterLong: 0.4, stamp: Stamp3.LEAF, stampRotation: 0.35),
        BrushStyle3(preset: STARS, base: .MARKER, sizeScale: 2, jitterLateral: 0.5, stampHue: 0.08, hardness: 0.95, spacing: 1.4,
                    jitterLong: 0.6, stamp: Stamp3.STAR, stampRotation: 1),
    ]

    static func preset(_ id: String) -> BrushStyle3 { PRESETS.first { $0.preset == id } ?? PRESETS[0] }

    /// Eski (v2) çizginin fırçası.
    static func forBrush(_ b: Brush3D) -> BrushStyle3 {
        switch b {
        case .PEN: return preset(PEN)
        case .INK: return preset(INK)
        case .MARKER: return preset(MARKER)
        case .WIDE: return preset(WIDE)
        }
    }

    /// Kayıt anahtarları (Android ile aynı).
    private static let FIELDS: [(String, WritableKeyPath<BrushStyle3, Float>)] = [
        ("sz", \.sizeScale), ("sl", \.streamline), ("sb", \.stabilization), ("mf", \.motion), ("ex", \.expression),
        ("ts", \.taperStart), ("te", \.taperEnd), ("mt", \.minTip), ("to", \.taperOpacity), ("ps", \.pressureSize), ("po", \.pressureOpacity),
        ("tt", \.tiltThreshold), ("tw", \.tiltWiden), ("tl", \.tiltLighten), ("na", \.nibAngle), ("nm", \.nibMin), ("jl", \.jitterLateral),
        ("fo", \.fallOff), ("sh", \.strokeHue), ("ss", \.strokeSat), ("sv", \.strokeBri), ("dh", \.stampHue), ("ds", \.stampSat),
        ("dv", \.stampBri), ("pc", \.pressureShade), ("vs", \.speedSize), ("vo", \.speedOpacity), ("rm", \.renderF), ("mo", \.maxOpacity),
        ("mn", \.minSize), ("mx", \.maxSize), ("fc", \.facingF),
        // v59 C1.1–C1.7
        ("hd", \.hardness), ("rd", \.roundness), ("ta", \.tipAngle), ("gr", \.grainF), ("gm", \.grainModeF), ("gs", \.grainScale),
        ("gd", \.grainDepth), ("sp", \.spacing), ("jo", \.jitterLong), ("tc", \.tiltColor), ("we", \.wetEdge), ("be", \.burntEdge),
        ("di", \.dilution), ("ld", \.load), ("wj", \.wetJitter), ("mk", \.materialF), ("gl", \.gloss), ("sk", \.stampF), ("sr", \.stampRotation),
    ]

    private var renderF: Float { get { Float(render) } set { render = Int(newValue) } }
    private var facingF: Float { get { Float(facing) } set { facing = Int(newValue) } }
    private var grainF: Float { get { Float(grain) } set { grain = Int(newValue) } }
    private var grainModeF: Float { get { Float(grainMode) } set { grainMode = Int(newValue) } }
    private var materialF: Float { get { Float(material) } set { material = Int(newValue) } }
    private var stampF: Float { get { Float(stamp) } set { stamp = Int(newValue) } }

    private static func fmt(_ v: Float) -> String { v == v.rounded() && abs(v) < 1e9 ? String(Int(v)) : String(v) }

    /// Kayıt metni: ön ayar ve ondan farklı alanlar ("p=suluboya;st=0.4").
    func encode() -> String {
        let def = BrushStyle3.preset(preset)
        var out = "p=" + preset
        for (key, path) in BrushStyle3.FIELDS where self[keyPath: path] != def[keyPath: path] {
            out += ";" + key + "=" + BrushStyle3.fmt(self[keyPath: path])
        }
        // v59 C1.4 ikinci renk onaltılık (Float'a sığmaz)
        if secondColor != def.secondColor { out += ";c2=" + String(format: "%08X", UInt32(bitPattern: secondColor)) }
        if let d = dual, d != def.dual { out += ";du=" + d }
        return out
    }

    /// [encode] metninden ayarlar (bilinmeyen alanlar yok sayılır).
    static func decode(_ text: String?) -> BrushStyle3? {
        guard let text, !text.isEmpty else { return nil }
        let parts = text.split(separator: ";").map(String.init)
        guard let first = parts.first, first.hasPrefix("p=") else { return nil }
        let id = String(first.dropFirst(2))
        var s = preset(id)
        s.preset = id
        for kv in parts.dropFirst() {
            if kv.hasPrefix("du=") {
                let d = String(kv.dropFirst(3))
                if PRESETS.contains(where: { $0.preset == d }) { s.dual = d }
                continue
            }
            if kv.hasPrefix("c2=") {
                if let u = UInt32(kv.dropFirst(3), radix: 16) { s.secondColor = Int32(bitPattern: u) }
                continue
            }
            guard let i = kv.firstIndex(of: "="), let v = Float(kv[kv.index(after: i)...]) else { continue }
            let key = String(kv[..<i])
            if let path = FIELDS.first(where: { $0.0 == key })?.1 { s[keyPath: path] = v }
        }
        return s
    }
}

/// v58 B1 dinamikler (Android `Dynamics3` ile aynı hesap): örnek başına kalınlık çarpanı, örtücülük ve renk.
enum Dynamics3 {
    struct Result { let widths: [Float]; let opacities: [Float]?; let colors: [Int32]? }

    private static func smooth(_ edge: Float) -> Float { let t = min(max(edge, 0), 1); return t * t * (3 - 2 * t) }

    /// v59 C1.5 yükün örtücülüğe etkisi: yük arttıkça boya daha uzun yolda biter (kalınlığın 4..64 katı).
    static func loadFactor(_ s: Float, _ width: Float, _ load: Float) -> Float {
        guard width > 0 else { return 1 }
        let len = width * (4 + 60 * min(max(load, 0), 1))
        return max(0.12, 1 - smooth(s / len) * 0.88)
    }

    private static let wetSalt: Int32 = 0x3E7A_11C5

    /// İki ARGB rengin karışımı (alfa ilk renginki).
    static func mix(_ a: Int32, _ b: Int32, _ t0: Float) -> Int32 {
        let t = min(max(t0, 0), 1)
        let ua = UInt32(bitPattern: a), ub = UInt32(bitPattern: b)
        func ch(_ sh: UInt32) -> UInt32 {
            let x = Float((ua >> sh) & 0xFF), y = Float((ub >> sh) & 0xFF)
            return UInt32(min(max(Int(x + (y - x) * t + 0.5), 0), 255)) << sh
        }
        return Int32(bitPattern: (ua & 0xFF00_0000) | ch(16) | ch(8) | ch(0))
    }

    static func apply(_ style: BrushStyle3, _ s: [Float], _ total: Float, pressures: [Float]?, tilts: [Float]?, speeds: [Float]?,
                      dirs: [Float]?, orients: [Float]?, color: Int32, seed: Int32, baseWidth: Float = 0) -> Result {
        let n = s.count
        var widths = [Float](repeating: 1, count: n)
        var ops = [Float](repeating: 1, count: n)
        let ls = style.taperStart * total, le = style.taperEnd * total
        var anyOpacity = false
        func at(_ a: [Float]?, _ i: Int, _ d: Float) -> Float { guard let a, i < a.count else { return d }; return a[i] }
        for i in 0..<n {
            let p = min(max(at(pressures, i, 1), 0), 1)
            let v = min(max(at(speeds, i, 0), 0), 1)
            let tilt = min(max(at(tilts, i, 0), 0), 1)
            let te: Float = style.tiltThreshold >= 1 ? 0 : max(0, (tilt - style.tiltThreshold) / (1 - style.tiltThreshold))
            let ts = ls > 0 ? smooth(s[i] / ls) : 1
            let tend = le > 0 ? smooth((total - s[i]) / le) : 1
            let taper = ts * tend
            let tp = style.minTip + (1 - style.minTip) * taper
            var nib: Float = 1
            // B1.5 yassı uç; v59 C1.1 elips uç (yuvarlaklık < 1)
            let flat = style.nibAngle >= 0
            if flat || style.roundness < 0.999, let dirs {
                let o = at(orients, i, 0)
                let minor: Float = flat ? style.nibMin : min(max(style.roundness, 0.1), 1)
                let deg: Float = flat ? style.nibAngle : style.tipAngle
                let nibRad: Float = o > 0 ? o * 2 * 3.1415927 : deg * 3.1415927 / 180
                nib = minor + (1 - minor) * abs(sin(dirs[i] - nibRad))
            }
            let w = (1 + (p - 1) * style.pressureSize) * (1 - v * style.speedSize) * (1 + style.tiltWiden * te) * tp * nib
            widths[i] = min(max(w, style.minSize), style.maxSize)
            let fall: Float = total > 0 ? 1 - style.fallOff * (s[i] / total) : 1
            let o = (1 + (p - 1) * style.pressureOpacity) * (1 - v * style.speedOpacity) * (1 - style.tiltLighten * te) * fall *
                (1 + (taper - 1) * style.taperOpacity)
            // v59 C1.5 sulandırma ve yük
            let ld: Float = style.load < 0.999 ? loadFactor(s[i], baseWidth, style.load) : 1
            ops[i] = min(max(o * (1 - 0.7 * style.dilution) * ld, 0), 1)
        }
        // v59 C1.5 ıslaklık titreşimi (renk dizisinden ayrı üreteç)
        if style.wetJitter > 0, n > 0 {
            var rng = Rng3(seed ^ wetSalt)
            let step = max(1, n / 12)
            var knots = [Float](repeating: 1, count: n / step + 2)
            for k in 0..<knots.count { knots[k] = 1 - style.wetJitter * 0.6 * rng.nextFloat() }
            for i in 0..<n {
                let f = i / step
                let t = Float(i % step) / Float(step)
                ops[i] = min(max(ops[i] * (knots[f] + (knots[f + 1] - knots[f]) * t), 0), 1)
            }
        }
        for i in 0..<n where ops[i] < 0.999 { anyOpacity = true }
        var colors: [Int32]? = nil
        if style.hasColorDynamics {
            var rng = Rng3(seed)
            let hsv = rgbToHsv(color)
            let h0 = hsv.0 + rng.nextSigned() * style.strokeHue
            let s0 = hsv.1 + rng.nextSigned() * style.strokeSat
            let v0 = hsv.2 + rng.nextSigned() * style.strokeBri
            let alpha = Int((UInt32(bitPattern: color) >> 24) & 0xFF)
            var out: [Int32] = []
            out.reserveCapacity(n)
            let second = style.secondOf(color)
            for i in 0..<n {
                let p = min(max(at(pressures, i, 1), 0), 1)
                let h = h0 + rng.nextSigned() * style.stampHue
                let sat = s0 + rng.nextSigned() * style.stampSat
                let bri = v0 + rng.nextSigned() * style.stampBri + style.pressureShade * (p - 0.5) * 2
                let c = hsvToRgb(h, min(max(sat, 0), 1), min(max(bri, 0), 1), alpha)
                // v59 C1.4 eğimle ikinci renge geçiş
                if style.tiltColor > 0 {
                    let tilt = min(max(at(tilts, i, 0), 0), 1)
                    let te: Float = style.tiltThreshold >= 1 ? 0 : max(0, (tilt - style.tiltThreshold) / (1 - style.tiltThreshold))
                    out.append(mix(c, second, style.tiltColor * te))
                } else {
                    out.append(c)
                }
            }
            colors = out
        }
        return Result(widths: widths, opacities: anyOpacity ? ops : nil, colors: colors)
    }

    /// ARGB → (ton 0..1, doygunluk, açıklık).
    static func rgbToHsv(_ c: Int32) -> (Float, Float, Float) {
        let u = UInt32(bitPattern: c)
        let r = Float((u >> 16) & 0xFF) / 255, g = Float((u >> 8) & 0xFF) / 255, b = Float(u & 0xFF) / 255
        let mx = max(r, max(g, b)), mn = min(r, min(g, b)), d = mx - mn
        var h: Float = 0
        if d > 1e-6 {
            if mx == r { h = ((g - b) / d) / 6 } else if mx == g { h = ((b - r) / d + 2) / 6 } else { h = ((r - g) / d + 4) / 6 }
            if h < 0 { h += 1 }
        }
        return (h, mx > 1e-6 ? d / mx : 0, mx)
    }

    /// (ton, doygunluk, açıklık) → ARGB (ton döner).
    static func hsvToRgb(_ h0: Float, _ s: Float, _ v: Float, _ alpha: Int) -> Int32 {
        var h = h0 - h0.rounded(.down)
        h *= 6
        let i = min(max(Int(h), 0), 5)
        let f = h - Float(i)
        let p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f))
        let rgb: (Float, Float, Float)
        switch i {
        case 0: rgb = (v, t, p)
        case 1: rgb = (q, v, p)
        case 2: rgb = (p, v, t)
        case 3: rgb = (p, q, v)
        case 4: rgb = (t, p, v)
        default: rgb = (v, p, q)
        }
        func ch(_ x: Float) -> UInt32 { UInt32(min(max(Int(x * 255 + 0.5), 0), 255)) }
        return Int32(bitPattern: UInt32(alpha & 0xFF) << 24 | ch(rgb.0) << 16 | ch(rgb.1) << 8 | ch(rgb.2))
    }

    /// Yay uzunlukları (dünya noktaları, x y z üçlüleri).
    static func arcLengths(_ points: [Float]) -> [Float] {
        let n = points.count / 3
        var out = [Float](repeating: 0, count: n)
        if n < 2 { return out }
        for i in 1..<n {
            let dx = points[3 * i] - points[3 * i - 3], dy = points[3 * i + 1] - points[3 * i - 2], dz = points[3 * i + 2] - points[3 * i - 1]
            out[i] = out[i - 1] + (dx * dx + dy * dy + dz * dz).squareRoot()
        }
        return out
    }
}
