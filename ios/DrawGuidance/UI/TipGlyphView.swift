import SwiftUI

/// v59 madde 3 ve 7: fırçanın ucunu temsil eden küçük, saydam zeminli simge (`TipGlyphs.primitives`). Gren delikleri yalnız
/// simgenin kendi katmanında açılır (Android `TipGlyphIcon` ile aynı).
struct TipGlyphView: View {
    let glyph: TipGlyph
    var color: Color = .primary

    var body: some View {
        Canvas { ctx, size in
            let s = min(size.width, size.height)
            let ox = (size.width - s) / 2, oy = (size.height - s) / 2
            func pt(_ x: Float, _ y: Float) -> CGPoint { CGPoint(x: ox + CGFloat(x) * s, y: oy + CGFloat(y) * s) }
            ctx.drawLayer { layer in
                for prim in TipGlyphs.primitives(glyph) {
                    switch prim {
                    case let .ellipse(cx, cy, rx, ry, rotation, alpha, soft, shine):
                        let c = pt(cx, cy)
                        let w = max(CGFloat(rx) * s, 0.5), h = max(CGFloat(ry) * s, 0.5)
                        var l = layer
                        l.translateBy(x: c.x, y: c.y)
                        l.rotate(by: .degrees(Double(rotation)))
                        let rect = CGRect(x: -w, y: -h, width: 2 * w, height: 2 * h)
                        let col = color.opacity(Double(alpha))
                        if shine {
                            l.fill(Path(ellipseIn: rect), with: .radialGradient(
                                Gradient(colors: [Color.white.opacity(0.9 * Double(alpha)), col, Color.black.opacity(0.55 * Double(alpha))]),
                                center: CGPoint(x: -w * 0.35, y: -h * 0.35), startRadius: 0, endRadius: max(w, h) * 1.4))
                        } else if soft > 0.02 {
                            l.scaleBy(x: 1, y: h / w)
                            let stop = min(max(1 - Double(soft), 0), 0.98)
                            l.fill(Path(ellipseIn: CGRect(x: -w, y: -w, width: 2 * w, height: 2 * w)), with: .radialGradient(
                                Gradient(stops: [.init(color: col, location: 0), .init(color: col, location: stop), .init(color: col.opacity(0), location: 1)]),
                                center: .zero, startRadius: 0, endRadius: w))
                        } else {
                            l.fill(Path(ellipseIn: rect), with: .color(col))
                        }
                    case let .polygon(points, alpha, soft):
                        guard points.count >= 6 else { continue }
                        var path = Path()
                        path.move(to: pt(points[0], points[1]))
                        var i = 2
                        while i < points.count { path.addLine(to: pt(points[i], points[i + 1])); i += 2 }
                        path.closeSubpath()
                        var l = layer
                        if soft > 0.005 { l.addFilter(.blur(radius: max(CGFloat(soft) * s, 0.5))) }
                        l.fill(path, with: .color(color.opacity(Double(alpha))))
                    case let .line(x0, y0, x1, y1, width, alpha):
                        var path = Path(); path.move(to: pt(x0, y0)); path.addLine(to: pt(x1, y1))
                        var l = layer
                        let style = StrokeStyle(lineWidth: max(CGFloat(width) * s, 1), lineCap: .round)
                        if alpha <= 0 { l.blendMode = .destinationOut; l.stroke(path, with: .color(.black), style: style) }
                        else { l.stroke(path, with: .color(color.opacity(Double(alpha))), style: style) }
                    case let .ring(cx, cy, r, width, alpha):
                        let c = pt(cx, cy), rr = CGFloat(r) * s - CGFloat(width) * s / 2
                        layer.stroke(Path(ellipseIn: CGRect(x: c.x - rr, y: c.y - rr, width: 2 * rr, height: 2 * rr)),
                                     with: .color(color.opacity(Double(alpha))), lineWidth: CGFloat(width) * s)
                    case let .hole(cx, cy, r):
                        let c = pt(cx, cy), rr = max(CGFloat(r) * s, 0.6)
                        var l = layer
                        l.blendMode = .destinationOut
                        l.fill(Path(ellipseIn: CGRect(x: c.x - rr, y: c.y - rr, width: 2 * rr, height: 2 * rr)), with: .color(.black))
                    }
                }
            }
        }
        .accessibilityHidden(true)
    }
}

/// v59 madde 3: 2B fırçaların uç simgesi (Android `BrushTipGlyphs` ile aynı tablo).
enum BrushTipGlyphs {
    private static func g(_ kind: TipKind, _ hardness: Float = 1, _ size: Float = 0.85, grain: Float = 0, angle: Float = 0, aspect: Float = 1,
                          alpha: Float = 0.9, wet: Bool = false, metal: Bool = false) -> TipGlyph {
        TipGlyph(kind: kind, hardness: hardness, angle: angle, aspect: aspect, grain: grain, wetEdge: wet, metallic: metal, size: size, alpha: alpha)
    }

    static func of(_ type: BrushType) -> TipGlyph {
        switch type {
        case .PENCIL, .NOTE_PENCIL: return g(.ROUND, 0.9, 0.5, grain: 0.6)
        case .INK_PEN: return g(.ROUND, 1, 0.58)
        case .FINELINER, .NOTE_FINELINER: return g(.ROUND, 1, 0.34)
        case .CALLIGRAPHY: return g(.NIB, angle: 40)
        case .NOTE_FOUNTAIN: return g(.NIB, 1, 0.7, angle: 35)
        case .CHARCOAL: return g(.SQUARE, 0.7, 0.85, grain: 0.75, angle: 18, aspect: 0.75)
        case .MARKER: return g(.CHISEL, 0.95, angle: 30, alpha: 0.8)
        case .FLAT_BRUSH: return g(.FLAT, 0.9)
        case .HIGHLIGHTER, .NOTE_HIGHLIGHTER: return g(.CHISEL, 1, angle: 30, aspect: 0.5, alpha: 0.5)
        case .HARD_ROUND: return g(.ROUND, 1, 0.95)
        case .PASTEL: return g(.ROUND, 0.7, 0.85, grain: 0.5)
        case .SOFT_ROUND: return g(.ROUND, 0.05, 1)
        case .AIRBRUSH: return g(.SPRAY, 1, 0.95, alpha: 0.8)
        case .STAMP_STAR: return g(.STAR)
        case .STAMP_HEART: return g(.HEART)
        case .STAMP_LEAF, .TEXTURE_PLANT: return g(.LEAF)
        case .PATTERN_DOTS, .HALFTONE_DOTS, .PATTERN_CARPET, .PATTERN_WALLPAPER: return g(.GRID)
        case .PATTERN_ZIGZAG: return g(.ZIGZAG)
        case .PATTERN_HATCH: return g(.HATCH)
        case .TEXTURE_SPONGE, .FX_SPONGE: return g(.SPONGE)
        case .TEXTURE_SKIN: return g(.SPONGE, 0.6, alpha: 0.75)
        case .TEXTURE_CANVAS: return g(.SQUARE, 0.85, 0.8, grain: 0.45)
        case .TEXTURE_SPLATTER: return g(.SPLATTER)
        case .HALFTONE_LINES, .PATTERN_WOODPAINT, .TEXTURE_WOOD: return g(.LINES)
        case .NOTE_BALLPOINT: return g(.ROUND, 1, 0.4)
        case .NOTE_GEL: return g(.ROUND, 1, 0.5)
        case .NOTE_FELT: return g(.ROUND, 0.85, 0.7, alpha: 0.85)
        case .DOT_PEN: return g(.SPRAY, 1, 0.75)
        case .BRUSH_3D: return g(.ROUND, 1, 0.85, metal: true)
        case .INK_TRAIL, .DRIP_TRAIL: return g(.DRIP)
        case .PAINT_TRAIL, .OIL_PAINT, .TEXTURE_FUR: return g(.BRISTLE)
        case .TEXTURE_IRON: return g(.ROUND, 1, 0.85, grain: 0.35, metal: true)
        case .TEXTURE_METAL: return g(.ROUND, 1, 0.85, metal: true)
        case .ACRYLIC: return g(.FLAT, 0.85)
        case .CLOUD_SMOKE, .FX_MIXER: return g(.CLOUD)
        case .FX_BLUR: return g(.ROUND, 0, 1, alpha: 0.55)
        case .FX_SHARPEN: return g(.SPARK)
        case .FX_DODGE: return g(.ROUND, 0.3, 0.95, alpha: 0.35)
        case .FX_BURN: return g(.ROUND, 0.3, 0.95, alpha: 0.95)
        case .FX_CLONE: return g(.ROUND, 0.9, 0.9, wet: true)
        case .FX_HEAL: return g(.ROUND, 0.4, 0.9, wet: true)
        case .ERASER: return g(.ROUND, 1, 0.85, alpha: 0.35, wet: true)
        default: return g(.ROUND)
        }
    }
}
