import Foundation

/// v40–v46 çizgi roman hazır resimlerinin Premium kuralları (Android `PremiumRules` içindeki karakter, mekân, efekt ve
/// nesne bölümleri). Önizleme Free planda da açık; kilitli olanı eklemek "Premium gerekli" penceresini açar.
enum ComicPremiumRules {
    /// v40 Premium karakterler (katalog kimlikleri). Ötekilerin hepsi Free.
    static let PREMIUM_CHARACTERS: Set<String> = [
        "yeniceri_osman", "tufekci_yeniceri", "mogol_atli", "ajan_nova", "komando_baris", "samuray_kenji", "samuray_aiko",
        "buz_buyucu_ayaz", "uzayli_buyucu", "siborg_kaya", "ates_yumruk", "gezgin_kilicci", "maskeli_hirsiz",
        "kovboy_riza", "buyucu_efe", "elf_okcu_silvan",
        "elf_buyucu_erkek", "elf_buyucu_kadin", "suikastci_kadin", "suikastci_erkek", "kutsal_sovalye_kadin",
        "kutsal_sovalye_erkek", "orman_okcusu_erkek", "orman_okcusu_kadin", "olu_cagiran_erkek", "olu_cagiran_kadin",
    ]
    /// v46 henüz gelmemiş ama şimdiden Premium olan karakter.
    static let UPCOMING_PREMIUM_CHARACTERS: Set<String> = ["elf_buyucu_erkek_2"]
    /// v40 Free planda açık arka plan alt kategorileri (Şehir, Sokak, Doğa/Park).
    static let FREE_BACKGROUND_CATEGORIES: Set<String> = ["sehir", "sokak", "doga_park"]
    /// v44 kategorisi Premium olsa da Free olan mekânlar.
    static let FREE_BACKGROUNDS: Set<String> = ["fabrika", "fabrika_m", "yikik_merdiven", "kutup_us", "kutup_us_m", "okul_cati"]
    static let FREE_OBJECTS: Set<String> = [
        "it_scifi_01", "it_scifi_02", "it_scifi_03", "it_scifi_04",
        "it_armory_01", "it_armory_02", "it_armory_04", "it_armory_05",
        "it_magic_01", "it_magic_02", "it_magic_03", "it_magic_04",
    ]
    static let FREE_EFFECTS: Set<String> = ["fx_c0_09", "fx_c0_10", "fx_c0_01", "fx_c0_02", "fx_c5_30", "fx_c5_31"]
    static let FREE_EFFECT_CATEGORIES: Set<String> = ["patlama", "duman", "simge", "isik"]
    static let FREE_OBJECT_CATEGORIES: Set<String> = ["belge", "mobilya", "yiyecek", "isik", "teknoloji"]

    /// v59 C14 Premium karakterlerin 1/3'ü Free (Android `FREE_THIRD_CHARACTERS`; sahibin listesinde her üçünden ilki).
    static let FREE_THIRD_CHARACTERS: Set<String> = [
        "yeniceri_osman", "ajan_nova", "samuray_aiko", "siborg_kaya", "maskeli_hirsiz", "elf_okcu_silvan",
        "suikastci_kadin", "kutsal_sovalye_erkek", "olu_cagiran_erkek",
    ]

    /// v59 C14 Premium odak çizgilerinin 1/3'ü Free (Android `FREE_THIRD_LINES`).
    static let FREE_THIRD_LINES: Set<ComicLinesKind> = [.SPEED_DIAG, .FLASH, .WAVER, .RINGS, .BEAMS, .KRACKLE, .ELECTRIC, .SPARKLE]

    /// v59 C14 odak çizgisi Premium mi (Android `PremiumRules.isAdvancedLines`): BURST'ten sonrakiler, Free üçte bir hariç.
    static func isAdvancedLines(_ k: ComicLinesKind) -> Bool {
        k.ordinal > ComicLinesKind.BURST.ordinal && !FREE_THIRD_LINES.contains(k)
    }

    static func characterFeature(_ c: ComicCharacter) -> PremiumFeature? {
        (PREMIUM_CHARACTERS.contains(c.id) || UPCOMING_PREMIUM_CHARACTERS.contains(c.id)) && !FREE_THIRD_CHARACTERS.contains(c.id)
            ? .COMIC_CHARACTERS_ADVANCED : nil
    }

    static func backgroundFeature(_ b: ComicBackground) -> PremiumFeature? {
        FREE_BACKGROUND_CATEGORIES.contains(b.category) || FREE_BACKGROUNDS.contains(b.id) ? nil : .COMIC_BACKGROUNDS
    }

    static func propFeature(_ kind: ComicAssetKind, _ p: ComicProp) -> PremiumFeature? {
        let effect = kind == .EFFECT
        let free = effect ? FREE_EFFECT_CATEGORIES : FREE_OBJECT_CATEGORIES
        let freeIds = effect ? FREE_EFFECTS : FREE_OBJECTS
        if free.contains(p.category) || freeIds.contains(p.id) { return nil }
        // v59 C14 Premium nesnelerin 1/3'ü Free (efektler aynı kalır)
        if !effect && freeThirdObjects().contains(p.id) { return nil }
        return .COMIC_EFFECTS
    }

    nonisolated(unsafe) private static var thirdCache: ([ComicProp], Set<String>)?
    private static let thirdLock = NSLock()

    /// v59 C14 Premium nesnelerin 1/3'ü (Android `PremiumRules.freeThirdObjects`): her Premium kategoride kimliğe göre
    /// sıralı nesnelerin her üçünden ilki (kategoride ⌈n/3⌉).
    static func freeThirdObjects(_ objects: [ComicProp]? = nil) -> Set<String> {
        let list = objects ?? ComicAssets.catalog.objects
        thirdLock.lock(); defer { thirdLock.unlock() }
        if let (l, s) = thirdCache, l.count == list.count, l.first == list.first, l.last == list.last { return s }
        var byCat: [String: Set<String>] = [:]
        for o in list where !FREE_OBJECT_CATEGORIES.contains(o.category) && !FREE_OBJECTS.contains(o.id) {
            byCat[o.category, default: []].insert(o.id)
        }
        var out = Set<String>()
        for ids in byCat.values {
            for (i, id) in ids.sorted().enumerated() where i % 3 == 0 { out.insert(id) }
        }
        thirdCache = (list, out)
        return out
    }
}
