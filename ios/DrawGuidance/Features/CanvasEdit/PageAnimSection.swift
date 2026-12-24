import SwiftUI

/// v64 K13 (fen planı F7) Kaydet penceresinin Canlandırma sekmesi (Android `PageAnimPanel`): "Canlandırmalar eklensin mi?" sorusu,
/// şekil başına ayar, süre, kare hızı, boyut, kalite, hedef dosya boyutu, tahmini boyut.
struct PageAnimSection: View {
    @ObservedObject var ctl: PageAnimController
    let pageCount: Int
    let hasPdf: Bool
    @Binding var name: String
    let open: (SaveTab) -> Void

    private var gif: Bool { ctl.options.format == .GIF }
    private func pick<T: Hashable>(_ get: T, _ set: @escaping (T) -> Void) -> Binding<T> { Binding(get: { get }, set: set) }
    private func size(_ n: Int) -> String { ByteCountFormatter.string(fromByteCount: Int64(n), countStyle: .file) }

    var body: some View {
        Section {
            Text(L("v64_pa_hint")).font(.footnote).foregroundStyle(.secondary)
            if ctl.asks || ctl.choice == .NONE {
                Picker(L("v64_pa_question"), selection: pick(ctl.choice) { ctl.choose($0) }) {
                    Text(L("v64_pa_yes")).tag(PageAnimController.Choice.ALL)
                    Text(L("v64_pa_no")).tag(PageAnimController.Choice.NONE)
                    Text(L("v64_pa_pick")).tag(PageAnimController.Choice.PICK)
                }
                .accessibilityIdentifier("pa_question")
                if ctl.asks { Button(L("v64_pa_dont_ask")) { ctl.ask(false) }.accessibilityIdentifier("pa_dont_ask") }
            } else {
                Button(L("v64_pa_show_ask")) { ctl.ask(true) }.accessibilityIdentifier("pa_show_ask")
            }
        }
        .onAppear { ctl.refresh() }
        if ctl.choice == .PICK { ForEach(ctl.listed) { itemSection($0) } }
        if ctl.moves { settings } else {
            Section {
                Text(L("v64_pa_none")).font(.footnote).foregroundStyle(.red).accessibilityIdentifier("pa_none")
                Button(L("v64_pa_as_image")) { open(.IMAGE) }.accessibilityIdentifier("pa_as_image")
                if hasPdf { Button(L("v64_pa_as_pdf")) { open(.PDF) }.accessibilityIdentifier("pa_as_pdf") }
            }
        }
        saveSection
    }

    @ViewBuilder private func itemSection(_ i: PageAnim.Item) -> some View {
        let v = i.model.values(i.raw), motion = i.model.motionPeriod(v) != nil, sweeps = i.model.sweepable(v)
        Section {
            Toggle(I18n.tr(i.model.title), isOn: pick(i.include) { on in ctl.item(i.id) { $0.include = on } }).accessibilityIdentifier("pa_include_\(i.model.id)")
            if i.include {
                Picker(L("v64_anim_speed"), selection: pick(i.speed) { s in ctl.item(i.id) { $0.speed = s } }) { ForEach(PageAnim.SPEEDS, id: \.self) { Text("\(ParamModel.num($0, 1))×").tag($0) } }
                Picker(L("v64_pa_delay"), selection: pick(i.delay) { s in ctl.item(i.id) { $0.delay = s } }) {
                    ForEach(PageAnim.DELAYS, id: \.self) { Text($0 == 0 ? L("v64_pa_now") : L("v64_pa_delay_s", Int($0))).tag($0) }
                }
                if motion ? !sweeps.isEmpty : sweeps.count > 1 {
                    Picker(L("v64_anim_motion"), selection: pick(i.sweep ?? "") { k in ctl.item(i.id) { $0.sweep = k.isEmpty ? nil : k } }) {
                        if motion { Text(L("v64_anim_motion")).tag("") }
                        ForEach(sweeps, id: \.key) { Text(L("v64_anim_sweep", $0.symbol)).tag($0.key) }
                    }
                }
                Toggle(L("v64_anim_loop"), isOn: pick(i.loop) { on in ctl.item(i.id) { $0.loop = on } })
                if motion && i.sweep == nil { Toggle(L("v64_anim_trace"), isOn: pick(i.trace) { on in ctl.item(i.id) { $0.trace = on } }) }
            }
        }
    }

    @ViewBuilder private var settings: some View {
        let o = ctl.options
        Section {
            Picker(L("v59_tl_format"), selection: pick(o.format) { ctl.format($0) }) {
                Text(L("v59_tl_gif")).tag(TimeLapse.Format.GIF)
                Text(L("v59_tl_mp4")).tag(TimeLapse.Format.MP4)
            }
            .pickerStyle(.segmented).accessibilityIdentifier("pa_format")
            Picker(L("v59_tl_duration"), selection: pick(o.seconds) { s in ctl.set { $0.seconds = s } }) {
                ForEach(PageAnim.SECONDS, id: \.self) { Text($0 == 0 ? L("v64_pa_auto") : L("v59_tl_seconds", $0)).tag($0) }
            }
            Picker(L("v59_tl_size"), selection: pick(o.side) { s in ctl.set { $0.side = s } }) { ForEach(gif ? PageAnim.GIF_SIDES : PageAnim.MP4_SIDES, id: \.self) { Text("\($0) px").tag($0) } }
            Picker(L("v64_pa_fps"), selection: pick(o.fps) { s in ctl.set { $0.fps = s } }) { ForEach(PageAnim.FPS, id: \.self) { Text(L("v64_pa_fps_n", $0)).tag($0) } }
            Picker(L("v64_pa_quality"), selection: pick(o.quality) { q in ctl.set { $0.quality = q } }) {
                Text(L("v64_pa_q_small")).tag(PageAnim.Quality.SMALL)
                Text(L("v64_pa_q_balanced")).tag(PageAnim.Quality.BALANCED)
                Text(L("v64_pa_q_high")).tag(PageAnim.Quality.HIGH)
            }
            Picker(L("v64_pa_target"), selection: pick(o.targetMb) { t in ctl.set { $0.targetMb = t } }) {
                ForEach(PageAnim.TARGETS, id: \.self) { Text($0 == 0 ? L("v64_pa_target_none") : L("v64_pa_target_mb", $0)).tag($0) }
            }
            if gif {
                Toggle(L("v64_pa_loop"), isOn: pick(o.loop) { on in ctl.set { $0.loop = on } })
                Toggle(L("v64_pa_clear"), isOn: pick(o.transparent) { on in ctl.set { $0.transparent = on } })
            }
            if ctl.hasSelection { Toggle(L("v64_pa_selection"), isOn: pick(ctl.selectionOnly) { ctl.setSelectionOnly($0) }) }
            if pageCount > 1 {
                Toggle(L("v64_pa_all_pages"), isOn: pick(ctl.allPages) { ctl.setAllPages($0) })
                if ctl.allPages { Toggle(L("v64_pa_joined"), isOn: pick(o.joined) { on in ctl.set { $0.joined = on } }) }
            }
            if let e = ctl.estimate {
                Text(L("v64_pa_estimate", size(e.bytes), e.width, e.height, ParamModel.num(e.seconds, 1))).font(.caption).foregroundStyle(.secondary).accessibilityIdentifier("pa_estimate")
                if e.side != o.side || e.fps != o.fps { Text(L("v64_pa_reduced", max(e.width, e.height), e.fps)).font(.caption).foregroundStyle(.secondary) }
            } else { Text(L("v64_pa_estimating")).font(.caption).foregroundStyle(.secondary) }
        }
    }

    @ViewBuilder private var saveSection: some View {
        Section {
            TextField(L("v56_save_file_name"), text: $name)
            if case let .exporting(p) = ctl.state {
                ProgressView(value: Double(min(max(p, 0), 1)))
                Text(L("v59_tl_progress", Int(p * 100))).font(.caption).foregroundStyle(.secondary)
                Button(L("v59_tl_stop"), role: .destructive) { ctl.cancelExport() }.accessibilityIdentifier("pa_stop")
            } else {
                Button { ctl.export(name) } label: { Label(L("v64_pa_save"), systemImage: "square.and.arrow.down") }.disabled(!ctl.moves).accessibilityIdentifier("pa_save")
            }
            switch ctl.state {
            case let .done(r, saved):
                if !r.fits { Text(L("v64_pa_too_big", ctl.options.targetMb, size(r.bytes))).font(.caption).foregroundStyle(.red) }
                else if saved { Text(r.files.count > 1 ? L("v64_pa_saved_n", r.files.count, size(r.bytes)) : L("v64_pa_saved", size(r.bytes), min(max(100 - r.bytes * 100 / max(r.before, 1), 0), 99))).font(.caption) }
                ForEach(r.files, id: \.self) { u in ShareLink(item: u) { Label(r.files.count > 1 ? u.lastPathComponent : L("v59_tl_share"), systemImage: "square.and.arrow.up") } }
            case .failed: Text(L("v64_pa_failed")).foregroundStyle(.red)
            case .cancelled: Text(L("v64_pa_cancelled")).foregroundStyle(.secondary)
            default: EmptyView()
            }
        }
    }
}
