import SwiftUI

/// Alt sekmeler (Android `MainTab` + `MainBottomBar`): Ana sayfa, Tuvallerim, Kaydedilenler, 3B Şekiller, Ayarlar.
struct HomeView: View {
    @EnvironmentObject private var store: CanvasStore
    @EnvironmentObject private var models3d: Model3DRepository
    enum Tab: Hashable { case home, canvases, images, models, settings }
    @State private var tab: Tab = .home
    @MainActor private static var entered = false

    var body: some View {
        TabView(selection: $tab) {
            OpenCanvasStack { open in HomeTab(onOpen: open, onSeeAll: { tab = .canvases }) }
                .tabItem { Label(L("tab_home"), systemImage: "house") }.tag(Tab.home)
            OpenCanvasStack { open in CanvasListView(onOpen: open) }
                .tabItem { Label(L("drawer_my_canvases"), systemImage: "square.grid.2x2") }.tag(Tab.canvases)
            NavigationStack {
                if let repo = EditorDependencies.shared.images { SavedImagesView(repo: repo) }
            }
            .tabItem { Label(L("drawer_my_images"), systemImage: "photo.on.rectangle") }.tag(Tab.images)
            NavigationStack { Model3DListView(repository: models3d) }
                .tabItem { Label(L("drawer_models3d"), systemImage: "cube") }.tag(Tab.models)
                .accessibilityIdentifier("home_models3d")
            NavigationStack { SettingsView(prefs: EditorDependencies.shared.prefs) }
                .tabItem { Label(L("drawer_settings"), systemImage: "gearshape") }.tag(Tab.settings)
                .accessibilityIdentifier("home_settings")
        }
        // v51 cihazlar arası paylaşım: gelen teklif, alınan içerik, yayın görüntüleyici
        .shareHost()
        .onAppear {
            ShareManager.shared.attach()
            // v39 açılış reklamı (kurallara göre; ilk açılışta yok)
            if !Self.entered { Self.entered = true; AdsCoordinator.shared.onAppEntry() }
        }
    }
}

private struct OpenCanvasId: Hashable, Identifiable { let id: String }

/// Tuval açabilen gezinme yığını (her sekmenin kendi yığını).
private struct OpenCanvasStack<Content: View>: View {
    @ViewBuilder let content: (@escaping (CanvasUi) -> Void) -> Content
    @State private var open: OpenCanvasId?

    var body: some View {
        NavigationStack {
            content { open = OpenCanvasId(id: $0.localId) }
                .navigationDestinationCompat(item: $open) { doc in CanvasEditHost(canvasLocalId: doc.id).toolbar(.hidden, for: .tabBar) }
        }
    }
}

/// v30 Ana sayfa (Android `HomeScreen`): günün saatine göre karşılama, kaldığın yerden devam (ya da çizmeye başla)
/// kartı, basit / gelişmiş çizim grupları (türler altta açılır), bırakıp kapattıkların, son çizimler ve Premium kartı.
private struct HomeTab: View {
    @EnvironmentObject private var store: CanvasStore
    @EnvironmentObject private var models3d: Model3DRepository
    @ObservedObject private var recent = EditorDependencies.shared.recent
    @ObservedObject private var sub = SubscriptionStore.shared
    let onOpen: (CanvasUi) -> Void
    let onSeeAll: () -> Void
    enum Group { case simple, advanced }
    @State private var expanded: Group?
    @State private var createKind: CanvasKind?
    #if DEBUG
    @State private var debugLive = false
    #endif
    @State private var new3d = false
    /// v56 K9 madde 5: "3B çizim oluştur" ayar penceresi
    @State private var new3dSetup = false
    @State private var new3dName: String?

    private var leftOff: [(CanvasUi, Int64)] {
        recent.entries.filter { $0.closedAt > 0 }.sorted { $0.closedAt > $1.closedAt }.compactMap { e in
            store.canvases.first { $0.localId == e.canvasId }.map { ($0, e.closedAt) }
        }
    }

    /// v59 son teslim: bırakıp kapatılan 3B çizimler (kendiliğinden kaydedilenler; dışa aktarılan dosyalar gösterilmez).
    private var leftSketches: [(Model3DInfo, Int64)] {
        let prefix = Sketch3DModel.RECENT_PREFIX
        return recent.entries.filter { $0.closedAt > 0 && $0.canvasId.hasPrefix(prefix) }.sorted { $0.closedAt > $1.closedAt }.compactMap { e in
            let id = String(e.canvasId.dropFirst(prefix.count))
            return models3d.models.first { $0.id == id && $0.source == Model3DRepository.USER }.map { ($0, e.closedAt) }
        }
    }

    /// Tuvaller ve 3B çizimler kapatılma zamanına göre karışık.
    private enum LeftItem: Identifiable {
        case canvas(CanvasUi, Int64), sketch(Model3DInfo, Int64)
        var id: String { switch self { case .canvas(let c, _): return c.localId; case .sketch(let m, _): return "sk3:" + m.id } }
        var closedAt: Int64 { switch self { case .canvas(_, let t), .sketch(_, let t): return t } }
    }

    private var leftItems: [LeftItem] {
        (leftOff.map { LeftItem.canvas($0.0, $0.1) } + leftSketches.map { LeftItem.sketch($0.0, $0.1) }).sorted { $0.closedAt > $1.closedAt }
    }

    private struct SketchId: Identifiable { let id: String }
    @State private var openSketch: SketchId?
    // v59 son teslim: ilk girişte e-posta doğrulama uyarısı (hesap başına bir kez) ve hesap ayarlarına yönlendirme
    @ObservedObject private var account = AccountStore.shared
    @State private var verifyPrompt = false
    @State private var accountOpen = false
    static let VERIFY_PROMPT_KEY = "email_verify_prompt."

    private func checkVerifyPrompt() {
        guard let u = account.user, AccountSettingsView.needsVerify(u) else { return }
        let key = Self.VERIFY_PROMPT_KEY + u.firebaseUid
        guard !UserDefaults.standard.bool(forKey: key) else { return }
        UserDefaults.standard.set(true, forKey: key)
        verifyPrompt = true
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 22) {
                header
                if !InboxTasks.disabled { HomeAnnouncements(inbox: InboxCenter.shared) }
                hero
                create
                if leftItems.count > 1 {
                    VStack(alignment: .leading, spacing: 10) {
                        Text(L("home_left_title")).font(.headline)
                        leftCards(Array(leftItems.dropFirst().prefix(10)))
                    }
                }
                if !store.canvases.isEmpty {
                    HStack {
                        Text(L("home_recent_title")).font(.headline)
                        Spacer()
                        Button(L("home_see_all"), action: onSeeAll).accessibilityIdentifier("home_see_all")
                    }
                    cards(Array(store.canvases.prefix(10)).map { ($0, L("home_edited_ago", RelativeTime.text($0.updatedAt))) }, tag: "home_recent_row")
                }
                if !sub.isPremium { premiumCard }
            }
            .padding(20)
            .frame(maxWidth: 920)
            .frame(maxWidth: .infinity)
        }
        .navigationTitle(L("tab_home"))
        .toolbar(.hidden, for: .navigationBar)
        .accessibilityIdentifier("home_screen")
        .sheet(item: $createKind) { k in
            CanvasFormSheet(kind: k, kindChoices: k.simple ? CanvasKind.Simple : CanvasKind.Advanced) { r in
                onOpen(CanvasCreator.create(r, store: store))
            }
        }
        .sheet(isPresented: $new3dSetup) {
            New3DSetupSheet { name in new3dSetup = false; new3dName = name; DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) { new3d = true } }
        }
        .fullScreenCover(isPresented: $new3d) { NavigationStack { Sketch3DView(repository: models3d, modelId: nil, initialName: new3dName) } }
        .fullScreenCover(item: $openSketch) { s in NavigationStack { Sketch3DView(repository: models3d, modelId: s.id) } }
        .task(id: account.user?.firebaseUid) { checkVerifyPrompt() }
        .alert(L("v59b_verify_prompt_title"), isPresented: $verifyPrompt) {
            Button(L("v59b_verify_prompt_open")) { accountOpen = true }
            Button(L("v59b_verify_prompt_later"), role: .cancel) {}
        } message: { Text(L("v59b_verify_prompt_text", account.user?.email ?? "")) }
        .sheet(isPresented: $accountOpen) {
            NavigationStack {
                AccountSettingsView(account: account)
                    .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("close")) { accountOpen = false } } }
            }
        }
        #if DEBUG
        // CI açılış tanısı: `-dgOpenNew ART` ile açılışta yeni tuval doğrudan düzenleyicide açılır
        .task {
            let a = ProcessInfo.processInfo.arguments
            guard let i = a.firstIndex(of: "-dgOpenNew"), i + 1 < a.count, let k = CanvasKind(rawValue: a[i + 1]) else { return }
            try? await Task.sleep(nanoseconds: 1_000_000_000)
            let name = a.firstIndex(of: "-dgName").flatMap { $0 + 1 < a.count ? a[$0 + 1] : nil } ?? "Tanı"
            let c = CanvasCreator.create(CanvasFormResult(name: name, width: k.defaultSize.width, height: k.defaultSize.height,
                                                          paperHex: "#FFFFFF", aiEnabled: true, kind: k), store: store)
            // Mağaza görüntüsü: `-dgPractice N` ile düzenleyici N. alıştırmayla açılır
            if let p = a.firstIndex(of: "-dgPractice"), p + 1 < a.count, let n = Int(a[p + 1]) { PracticeHandoff.put(c.localId, n) }
            onOpen(c)
        }
        // Mağaza görüntüsü: `-dgTemplate ID` hazır şablondan tuval açar; `-dgLive` ile tuval canlı yayın izleme ekranında gösterilir
        .task {
            let a = ProcessInfo.processInfo.arguments
            guard let i = a.firstIndex(of: "-dgTemplate"), i + 1 < a.count, let e = CanvasTemplates.find(a[i + 1]) else { return }
            try? await Task.sleep(nanoseconds: 1_000_000_000)
            let k = CanvasKind.parse(e.kind)
            let c = CanvasCreator.create(CanvasFormResult(name: CanvasTemplates.name(e), width: e.width > 0 ? e.width : k.defaultSize.width,
                                                          height: e.height > 0 ? e.height : k.defaultSize.height, paperHex: "#FFFFFF",
                                                          aiEnabled: true, kind: k, templateId: e.id), store: store)
            // şablon resimleri diske yazılırken bekle; aksi halde düzenleyici boş sayfa yükleyebilir
            try? await Task.sleep(nanoseconds: 3_000_000_000)
            if a.contains("-dgLive") {
                let peer = a.firstIndex(of: "-dgPeer").flatMap { $0 + 1 < a.count ? a[$0 + 1] : nil } ?? "iPad"
                ShareManager.shared.debugShowLive(c, peer: peer)
                debugLive = true
            } else { onOpen(c) }
        }
        // Mağaza görüntüsü: `-dg3d` 3B çizimi örnek çizimle açar
        .task {
            guard ProcessInfo.processInfo.arguments.contains("-dg3d") else { return }
            try? await Task.sleep(nanoseconds: 1_000_000_000)
            new3d = true
        }
        // Mağaza görüntüsü: `-dgPackage DOSYA [-dgName AD]` Android'in ürettiği paylaşım paketini (.dgpack) kurup açar
        .task {
            let a = ProcessInfo.processInfo.arguments
            guard let i = a.firstIndex(of: "-dgPackage"), i + 1 < a.count, let data = FileManager.default.contents(atPath: a[i + 1]) else { return }
            try? await Task.sleep(nanoseconds: 1_000_000_000)
            var ids: [String: String] = [:]
            guard let message = try? ShareWire.decode(data), let pkg = try? SharePackage.decode(message),
                  let id = try? SharePackages(store: store).install(pkg, ids: &ids), var c = store.getCanvas(id) else { return }
            if let n = a.firstIndex(of: "-dgName"), n + 1 < a.count { c.name = a[n + 1]; store.save(c) }
            onOpen(c)
        }
        .fullScreenCover(isPresented: $debugLive) { LiveCanvasView() }
        #endif
    }

    private var greeting: String {
        switch Calendar.current.component(.hour, from: Date()) {
        case 5...10: return L("home_greeting_morning")
        case 11...16: return L("home_greeting_day")
        case 17...21: return L("home_greeting_evening")
        default: return L("home_greeting_night")
        }
    }

    private var header: some View {
        HStack(spacing: 14) {
            Image(systemName: "paintbrush.pointed.fill").font(.system(size: 28)).foregroundStyle(.white)
                .frame(width: 52, height: 52)
                .background(RoundedRectangle(cornerRadius: 14).fill(LinearGradient(colors: [.indigo, .purple], startPoint: .topLeading, endPoint: .bottomTrailing)))
            VStack(alignment: .leading, spacing: 2) {
                Text(greeting).font(.title2.bold()).accessibilityIdentifier("home_greeting")
                Text(L(store.canvases.isEmpty ? "home_welcome_first" : "home_welcome_back")).font(.subheadline).foregroundStyle(.secondary)
            }
        }
    }

    private var gradient: LinearGradient {
        LinearGradient(colors: [Color(red: 0.39, green: 0.40, blue: 0.95), Color(red: 0.55, green: 0.36, blue: 0.96)],
                       startPoint: .topLeading, endPoint: .bottomTrailing)
    }

    @ViewBuilder private var hero: some View {
        if case .sketch(let m, let closed)? = leftItems.first {
            // v59 son teslim: en son bırakılan 3B çizim
            Button { openSketch = SketchId(id: m.id) } label: {
                HStack(spacing: 14) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(L("home_resume_title")).font(.caption.weight(.semibold)).foregroundStyle(.white.opacity(0.8))
                        Text(m.name).font(.title3.bold()).foregroundStyle(.white).lineLimit(2)
                        Text(L("v56_home_3d_create") + " · " + L("home_left_ago", RelativeTime.text(closed))).font(.caption).foregroundStyle(.white.opacity(0.8))
                        Label(L("home_resume_button"), systemImage: "play.fill").font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 16).padding(.vertical, 9).background(Capsule().fill(.white)).foregroundStyle(.indigo)
                            .padding(.top, 6)
                    }
                    Spacer()
                    sketchThumb(m).frame(width: 102, height: 102).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 14))
                        .padding(8).background(RoundedRectangle(cornerRadius: 20).fill(.white.opacity(0.18)))
                }
                .padding(20)
                .background(RoundedRectangle(cornerRadius: 28).fill(gradient))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("home_resume_sketch")
        } else if let first = leftOff.first {
            let c = first.0, closed = first.1
            Button { onOpen(c) } label: {
                HStack(spacing: 14) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(L("home_resume_title")).font(.caption.weight(.semibold)).foregroundStyle(.white.opacity(0.8))
                        Text(c.name).font(.title3.bold()).foregroundStyle(.white).lineLimit(2)
                        Text(c.kind.label + " · " + L("home_left_ago", RelativeTime.text(closed))).font(.caption).foregroundStyle(.white.opacity(0.8))
                        Label(L("home_resume_button"), systemImage: "play.fill").font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 16).padding(.vertical, 9).background(Capsule().fill(.white)).foregroundStyle(.indigo)
                            .padding(.top, 6)
                    }
                    Spacer()
                    CanvasThumbnail(canvas: c, side: 118).frame(width: 102, height: 102).clipShape(RoundedRectangle(cornerRadius: 14))
                        .padding(8).background(RoundedRectangle(cornerRadius: 20).fill(.white.opacity(0.18)))
                }
                .padding(20)
                .background(RoundedRectangle(cornerRadius: 28).fill(gradient))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("home_resume")
        } else {
            Button { withAnimation { expanded = .advanced } } label: {
                VStack(alignment: .leading, spacing: 6) {
                    Text(L(store.canvases.isEmpty ? "home_start_title_first" : "home_start_title")).font(.title3.bold()).foregroundStyle(.white)
                    Text(L("home_start_text")).font(.subheadline).foregroundStyle(.white.opacity(0.85))
                    Text(L("home_start_button")).font(.subheadline.weight(.semibold))
                        .padding(.horizontal, 16).padding(.vertical, 9).background(Capsule().fill(.white)).foregroundStyle(.indigo)
                        .padding(.top, 6)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(22)
                .background(RoundedRectangle(cornerRadius: 28).fill(gradient))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("home_start")
        }
    }

    private var create: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L("home_create_title")).font(.headline)
            HStack(spacing: 12) {
                groupTile(.simple, L("home_new_simple"), L("v40_home_group_simple"), "scribble", .purple, "home_new_simple")
                groupTile(.advanced, L("home_new_advanced"), L("v40_home_group_advanced"), "paintbrush.fill", .indigo, "home_new_advanced")
            }
            if let g = expanded {
                VStack(spacing: 8) {
                    ForEach(g == .simple ? CanvasKind.Simple : CanvasKind.Advanced, id: \.self) { k in
                        kindRow(k.label, L(Self.kindHintKey(k)), k.systemImage, "new_\(k.rawValue)") { createKind = k; expanded = nil }
                    }
                    // v52 alıştırmalara doğrudan geçiş: alıştırma tuvali oluşturulur, alıştırma listesi açık gelir
                    kindRow(L("v52_home_practice"), L(g == .simple ? "v52_home_practice_simple_hint" : "v52_home_practice_advanced_hint"),
                            "figure.strengthtraining.traditional", "new_practice_\(g == .simple ? "SIMPLE" : "ADVANCED")") {
                        let pk: CanvasKind = g == .simple ? .SIMPLE_ART : .ART
                        let c = store.create(kind: pk, name: L("v50_practice"), width: pk.defaultSize.width, height: pk.defaultSize.height, aiEnabled: false)
                        PracticeHandoff.put(c.localId, PracticeHandoff.LIST)
                        expanded = nil
                        onOpen(c)
                    }
                    if g == .advanced {
                        kindRow(L("v56_home_3d_create"), L("v56_home_3d_hint"), "cube", "new_3d") { new3dSetup = true; expanded = nil }
                    }
                }
                .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
    }

    private static func kindHintKey(_ k: CanvasKind) -> String {
        switch k {
        case .ART: return "v40_home_kind_art"
        case .NOTES: return "v40_home_kind_notes"
        case .COMIC: return "v40_home_kind_comic"
        case .SIMPLE_ART: return "v40_home_kind_simple_art"
        case .SIMPLE_NOTES: return "v40_home_kind_simple_notes"
        case .KIDS: return "v40_home_kind_kids"
        }
    }

    private func groupTile(_ g: Group, _ title: String, _ hint: String, _ icon: String, _ tint: Color, _ id: String) -> some View {
        let on = expanded == g
        return Button { withAnimation { expanded = on ? nil : g } } label: {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Image(systemName: icon).font(.title3).foregroundStyle(tint)
                        .frame(width: 44, height: 44).background(Circle().fill(tint.opacity(on ? 0.24 : 0.15)))
                    Spacer()
                    Image(systemName: "chevron.down").rotationEffect(.degrees(on ? 180 : 0)).foregroundStyle(on ? tint : .secondary)
                }
                Text(title).font(.subheadline.weight(.semibold)).lineLimit(1)
                Text(hint).font(.caption2).foregroundStyle(.secondary).lineLimit(1)
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 20).fill(Color(uiColor: on ? .secondarySystemBackground : .systemBackground)))
            .shadow(color: .black.opacity(on ? 0.02 : 0.07), radius: 6, y: 2)
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
        .accessibilityAddTraits(on ? .isSelected : [])
    }

    private func kindRow(_ title: String, _ hint: String, _ icon: String, _ id: String, _ run: @escaping () -> Void) -> some View {
        Button(action: run) {
            HStack(spacing: 12) {
                Image(systemName: icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 32)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).font(.subheadline.weight(.semibold))
                    Text(hint).font(.caption).foregroundStyle(.secondary)
                }
                Spacer()
                Image(systemName: "chevron.right").foregroundStyle(.tertiary)
            }
            .padding(12)
            .background(RoundedRectangle(cornerRadius: 16).fill(Color(uiColor: .secondarySystemBackground)))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
    }

    private func sketchThumb(_ m: Model3DInfo) -> some View {
        AsyncThumb(key: "\(m.id)@\(m.updatedAt)") { [url = m.thumbURL] in
            (try? Data(contentsOf: url)).flatMap { PixelCodec.decode([UInt8]($0)) }.map { Bitmaps.image(argb: $0.px, $0.w, $0.h) }
        }
    }

    /// v59 son teslim: "Bırakıp kapattıkların" kartları (tuvaller ve 3B çizimler).
    private func leftCards(_ items: [LeftItem]) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 14) {
                ForEach(items) { item in
                    switch item {
                    case .canvas(let c, let t):
                        Button { onOpen(c) } label: { cardBody(CanvasThumbnail(canvas: c, side: 136), c.name, L("home_left_ago", RelativeTime.text(t))) }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("home_card_\(c.localId)")
                    case .sketch(let m, let t):
                        Button { openSketch = SketchId(id: m.id) } label: {
                            cardBody(sketchThumb(m).background(Color(uiColor: .secondarySystemBackground)), m.name,
                                     L("v56_home_3d_create") + " · " + L("home_left_ago", RelativeTime.text(t)))
                        }
                        .buttonStyle(.plain)
                        .accessibilityIdentifier("home_sketch_\(m.id)")
                    }
                }
            }
        }
        .accessibilityIdentifier("home_left_row")
    }

    private func cardBody<T: View>(_ thumb: T, _ title: String, _ subtitle: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            thumb.frame(width: 136, height: 136)
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.secondary.opacity(0.2), lineWidth: 1))
            Text(title).font(.subheadline.weight(.medium)).lineLimit(1)
            Text(subtitle).font(.caption2).foregroundStyle(.secondary).lineLimit(1)
        }
        .frame(width: 136)
    }

    private func row(_ title: String, _ items: [(CanvasUi, String)], tag: String) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(title).font(.headline)
            cards(items, tag: tag)
        }
    }

    private func cards(_ items: [(CanvasUi, String)], tag: String) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 14) {
                ForEach(items, id: \.0.localId) { item in
                    let c = item.0, subtitle = item.1
                    Button { onOpen(c) } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            CanvasThumbnail(canvas: c, side: 136).frame(width: 136, height: 136)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                                .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.secondary.opacity(0.2), lineWidth: 1))
                            Text(c.name).font(.subheadline.weight(.medium)).lineLimit(1)
                            Text(subtitle).font(.caption2).foregroundStyle(.secondary).lineLimit(1)
                        }
                        .frame(width: 136)
                    }
                    .buttonStyle(.plain)
                    .accessibilityIdentifier("home_card_\(c.localId)")
                }
            }
        }
        .accessibilityIdentifier(tag)
    }

    private var premiumCard: some View {
        NavigationLink { SubscriptionView() } label: {
            HStack(spacing: 14) {
                Image(systemName: "crown.fill").font(.title).foregroundStyle(.yellow)
                VStack(alignment: .leading, spacing: 4) {
                    Text(L("v39_home_premium_title")).font(.headline)
                    Text(L("v39_home_premium_body")).font(.caption).foregroundStyle(.secondary)
                    Text(L("v39_home_premium_cta")).font(.caption.weight(.semibold)).foregroundStyle(Color.accentColor)
                }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 20).fill(Color(uiColor: .secondarySystemBackground)))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("home_premium")
    }
}



/// v56 K9 madde 5: yeni 3B çizimin ayarları (ad, düzlem, görünüm, arka plan). v59 C7: örnekler bu pencereden kalktı
/// (örnek çizim yalnız 3B Çizim ekranında ve 3B Çizimlerim'de).
struct New3DSetupSheet: View {
    var onCreate: (String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var plane = PlaneSnap.Preset.FRONT
    @State private var style = RenderStyle.SOFT
    @State private var bg = Sketch3Setup.PAPER

    var body: some View {
        NavigationStack {
            Form {
                Text(L("v56_new3d_hint")).font(.footnote).foregroundStyle(.secondary)
                TextField(L("v56_new3d_default_name"), text: $name).accessibilityIdentifier("new_3d_name")
                Section(L("v56_new3d_plane")) {
                    Picker(L("v56_new3d_plane"), selection: $plane) {
                        Text(L("sk3_plane_front")).tag(PlaneSnap.Preset.FRONT)
                        Text(L("sk3_plane_side")).tag(PlaneSnap.Preset.SIDE)
                        Text(L("sk3_plane_top")).tag(PlaneSnap.Preset.TOP)
                    }.pickerStyle(.segmented)
                }
                Section(L("v56_new3d_style")) {
                    Picker(L("v56_new3d_style"), selection: $style) {
                        Text(L("sk3_style_soft")).tag(RenderStyle.SOFT)
                        Text(L("sk3_style_toon")).tag(RenderStyle.TOON)
                        Text(L("sk3_style_lines")).tag(RenderStyle.LINES)
                    }.pickerStyle(.segmented)
                }
                Section(L("v56_new3d_background")) {
                    HStack(spacing: 12) {
                        ForEach(Array(Sketch3Setup.BACKGROUNDS.enumerated()), id: \.offset) { i, c in
                            let v = UInt32(bitPattern: c)
                            Circle().fill(Color(red: Double((v >> 16) & 255) / 255, green: Double((v >> 8) & 255) / 255, blue: Double(v & 255) / 255))
                                .frame(width: 34, height: 34)
                                .overlay(Circle().stroke(bg == c ? Color.accentColor : Color.secondary.opacity(0.4), lineWidth: bg == c ? 3 : 1))
                                .onTapGesture { bg = c }
                                .accessibilityIdentifier("new_3d_bg_\(i)")
                        }
                    }
                }
            }
            .navigationTitle(L("v56_new3d_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancel_button")) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("v56_new3d_create")) {
                        Sketch3Setup.pending = Sketch3Setup(background: bg, plane: plane, style: style)
                        let n = name.trimmingCharacters(in: .whitespaces)
                        onCreate(n.isEmpty ? L("v56_new3d_default_name") : n)
                    }.accessibilityIdentifier("new_3d_create")
                }
            }
        }
        .accessibilityIdentifier("new_3d_sheet")
    }
}
