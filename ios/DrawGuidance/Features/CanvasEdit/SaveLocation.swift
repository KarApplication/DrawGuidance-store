import SwiftUI
import UniformTypeIdentifiers

/// v66 kaydetme pencerelerinde seçilen klasör (Android `ExportSettingsStore.pickedFolder`): güvenlik kapsamlı yer imiyle
/// hatırlanır ve sonraki kayıtlarda seçili gelir. Anahtarlar 3B video penceresininkidir (v59).
enum SavedFolder {
    static let KEY = "sketch3d.video_folder", LABEL_KEY = "sketch3d.video_folder_label"
    /// Klasör hatırlanıyor ama varsayılan yer seçili.
    static let OFF_KEY = "save.folder_off"
    /// Testler değiştirir.
    static var defaults = UserDefaults.standard

    /// Hatırlanan klasör.
    static var remembered: SaveTarget? {
        guard let bm = defaults.data(forKey: KEY), let label = defaults.string(forKey: LABEL_KEY) else { return nil }
        return .folder(bookmark: bm, label: label)
    }

    /// Kaydetme penceresi açılınca seçili gelen yer.
    static var current: SaveTarget {
        guard !defaults.bool(forKey: OFF_KEY), let r = remembered, case let .folder(bm, _) = r else { return .defaultLocation }
        // silinen ya da izni kalkan klasör seçili gelmez
        var stale = false
        return (try? URL(resolvingBookmarkData: bm, bookmarkDataIsStale: &stale)) == nil ? .defaultLocation : r
    }

    /// Seçimi hatırlar (varsayılan seçilse de klasör listede kalır).
    static func use(_ target: SaveTarget) {
        if case let .folder(bm, label) = target { defaults.set(bm, forKey: KEY); defaults.set(label, forKey: LABEL_KEY) }
        defaults.set(target == .defaultLocation, forKey: OFF_KEY)
    }

    /// Klasör seçicinin verdiği adres; izin alınamazsa nil.
    static func target(_ url: URL) -> SaveTarget? {
        let ok = url.startAccessingSecurityScopedResource()
        defer { if ok { url.stopAccessingSecurityScopedResource() } }
        guard let bm = try? url.bookmarkData() else { return nil }
        return .folder(bookmark: bm, label: url.lastPathComponent)
    }
}

/// v66 "Kaydedileceği yer" satırı (Android `SaveLocationSection`): varsayılan (Dosyalar › DrawGuidance), hatırlanan klasör
/// ya da klasör seç.
struct SaveLocationRow: View {
    @Binding var target: SaveTarget
    @State private var picking = false
    @State private var failed = false

    private enum Choice: Hashable { case standard, folder, pick }

    private var folderLabel: String? {
        if case let .folder(_, label) = target { return label }
        if case let .folder(_, label)? = SavedFolder.remembered { return label }
        return nil
    }

    var body: some View {
        Picker(L("save_location"), selection: Binding(get: { target == .defaultLocation ? Choice.standard : .folder }, set: choose)) {
            Text(L("v40_location_default", ImageExporter.FOLDER)).tag(Choice.standard)
            if let folderLabel { Text(folderLabel).tag(Choice.folder) }
            Text(L("v40_location_folder")).tag(Choice.pick)
        }
        .pickerStyle(.menu)
        .accessibilityIdentifier("save_location")
        .fileImporter(isPresented: $picking, allowedContentTypes: [.folder]) { r in
            guard case let .success(url) = r else { return }
            if let t = SavedFolder.target(url) { failed = false; set(t) } else { failed = true }
        }
        if failed { Text(L("v40_location_failed")).font(.caption).foregroundStyle(.red) }
    }

    private func choose(_ c: Choice) {
        switch c {
        case .standard: set(.defaultLocation)
        case .folder: if let f = SavedFolder.remembered { set(f) }
        case .pick: picking = true
        }
    }

    private func set(_ t: SaveTarget) { SavedFolder.use(t); target = t }
}

/// v66 kaydedilen dosyanın yeri ve boyutu ("Kaydedildi: … (…)") ile Paylaş.
struct SavedFileRow: View {
    let image: SavedImage
    let url: URL
    var id = "save_share"

    var body: some View {
        Text(Self.text(image)).font(.caption).accessibilityIdentifier("saved_at")
        ShareLink(item: url) { Label(L("v59_tl_share"), systemImage: "square.and.arrow.up") }.accessibilityIdentifier(id)
    }

    static func text(_ i: SavedImage) -> String {
        L("v56_doc_saved", "\(i.location)/\((i.path as NSString).lastPathComponent)", ByteCountFormatter.string(fromByteCount: i.sizeBytes, countStyle: .file))
    }
}
