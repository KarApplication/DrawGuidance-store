import Foundation

/// v59 C4 3B katmanlarının grupları, kırpma ve katman maskeleri ile 2B'deki bütün karışım modları. Kotlin `Layers3` ile
/// aynı sonuç: önce bağımsız katmanlar (maske katmanı renk yazmadan kapsama bitini yazar; kırpma tabanı kendi bitini
/// yazar), sonra kırpılan ya da maskelenen katmanlar. Metal yalnız sabit karışımla yapılabilenleri çizer; `needsSoftware`
/// doğruysa yazılım çizici kullanılır.
enum Layers3 {
    struct Role: Equatable {
        var track: Int = 0
        var need: Int = 0
        var forbid: Int = 0
        var colorOff = false
        var dependent: Bool { need != 0 || forbid != 0 }
    }

    struct Plan {
        let firstLayer: String?
        let roles: [String: Role]
        var active: Bool { !roles.isEmpty }
        func of(_ layer: String?) -> Role { (layer ?? firstLayer).flatMap { roles[$0] } ?? Role() }
    }

    static func plan(_ model: Model3D) -> Plan {
        let L = model.layers
        if !L.contains(where: { $0.clip || $0.mask != nil || $0.isMask }) { return Plan(firstLayer: L.first?.id, roles: [:]) }
        var bits: [String: Int] = [:]
        var order: [String] = []
        func bitOf(_ id: String) -> Int {
            if let b = bits[id] { return b }
            let b = order.count >= 30 ? 0 : 1 << order.count
            bits[id] = b; order.append(id)
            return b
        }
        var roles: [String: Role] = [:]
        let content = L.filter { !$0.isGroup }
        for (i, l) in content.enumerated() {
            var need = 0, forbid = 0
            if l.clip && !l.isMask {
                if let base = content[0..<i].last(where: { !$0.clip && !$0.isMask }) { need = bitOf(base.id) }
            }
            for c in model.layerChain(l.id) {
                guard let mk = c.mask else { continue }
                if L.contains(where: { $0.id == mk && $0.isMask }) { forbid |= bitOf(mk) }
            }
            if need != 0 || forbid != 0 { roles[l.id] = Role(need: need, forbid: forbid) }
        }
        for l in content {
            guard let b = bits[l.id] ?? (l.isMask ? 0 : nil) else { continue }
            var r = roles[l.id] ?? Role()
            r.track = b; r.colorOff = l.isMask
            roles[l.id] = r
        }
        for l in content where l.isMask && roles[l.id] == nil { roles[l.id] = Role(colorOff: true) }
        return Plan(firstLayer: L.first?.id, roles: roles)
    }

    static func needsSoftware(_ model: Model3D) -> Bool {
        model.layers.contains { l in !l.isGroup && (l.clip || l.mask != nil || l.isMask) } ||
            model.layers.contains { l in !l.isGroup && !Layer3.gpuBlend(model.blendOf(l.id)) } ||
            // v59 C5 boya katmanları ve malzeme dokuları yalnız yazılımda
            model.parts.contains { p in p.visible && (!p.paintLayers.isEmpty || p.material.hasMaps || p.faceMaterials.values.contains { $0.hasMaps }) }
    }

    /// Kaynak `s` ile alt `d` (0..1, RGB) → karışmış renk (W3C formülleri; 2B'dekiyle aynı modlar).
    static func blend(_ mode: Int, _ sr: Float, _ sg: Float, _ sb: Float, _ dr: Float, _ dg: Float, _ db: Float) -> (Float, Float, Float) {
        switch mode {
        case Layer3.BLEND_HUE:
            let a = setSat(sr, sg, sb, sat(dr, dg, db)); return setLum(a.0, a.1, a.2, lum(dr, dg, db))
        case Layer3.BLEND_SATURATION:
            let a = setSat(dr, dg, db, sat(sr, sg, sb)); return setLum(a.0, a.1, a.2, lum(dr, dg, db))
        case Layer3.BLEND_COLOR: return setLum(sr, sg, sb, lum(dr, dg, db))
        case Layer3.BLEND_LUMINOSITY: return setLum(dr, dg, db, lum(sr, sg, sb))
        default: return (ch(mode, sr, dr), ch(mode, sg, dg), ch(mode, sb, db))
        }
    }

    static func ch(_ mode: Int, _ s: Float, _ d: Float) -> Float {
        switch mode {
        case Layer3.BLEND_MULTIPLY: return s * d
        case Layer3.BLEND_SCREEN: return s + d - s * d
        case Layer3.BLEND_ADD: return min(1, s + d)
        case Layer3.BLEND_OVERLAY: return hard(d, s)
        case Layer3.BLEND_DARKEN: return min(s, d)
        case Layer3.BLEND_LIGHTEN: return max(s, d)
        case Layer3.BLEND_COLOR_DODGE: return d <= 0 ? 0 : (s >= 1 ? 1 : min(1, d / (1 - s)))
        case Layer3.BLEND_COLOR_BURN: return d >= 1 ? 1 : (s <= 0 ? 0 : 1 - min(1, (1 - d) / s))
        case Layer3.BLEND_HARD_LIGHT: return hard(s, d)
        case Layer3.BLEND_SOFT_LIGHT:
            if s <= 0.5 { return d - (1 - 2 * s) * d * (1 - d) }
            let dd: Float = d <= 0.25 ? ((16 * d - 12) * d + 4) * d : d.squareRoot()
            return d + (2 * s - 1) * (dd - d)
        case Layer3.BLEND_DIFFERENCE: return abs(s - d)
        case Layer3.BLEND_EXCLUSION: return s + d - 2 * s * d
        default: return s
        }
    }

    private static func hard(_ s: Float, _ d: Float) -> Float { if s <= 0.5 { return d * 2 * s }; let t = 2 * s - 1; return d + t - d * t }

    static func lum(_ r: Float, _ g: Float, _ b: Float) -> Float { 0.3 * r + 0.59 * g + 0.11 * b }
    static func sat(_ r: Float, _ g: Float, _ b: Float) -> Float { max(r, max(g, b)) - min(r, min(g, b)) }

    static func setLum(_ r: Float, _ g: Float, _ b: Float, _ l: Float) -> (Float, Float, Float) {
        let d = l - lum(r, g, b)
        var cr = r + d, cg = g + d, cb = b + d
        let ll = lum(cr, cg, cb)
        let n = min(cr, min(cg, cb)), x = max(cr, max(cg, cb))
        if n < 0 { let k = ll / max(ll - n, 1e-6); cr = ll + (cr - ll) * k; cg = ll + (cg - ll) * k; cb = ll + (cb - ll) * k }
        if x > 1 { let k = (1 - ll) / max(x - ll, 1e-6); cr = ll + (cr - ll) * k; cg = ll + (cg - ll) * k; cb = ll + (cb - ll) * k }
        return (cr.coerceIn(0, 1), cg.coerceIn(0, 1), cb.coerceIn(0, 1))
    }

    static func setSat(_ r: Float, _ g: Float, _ b: Float, _ s: Float) -> (Float, Float, Float) {
        let mx = max(r, max(g, b)), mn = min(r, min(g, b))
        let range = mx - mn
        func f(_ c: Float) -> Float { range <= 1e-6 ? 0 : (c == mx ? s : (c == mn ? 0 : (c - mn) * s / range)) }
        return (f(r), f(g), f(b))
    }

    /// Karışım modlu katmanın gölgesi: ışık gibi modlar gölge düşürmez, Çarp ve Normal tam, ötekiler yarım.
    static func shadowFactor(_ mode: Int, _ opacity: Float) -> Float {
        let k: Float
        switch mode {
        case Layer3.BLEND_NORMAL, Layer3.BLEND_MULTIPLY, Layer3.BLEND_DARKEN, Layer3.BLEND_COLOR_BURN: k = 1
        case Layer3.BLEND_SCREEN, Layer3.BLEND_ADD, Layer3.BLEND_LIGHTEN, Layer3.BLEND_COLOR_DODGE: k = 0
        default: k = 0.5
        }
        return k * opacity.coerceIn(0, 1)
    }
}
