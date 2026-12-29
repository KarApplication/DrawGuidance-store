import SwiftUI

/// v59 K14d animasyon çubuğu (Android `AnimationBar`): oynat/durdur, önceki/sonraki kare, kare listesi, kare ekle/çoğalt;
/// ayarlar (hız, soğan kabuğu, döngü, arka/ön plan) ve dışa aktarma (GIF/MP4) çubuğun altında açılır alan olarak açılır.
struct V59AnimationBar: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var anim: AnimationController
    @ObservedObject var store: EditorStore

    private enum Section { case none, settings, export }
    @State private var section: Section = .none
    @State private var gif = true
    @State private var side = 1080
    @State private var name = ""
    @State private var target = SavedFolder.current
    @AppStorage("save.photos") private var photos = true
    // v64 K1 çubuk tutamaktan sürüklenerek taşınır
    @State private var offset: CGSize = .zero
    @GestureState private var dragging: CGSize = .zero

    var body: some View {
        let layers = store.canvas?.layers ?? [Layer.Default]
        let s = anim.settings
        let frames = AnimationAssist.frameIndices(layers.count, s)
        let current = anim.playFrame ?? AnimationAssist.frameOf(layers, store.activeLayer, s)
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                Image(systemName: "line.3.horizontal")
                    .foregroundStyle(.secondary).frame(width: 24, height: 28).contentShape(Rectangle())
                    .gesture(DragGesture().updating($dragging) { v, s, _ in s = v.translation }
                        .onEnded { v in offset.width += v.translation.width; offset.height += v.translation.height })
                    .accessibilityLabel(L("v64_panel_move")).accessibilityIdentifier("v59_anim_move")
                Button { anim.togglePlay() } label: { Image(systemName: anim.playFrame != nil ? "pause.fill" : "play.fill") }
                    .disabled(frames.count < 2)
                    .accessibilityLabel(L(anim.playFrame != nil ? "v59_anim_pause" : "v59_anim_play"))
                    .accessibilityIdentifier("v59_anim_play")
                Button { anim.step(-1) } label: { Image(systemName: "chevron.left") }
                    .disabled(anim.playFrame != nil).accessibilityLabel(L("v59_anim_prev")).accessibilityIdentifier("v59_anim_prev")
                Text(L("v59_anim_counter", min(current + 1, max(frames.count, 1)), frames.count))
                    .font(.callout.monospacedDigit()).accessibilityIdentifier("v59_anim_counter")
                Button { anim.step(1) } label: { Image(systemName: "chevron.right") }
                    .disabled(anim.playFrame != nil).accessibilityLabel(L("v59_anim_next")).accessibilityIdentifier("v59_anim_next")
                Spacer(minLength: 4)
                Button { anim.addFrame(L("v59_anim_frame")) } label: { Image(systemName: "plus") }
                    .accessibilityLabel(L("v59_anim_add")).accessibilityIdentifier("v59_anim_add")
                Button { anim.duplicateFrame() } label: { Image(systemName: "plus.square.on.square") }
                    .accessibilityLabel(L("v59_anim_duplicate")).accessibilityIdentifier("v59_anim_duplicate")
                Button { section = section == .settings ? .none : .settings } label: { Image(systemName: "slider.horizontal.3") }
                    .accessibilityLabel(L("v59_anim_settings")).accessibilityIdentifier("v59_anim_settings")
                Button { section = section == .export ? .none : .export } label: { Image(systemName: "square.and.arrow.down") }
                    .accessibilityLabel(L("v59_anim_export")).accessibilityIdentifier("v59_anim_export")
                Button { anim.setEnabled(false) } label: { Image(systemName: "xmark") }
                    .accessibilityLabel(L("close")).accessibilityIdentifier("v59_anim_close")
            }
            .buttonStyle(.bordered).controlSize(.small)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(Array(frames.indices), id: \.self) { i in
                        Button("\(i + 1)") { anim.stop(); anim.select(i) }
                            .buttonStyle(.bordered).tint(i == current ? .accentColor : .secondary).controlSize(.small)
                            .accessibilityIdentifier("v59_anim_frame_\(i)")
                    }
                }
            }
            switch section {
            case .settings: settingsSection(s)
            case .export: exportSection(hasFrames: !frames.isEmpty)
            case .none: EmptyView()
            }
        }
        .padding(10)
        .frame(maxWidth: 560)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 18))
        .shadow(radius: 4)
        .padding(.horizontal, 8)
        .offset(x: offset.width + dragging.width, y: offset.height + dragging.height)
        .accessibilityIdentifier("v59_anim_bar")
        .onAppear { if name.isEmpty { name = ImageExporter.defaultFileName(store.canvas?.name ?? "") } }
    }

    @ViewBuilder private func settingsSection(_ s: AnimationAssist.Settings) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(L("v59_anim_fps", s.fps)).font(.caption).foregroundStyle(.secondary)
            Slider(value: Binding(get: { Double(s.fps) }, set: { var n = s; n.fps = Int($0.rounded()); anim.update(n) }),
                   in: Double(AnimationAssist.MIN_FPS)...Double(AnimationAssist.MAX_FPS), step: 1)
                .accessibilityIdentifier("v59_anim_fps")
            Text(L("v59_anim_onion", s.onionFrames)).font(.caption).foregroundStyle(.secondary)
            Slider(value: Binding(get: { Double(s.onionFrames) }, set: { var n = s; n.onionFrames = Int($0.rounded()); anim.update(n) }),
                   in: 0...Double(AnimationAssist.MAX_ONION), step: 1)
                .accessibilityIdentifier("v59_anim_onion")
            Text(L("v59_anim_onion_opacity", Int(s.onionOpacity * 100))).font(.caption).foregroundStyle(.secondary)
            Slider(value: Binding(get: { Double(s.onionOpacity) }, set: { var n = s; n.onionOpacity = Float($0); anim.update(n) }), in: 0.05...1)
                .accessibilityIdentifier("v59_anim_onion_opacity")
            Picker("", selection: Binding(get: { s.loop }, set: { var n = s; n.loop = $0; anim.update(n) })) {
                Text(L("v59_anim_loop")).tag(AnimationAssist.Loop.LOOP)
                Text(L("v59_anim_pingpong")).tag(AnimationAssist.Loop.PING_PONG)
                Text(L("v59_anim_oneshot")).tag(AnimationAssist.Loop.ONE_SHOT)
            }
            .pickerStyle(.segmented).accessibilityIdentifier("v59_anim_loop")
            Toggle(L("v59_anim_background"), isOn: Binding(get: { s.background }, set: { var n = s; n.background = $0; anim.update(n) }))
                .accessibilityIdentifier("v59_anim_bg")
            Toggle(L("v59_anim_foreground"), isOn: Binding(get: { s.foreground }, set: { var n = s; n.foreground = $0; anim.update(n) }))
                .accessibilityIdentifier("v59_anim_fg")
        }
        .accessibilityIdentifier("v59_anim_settings_panel")
    }

    @ViewBuilder private func exportSection(hasFrames: Bool) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Picker("", selection: $gif) {
                Text(L("v59_tl_gif")).tag(true)
                Text(L("v59_tl_mp4")).tag(false)
            }
            .pickerStyle(.segmented).accessibilityIdentifier("v59_anim_format")
            if !gif {
                Picker("", selection: $side) { ForEach(TimeLapse.SIDES, id: \.self) { Text("\($0)p").tag($0) } }
                    .pickerStyle(.segmented).accessibilityIdentifier("v59_anim_side")
            }
            TextField(L("v56_save_file_name"), text: $name).textFieldStyle(.roundedBorder)
            HStack { Text(L("save_location")).font(.caption); Spacer(); SaveLocationRow(target: $target) }
            Toggle(L("v59b_sk_video_photos"), isOn: $photos).font(.caption).accessibilityIdentifier("v59_anim_photos")
            switch anim.export {
            case let .exporting(p):
                ProgressView(value: Double(min(max(p, 0), 1)))
                HStack {
                    Text(L("v59_tl_progress", Int(p * 100))).font(.caption).foregroundStyle(.secondary)
                    Spacer()
                    Button(L("v59_tl_stop"), role: .destructive) { anim.cancelExport() }.accessibilityIdentifier("v59_anim_stop")
                }
            default:
                Button { anim.exportAnimation(gif ? .GIF : .MP4, maxSide: side, fileName: name, target: target, photos: photos) } label: {
                    Label(L("v59_tl_save"), systemImage: "film")
                }
                .buttonStyle(.borderedProminent).disabled(!hasFrames).accessibilityIdentifier("v59_anim_save")
            }
            switch anim.export {
            case let .done(saved):
                if let repo = EditorDependencies.shared.images { SavedFileRow(image: saved, url: repo.url(saved), id: "v59_anim_share") }
            case .failed: Text(L("v59_tl_failed")).foregroundStyle(.red)
            case .cancelled: Text(L("v59_tl_cancelled")).foregroundStyle(.secondary)
            default: EmptyView()
            }
        }
        .accessibilityIdentifier("v59_anim_export_panel")
    }
}
