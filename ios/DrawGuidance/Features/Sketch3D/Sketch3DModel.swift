import CoreGraphics
import Foundation
import SwiftUI

/// v56 3B Çizim modları (alt mod çubuğu).
enum SketchMode: String, CaseIterable { case DRAW, PLANE, SELECT, ADD, VIEW }

/// Çiz modunun araçları.
/// v59 C1.12 SMUDGE: çizgilerin rengini lekeler.
enum SketchTool { case PEN, ERASER, FILL, PAINT, SMUDGE }

/// Seç modunda sürüklemenin yaptığı.
enum SketchXform: CaseIterable { case MOVE, ROTATE, SCALE }

/// Kaydetme, çıkış ve bildirim olayları.
enum SketchEvent: Equatable {
    case saved(String)
    case exit
    case message(String)
    /// v56 aşama 13 dönen video yazıldı (paylaşım için dosya).
    case videoSaved(URL)
    /// v58 B7.7 model dosyası (dokulu GLB) hazır; paylaşılır.
    case modelExported(URL, String?)
}

/// v56 3B Çizim ekranının modeli (Android `Sketch3DViewModel`): eskiz (çizgiler, cisimler, katmanlar, son düzlem), mod
/// ve araç, görünür çizim düzlemi (hazır yönler, yüze/çizgi ucuna/kesişime yapıştırma, 15° döndürme), basınçlı çizgi,
/// silgi (çizgiyi değdiği yerden böler), seçim ve dönüştürme, temel cisimler, katmanlar ve geri al/yinele.
/// Kayıt D3 v2 olarak 3B Çizimlerim'e yazılır; çıktı resimdir.
@MainActor
final class Sketch3DModel: ObservableObject {
    static let DEFAULT_NAME = "Yeni 3B çizim"
    static let DEFAULT_LAYER = "L1"
    static let MAX_HISTORY = 60
    // Türkçe kaynak metinler; arayüzde I18n.tr ile çevrilir (Android ile aynı tsv anahtarları)
    static let LAYER_NAME = "Katman %d"
    static let GROUP_NAME = "Grup %d"
    static let MASK_NAME = "%s maskesi"
    static let MSG_LAYER_GROUP = "Grup katmanına çizilmez; içindeki bir katmanı seçin"
    static let PAINT_LAYER_NAME = "Boya %d"
    static let MSG_PROJECT_NONE = "Fotoğraf modelin görünen yerine düşmedi"
    static let MSG_SNAP_POINT = "Düzlem noktaya taşındı"
    static let MSG_SNAP_FACE = "Düzlem yüze yapıştı"
    static let MSG_SNAP_NONE = "Yüze, çizgi ucuna ya da kesişime dokunun"
    static let MSG_LAYER_LOCKED = "Katman kilitli"
    static let MSG_LAYER_HIDDEN = "Katman gizli"
    static let GPU_FALLBACK = "Ekran kartı çizimi açılamadı; yazılımla çiziliyor"
    static let MSG_FILL_NONE = "Doldurmak için kapalı bir çizginin içine dokunun ya da bir alan çizin"
    static let MSG_VIDEO_FAILED = "Video kaydedilemedi"
    static let MSG_IMPORT_FAILED = "Model açılamadı: {0}"
    static let MSG_EXPORT_FAILED = "Model dışa aktarılamadı: {0}"
    static let MSG_IMPORT_NONE = "Dosya seçilmedi"
    static let FILL_NAME = "Dolgu"
    static let SURFACE_PLANE = "surface"
    static let WIDE_SCALE: Float = 2.6
    static let MIN_LASSO_AREA: Float = 400
    static let CANVAS_SIDE = 1024
    static let GIF_FPS = 20
    static let MP4_FPS = 30

    @Published private(set) var model: Model3D?
    @Published private(set) var mode: SketchMode = .DRAW
    @Published private(set) var tool: SketchTool = .PEN
    @Published private(set) var brush: Brush3D = .PEN
    /// v58 B1 seçili fırça ön ayarı ve (kullanıcının değiştirdiği) ayarları; ön ayar başına hatırlanır.
    @Published private(set) var brushStyle = BrushStyle3.preset(BrushStyle3.PEN)
    private var styles: [String: BrushStyle3] = [:]
    /// Fırça ayarlarının saklandığı yer (testlerde ayrı).
    var styleDefaults: UserDefaults = .standard
    static let KEY_BRUSH3 = "brush3_"
    @Published private(set) var color: Int32 = Int32(bitPattern: 0xFF26_3238)
    /// Fırça kalınlığı (ekran noktası; dünyaya kameranın ölçeğiyle çevrilir).
    @Published private(set) var size: Float = 6
    @Published private(set) var opacity: Float = 1
    @Published private(set) var eraserSize: Float = 20
    @Published private(set) var plane: Plane3 = PlaneSnap.preset(.FRONT, through: V3(0, 0.5, 0))
    @Published private(set) var selection: Set<String> = []
    @Published private(set) var xform: SketchXform = .MOVE
    @Published private(set) var axis = 1
    @Published private(set) var activeLayer = Sketch3DModel.DEFAULT_LAYER
    /// v58 B4.3 simetri (kapalı, X/Y/Z aynası, dörtlü, dairesel).
    @Published private(set) var symmetry = Symmetry3()
    /// v58 B4.4 yaslama (katman başına: kapalı, ızgara, izometrik); etkin katmanınkini gösterir.
    @Published private(set) var assist = Assist3.off
    private var assistByLayer: [String: Int] = [:]
    /// v58 B6.4 yüzeye çiz: açıkken her fırça cisimlerin (eğri) yüzeyine çizer; GENİŞ fırça her zaman yüzeye boyar.
    @Published private(set) var surfaceDraw = false
    /// v58 B6.3 yalnız bu katmanı göster (geçici; kaydedilmez).
    @Published private(set) var solo: String?
    /// v58 B7.3 boyamada dokunma parçanın tamamını doldurur.
    @Published private(set) var paintFill = false
    /// v59 C1.12 modele boyamada leke.
    @Published private(set) var paintSmudge = false
    /// v59 C1.11 kişisel fırçalar ve seçili olan (nil: ön ayar).
    struct PersonalBrush: Equatable { let id: String; var name: String; var style: BrushStyle3 }
    @Published private(set) var personal: [PersonalBrush] = []
    @Published private(set) var personalId: String?
    static let KEY_PERSONAL = "sketch3d_personal_brushes"
    /// v58 B7.4 yalnız seçili parçaya boya (öndeki parçalar yok sayılır).
    @Published private(set) var paintSelected = false
    /// v58 B7.8 yeni boya dokusunun kenarı (cihaza göre en çok `paintMaxTexture`).
    @Published private(set) var paintSize = UvPaint.DEFAULT_SIZE
    private var paintSerial = 0

    /// v58 B7.8 model boyamada en büyük doku kenarı.
    static var paintMaxTexture: Int { Budget3D.lowRam ? 1024 : (Budget3D.tier == .HIGH ? 4096 : 2048) }
    /// Parmakla çiz (kalemsiz cihazlar); kalem görülünce kapanır.
    @Published private(set) var fingerDraw = true
    @Published private(set) var dirty = false
    @Published private(set) var canUndo = false
    @Published private(set) var canRedo = false
    /// Metal çizici açık mı (açılamazsa yazılım çiziciye düşülür).
    @Published private(set) var gpu = true
    @Published var event: SketchEvent?
    @Published private(set) var renderTick = 0
    /// v56 aşama 12 görünüm stili ([RenderStyle]); kayda girmez.
    @Published private(set) var style = RenderStyle.SOFT
    /// v56 aşama 13 video ilerlemesi (0…1; nil: çalışmıyor).
    @Published private(set) var videoProgress: Float?
    /// v59 son teslim: son kaydedilen videonun yeri (Kaydedilenler'de de görünür).
    @Published private(set) var videoSavedAt: String?
    /// v59 son teslim: dönen video Kaydedilenler'e yazılır (nil: yalnız paylaşım; testler).
    var images: ImagesRepository?
    private var videoCancel = VideoCancelFlag()

    let repository: Model3DRepository?
    let textures: TextureRepository
    /// v59 son teslim: ana sayfadaki "Bırakıp kapattıkların" (anahtar "sk3:<kimlik>"; nil: kaydedilmez).
    let recent: RecentCanvasStore?
    static let RECENT_PREFIX = "sk3:"
    static func recentKey(_ id: String) -> String { RECENT_PREFIX + id }
    private let modelId: String?
    private var fingerDrawTouched = false
    private var undoStack: [Model3D] = []
    private var redoStack: [Model3D] = []
    private var liveBase: Model3D?
    private var erasing = false
    private var viewW = 0, viewH = 0

    init(repository: Model3DRepository?, textures: TextureRepository = .shared, modelId: String?, initialName: String? = nil,
         preloaded: Model3D? = nil, recent: RecentCanvasStore? = nil, images: ImagesRepository? = nil) {
        self.repository = repository
        self.textures = textures
        self.modelId = modelId
        self.recent = recent
        self.images = images
        loadPersonal()
        if let preloaded { install(preloaded, isNew: false); return }
        Task { [weak self] in
            guard let self else { return }
            var loaded: Model3D? = nil
            if let id = modelId, let repo = repository { loaded = await repo.load(id) }
            let base = loaded ?? Model3D(modelId ?? UUID().uuidString.lowercased(), initialName ?? I18n.tr(Self.DEFAULT_NAME), [],
                                         camera: Camera3(yaw: 20, pitch: 16, persp: 0.35, zoom: 1, target: V3(0, 0.5, 0)))
            self.install(loaded == nil ? self.applySetup(base, Sketch3Setup.take()) : base, isNew: loaded == nil)
        }
    }

    /// v56 K9: "3B çizim oluştur" penceresinin ayarları (arka plan, düzlem, biçim); ayar yoksa kâğıt rengi.
    private func applySetup(_ base: Model3D, _ setup: Sketch3Setup?) -> Model3D {
        var m = base
        guard let setup else { m.scene.background = Sketch3Setup.PAPER; return m }
        style = setup.style
        m.scene.background = setup.background
        m.plane = PlaneSnap.preset(setup.plane, through: V3(0, 0.5, 0))
        return m
    }

    /// v59 C7 örnek çizimi ("Büyü köşesi") yeni, kaydedilmemiş bir çizim olarak açar: kendi kimliği olur (kaydedince
    /// kullanıcının çizimi olarak 3B Çizimlerim'e girer), adı ve katman adları uygulama dilinde. Geri alma geçmişi, seçim
    /// ve tek katman sıfırlanır. [saveFirst] ise önce şimdiki çizim kaydedilir.
    func openExample(saveFirst: Bool = false) {
        if saveFirst, let current = model {
            Task {
                await repository?.save(current)
                event = .saved(current.name)
                openExample()
            }
            return
        }
        guard var m = Sketch3Example.localizedModel() else { return }
        m.id = UUID().uuidString.lowercased()
        undoStack.removeAll(); redoStack.removeAll(); refreshFlags()
        liveBase = nil
        selection = []
        solo = nil
        style = RenderStyle.SOFT
        install(m, isNew: true)
    }

    private func install(_ base: Model3D, isNew: Bool) {
        let m = Self.withLayers(base)
        let tex = textures
        let ids = TextureRepository.ids(m)
        if !ids.isEmpty { Task.detached(priority: .utility) { tex.preload(ids) } }
        model = m
        recent?.opened(Self.recentKey(m.id))
        if let p = m.plane { plane = p }
        // İlk kilitsiz katman etkin
        setActiveLayer((m.layers.first { !$0.locked } ?? m.layers.first)?.id ?? Self.DEFAULT_LAYER)
        if isNew { dirty = true }
    }

    /// Katmanı olmayan (eski) çizime ilk katman eklenir.
    static func withLayers(_ m: Model3D) -> Model3D {
        if !m.layers.isEmpty { return m }
        var c = m
        c.layers = [Layer3(DEFAULT_LAYER, String(format: I18n.tr(LAYER_NAME), 1))]
        return c
    }

    func message(_ text: String) { event = .message(I18n.tr(text)) }

    // MARK: dokular

    func texture(_ id: String) -> Texture? {
        if let t = textures.cached(id) { return t }
        let tex = textures
        Task.detached(priority: .utility) { [weak self] in
            if tex.texture(id) != nil { await MainActor.run { self?.renderTick += 1 } }
        }
        return nil
    }

    // MARK: geçmiş

    private func commit(_ next: Model3D) {
        guard let current = model else { return }
        if liveBase == nil && next != current { pushUndo(current) }
        model = next
        dirty = true
    }

    private func pushUndo(_ m: Model3D) {
        undoStack.append(m)
        while undoStack.count > Budget3D.historyLimit(Self.MAX_HISTORY) { undoStack.removeFirst() }
        redoStack.removeAll()
        refreshFlags()
    }

    func beginLive() { if liveBase == nil { liveBase = model } }

    func endLive() {
        guard let base = liveBase else { return }
        liveBase = nil
        guard let now = model else { return }
        if now.with(camera: base.camera) != base { pushUndo(base) }
    }

    func undo() {
        guard let current = model, let prev = undoStack.popLast() else { return }
        redoStack.append(current)
        model = prev.with(camera: current.camera)
        dirty = true
        cleanSelection(); refreshFlags()
    }

    func redo() {
        guard let current = model, let next = redoStack.popLast() else { return }
        undoStack.append(current)
        model = next.with(camera: current.camera)
        dirty = true
        cleanSelection(); refreshFlags()
    }

    private func refreshFlags() { canUndo = !undoStack.isEmpty; canRedo = !redoStack.isEmpty }

    private func cleanSelection() {
        guard let m = model else { return }
        let ids = Set(m.strokes.map(\.id)).union(m.parts.map(\.id))
        selection = selection.filter { ids.contains($0) }
    }

    // MARK: mod ve araç

    func setMode(_ m: SketchMode) {
        if mode == .SELECT && m != .SELECT { selection = [] }
        mode = m
    }
    func setTool(_ t: SketchTool) { tool = t; mode = .DRAW }

    /// v58 B5 son çizginin kalem eğimi ve yönü (0..1; kalemsiz ya da kalem bildirmiyorsa nil). B1 dinamikleri kullanır.
    private(set) var lastPen: (tilts: [Float]?, azimuths: [Float]?) = (nil, nil)
    private var toolBeforeEraser: SketchTool = .PEN

    /// v58 B5.7 Pencil çift dokunma: silgi ile önceki araç arasında geçiş.
    func pencilTap(_ action: PencilTap) {
        guard action.toggles else { return }
        if tool == .ERASER { setTool(toolBeforeEraser) } else { toolBeforeEraser = tool; setTool(.ERASER) }
    }
    func setStyle(_ st: Int) { style = st.coerceIn(RenderStyle.SOFT, RenderStyle.LINES) }
    func setBrush(_ b: Brush3D) { setPreset(BrushStyle3.forBrush(b).preset) }

    func styleOf(_ preset: String) -> BrushStyle3 {
        if let s = styles[preset] { return s }
        let s = BrushStyle3.decode(styleDefaults.string(forKey: Self.KEY_BRUSH3 + preset)).flatMap { $0.preset == preset ? $0 : nil }
            ?? BrushStyle3.preset(preset)
        styles[preset] = s
        return s
    }

    /// v58 B1.13 ön ayar seçimi (temel fırça da değişir).
    func setPreset(_ preset: String) {
        personalId = nil
        let s = styleOf(preset)
        brushStyle = s
        brush = s.base
        tool = .PEN; mode = .DRAW
    }

    /// v58 B1.14 fırça ayarı değişikliği (ön ayar başına saklanır).
    func updateBrushStyle(_ change: (inout BrushStyle3) -> Void) {
        var s = brushStyle
        change(&s)
        s.preset = brushStyle.preset; s.base = brushStyle.base
        brushStyle = s
        // v59 C1.11 kişisel fırça seçiliyse onun ayarı değişir
        if let pid = personalId {
            savePersonal(personal.map { $0.id == pid ? PersonalBrush(id: $0.id, name: $0.name, style: s) : $0 })
            return
        }
        styles[s.preset] = s
        styleDefaults.set(s.encode(), forKey: Self.KEY_BRUSH3 + s.preset)
    }

    /// "Sıfırla": ön ayarın kendi değerleri.
    func resetBrushStyle() {
        let d = BrushStyle3.preset(brushStyle.preset)
        styles[d.preset] = d
        brushStyle = d
        styleDefaults.removeObject(forKey: Self.KEY_BRUSH3 + d.preset)
    }
    func setColor(_ c: Int32) { color = c }
    func setSize(_ px: Float) { size = px.coerceIn(1, 80) }
    func setOpacity(_ v: Float) { opacity = v.coerceIn(0.05, 1) }
    func setEraserSize(_ v: Float) { eraserSize = v.coerceIn(6, 60) }
    func setXform(_ x: SketchXform) { xform = x }
    func setAxis(_ a: Int) { axis = a.coerceIn(0, 2) }
    func setFingerDraw(_ v: Bool) { fingerDraw = v; fingerDrawTouched = true }

    /// Kalem görüldü: kullanıcı elle seçmediyse parmak çizimi kapanır.
    func stylusSeen() { if !fingerDrawTouched && fingerDraw { fingerDraw = false } }

    func gpuFailed() { if gpu { gpu = false; message(Self.GPU_FALLBACK) } }

    // MARK: görünüm

    func setViewport(_ w: Int, _ h: Int) { viewW = w; viewH = h }

    func currentView() -> View3? {
        guard let m = model, viewW > 0, viewH > 0 else { return nil }
        return View3.editor(m.camera, viewW, viewH)
    }

    var camera: Camera3 { model?.camera ?? Camera3() }

    private func setCamera(_ c: Camera3) {
        guard var m = model else { return }
        m.camera = c
        model = m
        dirty = true
    }

    func orbit(_ dYaw: Float, _ dPitch: Float) {
        var c = camera
        c.yaw = ((c.yaw + dYaw).truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
        c.pitch = (c.pitch + dPitch).coerceIn(-89, 89)
        setCamera(c)
    }

    func zoom(_ factor: Float) { var c = camera; c.zoom = (c.zoom * factor).coerceIn(0.1, 30); setCamera(c) }

    func pan(_ dx: Float, _ dy: Float) {
        guard let view = currentView() else { return }
        var c = camera
        c.target = c.target + view.screenDelta(-dx, -dy)
        setCamera(c)
    }

    func setPerspective(_ p: Float) { var c = camera; c.persp = p.coerceIn(0, 1); setCamera(c) }

    /// Hazır açılar: 0 izometrik, 1 ön, 2 yan, 3 üst.
    func presetView(_ kind: Int) {
        guard let m = model else { return }
        let center = bounds(m)?.center ?? plane.origin
        var c = camera
        switch kind {
        case 1: c.yaw = 0; c.pitch = 0
        case 2: c.yaw = 90; c.pitch = 0
        case 3: c.yaw = 0; c.pitch = 89
        default: c.yaw = 35; c.pitch = 24
        }
        c.target = center
        setCamera(c)
    }

    func fitView() {
        guard let m = model, let b = bounds(m) else { return }
        let r = max(b.radius, 0.2)
        var c = camera
        c.target = b.center
        c.zoom = (View3.REFERENCE_EXTENT / (r * 1.15)).coerceIn(0.1, 30)
        setCamera(c)
    }

    private func bounds(_ m: Model3D) -> Box3? {
        var noStrokes = m
        noStrokes.strokes = []
        var box = ModelEdit.modelBounds(noStrokes)
        for s in m.strokes {
            for i in 0..<s.count {
                let p = V3(s.points[3 * i], s.points[3 * i + 1], s.points[3 * i + 2])
                let b = Box3(p, p)
                box = box?.union(b) ?? b
            }
        }
        return box
    }

    /// Bir ekran noktasının düzlemin merkezindeki dünya boyu.
    func pixelToWorld() -> Float {
        guard let view = currentView() else { return 0.01 }
        let s = view.project(plane.origin)
        let k: Float = s[3] > 0 ? s[3] : 1
        return 1 / (view.scale * k)
    }

    func setScene(_ scene: SceneSettings) { guard var m = model else { return }; m.scene = scene; commit(m) }

    // MARK: v58 B6.1 ışık stüdyosu

    /// Hazır ortam (gün ışığı, gün batımı, gece, stüdyo, bulutlu, iç mekân).
    func applyLightPreset(_ id: String) { guard let s = model?.scene else { return }; setScene(Lighting3.apply(s, id)) }

    /// `index` 0 ana ışık (gölgeyi düşüren), 1..3 ek ışıklar.
    func light(_ index: Int) -> Light? {
        guard let s = model?.scene else { return nil }
        if index == 0 { return s.light }
        return index - 1 < s.lights.count ? s.lights[index - 1] : nil
    }

    func updateLight(_ index: Int, _ op: (inout Light) -> Void) {
        guard var s = model?.scene else { return }
        if index == 0 { op(&s.light) } else if index >= 1, index - 1 < s.lights.count { op(&s.lights[index - 1]) } else { return }
        setScene(s)
    }

    /// Ek ışık ekler (en çok 3); dönen sıra yeni ışığınki, eklenemezse -1.
    @discardableResult
    func addLight() -> Int {
        guard var s = model?.scene, s.lights.count < Lighting3.MAX_EXTRA else { return -1 }
        // Yeni ışık ana ışığın karşısından, yarı şiddette dolgu ışığı
        s.lights.append(Light(yaw: (s.light.yaw + 180).truncatingRemainder(dividingBy: 360), pitch: 30, intensity: 0.5, ambient: 0))
        setScene(s)
        return s.lights.count
    }

    func removeLight(_ index: Int) {
        guard var s = model?.scene, index >= 1, index <= s.lights.count else { return }
        s.lights.remove(at: index - 1)
        setScene(s)
    }

    func setExposure(_ v: Float) { guard var s = model?.scene else { return }; s.exposure = min(max(v, 0.3), 2); setScene(s) }

    // MARK: v58 B6.2 katman örtücülüğü ve karışımı, B6.3 tek katman

    func setLayerOpacity(_ id: String, _ opacity: Float) { updateLayer(id) { var l = $0; l.opacity = min(max(opacity, 0), 1); return l } }

    func setLayerBlend(_ id: String, _ blend: Int) { updateLayer(id) { var l = $0; l.blend = min(max(blend, 0), Layer3.BLEND_COUNT - 1); return l } }

    // MARK: v59 C4 grup ve maskeler

    /// Katmanı yeni bir grubun içine alır; grup kimliği.
    @discardableResult
    func groupLayer(_ id: String? = nil) -> String? {
        let lid = id ?? activeLayer
        guard var m = model, let i = m.layers.firstIndex(where: { $0.id == lid && !$0.isGroup }) else { return nil }
        let gid = "g" + String(UUID().uuidString.lowercased().prefix(7))
        let g = Layer3(gid, String(format: I18n.tr(Self.GROUP_NAME), m.layers.filter { $0.isGroup }.count + 1), parent: m.layers[i].parent, isGroup: true)
        m.layers[i].parent = gid
        m.layers.insert(g, at: i + 1)
        commit(m)
        return gid
    }

    func setLayerParent(_ id: String, _ group: String?) {
        guard let m = model else { return }
        if let g = group, !m.layers.contains(where: { $0.id == g && $0.isGroup }) { return }
        if group == id { return }
        updateLayer(id) { var l = $0; l.parent = group; return l }
    }

    func toggleClip(_ id: String) { updateLayer(id) { var l = $0; if !l.isGroup && !l.isMask { l.clip.toggle() }; return l } }

    /// Katmana maske katmanı ekler (maskenin çizdiği yer katmanı gizler); maske etkin katman olur.
    @discardableResult
    func addMask(_ id: String? = nil) -> String? {
        let lid = id ?? activeLayer
        guard var m = model, let i = m.layers.firstIndex(where: { $0.id == lid }), !m.layers[i].isMask, m.layers[i].mask == nil else { return nil }
        let mid = "m" + String(UUID().uuidString.lowercased().prefix(7))
        let mask = Layer3(mid, I18n.tr(Self.MASK_NAME).replacingOccurrences(of: "%s", with: m.layers[i].name), parent: m.layers[i].parent, isMask: true)
        m.layers[i].mask = mid
        m.layers.insert(mask, at: i + 1)
        commit(m)
        setActiveLayer(mid)
        return mid
    }

    func removeMask(_ id: String) {
        guard var m = model, let i = m.layers.firstIndex(where: { $0.id == id }), let mid = m.layers[i].mask else { return }
        m.layers[i].mask = nil
        commit(m)
        deleteLayer(mid)
    }

    /// v59 C4 model ızgaralı zeminde durur; zemin açılır.
    func setFloorGrid(_ on: Bool) { guard var s = model?.scene else { return }; s.floorGrid = on; if on { s.ground = true }; setScene(s) }

    /// Yalnız bu katman görünür (yeniden çağrılınca kapanır); seçilen katman etkin olur.
    func toggleSolo(_ id: String) {
        solo = solo == id ? nil : id
        if solo != nil { setActiveLayer(id) }
    }

    // MARK: düzlem

    /// Görünen düzlemin yarı kenarı (çizimin boyuna göre).
    func planeHalf() -> Float { max(1.2, (model.flatMap { bounds($0)?.radius } ?? 0) * 1.3) }

    func setPlanePreset(_ kind: PlaneSnap.Preset) {
        plane = PlaneSnap.preset(kind, through: plane.origin, view: currentView())
        persistPlane()
    }

    /// Düzlemi dokunulan yere yapıştırır: çizgi ucu / kesişim (yön korunur) ya da yüz.
    @discardableResult
    func snapPlaneAt(_ x: Float, _ y: Float, _ radiusPx: Float) -> Bool {
        guard let m = model, let view = currentView() else { return false }
        let visible = m.visibleLayers(solo)
        if let p = PlaneSnap.snapPoint(visible, view, x, y, radiusPx) {
            var pl = plane
            pl.origin = p; pl.id = "point"
            plane = pl
            persistPlane(); message(Self.MSG_SNAP_POINT); return true
        }
        if let hit = Pick3.pick(visible, view, x, y) {
            plane = PlaneSnap.onFace(visible, hit)
            persistPlane(); message(Self.MSG_SNAP_FACE); return true
        }
        message(Self.MSG_SNAP_NONE)
        return false
    }

    /// Düzlemi normali boyunca kaydırır (ekrandaki sürükleme noktası).
    func dragPlane(_ dyPx: Float) { plane = PlaneSnap.offset(plane, -dyPx * pixelToWorld()) }

    func endPlaneDrag() { persistPlane() }

    func rotatePlane(_ axis: Int, _ deg: Float) { plane = PlaneSnap.rotate(plane, axis, deg); persistPlane() }

    func planeToCamera() {
        guard let view = currentView() else { return }
        plane = PlaneSnap.faceCamera(plane, view)
        persistPlane()
    }

    func planeTilted() -> Bool { currentView().map { PlaneSnap.tooTilted(plane, $0) } ?? false }

    /// Düzlem kayda girer (geri alma geçmişine girmez).
    private func persistPlane() {
        guard var m = model else { return }
        m.plane = plane
        model = m
        dirty = true
    }

    // MARK: çizim

    private func layerWritable() -> Bool {
        guard let m = model else { return false }
        if m.layerLocked(activeLayer) { message(Self.MSG_LAYER_LOCKED); return false }
        if m.layers.contains(where: { $0.id == activeLayer && $0.isGroup }) { message(Self.MSG_LAYER_GROUP); return false }
        if m.layerHidden(activeLayer) { message(Self.MSG_LAYER_HIDDEN); return false }
        return true
    }

    /// Ekranda çizilen izi ([xy] çiftler) düzleme izdüşürüp çizgi ekler. [pressures] kalem basıncı (parmakta nil);
    /// [straight] basılı tutulunca düz çizgi.
    @discardableResult
    func finishStroke(_ xy: [Float], _ pressures: [Float]?, straight: Bool, tilts: [Float]? = nil, azimuths: [Float]? = nil) -> String? {
        lastPen = (tilts, azimuths)
        guard let m = model, let view = currentView(), xy.count >= 4, layerWritable() else { return nil }
        let style = brushStyle
        if (brush == .WIDE || surfaceDraw) && !straight, let id = paintSurface(m, view, xy, pressures, style) { return id }
        // v58 B1.3 sabitleme: ekranda, düzleme izdüşümden önce (kuyruk kalemin son noktasına yetişir)
        let stab = straight ? xy : style.stabilizer.run(xy)
        let src = straight ? [xy[0], xy[1], xy[xy.count - 2], xy[xy.count - 1]] : Self.smooth(stab)
        let n = src.count / 2
        var world: [Float] = []
        world.reserveCapacity(n * 3)
        for i in 0..<n {
            guard let p = PlaneSnap.project(plane, view, src[2 * i], src[2 * i + 1]) else { continue }
            world += [p.x, p.y, p.z]
        }
        if world.count < 6 { return nil }
        // v58 B4.4 yaslama: çizgi en yakın ızgara/izometrik eksene düz iner (düzlemde kalır)
        let assistMode = assistFor(activeLayer)
        if assistMode != Assist3.off { world = Assist3.snapWorld(world, plane, assistMode) }
        let count = world.count / 3
        let b = brush
        let n0 = xy.count / 2
        func sampled(_ a: [Float]?) -> [Float]? {
            guard let a, !straight, a.count == n0 else { return nil }
            return Self.resample(a, count)
        }
        let id = UUID().uuidString.lowercased()
        let seed = Rng3.seedOf(id)
        // v58 B1 dinamikler: uç incelmesi, basınç, eğim, hız, yassı uç, solma, renk titreşimi
        let arc = Dynamics3.arcLengths(world)
        let w = size * style.sizeScale * pixelToWorld()
        // v59 C1.4 eğimle ikinci renk, C1.5 sulandırma, yük (kalınlığa göre) ve ıslaklık titreşimi de burada
        let dyn = Dynamics3.apply(style, arc, arc.last ?? 0, pressures: sampled(pressures), tilts: sampled(tilts), speeds: sampled(Self.speeds(xy)),
                                  dirs: sampled(Self.dirs(xy)), orients: sampled(azimuths), color: color, seed: seed, baseWidth: w)
        let widths: [Float]? = dyn.widths.contains { abs($0 - 1) > 1e-3 } ? dyn.widths : nil
        let op = min(opacity, style.maxOpacity)
        let placed = style.jitterLateral > 0 && !straight ? scatter(world, dyn.widths, w * style.jitterLateral, seed) : world
        let stroke = Stroke3(id, placed, color, w, time: Int64(Date().timeIntervalSince1970 * 1000), widths: widths, opacity: op,
                             brush: b.rawValue, plane: plane.id, layer: activeLayer, style: style.encode(), opacities: dyn.opacities,
                             colors: dyn.colors, facing: style.facing, seed: seed)
        var next = m
        next.strokes += withSymmetry(stroke)
        commit(next)
        return id
    }

    /// v58 B4.3 çizginin simetri kopyaları (asıl dahil; aynı grup kimliğiyle; tek geri alma adımı).
    private func withSymmetry(_ stroke: Stroke3, group: String? = nil) -> [Stroke3] {
        guard symmetry.active else { return [stroke] }
        let g = group ?? UUID().uuidString.lowercased()
        return symmetry.copies(stroke.points).enumerated().map { i, c in
            var out = i == 0 ? stroke : stroke.copy(points: c, id: UUID().uuidString.lowercased())
            out.sym = g
            return out
        }
    }

    func assistFor(_ layer: String?) -> Int { assistByLayer[layer ?? Self.DEFAULT_LAYER] ?? Assist3.off }

    /// v58 B4.4 etkin katmanın yaslaması.
    func setAssist(_ mode: Int) {
        assistByLayer[activeLayer] = mode
        assist = mode
    }

    /// v58 B4.3 simetri; merkez ilk açılışta sahnenin merkezi, sonra v59 C3 ile taşınabilir.
    func setSymmetry(_ kind: Int, count: Int? = nil, mirrored: Bool? = nil) {
        let center = symmetry.active || centerMoved ? symmetry.center : camera.target
        symmetry = Symmetry3(kind, center: center, count: min(max(count ?? symmetry.count, 2), 24), mirrored: mirrored ?? symmetry.mirrored, axis: symmetry.axis)
    }

    private var centerMoved = false
    /// v59 C3 simetri merkezini yerleştirme: açıkken tuvale dokunmak merkezi oraya taşır.
    @Published private(set) var pickingCenter = false
    /// v59 C3 ızgara görünüşü, ekranda gösterme ve ufuk çizgisi.
    @Published private(set) var guideStyle = GuideLines3.Style()
    @Published private(set) var guideVisible = true
    @Published private(set) var horizon = false

    /// v59 C3 dairesel simetrinin ekseni (0 X, 1 Y, 2 Z).
    func setSymmetryAxis(_ axis: Int) { var s = symmetry; s.axis = min(max(axis, 0), 2); symmetry = s }
    func setPickingCenter(_ on: Bool) { pickingCenter = on }

    @discardableResult
    func setSymmetryCenterAt(_ x: Float, _ y: Float) -> Bool {
        guard let view = currentView(), let p = PlaneSnap.project(plane, view, x, y) else { return false }
        setSymmetryCenter(p)
        pickingCenter = false
        return true
    }

    func setSymmetryCenter(_ c: V3) { centerMoved = true; var s = symmetry; s.center = c; symmetry = s }
    func resetSymmetryCenter() { centerMoved = false; var s = symmetry; s.center = camera.target; symmetry = s }

    func setGuideVisible(_ on: Bool) { guideVisible = on }
    func setGuideStyle(_ st: GuideLines3.Style) {
        var g = st
        g.spacing = min(max(g.spacing, 0.05), 2); g.opacity = min(max(g.opacity, 0.05), 1); g.width = min(max(g.width, 0.5), 6)
        guideStyle = g
    }
    func setHorizon(_ on: Bool) { horizon = on }

    /// Ekranda çizilecek kılavuz çizgileri (ekran x0 y0 x1 y1 dörtlüleri).
    func guideScreenLines() -> [Float] {
        guard guideVisible, assist != Assist3.off, let view = currentView() else { return [] }
        let w = GuideLines3.lines(plane, assist, guideStyle.spacing, planeHalf())
        var out: [Float] = []
        out.reserveCapacity(w.count / 6 * 4)
        for i in 0..<(w.count / 6) {
            let a = view.project(V3(w[6 * i], w[6 * i + 1], w[6 * i + 2])), b = view.project(V3(w[6 * i + 3], w[6 * i + 4], w[6 * i + 5]))
            if a[3] <= 0 || b[3] <= 0 { continue }
            out += [a[0], a[1], b[0], b[1]]
        }
        return out
    }

    func horizonLine() -> [Float]? { horizon ? currentView().flatMap { GuideLines3.horizon($0) } : nil }

    func symmetryCenterOnScreen() -> CGPoint? {
        guard symmetry.active, let view = currentView() else { return nil }
        let s = view.project(symmetry.center)
        return s[3] > 0 ? CGPoint(x: CGFloat(s[0]), y: CGFloat(s[1])) : nil
    }

    func setSurfaceDraw(_ on: Bool) { surfaceDraw = on }

    // MARK: v58 B7 model boyama, içe ve dışa aktarma

    func setPaintFill(_ on: Bool) { paintFill = on; if on { paintSmudge = false } }
    func setPaintSmudge(_ on: Bool) { paintSmudge = on; if on { paintFill = false } }

    // MARK: v59 C1.11 kişisel fırçalar (Android `Model3DPrefs.personalBrushes` ile aynı biçim)

    func loadPersonal() {
        let text = styleDefaults.string(forKey: Self.KEY_PERSONAL) ?? ""
        personal = text.split(separator: "\n").compactMap { line in
            let f = line.split(separator: "\t", omittingEmptySubsequences: false).map(String.init)
            guard f.count == 3, let st = BrushStyle3.decode(f[2]) else { return nil }
            return PersonalBrush(id: f[0], name: f[1], style: st)
        }
    }

    private func savePersonal(_ list: [PersonalBrush]) {
        personal = list
        let text = list.map { b in
            let name = b.name.replacingOccurrences(of: "\t", with: " ").replacingOccurrences(of: "\n", with: " ")
            return "\(b.id)\t\(name)\t\(b.style.encode())"
        }.joined(separator: "\n")
        styleDefaults.set(text, forKey: Self.KEY_PERSONAL)
    }

    @discardableResult
    func savePersonalBrush(_ name: String) -> String {
        let id = "u" + UUID().uuidString.prefix(8).lowercased()
        let trimmed = name.trimmingCharacters(in: .whitespaces)
        savePersonal(personal + [PersonalBrush(id: id, name: trimmed.isEmpty ? id : trimmed, style: brushStyle)])
        personalId = id
        return id
    }

    func setPersonal(_ id: String) {
        guard let b = personal.first(where: { $0.id == id }) else { return }
        brushStyle = b.style
        brush = b.style.base
        personalId = id
        tool = .PEN; mode = .DRAW
    }

    func deletePersonal(_ id: String) {
        savePersonal(personal.filter { $0.id != id })
        if personalId == id { personalId = nil; setPreset(brushStyle.preset) }
    }
    func setPaintSelected(_ on: Bool) { paintSelected = on }
    func setPaintSize(_ size: Int) { paintSize = min(max(size, 256), Self.paintMaxTexture) }

    // MARK: v59 C5 boya katmanları

    struct PaintLayerUi: Equatable { let id: String; let name: String; let visible: Bool; let opacity: Float }

    @Published private(set) var pendingPaintLayers: [PaintLayer3] = []
    @Published private(set) var paintLayer: String?
    @Published private(set) var paintChannel = PaintLayers3.CHANNEL_COLOR
    @Published private(set) var paintValue: Float = 0.5
    /// v59 C5 "2B dokuyu göster".
    @Published private(set) var uvView = false

    /// Modeldeki ve yeni açılmış boya katmanları, alttan üste.
    var paintLayers: [PaintLayerUi] {
        var seen: [PaintLayerUi] = []
        for p in model?.parts ?? [] { for l in p.paintLayers where !seen.contains(where: { $0.id == l.id }) { seen.append(PaintLayerUi(id: l.id, name: l.name, visible: l.visible, opacity: l.opacity)) } }
        for l in pendingPaintLayers where !seen.contains(where: { $0.id == l.id }) { seen.append(PaintLayerUi(id: l.id, name: l.name, visible: l.visible, opacity: l.opacity)) }
        return seen
    }

    func setPaintChannel(_ c: Int) { paintChannel = min(max(c, 0), 2) }
    func setPaintValue(_ v: Float) { paintValue = min(max(v, 0), 1) }
    func setPaintLayer(_ id: String?) { paintLayer = id }
    func setUvView(_ on: Bool) { uvView = on }

    @discardableResult
    func addPaintLayer() -> String {
        let id = "pl" + String(UUID().uuidString.lowercased().prefix(6))
        pendingPaintLayers.append(PaintLayer3(id: id, name: String(format: I18n.tr(Self.PAINT_LAYER_NAME), paintLayers.count + 1)))
        paintLayer = id
        return id
    }

    private func updatePaintLayer(_ id: String, _ op: (PaintLayer3) -> PaintLayer3) {
        pendingPaintLayers = pendingPaintLayers.map { $0.id == id ? op($0) : $0 }
        guard var m = model, m.parts.contains(where: { p in p.paintLayers.contains { $0.id == id } }) else { return }
        m.parts = m.parts.map { p in var q = p; q.paintLayers = p.paintLayers.map { $0.id == id ? op($0) : $0 }; return q }
        commit(m)
    }

    func setPaintLayerVisible(_ id: String, _ on: Bool) { updatePaintLayer(id) { var l = $0; l.visible = on; return l } }
    func setPaintLayerOpacity(_ id: String, _ o: Float) { updatePaintLayer(id) { var l = $0; l.opacity = min(max(o, 0), 1); return l } }

    func deletePaintLayer(_ id: String) {
        pendingPaintLayers.removeAll { $0.id == id }
        if paintLayer == id { paintLayer = nil }
        guard var m = model, m.parts.contains(where: { p in p.paintLayers.contains { $0.id == id } }) else { return }
        m.parts = m.parts.map { p in var q = p; q.paintLayers.removeAll { $0.id == id }; return q }
        commit(m)
    }

    /// Katmanı modelin dokusuna indirir (katman silinir).
    func mergePaintLayer(_ id: String) {
        guard var m = model else { return }
        let tex: (String) -> Texture? = { [weak self] in PaintLayers3.cached($0) ?? self?.texture($0) }
        // v59: döngü (map kapanışında iç işlev ana aktörün dışında sayılıyordu: paintSerial derlenmiyordu)
        let modelId = m.id
        for (i, p) in m.parts.enumerated() {
            guard let l = p.paintLayers.first(where: { $0.id == id }) else { continue }
            var single = p; single.paintLayers = [l]
            let flat = PaintLayers3.flatten(single, tex)
            var q = p
            q.material = flat.material
            q.material.texture = keepMerged(flat.material.texture, modelId, p.id, "c")
            q.material.roughnessMap = keepMerged(flat.material.roughnessMap, modelId, p.id, "r")
            q.material.metallicMap = keepMerged(flat.material.metallicMap, modelId, p.id, "m")
            q.paintLayers.removeAll { $0.id == id }
            m.parts[i] = q
        }
        if paintLayer == id { paintLayer = nil }
        commit(m)
    }

    /// Birleştirilmiş dokuyu kalıcı kimlikle saklar (birleşik değilse kimlik aynen; önbellekte yoksa nil).
    private func keepMerged(_ cid: String?, _ modelId: String, _ partId: String, _ name: String) -> String? {
        guard let cid, cid.hasPrefix(PaintLayers3.COMP) else { return cid }
        guard let t = PaintLayers3.cached(cid) else { return nil }
        let nid = "\(UvPaint.PREFIX)\(modelId).\(partId).\(name).\(Int(Date().timeIntervalSince1970 * 1000))-\(paintSerial)"
        paintSerial += 1
        textures.saveImported(nid, t)
        return nid
    }

    private func paintHardness() -> Float {
        switch brushStyle.preset {
        case BrushStyle3.WATERCOLOR, BrushStyle3.SPRAY: return 0.2
        case BrushStyle3.MARKER, BrushStyle3.INK: return 0.85
        default: return 0.6
        }
    }

    private func paintColor() -> UInt32 { paintChannel == PaintLayers3.CHANNEL_COLOR ? UInt32(bitPattern: color) | 0xFF00_0000 : PaintLayers3.gray(paintValue) }

    /// Boyamanın hedef dokusu: etkin katmanın kanalı ya da modelin dokusu / malzemenin pürüzlülük veya metalik dokusu.
    private func paintTarget(_ part: Part, _ size: Int) -> (Int, Int, [UInt32]) {
        let ch = paintChannel
        let baseTex = part.material.texture.flatMap { textures.cached($0) }
        let w = baseTex?.w ?? size, h = baseTex?.h ?? size
        if let lid = paintLayer {
            let layer = part.paintLayers.first { $0.id == lid }
            let id = ch == PaintLayers3.CHANNEL_ROUGH ? layer?.rough : (ch == PaintLayers3.CHANNEL_METAL ? layer?.metal : layer?.color)
            if let t = id.flatMap({ textures.cached($0) }) { return (t.w, t.h, t.px) }
            return (w, h, [UInt32](repeating: 0, count: w * h))
        }
        switch ch {
        case PaintLayers3.CHANNEL_ROUGH:
            if let t = part.material.roughnessMap.flatMap({ textures.cached($0) }) { return (t.w, t.h, t.px) }
            return (w, h, [UInt32](repeating: PaintLayers3.gray(1 - part.material.shine), count: w * h))
        case PaintLayers3.CHANNEL_METAL:
            if let t = part.material.metallicMap.flatMap({ textures.cached($0) }) { return (t.w, t.h, t.px) }
            return (w, h, [UInt32](repeating: PaintLayers3.gray(part.material.kind == .METAL ? 1 : 0), count: w * h))
        default:
            return UvPaint.basePixels(part, baseTex, size)
        }
    }

    /// Boyanan dokuyu yeni kimlikle saklar ve parçaya bağlar.
    private func paintCommit(_ m: Model3D, _ part: Part, _ w: Int, _ h: Int, _ px: [UInt32], _ visible: Bool) -> Part {
        let id = "\(UvPaint.PREFIX)\(m.id).\(part.id).\(Int(Date().timeIntervalSince1970 * 1000))-\(paintSerial)"
        paintSerial += 1
        textures.saveImported(id, Texture(w, h, px))
        var q = part
        q.visible = visible
        if let lid = paintLayer {
            var l = part.paintLayers.first { $0.id == lid } ?? pendingPaintLayers.first { $0.id == lid }
                ?? PaintLayer3(id: lid, name: String(format: I18n.tr(Self.PAINT_LAYER_NAME), paintLayers.count + 1))
            switch paintChannel {
            case PaintLayers3.CHANNEL_ROUGH: l.rough = id
            case PaintLayers3.CHANNEL_METAL: l.metal = id
            default: l.color = id
            }
            if let i = q.paintLayers.firstIndex(where: { $0.id == lid }) { q.paintLayers[i] = l } else { q.paintLayers.append(l) }
            return q
        }
        switch paintChannel {
        case PaintLayers3.CHANNEL_ROUGH: q.material.roughnessMap = id
        case PaintLayers3.CHANNEL_METAL: q.material.metallicMap = id
        default: q.material.texture = id
        }
        return q
    }

    private func paintPrepared(_ m: Model3D) -> Model3D {
        var shown = m.visibleLayers(solo)
        shown.parts = shown.parts.map { $0.visible && !UvPaint.hasUv($0) ? UvPaint.prepare($0) : $0 }
        return shown
    }

    /// v58 B7.3 ekran izini modelin yüzeyine boyar. v59 C5: etkin boya katmanına ve kanala; damga 3B yarıçapta komşu
    /// yüzlere kesintisiz geçer, adaların kenarı taşırılır.
    @discardableResult
    func paintStroke(_ xy: [Float], _ pressures: [Float]? = nil) -> String? {
        guard let m = model, let view = currentView() else { return nil }
        if m.layerLocked(activeLayer) { message(Self.MSG_LAYER_LOCKED); return nil }
        let prepared = paintPrepared(m)
        let selIdx = selection.compactMap { id in m.parts.firstIndex { $0.id == id } }
        let only: Int? = paintSelected && selIdx.count == 1 ? selIdx[0] : nil
        let size = paintSize
        let tex = textures
        func texOf(_ i: Int) -> Texture? { prepared.parts[i].material.texture.flatMap { tex.cached($0) } }
        let avg = pressures.map { $0.isEmpty ? 1 : $0.reduce(0, +) / Float($0.count) } ?? 1
        let radius = max(self.size * min(max(avg, 0.2), 1), 2)
        let dabs = UvPaint.dabs(prepared, view, xy, radius, { i in texOf(i).map { ($0.w, $0.h) } ?? (size, size) }, only: only)
        if dabs.isEmpty { return nil }
        let alpha = min(opacity, brushStyle.maxOpacity)
        let hardness = paintHardness()
        let c = paintColor()
        var parts = m.parts
        var first: String?
        let grouped = Dictionary(grouping: dabs, by: \.part)
        for pi in grouped.keys.sorted() {
            let part = prepared.parts[pi]
            var (w, h, px) = paintTarget(part, size)
            if paintFill {
                px = [UInt32](repeating: c, count: w * h)
            } else if paintSmudge {
                Smudge3.texture(&px, w, h, (grouped[pi] ?? []).map { ($0.u, $0.v, $0.radius) }, alpha, hardness: hardness)
            } else {
                var masks: [Int: [Bool]] = [:]
                for d in grouped[pi] ?? [] {
                    var done = 0
                    if let p = d.point { done = PaintLayers3.stampWorld(part, &px, w, h, p, d.worldRadius, c, alpha, hardness, &masks) }
                    if done == 0 { PaintLayers3.stampLayer(&px, w, h, d.u, d.v, d.radius, c, alpha, hardness: hardness) }
                }
                PaintLayers3.dilate(&px, w, h, PaintLayers3.coverage(part.mesh, w, h), 2)
            }
            parts[pi] = paintCommit(m, part, w, h, px, m.parts[pi].visible)
            if first == nil { first = part.id }
        }
        pendingPaintLayers.removeAll { pl in parts.contains { p in p.paintLayers.contains { $0.id == pl.id } } }
        var next = m
        next.parts = parts
        commit(next)
        return first
    }

    // MARK: v59 C5 2B doku görünümü, fotoğraf, ayarlar

    func uvTargetPart() -> Int? {
        guard let m = model else { return nil }
        let sel = selection.compactMap { id in m.parts.firstIndex { $0.id == id } }
        if sel.count == 1 { return sel[0] }
        return m.parts.firstIndex { $0.visible && !$0.mesh.faces.isEmpty }
    }

    func uvPreview() -> (Texture?, Part)? {
        guard let m = model, let i = uvTargetPart() else { return nil }
        let part = paintPrepared(m).parts[i]
        let tex: (String) -> Texture? = { [weak self] in PaintLayers3.cached($0) ?? self?.texture($0) }
        let flat = PaintLayers3.flatten(part, tex)
        let id = paintChannel == PaintLayers3.CHANNEL_ROUGH ? flat.material.roughnessMap : (paintChannel == PaintLayers3.CHANNEL_METAL ? flat.material.metallicMap : flat.material.texture)
        return (id.flatMap { tex($0) }, part)
    }

    @discardableResult
    func paintUv(_ uv: [Float], _ radiusTexels: Float) -> Bool {
        guard let m = model, let i = uvTargetPart(), uv.count >= 2 else { return false }
        if m.layerLocked(activeLayer) { message(Self.MSG_LAYER_LOCKED); return false }
        let part = paintPrepared(m).parts[i]
        var (w, h, px) = paintTarget(part, paintSize)
        let cov = PaintLayers3.coverage(part.mesh, w, h)
        let alpha = min(opacity, brushStyle.maxOpacity)
        let c = paintColor()
        if paintFill { px = [UInt32](repeating: c, count: w * h) } else {
            let step = max(radiusTexels / 3, 0.5) / Float(max(w, h))
            for k in 0..<(uv.count / 2) {
                if k > 0 {
                    let du = uv[2 * k] - uv[2 * k - 2], dv = uv[2 * k + 1] - uv[2 * k - 1]
                    let n = min(max(Int((du * du + dv * dv).squareRoot() / step), 0), 400)
                    if n > 0 {
                        for q in 1...n {
                            let t = Float(q) / Float(n + 1)
                            PaintLayers3.stampLayer(&px, w, h, uv[2 * k - 2] + du * t, uv[2 * k - 1] + dv * t, radiusTexels, c, alpha, hardness: paintHardness(), clip: cov)
                        }
                    }
                }
                PaintLayers3.stampLayer(&px, w, h, uv[2 * k], uv[2 * k + 1], radiusTexels, c, alpha, hardness: paintHardness(), clip: cov)
            }
            PaintLayers3.dilate(&px, w, h, cov, 2)
        }
        var next = m
        next.parts[i] = paintCommit(m, part, w, h, px, m.parts[i].visible)
        commit(next)
        return true
    }

    func miniPreview(_ side: Int) -> [UInt32]? {
        guard let m = model else { return nil }
        let shown = m.visibleLayers(solo)
        let v = View3.fit(shown, shown.camera, side, side, 0.1)
        let tex = textures
        return Renderer3D.render(shown, v, RenderOptions(textures: { tex.cached($0) }, supersample: 1, ground: false, shadow: false, style: style)).color
    }

    /// Fotoğrafı kameradan modelin üstüne yansıtır. Boyanan parça sayısı.
    @discardableResult
    func projectPhoto(_ photo: Texture, _ place: PaintLayers3.Placement) -> Int {
        guard let m = model, let view = currentView() else { return 0 }
        if m.layerLocked(activeLayer) { message(Self.MSG_LAYER_LOCKED); return 0 }
        let prepared = paintPrepared(m)
        let tex = textures
        let frame = Renderer3D.render(prepared, view, RenderOptions(textures: { tex.cached($0) }, supersample: 1, ground: false, shadow: false))
        let sel = selection.compactMap { id in m.parts.firstIndex { $0.id == id } }
        let targets = sel.count == 1 ? sel : prepared.parts.indices.filter { prepared.parts[$0].visible && !prepared.parts[$0].mesh.faces.isEmpty }
        let ch = paintChannel
        paintChannel = PaintLayers3.CHANNEL_COLOR
        var parts = m.parts
        var n = 0
        for i in targets {
            let part = prepared.parts[i]
            var (w, h, px) = paintTarget(part, paintSize)
            if PaintLayers3.project(prepared, view, frame, i, &px, w, h, photo, place) == 0 { continue }
            PaintLayers3.dilate(&px, w, h, PaintLayers3.coverage(part.mesh, w, h), 2)
            parts[i] = paintCommit(m, part, w, h, px, m.parts[i].visible)
            n += 1
        }
        paintChannel = ch
        if n > 0 { var next = m; next.parts = parts; commit(next) } else { message(Self.MSG_PROJECT_NONE) }
        return n
    }

    /// Doku ayarları (seçili parçanın ya da dokulu bütün parçaların; boya katmanı seçiliyse katmanın renk dokusuna).
    @discardableResult
    func adjustTexture(_ a: PaintLayers3.Adjust) -> Int {
        guard var m = model, !a.isIdentity else { return 0 }
        let sel = selection.compactMap { id in m.parts.firstIndex { $0.id == id } }
        var n = 0
        for i in m.parts.indices {
            if sel.count == 1 && i != sel[0] { continue }
            let p = m.parts[i]
            let src = paintLayer.map { lid in p.paintLayers.first { $0.id == lid }?.color } ?? p.material.texture
            guard let sid = src, let t = textures.cached(sid) else { continue }
            let out = PaintLayers3.adjust(t, a)
            let id = "\(UvPaint.PREFIX)\(m.id).\(p.id).adj.\(Int(Date().timeIntervalSince1970 * 1000))-\(paintSerial)"
            paintSerial += 1
            textures.saveImported(id, out)
            if let lid = paintLayer {
                m.parts[i].paintLayers = p.paintLayers.map { var l = $0; if l.id == lid { l.color = id }; return l }
            } else { m.parts[i].material.texture = id }
            n += 1
        }
        if n > 0 { commit(m) }
        return n
    }

    /// v59 C5 dokulu OBJ (ZIP) ya da USDZ dışa aktarma.
    func exportTextured(usdz: Bool, outDir: URL) {
        guard let m0 = model else { return }
        let m = m0.visibleLayers()
        let tex = textures
        let name = String(m0.name.unicodeScalars.filter { CharacterSet.alphanumerics.contains($0) || $0 == " " || $0 == "-" || $0 == "_" }.prefix(40))
        Task {
            let url = outDir.appendingPathComponent("\(name.isEmpty ? "3d" : name).\(usdz ? "usdz" : "zip")")
            let ok: Bool = await Task.detached(priority: .userInitiated) {
                tex.preload(TextureRepository.ids(m))
                let t: (String) -> Texture? = { PaintLayers3.cached($0) ?? tex.cached($0) }
                let bytes: [UInt8]
                if usdz { bytes = ModelExport3.usdz(m, t) } else {
                    var zip = ZipWriter()
                    for (n, d) in ModelExport3.obj(m, t) { zip.add(n, Data(d)) }
                    bytes = [UInt8](zip.finish())
                }
                try? FileManager.default.createDirectory(at: outDir, withIntermediateDirectories: true)
                return (try? Data(bytes).write(to: url)) != nil
            }.value
            if ok { event = .modelExported(url, keepModel(m0, url, usdz ? "model/vnd.usdz+zip" : "application/zip")) } else { event = .message(I18n.trf(Self.MSG_EXPORT_FAILED, "")) }
        }
    }

    /// v66 dışa aktarılan model kayıt yerine de yazılır ve Kaydedilenler'de görünür; gösterilen konum (yazılamazsa nil).
    private func keepModel(_ m: Model3D, _ url: URL, _ mime: String) -> String? {
        guard let images, let d = try? Data(contentsOf: url) else { return nil }
        return images.saveCopy(d, name: ImageExporter.safeName(url.deletingPathExtension().lastPathComponent) + "." + url.pathExtension, title: m.name,
                               source: "model3d:" + m.id, mime: mime, target: SavedFolder.current)?.location
    }

    /// v59 madde 6: örnek modeller uygulamaya gömülü (Catalog3D; dosya ya da sunucu gerekmez). Seçilen modelin parçaları
    /// etkin katmana, çizim düzleminin merkezine ve zemine oturtulur; tek geri alma adımı, eklenenler seçili kalır.
    func importCatalogModel(_ id: String) {
        guard var m = model, layerWritable(), let item = Catalog3D.byId(id) else { return }
        let at = plane.origin
        let placed = SampleModels3.place(item.build().parts, at: V3(at.x, 0, at.z), newId: { UUID().uuidString.lowercased() }, layer: activeLayer)
        guard !placed.isEmpty else { return }
        m.parts.append(contentsOf: placed)
        commit(m)
        selection = Set(placed.map { $0.id })
        mode = .SELECT
    }

    /// v58 B7.1 model içe aktarma: GLB/glTF, OBJ (seçilen MTL ve doku dosyalarıyla) ya da USDZ (ModelIO ile OBJ'ye
    /// çevrilerek). Parçalar etkin katmana eklenir; dokular saklanır.
    func importModel(_ files: [String: [UInt8]], maxTriangles: Int = 20_000) {
        guard let repo = repository else { return }
        Task {
            do {
                let lower = files.keys.map { ($0, $0.lowercased()) }
                let glb: [UInt8], name: String
                let usd = [".usdz", ".usd", ".usda", ".usdc"]
                if let hit = lower.first(where: { $0.1.hasSuffix(".obj") }) {
                    let n = hit.0
                    var rest = files; rest.removeValue(forKey: n)
                    glb = try ObjImport.toGlb(String(decoding: files[n] ?? [], as: UTF8.self), files: rest); name = n
                } else if let hit = lower.first(where: { f in usd.contains { f.1.hasSuffix($0) } }) {
                    let n = hit.0
                    glb = try UsdzImport.toGlb(files[n] ?? [], name: n); name = n
                } else if let first = files.first {
                    glb = first.value; name = first.key
                } else { throw ObjImport.ObjError(description: Self.MSG_IMPORT_NONE) }
                let base = (name as NSString).deletingPathExtension
                let r = try await repo.importGlb(glb, base, maxTriangles)
                guard var m = model else { return }
                let added = r.model.parts.map { p -> Part in var q = p; q.id = UUID().uuidString.lowercased(); q.layer = activeLayer; return q }
                m.parts += added
                commit(m)
                selection = Set(added.map(\.id))
            } catch {
                let text = (error as? CustomStringConvertible)?.description ?? error.localizedDescription
                event = .message(I18n.trf(Self.MSG_IMPORT_FAILED, I18n.tr(text)))
            }
        }
    }

    /// v58 B7.7 dokulu GLB dışa aktarma (görünen katmanlar; dokular PNG olarak gömülür).
    func exportGlb(outDir: URL) {
        guard let m0 = model else { return }
        let m = m0.visibleLayers()
        let tex = textures
        let name = String(m0.name.unicodeScalars.filter { CharacterSet.alphanumerics.contains($0) || $0 == " " || $0 == "-" || $0 == "_" }.prefix(40))
        Task {
            let url = outDir.appendingPathComponent("\(name.isEmpty ? "3d" : name).glb")
            let ok: Bool = await Task.detached(priority: .userInitiated) {
                tex.preload(TextureRepository.ids(m))
                var o = GltfWriteOptions()
                o.embedTextures = true
                o.textures = { tex.cached($0) }
                let bytes = Gltf3.write(m, o)
                try? FileManager.default.createDirectory(at: outDir, withIntermediateDirectories: true)
                return (try? Data(bytes).write(to: url)) != nil
            }.value
            if ok { event = .modelExported(url, keepModel(m0, url, "model/gltf-binary")) } else { event = .message(I18n.trf(Self.MSG_EXPORT_FAILED, "")) }
        }
    }

    /// v58 B4.3 çizilmekte olan çizginin simetri kopyaları (ekran noktaları; canlı önizleme).
    func symmetryPreview(_ path: [CGPoint]) -> [[CGPoint]] {
        guard symmetry.active, path.count >= 2, let view = currentView() else { return [] }
        var world: [Float] = []
        for o in path {
            guard let p = PlaneSnap.project(plane, view, Float(o.x), Float(o.y)) else { continue }
            world += [p.x, p.y, p.z]
        }
        if world.count < 6 { return [] }
        var s = [Float](repeating: 0, count: 4)
        return symmetry.copies(world).dropFirst().map { c in
            (0..<(c.count / 3)).compactMap { i -> CGPoint? in
                view.project(c[3 * i], c[3 * i + 1], c[3 * i + 2], &s)
                return s[3] > 0 ? CGPoint(x: CGFloat(s[0]), y: CGFloat(s[1])) : nil
            }
        }
    }

    /// v56 aşama 13 yüzeye boya: GENİŞ fırçanın izi cisimlerin yüzeyine düşürülür; hiç değmezse nil (düzleme çizilir).
    private func paintSurface(_ m: Model3D, _ view: View3, _ xy: [Float], _ pressures: [Float]?, _ style: BrushStyle3) -> String? {
        let visible = m.visibleLayers(solo)
        guard visible.parts.contains(where: { $0.visible }) else { return nil }
        let wide = brush == .WIDE
        let segs = SurfacePaint.cast(visible, view, Self.smooth(wide ? xy : style.stabilizer.run(xy)))
        guard !segs.isEmpty else { return nil }
        let now = Int64(Date().timeIntervalSince1970 * 1000)
        let group: String? = symmetry.active ? UUID().uuidString.lowercased() : nil
        let added: [Stroke3] = segs.flatMap { seg -> [Stroke3] in
            let pts = seg.0
            let mid = pts.count / 3 / 2
            let pr = view.project(V3(pts[3 * mid], pts[3 * mid + 1], pts[3 * mid + 2]))
            let depth = pr[3] > 0 ? pr[3] : 1
            let base: Stroke3
            if wide {
                let w = size * Self.WIDE_SCALE / (view.scale * depth)
                base = Stroke3(UUID().uuidString.lowercased(), pts, color, w, time: now, widths: nil, opacity: min(opacity, 0.9),
                               brush: Brush3D.WIDE.rawValue, plane: Self.SURFACE_PLANE, layer: activeLayer)
            } else {
                // v58 B6.4 her fırça yüzeyde: B1 dinamikleri (uç incelmesi, basınç) aynen; kalınlık yüzeyin derinliğine göre
                let id = UUID().uuidString.lowercased()
                let seed = Rng3.seedOf(id)
                let arc = Dynamics3.arcLengths(pts)
                let count = pts.count / 3
                let press: [Float]? = pressures.flatMap { $0.count == xy.count / 2 ? Self.resample($0, count) : nil }
                let w = size * style.sizeScale / (view.scale * depth)
                let dyn = Dynamics3.apply(style, arc, arc.last ?? 0, pressures: press, tilts: nil, speeds: nil, dirs: nil, orients: nil,
                                          color: color, seed: seed, baseWidth: w)
                let widths: [Float]? = dyn.widths.contains { abs($0 - 1) > 1e-3 } ? dyn.widths : nil
                base = Stroke3(id, pts, color, w, time: now, widths: widths, opacity: min(opacity, style.maxOpacity), brush: brush.rawValue,
                               plane: Self.SURFACE_PLANE, layer: activeLayer, style: style.encode(), opacities: dyn.opacities,
                               colors: dyn.colors, facing: style.facing, seed: seed)
            }
            return withSymmetry(base, group: group)
        }
        var next = m
        next.strokes += added
        commit(next)
        return added.first?.id
    }

    // MARK: dolgu

    /// v56 aşama 12 dolgu (dokunma): dokunulan yeri ekranda çevreleyen en küçük kapalı çizgi doldurulur.
    @discardableResult
    func fillAt(_ x: Float, _ y: Float) -> String? {
        guard let m = model, let view = currentView(), layerWritable() else { return nil }
        var s = [Float](repeating: 0, count: 4)
        var best: Stroke3?
        var bestArea = Float.greatestFiniteMagnitude
        for st in m.strokes {
            if m.layerHidden(st.layer) || st.count < 3 || !Sketch3Fill.isClosed(st.points, st.width) { continue }
            var poly = [Float](repeating: 0, count: st.count * 2)
            var ok = true
            for i in 0..<st.count {
                view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], &s)
                if s[3] <= 0 { ok = false; break }
                poly[2 * i] = s[0]; poly[2 * i + 1] = s[1]
            }
            if !ok || !Sketch3Fill.inside(poly, x, y) { continue }
            let a = Sketch3Fill.screenArea(poly)
            if a < bestArea { bestArea = a; best = st }
        }
        guard let loop = best, let part = Sketch3Fill.fromLoop(loop.points, UUID().uuidString.lowercased(), color, opacity: opacity, layer: activeLayer, name: Self.FILL_NAME) else {
            message(Self.MSG_FILL_NONE); return nil
        }
        var next = m
        next.parts.append(part)
        commit(next)
        return part.id
    }

    /// v56 aşama 12 kement dolgu: ekranda çizilen kapalı iz çizim düzlemine düşürülüp doldurulur.
    @discardableResult
    func fillLasso(_ xy: [Float]) -> String? {
        guard let m = model, let view = currentView(), xy.count >= 6, layerWritable() else { return nil }
        if Sketch3Fill.screenArea(xy) < Self.MIN_LASSO_AREA { message(Self.MSG_FILL_NONE); return nil }
        var pts: [Float] = []
        for i in 0..<(xy.count / 2) { if let p = PlaneSnap.project(plane, view, xy[2 * i], xy[2 * i + 1]) { pts += [p.x, p.y, p.z] } }
        guard let part = Sketch3Fill.fromLoop(pts, UUID().uuidString.lowercased(), color, opacity: opacity, layer: activeLayer, name: Self.FILL_NAME) else {
            message(Self.MSG_FILL_NONE); return nil
        }
        var next = m
        next.parts.append(part)
        commit(next)
        return part.id
    }

    /// Hafif yumuşatma (3 noktalı ortalama, uçlar korunur).
    static func smooth(_ xy: [Float]) -> [Float] {
        let n = xy.count / 2
        if n < 3 { return xy }
        var out = xy
        for i in 1..<(n - 1) { for c in 0...1 { out[2 * i + c] = (xy[2 * (i - 1) + c] + 2 * xy[2 * i + c] + xy[2 * (i + 1) + c]) / 4 } }
        return out
    }

    static func resample(_ a: [Float], _ n: Int) -> [Float] {
        if a.count == n { return a }
        return (0..<n).map { i in a[Int((Float(i) / Float(max(1, n - 1))) * Float(a.count - 1)).coerceIn(0, a.count - 1)] }
    }

    /// v58 B1.8 ekran örneklerinin hızı (0..1; örnekler arası 40 nokta = 1), yumuşatılmış.
    static func speeds(_ xy: [Float]) -> [Float] {
        let n = xy.count / 2
        if n == 0 { return [] }
        var raw = [Float](repeating: 0, count: n)
        for i in 1..<max(1, n) where i < n {
            let dx: Float = xy[2 * i] - xy[2 * i - 2]
            let dy: Float = xy[2 * i + 1] - xy[2 * i - 1]
            raw[i] = hypot(dx, dy) / SPEED_PX
        }
        if n > 1 { raw[0] = raw[1] }
        var out = [Float](repeating: 0, count: n)
        for i in 0..<n {
            let prev: Float = raw[max(0, i - 1)]
            let next: Float = raw[min(n - 1, i + 1)]
            let mid: Float = 2 * raw[i]
            out[i] = ((prev + mid + next) / 4).coerceIn(0, 1)
        }
        return out
    }

    /// v58 yassı uç için ekrandaki yön açısı (radyan; komşu noktalardan).
    static func dirs(_ xy: [Float]) -> [Float] {
        let n = xy.count / 2
        return (0..<n).map { i in
            let a = max(0, i - 1), b = min(n - 1, i + 1)
            return atan2(xy[2 * b + 1] - xy[2 * a + 1], xy[2 * b] - xy[2 * a])
        }
    }

    static let SPEED_PX: Float = 40

    /// v58 B1.6 yana saçılma (sprey): noktalar düzlemde çizgiye dik yönde tohumlu rastgele kaydırılır.
    private func scatter(_ world: [Float], _ widths: [Float], _ amount: Float, _ seed: Int32) -> [Float] {
        let u = plane.u, v = plane.v
        let nx = u.y * v.z - u.z * v.y, ny = u.z * v.x - u.x * v.z, nz = u.x * v.y - u.y * v.x
        var rng = Rng3(seed ^ 0x5BD1_E995)
        let n = world.count / 3
        var out = world
        for i in 0..<n {
            let a = max(0, i - 1), b = min(n - 1, i + 1)
            let dx = world[3 * b] - world[3 * a], dy = world[3 * b + 1] - world[3 * a + 1], dz = world[3 * b + 2] - world[3 * a + 2]
            var sx = dy * nz - dz * ny, sy = dz * nx - dx * nz, sz = dx * ny - dy * nx
            let len = (sx * sx + sy * sy + sz * sz).squareRoot()
            if len < 1e-9 { continue }
            sx /= len; sy /= len; sz /= len
            let d = rng.nextSigned() * amount * 0.5 * (i < widths.count ? widths[i] : 1)
            out[3 * i] += sx * d; out[3 * i + 1] += sy * d; out[3 * i + 2] += sz * d
        }
        return out
    }

    func beginErase() { if !erasing { erasing = true; beginLive() } }

    /// Silgi: ekranda ([x], [y]) çevresindeki [radiusPx] içinde kalan çizgi noktalarını siler; çizgi bölünür.
    func eraseAt(_ x: Float, _ y: Float, _ radiusPx: Float) {
        guard let m = model, let view = currentView() else { return }
        var s = [Float](repeating: 0, count: 4)
        let r2 = radiusPx * radiusPx
        var changed = false
        var out: [Stroke3] = []
        out.reserveCapacity(m.strokes.count)
        for st in m.strokes {
            if m.layerLocked(st.layer) || m.layerHidden(st.layer) { out.append(st); continue }
            var keep = [Bool](repeating: true, count: st.count)
            var any = false
            for i in 0..<st.count {
                view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], &s)
                let hit = s[3] > 0 && (s[0] - x) * (s[0] - x) + (s[1] - y) * (s[1] - y) <= r2
                keep[i] = !hit
                if hit { any = true }
            }
            if !any { out.append(st); continue }
            changed = true
            var i = 0, piece = 0
            while i < st.count {
                if !keep[i] { i += 1; continue }
                var j = i
                while j < st.count && keep[j] { j += 1 }
                if j - i >= 2 {
                    let pts = Array(st.points[(3 * i)..<(3 * j)])
                    let ws: [Float]? = st.widths.map { Array($0[i..<j]) }
                    let nid = piece == 0 ? st.id : "\(st.id)-\(UUID().uuidString.prefix(6).lowercased())"
                    out.append(st.copy(points: pts, widths: .some(ws), id: nid))
                    piece += 1
                }
                i = j
            }
        }
        // v56 aşama 12: silgi dokunduğu dolguyu da kaldırır
        var parts = m.parts
        if let hit = Pick3.pick(m.visibleLayers(solo), view, x, y), hit.part < m.parts.count {
            let p = m.parts[hit.part]
            if Sketch3Fill.isFill(p) && !m.layerLocked(p.layer) { parts.remove(at: hit.part); changed = true }
        }
        if changed { var next = m; next.strokes = out; next.parts = parts; commit(next) }
    }

    func endErase() { if erasing { erasing = false; endLive() } }

    // MARK: v59 C1.12 leke

    private var smudging = false
    private var smudgeColor: Int32?

    func beginSmudge() { if !smudging { smudging = true; smudgeColor = nil; beginLive() } }

    /// Leke (Android `smudgeAt` ile aynı): yarıçap içindeki nokta renkleri taşınan renge karışır (güç: örtücülük).
    func smudgeAt(_ x: Float, _ y: Float, _ radiusPx: Float) {
        guard let m = model, let view = currentView() else { return }
        var pr = [Float](repeating: 0, count: 4)
        let r2 = radiusPx * radiusPx
        var changed = false
        var out: [Stroke3] = []
        out.reserveCapacity(m.strokes.count)
        for st in m.strokes {
            if m.layerLocked(st.layer) || m.layerHidden(st.layer) { out.append(st); continue }
            var w = [Float](repeating: 0, count: st.count)
            var any = false
            for i in 0..<st.count {
                view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], &pr)
                if pr[3] <= 0 { continue }
                let dx = pr[0] - x, dy = pr[1] - y
                let d2 = dx * dx + dy * dy
                if d2 > r2 { continue }
                w[i] = 1 - d2.squareRoot() / radiusPx
                any = true
            }
            if !any { out.append(st); continue }
            if smudgeColor == nil, let best = w.indices.max(by: { w[$0] < w[$1] }) { smudgeColor = st.colorAt(best) }
            let (ns, c) = Smudge3.stroke(st, w, smudgeColor ?? st.color, opacity)
            smudgeColor = c
            if ns != st { changed = true }
            out.append(ns)
        }
        if changed { var next = m; next.strokes = out; commit(next) }
    }

    func endSmudge() { if smudging { smudging = false; smudgeColor = nil; endLive() } }

    /// v59 C2 Pencil Pro sıkma (B5.8): sistemde seçilen eylem; silgi/önceki araç geçişi ya da fırça ayarları.
    @Published var squeezeOpensBrush = false
    func pencilSqueeze(_ action: PencilTap) {
        if action.toggles { pencilTap(action); return }
        if action == .showInkAttributes || action == .showColorPalette { squeezeOpensBrush.toggle() }
    }

    func clearDrawings() {
        guard var m = model else { return }
        let src = m
        m.strokes = src.strokes.filter { src.layerLocked($0.layer) }
        commit(m)
    }

    // MARK: seçim

    func tapSelect(_ x: Float, _ y: Float, _ radiusPx: Float, add: Bool = false) {
        guard let m = model, let view = currentView() else { return }
        let id = hitId(m.visibleLayers(solo), view, x, y, radiusPx)
        let cur = selection
        if let id {
            // v58 B4.3 simetri kopyaları birlikte seçilir
            let group = symmetryGroup(m, id)
            selection = add ? (cur.contains(id) ? cur.subtracting(group) : cur.union(group)) : group
        } else if !add {
            selection = []
        }
    }

    private func symmetryGroup(_ m: Model3D, _ id: String) -> Set<String> {
        guard let sym = m.strokes.first(where: { $0.id == id })?.sym else { return [id] }
        return Set(m.strokes.filter { $0.sym == sym }.map(\.id))
    }

    private func hitId(_ m: Model3D, _ view: View3, _ x: Float, _ y: Float, _ radiusPx: Float) -> String? {
        var editable = m
        editable.strokes = m.strokes.filter { !m.layerLocked($0.layer) }
        if let i = Pick3.stroke(editable, view, x, y, radiusPx) { return editable.strokes[i].id }
        guard let hit = Pick3.pick(m, view, x, y) else { return nil }
        let part = m.parts[hit.part]
        return m.layerLocked(part.layer) ? nil : part.id
    }

    /// Dokunuş seçili bir öğenin üstünde mi (sürükleme onu dönüştürür).
    func onSelection(_ x: Float, _ y: Float, _ radiusPx: Float) -> Bool {
        guard let m = model, let view = currentView(), let id = hitId(m.visibleLayers(solo), view, x, y, radiusPx) else { return false }
        return selection.contains(id)
    }

    func selectAll() {
        guard let m = model else { return }
        // v58 B6.3 tek katman açıkken yalnız o katman
        let soloId = solo
        let free: (String?) -> Bool = { l in
            !m.layerLocked(l) && !m.layerHidden(l) && (soloId == nil || (l ?? m.layers.first?.id) == soloId)
        }
        selection = Set(m.strokes.filter { free($0.layer) }.map(\.id) + m.parts.filter { free($0.layer) }.map(\.id))
    }

    func clearSelection() { selection = [] }

    func deleteSelected() {
        guard var m = model, !selection.isEmpty else { return }
        let sel = selection
        m.strokes.removeAll { sel.contains($0.id) }
        m.parts.removeAll { sel.contains($0.id) }
        commit(m)
        selection = []
    }

    func duplicateSelected() {
        guard var m = model, !selection.isEmpty else { return }
        let sel = selection
        let d = plane.u * 0.15 + plane.v * -0.15
        var newIds = Set<String>()
        let strokes = m.strokes.filter { sel.contains($0.id) }.map { s -> Stroke3 in
            let id = UUID().uuidString.lowercased(); newIds.insert(id)
            return s.copy(points: Self.translate(s.points, d), id: id)
        }
        let parts = m.parts.filter { sel.contains($0.id) }.map { p -> Part in
            let id = UUID().uuidString.lowercased(); newIds.insert(id)
            var q = p; q.id = id; q.position = p.position + d
            return q
        }
        m.strokes += strokes
        m.parts += parts
        commit(m)
        selection = newIds
    }

    /// Seçimin merkezi (döndürme ve ölçekleme bunun çevresinde).
    func selectionCenter() -> V3? {
        guard let m = model else { return nil }
        let sel = selection
        var sx: Float = 0, sy: Float = 0, sz: Float = 0, n = 0
        for s in m.strokes where sel.contains(s.id) {
            for i in 0..<s.count { sx += s.points[3 * i]; sy += s.points[3 * i + 1]; sz += s.points[3 * i + 2]; n += 1 }
        }
        for p in m.parts where sel.contains(p.id) { let c = ModelEdit.worldBounds(p).center; sx += c.x; sy += c.y; sz += c.z; n += 1 }
        return n == 0 ? nil : V3(sx / Float(n), sy / Float(n), sz / Float(n))
    }

    /// Seçimi ekrandaki sürüklemeye göre çizim düzleminde taşır.
    func moveSelectedBy(_ dxPx: Float, _ dyPx: Float) {
        guard let view = currentView(), let c = selectionCenter() else { return }
        let s = view.project(c)
        var pl = plane
        pl.origin = c
        guard let a = PlaneSnap.project(pl, view, s[0], s[1]), let b = PlaneSnap.project(pl, view, s[0] + dxPx, s[1] + dyPx) else { return }
        moveSelected(b - a)
    }

    func moveSelected(_ d: V3) {
        updateSelected({ Self.translate($0, d) }) { p in var q = p; q.position = p.position + d; return q }
    }

    /// Seçimi [axis] (0 X, 1 Y, 2 Z) dünya ekseni çevresinde döndürür.
    func rotateSelected(_ deg: Float, axis ax: Int? = nil) {
        guard let c = selectionCenter() else { return }
        let a = ax ?? axis
        let k = a == 0 ? V3(1, 0, 0) : a == 1 ? V3.UP : V3(0, 0, 1)
        updateSelected({ pts in
            var out = pts
            for i in 0..<(pts.count / 3) {
                let p = PlaneSnap.rotateAround(V3(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2]) - c, k, deg) + c
                out[3 * i] = p.x; out[3 * i + 1] = p.y; out[3 * i + 2] = p.z
            }
            return out
        }) { p in
            var q = p
            q.position = PlaneSnap.rotateAround(p.position - c, k, deg) + c
            q.rotation = p.rotation.with(a, p.rotation.get(a) + deg)
            return q
        }
    }

    func scaleSelected(_ f: Float) {
        guard let c = selectionCenter() else { return }
        updateSelected({ pts in
            var out = pts
            for i in 0..<(pts.count / 3) {
                out[3 * i] = c.x + (pts[3 * i] - c.x) * f
                out[3 * i + 1] = c.y + (pts[3 * i + 1] - c.y) * f
                out[3 * i + 2] = c.z + (pts[3 * i + 2] - c.z) * f
            }
            return out
        }, widthScale: f) { p in var q = p; q.position = c + (p.position - c) * f; q.scale = p.scale * f; return q }
    }

    /// Çevir: seçim çizim düzleminin u ekseni boyunca aynalanır.
    func flipSelected() {
        guard let c = selectionCenter() else { return }
        let u = plane.u.normalized()
        updateSelected({ pts in
            var out = pts
            for i in 0..<(pts.count / 3) {
                let p = V3(pts[3 * i], pts[3 * i + 1], pts[3 * i + 2])
                let q = p - u * (2 * (p - c).dot(u))
                out[3 * i] = q.x; out[3 * i + 1] = q.y; out[3 * i + 2] = q.z
            }
            return out
        }) { p in
            var q = p
            q.position = p.position - u * (2 * (p.position - c).dot(u))
            q.scale = p.scale.mul(V3(abs(u.x) > 0.5 ? -1 : 1, abs(u.y) > 0.5 ? -1 : 1, abs(u.z) > 0.5 ? -1 : 1))
            return q
        }
    }

    /// Seçili cisimleri zemine oturtur.
    func dropSelectedToGround() { updateSelected({ $0 }) { ModelEdit.dropToGround($0) } }

    private func updateSelected(_ strokeOp: ([Float]) -> [Float], widthScale: Float = 1, _ partOp: (Part) -> Part) {
        guard var m = model, !selection.isEmpty else { return }
        let sel = selection
        m.strokes = m.strokes.map { sel.contains($0.id) ? $0.copy(points: strokeOp($0.points), width: $0.width * widthScale) : $0 }
        m.parts = m.parts.map { sel.contains($0.id) ? partOp($0) : $0 }
        commit(m)
    }

    static func translate(_ pts: [Float], _ d: V3) -> [Float] {
        var out = pts
        for i in 0..<(pts.count / 3) { out[3 * i] += d.x; out[3 * i + 1] += d.y; out[3 * i + 2] += d.z }
        return out
    }

    /// Seçimin rengi (çizgi rengi, cisim malzemesi).
    /// v56 aşama 12 seçili cisimlerin malzeme türü (Parlat: GLOW).
    func materialSelected(_ kind: MaterialKind) {
        guard var m = model else { return }
        let sel = selection
        guard m.parts.contains(where: { sel.contains($0.id) }) else { return }
        m.parts = m.parts.map { p in var q = p; if sel.contains(p.id) { q.material.kind = kind }; return q }
        commit(m)
    }

    func colorSelected(_ c: Int32) {
        guard var m = model, !selection.isEmpty else { return }
        let sel = selection
        m.strokes = m.strokes.map { sel.contains($0.id) ? $0.copy(color: c) : $0 }
        m.parts = m.parts.map { p in
            guard sel.contains(p.id) else { return p }
            var q = p; q.material.color = c; q.material.texture = nil
            return q
        }
        commit(m)
    }

    // MARK: cisimler

    func addPrimitive(_ kind: PrimitiveKind) {
        guard var m = model, layerWritable() else { return }
        let id = UUID().uuidString.lowercased()
        let at = plane.origin
        var part = ModelEdit.dropToGround(ModelEdit.newPart(kind, id, m.parts.count, V3(at.x, 0, at.z)))
        part.material = Material(color: Int32(bitPattern: 0xFFF5_F1E8), kind: .MATTE)
        part.layer = activeLayer
        m.parts.append(part)
        commit(m)
        selection = [id]
        mode = .SELECT
    }

    // MARK: katmanlar

    func setActiveLayer(_ id: String) { activeLayer = id; assist = assistFor(id) }

    func addLayer() {
        guard var m = model else { return }
        let id = String(UUID().uuidString.lowercased().prefix(8))
        m.layers.append(Layer3(id, String(format: I18n.tr(Self.LAYER_NAME), m.layers.count + 1)))
        commit(m)
        setActiveLayer(id)
    }

    func toggleLayerVisible(_ id: String) { updateLayer(id) { var l = $0; l.visible.toggle(); return l } }
    func toggleLayerLocked(_ id: String) { updateLayer(id) { var l = $0; l.locked.toggle(); return l } }
    func renameLayer(_ id: String, _ name: String) {
        let n = name.trimmingCharacters(in: .whitespaces)
        updateLayer(id) { var l = $0; if !n.isEmpty { l.name = n }; return l }
    }

    private func updateLayer(_ id: String, _ op: (Layer3) -> Layer3) {
        guard var m = model else { return }
        m.layers = m.layers.map { $0.id == id ? op($0) : $0 }
        commit(m)
        cleanSelection()
    }

    /// Katmanı içindekilerle siler (son katman silinmez).
    func deleteLayer(_ id: String) {
        guard var m = model, m.layers.count > 1, let first = m.layers.first?.id else { return }
        func owns(_ l: String?) -> Bool { (l ?? first) == id }
        // v59 C4 grup silinince alt katmanları gruptan çıkar; maske silinince maskeli katmanın bağı kopar
        let gone = m.layers.first { $0.id == id }
        m.layers.removeAll { $0.id == id }
        m.layers = m.layers.map { l in
            var x = l
            if x.parent == id { x.parent = gone?.parent }
            if x.mask == id { x.mask = nil }
            return x
        }
        if !m.layers.contains(where: { !$0.isGroup }) { return }
        m.strokes.removeAll { owns($0.layer) }
        m.parts.removeAll { owns($0.layer) }
        commit(m)
        if activeLayer == id { setActiveLayer(m.layers[0].id) }
        cleanSelection()
    }

    /// Katmanı listede yukarı (−1) ya da aşağı (+1) taşır.
    func moveLayer(_ id: String, _ dir: Int) {
        guard var m = model, let i = m.layers.firstIndex(where: { $0.id == id }) else { return }
        let j = i + dir
        guard j >= 0, j < m.layers.count else { return }
        m.layers.swapAt(i, j)
        commit(m)
    }

    /// Seçimi verilen katmana taşır.
    func moveSelectionToLayer(_ id: String) {
        guard var m = model, !selection.isEmpty else { return }
        let sel = selection
        m.strokes = m.strokes.map { sel.contains($0.id) ? $0.copy(layer: .some(id)) : $0 }
        m.parts = m.parts.map { p in guard sel.contains(p.id) else { return p }; var q = p; q.layer = id; return q }
        commit(m)
    }

    // MARK: kaydetme ve resim

    func rename(_ name: String) {
        guard var m = model else { return }
        let n = name.trimmingCharacters(in: .whitespaces)
        if !n.isEmpty { m.name = n }
        model = m
        dirty = true
    }

    func save(exitAfter: Bool = false) {
        guard let m = model else { return }
        Task {
            await repository?.save(m)
            dirty = false
            event = .saved(m.name)
            if exitAfter { event = .exit }
        }
    }

    /// v59 son teslim: çıkışta ve uygulama arka plana geçince çizim kendiliğinden kaydedilir; boş çizim kaydedilmez ve
    /// "Bırakıp kapattıkların"dan çıkarılır. [exit] ise kayıt bitince ekran kapanır.
    func autosave(exit: Bool = false) {
        guard let m = model else { if exit { event = .exit }; return }
        let empty = m.parts.isEmpty && m.strokes.isEmpty
        let key = Self.recentKey(m.id)
        let changed = dirty
        Task {
            if !empty && changed { await repository?.save(m); dirty = false }
            if empty { recent?.remove(key) } else { recent?.closed(key) }
            if exit { event = .exit }
        }
    }

    func saveAs(_ name: String) {
        guard let m = model, let repo = repository else { return }
        let n = name.trimmingCharacters(in: .whitespaces)
        Task {
            let copy = await repo.saveCopy(m, n.isEmpty ? m.name : n)
            model = copy
            dirty = false
            event = .saved(copy.name)
        }
    }

    /// Resim olarak dışa aktarma (yazılım çizici; arka planda).
    func renderImage(_ e: ImageExport, previewSide: Int? = nil) async -> CGImage? {
        guard let m0 = model else { return nil }
        let m = m0.visibleLayers()
        let long = (previewSide ?? e.size).coerceIn(64, Budget3D.exportMaxSide)
        let w = e.aspect >= 1 ? long : max(16, Int(Float(long) * e.aspect))
        let h = e.aspect >= 1 ? max(16, Int(Float(long) / e.aspect)) : long
        let ref = currentView()
        let tex = textures
        let st = style
        return await Task.detached(priority: .userInitiated) { () -> CGImage? in
            tex.preload(TextureRepository.ids(m))
            let maxSs = Int((Double(Budget3D.exportPixels) / Double(w * h)).squareRoot()).coerceIn(1, 3)
            let ss = min(e.smoothness.coerceIn(1, 3), maxSs)
            let bg: Int32 = e.jpeg && e.background == 0 ? -1 : e.background
            var mm = m
            mm.scene.edges = e.edges; mm.scene.shadow = e.shadow; mm.scene.ground = e.ground; mm.scene.background = bg
            let view: View3
            if e.fit { view = View3.fit(mm, m.camera, w, h, 0.06) } else if let ref {
                let k = min(Float(w) / Float(ref.width), Float(h) / Float(ref.height))
                view = View3(m.camera, w, h, ref.scale * k, Float(w) / 2, Float(h) / 2)
            } else { view = View3.editor(m.camera, w, h) }
            let f = Renderer3D.render(mm, view, RenderOptions(textures: { tex.cached($0) }, supersample: ss, ground: e.ground, shadow: e.shadow, background: UInt32(bitPattern: bg), style: st))
            return Bitmaps.image(argb: f.color, w, h)
        }.value
    }

    // MARK: tuvale ekle

    /// v56 aşama 12 "Tuvale ekle": çizim saydam arka planla PNG olarak çizilir.
    func canvasImage(side: Int = CANVAS_SIDE) async -> Data? {
        let e = ImageExport(size: side, background: 0, ground: false, shadow: false, edges: model?.scene.edges ?? true, fit: true)
        guard let img = await renderImage(e) else { return nil }
        return try? ImageExporter.encode(img, .PNG, 100)
    }

    // MARK: dönen video

    /// v56 aşama 13 dönen video: kamera bir tur atar. [gif] 480 px GIF, değilse 1080p 30 fps MP4 (AVAssetWriter).
    /// Dosya [outDir]'e yazılır; [onDone] dosya adresiyle çağrılır (paylaşım/Fotoğraflar).
    func exportVideo(gif: Bool, speed: Float, outDir: URL) {
        exportVideo(gif: gif, degrees: 360, seconds: min(max(Int(OrbitTrack.SECONDS / min(max(speed, 0.5), 4)), 1), OrbitTrack.MAX_SECONDS), outDir: outDir)
    }

    /// v56 K9 madde 6: kamera [degrees] derece döner, video [seconds] saniye sürer (en çok 10 sn).
    func exportVideo(gif: Bool, degrees: Int, seconds: Int, outDir: URL) {
        exportVideo(VideoSpec(gif: gif, degrees: degrees, seconds: seconds), outDir: outDir)
    }

    /// v58 B6.5 dönme ya da sallanma, süre, yumuşak hızlanma, yakınlaşma, saydam arka plan (GIF) ve boyut.
    func exportVideo(_ spec: VideoSpec, outDir: URL, target: SaveTarget = .defaultLocation, photos: Bool = false) {
        guard videoProgress == nil, let m0 = model else { return }
        let m = m0.visibleLayers()
        let gif = spec.gif, degrees = spec.degrees, seconds = spec.seconds
        videoProgress = 0
        videoSavedAt = nil
        let cancel = VideoCancelFlag()
        videoCancel = cancel
        let title = m0.name
        let tex = textures
        let st = style
        let name = String(m0.name.unicodeScalars.filter { CharacterSet.alphanumerics.contains($0) || $0 == " " || $0 == "-" || $0 == "_" }.prefix(40))
        let fps = gif ? Self.GIF_FPS : Self.MP4_FPS
        let (w, h) = spec.dimensions
        Task {
            let n = OrbitTrack.framesFor(fps, seconds)
            let url = outDir.appendingPathComponent("\(name.isEmpty ? "3d" : name)-\(Int(Date().timeIntervalSince1970 * 1000)).\(spec.fileExtension)")
            let ok: Bool = await Task.detached(priority: .userInitiated) { [weak self] () -> Bool in
                tex.preload(TextureRepository.ids(m))
                let cams = OrbitTrack.path(m.camera, n, degrees: Float(degrees), motion: spec.motion, ease: spec.ease, zoom: spec.zoom)
                let bg: Int32 = spec.transparentBackground ? 0 : (m.scene.background != 0 ? m.scene.background : -1)
                var mm = m
                mm.scene.background = bg
                let v0 = View3.fit(mm, m.camera, w, h, 0.08)
                // v59 madde 5: kareler bütün çekirdeklerde önden aynı anda çizilir (iş parçacığı sayısı çekirdeğe ve boş
                // belleğe göre), gölge maskesi yarı çözünürlükte
                var opts = RenderOptions(textures: { tex.cached($0) }, supersample: 1, background: UInt32(bitPattern: bg), style: st)
                opts.fastShadow = true
                let fo = opts
                let pre = VideoFrames.Prefetcher(count: n, workers: VideoFrames.workersFor(w, h)) { i -> [UInt32] in
                    let v = View3(cams[i], w, h, v0.scale, v0.centerX, v0.centerY)
                    return Renderer3D.render(mm, v, fo).color
                }
                func frame(_ i: Int) -> [UInt32] { pre.get(i) }
                // v59 son teslim: ilerleme yalnız yüzde değişince ana iş parçacığına bildirilir (arayüz donmaz)
                var lastPct = -1
                func progress(_ i: Int) {
                    let pct = (i + 1) * 100 / max(n, 1)
                    guard pct != lastPct else { return }
                    lastPct = pct
                    let p = Float(i + 1) / Float(n)
                    Task { @MainActor in if self?.videoProgress != nil { self?.videoProgress = p } }
                }
                let stop = { cancel.isSet }
                try? FileManager.default.createDirectory(at: outDir, withIntermediateDirectories: true)
                if gif {
                    let g = GifWriter(w, h, delayCs: 100 / fps, transparent: spec.transparentBackground)
                    for i in 0..<n {
                        if stop() { return false }
                        g.addFrame(frame(i)); progress(i)
                    }
                    return (try? g.finish().write(to: url)) != nil
                }
                // v59 C4 PNG dizisi (ZIP) ve HEVC
                if spec.pngSequence { return OrbitVideo.writePngSequence(url, w, h, n, cancelled: stop) { i in let f = frame(i); progress(i); return f } }
                return OrbitVideo.writeMp4(url, w, h, fps, n, hevc: spec.hevc, cancelled: stop) { i in let f = frame(i); progress(i); return f }
            }.value
            videoProgress = nil
            if cancel.isSet { try? FileManager.default.removeItem(at: url); return }
            guard ok else { message(Self.MSG_VIDEO_FAILED); return }
            // Fotoğraflar'a (istenirse) geçici dosyadan eklenir; sonra dosya seçilen yere taşınıp Kaydedilenler'e yazılır
            if photos && !spec.pngSequence { await withCheckedContinuation { c in OrbitVideo.save(url) { _ in c.resume() } } }
            let mime = spec.pngSequence ? "application/zip" : (gif ? "image/gif" : (spec.hevc ? "video/hevc" : "video/mp4"))
            // v66 seçilen klasöre yazılamazsa varsayılan yere kaydedilir
            var saved: SavedImage?
            for t in [target, .defaultLocation] where saved == nil {
                saved = images?.saveVideo(url, title: title, source: "model3d:" + m0.id, mime: mime, width: w, height: h, target: t)
            }
            if let images, let saved {
                videoSavedAt = saved.location
                event = .videoSaved(images.url(saved))
            } else {
                event = .videoSaved(url)
            }
        }
    }

    /// v59 son teslim: dönen video kaydını durdurur (yarım dosya silinir).
    func cancelVideo() {
        guard videoProgress != nil else { return }
        videoCancel.set(true)
        videoProgress = nil
    }

}

/// v59 son teslim: dönen video kaydının iş parçacıkları arası durdurma bayrağı.
final class VideoCancelFlag: @unchecked Sendable {
    private let lock = NSLock()
    private var value = false
    var isSet: Bool { lock.lock(); defer { lock.unlock() }; return value }
    func set(_ v: Bool) { lock.lock(); value = v; lock.unlock() }
}
