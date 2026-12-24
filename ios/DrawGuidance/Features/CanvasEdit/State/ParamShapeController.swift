import Combine
import Foundation

/// v45 parametreli şekillerin düzenlenmesi (Android `ParamShapeController`): değer/formül penceresi ve tutamaklar.
@MainActor
final class ParamShapeController: ObservableObject {
    private let store: EditorStore
    private let selected: () -> Stroke?
    @Published private(set) var error: ParamError?
    /// v64 K9 hatalı uygulanan son metin (hata kutusunda sorunlu bölüm altı çizili).
    @Published private(set) var lastInput = ""

    private var dragKey: String?
    private var dragBox: FRect?
    private var dragRaw: [String: String] = [:]

    init(_ store: EditorStore, selected: @escaping () -> Stroke?) { self.store = store; self.selected = selected }

    func clearError() { error = nil; lastInput = "" }

    func model(_ stroke: Stroke?) -> ParamModel? { stroke?.shape.flatMap { ShapeFactory.paramModel($0.kind) } }
    func model() -> ParamModel? { model(selected()) }

    func raw(_ stroke: Stroke?) -> [String: String] { stroke?.shape?.params ?? [:] }

    @discardableResult
    func applyFormula(_ text: String) -> Bool {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        guard let stroke = selected(), let model = model(stroke) else { return false }
        switch model.apply(raw(stroke), text) {
        case .ok(let params): error = nil; commit(stroke, params); return true
        case .failed(let e): lastInput = text; error = e; return false
        }
    }

    @discardableResult
    func setValue(_ key: String, _ value: Double) -> Bool {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        guard let stroke = selected(), let model = model(stroke), let next = model.setValue(raw(stroke), key, value) else { return false }
        error = nil
        commit(stroke, next)
        return true
    }

    func setText(_ key: String, _ text: String) {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        guard let stroke = selected(), let model = model(stroke) else { return }
        commit(stroke, model.withText(raw(stroke), key, text))
    }

    /// v64 K13 (F2) gösterilen birim; taban seçilirse eski haline döner.
    func setUnit(_ base: String, _ name: String) { edit { m, raw in m.withUnit(raw, base, name) } }

    /// v64 K13 (F2) okları ("a"), adları ("n") ya da değerleri ("v") gizler, gösterir.
    func toggleHidden(_ part: Character) { edit { m, raw in m.toggleHidden(raw, part) } }

    private func edit(_ change: (ParamModel, [String: String]) -> [String: String]) {
        stopAnim()
        guard let stroke = selected(), let model = model(stroke) else { return }
        error = nil
        commit(stroke, change(model, raw(stroke)))
    }

    private func rebuilt(_ stroke: Stroke, _ params: [String: String]) -> Stroke? {
        guard let spec = stroke.shape else { return nil }
        return ShapeFactory.rebuild(stroke, style: spec.style, graph: spec.graph, params: params)
    }

    private func commit(_ stroke: Stroke, _ params: [String: String]) {
        guard let current = store.canvas, params != (stroke.shape?.params ?? [:]), let next = rebuilt(stroke, params) else { return }
        store.commit(current.strokes.map { s in
            guard s.id == stroke.id else { return s }
            var c = next; c.order = s.order; return c
        }, coalesce: "params-\(stroke.id)")
        store.select([stroke.id])
    }

    // MARK: - v64 K10 (F1) canlandırma: zamana bağlı hareket ya da parametre tarama

    struct Anim: Equatable {
        var strokeId: String
        var playing = true
        var speed: Float = 1
        var loop = true
        var trace = false
        /// nil: zamana bağlı hareket; dolu: o parametre en küçük ile en büyük arasında gidip gelir.
        var sweep: String?
        var t: Double = 0
        var period: Double = 2
    }

    @Published private(set) var anim: Anim?
    private var timer: Timer?
    private var lastTick = Date()
    private var origin: (String, [String: String])?

    func canAnimate(_ stroke: Stroke?) -> Bool {
        guard let m = model(stroke) else { return false }
        return m.motionPeriod(m.values(raw(stroke))) != nil || !m.sweepable(m.values(raw(stroke))).isEmpty
    }

    func startAnim(sweep: String? = nil) {
        guard let stroke = selected(), let m = model(stroke) else { return }
        let v = m.values(raw(stroke))
        let motion = m.motionPeriod(v)
        let key = sweep ?? (motion == nil ? m.sweepable(v).first?.key : nil)
        if motion == nil && key == nil { return }
        let period = key != nil ? 4 : min(max(motion ?? 2, 0.3), 30)
        anim = Anim(strokeId: stroke.id, speed: anim?.speed ?? 1, trace: anim?.trace ?? false, sweep: key, period: period)
        frame()
        timer?.invalidate()
        lastTick = Date()
        timer = Timer.scheduledTimer(withTimeInterval: 1.0 / 30, repeats: true) { [weak self] _ in
            Task { @MainActor in self?.tick() }
        }
    }

    private func tick() {
        let now = Date()
        defer { lastTick = now }
        guard var a = anim, a.playing else { return }
        a.t += now.timeIntervalSince(lastTick) * Double(a.speed)
        if a.t >= a.period && !a.loop { a.t = a.period; a.playing = false }
        anim = a
        frame()
    }

    func togglePlay() { anim?.playing.toggle() }
    func setSpeed(_ s: Float) { anim?.speed = s }
    func toggleLoop() { anim?.loop.toggle() }
    func toggleTrace() { anim?.trace.toggle(); frame() }
    /// Zaman çubuğu: [fraction] 0…1 (bir tur içinde).
    func seek(_ fraction: Double) {
        guard var a = anim else { return }
        a.t = a.period * min(max(fraction, 0), 1); a.playing = false
        anim = a; frame()
    }
    func setSweep(_ key: String?) { startAnim(sweep: key) }

    /// v64 F7 şekillerin bu oturumdaki son canlandırma ayarı (sayfa GIF/MP4 olarak kaydedilirken kullanılır).
    private(set) var lastAnim: [String: Anim] = [:]

    /// Canlandırmayı durdurur; şekil eski haline döner.
    func stopAnim() {
        timer?.invalidate(); timer = nil
        if let a = anim { lastAnim[a.strokeId] = a; anim = nil; _ = store.endPreview() }
    }

    /// "Bu kareyi sabitle": o anki görünüm şekle yazılır (geri alınabilir).
    func freezeFrame() {
        guard let a = anim, let values = frameParams(a) else { return }
        stopAnim()
        guard let stroke = store.canvas?.strokes.first(where: { $0.id == a.strokeId }) else { return }
        commit(stroke, values)
    }

    private func frameParams(_ a: Anim) -> [String: String]? {
        guard let stroke = store.canvas?.strokes.first(where: { $0.id == a.strokeId }), let m = model(stroke) else { return nil }
        let base = (origin?.0 == a.strokeId ? origin?.1 : nil) ?? raw(stroke)
        var out = base
        if let key = a.sweep {
            guard let d = m.def(key) else { return nil }
            let phase = a.t.truncatingRemainder(dividingBy: a.period) / a.period
            let tri = phase < 0.5 ? phase * 2 : 2 - phase * 2
            let (lo, hi) = m.sweepRange(d, m.values(base))
            out[key] = ParamModel.store(lo + (hi - lo) * tri)
            return out
        }
        out[ParamValues.TIME] = ParamModel.store(a.t)
        if a.trace { out[ParamValues.TRACE] = "1" }
        return out
    }

    private func frame() {
        guard let a = anim else { return }
        if !store.inPreview, let c = store.canvas { origin = (a.strokeId, c.strokes.first { $0.id == a.strokeId }?.shape?.params ?? [:]) }
        guard let all = store.canvas?.strokes, let stroke = all.first(where: { $0.id == a.strokeId }),
              let params = frameParams(a), let next = rebuilt(stroke, params) else { return }
        store.previewStrokes(all.map { s in
            guard s.id == a.strokeId else { return s }
            var c = next; c.order = s.order; return c
        })
    }

    func handles(_ stroke: Stroke? = nil) -> [(String, P)] {
        guard let s = stroke ?? selected(), let model = model(s), let box = ShapeFactory.box(s) else { return [] }
        return model.unitHandles(raw(s)).map { h in (h.key, P(box.left + h.x * box.width, box.top + h.y * box.height)) }
    }

    func beginDrag(_ point: P, tolerance: Float) -> Bool {
        stopAnim() // v64 K10 değer değişince canlandırma biter
        dragKey = nil
        guard let stroke = selected(),
              let hit = handles(stroke).min(by: { ($0.1 - point).distance < ($1.1 - point).distance }),
              (hit.1 - point).distance <= tolerance * 2.2 else { return false }
        dragKey = hit.0
        dragBox = ShapeFactory.box(stroke)
        dragRaw = raw(stroke)
        return true
    }

    private func dragged(_ to: P) -> [String: String]? {
        guard let key = dragKey, let box = dragBox, let model = model() else { return nil }
        let ux = (to.x - box.left) / max(box.width, 1e-3), uy = (to.y - box.top) / max(box.height, 1e-3)
        return model.dragUnit(dragRaw, key, ux, uy)
    }

    func dragPreview(_ to: P) -> Stroke? {
        guard let stroke = selected(), let next = dragged(to) else { return nil }
        return rebuilt(stroke, next)
    }

    func endDrag(_ to: P) {
        let stroke = selected(), next = dragged(to)
        dragKey = nil
        if let stroke, let next { error = nil; commit(stroke, next) }
    }
}
