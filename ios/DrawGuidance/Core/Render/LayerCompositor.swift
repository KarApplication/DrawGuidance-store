import CoreGraphics
import Foundation

/// v56 katman birleştirme (Android `LayerCompositor` ile aynı kural). Opaklığı 1 ve modu Normal olan kırpmasız katmanlar
/// doğrudan çizilir; ötekiler saydamlık katmanında (`beginTransparencyLayer`, katmanın opaklığı ve `CGBlendMode`)
/// toplanır. Alttakine kırpma: katman, alttaki ilk kırpmasız katmanın ("taban") alfa'sıyla `destinationIn` maskelenir.
/// Alfa kilidi: kilitliyken çizilen çizgi (`BrushParams.alphaLocked`) `sourceAtop` ile çizilir (`StrokeRenderer`).
enum LayerCompositor {
    static func blendMode(_ b: LayerBlend) -> CGBlendMode {
        switch b {
        case .NORMAL: return .normal
        case .MULTIPLY: return .multiply
        case .SCREEN: return .screen
        case .OVERLAY: return .overlay
        case .DARKEN: return .darken
        case .LIGHTEN: return .lighten
        case .COLOR_DODGE: return .colorDodge
        case .COLOR_BURN: return .colorBurn
        case .HARD_LIGHT: return .hardLight
        case .SOFT_LIGHT: return .softLight
        case .DIFFERENCE: return .difference
        case .EXCLUSION: return .exclusion
        case .HUE: return .hue
        case .SATURATION: return .saturation
        case .COLOR: return .color
        case .LUMINOSITY: return .luminosity
        case .ADD: return .plusLighter
        }
    }

    static func needed(_ layers: [Layer]) -> Bool { LayerTree.effective(layers).contains { $0.composited } }

    /// v59 K14b: katmanlar ya da maske çizgileri birleştirme gerektiriyor mu.
    static func needed(_ layers: [Layer], _ strokes: [Stroke]) -> Bool { needed(layers) || strokes.contains(where: Layers.isMask) }

    /// Önbelleğe yalnız eklenen çizimleri çizmek doğru mu (eklenenlerin katmanı birleştirilmiyor ve kırpılan bir katmanın
    /// tabanı değil); değilse görüntü baştan üretilir.
    static func appendSafe(_ added: [Stroke], _ layers: [Layer], all: [Stroke] = []) -> Bool {
        // v59 K14b maske çizgisi ya da maskeli katmana eklenen çizim: görüntü baştan üretilir
        if added.contains(where: Layers.isMask) { return false }
        let masked = Layers.masked(all, layers)
        if !masked.isEmpty && added.contains(where: { masked.contains(Layers.of($0, layers)) }) { return false }
        if added.contains(where: { $0.params?.alphaLocked == true }) { return false }
        if !needed(layers) { return true }
        var unsafe = Set<String>()
        var base: Layer? = nil
        for (i, l) in layers.enumerated() {
            if l.clipToBelow && i > 0 {
                unsafe.insert(l.id)
                if let base { unsafe.insert(base.id) }
            } else {
                base = l
            }
            if l.composited { unsafe.insert(l.id) }
        }
        return !added.contains { unsafe.contains(Layers.of($0, layers)) }
    }

    /// Canlı (henüz önbellekte olmayan) çizginin katman görünümü: opaklık ve mod (kırpma önizlemede yok).
    static func withLayerLook(_ c: CGContext, _ layer: Layer?, _ body: () -> Void) {
        guard let layer, layer.opacity < 1 || layer.blend != .NORMAL else { body(); return }
        c.saveGState()
        c.setAlpha(CGFloat(min(max(layer.opacity, 0), 1)))
        c.setBlendMode(blendMode(layer.blend))
        c.beginTransparencyLayer(auxiliaryInfo: nil)
        body()
        c.endTransparencyLayer()
        c.restoreGState()
    }

    /// Çizimleri katman katman birleştirir; `plain` bir katmanın çizimlerini (silgi ve alfa kilidiyle) çizer.
    static func drawLayered(_ c: CGContext, _ strokes: [Stroke], _ layers0: [Layer], plain: ([Stroke]) -> Void) {
        // v64 K3 katman grubunun opaklığı alt katmanlarına geçer
        let layers = LayerTree.effective(layers0)
        if layers.isEmpty { plain(Layers.content(strokes)); return }
        var index: [String: Int] = [:]
        for (i, l) in layers.enumerated() { index[l.id] = i }
        var groups = Array(repeating: [Stroke](), count: layers.count)
        var masks = Array(repeating: [Stroke](), count: layers.count)
        for s in strokes {
            let i = index[Layers.of(s, layers)] ?? 0
            if Layers.isMask(s) { masks[i].append(s) } else { groups[i].append(s) }
        }
        var base = -1
        for (i, l) in layers.enumerated() {
            let clipped = l.clipToBelow && base >= 0
            if !clipped { base = i }
            let list = groups[i]
            if list.isEmpty { continue }
            let mask = l.maskOff ? [] : masks[i]
            if !clipped && mask.isEmpty && l.opacity >= 1 && l.blend == .NORMAL { plain(list); continue }
            c.saveGState()
            c.setAlpha(CGFloat(min(max(l.opacity, 0), 1)))
            c.setBlendMode(blendMode(l.blend))
            c.beginTransparencyLayer(auxiliaryInfo: nil)
            plain(list)
            if !mask.isEmpty { applyMask(c, mask, plain: plain) }
            if clipped {
                // Tabanın alfa'sı maske: taban boşsa (ya da gizliyse) kırpılan katman görünmez
                c.saveGState()
                c.setBlendMode(.destinationIn)
                c.beginTransparencyLayer(auxiliaryInfo: nil)
                plain(groups[base])
                if !layers[base].maskOff && !masks[base].isEmpty { applyMask(c, masks[base], plain: plain) }
                c.endTransparencyLayer()
                c.restoreGState()
            }
            c.endTransparencyLayer()
            c.restoreGState()
        }
    }

    /// v59 K14b katman maskesi (Android ile aynı kural): ara katmandaki içeriği maskenin alfa'sıyla (`destinationIn`)
    /// keser. Maske tamamen açık (beyaz) başlar; her maske çizgisi önce kendi alanını siler (`destinationOut`), sonra
    /// maske değeri kadar geri boyar: siyah gizler, beyaz gösterir, gri yarı saydam yapar, sonraki çizgi üstüne yazar.
    static func applyMask(_ c: CGContext, _ mask: [Stroke], plain: ([Stroke]) -> Void) {
        let area = c.boundingBoxOfClipPath.insetBy(dx: -2, dy: -2)
        c.saveGState()
        c.setBlendMode(.destinationIn)
        c.beginTransparencyLayer(auxiliaryInfo: nil)
        c.setFillColor(CGColor(gray: 1, alpha: 1))
        c.fill(area)
        for m in mask {
            let ink = Layers.maskInk(m)
            c.saveGState()
            c.setBlendMode(.destinationOut)
            c.beginTransparencyLayer(auxiliaryInfo: nil)
            plain([ink])
            c.endTransparencyLayer()
            c.restoreGState()
            let v = Layers.maskValue(m)
            if v > 0 {
                c.saveGState()
                c.setAlpha(CGFloat(v))
                c.beginTransparencyLayer(auxiliaryInfo: nil)
                plain([ink])
                c.endTransparencyLayer()
                c.restoreGState()
            }
        }
        c.endTransparencyLayer()
        c.restoreGState()
    }
}
