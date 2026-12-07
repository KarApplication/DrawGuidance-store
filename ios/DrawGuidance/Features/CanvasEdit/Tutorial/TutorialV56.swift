import Foundation

/// v56 yenilik eğitimi (Android `TutorialV56`): hızlı fırça seçici (resim ve basit resim), kement dolgu, seçimle boyama
/// ve katman karışım modları. Not alma ve çocuk modunda yok.
@MainActor
enum TutorialV56 {
    static let INK = "#263238", SKY = "#4FC3F7", SUN = "#FFB300", LEAF = "#43A047", SHADOW = "#7E57C2"
    static let QUICK_BRUSH = "quick_brush"
    static let LASSO_FILL = "select_lasso_fill"
    static let LASSO_SELECT = "select_lasso"

    nonisolated static func ellipse(_ c: P, _ rx: Float, _ ry: Float, n: Int = 48) -> [P] {
        (0...n).map { i in let a = 2 * Float.pi * Float(i) / Float(n); return P(c.x + rx * cos(a), c.y + ry * sin(a)) }
    }

    nonisolated static func blob(_ c: P, _ r: Float, _ seed: Int, n: Int = 40) -> [P] {
        (0...n).map { i in
            let a = 2 * Float.pi * Float(i) / Float(n)
            let k = 1 + 0.16 * sin(a * 3 + Float(seed)) + 0.07 * cos(a * 5 + Float(seed * 2))
            return P(c.x + r * k * cos(a), c.y + r * k * sin(a))
        }
    }

    nonisolated static func hatch(_ poly: [P], _ step: Float, _ overshoot: Float) -> [[P]] {
        let top = poly.map(\.y).min()!, bottom = poly.map(\.y).max()!
        let left = poly.map(\.x).min()! - overshoot, right = poly.map(\.x).max()! + overshoot
        var out: [[P]] = []
        var y = top + step / 2, flip = false
        while y < bottom {
            out.append(flip ? [P(right, y), P(left, y + step * 0.3)] : [P(left, y), P(right, y + step * 0.3)])
            y += step; flip.toggle()
        }
        return out
    }

    private static func lasso(_ d: TutorialDemo, _ path: [P]) async {
        if d.fast { return }
        let frames = 26
        for f in 1...frames {
            if d.fast { break }
            let n = min(max(path.count * f / frames, 2), path.count)
            let pts = path[0..<n].map { StrokePoint($0.x, $0.y) }
            let s = Stroke(id: UUID().uuidString, points: pts, colorHex: "#1E88E5", brushType: .FINELINER, sizePx: d.u * 0.003, opacity: 0.9, order: 0)
            d.live(TutorialLive(strokes: [s], pointer: path[n - 1], pressed: true))
            await d.pause(TutorialDemo.FRAME_MS)
        }
        d.live(TutorialLive())
    }

    private static func steps(quick: Bool, simple: Bool) -> [TutorialStep] {
        var out: [TutorialStep] = []
        if quick {
            out.append(TutorialStep(QUICK_BRUSH, "v56_tut_quick_t", "v56_tut_quick_b", mode: simple ? nil : .DRAW) { d in
                await d.tapAnchor(QUICK_BRUSH)
                let y0 = d.h * 0.18
                let items: [(BrushType, String)] = [(.PENCIL, INK), (.MARKER, SKY), (.SOFT_ROUND, SUN)]
                for (i, item) in items.enumerated() {
                    let y = y0 + Float(i) * d.u * 0.09
                    let path = TutorialArt.smooth((0...6).map { k in P(d.w * 0.12 + Float(k) * d.w * 0.12, y + (k % 2 == 0 ? 0 : d.u * 0.025)) })
                    await d.stroke(path, item.0, item.1, d.u * (item.0 == .PENCIL ? 0.006 : 0.018), opacity: item.0 == .SOFT_ROUND ? 0.7 : 1)
                    if i < 2 { await d.tapAnchor(QUICK_BRUSH) }
                }
            })
        }
        out.append(TutorialStep(LASSO_FILL, "v56_tut_lasso_t", "v56_tut_lasso_b", mode: .SELECT) { d in
            await d.tapAnchor(LASSO_FILL)
            for (path, col) in [(blob(d.p(0.3, 0.6), d.u * 0.13, 1), LEAF), (blob(d.p(0.62, 0.62), d.u * 0.1, 4), SKY)] {
                await lasso(d, path)
                let fill = V56Selection.lassoFill(id: UUID().uuidString, path.map { StrokePoint($0.x, $0.y) }, colorHex: col, opacity: 0.95, order: 0)
                d.host.commitElements([fill])
                await d.stroke(path, .INK_PEN, INK, d.u * 0.004, speed: 2, taper: false)
            }
        })
        out.append(TutorialStep(LASSO_SELECT, "v56_tut_area_t", "v56_tut_area_b", mode: .SELECT) { d in
            await d.tapAnchor(LASSO_SELECT)
            let area = ellipse(d.p(0.5, 0.32), d.u * 0.2, d.u * 0.13)
            await lasso(d, area)
            let mask = ClipMask(points: area.map { StrokePoint($0.x, $0.y) })
            d.mode(.DRAW)
            for (i, l) in hatch(area, d.u * 0.045, d.u * 0.08).enumerated() {
                let s = await d.stroke(l, .MARKER, i % 2 == 0 ? SUN : "#FB8C00", d.u * 0.04, speed: 2.6, taper: false)
                d.host.mutate { list in list.map { var c = $0; if c.id == s.id { c.mask = mask }; return c } }
            }
            await d.stroke(area, .INK_PEN, INK, d.u * 0.004, speed: 2, taper: false)
        })
        out.append(TutorialStep(TutorialAnchor.LAYERS, "v56_tut_blend_t", "v56_tut_blend_b", mode: simple ? nil : .DRAW) { d in
            await d.tapAnchor(TutorialAnchor.LAYERS)
            if d.host.tutorialCanvas()?.strokes.isEmpty ?? true {
                d.host.commitElements([V56Selection.lassoFill(id: UUID().uuidString, blob(d.p(0.4, 0.55), d.u * 0.16, 2).map { StrokePoint($0.x, $0.y) },
                                                              colorHex: LEAF, opacity: 1, order: 0)])
            }
            guard let layer = d.host.demoLayer(.MULTIPLY) else { return }
            await d.pause(400)
            let shadow = blob(d.p(0.48, 0.62), d.u * 0.17, 7)
            let s = await d.stroke(TutorialArt.smooth(shadow, samples: 2), .MARKER, SHADOW, d.u * 0.06, opacity: 0.75, speed: 1.4)
            d.host.mutate { list in list.map { var c = $0; if c.id == s.id { c.layerId = layer }; return c } }
            d.host.commitElements([V56Selection.lassoFill(id: UUID().uuidString, shadow.map { StrokePoint($0.x, $0.y) }, colorHex: SHADOW, opacity: 0.55,
                                                          order: 0, layerId: layer)])
            await d.pause(500)
        })
        return out
    }

    private static var cache: [String: TutorialGroup] = [:]

    private static func group(_ kind: CanvasKind, quick: Bool, simple: Bool) -> TutorialGroup {
        let id = "v56_new_\(String(describing: kind).lowercased())"
        if let g = cache[id] { return g }
        let g = TutorialGroup(id: id, kind: kind, title: "v56_tut_title", summary: "v56_tut_summary",
                              icon: "sparkles", ai: false, steps: steps(quick: quick, simple: simple))
        cache[id] = g
        return g
    }

    /// Türün v56 yenilik grubu (not alma ve çocukta yok).
    static func forKind(_ kind: CanvasKind) -> TutorialGroup? {
        switch kind {
        case .ART: return group(kind, quick: true, simple: false)
        case .COMIC: return group(kind, quick: false, simple: false)
        case .SIMPLE_ART: return group(kind, quick: true, simple: true)
        default: return nil
        }
    }
}
