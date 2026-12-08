import SwiftUI
import PhotosUI
import UniformTypeIdentifiers

/// v56 aşama 11 **3B Çizim** ekranı (Android `Sketch3DScreen`): üst çubuk (geri, ad, geri al/yinele, katmanlar,
/// özellikler, kaydet, menü), sahne (Metal ya da yazılım çizici, üstte düzlem ve işaretler), moda göre araç satırı ve
/// alt mod çubuğu (Çiz · Düzlem · Seç · Ekle · Görünüm).
struct Sketch3DView: View {
    @StateObject private var vm: Sketch3DModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.scenePhase) private var scenePhase
    @State private var panel: Panel?
    @State private var renaming = false
    @State private var savingAs = false
    @State private var nameText = ""
    @State private var exportOpen = false
    @State private var exitAsk = false
    @State private var toast: String?
    @State private var videoOpen = false
    /// v58 B7.1 model içe aktarma seçicisi.
    @State private var importOpen = false
    /// v59 C7 örnek çizim açılmadan önce kaydedilmemiş değişiklik sorusu.
    @State private var exampleAsk = false
    /// v56 ilk açılışta 4 sayfalık tanıtım (menüden yeniden açılır).
    @State private var introOpen = false
    /// v59 madde 6 ve 7: gömülü örnek modeller penceresi; seçili fırça kategorisi (nil: seçili fırçanınki).
    @State private var samplesOpen = false
    @State private var brushCategory: String?
    private var showIntro = true
    static let INTRO_KEY = "sketch3d.intro_seen_v56"
    @State private var shareURL: URL?
    var onBack: (() -> Void)?
    /// v56 aşama 12 tuvalden açıldıysa "Tuvale ekle": PNG tuvale verilir, ekran kapanır.
    var onAddToCanvas: ((Data) -> Void)?

    enum Panel: String, Identifiable { case layers, props, brush, guide, light, paint; var id: String { rawValue } }

    init(repository: Model3DRepository?, modelId: String?, initialName: String? = nil, onBack: (() -> Void)? = nil, onAddToCanvas: ((Data) -> Void)? = nil) {
        _vm = StateObject(wrappedValue: Sketch3DModel(repository: repository, modelId: modelId, initialName: initialName,
                                                      recent: EditorDependencies.shared.recent, images: EditorDependencies.shared.images))
        self.onBack = onBack
        self.onAddToCanvas = onAddToCanvas
    }

    /// Testler ve önizleme için hazır modelle.
    init(model: Sketch3DModel, onBack: (() -> Void)? = nil, showIntro: Bool = false) {
        _vm = StateObject(wrappedValue: model)
        self.onBack = onBack
        self.showIntro = showIntro
    }

    var body: some View {
        VStack(spacing: 0) {
            topBar
            ZStack(alignment: .top) {
                if vm.model != nil {
                    Sketch3DViewport(vm: vm)
                } else {
                    ProgressView(L("loading_model")).frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                if vm.mode == .PLANE || vm.mode == .DRAW, vm.model != nil, vm.planeTilted() {
                    Text(L("sk3_plane_tilted"))
                        .font(.footnote.weight(.semibold)).padding(.horizontal, 12).padding(.vertical, 6)
                        .background(Color.orange.opacity(0.9), in: Capsule()).foregroundStyle(.white)
                        .padding(.top, 8)
                        .accessibilityIdentifier("sketch3d_tilt_warning")
                }
                // v59 C5 2B doku görünümü
                if vm.uvView, vm.model != nil {
                    HStack { Spacer(); UvTexturePanel3(vm: vm).padding(8) }
                }
                if let t = toast {
                    Text(t).font(.footnote).padding(.horizontal, 14).padding(.vertical, 8)
                        .background(.ultraThinMaterial, in: Capsule()).padding(.top, 44)
                        .transition(.opacity)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            toolRow
            modeBar
        }
        .background(Color(uiColor: .systemBackground))
        .navigationBarHidden(true)
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("sketch3d_screen")
        // v59 C5 sunucudan inen örnek model paketleri
        // v59 C2 Pencil Pro sıkma: fırça ayarlarını açar/kapatır (sistemde seçilen eylem buysa)
        .onChange(of: vm.squeezeOpensBrush) { _ in panel = panel == .brush ? nil : .brush }
        .sheet(item: $panel) { p in
            NavigationStack {
                ScrollView {
                    switch p {
                    case .layers: LayersPanel3(vm: vm)
                    case .props: PropsPanel3(vm: vm)
                    case .brush: BrushPanel3(vm: vm)
                    case .guide: GuidePanel3(vm: vm)
                    case .light: LightPanel3(vm: vm)
                    case .paint: PaintPanel3(vm: vm)
                    }
                }
                .navigationTitle(L(p == .layers ? "sk3_layers" : p == .brush ? "v58_sk_brush_settings" : p == .guide ? "v58_sk_guides"
                                   : p == .light ? "v58_sk_light_studio" : p == .paint ? "v58_sk_paint_settings" : "sk3_props"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button(L("close")) { panel = nil } } }
            }
            .presentationDetentsCompat()
            .accessibilityIdentifier("sketch3d_panel")
        }
        .sheet(isPresented: $exportOpen) { ImageExportSheet3(vm: vm) }
        .sheet(isPresented: $videoOpen) { VideoSheet3(vm: vm) }
        // v59 son teslim: video penceresi kapalıyken de kayıt ilerlemesi ve durdurma
        .overlay(alignment: .top) {
            if let p = vm.videoProgress, !videoOpen {
                HStack(spacing: 10) {
                    ProgressView(value: Double(p)).frame(width: 90)
                    Text(L("v59b_sk_video_saving", Int((p * 100).rounded()))).font(.caption.monospacedDigit())
                    Button(L("v59b_sk_video_stop")) { vm.cancelVideo() }.font(.caption.weight(.semibold))
                        .accessibilityIdentifier("sketch3d_video_cancel_bar")
                }
                .padding(.horizontal, 14).padding(.vertical, 8)
                .background(.regularMaterial, in: Capsule())
                .padding(.top, 60)
                .accessibilityIdentifier("sketch3d_video_progress_bar")
            }
        }
        .sheet(isPresented: $samplesOpen) { SampleModelsSheet3(vm: vm) }
        // v58 B7.1 OBJ (MTL ve dokularıyla), GLB ve USDZ
        .fileImporter(isPresented: $importOpen, allowedContentTypes: [.data, .item], allowsMultipleSelection: true) { r in
            guard case .success(let urls) = r else { return }
            var files: [String: [UInt8]] = [:]
            for url in urls.prefix(24) {
                let access = url.startAccessingSecurityScopedResource()
                defer { if access { url.stopAccessingSecurityScopedResource() } }
                if let size = (try? url.resourceValues(forKeys: [.fileSizeKey]))?.fileSize, size > 96 << 20 { continue }
                if let d = try? Data(contentsOf: url) { files[url.lastPathComponent] = [UInt8](d) }
            }
            if !files.isEmpty { vm.importModel(files) }
        }
        .sheet(isPresented: $introOpen, onDismiss: { UserDefaults.standard.set(true, forKey: Self.INTRO_KEY) }) {
            IntroSheet3 { introOpen = false }
        }
        .onChangeCompat(of: scenePhase) { _, p in if p == .background { vm.autosave() } }
        #if DEBUG
        // Mağaza görüntüsü (Aralık 2026): `-dgSketch3D` örnek eskizi açar; `-dgSketchPaint` ile örnek vazo eklenip boyanır
        .task {
            let a = ProcessInfo.processInfo.arguments
            guard a.contains("-dgSketch3D") else { return }
            for _ in 0..<60 where vm.currentView() == nil { try? await Task.sleep(nanoseconds: 250_000_000) }
            try? await Task.sleep(nanoseconds: 1_500_000_000)
            if a.contains("-dgSketchPaint") {
                // Vazo eklenemezse (model geç yüklenirse) birkaç kez denenir; sonuç günlüğe yazılır
                for attempt in 1...4 {
                    StoreShots3D.paint(vm)
                    let n = vm.model?.parts.count ?? -1
                    NSLog("DGSHOT paint attempt=\(attempt) parts=\(n) layers=\(vm.model?.layers.count ?? -1) catalog=\(Catalog3D.byId("draw.vase") != nil)")
                    if n > 0 { break }
                    try? await Task.sleep(nanoseconds: 1_000_000_000)
                }
            } else { StoreShots3D.example(vm) }
            // Reklam videosu (Aralık 2026): `-dgLight ID` örnek eskize hazır ışık ortamı uygular
            if let i = a.firstIndex(of: "-dgLight"), i + 1 < a.count {
                try? await Task.sleep(nanoseconds: 800_000_000)
                vm.applyLightPreset(a[i + 1])
                NSLog("DGSHOT light=\(a[i + 1])")
            }
        }
        #endif
        .onAppear {
            if showIntro && !ProcessInfo.processInfo.arguments.contains("-uiTesting") && !UserDefaults.standard.bool(forKey: Self.INTRO_KEY) { introOpen = true }
        }
        .sheet(item: Binding(get: { shareURL.map { ShareItem3(url: $0) } }, set: { shareURL = $0?.url })) { item in ShareSheet(items: [item.url]) }
        .alert(L("model3d_rename"), isPresented: $renaming) {
            TextField(L("model3d_name"), text: $nameText)
            Button(L("cancel_button"), role: .cancel) {}
            Button(L("model3d_rename")) { vm.rename(nameText) }
        }
        .alert(L("model3d_save_as"), isPresented: $savingAs) {
            TextField(L("model3d_name"), text: $nameText)
            Button(L("cancel_button"), role: .cancel) {}
            Button(L("model3d_save")) { vm.saveAs(nameText) }
        }
        .alert(L("v59_example_ask_title"), isPresented: $exampleAsk) {
            Button(L("v59_example_save_open")) { vm.openExample(saveFirst: true) }
            Button(L("v59_example_discard_open"), role: .destructive) { vm.openExample() }
            Button(L("cancel_button"), role: .cancel) {}
        } message: { Text(L("v59_example_ask_text")) }
        .alert(L("model3d_exit_title"), isPresented: $exitAsk) {
            Button(L("model3d_save")) { vm.save(exitAfter: true) }
            Button(L("model3d_discard"), role: .destructive) { leave() }
            Button(L("cancel_button"), role: .cancel) {}
        } message: { Text(L("model3d_exit_text")) }
        .onChange(of: vm.event) { e in
            guard let e else { return }
            vm.event = nil
            switch e {
            case .saved(let name): show(L("model3d_saved", name))
            case .exit: leave()
            case .message(let m): show(m)
            case .videoSaved:
                // v59 son teslim: video seçilen yere ve Kaydedilenler'e yazıldı; paylaşım penceresi kendiliğinden açılmaz
                show(vm.videoSavedAt.map { L("v59b_sk_video_saved_at", $0) } ?? L("sk3_video_saved"))
            case .modelExported(let url):
                show(L("v58_sk_model_exported"))
                shareURL = url
            }
        }
    }

    private func show(_ text: String) {
        withAnimation { toast = text }
        let t = text
        Task { @MainActor in
            try? await Task.sleep(nanoseconds: 2_200_000_000)
            if toast == t { withAnimation { toast = nil } }
        }
    }

    private func leave() { if let onBack { onBack() } else { dismiss() } }

    // MARK: üst çubuk

    private var topBar: some View {
        HStack(spacing: 4) {
            // v59 son teslim: çıkışta soru sorulmaz, çizim kendiliğinden kaydedilir
            Button { vm.autosave(exit: true) } label: { Image(systemName: "chevron.backward").frame(width: 40, height: 40) }
                .accessibilityLabel(L("back"))
            Text(vm.model?.name ?? L("sk3_title")).font(.headline).lineLimit(1)
                .onTapGesture { nameText = vm.model?.name ?? ""; renaming = true }
            Spacer()
            Button { vm.undo() } label: { Image(systemName: "arrow.uturn.backward").frame(width: 38, height: 40) }
                .disabled(!vm.canUndo).accessibilityLabel(L("undo")).accessibilityIdentifier("sketch3d_undo")
            Button { vm.redo() } label: { Image(systemName: "arrow.uturn.forward").frame(width: 38, height: 40) }
                .disabled(!vm.canRedo).accessibilityLabel(L("redo")).accessibilityIdentifier("sketch3d_redo")
            Button { panel = .layers } label: { Image(systemName: "square.3.layers.3d").frame(width: 38, height: 40) }
                .accessibilityLabel(L("sk3_layers")).accessibilityIdentifier("sketch3d_layers")
            Button { panel = .props } label: { Image(systemName: "slider.horizontal.3").frame(width: 38, height: 40) }
                .accessibilityLabel(L("sk3_props")).accessibilityIdentifier("sketch3d_props")
            Button { vm.save() } label: { Image(systemName: "square.and.arrow.down").frame(width: 38, height: 40) }
                .accessibilityLabel(L("model3d_save")).accessibilityIdentifier("sketch3d_save")
            Menu {
                // v56 K9 madde 2: menü alt gruplara ayrıldı (Dosya, Dışa aktar, Görünüm, Yardım)
                Section(L("v56_sk_menu_file")) {
                    Button(L("model3d_rename")) { nameText = vm.model?.name ?? ""; renaming = true }
                    Button(L("model3d_save_as")) { nameText = vm.model?.name ?? ""; savingAs = true }
                    // v58 B7.1 model içe aktarma
                    Button(L("v58_sk_import_model") + " · USDZ") { importOpen = true }.accessibilityIdentifier("sketch3d_import_model")
                    // v59 C7 örnek çizim yalnız buradan (ve 3B Çizimlerim'den) açılır
                    Button(L("v59_example_open")) {
                        if vm.dirty, vm.model?.isEmpty == false { exampleAsk = true } else { vm.openExample() }
                    }.accessibilityIdentifier("sketch3d_open_example")
                    // v59 madde 6: örnek modeller gömülü ve alttaki Ekle menüsünde (burada değil)
                }
                Section(L("v56_sk_menu_export")) {
                    Button(L("model3d_export_image")) { exportOpen = true }.accessibilityIdentifier("sketch3d_export_image")
                    Button(L("sk3_video")) { videoOpen = true }.accessibilityIdentifier("sketch3d_video")
                    // v58 B7.7 dokulu GLB
                    Button(L("v58_sk_export_glb")) { vm.exportGlb(outDir: FileManager.default.temporaryDirectory.appendingPathComponent("sketch3d-export")) }
                        .accessibilityIdentifier("sketch3d_export_glb")
                    // v59 C5 dokulu OBJ (ZIP) ve USDZ
                    Button(L("v59_sk_export_obj")) { vm.exportTextured(usdz: false, outDir: FileManager.default.temporaryDirectory.appendingPathComponent("sketch3d-export")) }
                        .accessibilityIdentifier("sketch3d_export_obj")
                    Button(L("v59_sk_export_usdz")) { vm.exportTextured(usdz: true, outDir: FileManager.default.temporaryDirectory.appendingPathComponent("sketch3d-export")) }
                        .accessibilityIdentifier("sketch3d_export_usdz")
                    if let add = onAddToCanvas {
                        Button(L("sk3_add_to_canvas")) {
                            Task { if let png = await vm.canvasImage() { if vm.dirty { vm.save() }; add(png) } }
                        }.accessibilityIdentifier("sketch3d_add_to_canvas")
                    }
                }
                Section(L("v56_sk_menu_view")) {
                    Button(L("model3d_fit")) { vm.fitView() }
                }
                Section(L("v56_sk_menu_help")) {
                    Button { introOpen = true } label: { Label(L("sk3_intro_menu"), systemImage: "info.circle") }
                        .accessibilityIdentifier("sketch3d_intro_menu")
                }
            } label: { Image(systemName: "ellipsis.circle").frame(width: 38, height: 40) }
                .accessibilityLabel(L("more_options"))
        }
        .padding(.horizontal, 6)
        .frame(height: 48)
    }

    // MARK: araç satırı

    /// v58 B1.13 fırça ön ayarları (kimlik, ad, simge).
    static let BRUSH_PRESETS: [(String, String, String)] = [
        (BrushStyle3.PEN, "sk3_pen", "pencil"), (BrushStyle3.INK, "sk3_ink", "pencil.tip"), (BrushStyle3.MARKER, "sk3_marker", "highlighter"),
        (BrushStyle3.WIDE, "sk3_wide", "paintbrush.pointed"), (BrushStyle3.GRAPHITE, "v58_sk_graphite", "pencil.line"),
        (BrushStyle3.CHARCOAL, "v58_sk_charcoal", "scribble"), (BrushStyle3.GOUACHE, "v58_sk_gouache", "paintbrush"),
        (BrushStyle3.WATERCOLOR, "v58_sk_watercolor", "drop"), (BrushStyle3.SPRAY, "v58_sk_spray", "aqi.medium"),
        (BrushStyle3.CALLIGRAPHY, "v58_sk_calligraphy", "pencil.and.outline"),
        // v59 C1.11 fırça kütüphanesi
        (BrushStyle3.PASTEL, "v59_sk_pastel", "paintbrush"), (BrushStyle3.FELT, "v59_sk_felt", "highlighter"),
        (BrushStyle3.OIL, "v59_sk_oil", "paintbrush.pointed"), (BrushStyle3.BALLPOINT, "v59_sk_ballpoint", "pencil"),
        (BrushStyle3.CHROME, "v59_sk_chrome", "sparkles"), (BrushStyle3.LEAVES, "v59_sk_leaves", "leaf"),
        (BrushStyle3.STARS, "v59_sk_stars", "star"),
    ]

    @ViewBuilder private var toolRow: some View {
        ChipRow3 {
            switch vm.mode {
            case .DRAW:
                group("v56_sk_grp_brush", "paintbrush")
                // v59 madde 7: fırçalar kategorilerde (Kalemler, Mürekkep, Boya, Kuru boya, Efekt; kişisel fırçalar ayrı);
                // her fırça ucunu temsil eden küçük, saydam zeminli simgeyle
                ForEach(categoryIds, id: \.self) { id in
                    Chip3(L("v59b_sk_cat_\(id)"), currentCategory == id) { brushCategory = id }
                        .accessibilityIdentifier("sketch3d_brush_cat_\(id)")
                }
                if currentCategory == Self.PERSONAL_CATEGORY {
                    ForEach(vm.personal, id: \.id) { b in
                        glyphTool(b.name, TipGlyphs.forStyle3(b.style), vm.tool == .PEN && vm.personalId == b.id, "sketch3d_brush_personal_\(b.id)") { vm.setPersonal(b.id) }
                    }
                } else {
                    ForEach(categoryPresets, id: \.0) { p in
                        glyphTool(L(p.1), TipGlyphs.forStyle3(BrushStyle3.preset(p.0)),
                                  vm.tool == .PEN && vm.personalId == nil && vm.brushStyle.preset == p.0, "sketch3d_brush_\(p.0)") { vm.setPreset(p.0) }
                    }
                }
                tool(L("v58_sk_brush_settings"), "slider.horizontal.3", panel == .brush, "sketch3d_opt_brush") { panel = .brush }
                // v58 B4 çizim kılavuzları: simetri, yaslama, yüzeye çiz
                tool(L("v58_sk_guides"), "grid", panel == .guide || vm.symmetry.active || vm.assist != Assist3.off || vm.surfaceDraw,
                     "sketch3d_opt_guide") { panel = .guide }
                group("v56_sk_grp_paint", "drop")
                tool(L("sk3_fill"), "drop.fill", vm.tool == .FILL, "sketch3d_fill") { vm.setTool(.FILL) }
                tool(L("sk3_eraser"), "eraser", vm.tool == .ERASER, "sketch3d_eraser") { vm.setTool(.ERASER) }
                // v59 C1.12 leke
                tool(L("v59_sk_smudge"), "hand.draw", vm.tool == .SMUDGE, "sketch3d_smudge") { vm.setTool(.SMUDGE) }
                // v58 B7.3 modelin yüzeyine boyama ve ayarları
                tool(L("v58_sk_paint_model"), "paintbrush.pointed.fill", vm.tool == .PAINT, "sketch3d_paint") { vm.setTool(.PAINT) }
                tool(L("v58_sk_paint_settings"), "slider.horizontal.below.square.filled.and.square", panel == .paint, "sketch3d_opt_paint") { panel = .paint }
                // v59 madde 4: paletin yanında renk seçici
                CustomColorButton3(selected: vm.color) { vm.setColor($0) }.accessibilityIdentifier("sketch3d_color_custom")
                ColorRow3(selected: vm.color) { vm.setColor($0) }.frame(maxWidth: 260)
            case .PLANE:
                group("v56_sk_grp_plane_preset", "square.grid.3x3")
                tool(L("sk3_plane_front"), "square", vm.plane.id == "front", "sketch3d_plane_front") { vm.setPlanePreset(.FRONT) }
                tool(L("sk3_plane_side"), "square.righthalf.filled", vm.plane.id == "side", "sketch3d_plane_side") { vm.setPlanePreset(.SIDE) }
                tool(L("sk3_plane_top"), "square.bottomhalf.filled", vm.plane.id == "top", "sketch3d_plane_top") { vm.setPlanePreset(.TOP) }
                tool(L("sk3_plane_camera"), "camera", vm.plane.id == "camera", "sketch3d_plane_camera") { vm.planeToCamera() }
                group("v56_sk_grp_plane_rotate", "rotate.3d")
                tool(L("sk3_tilt_fwd"), "rotate.3d", false, "sketch3d_plane_tilt") { vm.rotatePlane(0, PlaneSnap.STEP_DEG) }
                tool(L("sk3_turn_side"), "arrow.left.and.right.righttriangle.left.righttriangle.right", false, "sketch3d_plane_turn") { vm.rotatePlane(1, PlaneSnap.STEP_DEG) }
                tool(L("sk3_spin"), "arrow.clockwise", false, "sketch3d_plane_spin") { vm.rotatePlane(2, PlaneSnap.STEP_DEG) }
            case .SELECT:
                group("v56_sk_grp_transform", "arrow.up.and.down.and.arrow.left.and.right")
                tool(L("sk3_xf_move"), "arrow.up.and.down.and.arrow.left.and.right", vm.xform == .MOVE, "sketch3d_xf_move") { vm.setXform(.MOVE) }
                tool(L("sk3_xf_rotate"), "rotate.right", vm.xform == .ROTATE, "sketch3d_xf_rotate") { vm.setXform(.ROTATE) }
                tool(L("sk3_xf_scale"), "arrow.up.left.and.arrow.down.right", vm.xform == .SCALE, "sketch3d_xf_scale") { vm.setXform(.SCALE) }
                if vm.xform == .ROTATE {
                    ForEach(0..<3, id: \.self) { a in Chip3(["X", "Y", "Z"][a], vm.axis == a) { vm.setAxis(a) } }
                }
                group("v56_sk_grp_edit", "pencil")
                tool(L("sk3_select_all"), "checkmark.circle", false, "sketch3d_select_all") { vm.selectAll() }
                tool(L("sk3_duplicate"), "plus.square.on.square", false, "sketch3d_duplicate") { vm.duplicateSelected() }
                tool(L("sk3_flip"), "arrow.left.and.right.square", false, "sketch3d_flip") { vm.flipSelected() }
                tool(L("sk3_delete"), "trash", false, "sketch3d_delete") { vm.deleteSelected() }
                group("v56_sk_grp_material", "sparkles")
                let selParts = vm.model?.parts.filter { vm.selection.contains($0.id) } ?? []
                let glowing = !selParts.isEmpty && selParts.allSatisfy { $0.material.kind == .GLOW }
                tool(L("sk3_glow"), "sparkles", glowing, "sketch3d_glow") { vm.materialSelected(glowing ? .PLASTIC : .GLOW) }
                tool(L("sk3_ground"), "arrow.down.to.line", false, "sketch3d_ground") { vm.dropSelectedToGround() }
            case .ADD:
                // v59 madde 6: gömülü örnek modeller Ekle menüsünde
                tool(L("v59_sk_pack_models"), "shippingbox", samplesOpen, "sketch3d_add_samples") { samplesOpen = true }
                ForEach([(PrimitiveKind.CUBE, "sk3_cube", "cube", "cube"), (.CYLINDER, "sk3_cylinder", "cylinder", "cylinder"),
                         (.SPHERE, "sk3_sphere", "circle", "sphere"), (.CONE, "sk3_cone", "cone", "cone"), (.TORUS, "shape_annulus", "circle.circle", "torus"),
                         (.PLANE, "sk3_slab", "square", "slab")], id: \.1) { item in
                    tool(L(item.1), item.2, false, "sketch3d_add_\(item.3)") { vm.addPrimitive(item.0) }
                }
            case .VIEW:
                group("v56_sk_grp_style", "paintpalette")
                ForEach([(RenderStyle.SOFT, "sk3_style_soft"), (RenderStyle.TOON, "sk3_style_toon"), (RenderStyle.LINES, "sk3_style_lines")], id: \.0) { item in
                    Chip3(L(item.1), vm.style == item.0) { vm.setStyle(item.0) }.accessibilityIdentifier("sketch3d_style_\(item.0)")
                }
                group("v56_sk_grp_camera", "camera")
                tool(L("sk3_iso"), "cube.transparent", false, "sketch3d_view_iso") { vm.presetView(0) }
                tool(L("sk3_plane_front"), "square", false, "sketch3d_view_front") { vm.presetView(1) }
                tool(L("sk3_plane_side"), "square.righthalf.filled", false, "sketch3d_view_side") { vm.presetView(2) }
                tool(L("sk3_plane_top"), "square.bottomhalf.filled", false, "sketch3d_view_top") { vm.presetView(3) }
                tool(L("model3d_fit"), "viewfinder", false, "sketch3d_view_fit") { vm.fitView() }
                tool(L("sk3_perspective"), "perspective", vm.camera.persp > 0.01, "sketch3d_view_persp") { vm.setPerspective(vm.camera.persp > 0.01 ? 0 : 0.35) }
                // v58 B6.1 ışık stüdyosu
                group("v56_sk_grp_light", "sun.max")
                tool(L("v58_sk_light_studio"), "sun.max", panel == .light, "sketch3d_light") { panel = .light }
            }
        }
        .padding(.horizontal, 10)
        .frame(height: 50)
    }

    /// v59 madde 7: kişisel fırçaların kategori kimliği.
    static let PERSONAL_CATEGORY = "personal"

    private var categoryIds: [String] {
        BrushCategories3.ALL.map { $0.id } + (vm.personal.isEmpty ? [] : [Self.PERSONAL_CATEGORY])
    }

    private var currentCategory: String {
        brushCategory ?? (vm.personalId != nil ? Self.PERSONAL_CATEGORY : BrushCategories3.of(vm.brushStyle.preset).id)
    }

    private var categoryPresets: [(String, String, String)] {
        let ids = BrushCategories3.ALL.first { $0.id == currentCategory }?.presets ?? []
        return ids.compactMap { id in Self.BRUSH_PRESETS.first { $0.0 == id } }
    }

    /// v59 madde 7: fırçanın uç simgesi ve adı.
    private func glyphTool(_ label: String, _ glyph: TipGlyph, _ selected: Bool, _ id: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 5) {
                TipGlyphView(glyph: glyph, color: (selected ? Color.accentColor : Color.primary).opacity(0.85))
                    .frame(width: 24, height: 24)
                    .accessibilityIdentifier(id + "_glyph")
                Text(label).font(.footnote).lineLimit(1).fixedSize()
            }
            .padding(.horizontal, 10).frame(height: 36)
            .foregroundStyle(selected ? Color.accentColor : .primary)
            .background(selected ? Color.accentColor.opacity(0.12) : Color.clear, in: Capsule())
            .overlay(Capsule().stroke(selected ? Color.accentColor : Color.secondary.opacity(0.3), lineWidth: 1))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    /// v56 K9 madde 2: araç satırında alt grup başlığı (ayraç, simge, ad).
    private func group(_ key: String, _ icon: String) -> some View {
        HStack(spacing: 4) {
            Rectangle().fill(Color.secondary.opacity(0.35)).frame(width: 1, height: 26)
            Image(systemName: icon).font(.caption2)
            Text(L(key)).font(.caption2.weight(.semibold)).lineLimit(1).fixedSize()
        }
        .foregroundStyle(Color.accentColor)
        .padding(.leading, 4)
    }

    private func tool(_ label: String, _ icon: String, _ selected: Bool, _ id: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(label, systemImage: icon).font(.footnote).lineLimit(1).fixedSize()
                .padding(.horizontal, 12).frame(height: 36)
                .foregroundStyle(selected ? Color.accentColor : .primary)
                .background(selected ? Color.accentColor.opacity(0.15) : Color(uiColor: .secondarySystemBackground), in: Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier(id)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    // MARK: mod çubuğu

    private var modeBar: some View {
        HStack(spacing: 0) {
            ForEach([(SketchMode.DRAW, "sk3_mode_draw", "pencil.and.outline"), (.PLANE, "sk3_mode_plane", "square.grid.3x3"),
                     (.SELECT, "sk3_mode_select", "cursorarrow.rays"), (.ADD, "sk3_mode_add", "plus.square"), (.VIEW, "sk3_mode_view", "eye")], id: \.1) { item in
                let on = vm.mode == item.0
                Button { vm.setMode(item.0) } label: {
                    VStack(spacing: 2) {
                        Image(systemName: item.2).font(.system(size: 18))
                        Text(L(item.1)).font(.caption2).lineLimit(1)
                    }
                    .frame(maxWidth: .infinity, minHeight: 50)
                    .foregroundStyle(on ? Color.accentColor : .secondary)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("sketch3d_mode_\(item.0.rawValue.lowercased())")
                .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
        .background(Color(uiColor: .secondarySystemBackground))
        .accessibilityIdentifier("sketch3d_modes")
    }
}

// MARK: - paneller

/// Katmanlar: etkin katman, görünür/kilitli, ad, sıra, silme, seçimi taşıma.
struct LayersPanel3: View {
    @ObservedObject var vm: Sketch3DModel
    @State private var renaming: Layer3?
    @State private var nameText = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(vm.model?.layers ?? [], id: \.id) { l in
                HStack(spacing: 8) {
                    Image(systemName: vm.activeLayer == l.id ? "largecircle.fill.circle" : "circle")
                        .foregroundStyle(Color.accentColor)
                    // v59 C4 gruptaki katman içeriden; grup, maske ve kırpma simgeleri
                    let depth = max(0, (vm.model?.layerChain(l.id).count ?? 1) - 1)
                    if depth > 0 { Spacer().frame(width: CGFloat(12 * depth)) }
                    if l.isGroup { Image(systemName: "folder").foregroundStyle(.secondary) }
                    if l.isMask { Image(systemName: "circle.lefthalf.filled").foregroundStyle(.secondary) }
                    if l.clip { Image(systemName: "arrow.turn.down.right").foregroundStyle(.secondary) }
                    if vm.solo == l.id { Image(systemName: "scope").foregroundStyle(Color.accentColor).accessibilityLabel(L("v58_sk_solo")) }
                    Text(l.name).lineLimit(1)
                    Spacer()
                    Button { vm.toggleLayerVisible(l.id) } label: { Image(systemName: l.visible ? "eye" : "eye.slash") }
                        .accessibilityLabel(L("sk3_layer_hidden"))
                    Button { vm.toggleLayerLocked(l.id) } label: { Image(systemName: l.locked ? "lock" : "lock.open") }
                        .accessibilityLabel(L("sk3_layer_locked"))
                    Menu {
                        Button(L("sk3_rename_layer")) { nameText = l.name; renaming = l }
                        Button(L("sk3_layer_to")) { vm.moveSelectionToLayer(l.id) }.disabled(vm.selection.isEmpty)
                        Button("↑") { vm.moveLayer(l.id, -1) }
                        Button("↓") { vm.moveLayer(l.id, 1) }
                        Button(L("sk3_delete_layer"), role: .destructive) { vm.deleteLayer(l.id) }.disabled((vm.model?.layers.count ?? 0) <= 1)
                    } label: { Image(systemName: "ellipsis") .frame(width: 30, height: 30) }
                }
                .padding(10)
                .background(vm.activeLayer == l.id ? Color.accentColor.opacity(0.1) : Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))
                .contentShape(Rectangle())
                .onTapGesture { vm.setActiveLayer(l.id) }
                // v58 B6.3 uzun basınca yalnız bu katman görünür
                .onLongPressGesture { vm.toggleSolo(l.id) }
                .accessibilityIdentifier("sketch3d_layer_\(l.id)")
                if vm.activeLayer == l.id { LayerSettings3(vm: vm, layer: l) }
            }
            Button { vm.addLayer() } label: { Label(L("sk3_add_layer"), systemImage: "plus") }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("sketch3d_add_layer")
        }
        .padding(16)
        .alert(L("sk3_rename_layer"), isPresented: Binding(get: { renaming != nil }, set: { if !$0 { renaming = nil } })) {
            TextField(L("model3d_name"), text: $nameText)
            Button(L("cancel_button"), role: .cancel) { renaming = nil }
            Button(L("model3d_rename")) { if let l = renaming { vm.renameLayer(l.id, nameText) }; renaming = nil }
        }
    }
}

/// v58 B7 model boyama ayarları: parçayı doldur, yalnız seçili parçaya (B7.4), doku boyutu (B7.8).
struct PaintPanel3: View {
    @ObservedObject var vm: Sketch3DModel

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L("v58_sk_paint_hint")).font(.footnote).foregroundStyle(.secondary)
            Toggle(L("v58_sk_paint_fill"), isOn: Binding(get: { vm.paintFill }, set: { vm.setPaintFill($0) }))
                .accessibilityIdentifier("sketch3d_paint_fill")
            // v59 C1.12 lekeleyerek boya
            Toggle(L("v59_sk_paint_smudge"), isOn: Binding(get: { vm.paintSmudge }, set: { vm.setPaintSmudge($0) }))
                .accessibilityIdentifier("sketch3d_paint_smudge")
            Toggle(L("v58_sk_paint_selected"), isOn: Binding(get: { vm.paintSelected }, set: { vm.setPaintSelected($0) }))
                .accessibilityIdentifier("sketch3d_paint_selected")
            Text(L("v58_sk_paint_texture")).font(.caption).foregroundStyle(.secondary)
            Picker(L("v58_sk_paint_texture"), selection: Binding(get: { vm.paintSize }, set: { vm.setPaintSize($0) })) {
                ForEach([512, 1024, 2048, 4096].filter { $0 <= Sketch3DModel.paintMaxTexture }, id: \.self) { Text("\($0)").tag($0) }
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("sketch3d_paint_size")
            Divider()
            PaintLayersSection3(vm: vm)
        }
        .padding(16)
    }
}

/// v59 C5 boya katmanları ve kanalları (Android `PaintLayerSettings`): katman listesi (modelin dokusu ya da katman;
/// görünürlük, örtücülük, birleştir, sil), kanal (renk, pürüzlülük, metalik) ve gri değeri; 2B doku görünümü,
/// fotoğraf yansıtma, doku ayarları.
struct PaintLayersSection3: View {
    @ObservedObject var vm: Sketch3DModel
    @State private var photoItem: PhotosPickerItem?
    @State private var photo: Texture?
    @State private var adjustOpen = false

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L("v59_sk_paint_layers")).font(.caption).foregroundStyle(.secondary)
            Button { vm.setPaintLayer(nil) } label: {
                HStack { Image(systemName: vm.paintLayer == nil ? "largecircle.fill.circle" : "circle"); Text(L("v59_sk_paint_base")); Spacer() }
            }.accessibilityIdentifier("sketch3d_paint_layer_base")
            ForEach(vm.paintLayers.reversed(), id: \.id) { l in
                VStack(alignment: .leading, spacing: 4) {
                    HStack {
                        Button { vm.setPaintLayer(l.id) } label: {
                            HStack { Image(systemName: vm.paintLayer == l.id ? "largecircle.fill.circle" : "circle"); Text(l.name).lineLimit(1) }
                        }.accessibilityIdentifier("sketch3d_paint_layer_\(l.id)")
                        Spacer()
                        Button { vm.setPaintLayerVisible(l.id, !l.visible) } label: { Image(systemName: l.visible ? "eye" : "eye.slash") }
                            .accessibilityIdentifier("sketch3d_paint_layer_visible_\(l.id)")
                        Button { vm.mergePaintLayer(l.id) } label: { Image(systemName: "square.and.arrow.down.on.square") }
                            .accessibilityLabel(L("v59_sk_paint_merge")).accessibilityIdentifier("sketch3d_paint_layer_merge_\(l.id)")
                        Button(role: .destructive) { vm.deletePaintLayer(l.id) } label: { Image(systemName: "trash") }
                            .accessibilityIdentifier("sketch3d_paint_layer_delete_\(l.id)")
                    }
                    Slider(value: Binding(get: { Double(l.opacity) }, set: { vm.setPaintLayerOpacity(l.id, Float($0)) }), in: 0...1)
                        .accessibilityIdentifier("sketch3d_paint_layer_opacity_\(l.id)")
                }
            }
            Button("+ " + L("v59_sk_paint_layer_add")) { vm.addPaintLayer() }.accessibilityIdentifier("sketch3d_paint_layer_add")
            Text(L("v59_sk_paint_channel")).font(.caption).foregroundStyle(.secondary)
            Picker(L("v59_sk_paint_channel"), selection: Binding(get: { vm.paintChannel }, set: { vm.setPaintChannel($0) })) {
                Text(L("v59_sk_channel_color")).tag(PaintLayers3.CHANNEL_COLOR)
                Text(L("v59_sk_channel_rough")).tag(PaintLayers3.CHANNEL_ROUGH)
                Text(L("v59_sk_channel_metal")).tag(PaintLayers3.CHANNEL_METAL)
            }
            .pickerStyle(.segmented).accessibilityIdentifier("sketch3d_paint_channel")
            if vm.paintChannel != PaintLayers3.CHANNEL_COLOR {
                HStack {
                    Text(L("v59_sk_channel_value")).font(.caption)
                    Slider(value: Binding(get: { Double(vm.paintValue) }, set: { vm.setPaintValue(Float($0)) }), in: 0...1)
                        .accessibilityIdentifier("sketch3d_paint_value")
                }
            }
            Toggle(L("v59_sk_uv_view"), isOn: Binding(get: { vm.uvView }, set: { vm.setUvView($0) }))
                .accessibilityIdentifier("sketch3d_uv_view")
            HStack {
                PhotosPicker(selection: $photoItem, matching: .images) { Label(L("v59_sk_project_photo"), systemImage: "photo") }
                    .accessibilityIdentifier("sketch3d_project_photo")
                Spacer()
                Button { adjustOpen = true } label: { Label(L("v59_sk_texture_adjust"), systemImage: "slider.horizontal.3") }
                    .accessibilityIdentifier("sketch3d_texture_adjust")
            }
        }
        .onChange(of: photoItem) { item in
            guard let item else { return }
            Task {
                if let d = try? await item.loadTransferable(type: Data.self) { photo = PixelCodec.decode([UInt8](d), maxSide: 2048) }
                photoItem = nil
            }
        }
        .sheet(isPresented: Binding(get: { photo != nil }, set: { if !$0 { photo = nil } })) {
            if let p = photo { ProjectPhotoSheet3(vm: vm, photo: p) { photo = nil } }
        }
        .sheet(isPresented: $adjustOpen) { TextureAdjustSheet3(vm: vm) }
    }
}

/// v59 C5 fotoğrafı görünen yüzlere yansıtma: konum, ölçek, dönme, eğme, örtücülük.
struct ProjectPhotoSheet3: View {
    @ObservedObject var vm: Sketch3DModel
    let photo: Texture
    let onDone: () -> Void
    @State private var place = PaintLayers3.Placement()

    var body: some View {
        NavigationStack {
            Form {
                Text(L("v59_sk_project_hint")).font(.footnote).foregroundStyle(.secondary)
                Image(decorative: Bitmaps.image(argb: photo.px, photo.w, photo.h), scale: 1)
                    .resizable().scaledToFit().frame(maxHeight: 160).opacity(Double(place.opacity))
                row("v59_sk_project_x", $place.cx, 0...1)
                row("v59_sk_project_y", $place.cy, 0...1)
                row("v59_sk_project_scale", $place.scale, 0.05...3)
                row("v59_sk_project_rotation", $place.rotation, -180...180)
                row("v59_sk_project_skew", $place.skew, -1...1)
                row("model3d_opacity", $place.opacity, 0...1)
            }
            .navigationTitle(L("v59_sk_project_photo"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancel_button")) { onDone() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("v59_sk_apply")) { _ = vm.projectPhoto(photo, place); onDone() }.accessibilityIdentifier("sketch3d_project_apply")
                }
            }
        }
        .accessibilityIdentifier("sketch3d_project_sheet")
    }

    private func row(_ key: String, _ v: Binding<Float>, _ r: ClosedRange<Float>) -> some View {
        VStack(alignment: .leading) {
            Text(L(key)).font(.caption)
            Slider(value: Binding(get: { Double(v.wrappedValue) }, set: { v.wrappedValue = Float($0) }), in: Double(r.lowerBound)...Double(r.upperBound))
        }
    }
}

/// v59 C5 doku ayarları: ton/doygunluk/açıklık, renk dengesi (orta tonlar), eğri (siyah, orta, beyaz).
struct TextureAdjustSheet3: View {
    @ObservedObject var vm: Sketch3DModel
    @Environment(\.dismiss) private var dismiss
    @State private var a = PaintLayers3.Adjust()

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    row("v59_sk_adj_hue", $a.hue, -180...180)
                    row("v59_sk_adj_saturation", $a.saturation, -1...1)
                    row("v59_sk_adj_lightness", $a.lightness, -1...1)
                }
                Section(L("v59_sk_adj_balance")) {
                    row("R", Binding(get: { a.midtones[0] }, set: { a.midtones[0] = $0 }), -1...1, raw: true)
                    row("G", Binding(get: { a.midtones[1] }, set: { a.midtones[1] = $0 }), -1...1, raw: true)
                    row("B", Binding(get: { a.midtones[2] }, set: { a.midtones[2] = $0 }), -1...1, raw: true)
                }
                Section(L("v59_sk_adj_curve")) {
                    row("v59_sk_adj_black", $a.curveBlack, 0...0.9)
                    row("v59_sk_adj_mid", $a.curveMid, 0.1...0.9)
                    row("v59_sk_adj_white", $a.curveWhite, 0.1...1)
                }
            }
            .navigationTitle(L("v59_sk_texture_adjust"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(L("cancel_button")) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("v59_sk_apply")) { vm.adjustTexture(a); dismiss() }.accessibilityIdentifier("sketch3d_adjust_apply")
                }
            }
        }
        .accessibilityIdentifier("sketch3d_adjust_sheet")
    }

    private func row(_ key: String, _ v: Binding<Float>, _ r: ClosedRange<Float>, raw: Bool = false) -> some View {
        VStack(alignment: .leading) {
            Text(raw ? key : L(key)).font(.caption)
            Slider(value: Binding(get: { Double(v.wrappedValue) }, set: { v.wrappedValue = Float($0) }), in: Double(r.lowerBound)...Double(r.upperBound))
        }
    }
}

/// v59 C5 2B doku görünümü: seçili ya da ilk dokulu parçanın dokusu ve UV çizgileri; üzerine boyanır; köşede modelin
/// küçük önizlemesi.
struct UvTexturePanel3: View {
    @ObservedObject var vm: Sketch3DModel
    @State private var stroke: [Float] = []
    private let side: CGFloat = 240

    var body: some View {
        let preview = vm.uvPreview()
        VStack(alignment: .leading, spacing: 6) {
            Text(L("v59_sk_uv_view")).font(.caption.weight(.semibold))
            ZStack(alignment: .bottomTrailing) {
                Canvas { ctx, size in
                    if let t = preview?.0 {
                        ctx.draw(Image(decorative: Bitmaps.image(argb: t.px, t.w, t.h), scale: 1), in: CGRect(origin: .zero, size: size))
                    }
                    if let part = preview?.1, let uvs = part.mesh.uvs {
                        var path = Path()
                        for (f, face) in part.mesh.faces.enumerated() where f < uvs.count {
                            let uv = uvs[f]
                            for k in face.indices {
                                let b = (k + 1) % face.count
                                guard 2 * b + 1 < uv.count, 2 * k + 1 < uv.count else { continue }
                                path.move(to: CGPoint(x: CGFloat(uv[2 * k]) * size.width, y: CGFloat(uv[2 * k + 1]) * size.height))
                                path.addLine(to: CGPoint(x: CGFloat(uv[2 * b]) * size.width, y: CGFloat(uv[2 * b + 1]) * size.height))
                            }
                        }
                        ctx.stroke(path, with: .color(Color(white: 0.15, opacity: 0.6)), lineWidth: 1)
                    }
                }
                .frame(width: side, height: side)
                .background(Color(white: 0.94))
                .gesture(DragGesture(minimumDistance: 0)
                    .onChanged { g in stroke += [Float(g.location.x / side), Float(g.location.y / side)] }
                    .onEnded { _ in
                        let k = Float(preview?.0?.w ?? 512) / Float(side)
                        _ = vm.paintUv(stroke, max(1, vm.size * k / 2))
                        stroke = []
                    })
                .accessibilityIdentifier("sketch3d_uv_canvas")
                if let mini = vm.miniPreview(160) {
                    Image(decorative: Bitmaps.image(argb: mini, 160, 160), scale: 1)
                        .resizable().frame(width: 72, height: 72).background(.ultraThinMaterial).padding(4)
                }
            }
        }
        .padding(8)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 14))
        .id(vm.renderTick)
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("sketch3d_uv_panel")
    }
}

/// v58 B6.2 katman örtücülüğü (%0–100) ve karışım (Normal, Çarp, Ekran, Ekle); B6.3 yalnız bu katman.
struct LayerSettings3: View {
    @ObservedObject var vm: Sketch3DModel
    let layer: Layer3

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            ValueSlider3(L("v58_sk_layer_opacity"), "\(Int((layer.opacity * 100).rounded()))%", layer.opacity, 0...1) { vm.setLayerOpacity(layer.id, $0) }
                .accessibilityIdentifier("sketch3d_layer_opacity")
            Text(L("v58_sk_blend")).font(.caption).foregroundStyle(.secondary)
            // v59 C4 2B'deki bütün karışım modları
            Picker(L("v58_sk_blend"), selection: Binding(get: { layer.blend }, set: { vm.setLayerBlend(layer.id, $0) })) {
                ForEach(0..<Layer3.BLEND_COUNT, id: \.self) { b in Text(L(Self.blendKey(b))).tag(b) }
            }
            .pickerStyle(.menu)
            .accessibilityIdentifier("sketch3d_layer_blend")
            // v59 C4 grup, kırpma maskesi, katman maskesi
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    if !layer.isGroup {
                        Button(L("v59_sk_layer_group")) { vm.groupLayer(layer.id) }.buttonStyle(.bordered).accessibilityIdentifier("sketch3d_layer_group")
                    }
                    if !layer.isGroup && !layer.isMask {
                        Button(L("v59_sk_layer_clip")) { vm.toggleClip(layer.id) }.buttonStyle(.bordered)
                            .tint(layer.clip ? Color.accentColor : Color.secondary).accessibilityIdentifier("sketch3d_layer_clip")
                        if layer.mask == nil {
                            Button(L("v59_sk_layer_mask_add")) { vm.addMask(layer.id) }.buttonStyle(.bordered).accessibilityIdentifier("sketch3d_layer_mask_add")
                        } else {
                            Button(L("v59_sk_layer_mask_remove")) { vm.removeMask(layer.id) }.buttonStyle(.bordered).accessibilityIdentifier("sketch3d_layer_mask_remove")
                        }
                    }
                    if layer.parent != nil {
                        Button(L("v59_sk_layer_ungroup")) { vm.setLayerParent(layer.id, nil) }.buttonStyle(.bordered).accessibilityIdentifier("sketch3d_layer_ungroup")
                    }
                    ForEach((vm.model?.layers ?? []).filter { $0.isGroup && $0.id != layer.id && $0.id != layer.parent }, id: \.id) { g in
                        Button(L("v59_sk_layer_into", g.name)) { vm.setLayerParent(layer.id, g.id) }.buttonStyle(.bordered)
                            .accessibilityIdentifier("sketch3d_layer_into_\(g.id)")
                    }
                }
            }
            if layer.isMask { Text(L("v59_sk_layer_mask_hint")).font(.caption).foregroundStyle(.secondary) }
            if layer.isGroup { Text(L("v59_sk_layer_group_hint")).font(.caption).foregroundStyle(.secondary) }
            Toggle(L("v58_sk_solo"), isOn: Binding(get: { vm.solo == layer.id }, set: { _ in vm.toggleSolo(layer.id) }))
                .accessibilityIdentifier("sketch3d_layer_solo")
            Text(L("v58_sk_solo_hint")).font(.caption).foregroundStyle(.secondary)
        }
        .padding(.horizontal, 10)
        .padding(.bottom, 6)
        .accessibilityIdentifier("sketch3d_layer_settings")
    }

    /// v59 C4 3B karışım kodunun 2B adı (3B Ekle 3 → 2B Ekle; 3B 4–16 → 2B Kaplama…Parlaklık).
    static func blendKey(_ b: Int) -> String {
        let keys = ["normal", "multiply", "screen", "add", "overlay", "darken", "lighten", "color_dodge", "color_burn", "hard_light",
                    "soft_light", "difference", "exclusion", "hue", "saturation", "color", "luminosity"]
        return "v56_blend_" + keys[min(max(b, 0), keys.count - 1)]
    }
}

/// v58 B6.1 ışık stüdyosu: hazır ortamlar; ana ışık ve en çok üç ek ışık (seç, ekle, sil); ışık yerleştirme alanı
/// (sürükleyerek yön ve yükseklik); yön, yükseklik, şiddet, renk tonu, doygunluk; ana ışıkta ortam ışığı; pozlama.
struct LightPanel3: View {
    @ObservedObject var vm: Sketch3DModel
    @State private var sel = 0

    static let PRESETS: [(String, String)] = [
        ("daylight", "v58_sk_preset_daylight"), ("sunset", "v58_sk_preset_sunset"), ("night", "v58_sk_preset_night"),
        ("studio", "v58_sk_preset_studio"), ("overcast", "v58_sk_preset_overcast"), ("indoor", "v58_sk_preset_indoor"),
        // v59 C4 beş yeni ortam
        ("golden", "v59_sk_preset_golden"), ("moonlight", "v59_sk_preset_moonlight"), ("neon", "v59_sk_preset_neon"),
        ("rim", "v59_sk_preset_rim"), ("candle", "v59_sk_preset_candle"),
    ]

    var body: some View {
        if let scene = vm.model?.scene {
            let count = 1 + scene.lights.count
            let index = sel < count ? sel : 0
            let light = index == 0 ? scene.light : scene.lights[index - 1]
            let hs = Lighting3.hueSat(light.color)
            VStack(alignment: .leading, spacing: 12) {
                Section3(title: L("v58_sk_light_presets")) {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(Self.PRESETS, id: \.0) { (item: (String, String)) in
                                Button(L(item.1)) { vm.applyLightPreset(item.0) }
                                    .buttonStyle(.bordered)
                                    .accessibilityIdentifier("sketch3d_light_preset_\(item.0)")
                            }
                        }
                    }
                }
                Section3(title: L("v58_sk_light_studio")) {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(0..<count, id: \.self) { i in
                                Button(i == 0 ? L("v58_sk_light_key") : L("v58_sk_light_n", i + 1)) { sel = i }
                                    .buttonStyle(.bordered)
                                    .tint(index == i ? Color.accentColor : Color.secondary)
                                    .accessibilityIdentifier("sketch3d_light_\(i)")
                            }
                            if count <= Lighting3.MAX_EXTRA {
                                Button { let i = vm.addLight(); if i > 0 { sel = i } } label: { Label(L("v58_sk_light_add"), systemImage: "plus") }
                                    .buttonStyle(.bordered)
                                    .accessibilityIdentifier("sketch3d_light_add")
                            }
                        }
                    }
                    HStack(alignment: .center, spacing: 12) {
                        LightPad3(scene: scene, selected: index) { yaw, pitch in vm.updateLight(index) { $0.yaw = yaw; $0.pitch = pitch } }
                            .frame(width: 120, height: 120)
                        VStack(spacing: 6) {
                            ValueSlider3(L("sk3_light_dir"), "\(Int(light.yaw))°", light.yaw, 0...360) { v in vm.updateLight(index) { $0.yaw = v } }
                            ValueSlider3(L("sk3_light_height"), "\(Int(light.pitch))°", light.pitch, 5...89) { v in vm.updateLight(index) { $0.pitch = v } }
                        }
                    }
                    Text(L("v58_sk_light_pad_hint")).font(.caption).foregroundStyle(.secondary)
                    ValueSlider3(L("v58_sk_light_intensity"), "\(Int((light.intensity * 100).rounded()))%", light.intensity, 0...2) { v in vm.updateLight(index) { $0.intensity = v } }
                        .accessibilityIdentifier("sketch3d_light_intensity")
                    ValueSlider3(L("v58_sk_light_hue"), "\(Int(hs.0))°", hs.0, 0...359) { v in vm.updateLight(index) { $0.color = Lighting3.color(v, hs.1) } }
                    ValueSlider3(L("v58_sk_light_sat"), "\(Int((hs.1 * 100).rounded()))%", hs.1, 0...1) { v in vm.updateLight(index) { $0.color = Lighting3.color(hs.0, v) } }
                    if index == 0 {
                        ValueSlider3(L("sk3_ambient"), "\(Int((light.ambient * 100).rounded()))%", light.ambient, 0...0.9) { v in vm.updateLight(0) { $0.ambient = v } }
                    } else {
                        Button(L("v58_sk_light_remove"), role: .destructive) { vm.removeLight(index); sel = 0 }
                            .accessibilityIdentifier("sketch3d_light_remove")
                    }
                    ValueSlider3(L("v58_sk_exposure"), "\(Int((scene.exposure * 100).rounded()))%", scene.exposure, 0.3...2) { vm.setExposure($0) }
                        .accessibilityIdentifier("sketch3d_exposure")
                    // v59 C4 model ızgaralı zeminde
                    Toggle(L("v59_sk_floor_grid"), isOn: Binding(get: { scene.floorGrid }, set: { vm.setFloorGrid($0) }))
                        .accessibilityIdentifier("sketch3d_floor_grid")
                }
            }
            .padding(16)
            .accessibilityIdentifier("sketch3d_light_studio")
        }
    }
}

/// v58 B6.1 ışık yerleştirme alanı: yukarıdan bakış; ortası tepe (90°), kenarı ufuk. Seçili ışık sürüklenince yönü (açı)
/// ve yüksekliği (merkeze uzaklık) değişir (Android `LightPad` ile aynı yerleşim).
struct LightPad3: View {
    let scene: SceneSettings
    let selected: Int
    let onMove: (Float, Float) -> Void

    static func place(_ p: CGPoint, _ size: CGSize) -> (Float, Float) {
        let r = min(size.width, size.height) / 2
        let dx = p.x - size.width / 2, dy = p.y - size.height / 2
        let d = min(max(Float((dx * dx + dy * dy).squareRoot() / max(r, 1)), 0), 1)
        var yaw = Float(atan2(Double(dx), Double(dy)) * 180 / .pi).truncatingRemainder(dividingBy: 360)
        if yaw < 0 { yaw += 360 }
        return (yaw, min(max(90 - d * 85, 5), 89))
    }

    var body: some View {
        GeometryReader { geo in
            let size = geo.size
            let r = min(size.width, size.height) / 2
            let lights = [scene.light] + scene.lights
            ZStack {
                Circle().fill(Color.secondary.opacity(0.12))
                Circle().stroke(Color.secondary.opacity(0.35), lineWidth: 1)
                Circle().stroke(Color.secondary.opacity(0.25), lineWidth: 1).frame(width: r, height: r)
                ForEach(lights.indices, id: \.self) { i in
                    let l = lights[i]
                    let d = CGFloat((90 - l.pitch) / 85) * r
                    let a = Double(l.yaw) * .pi / 180
                    Circle()
                        .fill(Color(argb: l.color | Int32(bitPattern: 0xFF00_0000)))
                        .overlay(Circle().stroke(i == selected ? Color.accentColor : Color.primary.opacity(0.6), lineWidth: i == selected ? 2.5 : 1))
                        .frame(width: i == selected ? 16 : 10, height: i == selected ? 16 : 10)
                        .position(x: size.width / 2 + CGFloat(sin(a)) * d, y: size.height / 2 + CGFloat(cos(a)) * d)
                }
            }
            .contentShape(Circle())
            .gesture(DragGesture(minimumDistance: 0).onChanged { g in
                let (yaw, pitch) = Self.place(g.location, size)
                onMove(yaw, pitch)
            })
        }
        .accessibilityIdentifier("sketch3d_light_pad")
    }
}

/// v58 B1.14 fırça ayarları: önce Boyut, Örtücülük ve Sabitleme; "Ayrıntılı ayarlar"da uç incelmesi, basınç, eğim,
/// renk titreşimi, solma, hız ve yön. Ayarlar ön ayar başına hatırlanır; "Sıfırla" ön ayarın değerlerine döner.
struct BrushPanel3: View {
    @ObservedObject var vm: Sketch3DModel
    @State private var more = false

    private func pct(_ v: Float) -> String { "\(Int((v * 100).rounded()))%" }

    var body: some View {
        let st = vm.brushStyle
        VStack(alignment: .leading, spacing: 12) {
            Section3(title: L(Sketch3DView.BRUSH_PRESETS.first { $0.0 == st.preset }?.1 ?? "sk3_pen")) {
                ValueSlider3(L("sk3_size"), "\(Int(vm.size))", vm.size, 1...40) { vm.setSize($0) }
                ValueSlider3(L("sk3_opacity"), pct(vm.opacity), vm.opacity, 0.05...1) { vm.setOpacity($0) }
                ValueSlider3(L("v58_sk_streamline"), pct(st.streamline), st.streamline, 0...1) { v in vm.updateBrushStyle { $0.streamline = v } }
                    .accessibilityIdentifier("sketch3d_brush_streamline")
                HStack {
                    Toggle(L("v58_sk_more"), isOn: $more).accessibilityIdentifier("sketch3d_brush_more")
                    Button(L("v58_sk_reset")) { vm.resetBrushStyle() }.buttonStyle(.bordered).accessibilityIdentifier("sketch3d_brush_reset")
                }
            }
            BrushLibrary3(vm: vm)
            if more {
                Section3(title: L("v58_sk_more")) {
                    ValueSlider3(L("v58_sk_taper_start"), pct(st.taperStart), st.taperStart, 0...0.5) { v in vm.updateBrushStyle { $0.taperStart = v } }
                    ValueSlider3(L("v58_sk_taper_end"), pct(st.taperEnd), st.taperEnd, 0...0.5) { v in vm.updateBrushStyle { $0.taperEnd = v } }
                        .accessibilityIdentifier("sketch3d_brush_taper_end")
                    ValueSlider3(L("v58_sk_pressure_size"), pct(st.pressureSize), st.pressureSize, 0...1) { v in vm.updateBrushStyle { $0.pressureSize = v } }
                    ValueSlider3(L("v58_sk_pressure_opacity"), pct(st.pressureOpacity), st.pressureOpacity, 0...1) { v in vm.updateBrushStyle { $0.pressureOpacity = v } }
                    ValueSlider3(L("v58_sk_tilt_widen"), pct(st.tiltWiden / 2), st.tiltWiden / 2, 0...1) { v in vm.updateBrushStyle { $0.tiltWiden = v * 2 } }
                    ValueSlider3(L("v58_sk_color_jitter"), pct(st.strokeHue * 10), st.strokeHue * 10, 0...1) { v in vm.updateBrushStyle { $0.strokeHue = v / 10 } }
                    ValueSlider3(L("v58_sk_fall_off"), pct(st.fallOff), st.fallOff, 0...1) { v in vm.updateBrushStyle { $0.fallOff = v } }
                    ValueSlider3(L("v58_sk_speed_size"), pct(st.speedSize), st.speedSize, 0...1) { v in vm.updateBrushStyle { $0.speedSize = v } }
                    Toggle(L("v58_sk_facing_plane"), isOn: Binding(get: { st.facing == Stroke3.FACING_PLANE },
                                                                     set: { on in vm.updateBrushStyle { $0.facing = on ? Stroke3.FACING_PLANE : Stroke3.FACING_CAMERA } }))
                        .accessibilityIdentifier("sketch3d_brush_facing")
                }
                BrushLookPanel3(vm: vm)
            }
        }
        .padding(16)
    }
}

/// v59 C1.11 fırça kütüphanesi (arama, bütün ön ayarlar, kişisel fırçalar, kaydet/sil) ve C1.9 çift fırça
/// (Android `BrushLibrary` ile aynı).
struct BrushLibrary3: View {
    @ObservedObject var vm: Sketch3DModel
    @State private var query = ""

    var body: some View {
        let q = query.trimmingCharacters(in: .whitespaces).lowercased()
        let presets = Sketch3DView.BRUSH_PRESETS.filter { q.isEmpty || L($0.1).lowercased().contains(q) }
        let own = vm.personal.filter { q.isEmpty || $0.name.lowercased().contains(q) }
        Section3(title: L("v59_sk_library")) {
            TextField(L("v59_sk_search"), text: $query)
                .textFieldStyle(.roundedBorder)
                .accessibilityIdentifier("sketch3d_brush_search")
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(presets, id: \.0) { p in
                        Button { vm.setPreset(p.0) } label: {
                            // v59 madde 7: fırça ucu simgesi
                            HStack(spacing: 4) { TipGlyphView(glyph: TipGlyphs.forStyle3(BrushStyle3.preset(p.0))).frame(width: 20, height: 20); Text(L(p.1)) }
                        }
                            .buttonStyle(.bordered)
                            .tint(vm.personalId == nil && vm.brushStyle.preset == p.0 ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("sketch3d_lib_\(p.0)")
                    }
                    ForEach(own, id: \.id) { b in
                        Button { vm.setPersonal(b.id) } label: {
                            HStack(spacing: 4) { TipGlyphView(glyph: TipGlyphs.forStyle3(b.style)).frame(width: 20, height: 20); Text(b.name) }
                        }
                            .buttonStyle(.bordered)
                            .tint(vm.personalId == b.id ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("sketch3d_lib_personal_\(b.id)")
                    }
                }
            }
            HStack {
                Button(L("v59_sk_save_personal")) {
                    let name = query.trimmingCharacters(in: .whitespaces)
                    vm.savePersonalBrush(name.isEmpty ? String(format: L("v59_sk_personal_name"), vm.personal.count + 1) : name)
                }
                .buttonStyle(.bordered)
                .accessibilityIdentifier("sketch3d_brush_save_personal")
                if let id = vm.personalId {
                    Button(L("v59_sk_delete"), role: .destructive) { vm.deletePersonal(id) }
                        .buttonStyle(.bordered)
                        .accessibilityIdentifier("sketch3d_brush_delete_personal")
                }
            }
            Text(L("v59_sk_dual")).font(.caption)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Button(L("v59_sk_grain_none")) { vm.updateBrushStyle { $0.dual = nil } }
                        .buttonStyle(.bordered)
                        .tint(vm.brushStyle.dual == nil ? Color.accentColor : Color.secondary)
                        .accessibilityIdentifier("sketch3d_brush_dual_none")
                    ForEach(Sketch3DView.BRUSH_PRESETS.filter { $0.0 != vm.brushStyle.preset }, id: \.0) { p in
                        Button(L(p.1)) { vm.updateBrushStyle { $0.dual = p.0 } }
                            .buttonStyle(.bordered)
                            .tint(vm.brushStyle.dual == p.0 ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("sketch3d_brush_dual_\(p.0)")
                    }
                }
            }
        }
    }
}

/// v59 K10 (C1.1–C1.7) ayrıntılı fırça ayarları (Android `BrushLookSettings` ile aynı): uç, doku, çizgi yolu ve damga,
/// eğimle ikinci renk, ıslak karışım, malzeme.
struct BrushLookPanel3: View {
    @ObservedObject var vm: Sketch3DModel

    static let GRAINS: [(Int, String)] = [
        (Grain3.NONE, "v59_sk_grain_none"), (Grain3.PAPER, "v59_sk_grain_paper"), (Grain3.CANVAS, "v59_sk_grain_canvas"),
        (Grain3.CHARCOAL, "v59_sk_grain_charcoal"), (Grain3.NOISE, "v59_sk_grain_noise"), (Grain3.DOTS, "v59_sk_grain_dots"),
        (Grain3.HATCH, "v59_sk_grain_hatch"), (Grain3.DRYBRUSH, "v59_sk_grain_drybrush"),
    ]
    static let GRAIN_MODES: [(Int, String)] = [(Grain3.MOVING, "v59_sk_grain_moving"), (Grain3.PLANE, "v59_sk_grain_plane"), (Grain3.SCREEN, "v59_sk_grain_screen")]
    static let STAMPS: [(Int, String)] = [(Stamp3.NONE, "v59_sk_grain_none"), (Stamp3.DOT, "v59_sk_stamp_dot"), (Stamp3.LEAF, "v59_sk_stamp_leaf"),
                                         (Stamp3.STAR, "v59_sk_stamp_star")]
    static let MATERIALS: [(Int, String)] = [(Material3.TOON, "v59_sk_mat_toon"), (Material3.MATTE, "v59_sk_mat_matte"), (Material3.SATIN, "v59_sk_mat_satin"),
                                            (Material3.GLOSSY, "v59_sk_mat_glossy"), (Material3.METAL, "v59_sk_mat_metal")]
    /// v59 C1.4 ikinci renk seçenekleri (Android ile aynı).
    static let SECOND_COLORS: [UInt32] = [0xFF00_0000, 0xFFFF_FFFF, 0xFFE5_3935, 0xFFFB_8C00, 0xFFFD_D835, 0xFF43_A047, 0xFF1E_88E5, 0xFF8E_24AA, 0xFF6D_4C41]

    private func pct(_ v: Float) -> String { "\(Int((v * 100).rounded()))%" }

    private func choices(_ title: String, _ items: [(Int, String)], _ selected: Int, _ tag: String, _ pick: @escaping (Int) -> Void) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(L(title)).font(.caption)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(Array(items.enumerated()), id: \.offset) { (i: Int, item: (Int, String)) in
                        Button(L(item.1)) { pick(item.0) }
                            .buttonStyle(.bordered)
                            .tint(selected == item.0 ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("sketch3d_brush_\(tag)_\(i)")
                    }
                }
            }
        }
    }

    var body: some View {
        let st = vm.brushStyle
        VStack(alignment: .leading, spacing: 12) {
            Section3(title: L("v59_sk_sec_tip")) {
                ValueSlider3(L("v59_sk_hardness"), pct(st.hardness), st.hardness, 0...1) { v in vm.updateBrushStyle { $0.hardness = v } }
                    .accessibilityIdentifier("sketch3d_brush_hardness")
                ValueSlider3(L("v59_sk_roundness"), pct(st.roundness), st.roundness, 0.1...1) { v in vm.updateBrushStyle { $0.roundness = v } }
                    .accessibilityIdentifier("sketch3d_brush_roundness")
                if st.roundness < 0.999 {
                    ValueSlider3(L("v59_sk_tip_angle"), "\(Int(st.tipAngle))°", st.tipAngle, 0...180) { v in vm.updateBrushStyle { $0.tipAngle = v } }
                        .accessibilityIdentifier("sketch3d_brush_tip_angle")
                }
            }
            Section3(title: L("v59_sk_sec_grain")) {
                choices("v59_sk_sec_grain", Self.GRAINS, st.grain, "grain") { g in vm.updateBrushStyle { $0.grain = g } }
                if st.grain != Grain3.NONE {
                    choices("v59_sk_grain_moving", Self.GRAIN_MODES, st.grainMode, "grain_mode") { m in vm.updateBrushStyle { $0.grainMode = m } }
                    ValueSlider3(L("v59_sk_grain_scale"), pct(st.grainScale / 4), st.grainScale / 4, 0.025...1) { v in vm.updateBrushStyle { $0.grainScale = v * 4 } }
                        .accessibilityIdentifier("sketch3d_brush_grain_scale")
                    ValueSlider3(L("v59_sk_grain_depth"), pct(st.grainDepth), st.grainDepth, 0...1) { v in vm.updateBrushStyle { $0.grainDepth = v } }
                        .accessibilityIdentifier("sketch3d_brush_grain_depth")
                }
            }
            Section3(title: L("v59_sk_sec_path")) {
                choices("v59_sk_stamp", Self.STAMPS, st.stamp, "stamp") { k in vm.updateBrushStyle { $0.stamp = k } }
                ValueSlider3(L("v59_sk_spacing"), pct(st.spacing / 3), st.spacing / 3, 0...1) { v in vm.updateBrushStyle { $0.spacing = v * 3 } }
                    .accessibilityIdentifier("sketch3d_brush_spacing")
                if st.stamp != Stamp3.NONE || st.spacing > 0 {
                    ValueSlider3(L("v59_sk_jitter_long"), pct(st.jitterLong), st.jitterLong, 0...1) { v in vm.updateBrushStyle { $0.jitterLong = v } }
                        .accessibilityIdentifier("sketch3d_brush_jitter_long")
                    ValueSlider3(L("v59_sk_stamp_rotation"), pct(st.stampRotation), st.stampRotation, 0...1) { v in vm.updateBrushStyle { $0.stampRotation = v } }
                        .accessibilityIdentifier("sketch3d_brush_stamp_rotation")
                }
            }
            Section3(title: L("v59_sk_sec_color")) {
                ValueSlider3(L("v59_sk_tilt_color"), pct(st.tiltColor), st.tiltColor, 0...1) { v in vm.updateBrushStyle { $0.tiltColor = v } }
                    .accessibilityIdentifier("sketch3d_brush_tilt_color")
                if st.tiltColor > 0 { secondColors(st) }
            }
            Section3(title: L("v59_sk_sec_wet")) {
                ValueSlider3(L("v59_sk_wet_edge"), pct(st.wetEdge), st.wetEdge, 0...1) { v in vm.updateBrushStyle { $0.wetEdge = v } }
                    .accessibilityIdentifier("sketch3d_brush_wet_edge")
                ValueSlider3(L("v59_sk_burnt_edge"), pct(st.burntEdge), st.burntEdge, 0...1) { v in vm.updateBrushStyle { $0.burntEdge = v } }
                    .accessibilityIdentifier("sketch3d_brush_burnt_edge")
                ValueSlider3(L("v59_sk_dilution"), pct(st.dilution), st.dilution, 0...1) { v in vm.updateBrushStyle { $0.dilution = v } }
                    .accessibilityIdentifier("sketch3d_brush_dilution")
                ValueSlider3(L("v59_sk_load"), pct(st.load), st.load, 0...1) { v in vm.updateBrushStyle { $0.load = v } }
                    .accessibilityIdentifier("sketch3d_brush_load")
                ValueSlider3(L("v59_sk_wet_jitter"), pct(st.wetJitter), st.wetJitter, 0...1) { v in vm.updateBrushStyle { $0.wetJitter = v } }
                    .accessibilityIdentifier("sketch3d_brush_wet_jitter")
            }
            Section3(title: L("v59_sk_sec_material")) {
                choices("v59_sk_sec_material", Self.MATERIALS, st.material, "material") { k in vm.updateBrushStyle { $0.material = k } }
                if st.material != Material3.TOON {
                    ValueSlider3(L("v59_sk_gloss"), pct(st.gloss), st.gloss, 0...1) { v in vm.updateBrushStyle { $0.gloss = v } }
                        .accessibilityIdentifier("sketch3d_brush_gloss")
                }
            }
        }
    }

    private func secondColors(_ st: BrushStyle3) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(L("v59_sk_second_color")).font(.caption)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Button(L("v59_sk_second_auto")) { vm.updateBrushStyle { $0.secondColor = 0 } }
                        .buttonStyle(.bordered)
                        .tint(st.secondColor == 0 ? Color.accentColor : Color.secondary)
                        .accessibilityIdentifier("sketch3d_brush_second_auto")
                    ForEach(Array(Self.SECOND_COLORS.enumerated()), id: \.offset) { (i: Int, c: UInt32) in
                        let selected = st.secondColor == Int32(bitPattern: c)
                        Circle()
                            .fill(Color(argb: Int32(bitPattern: c)))
                            .frame(width: 28, height: 28)
                            .overlay(Circle().stroke(Color.primary, lineWidth: selected ? 3 : 1))
                            .onTapGesture { vm.updateBrushStyle { $0.secondColor = Int32(bitPattern: c) } }
                            .accessibilityIdentifier("sketch3d_brush_second_\(i)")
                    }
                }
            }
        }
    }
}

/// v58 B4 kılavuzlar: simetri (kapalı, X/Y/Z, dörtlü, dairesel N, aynalı), etkin katmanın yaslaması (ızgara, izometrik) ve
/// B6.4 yüzeye çiz.
struct GuidePanel3: View {
    @ObservedObject var vm: Sketch3DModel

    static let GRID_COLORS: [Int32] = [0xFF4A_90E2, 0xFF75_7575, 0xFF00_0000, 0xFFE5_3935, 0xFF43_A047, 0xFFFF_FFFF].map { Int32(bitPattern: $0) }

    var body: some View {
        let sym = vm.symmetry
        VStack(alignment: .leading, spacing: 12) {
            Section3(title: L("v58_sk_symmetry")) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach([(Symmetry3.none, L("v58_sk_off")), (Symmetry3.mirrorX, "X"), (Symmetry3.mirrorY, "Y"), (Symmetry3.mirrorZ, "Z"),
                                 (Symmetry3.quad, L("v58_sk_sym_quad")), (Symmetry3.radial, L("v58_sk_sym_radial"))], id: \.0) { (item: (Int, String)) in
                            Button(item.1) { vm.setSymmetry(item.0) }
                                .buttonStyle(.bordered)
                                .tint(sym.kind == item.0 ? Color.accentColor : Color.secondary)
                                .accessibilityIdentifier("sketch3d_sym_\(item.0)")
                        }
                    }
                }
                if sym.kind == Symmetry3.radial {
                    ValueSlider3(L("v58_sk_sym_count"), "\(sym.count)", Float(sym.count), 2...12) { vm.setSymmetry(sym.kind, count: Int($0.rounded())) }
                        .accessibilityIdentifier("sketch3d_sym_count")
                    Toggle(L("v58_sk_sym_mirrored"), isOn: Binding(get: { sym.mirrored }, set: { vm.setSymmetry(sym.kind, mirrored: $0) }))
                        .accessibilityIdentifier("sketch3d_sym_mirrored")
                    // v59 C3 dairesel simetrinin ekseni
                    Text(L("v59_sk_sym_axis")).font(.caption).foregroundStyle(.secondary)
                    HStack(spacing: 6) {
                        ForEach([(0, "X"), (1, "Y"), (2, "Z")], id: \.0) { (item: (Int, String)) in
                            Button(item.1) { vm.setSymmetryAxis(item.0) }
                                .buttonStyle(.bordered)
                                .tint(sym.axis == item.0 ? Color.accentColor : Color.secondary)
                                .accessibilityIdentifier("sketch3d_sym_axis_\(item.0)")
                        }
                    }
                }
                if sym.active {
                    // v59 C3 simetri merkezini taşıma
                    HStack(spacing: 6) {
                        Button(L("v59_sk_sym_center_pick")) { vm.setPickingCenter(!vm.pickingCenter) }
                            .buttonStyle(.bordered).tint(vm.pickingCenter ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("sketch3d_sym_center_pick")
                        Button(L("v59_sk_sym_center_reset")) { vm.resetSymmetryCenter() }
                            .buttonStyle(.bordered).accessibilityIdentifier("sketch3d_sym_center_reset")
                    }
                }
            }
            Section3(title: L("v58_sk_assist")) {
                HStack(spacing: 6) {
                    ForEach([(Assist3.off, "v58_sk_off"), (Assist3.grid, "v58_sk_assist_grid"), (Assist3.iso, "v58_sk_assist_iso")], id: \.0) { (item: (Int, String)) in
                        Button(L(item.1)) { vm.setAssist(item.0) }
                            .buttonStyle(.bordered)
                            .tint(vm.assist == item.0 ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("sketch3d_assist_\(item.0)")
                    }
                }
                Text(L("v58_sk_assist_hint")).font(.footnote).foregroundStyle(.secondary)
                if vm.assist != Assist3.off {
                    // v59 C3 ekrandaki ızgara çizgileri
                    Toggle(L("v59_sk_grid_show"), isOn: Binding(get: { vm.guideVisible }, set: { vm.setGuideVisible($0) }))
                        .accessibilityIdentifier("sketch3d_grid_show")
                    if vm.guideVisible {
                        let st = vm.guideStyle
                        ValueSlider3(L("v59_sk_grid_spacing"), String(format: "%.2f", st.spacing), st.spacing, 0.05...1) { v in var g = st; g.spacing = v; vm.setGuideStyle(g) }
                            .accessibilityIdentifier("sketch3d_grid_spacing")
                        ValueSlider3(L("v59_sk_grid_opacity"), "\(Int((st.opacity * 100).rounded()))%", st.opacity, 0.05...1) { v in var g = st; g.opacity = v; vm.setGuideStyle(g) }
                            .accessibilityIdentifier("sketch3d_grid_opacity")
                        ValueSlider3(L("v59_sk_grid_width"), String(format: "%.1f", st.width), st.width, 0.5...4) { v in var g = st; g.width = v; vm.setGuideStyle(g) }
                            .accessibilityIdentifier("sketch3d_grid_width")
                        HStack(spacing: 6) {
                            ForEach(Array(Self.GRID_COLORS.enumerated()), id: \.offset) { i, c in
                                Circle().fill(Color(argb: c)).frame(width: 26, height: 26)
                                    .overlay(Circle().stroke(st.color == c ? Color.accentColor : Color.gray, lineWidth: st.color == c ? 3 : 1))
                                    .onTapGesture { var g = st; g.color = c; vm.setGuideStyle(g) }
                                    .accessibilityAddTraits(.isButton)
                                    .accessibilityIdentifier("sketch3d_grid_color_\(i)")
                            }
                        }
                    }
                }
                // v59 C3 ufuk çizgisi
                Toggle(L("v59_sk_horizon"), isOn: Binding(get: { vm.horizon }, set: { vm.setHorizon($0) }))
                    .accessibilityIdentifier("sketch3d_horizon")
                Toggle(L("v58_sk_surface_draw"), isOn: Binding(get: { vm.surfaceDraw }, set: { vm.setSurfaceDraw($0) }))
                    .accessibilityIdentifier("sketch3d_surface_draw")
            }
        }
        .padding(16)
    }
}

/// Özellikler: renk, kalınlık, örtücülük, silgi boyu, parmakla çiz, ışık ve gölge.
struct PropsPanel3: View {
    @ObservedObject var vm: Sketch3DModel

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Section3(title: L("sk3_color")) {
                HStack(spacing: 8) {
                    // v59 madde 4: renk seçici
                    CustomColorButton3(selected: vm.color) { vm.setColor($0); vm.colorSelected($0) }
                        .accessibilityIdentifier("sketch3d_color_custom_props")
                    ColorRow3(selected: vm.color) { vm.setColor($0); vm.colorSelected($0) }
                }
            }
            if let scene = vm.model?.scene {
                // v59 madde 4: arka plan rengi (hazır renkler ve renk seçici)
                Section3(title: L("v56_sk_grp_background")) {
                    HStack(spacing: 8) {
                        CustomColorButton3(selected: scene.background) { c in var s = scene; s.background = c; vm.setScene(s) }
                            .accessibilityIdentifier("sketch3d_bg_custom")
                        ColorRow3(selected: scene.background, extra: Sketch3Setup.BACKGROUNDS) { c in var s = scene; s.background = c; vm.setScene(s) }
                    }
                }
            }
            Section3(title: L("sk3_mode_draw")) {
                ValueSlider3(L("sk3_size"), "\(Int(vm.size))", vm.size, 1...40) { vm.setSize($0) }
                ValueSlider3(L("sk3_opacity"), "\(Int((vm.opacity * 100).rounded()))%", vm.opacity, 0.05...1) { vm.setOpacity($0) }
                ValueSlider3(L("sk3_eraser_size"), "\(Int(vm.eraserSize))", vm.eraserSize, 6...60) { vm.setEraserSize($0) }
                Toggle(L("sk3_finger"), isOn: Binding(get: { vm.fingerDraw }, set: { vm.setFingerDraw($0) }))
                    .accessibilityIdentifier("sketch3d_finger")
                Text(L("sk3_finger_hint")).font(.caption).foregroundStyle(.secondary)
                Text(L("sk3_hold_hint")).font(.caption).foregroundStyle(.secondary)
                Button(L("sk3_clear"), role: .destructive) { vm.clearDrawings() }
            }
            if let scene = vm.model?.scene {
                Section3(title: L("sk3_light_dir")) {
                    ValueSlider3(L("sk3_light_dir"), "\(Int(scene.light.yaw))°", scene.light.yaw, 0...360) { v in var s = scene; s.light.yaw = v; vm.setScene(s) }
                    ValueSlider3(L("sk3_light_height"), "\(Int(scene.light.pitch))°", scene.light.pitch, 5...90) { v in var s = scene; s.light.pitch = v; vm.setScene(s) }
                    ValueSlider3(L("sk3_ambient"), "\(Int((scene.light.ambient * 100).rounded()))%", scene.light.ambient, 0...1) { v in var s = scene; s.light.ambient = v; vm.setScene(s) }
                    // v58 B6.1 ek ışıklar, hazır ortamlar ve pozlama ışık stüdyosunda (Görünüm modu)
                    ValueSlider3(L("v58_sk_exposure"), "\(Int((scene.exposure * 100).rounded()))%", scene.exposure, 0.3...2) { vm.setExposure($0) }
                    Toggle(L("sk3_shadow"), isOn: Binding(get: { scene.shadow }, set: { var s = scene; s.shadow = $0; vm.setScene(s) }))
                    Toggle(L("sk3_grid"), isOn: Binding(get: { scene.ground }, set: { var s = scene; s.ground = $0; vm.setScene(s) }))
                }
            }
        }
        .padding(16)
    }
}

extension View {
    /// iOS 16+: alt sayfa orta ve tam yükseklikte açılır.
    func presentationDetentsCompat() -> some View { presentationDetents([.medium, .large]) }
}

private struct ShareItem3: Identifiable { let url: URL; var id: String { url.path } }

/// v56 aşama 13 dönen video: biçim (MP4 1080p / GIF), hız ve ilerleme (Android `VideoDialog`).
struct VideoSheet3: View {
    @ObservedObject var vm: Sketch3DModel
    @Environment(\.dismiss) private var dismiss
    /// v59 C4 biçim: 0 MP4 (H.264), 1 HEVC, 2 GIF, 3 PNG dizisi.
    @State private var kind = 0
    private var gif: Bool { kind == 2 }
    @State private var degrees = 360
    @State private var seconds = 4
    // v58 B6.5 hareket, yumuşak hızlanma, yakınlaşma, boyut, saydam arka plan
    @State private var motion = VideoSpec.SPIN
    @State private var ease = false
    @State private var zoom: Float = 0
    @State private var size = VideoSpec.SIZE_1080
    @State private var transparent = false
    // v59 son teslim: kaydedileceği yer (uygulama klasörü ya da seçilen klasör) ve Fotoğraflar'a ekleme
    @State private var folder: (bookmark: Data, label: String)? = VideoSheet3.savedFolder()
    @State private var pickingFolder = false
    @State private var photos = true
    static let FOLDER_KEY = "sketch3d.video_folder", FOLDER_LABEL_KEY = "sketch3d.video_folder_label"

    static func savedFolder() -> (bookmark: Data, label: String)? {
        let d = UserDefaults.standard
        guard let bm = d.data(forKey: FOLDER_KEY), let label = d.string(forKey: FOLDER_LABEL_KEY) else { return nil }
        return (bm, label)
    }

    private var target: SaveTarget { folder.map { .folder(bookmark: $0.bookmark, label: $0.label) } ?? .defaultLocation }

    var body: some View {
        NavigationStack {
            Form {
                // v59 son teslim: kayıt ilerlemesi en üstte, yüzdesiyle; durdurulabilir
                if let p = vm.videoProgress {
                    Section {
                        HStack {
                            ProgressView(value: Double(p)).accessibilityIdentifier("sketch3d_video_progress")
                            Text(L("v59b_sk_video_saving", Int((p * 100).rounded()))).font(.caption.monospacedDigit())
                                .accessibilityIdentifier("sketch3d_video_percent")
                        }
                        Button(L("v59b_sk_video_stop"), role: .destructive) { vm.cancelVideo() }
                            .accessibilityIdentifier("sketch3d_video_cancel")
                    }
                    .accessibilityIdentifier("sketch3d_video_progress_box")
                } else if let at = vm.videoSavedAt {
                    Text(L("v59b_sk_video_saved_at", at)).font(.caption).foregroundStyle(Color.accentColor)
                        .accessibilityIdentifier("sketch3d_video_saved_at")
                }
                Group {
                Text(L("sk3_video_hint")).font(.callout)
                Section(L("save_location")) {
                    Picker(L("save_location"), selection: Binding(get: { folder != nil }, set: { on in
                        if on { pickingFolder = true } else { folder = nil; UserDefaults.standard.removeObject(forKey: Self.FOLDER_KEY) }
                    })) {
                        Text(L("v40_location_default", ImageExporter.FOLDER)).tag(false)
                        Text(folder?.label ?? L("v40_location_folder")).tag(true)
                    }
                    .pickerStyle(.inline).labelsHidden()
                    .accessibilityIdentifier("sketch3d_video_location")
                    if kind != 3 {
                        Toggle(L("v59b_sk_video_photos"), isOn: $photos).accessibilityIdentifier("sketch3d_video_photos")
                    }
                }
                Section(L("sk3_video_format")) {
                    Picker(L("sk3_video_format"), selection: $kind) {
                        Text("MP4").tag(0)
                        Text("HEVC").tag(1)
                        Text("GIF").tag(2)
                        Text("PNG").tag(3)
                    }.pickerStyle(.segmented).accessibilityIdentifier("sketch3d_video_format")
                    if kind == 3 { Text(L("v59_sk_video_pngs_hint")).font(.caption).foregroundStyle(.secondary) }
                    if gif || kind == 3 {
                        Toggle(L("v58_sk_video_transparent"), isOn: $transparent).accessibilityIdentifier("sketch3d_video_transparent")
                    }
                }
                Section(L("v58_sk_video_size")) {
                    Picker(L("v58_sk_video_size"), selection: $size) {
                        if !gif { Text("720p").tag(VideoSpec.SIZE_720) }
                        Text(gif ? "480" : "1080p").tag(VideoSpec.SIZE_1080)
                        if !gif { Text("4K").tag(VideoSpec.SIZE_4K) }
                        Text(L("v58_sk_size_square")).tag(VideoSpec.SIZE_SQUARE)
                    }.pickerStyle(.segmented).accessibilityIdentifier("sketch3d_video_size")
                }
                Section(L("v58_sk_video_motion")) {
                    Picker(L("v58_sk_video_motion"), selection: $motion) {
                        Text(L("v58_sk_motion_spin")).tag(VideoSpec.SPIN)
                        Text(L("v58_sk_motion_swing")).tag(VideoSpec.SWING)
                    }.pickerStyle(.segmented).accessibilityIdentifier("sketch3d_video_motion")
                    Toggle(L("v58_sk_video_ease"), isOn: $ease).accessibilityIdentifier("sketch3d_video_ease")
                    ValueSlider3(L("v58_sk_video_zoom"), "\(Int((zoom * 100).rounded()))%", zoom, 0...0.5) { zoom = $0 }
                        .accessibilityIdentifier("sketch3d_video_zoom")
                }
                // v56 K9 madde 6: kameranın dönüş açısı ve süre (en çok 10 sn)
                Section(L("v56_video_degrees")) {
                    Picker(L("v56_video_degrees"), selection: $degrees) {
                        ForEach(OrbitTrack.DEGREE_CHOICES, id: \.self) { d in Text("\(d)°").tag(d) }
                    }.pickerStyle(.segmented).accessibilityIdentifier("sketch3d_video_degrees")
                }
                Section(L("v56_video_seconds", OrbitTrack.MAX_SECONDS)) {
                    Picker(L("v56_video_seconds", OrbitTrack.MAX_SECONDS), selection: $seconds) {
                        ForEach(OrbitTrack.SECOND_CHOICES, id: \.self) { sec in Text(L("v56_video_sec_short", sec)).tag(sec) }
                    }.pickerStyle(.segmented).accessibilityIdentifier("sketch3d_video_seconds")
                }
                }
                .disabled(vm.videoProgress != nil)
            }
            .fileImporter(isPresented: $pickingFolder, allowedContentTypes: [.folder]) { r in
                guard case .success(let url) = r else { return }
                let ok = url.startAccessingSecurityScopedResource()
                defer { if ok { url.stopAccessingSecurityScopedResource() } }
                guard let bm = try? url.bookmarkData() else { return }
                folder = (bm, url.lastPathComponent)
                UserDefaults.standard.set(bm, forKey: Self.FOLDER_KEY)
                UserDefaults.standard.set(url.lastPathComponent, forKey: Self.FOLDER_LABEL_KEY)
            }
            .navigationTitle(L("sk3_video"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                // Kayıt sürerken pencere kapatılabilir; ilerleme ekranın üstünde görünmeye devam eder
                ToolbarItem(placement: .cancellationAction) { Button(L(vm.videoProgress != nil ? "close" : "cancel_button")) { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L("sk3_video_start")) {
                        let spec = VideoSpec(gif: gif, degrees: degrees, seconds: seconds, motion: motion, ease: ease, zoom: zoom,
                                             transparent: transparent, size: gif && size != VideoSpec.SIZE_SQUARE ? VideoSpec.SIZE_1080 : size,
                                             format: kind == 1 ? VideoSpec.FORMAT_HEVC : (kind == 3 ? VideoSpec.FORMAT_PNGS : VideoSpec.FORMAT_H264))
                        vm.exportVideo(spec, outDir: FileManager.default.temporaryDirectory.appendingPathComponent("sketch3d-video"),
                                       target: target, photos: photos && kind != 3)
                    }.disabled(vm.videoProgress != nil).accessibilityIdentifier("sketch3d_video_start")
                }
            }
        }
        .accessibilityIdentifier("sketch3d_video_sheet")
    }
}

/// v56 3B çizim tanıtımı: çiz, düzlem, şekil, görünüm (Android `IntroDialog`).
struct IntroSheet3: View {
    var onDone: () -> Void
    @State private var page = 0
    private let pages: [(String, String)] = [("pencil.tip", "sk3_intro_draw"), ("square.grid.3x3", "sk3_intro_plane"),
                                             ("cube", "sk3_intro_shape"), ("sun.max", "sk3_intro_view")]

    var body: some View {
        let last = page == pages.count - 1
        VStack(spacing: 18) {
            Text(L("sk3_intro_title")).font(.title3.weight(.semibold)).padding(.top, 24)
            Image(systemName: pages[page].0).font(.system(size: 54)).foregroundStyle(Color.accentColor)
                .frame(height: 70)
            Text(L(pages[page].1)).multilineTextAlignment(.center).padding(.horizontal, 24)
                .frame(maxWidth: 460, minHeight: 90, alignment: .top)
            HStack(spacing: 8) {
                ForEach(0..<pages.count, id: \.self) { i in
                    Circle().fill(i == page ? Color.accentColor : Color.secondary.opacity(0.35)).frame(width: 8, height: 8)
                }
            }
            HStack {
                if !last { Button(L("close")) { onDone() } }
                Spacer()
                Button(L(last ? "sk3_intro_done" : "sk3_intro_next")) {
                    if last { onDone() } else { withAnimation { page += 1 } }
                }
                .buttonStyle(.borderedProminent)
                .accessibilityIdentifier("sketch3d_intro_next")
            }
            .padding(.horizontal, 24).padding(.bottom, 20)
        }
        .presentationDetentsCompat()
        .accessibilityIdentifier("sketch3d_intro")
    }
}

/// v59 madde 4: renk seçici düğmesi (sistem renk seçicisi; seçilen renk ARGB olarak bildirilir).
struct CustomColorButton3: View {
    let selected: Int32
    let onPick: (Int32) -> Void

    var body: some View {
        ColorPicker(L("model3d_more_colors"), selection: Binding(
            get: { Color(argb: selected == 0 ? Int32(bitPattern: 0xFF26_3238) : selected) },
            set: { onPick(Self.argb($0)) }), supportsOpacity: false)
            .labelsHidden()
            .frame(width: 30, height: 30)
    }

    /// Rengi opak ARGB tamsayıya çevirir.
    static func argb(_ c: Color) -> Int32 {
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        UIColor(c).getRed(&r, green: &g, blue: &b, alpha: &a)
        func ch(_ v: CGFloat) -> UInt32 { UInt32(max(0, min(255, (v * 255).rounded()))) }
        return Int32(bitPattern: 0xFF00_0000 | ch(r) << 16 | ch(g) << 8 | ch(b))
    }
}

/// v59 madde 6: uygulamaya gömülü örnek modeller (Ekle menüsünden): kategoriler ve modeller; dokununca etkin katmana eklenir.
struct SampleModelsSheet3: View {
    @ObservedObject var vm: Sketch3DModel
    @Environment(\.dismiss) private var dismiss
    @State private var cat = Catalog3D.categories.first ?? ""
    private let groups = SampleModels3.categories()

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 8) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(Array(groups.enumerated()), id: \.offset) { i, g in
                            Chip3(I18n.tr(g.0), cat == g.0) { cat = g.0 }.accessibilityIdentifier("sketch3d_sample_cat_\(i)")
                        }
                    }
                    .padding(.horizontal, 16)
                }
                List(groups.first { $0.0 == cat }?.1 ?? [], id: \.id) { item in
                    Button {
                        vm.importCatalogModel(item.id)
                        dismiss()
                    } label: {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(I18n.tr(item.name)).font(.body)
                            Text(I18n.tr(item.description)).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                    .accessibilityIdentifier("sketch3d_sample_\(item.id)")
                }
                .listStyle(.plain)
            }
            .navigationTitle(L("v59_sk_pack_models"))
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(L("close")) { dismiss() } } }
        }
        .presentationDetentsCompat()
        .accessibilityIdentifier("sketch3d_samples_sheet")
    }
}

#if DEBUG
/// Mağaza görüntüleri için 3B çizim sahneleri (Android `V62Store3DShotsTest` ile aynı).
@MainActor
enum StoreShots3D {
    static func example(_ vm: Sketch3DModel) {
        vm.openExample()
        vm.fitView()
        vm.orbit(18, 4)
        vm.setTool(.PEN)
    }

    static func paint(_ vm: Sketch3DModel) {
        vm.importCatalogModel("draw.vase")
        vm.clearSelection()
        vm.fitView()
        vm.orbit(-12, 10)
        vm.setTool(.PAINT)
        guard let view = vm.currentView(), let m = vm.model, !m.parts.isEmpty else { return }
        var out = [Float](repeating: 0, count: 4)
        var cx: Float = 0
        for p in m.parts { view.project(p.position.x, p.position.y, p.position.z, &out); cx += out[0] }
        cx /= Float(m.parts.count)
        let boxes = m.parts.map { ModelEdit.worldBounds($0) }
        view.project(0, boxes.map { $0.max.y }.max() ?? 1, 0, &out); let top = out[1]
        view.project(0, boxes.map { $0.min.y }.min() ?? 0, 0, &out); let bottom = out[1]
        let minY = min(top, bottom), h = abs(bottom - top), halfW = h * 0.22
        let bands: [UInt32] = [0xFF1E88E5, 0xFFFFB300, 0xFFE53935, 0xFF43A047]
        vm.setSize((h * 0.035).coerceIn(6, 60))
        for (i, col) in bands.enumerated() {
            vm.setColor(Int32(bitPattern: col))
            let y0 = minY + h * (0.28 + 0.14 * Float(i))
            var pts: [Float] = []
            for j in 0..<40 {
                let t = Float(j) / 39
                pts.append(cx - halfW + 2 * halfW * t)
                pts.append(y0 + sin(t * 6.28 * 2) * h * 0.025)
            }
            _ = vm.paintStroke(pts)
        }
        vm.setColor(Int32(bitPattern: 0xFFFFFFFF))
        vm.setSize((h * 0.02).coerceIn(4, 40))
        for j in 0..<7 {
            let a = Float(j) * 0.9
            let x = cx + cos(a) * halfW * 0.6, y = minY + h * 0.2 + sin(a) * h * 0.03
            _ = vm.paintStroke([x, y, x + 1, y + 1])
        }
        vm.setColor(Int32(bitPattern: 0xFF7E57C2))
    }
}
#endif
