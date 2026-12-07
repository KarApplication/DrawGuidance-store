import Foundation

/// v59 K23 ortak (iki taraflı) canlı yayının birleştirme kuralları (Android `CollabSync` ile aynı). Yayıncı tek doğruluk
/// kaynağı; ögeler kimlikle eşlenir; aynı ögeye aynı anda dokunulursa yayıncının son kabul ettiği kazanır; izleyen,
/// yayıncının son halinin üstünde onaylanmamış kendi değişikliklerini görür; geri al yalnız kişinin kendi değişikliğini
/// geri alır (karşıdan gelen fark geçmişteki her duruma uygulanır).
enum CollabSync {
    struct Edit: Equatable {
        let id: String
        let page: Int
        let diff: LiveDiff.Diff
    }

    static func merge(_ page: [Stroke], _ d: LiveDiff.Diff) -> [Stroke] {
        var plain = d
        plain.order = nil
        return LiveDiff.apply(page, plain)
    }

    static func rebase(_ hostPage: [Stroke], pending: [Edit], page: Int) -> [Stroke] {
        pending.filter { $0.page == page }.reduce(hostPage) { merge($0, $1.diff) }
    }

    /// [own]: öge kimliği → izleyenin son gönderdiği hali (`.some(nil)`: izleyen sildi).
    static func remoteOnly(_ d: LiveDiff.Diff, own: [String: Stroke?]) -> LiveDiff.Diff {
        LiveDiff.Diff(
            upserts: d.upserts.filter { s in
                guard let mine = own[s.id] else { return true }
                return mine != s
            },
            removed: d.removed.filter { id in
                guard let mine = own[id] else { return true }
                return mine != nil
            },
            order: nil
        )
    }

    static func transformPages(_ pages: [[Stroke]], page: Int, _ d: LiveDiff.Diff) -> [[Stroke]] {
        guard pages.indices.contains(page), !(d.upserts.isEmpty && d.removed.isEmpty) else { return pages }
        var out = pages
        out[page] = merge(pages[page], d)
        return out
    }

    static func remember(_ own: inout [String: Stroke?], _ d: LiveDiff.Diff) {
        for s in d.upserts { own[s.id] = .some(s) }
        for id in d.removed { own[id] = .some(nil) }
    }

    static let labelColors = ["#E53935", "#1E88E5", "#43A047", "#FB8C00", "#8E24AA", "#00ACC1", "#D81B60", "#6D4C41"]

    /// Kişi etiketinin rengi (Android ile aynı: UTF-16 birimleriyle 31 tabanlı özet).
    static func labelColor(_ name: String) -> String {
        var h: Int64 = 0
        for u in name.utf16 { h = (h &* 31 &+ Int64(u)) & 0x7FFF_FFFF }
        return labelColors[Int(h % Int64(labelColors.count))]
    }
}
