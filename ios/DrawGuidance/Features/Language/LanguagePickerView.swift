import SwiftUI

/// v66 dil seçme ekranı (Android `LanguagePickerSheet`): arama ve diller. Her satırda seçim kutucuğu, dilin kendi adı,
/// uygulamanın dilindeki adı ve paketin durumu bulunur:
///
/// - İndirilmiş: koyu yazı, vurgu renginde kutucuk; dokununca seçilir.
/// - İndirilmemiş: soluk yazı ve kutucuk, indirme simgesi; dokununca indirilir.
/// - İniyor: yüzdeyi gösteren halka; satır bitene kadar dokunulamaz.
/// - İndirilemedi: neden yazar, dokununca yeniden denenir.
///
/// Kurulu diller ekran açıldığı andaki durumla en üsttedir; indirme bitince satır yer değiştirmez.
struct LanguagePickerView: View {
    @ObservedObject var packs: LanguagePacks = .shared
    @State private var query = ""
    @State private var order: [AppLanguage] = []

    var body: some View {
        let shown = order.filter { LanguageNames.matches($0, packs.active, query) }
        List(shown) { lang in
            LanguageRow(lang: lang, name: LanguageNames.display(lang, packs.active), selected: lang == packs.active, state: packs.state(lang)) {
                if packs.state(lang) == .installed { if lang != packs.active { packs.select(lang) } } else { packs.download(lang) }
            }
        }
        .accessibilityIdentifier("language_list")
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: Text(L("v66_lang_search")))
        .overlay { if shown.isEmpty && !query.isEmpty { Text(L("v66_lang_none")).foregroundStyle(.secondary).padding() } }
        .navigationTitle(L("language_title"))
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            packs.refresh()
            if order.isEmpty { order = LanguageNames.order(packs.active) { packs.state($0) == .installed } }
        }
    }
}

private struct LanguageRow: View {
    let lang: AppLanguage
    let name: String
    let selected: Bool
    let state: LanguagePackState
    let action: () -> Void

    private var ready: Bool { state == .installed }
    private var downloading: Bool { if case .downloading = state { return true }; return false }
    private var failed: Bool { if case .failed = state { return true }; return false }

    var body: some View {
        let status = LanguageNames.status(state)
        Button(action: action) {
            HStack(spacing: 14) {
                Image(systemName: selected ? "checkmark.circle.fill" : "circle").font(.title3)
                    .foregroundStyle(ready ? AnyShapeStyle(Color.accentColor) : AnyShapeStyle(.tertiary))
                VStack(alignment: .leading, spacing: 2) {
                    Text(lang.name).fontWeight(selected ? .semibold : .regular)
                        .foregroundStyle(!ready ? AnyShapeStyle(.secondary) : selected ? AnyShapeStyle(Color.accentColor) : AnyShapeStyle(.primary))
                    Text(name.caseInsensitiveCompare(lang.name) == .orderedSame ? status : name + " · " + status)
                        .font(.footnote).foregroundStyle(failed ? AnyShapeStyle(.red) : AnyShapeStyle(.secondary))
                }
                Spacer(minLength: 8)
                LanguageStateMark(state: state)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(downloading)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(lang.name + ", " + name)
        .accessibilityValue(status)
        .accessibilityAddTraits(selected ? [.isButton, .isSelected] : .isButton)
        .accessibilityIdentifier("language_" + lang.code)
    }
}

/// Satırın sağındaki durum işareti: indirme simgesi, yüzde halkası ya da yeniden dene. Kurulu dilde boş kalır.
struct LanguageStateMark: View {
    let state: LanguagePackState

    var body: some View {
        Group {
            switch state {
            case .installed: Color.clear
            case .notInstalled: Image(systemName: "icloud.and.arrow.down").foregroundStyle(.secondary)
            case .failed: Image(systemName: "arrow.clockwise").foregroundStyle(.red)
            case .downloading(nil): ProgressView()
            case .downloading(let p?):
                ZStack {
                    Circle().stroke(Color.accentColor.opacity(0.2), lineWidth: 3)
                    Circle().trim(from: 0, to: p).stroke(Color.accentColor, style: StrokeStyle(lineWidth: 3, lineCap: .round)).rotationEffect(.degrees(-90))
                }
                .frame(width: 22, height: 22)
            }
        }
        .frame(width: 28, height: 28)
    }
}

/// Dillerin ekrandaki adları, sırası, araması ve durum yazıları.
enum LanguageNames {
    /// Dilin uygulamanın dilindeki adı; sistem bilmiyorsa İngilizcesi.
    static func display(_ lang: AppLanguage, _ active: AppLanguage) -> String {
        // Bölgesi ya da yazısı ayrı olan dillerde (pt-PT, zh-TW) o da yazılır
        let variant = lang.code.contains("-")
        let base = String(lang.code.prefix { $0 != "-" })
        let name = variant ? active.locale.localizedString(forIdentifier: lang.tag) : active.locale.localizedString(forLanguageCode: base)
        guard let name, let head = name.split(separator: " ").first, head.lowercased() != base.lowercased() else { return lang.english }
        return name.prefix(1).uppercased(with: active.locale) + name.dropFirst()
    }

    /// Seçili dil, kurulu diller, ötekiler; her grup adına göre.
    static func order(_ active: AppLanguage, installed: (AppLanguage) -> Bool) -> [AppLanguage] {
        let rows = AppLanguage.all.map { ($0, $0 == active ? 0 : installed($0) ? 1 : 2, display($0, active)) }
        return rows.sorted { a, b in a.1 != b.1 ? a.1 < b.1 : a.2.compare(b.2, locale: active.locale) == .orderedAscending }.map(\.0)
    }

    /// Arama: dilin kendi adı, uygulamanın dilindeki adı, İngilizce adı ya da kodu (büyük/küçük harf ve imler önemsiz).
    static func matches(_ lang: AppLanguage, _ active: AppLanguage, _ query: String) -> Bool {
        let q = fold(query.trimmingCharacters(in: .whitespaces))
        return q.isEmpty || fold(lang.code) == q || [lang.name, lang.english, display(lang, active)].contains { fold($0).contains(q) }
    }

    private static func fold(_ s: String) -> String {
        s.replacingOccurrences(of: "ı", with: "i").replacingOccurrences(of: "İ", with: "i")
            .folding(options: [.caseInsensitive, .diacriticInsensitive], locale: Locale(identifier: "en"))
    }

    static func status(_ state: LanguagePackState) -> String {
        switch state {
        case .installed: return L("v66_lang_ready")
        case .notInstalled: return L("v66_lang_missing")
        case .downloading(nil): return L("v66_lang_queued")
        case .downloading(let p?): return L("v66_lang_progress", I18n.pct(Int(p * 100)))
        case .failed(let f): return L(f.messageKey)
        }
    }
}

/// v66 kök görünüm: dil değişince bütün ekranlar yeni dille yeniden kurulur (sağdan sola yön dahil). Telefonun dilinin
/// paketi cihazda değilse ilk açılışta indirme penceresi gösterilir; uygulama o sırada İngilizcedir.
struct LanguageHost: ViewModifier {
    @ObservedObject var packs: LanguagePacks = .shared

    func body(content: Content) -> some View {
        content
            .id(packs.active.code)
            .environment(\.locale, packs.active.locale)
            .environment(\.layoutDirection, packs.active.rtl ? .rightToLeft : .leftToRight)
            .overlay { if packs.wanted != packs.active { LanguageGate(packs: packs, lang: packs.wanted) } }
    }
}

private struct LanguageGate: View {
    @ObservedObject var packs: LanguagePacks
    let lang: AppLanguage

    var body: some View {
        let state = packs.state(lang)
        ZStack {
            Color.black.opacity(0.35).ignoresSafeArea()
            VStack(spacing: 14) {
                LanguageStateMark(state: state).scaleEffect(1.4).padding(.top, 4)
                Text(lang.name).font(.headline)
                if case .failed(let f) = state {
                    Text(L(f.messageKey)).font(.subheadline).multilineTextAlignment(.center)
                    Button(L("v59_lang_download_retry")) { packs.download(lang) }.buttonStyle(.borderedProminent)
                        .accessibilityIdentifier("language_gate_retry")
                } else {
                    Text(L("v59_lang_downloading", lang.name)).font(.subheadline).multilineTextAlignment(.center)
                }
                Button(L("v66_lang_continue_english")) { packs.postpone() }.accessibilityIdentifier("language_gate_later")
            }
            .padding(22).frame(maxWidth: 320)
            .background(RoundedRectangle(cornerRadius: 22).fill(Color(.systemBackground)))
            .padding(24)
        }
        .accessibilityIdentifier("language_gate")
        .onAppear { packs.download(lang) }
        .onChange(of: state) { s in if s == .installed { packs.select(lang, byUser: false) } }
    }
}
