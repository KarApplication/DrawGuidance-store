import SwiftUI

/// v40 sayfa ayarları penceresi (Android `PageSettingsSheet`): sayfa numarası, üst ve alt bilgi; v64 K23 not almada ders kapsamı.
struct PageSettingsSheet: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @Environment(\.dismiss) private var dismiss

    private var settings: PageSettings { store.canvas?.pageSettings ?? PageSettings() }
    private func bind<T>(_ key: WritableKeyPath<PageSettings, T>) -> Binding<T> {
        Binding(get: { settings[keyPath: key] }, set: { v in var s = settings; s[keyPath: key] = v; vm.v40.setPageSettings(s) })
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Toggle(L("v40_page_numbers"), isOn: bind(\.pageNumbers)).accessibilityIdentifier("page_numbers_switch")
                    if settings.pageNumbers {
                        Picker(L("v40_number_position"), selection: bind(\.numberAtTop)) { Text(L("v40_bottom")).tag(false); Text(L("v40_top")).tag(true) }.pickerStyle(.segmented)
                        align(bind(\.numberAlign))
                        Picker(L("v40_number_format"), selection: bind(\.numberFormat)) {
                            Text("1").tag(PageNumberFormat.NUMBER)
                            Text("1 / \(max(store.canvas?.pageCount ?? 1, 1))").tag(PageNumberFormat.NUMBER_OF_TOTAL)
                        }
                    }
                } footer: { Text(L("v40_page_settings_hint")) }
                text("v40_header", "v40_header_hint", bind(\.header), bind(\.headerAlign), bind(\.headerSize)).accessibilityIdentifier("header_text")
                text("v40_footer", "v40_footer_hint", bind(\.footer), bind(\.footerAlign), bind(\.footerSize)).accessibilityIdentifier("footer_text")
                if store.canvas?.kind.isNotes == true {
                    Section {
                        Toggle(L("v64_lessons_switch"), isOn: Binding(get: { !settings.basicLessons }, set: { on in var s = settings; s.basicLessons = !on; vm.v40.setPageSettings(s) }))
                            .accessibilityIdentifier("page_lessons_switch")
                    } footer: { Text(L("v64_lessons_hint")) }
                }
            }
            .navigationTitle(L("v40_page_settings"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("v40_done")) { dismiss() }.accessibilityIdentifier("page_settings_done") } }
        }
        .accessibilityIdentifier("page_settings_sheet")
    }

    private func align(_ b: Binding<PageAlign>) -> some View {
        Picker(L("v40_align_center"), selection: b) {
            Text(L("v40_align_left")).tag(PageAlign.LEFT); Text(L("v40_align_center")).tag(PageAlign.CENTER); Text(L("v40_align_right")).tag(PageAlign.RIGHT)
        }.pickerStyle(.segmented)
    }

    private func text(_ title: String, _ hint: String, _ value: Binding<String>, _ a: Binding<PageAlign>, _ size: Binding<PageTextSize>) -> some View {
        Section(L(title)) {
            TextField(L(hint), text: value)
            if !value.wrappedValue.isBlank {
                align(a)
                Picker(L("v40_text_size"), selection: size) {
                    Text(L("v40_size_small")).tag(PageTextSize.SMALL); Text(L("v40_size_medium")).tag(PageTextSize.MEDIUM); Text(L("v40_size_large")).tag(PageTextSize.LARGE)
                }.pickerStyle(.segmented)
            }
        }
    }
}
