import CoreGraphics
import CoreText
import Foundation

/// v64 yer tutucu (Android `MissingRenderer`): bu sürümde olmayan elemanın yerinde kesik çizgili kutu ve ortasında soru
/// işareti. Eleman seçilip taşınabilir, silinebilir; özgün bilgisi kayıtta kalır.
enum MissingRenderer {
    static func draw(_ c: CGContext, _ s: Stroke) {
        guard let b = Compat.box(s) else { return }
        let l = CGFloat(b.l), t = CGFloat(b.t), r = CGFloat(b.r), bt = CGFloat(b.b)
        drawBox(c, [CGPoint(x: l, y: t), CGPoint(x: r, y: t), CGPoint(x: r, y: bt), CGPoint(x: l, y: bt)])
    }

    /// Dört köşe (sol üstten saat yönünde): döndürülmüş resmin yeri de kendi açısıyla gösterilir.
    static func drawBox(_ c: CGContext, _ q: [CGPoint]) {
        guard q.count == 4 else { return }
        let side = min(hypot(q[1].x - q[0].x, q[1].y - q[0].y), hypot(q[3].x - q[0].x, q[3].y - q[0].y))
        guard side > 0, side.isFinite else { return }
        let line = min(max(side * 0.02, 1), 6)
        let path = CGMutablePath()
        path.addLines(between: q); path.closeSubpath()
        c.saveGState()
        defer { c.restoreGState() }
        c.setFillColor(CGColor(srgbRed: 90 / 255, green: 100 / 255, blue: 120 / 255, alpha: 0.11))
        c.addPath(path); c.fillPath()
        let ink = CGColor(srgbRed: 110 / 255, green: 120 / 255, blue: 140 / 255, alpha: 0.78)
        c.setStrokeColor(ink); c.setLineWidth(line); c.setLineDash(phase: 0, lengths: [line * 4, line * 3])
        c.addPath(path); c.strokePath()
        // Soru işareti yol olarak çizilir (bağlam y aşağı)
        let font = CTFontCreateWithName("Helvetica" as CFString, side * 0.45, nil)
        var ch: UniChar = 63, glyph: CGGlyph = 0
        guard CTFontGetGlyphsForCharacters(font, &ch, &glyph, 1), let mark = CTFontCreatePathForGlyph(font, glyph, nil) else { return }
        let m = mark.boundingBoxOfPath
        c.translateBy(x: (q[0].x + q[2].x) / 2, y: (q[0].y + q[2].y) / 2)
        c.scaleBy(x: 1, y: -1)
        c.translateBy(x: -m.midX, y: -m.midY)
        c.setFillColor(ink); c.addPath(mark); c.fillPath()
    }
}
