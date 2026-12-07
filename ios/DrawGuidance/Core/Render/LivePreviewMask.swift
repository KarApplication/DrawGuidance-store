import CoreGraphics

/// v58 A1.2 seçim alanı varken çizilmekte olan çizginin önizlemesi alanla kırpılır (Android `LivePreviewMask`). Kaydedilen
/// çizgi zaten alanla kırpılıyordu (`V56Selection.applyArea`). Önizleme tuval koordinatında çizilir; ters seçimde alanın
/// dışı kalır (çift-tek kuralı). Yumuşatma önizlemede uygulanmaz.
enum LivePreviewMask {
    struct Mask {
        let path: CGPath
        let evenOdd: Bool
    }

    /// Kırpma yolu ya da nil (alan yok, kırpma maskesi ya da 3 noktadan az).
    static func mask(_ area: ClipMask?, canvasWidth: Int, canvasHeight: Int) -> Mask? {
        guard let a = area, a.source == nil, a.points.count >= 3 else { return nil }
        let poly = StrokeRenderer.polygon(a.points)
        if !a.inverted { return Mask(path: poly, evenOdd: false) }
        let pad = CGFloat(max(canvasWidth, canvasHeight, 1)) * 4
        let p = CGMutablePath()
        p.addRect(CGRect(x: -pad, y: -pad, width: CGFloat(canvasWidth) + 2 * pad, height: CGFloat(canvasHeight) + 2 * pad))
        p.addPath(poly)
        return Mask(path: p, evenOdd: true)
    }

    /// [block] kırpılmış bağlamda çizer (maske yoksa doğrudan).
    static func draw(_ g: CGContext, _ mask: Mask?, _ block: () -> Void) {
        guard let m = mask else { block(); return }
        g.saveGState()
        g.addPath(m.path)
        g.clip(using: m.evenOdd ? .evenOdd : .winding)
        block()
        g.restoreGState()
    }
}
