import Foundation

/// v64 K3 katman hiyerarşisi (Android `LayerTree.kt` ile aynı kurallar): grubun alt katmanları listede grubun hemen
/// altında art arda durur (`[alt1, alt2, …, grup]`); grup çizim taşımaz, görünürlüğü, kilidi ve opaklığı alt katmanlara geçer.
enum LayerTree {
    static func hasTree(_ layers: [Layer]) -> Bool { layers.contains { $0.parentId != nil || $0.group } }

    static func effective(_ layers: [Layer]) -> [Layer] {
        if !layers.contains(where: { $0.parentId != nil }) { return layers }
        let byId = Dictionary(layers.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        return layers.map { l in
            var visible = l.visible, locked = l.locked, opacity = l.opacity
            var p = l.parentId.flatMap { byId[$0] }
            var guardN = 0
            while let q = p, guardN < 64 {
                visible = visible && q.visible; locked = locked || q.locked; opacity *= q.opacity
                p = q.parentId.flatMap { byId[$0] }; guardN += 1
            }
            if visible == l.visible && locked == l.locked && opacity == l.opacity { return l }
            var o = l; o.visible = visible; o.locked = locked; o.opacity = opacity
            return o
        }
    }

    static func depth(_ layers: [Layer], _ id: String) -> Int {
        let byId = Dictionary(layers.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        var d = 0
        var p = byId[id]?.parentId.flatMap { byId[$0] }
        while let q = p, d < 64 { d += 1; p = q.parentId.flatMap { byId[$0] } }
        return d
    }

    static func isUnder(_ layers: [Layer], _ id: String, _ ancestor: String) -> Bool {
        let byId = Dictionary(layers.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        var p = byId[id]?.parentId
        var guardN = 0
        while let q = p, guardN < 64 { if q == ancestor { return true }; p = byId[q]?.parentId; guardN += 1 }
        return false
    }

    static func folded(_ layers: [Layer], _ id: String) -> Bool {
        let byId = Dictionary(layers.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
        var p = byId[id]?.parentId.flatMap { byId[$0] }
        var guardN = 0
        while let q = p, guardN < 64 { if q.collapsed { return true }; p = q.parentId.flatMap { byId[$0] }; guardN += 1 }
        return false
    }

    /// Katmanın bloğu (kendisi ve alt katmanları); son dizin katmanın kendisi.
    static func block(_ layers: [Layer], _ id: String) -> ClosedRange<Int>? {
        guard let top = layers.firstIndex(where: { $0.id == id }) else { return nil }
        var start = top
        while start - 1 >= 0 && isUnder(layers, layers[start - 1].id, id) { start -= 1 }
        return start...top
    }

    static func drawable(_ layers: [Layer], _ id: String) -> String? {
        guard let l = layers.first(where: { $0.id == id }) else { return nil }
        if !l.group { return l.id }
        guard let b = block(layers, id) else { return nil }
        return b.reversed().map { layers[$0] }.first { !$0.group }?.id
    }

    static func group(_ layers: [Layer], _ id: String, _ groupId: String, _ name: String) -> [Layer] {
        guard let b = block(layers, id) else { return layers }
        var out = layers
        let l = layers[b.upperBound]
        out[b.upperBound].parentId = groupId
        out.insert(Layer(id: groupId, name: name, parentId: l.parentId, group: true), at: b.upperBound + 1)
        return out
    }

    static func ungroup(_ layers: [Layer], _ groupId: String) -> [Layer] {
        guard let g = layers.first(where: { $0.id == groupId && $0.group }) else { return layers }
        return layers.filter { $0.id != groupId }.map { l in var o = l; if o.parentId == groupId { o.parentId = g.parentId }; return o }
    }

    static func leave(_ layers: [Layer], _ id: String) -> [Layer] {
        guard let l = layers.first(where: { $0.id == id }), let parent = layers.first(where: { $0.id == l.parentId }),
              let b = block(layers, id) else { return layers }
        let moved = layers[b].map { x -> Layer in var o = x; if o.id == id { o.parentId = parent.parentId }; return o }
        var rest = layers.enumerated().filter { !b.contains($0.offset) }.map(\.element)
        let at = (rest.firstIndex { $0.id == parent.id } ?? rest.count - 1) + 1
        rest.insert(contentsOf: moved, at: at)
        return rest
    }

    static func enter(_ layers: [Layer], _ id: String, up: Bool) -> [Layer]? {
        guard let l = layers.first(where: { $0.id == id }), let b = block(layers, id) else { return nil }
        var target: Layer?
        if up {
            var j = b.upperBound + 1
            while j < layers.count {
                let c = layers[j]
                if c.parentId == l.parentId { if block(layers, c.id)?.lowerBound == b.upperBound + 1 { target = c }; break }
                j += 1
            }
        } else if b.lowerBound - 1 >= 0, layers[b.lowerBound - 1].parentId == l.parentId {
            target = layers[b.lowerBound - 1]
        }
        guard let t = target, t.group else { return nil }
        let moved = layers[b].map { x -> Layer in var o = x; if o.id == id { o.parentId = t.id }; return o }
        var rest = layers.enumerated().filter { !b.contains($0.offset) }.map(\.element)
        let at = rest.firstIndex { $0.id == t.id } ?? rest.count
        rest.insert(contentsOf: moved, at: at)
        return rest
    }

    static func move(_ layers: [Layer], _ id: String, _ direction: Int) -> [Layer]? {
        guard let l = layers.first(where: { $0.id == id }), let b = block(layers, id) else { return nil }
        if direction > 0 {
            var j = b.upperBound + 1
            while j < layers.count && layers[j].parentId != l.parentId { j += 1 }
            guard j < layers.count, let nb = block(layers, layers[j].id), nb.lowerBound == b.upperBound + 1 else { return nil }
            return Array(layers[..<b.lowerBound]) + Array(layers[nb]) + Array(layers[b]) + Array(layers[(nb.upperBound + 1)...])
        }
        guard b.lowerBound - 1 >= 0 else { return nil }
        let below = layers[b.lowerBound - 1]
        guard below.parentId == l.parentId, let nb = block(layers, below.id) else { return nil }
        return Array(layers[..<nb.lowerBound]) + Array(layers[b]) + Array(layers[nb]) + Array(layers[(b.upperBound + 1)...])
    }

    static func subtree(_ layers: [Layer], _ id: String) -> Set<String> {
        guard let b = block(layers, id) else { return [] }
        return Set(layers[b].map(\.id))
    }
}
