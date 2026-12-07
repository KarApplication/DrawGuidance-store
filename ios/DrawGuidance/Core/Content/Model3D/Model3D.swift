import Foundation

/// v23 3B modelin veri yapıları (Android `model3d/Model3D.kt`). Dünyada Y yukarı, X sağa, Z bakana doğru; zemin y = 0.
struct V3: Hashable {
    var x: Float, y: Float, z: Float
    init(_ x: Float, _ y: Float, _ z: Float) { self.x = x; self.y = y; self.z = z }

    static func + (a: V3, o: V3) -> V3 { V3(a.x + o.x, a.y + o.y, a.z + o.z) }
    static func - (a: V3, o: V3) -> V3 { V3(a.x - o.x, a.y - o.y, a.z - o.z) }
    static func * (a: V3, s: Float) -> V3 { V3(a.x * s, a.y * s, a.z * s) }
    static prefix func - (a: V3) -> V3 { V3(-a.x, -a.y, -a.z) }
    func dot(_ o: V3) -> Float { x * o.x + y * o.y + z * o.z }
    func cross(_ o: V3) -> V3 { V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x) }
    func mul(_ o: V3) -> V3 { V3(x * o.x, y * o.y, z * o.z) }
    var length: Float { (x * x + y * y + z * z).squareRoot() }

    func normalized() -> V3 {
        let l = length
        return l < 1e-9 ? self : V3(x / l, y / l, z / l)
    }

    func get(_ axis: Int) -> Float { axis == 0 ? x : axis == 1 ? y : z }

    func with(_ axis: Int, _ v: Float) -> V3 {
        var c = self
        switch axis { case 0: c.x = v; case 1: c.y = v; default: c.z = v }
        return c
    }

    static let ZERO = V3(0, 0, 0)
    static let ONE = V3(1, 1, 1)
    static let UP = V3(0, 1, 0)
}

/// Hazır cisimler.
enum PrimitiveKind: Int, CaseIterable {
    case CUBE, SPHERE, CYLINDER, CONE, PYRAMID, PRISM3, PRISM6, TORUS, PLANE, DOME, CAPSULE, TUBE, WEDGE, STAR

    var name: String { String(describing: self) }

    var smoothByDefault: Bool {
        switch self { case .SPHERE, .CYLINDER, .CONE, .TORUS, .DOME, .CAPSULE, .TUBE: return true; default: return false }
    }

    var uvByDefault: UvMode {
        switch self {
        case .SPHERE, .DOME, .CAPSULE: return .SPHERE
        case .CYLINDER, .CONE, .TUBE, .TORUS: return .CYLINDER
        default: return .BOX
        }
    }
}

/// Cismin üretim ayarları.
struct PrimitiveSpec: Hashable {
    var kind: PrimitiveKind
    var segments: Int = 24
    var rings: Int = 12
    var top: Float = 1
    var thickness: Float = 0.3
    init(_ kind: PrimitiveKind, _ segments: Int = 24, _ rings: Int = 12, top: Float = 1, thickness: Float = 0.3) {
        self.kind = kind; self.segments = segments; self.rings = rings; self.top = top; self.thickness = thickness
    }
}

enum MaterialKind: Int, CaseIterable { case MATTE, PLASTIC, METAL, GLASS, GLOW }

/// Yüzey malzemesi.
struct Material: Hashable {
    var color: Int32 = Material.DEFAULT_COLOR
    var texture: String? = nil
    var textureScale: Float = 1
    var opacity: Float = 1
    var kind: MaterialKind = .PLASTIC
    var shine: Float = 0.5
    /// v27 gradyan ikinci rengi (nil: tek renk).
    var gradient: Int32? = nil
    var gradientAxis: Int = 1
    /// v59 C5 pürüzlülük, metaliklik, normal ve ortam kapanması dokuları (yalnız yazılım çizici çizer).
    var roughnessMap: String? = nil
    var metallicMap: String? = nil
    var normalMap: String? = nil
    var aoMap: String? = nil

    var transparent: Bool { opacity < 0.995 || kind == .GLASS }
    var hasMaps: Bool { roughnessMap != nil || metallicMap != nil || normalMap != nil || aoMap != nil }

    static let DEFAULT_COLOR: Int32 = Int32(bitPattern: 0xFF4F_8BD6)
}

enum UvMode: Int, CaseIterable { case BOX, CYLINDER, SPHERE, PLANAR, MESH }

/// Modelin bir parçası.
struct Part {
    var id: String
    var name: String
    var mesh: Mesh
    var primitive: PrimitiveSpec?
    var position: V3 = .ZERO
    var rotation: V3 = .ZERO
    var scale: V3 = .ONE
    var material: Material = Material()
    var faceMaterials: [Int: Material] = [:]
    var smooth: Bool = false
    var uv: UvMode = .BOX
    var visible: Bool = true
    var group: String? = nil
    /// v56 kilitli cisim (eski 3B Şekillerim kaydından çevrilen parça): taşınır, üstüne çizilir, ağı düzenlenmez.
    var locked: Bool = false
    /// v56 3B katmanı ([Model3D.layers] kimliği; nil: ilk katman).
    var layer: String? = nil
    /// v59 C5 boya katmanları (alttan üste).
    var paintLayers: [PaintLayer3] = []

    init(_ id: String, _ name: String, _ mesh: Mesh, _ primitive: PrimitiveSpec?, position: V3 = .ZERO, rotation: V3 = .ZERO,
         scale: V3 = .ONE, material: Material = Material(), faceMaterials: [Int: Material] = [:], smooth: Bool = false,
         uv: UvMode = .BOX, visible: Bool = true, group: String? = nil, locked: Bool = false, layer: String? = nil,
         paintLayers: [PaintLayer3] = []) {
        self.id = id; self.name = name; self.mesh = mesh; self.primitive = primitive; self.position = position
        self.rotation = rotation; self.scale = scale; self.material = material; self.faceMaterials = faceMaterials
        self.smooth = smooth; self.uv = uv; self.visible = visible; self.group = group; self.locked = locked; self.layer = layer
        self.paintLayers = paintLayers
    }

    func materialOf(_ face: Int) -> Material { faceMaterials[face] ?? material }
}

struct Group3: Hashable { var id: String; var name: String }

/// 3B düzleme çizilmiş çizgi. v56: nokta kalınlıkları (basınç), örtücülük, fırça, düzlem ve katman.
struct Stroke3: Equatable {
    let id: String
    let points: [Float]
    let color: Int32
    let width: Float
    var time: Int64 = 0
    /// v56 nokta başına kalınlık çarpanı (nil: düz kalınlık). Boyu [count] olur.
    var widths: [Float]? = nil
    var opacity: Float = 1
    /// v56 fırça türü ([Brush3D] sırası).
    var brush: Int = 0
    var plane: String? = nil
    var layer: String? = nil
    /// v58 D3 v3 fırça ön ayarı ve varsayılandan farklı ayarları (nil: v2 davranışı, [Brush3D]).
    var style: String? = nil
    /// v58 nokta başına örtücülük (0..1; boyu [count]; nil: düz [opacity]).
    var opacities: [Float]? = nil
    /// v58 nokta başına renk (ARGB; boyu [count]; nil: düz [color]).
    var colors: [Int32]? = nil
    /// v58 şeridin yönü: [FACING_CAMERA] ya da [FACING_PLANE].
    var facing: Int = Stroke3.FACING_CAMERA
    /// v58 simetri grup kimliği.
    var sym: String? = nil
    /// v58 rastgelelik tohumu (iki platformda aynı).
    var seed: Int32 = 0

    static let FACING_CAMERA = 0, FACING_PLANE = 1

    init(_ id: String, _ points: [Float], _ color: Int32, _ width: Float, time: Int64 = 0, widths: [Float]? = nil,
         opacity: Float = 1, brush: Int = 0, plane: String? = nil, layer: String? = nil, style: String? = nil, opacities: [Float]? = nil,
         colors: [Int32]? = nil, facing: Int = Stroke3.FACING_CAMERA, sym: String? = nil, seed: Int32 = 0) {
        self.id = id; self.points = points; self.color = color; self.width = width; self.time = time
        self.widths = widths; self.opacity = opacity; self.brush = brush; self.plane = plane; self.layer = layer
        self.style = style; self.opacities = opacities; self.colors = colors; self.facing = facing; self.sym = sym; self.seed = seed
    }
    var count: Int { points.count / 3 }

    /// v58 D3 v3 alanlarından biri dolu mu (kayıt v3 yazılır).
    var hasV3: Bool { style != nil || opacities != nil || colors != nil || facing != Stroke3.FACING_CAMERA || sym != nil || seed != 0 }

    /// [i]. noktanın örtücülüğü.
    func opacityAt(_ i: Int) -> Float {
        guard let o = opacities, i >= 0, i < o.count else { return opacity }
        return opacity * o[i]
    }

    /// [i]. noktanın rengi.
    func colorAt(_ i: Int) -> Int32 {
        guard let c = colors, i >= 0, i < c.count else { return color }
        return c[i]
    }

    /// [i]. noktanın kalınlığı (dünya birimi).
    func widthAt(_ i: Int) -> Float {
        guard let w = widths, i >= 0, i < w.count else { return width }
        return width * w[i]
    }

    func copy(points: [Float]? = nil, color: Int32? = nil, width: Float? = nil, widths: [Float]?? = nil, opacity: Float? = nil,
              layer: String?? = nil, id: String? = nil) -> Stroke3 {
        Stroke3(id ?? self.id, points ?? self.points, color ?? self.color, width ?? self.width, time: time,
                widths: widths ?? self.widths, opacity: opacity ?? self.opacity, brush: brush, plane: plane, layer: layer ?? self.layer,
                style: style, opacities: opacities, colors: colors, facing: facing, sym: sym, seed: seed)
    }

    static func == (a: Stroke3, b: Stroke3) -> Bool {
        a.id == b.id && a.color == b.color && a.width == b.width && a.points == b.points && a.widths == b.widths &&
            a.opacity == b.opacity && a.brush == b.brush && a.plane == b.plane && a.layer == b.layer && a.style == b.style &&
            a.opacities == b.opacities && a.colors == b.colors && a.facing == b.facing && a.sym == b.sym && a.seed == b.seed
    }
}

/// v56 3B Çizim fırçaları (kalem, mürekkep, markör, geniş boya).
enum Brush3D: Int, CaseIterable { case PEN, INK, MARKER, WIDE }

/// v56 3B katmanı: ad, görünür, kilitli.
struct Layer3: Hashable {
    static let BLEND_NORMAL = 0
    static let BLEND_MULTIPLY = 1
    static let BLEND_SCREEN = 2
    static let BLEND_ADD = 3
    // v59 C4 2B'deki öteki modlar (3B kodları kayıtlı veriyle uyumlu kalsın diye 4'ten başlar)
    static let BLEND_OVERLAY = 4
    static let BLEND_DARKEN = 5
    static let BLEND_LIGHTEN = 6
    static let BLEND_COLOR_DODGE = 7
    static let BLEND_COLOR_BURN = 8
    static let BLEND_HARD_LIGHT = 9
    static let BLEND_SOFT_LIGHT = 10
    static let BLEND_DIFFERENCE = 11
    static let BLEND_EXCLUSION = 12
    static let BLEND_HUE = 13
    static let BLEND_SATURATION = 14
    static let BLEND_COLOR = 15
    static let BLEND_LUMINOSITY = 16
    static let BLEND_COUNT = 17

    /// GPU'nun sabit karışımıyla yapılabilen modlar (öteki modlarda yazılım çizici kullanılır).
    static func gpuBlend(_ mode: Int) -> Bool { (BLEND_NORMAL...BLEND_ADD).contains(mode) }

    var id: String
    var name: String
    var visible: Bool = true
    var locked: Bool = false
    /// v58 B6.2 katman örtücülüğü (0..1; öğelerin örtücülüğüyle çarpılır).
    var opacity: Float = 1
    /// v58 B6.2 karışım modu (v59 C4: 17 mod).
    var blend: Int = Layer3.BLEND_NORMAL
    /// v59 C4 üst grup katmanının kimliği.
    var parent: String? = nil
    /// v59 C4 grup katmanı (öğesi olmaz; görünürlüğü, örtücülüğü ve karışım modu alt katmanlara geçer).
    var isGroup: Bool = false
    /// v59 C4 kırpma maskesi: katman yalnız altındaki (kırpılmamış) katmanın göründüğü yerde görünür.
    var clip: Bool = false
    /// v59 C4 katman maskesi: bu kimlikteki maske katmanının çizdiği yerde katman gizlenir.
    var mask: String? = nil
    /// v59 C4 maske katmanı: öğeleri ekranda görünmez.
    var isMask: Bool = false
    init(_ id: String, _ name: String, visible: Bool = true, locked: Bool = false, opacity: Float = 1, blend: Int = Layer3.BLEND_NORMAL,
         parent: String? = nil, isGroup: Bool = false, clip: Bool = false, mask: String? = nil, isMask: Bool = false) {
        self.id = id; self.name = name; self.visible = visible; self.locked = locked; self.opacity = opacity; self.blend = blend
        self.parent = parent; self.isGroup = isGroup; self.clip = clip; self.mask = mask; self.isMask = isMask
    }

    /// v58 D3 v3 katman alanı dolu mu.
    var hasV3: Bool { opacity != 1 || blend != Layer3.BLEND_NORMAL || hasV4 }
    /// v59 C4 grup ve maske alanları dolu mu.
    var hasV4: Bool { parent != nil || isGroup || clip || mask != nil || isMask }
}

/// v56 çizim düzlemi: merkez [origin], düzlem içindeki birim eksenler [u] (sağ) ve [v] (yukarı). Normal u × v'dir.
struct Plane3: Hashable {
    var origin: V3
    var u: V3
    var v: V3
    var id: String = "front"
    init(_ origin: V3, _ u: V3, _ v: V3, id: String = "front") { self.origin = origin; self.u = u; self.v = v; self.id = id }

    var normal: V3 { u.cross(v).normalized() }

    /// Dünya noktasının düzlemdeki (u, v) koordinatı.
    func local(_ p: V3) -> (Float, Float) { let d = p - origin; return (d.dot(u), d.dot(v)) }

    func world(_ a: Float, _ b: Float) -> V3 { origin + u * a + v * b }
}

struct Light: Equatable {
    var yaw: Float = 35
    var pitch: Float = 55
    var intensity: Float = 1
    var ambient: Float = 0.38
    var color: Int32 = -1

    var direction: V3 {
        let y = toRadians(Double(yaw)), p = toRadians(Double(pitch))
        return V3(Float(cos(p) * sin(y)), Float(sin(p)), Float(cos(p) * cos(y)))
    }
}

struct SceneSettings: Equatable {
    var light = Light()
    var shadow = true
    var edges = true
    var edgeColor: Int32 = Int32(bitPattern: 0xFF26_3238)
    var background: Int32 = 0
    var ground = true
    /// v58 B6.1 ek ışıklar (en çok 3; gölge düşürmez; ortam ışığı ana ışıkta).
    var lights: [Light] = []
    /// v58 B6.1 pozlama (ışıkların ve ortamın çarpanı).
    var exposure: Float = 1
    /// v59 C4 model ızgaralı zeminde durur (zemin dolu ve ızgaralı).
    var floorGrid = false

    /// v58 D3 v3 sahne alanı dolu mu.
    var hasV3: Bool { !lights.isEmpty || exposure != 1 || floorGrid }
}

struct Camera3: Equatable {
    var yaw: Float = 35
    var pitch: Float = 24
    var persp: Float = 0.35
    var zoom: Float = 1
    var target = V3(0, 0.5, 0)
}

/// 3B model.
struct Model3D {
    var id: String
    var name: String
    var parts: [Part]
    var strokes: [Stroke3] = []
    var scene = SceneSettings()
    var camera = Camera3()
    var groups: [Group3] = []
    /// v56 3B katmanları (boşsa tek örtük katman).
    var layers: [Layer3] = []
    /// v56 son kullanılan çizim düzlemi (nil: ön düzlem).
    var plane: Plane3? = nil

    init(_ id: String, _ name: String, _ parts: [Part], strokes: [Stroke3] = [], scene: SceneSettings = SceneSettings(),
         camera: Camera3 = Camera3(), groups: [Group3] = [], layers: [Layer3] = [], plane: Plane3? = nil) {
        self.id = id; self.name = name; self.parts = parts; self.strokes = strokes; self.scene = scene
        self.camera = camera; self.groups = groups; self.layers = layers; self.plane = plane
    }

    var isEmpty: Bool { !parts.contains { $0.visible } && strokes.isEmpty }

    private func layerOf(_ id: String?) -> Layer3? {
        let key = id ?? layers.first?.id
        return layers.first { $0.id == key }
    }

    /// v56 görünmez ya da kilitli katman.
    /// v56 görünmez ya da kilitli katman (v59 C4: üst gruplarından biri gizli ya da kilitliyse de).
    func layerHidden(_ id: String?) -> Bool { layerChain(id).contains { !$0.visible } }
    func layerLocked(_ id: String?) -> Bool { layerChain(id).contains { $0.locked } }

    /// v59 C4 katman ve üst grupları (kendisi önce; döngüye karşı en çok 16 düzey).
    func layerChain(_ id: String?) -> [Layer3] {
        var out: [Layer3] = []
        var cur = layerOf(id)
        while let c = cur, out.count < 16, !out.contains(where: { $0.id == c.id }) {
            out.append(c)
            guard let pid = c.parent else { break }
            cur = layers.first { $0.id == pid && $0.isGroup }
        }
        return out
    }

    /// v59 C4 katmanın etkin örtücülüğü (üst grupların örtücülükleriyle çarpılmış).
    func layerOpacity(_ id: String?) -> Float { layerChain(id).reduce(Float(1)) { $0 * $1.opacity } }

    /// v56 çizimde görünenler: gizli katmanlardaki parça ve çizgiler çıkarılır.
    func visibleLayers() -> Model3D { visibleLayers(nil) }

    /// v58 görünen katmanlar: gizli katmanların öğeleri çıkar; `solo` verilirse (B6.3) yalnız o katman görünür; katman
    /// örtücülüğü (B6.2) öğelerin örtücülüğüne katılır.
    func visibleLayers(_ solo: String?) -> Model3D {
        let soloId = solo.flatMap { s in layers.contains { $0.id == s } ? s : nil }
        if soloId == nil && !layers.contains(where: { !$0.visible || $0.opacity != 1 }) { return self }
        func hidden(_ id: String?) -> Bool { layerHidden(id) || (soloId != nil && (id ?? layers.first?.id) != soloId) }
        func opacityOf(_ id: String?) -> Float { layerOpacity(id) }
        var c = self
        c.parts = parts.map { p in
            var q = p
            if hidden(p.layer) {
                q.visible = false
            } else {
                let o = opacityOf(p.layer)
                if o < 1 {
                    q.material.opacity *= o
                    q.faceMaterials = q.faceMaterials.mapValues { m in var n = m; n.opacity *= o; return n }
                }
            }
            return q
        }
        c.strokes = strokes.filter { !hidden($0.layer) }.map { s in
            let o = opacityOf(s.layer)
            if o >= 1 { return s }
            var t = s; t.opacity *= o
            return t
        }
        return c
    }

    /// v58 B6.2 öğenin katmanının karışım modu.
    func blendOf(_ layer: String?) -> Int { layerChain(layer).first { $0.blend != Layer3.BLEND_NORMAL }?.blend ?? Layer3.BLEND_NORMAL }

    func part(_ id: String) -> Part? { parts.first { $0.id == id } }

    func replacePart(_ part: Part) -> Model3D {
        var c = self
        c.parts = parts.map { $0.id == part.id ? part : $0 }
        return c
    }

    var triangleCount: Int { parts.reduce(0) { s, p in s + p.mesh.faces.reduce(0) { $0 + max($1.count - 2, 0) } } }

    var visibleTriangles: Int {
        parts.filter { $0.visible }.reduce(0) { s, p in s + p.mesh.faces.reduce(0) { $0 + max($1.count - 2, 0) } }
    }
}

/// Dünya kutusu.
struct Box3: Equatable {
    var min: V3, max: V3
    init(_ min: V3, _ max: V3) { self.min = min; self.max = max }
    var center: V3 { (min + max) * 0.5 }
    var size: V3 { max - min }
    var radius: Float { size.length * 0.5 }

    func union(_ o: Box3) -> Box3 {
        Box3(V3(Swift.min(min.x, o.min.x), Swift.min(min.y, o.min.y), Swift.min(min.z, o.min.z)),
             V3(Swift.max(max.x, o.max.x), Swift.max(max.y, o.max.y), Swift.max(max.z, o.max.z)))
    }
}

/// Kotlin `PI.toFloat()` (en yakına yuvarlanmış; Swift'in `Float.pi` değeri sıfıra doğru yuvarlanır).
let PI_F = Float(Double.pi)

/// Kotlin `kotlin.math.sin/cos(Float)`: çift duyarlıkta hesaplanıp yuvarlanır.
@inline(__always) func ktSinF(_ x: Float) -> Float { Float(sin(Double(x))) }
@inline(__always) func ktCosF(_ x: Float) -> Float { Float(cos(Double(x))) }
@inline(__always) func floorModI(_ a: Int, _ b: Int) -> Int { let r = a % b; return r != 0 && (r < 0) != (b < 0) ? r + b : r }
