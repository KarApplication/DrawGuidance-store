import SwiftUI
import UIKit

/// v59 C9 "Paket içerikleri" (Android `PackWindows` ve `PackItemsSheet`): sunucudan inmiş paketlerin, kendi hazır
/// penceresi olmayan resimleri (çizgi romanda diyalog kutuları ve şekiller; not almada şekiller ve diyagramlar; resimde
/// şekiller). Pencere ve paket seçilir, dokunulan resim tuvale eklenir. Çizgi romanın nesne, efekt, mekân ve
/// karakterleri kendi pencerelerindedir (`ComicPacks`).
@MainActor
enum PackWindows {
    /// Bu modda "Paket içerikleri"nde gösterilen pencereler.
    static func forMode(_ mode: String) -> [String] {
        switch mode.uppercased() {
        case "COMIC": return ["balloons", "shapes"]
        case "NOTES": return ["shapes", "diagrams"]
        case "ART": return ["shapes"]
        default: return []
        }
    }

    /// Pencerede gösterilecek (paket, öğe) çiftleri; taban paketlerin uygulamada zaten olan öğeleri atlanır.
    static func items(_ packs: [PackStore.Pack], mode: String, window: String) -> [(pack: PackStore.Pack, item: PackStore.Item)] {
        packs.filter { $0.mode.caseInsensitiveCompare(mode) == .orderedSame }.flatMap { p -> [(pack: PackStore.Pack, item: PackStore.Item)] in
            let base = BasePacks.isBase(p.id)
            return p.items(window).filter { !base || !builtin(window, $0.id) }.map { (pack: p, item: $0) }
        }
    }

    private static var shapeIdsCache: Set<String>?

    /// Uygulamanın şekil penceresindeki öğelerin paket kimlikleri.
    private static var shapeIds: Set<String> {
        if let c = shapeIdsCache { return c }
        let ids = Set(CanvasKind.allCases.flatMap { ShapePicker.categories($0).flatMap(\.items) }.map(BasePacks.itemId))
        shapeIdsCache = ids
        return ids
    }

    /// Uygulamanın kendi penceresinde zaten olan öğe mi (taban paket kimlikleri).
    static func builtin(_ window: String, _ itemId: String) -> Bool {
        switch window {
        case "balloons": return BalloonStyle.allCases.contains { "balloon-" + $0.rawValue.lowercased() == itemId }
        case "diagrams": return DiagramKind.allCases.contains { "diagram-" + $0.rawValue.lowercased() == itemId }
        case "shapes": return shapeIds.contains(itemId)
        default: return false
        }
    }

    static func hasAny(_ packs: [PackStore.Pack], mode: String) -> Bool {
        forMode(mode).contains { !items(packs, mode: mode, window: $0).isEmpty }
    }

    static func titleKey(_ window: String) -> String {
        switch window {
        case "balloons": return "v43_pack_window_balloons"
        case "diagrams": return "v43_pack_window_diagrams"
        default: return "v43_pack_window_shapes"
        }
    }

    /// Uygulamadaki gelen kutusunun kurulu paketleri (testlerde gelen kutusu çalışmaz: boş).
    static var installed: [PackStore.Pack] { InboxTasks.disabled ? [] : InboxCenter.shared.packs.packs }
}

/// "Paket içerikleri" penceresi: pencere seçimi ve resim ızgarası; dokunulan resim tuvale eklenir.
@MainActor
struct PackItemsWindow: View {
    @ObservedObject var vm: EditorViewModel
    let mode: String
    /// Paketler (nil: gelen kutusunun kurulu paketleri).
    var packs: [PackStore.Pack]? = nil
    @State private var window = ""
    @Environment(\.dismiss) private var dismiss

    private var all: [PackStore.Pack] { packs ?? PackWindows.installed }
    private var windows: [String] { PackWindows.forMode(mode).filter { !PackWindows.items(all, mode: mode, window: $0).isEmpty } }

    var body: some View {
        let current = window.isEmpty ? (windows.first ?? "shapes") : window
        WindowFrame(title: L("v43_add_packs")) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(windows, id: \.self) { w in
                        Button(L(PackWindows.titleKey(w))) { window = w }
                            .buttonStyle(.bordered)
                            .tint(w == current ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("pack_window_\(w)")
                    }
                }
            }
            let list = PackWindows.items(all, mode: mode, window: current)
            if list.isEmpty {
                Text(L("v43_pack_empty")).font(.body).foregroundStyle(.secondary)
            } else {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 96), spacing: 10)], spacing: 10) {
                    ForEach(Array(list.enumerated()), id: \.offset) { _, entry in
                        Button {
                            vm.insertPackImage(entry.pack.file(entry.item).path, entry.item.w, entry.item.h)
                            dismiss()
                        } label: {
                            VStack(spacing: 4) {
                                Group {
                                    if let img = UIImage(contentsOfFile: entry.pack.file(entry.item).path) {
                                        Image(uiImage: img).resizable().scaledToFit()
                                    } else {
                                        Image(systemName: "photo").foregroundStyle(.secondary)
                                    }
                                }
                                .frame(maxWidth: .infinity).aspectRatio(1, contentMode: .fit)
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                                Text(entry.item.title).font(.caption2).lineLimit(2).multilineTextAlignment(.center)
                            }
                            .padding(4)
                        }
                        .buttonStyle(.plain)
                        .accessibilityIdentifier("pack_item_\(entry.pack.id)_\(entry.item.id)")
                    }
                }
            }
        }
        .accessibilityIdentifier("pack_items_sheet")
    }
}
