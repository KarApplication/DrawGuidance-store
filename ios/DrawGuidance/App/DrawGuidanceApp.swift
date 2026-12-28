import SwiftUI

@main
struct DrawGuidanceApp: App {
    @StateObject private var store = EditorDependencies.shared.canvases
    @StateObject private var models3d = EditorDependencies.shared.models3d!
    @AppStorage(ThemeMode.KEY) private var theme = ThemeMode.SYSTEM.rawValue
    @Environment(\.scenePhase) private var phase

    init() {
        // freeRASP çalışma zamanı koruması (Android TalsecGuard karşılığı)
        RaspGuard.start()
        // Tuval resimleri: önbellekten düşen resimler dosyadan yeniden çözülür
        CanvasAssetStore.shared.install()
        // v53 bellek düzeni: bellek uyarısında ve tuval kapanınca çizim önbellekleri boşalır
        MemoryHygiene.install()
        // Google ve Apple ile giriş (GoogleService-Info.plist pakette varsa Firebase açılır)
        FirebaseAuthService.configure()
        // Abonelik: hesap bağlanır (girişliyse sunucudaki abonelik de okunur)
        SubscriptionStore.shared.connect(AccountStore.shared)
        // Koddaki Türkçe metinlerin (3B şekil adları, iletiler) çevirisi
        I18n.setLanguage(I18n.systemLanguage())
        Startup.mark("uygulama")
    }

    /// v64 K14 ekran oturduktan sonraki işler (Android `idleWork`): el yazısı ağı ve yarıda kalmış geçici tuvaller.
    @MainActor private static func idleWork() async {
        try? await Task.sleep(nanoseconds: Startup.IDLE_DELAY_NS)
        await Task.detached(priority: .utility) { Handwriting.warmUp() }.value
        // v51 not almadan açılıp yarıda kalmış (12 saatten eski) geçici resim tuvalleri silinir
        TempImageEditor.cleanup(olderThanMs: 12 * 3_600_000, deps: .shared)
    }

    var body: some Scene {
        WindowGroup {
            HomeView()
                // v66 uygulamanın dili: indirilen dile geçince ekranlar yeniden kurulur; eksik paket ilk açılışta iner
                .modifier(LanguageHost())
                .environmentObject(store)
                .environmentObject(models3d)
                .preferredColorScheme(ThemeMode(rawValue: theme)?.scheme)
                // Google hesap seçicisinden dönüş
                .onOpenURL { _ = FirebaseAuthService.handle($0) }
                .task { await AccountStore.shared.restore() }
                // v58 A2 gelen kutusu: açıkken uzun yoklama, arka planda sistemin yenileme zamanında tek tur
                .onChange(of: phase) { p in
                    if p == .active { InboxCenter.foreground() } else if p == .background { InboxCenter.background() }
                }
                .onAppear {
                    DispatchQueue.main.async { Startup.firstFrame() }
                    InboxCenter.foreground()
                }
                .task { await Self.idleWork() }
                // v59 C9 zorunlu güncelleme penceresi (testlerde gelen kutusu çalışmaz)
                .modifier(ForceUpdateGate())
        }
        .backgroundTask(.appRefresh(InboxTasks.refresh)) { await InboxCenter.backgroundRefresh() }
    }
}

/// v59 C9 zorunlu güncelleme penceresini yalnız gelen kutusu çalışırken bağlar.
private struct ForceUpdateGate: ViewModifier {
    @ViewBuilder
    func body(content: Content) -> some View {
        if InboxTasks.disabled { content } else { content.modifier(ForceUpdateHost(inbox: InboxCenter.shared)) }
    }
}
