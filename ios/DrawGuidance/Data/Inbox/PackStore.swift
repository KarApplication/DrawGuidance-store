import Foundation

/// v58 A2 sunucudan gelen içerik paketlerinin cihazdaki yeri (Android `PackStore`): `packs/<mod>/<paket>/`
/// (ör. `packs/comic/uzay/`). Her paket klasöründe `manifest.json` ve pencere başına alt klasörlerde resimler bulunur.
///
/// - İndirme önce geçici klasöre (`staging`) yapılır; paket tamamen inince tek adımda modun klasörüne taşınır
///   (`install`). Yarıda kalırsa geçici klasör silinir (`discard`): yarım paket hiçbir pencerede görünmez.
/// - Yeni sürüm gelince eski sürümün klasörü yenisiyle değiştirilir.
/// - Uygulamayla gelen içerik "taban paket" sayılır (`BASE`): sunucuya kurulu bildirilir, yeniden inmez.
final class PackStore {
    struct Item: Codable, Equatable {
        let id: String
        let window: String
        let title: String
        var category: String?
        let file: String
        var w: Int = 0
        var h: Int = 0
    }

    struct Manifest: Codable, Equatable {
        let id: String
        let name: String
        let mode: String
        let version: Int
        let items: [Item]
    }

    struct Pack: Equatable {
        let manifest: Manifest
        let dir: URL
        var id: String { manifest.id }
        var mode: String { manifest.mode }
        func file(_ item: Item) -> URL { dir.appendingPathComponent(item.file) }
        func items(_ window: String) -> [Item] { manifest.items.filter { $0.window == window } }
    }

    static let MANIFEST = "manifest.json"
    static let STAGING = ".staging"
    /// Uygulamayla gelen taban paketler (sunucudaki `base-*` paketleriyle aynı kimlik ve sürüm).
    static let BASE: [(id: String, version: Int)] = [("base-comic", 1), ("base-notes", 1), ("base-art", 1)]

    let root: URL
    private let lock = NSLock()
    private var _packs: [Pack] = []
    /// Kurulum ya da yeniden okumadan sonra (ör. çizgi roman kataloğuna eklemek için).
    var onChange: (([Pack]) -> Void)?

    init(root: URL) {
        self.root = root
        reload()
    }

    var packs: [Pack] { lock.lock(); defer { lock.unlock() }; return _packs }

    func reload() {
        let fm = FileManager.default
        var out: [Pack] = []
        let modes = (try? fm.contentsOfDirectory(at: root, includingPropertiesForKeys: [.isDirectoryKey])) ?? []
        for modeDir in modes where !modeDir.lastPathComponent.hasPrefix(".") && Self.isDir(modeDir) {
            let dirs = (try? fm.contentsOfDirectory(at: modeDir, includingPropertiesForKeys: [.isDirectoryKey])) ?? []
            for dir in dirs where !dir.lastPathComponent.hasPrefix(".") && Self.isDir(dir) {
                guard let d = try? Data(contentsOf: dir.appendingPathComponent(Self.MANIFEST)),
                      let m = try? JSONDecoder().decode(Manifest.self, from: d) else { continue }
                out.append(Pack(manifest: m, dir: dir))
            }
        }
        out.sort { $0.manifest.name.lowercased() < $1.manifest.name.lowercased() }
        lock.lock(); _packs = out; lock.unlock()
        onChange?(out)
    }

    func forMode(_ mode: String) -> [Pack] { packs.filter { $0.mode.caseInsensitiveCompare(mode) == .orderedSame } }

    /// Sunucuya bildirilecek kurulu paketler (taban paketler dahil).
    func installed() -> [InstalledPackageDto] {
        Self.BASE.map { InstalledPackageDto(id: $0.id, version: $0.version) } + packs.map { InstalledPackageDto(id: $0.id, version: $0.manifest.version) }
    }

    func version(_ id: String) -> Int {
        Self.BASE.first { $0.id == id }?.version ?? packs.first { $0.id == id }?.manifest.version ?? 0
    }

    /// İndirme için boş geçici klasör (varsa içi silinir).
    func staging(_ key: String) -> URL {
        let dir = root.appendingPathComponent(Self.STAGING).appendingPathComponent(Self.safe(key))
        try? FileManager.default.removeItem(at: dir)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }

    /// Yarım kalan indirmeyi siler.
    func discard(_ key: String) {
        try? FileManager.default.removeItem(at: root.appendingPathComponent(Self.STAGING).appendingPathComponent(Self.safe(key)))
    }

    /// Bütün yarım indirmeleri siler (açılışta: önceki oturumdan kalanlar).
    func discardAll() { try? FileManager.default.removeItem(at: root.appendingPathComponent(Self.STAGING)) }

    /// Tamamlanmış indirmeyi modun klasörüne taşır (eski sürüm varsa yenisiyle değiştirilir). Bütün öğe dosyaları geçici
    /// klasörde olmalı; eksikse hata.
    @discardableResult
    func install(_ staged: URL, _ manifest: Manifest) throws -> Pack {
        let fm = FileManager.default
        for i in manifest.items where !fm.fileExists(atPath: staged.appendingPathComponent(i.file).path) {
            throw InboxContentError("Eksik dosya: \(i.file)")
        }
        try JSONEncoder().encode(manifest).write(to: staged.appendingPathComponent(Self.MANIFEST), options: .atomic)
        let modeDir = root.appendingPathComponent(manifest.mode.lowercased())
        try fm.createDirectory(at: modeDir, withIntermediateDirectories: true)
        let target = modeDir.appendingPathComponent(Self.safe(manifest.id))
        if fm.fileExists(atPath: target.path) { try? fm.removeItem(at: target) }
        try fm.moveItem(at: staged, to: target)
        reload()
        return Pack(manifest: manifest, dir: target)
    }

    /// Dosya/klasör adı için güvenli hal (yalnız harf, rakam, _ - .).
    static func safe(_ s: String) -> String {
        var out = String(s.map { c -> Character in
            if c.isASCII && (c.isLetter || c.isNumber || c == "_" || c == "." || c == "-") { return c }
            return "_"
        })
        while out.hasPrefix(".") { out.removeFirst() }
        if out.isEmpty { out = "_" }
        return String(out.prefix(80))
    }

    private static func isDir(_ url: URL) -> Bool { (try? url.resourceValues(forKeys: [.isDirectoryKey]))?.isDirectory == true }
}

/// Bozuk ya da güvensiz içerik (sunucuya FAILED bildirilir, yeniden denenmez).
struct InboxContentError: Error, Equatable, CustomStringConvertible {
    let message: String
    init(_ message: String) { self.message = message }
    var description: String { message }
}

/// Uygulamayla gelen taban paketler (Android `BasePacks`): içerikleri zaten uygulamada olduğundan sunucudan gelen taban
/// paketin yalnız uygulamada olmayan öğeleri eklenir.
enum BasePacks {
    static func isBase(_ packId: String) -> Bool { PackStore.BASE.contains { $0.id == packId } }

    /// Uygulamadaki kimlikten paket öğe kimliği.
    static func itemId(_ raw: String) -> String {
        let mapped = String(raw.lowercased().map { c -> Character in
            (c.isASCII && (c.isLetter || c.isNumber)) || c == "_" || c == "-" ? c : "-"
        })
        return String(mapped.trimmingCharacters(in: CharacterSet(charactersIn: "-")).prefix(80))
    }

    /// Uygulamayla gelen çizgi roman kataloğunun paket öğe kimlikleri (nesne, efekt, mekân, karakter pozları).
    static func comicKnown(_ c: ComicCatalog) -> Set<String> {
        var s = Set<String>()
        c.objects.forEach { s.insert(itemId($0.id)) }
        c.effects.forEach { s.insert(itemId($0.id)) }
        c.backgrounds.forEach { s.insert(itemId($0.id)) }
        c.characters.forEach { ch in ch.variants.forEach { v in s.insert(itemId(ch.id + "-" + v.id)) } }
        return s
    }
}

/// v58 A2 sunucudan inmiş çizgi roman paketlerinin hazır pencerelere eklenmesi (Android `ComicPacks`): nesneler,
/// efektler, mekân arka planları ve karakterler kendi pencerelerinde, paketin adını taşıyan kategoride görünür. Dosya
/// yolları mutlaktır (`ComicAssets.opener` "/" ile başlayan yolu dosyadan açar).
enum ComicPacks {
    static let PREFIX = "pk."
    static let CATEGORY_PREFIX = "pk_"
    private static let LANGS = ["tr", "en", "zh", "ja", "ru", "ko", "ar", "hi", "kk"]
    /// Uygulamadan kaldırılan öğeler: eski sunucu paketi getirse de eklenmez.
    static let REMOVED_ITEMS: Set<String> = ["astronot_kaan-poz_01"]

    /// Paketlerden ek katalog. Taban paketlerin uygulamada zaten olan öğeleri (`known`) atlanır.
    static func extras(_ packs: [PackStore.Pack], known: Set<String> = []) -> ComicCatalog {
        var effects: [ComicProp] = [], objects: [ComicProp] = [], backgrounds: [ComicBackground] = [], characters: [ComicCharacter] = []
        var effectCats: [ComicBgCategory] = [], objectCats: [ComicBgCategory] = [], bgCats: [ComicBgCategory] = []
        func add(_ list: inout [ComicBgCategory], _ c: ComicBgCategory) { if !list.contains(where: { $0.id == c.id }) { list.append(c) } }
        let styles = [ComicStyle.MANGA.id, ComicStyle.COMIC.id]
        for p in packs where p.mode.caseInsensitiveCompare("COMIC") == .orderedSame {
            let base = BasePacks.isBase(p.id)
            for item in p.manifest.items {
                if base && (known.contains(item.id) || REMOVED_ITEMS.contains(item.id)) { continue }
                let path = p.file(item).path
                let id = PREFIX + p.id + "." + item.id
                let label = (item.category?.trimmingCharacters(in: .whitespaces)).flatMap { $0.isEmpty ? nil : $0 } ?? p.manifest.name
                let cat = CATEGORY_PREFIX + slug(label)
                let names = Dictionary(uniqueKeysWithValues: LANGS.map { ($0, label) })
                let titles = Dictionary(uniqueKeysWithValues: LANGS.map { ($0, item.title) })
                let style = label.range(of: "manga", options: .caseInsensitive) != nil ? ComicStyle.MANGA.id : ComicStyle.COMIC.id
                switch item.window {
                case "effects":
                    add(&effectCats, ComicBgCategory(id: cat, names: names))
                    effects.append(ComicProp(id: id, styles: styles, category: cat, file: path, thumb: path, w: item.w, h: item.h))
                case "objects":
                    add(&objectCats, ComicBgCategory(id: cat, names: names))
                    objects.append(ComicProp(id: id, styles: styles, category: cat, file: path, thumb: path, w: item.w, h: item.h))
                case "backgrounds":
                    add(&bgCats, ComicBgCategory(id: cat, names: names))
                    backgrounds.append(ComicBackground(id: id, style: style, category: cat, names: titles, file: path, thumb: path, w: item.w, h: item.h))
                case "characters":
                    characters.append(ComicCharacter(id: id, style: style, theme: CATEGORY_PREFIX + slug(p.manifest.name), names: titles,
                                                     variants: [ComicVariant(id: id + ".v", group: VariantGroup.POSE.id, file: path, thumb: path, w: item.w, h: item.h)]))
                default:
                    continue
                }
            }
        }
        var c = ComicCatalog()
        c.characters = characters; c.bgCategories = bgCats; c.backgrounds = backgrounds
        c.effectCategories = effectCats; c.effects = effects; c.objectCategories = objectCats; c.objects = objects
        return c
    }

    static func slug(_ s: String) -> String {
        let map: [Character: Character] = ["ç": "c", "ğ": "g", "ı": "i", "ö": "o", "ş": "s", "ü": "u"]
        var out = ""
        var lastUnderscore = false
        for ch in s.lowercased() {
            let c = map[ch] ?? ch
            if c.isASCII && (c.isLetter || c.isNumber) { out.append(c); lastUnderscore = false } else if !lastUnderscore { out.append("_"); lastUnderscore = true }
        }
        let trimmed = out.trimmingCharacters(in: CharacterSet(charactersIn: "_"))
        return String((trimmed.isEmpty ? "paket" : trimmed).prefix(40))
    }
}
