import CoreGraphics
import Foundation

/// v59 K14e 2B çift fırça çizimi (Android `DualRenderer`): iz saydamlık katmanında çizilir, ikinci ucun damgaları
/// ayrı bir `destinationIn` katmanında birleşip izi çarpar.
enum DualRenderer {
    static func dualOf(_ stroke: Stroke) -> DualBrush? {
        guard let d = stroke.params?.dual, !stroke.points.isEmpty, !stroke.brushType.isObject else { return nil }
        return d
    }

    static func withDual(_ c: CGContext, _ stroke: Stroke, _ dual: DualBrush, _ body: () -> Void) {
        c.saveGState()
        c.beginTransparencyLayer(auxiliaryInfo: nil)
        body()
        applyMask(c, stroke.points, stroke.sizePx, dual, DualBrush.seedOf(stroke.id))
        c.endTransparencyLayer()
        c.restoreGState()
    }

    /// Açık saydamlık katmanının içeriğini damgalarla çarpar (canlı izde de kullanılır).
    static func applyMask(_ c: CGContext, _ points: [StrokePoint], _ sizePx: Float, _ dual: DualBrush, _ seed: Int32) {
        c.saveGState()
        c.setBlendMode(.destinationIn)
        c.beginTransparencyLayer(auxiliaryInfo: nil)
        c.setBlendMode(.normal)
        c.setFillColor(CGColor(red: 1, green: 1, blue: 1, alpha: 1))
        for st in DualBrush.stamps(points, sizePx, dual, seed) {
            if dual.shape == .SQUARE {
                c.saveGState()
                c.translateBy(x: CGFloat(st.x), y: CGFloat(st.y))
                c.rotate(by: CGFloat(st.angle) * .pi / 180)
                c.fill(CGRect(x: -CGFloat(st.r), y: -CGFloat(st.r), width: CGFloat(st.r * 2), height: CGFloat(st.r * 2)))
                c.restoreGState()
            } else {
                for k in DualBrush.circles(st, dual.shape) {
                    c.fillEllipse(in: CGRect(x: CGFloat(k[0] - k[2]), y: CGFloat(k[1] - k[2]), width: CGFloat(k[2] * 2), height: CGFloat(k[2] * 2)))
                }
            }
        }
        c.endTransparencyLayer()
        c.restoreGState()
    }
}
