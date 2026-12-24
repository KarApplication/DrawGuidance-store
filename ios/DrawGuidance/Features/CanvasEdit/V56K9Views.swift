import SwiftUI

/*
 * v56 K9 (Android `V56K9Ui.kt`): Seç'ten Düzenle'ye taşınan düzenleme araçları, Çiz menüsündeki parıltı/gölge/ışık/doku,
 * doku penceresi (fırça olarak ya da tüm sayfa), gelişmiş çizime yönlendirme sorusu ve geçici tuvalde "Geri dön".
 */

/// Seçime uygulanan düzenleme araçları: Dönüştür, yansıma, sıvılaştır, renk ayarları, Desen yap, Nesne, bağlı kopya, maske.
struct V56SelectionEditItems: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore

    private var hasSelection: Bool { !store.selectedIds.isEmpty }

    var body: some View {
        if vm.v56(.TRANSFORM_PANEL) {
            ChromeButton(icon: "skew", label: L("v56_transform"), enabled: hasSelection, id: "v56_open_transform") { vm.openTransform() }
        }
        if vm.v56(.REFLECTION_LIQUIFY) {
            ChromeButton(icon: "arrow.up.and.down.righttriangle.up.righttriangle.down", label: L("v56_reflection"), enabled: hasSelection, id: "v56_reflection") { vm.reflectSelection() }
            // v64 K1 sıvılaştır piksel aracıdır: yalnız sanatsal çizimde ve çizgi romanda
            if vm.v56(.RASTER_TOOLS) {
                ChromeButton(icon: "water.waves", label: L("v56_liquify"), id: "v56_liquify") { vm.startLiquify() }
            }
        }
        if vm.v56(.COLOR_ADJUST) {
            ChromeButton(icon: "paintpalette", label: L("v56_color_adjust"), enabled: hasSelection, id: "v56_color_adjust_open") { vm.colorAdjustOpen = true }
        }
        if vm.v56(.SYMMETRY) {
            ChromeButton(icon: "square.grid.3x3.fill", label: L("v56_pattern"), enabled: hasSelection, id: "v56_pattern_open") { vm.patternOpen = true }
        }
        if vm.v56(.ADV_ALIGN) || vm.v56(.ADV_EFFECTS) || vm.v56(.ADV_REPEAT) {
            // v56 K9 madde 9: kategoriler alt panelde ayrı düğmeler
            ChromeButton(icon: "square.on.circle", label: L("v56_object_menu"), selected: vm.objectMenuOpen, enabled: hasSelection, id: "v56_object_menu_open") {
                if vm.objectMenuOpen { vm.closeObjectPanels() } else { vm.objectMenuOpen = true }
            }
        }
        if vm.v56(.ADV_REPEAT) {
            ChromeButton(icon: "square.on.square.dashed", label: L("v56_clone"), enabled: hasSelection, id: "v56_clone") { _ = vm.cloneSelection() }
            if hasSelection && vm.selectionHasClone() {
                ChromeButton(icon: "link.badge.plus", label: L("v56_unlink"), id: "v56_unlink") { vm.unlinkClones() }
            }
        }
        if vm.v56(.ADV_APPEARANCE) {
            if hasSelection && vm.selectionHasOpacityMask() {
                ChromeButton(icon: "circle.lefthalf.filled", label: L("v56_release_mask"), id: "v56_release_mask") { vm.releaseOpacityMask() }
            } else {
                ChromeButton(icon: "circle.lefthalf.filled", label: L("v56_opacity_mask"), enabled: store.selection.count >= 2, id: "v56_opacity_mask") { _ = vm.makeOpacityMask() }
            }
        }
    }
}

/// Seçili çizgiler: renk, incelt, kalınlaştır, yumuşat.
struct V56InkEditItems: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore

    var body: some View {
        if !store.selectedIds.isEmpty && vm.selectionKind() == .INK {
            ColorPicker(L("ink_color"), selection: Binding(
                get: { Color(hex: vm.selectedInkColor()) ?? .black },
                set: { vm.recolorSelectedInk($0.hexRGB) }), supportsOpacity: false)
                .labelsHidden()
                .frame(width: 40, height: 38)
                .accessibilityIdentifier("edit_ink_color")
            ChromeButton(icon: "minus", label: L("ink_thinner"), id: "edit_ink_thin") { vm.scaleSelectedInkWidth(0.8) }
            ChromeButton(icon: "plus", label: L("ink_thicker"), id: "edit_ink_thick") { vm.scaleSelectedInkWidth(1.25) }
            ChromeButton(icon: "scribble", label: L("ink_smooth"), id: "edit_ink_smooth") { vm.smoothSelectedInk() }
        }
        // v64 öneriler açıksa seçilen çizimler için düzeltme önerisi (karışık seçimde de; Android ile aynı)
        if !store.selectedIds.isEmpty, vm.selectionKind() == .INK || vm.selectionKind() == .MIXED, vm.offersCorrection() {
            ChromeButton(icon: "wand.and.stars", label: L(vm.selectionKind() == .MIXED || vm.selectedInkCount() >= 2 ? "ink_correct_multi" : "ink_correct"),
                         id: "edit_ink_correct") { vm.suggestInkCorrection() }
        }
    }
}

/// Çiz menüsünde: parıltı fırçası, gölge katmanı, ışık katmanı, doku.
struct V56DrawExtras: View {
    @ObservedObject var vm: EditorViewModel

    var body: some View {
        if vm.v56(.PRESETS) {
            // v56 K10 madde 8: etkin hazır ayar seçili görünür; yeniden dokunmak ya da normal fırça seçmek onu kaldırır
            ChromeButton(icon: "sparkle", label: L("v56_glitter_brush"), selected: vm.drawPreset == "glitter", id: "tool_glitter_brush") {
                if vm.drawPreset == "glitter" { vm.cancelDrawPreset() } else { vm.useGlitterBrush() }
            }
            ChromeButton(icon: "moon", label: L("v56_shadow_layer"), selected: vm.drawPreset == "shadow", id: "tool_shadow_layer") {
                if vm.drawPreset == "shadow" { vm.cancelDrawPreset() } else { _ = vm.addPresetLayer(.SHADOW) }
            }
            ChromeButton(icon: "sun.max", label: L("v56_light_layer"), selected: vm.drawPreset == "light", id: "tool_light_layer") {
                if vm.drawPreset == "light" { vm.cancelDrawPreset() } else { _ = vm.addPresetLayer(.LIGHT) }
            }
        }
        if vm.v56(.GRAIN) {
            ChromeButton(icon: "square.grid.3x3.topleft.filled", label: L("v56_add_texture"), selected: vm.textureToolOpen || vm.drawPreset == "texture", id: "tool_texture") {
                if vm.drawPreset == "texture" { vm.cancelDrawPreset() } else { vm.textureToolOpen = true }
            }
        }
        // v64 K4 sanatsal çizim araçları
        if vm.v56(.ARTISTIC_TOOLS) { V64ArtisticTools(vm: vm, vt: vm.vectorTools, brush: vm.brush); V64KritaDrawTools(vm: vm, store: vm.store) }
        // v64 K4b vektörel çizimin Çiz menüsündeki vektör araçları
        V64VectorDrawTools(vm: vm, vt: vm.vectorTools)
    }
}

/// Doku penceresi: doku seçilir; fırça gibi sürülür ya da etkin katmanın bütün sayfasını kaplar.
struct V56TextureToolSheet: View {
    @ObservedObject var vm: EditorViewModel
    @State private var picked: String = V56Textures.BUILTIN.first ?? ""

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(L("v56_texture_tool_hint")).font(.footnote).foregroundStyle(.secondary)
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 72), spacing: 12)], spacing: 12) {
                        ForEach(V56Textures.BUILTIN, id: \.self) { id in
                            TextureSwatchView(id: id, selected: picked == id) { picked = id }
                                .accessibilityIdentifier("v56_texture_\(id.dropFirst(V56Textures.PREFIX.count))")
                        }
                    }
                    HStack(spacing: 10) {
                        Button {
                            vm.textureToolOpen = false
                            vm.useTextureBrush(picked)
                        } label: { Label(L("v56_texture_as_brush"), systemImage: "paintbrush.pointed").frame(maxWidth: .infinity) }
                            .buttonStyle(.borderedProminent)
                            .accessibilityIdentifier("v56_texture_as_brush")
                        Button {
                            vm.textureToolOpen = false
                            vm.textureFill(picked, wholePage: true)
                        } label: { Label(L("v56_texture_fill_page"), systemImage: "rectangle.fill").frame(maxWidth: .infinity) }
                            .buttonStyle(.bordered)
                            .accessibilityIdentifier("v56_texture_fill_page")
                    }
                }
                .padding()
                .accessibilityElement(children: .contain)
                .accessibilityIdentifier("v56_texture_tool")
            }
            .navigationTitle(L("v56_add_texture"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(L("cancel_button")) { vm.textureToolOpen = false } } }
        }
        .presentationDetents([.medium, .large])
    }
}

/// Gelişmiş çizime yönlendirme sorusu ve Çiz › Doku penceresi.
struct V56K9Sheets: ViewModifier {
    @ObservedObject var vm: EditorViewModel

    func body(content: Content) -> some View {
        content
            .inlineDock(isPresented: $vm.textureToolOpen, height: 340) { V56TextureToolSheet(vm: vm) }
            .alert(L("v56_redirect_title"), isPresented: Binding(get: { vm.shapeRedirect != nil }, set: { if !$0 { vm.dismissShapeRedirect() } })) {
                Button(L("v56_redirect_go")) { vm.confirmShapeRedirect() }.accessibilityIdentifier("shape_redirect_go")
                Button(L("cancel_button"), role: .cancel) { vm.dismissShapeRedirect() }
            } message: {
                Text(L("v56_redirect_body"))
            }
    }
}

/// Geçici tuvalde sol altta "Geri dön": kaydedilmemiş değişiklik varsa kaydedip ya da kaydetmeden dönmek sorulur.
struct V56TempBackButton: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @State private var ask = false

    var body: some View {
        if vm.isTempImageEdit {
            Button {
                if store.canUndo { ask = true } else { vm.discardTempAndBack() }
            } label: {
                Label(L("v56_back_to_source"), systemImage: "arrow.uturn.backward").font(.subheadline.weight(.semibold))
                    .padding(.horizontal, 14).padding(.vertical, 10)
                    .background(Capsule().fill(Color(uiColor: .systemBackground).opacity(0.96)))
                    .overlay(Capsule().stroke(Color.secondary.opacity(0.25), lineWidth: 1))
                    .shadow(color: .black.opacity(0.12), radius: 6, y: 2)
            }
            .buttonStyle(.plain)
            .padding(12)
            .accessibilityIdentifier("temp_back")
            .confirmationDialog(L("v56_back_unsaved_title"), isPresented: $ask, titleVisibility: .visible) {
                Button(L("v56_save_and_back")) { vm.commitTempImage() }.accessibilityIdentifier("temp_back_save")
                Button(L("v56_discard_and_back"), role: .destructive) { vm.discardTempAndBack() }.accessibilityIdentifier("temp_back_discard")
                Button(L("cancel_button"), role: .cancel) {}
            } message: {
                Text(L("v56_back_unsaved_body"))
            }
        }
    }
}

/// v56 K10 madde 3: seçimin sağ üst köşesinde küçük çarpı; dokununca seçim kalkar.
struct V56SelectionCancel: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @ObservedObject var viewport: ViewportState
    @ObservedObject var transform: TransformController

    private var box: CGRect? {
        guard transform.state == nil, vm.mode == .SELECT || vm.mode == .EDIT_PICK || vm.mode == .MOVE || vm.mode == .SCALE || vm.mode == .ROTATE,
              let strokes = store.canvas?.strokes, let b = ElementOps.selectionBounds(strokes, store.selectedIds) else { return nil }
        let r = viewport.toScreen(b)
        return CGRect(x: CGFloat(r.left), y: CGFloat(r.top), width: CGFloat(r.width), height: CGFloat(r.height))
    }

    var body: some View {
        GeometryReader { geo in
            if let b = box {
                let size: CGFloat = 26
                let x = min(max(b.maxX + 4, 4), geo.size.width - size - 4)
                let y = min(max(b.minY - 4 - size, 4), geo.size.height - size - 4)
                Button { vm.selection.clear() } label: {
                    Image(systemName: "xmark").font(.system(size: 12, weight: .bold)).foregroundStyle(.primary)
                        .frame(width: size, height: size)
                        .background(Circle().fill(Color(uiColor: .systemBackground)))
                        .overlay(Circle().stroke(Color.secondary.opacity(0.35), lineWidth: 1))
                        .shadow(color: .black.opacity(0.18), radius: 3, y: 1)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(L("clear_selection"))
                .accessibilityIdentifier("selection_cancel")
                .position(x: x + size / 2, y: y + size / 2)
            }
        }
    }
}
