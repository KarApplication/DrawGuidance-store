import SwiftUI

/// v64 K1 foto düzenleme modu kalktı: sanatsal çizimde ve çizgi romanda seçili resme filtre, efekt (hazır görünüm) ve arka
/// plan kaldırma bu pencereden uygulanır (Android `ImageToolsSheets` ile aynı işlemler). Vektörel çizimde resim
/// sanatsal çizimde düzenlenir ("Sanatsal çizimde düzenle").
struct V64ImageToolsSheet: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var images: ImageController
    @Environment(\.dismiss) private var dismiss

    private static let filters: [(ComicFilter, String)] = [
        (.COMIC, "filter_comic"), (.HALFTONE, "filter_halftone"), (.MANGA, "filter_manga"), (.POP, "filter_pop"),
    ]

    var body: some View {
        NavigationStack {
            List {
                Section(L("image_filter")) {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(Self.filters, id: \.0) { f, key in
                                Button(L(key)) { images.filterSelected(f); dismiss() }
                                    .buttonStyle(.bordered).accessibilityIdentifier("v64_image_filter_\(f.rawValue.lowercased())")
                            }
                        }
                    }
                }
                Section(L("image_effects_looks")) {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 96), spacing: 8)], spacing: 8) {
                        ForEach(ImageLook.allCases.filter { $0 != .NONE }, id: \.self) { look in
                            Button(L("look_" + look.rawValue.lowercased())) { images.effectsSelected(look, ImageAdjust()); dismiss() }
                                .buttonStyle(.bordered).frame(maxWidth: .infinity)
                                .accessibilityIdentifier("v64_image_look_\(look.rawValue.lowercased())")
                        }
                    }
                }
                Section(L("bg_remove_title")) {
                    Text(L("bg_remove_hint")).font(.caption).foregroundStyle(.secondary)
                    Button(L("bg_remove")) { images.removeBackgroundSelected(BackgroundOptions()); dismiss() }
                        .buttonStyle(.borderedProminent).accessibilityIdentifier("v64_image_bg_remove")
                }
            }
            .disabled(images.filtering)
            .navigationTitle(L("image_effects_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(L("close")) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
        .accessibilityIdentifier("v64_image_tools")
    }
}

/// v64 K1 resim düzenlemenin yeri (not alma, çizgi roman): sanatsal çizimde (geçici tuval) ya da çizgi romanda burada.
struct ImageEditChoiceView: View {
    let comic: Bool
    let onPick: (ImageEditChoice) -> Void
    var body: some View {
        NavigationStack {
            List {
                row(.ARTISTIC, "paintbrush", "v64_image_edit_artistic")
                if comic { row(.HERE, "crop", "v52_image_edit_choice_here") }
            }
            .navigationTitle(L("v52_image_edit_choice_title"))
            .navigationBarTitleDisplayMode(.inline)
        }
        .presentationDetents([.medium])
        .accessibilityIdentifier("image_edit_choice")
    }

    private func row(_ c: ImageEditChoice, _ icon: String, _ key: String) -> some View {
        Button { onPick(c) } label: {
            HStack(spacing: 14) {
                Image(systemName: icon).font(.title2).foregroundStyle(Color.accentColor).frame(width: 32)
                VStack(alignment: .leading, spacing: 2) {
                    Text(L(key)).font(.headline).foregroundStyle(.primary)
                    Text(L(key + "_hint")).font(.caption).foregroundStyle(.secondary)
                }
            }
            .padding(.vertical, 4)
        }
        .accessibilityIdentifier("image_edit_choice_\(c.rawValue.lowercased())")
    }
}

/// v52 resim düzenlemenin yapılacağı yer; v64 K1 foto düzenleme kalktı, gelişmiş çizim yerine sanatsal çizim.
enum ImageEditChoice: String { case ARTISTIC, HERE }
