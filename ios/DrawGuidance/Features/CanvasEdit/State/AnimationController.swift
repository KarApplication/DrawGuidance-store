import Foundation

/// v59 K14d animasyon yardımcısı (Android `AnimationController`): açık/kapalı, oturumluk ayarlar, oynatma ve GIF/MP4
/// dışa aktarma. Kareler açık sayfanın katmanlarıdır; etkin kare etkin katmandır. Oynatma katmanları değiştirmez.
@MainActor
final class AnimationController: ObservableObject {
    private let store: EditorStore
    private let images: ImagesRepository?
    private let layerOps: LayerController

    init(_ store: EditorStore, images: ImagesRepository?, layers: LayerController) {
        self.store = store; self.images = images; self.layerOps = layers
    }

    @Published private(set) var enabled = false
    @Published private(set) var settings = AnimationAssist.Settings()
    /// Oynatılırken gösterilen kare (nil: oynatılmıyor).
    @Published private(set) var playFrame: Int? = nil
    private var playTask: Task<Void, Never>?

    private func layers() -> [Layer] { store.canvas?.layers ?? [Layer.Default] }

    func setEnabled(_ on: Bool) {
        if !on { stop() }
        enabled = on
    }

    func toggle() { setEnabled(!enabled) }

    func update(_ s: AnimationAssist.Settings) { settings = s.normalized() }

    var frameCount: Int { AnimationAssist.frameIndices(layers().count, settings).count }

    var currentFrame: Int { AnimationAssist.frameOf(layers(), store.activeLayer, settings) }

    /// Ekranda gösterilecek katmanlar (kapalıyken aynı liste).
    func displayLayers(_ layers: [Layer], active: String?, playing: Int?) -> [Layer] {
        guard enabled else { return layers }
        let frame = playing ?? AnimationAssist.frameOf(layers, active, settings)
        return AnimationAssist.displayLayers(layers, frame, settings, onion: playing == nil)
    }

    func select(_ index: Int) {
        let ls = layers()
        let frames = AnimationAssist.frameIndices(ls.count, settings)
        guard index >= 0, index < frames.count else { return }
        layerOps.setActive(ls[frames[index]].id)
    }

    func step(_ delta: Int) {
        let n = frameCount
        guard n > 0 else { return }
        select(((currentFrame + delta) % n + n) % n)
    }

    @discardableResult func addFrame(_ prefix: String) -> String { stop(); return layerOps.addFrame(prefix) }

    @discardableResult func duplicateFrame() -> String? { stop(); return layerOps.duplicate(store.activeLayer) }

    var playing: Bool { playTask != nil }

    func play() {
        guard playTask == nil, frameCount >= 2 else { return }
        let start = AnimationAssist.sequence(frameCount, settings.loop).firstIndex(of: currentFrame) ?? 0
        playTask = Task { [weak self] in
            var tick = 0
            while !Task.isCancelled {
                guard let self else { return }
                let s = self.settings
                let count = self.frameCount
                if count < 2 { break }
                self.playFrame = AnimationAssist.playFrame(start + tick, count, s.loop)
                if AnimationAssist.finished(start + tick, count, s.loop) { break }
                try? await Task.sleep(nanoseconds: UInt64(1_000_000_000 / min(max(s.fps, AnimationAssist.MIN_FPS), AnimationAssist.MAX_FPS)))
                tick += 1
            }
            self?.playFrame = nil
            self?.playTask = nil
        }
    }

    func stop() {
        playTask?.cancel()
        playTask = nil
        playFrame = nil
    }

    func togglePlay() { if playing { stop() } else { play() } }

    // MARK: Dışa aktarma

    @Published private(set) var export: V40ExportController.TimeLapseState = .idle
    private final class Flag: @unchecked Sendable { var on = false }
    private var cancelFlag = Flag()

    func exportAnimation(_ format: TimeLapse.Format, maxSide: Int, fileName: String, target: SaveTarget = .defaultLocation, photos: Bool = false) {
        guard let current = store.canvas, let images, frameCount > 0 else { return }
        if case .exporting = export { return }
        let flag = Flag()
        cancelFlag = flag
        export = .exporting(0)
        let s = settings
        Task {
            let url: URL? = await Task.detached(priority: .userInitiated) { () -> URL? in
                var lastShown = -1
                return images.exportAnimation(current, s, format, maxSide, fileName, progress: { p in
                    let pct = Int(p * 100)
                    if pct != lastShown {
                        lastShown = pct
                        Task { @MainActor [weak self] in if case .exporting = self?.export { self?.export = .exporting(p) } }
                    }
                }, cancelled: { flag.on })
            }.value
            guard let url else {
                export = flag.on ? .cancelled : .failed
                if !flag.on { AppLog.e("Animation", "Animasyon yazılamadı", nil) }
                return
            }
            let size = TimeLapse.size(current.width, current.height, TimeLapse.Options(format: format, maxSide: maxSide))
            export = await images.saveMedia(url, current, format: format, width: size.0, height: size.1, target: target, photos: photos).map { .done($0) } ?? .failed
        }
    }

    func cancelExport() { cancelFlag.on = true }

    func dismissExport() { if case .exporting = export { return }; export = .idle }
}
