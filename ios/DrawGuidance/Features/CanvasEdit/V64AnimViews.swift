import SwiftUI

/// v64 Canlandır sekmesinin içeriği (Android `ParamAnimPanel`, alt panel): yalnız canlandırma denetimleri, şekil düzenleme yok.
/// Üstte oynat, durdur ve zaman çubuğu; altta hız, döngü, iz ve "Bu kareyi sabitle"; birden çok seçenek varsa neyin
/// canlandırılacağı (hareket ya da taranan değer).
struct ParamAnimPanel: View {
    @ObservedObject var params: ParamShapeController
    @ObservedObject var store: EditorStore
    let strokeId: String

    private static let speeds: [Float] = [0.25, 0.5, 1, 2]

    var body: some View {
        if let stroke = store.canvas?.strokes.first(where: { $0.id == strokeId }), let model = params.model(stroke), let a = params.shown(stroke) {
            let values = model.values(params.raw(stroke))
            let hasMotion = model.motionPeriod(values) != nil
            let sweeps = model.sweepable(values)
            let now = a.t.truncatingRemainder(dividingBy: a.period)
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 10) {
                    round(a.playing ? "pause.fill" : "play.fill", L(a.playing ? "v64_anim_pause" : "v64_anim_play"), "param_anim_play", main: true) { params.togglePlay() }
                    round("stop.fill", L("v64_anim_stop"), "param_anim_stop", main: false) { params.resetAnim() }
                    Slider(value: Binding(get: { min(max(now / a.period, 0), 1) }, set: { params.seek($0) }))
                        .accessibilityLabel(L("v64_anim_time"))
                        .accessibilityIdentifier("param_anim_scrub")
                    Text("\(ParamModel.num(now, 1)) s").font(.caption.monospacedDigit()).frame(width: 48, alignment: .trailing)
                }
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        Text(L("v64_anim_speed")).font(.caption).foregroundStyle(.secondary)
                        ForEach(Self.speeds, id: \.self) { s in
                            chip(Self.speedText(s), nil, a.speed == s, "param_anim_speed_\(s)") { params.setSpeed(s) }
                        }
                        chip(L("v64_anim_loop"), "repeat", a.loop, "param_anim_loop") { params.toggleLoop() }
                        if hasMotion && a.sweep == nil { chip(L("v64_anim_trace"), "scribble", a.trace, "param_anim_trace") { params.toggleTrace() } }
                        chip(L("v64_anim_freeze"), "pin.fill", false, "param_anim_freeze") { params.freezeFrame() }
                    }
                }
                // ne canlandırılıyor: hareket ya da taranan değer (tek seçim)
                if sweeps.count + (hasMotion ? 1 : 0) > 1 {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            if hasMotion { chip(L("v64_anim_motion"), nil, a.sweep == nil, "param_anim_motion") { params.setSweep(nil) } }
                            ForEach(sweeps, id: \.key) { d in
                                chip(L("v64_anim_sweep", d.symbol), nil, a.sweep == d.key, "param_anim_sweep_\(d.key)") { params.setSweep(d.key) }
                            }
                        }
                    }
                }
            }
            .accessibilityElement(children: .contain)
            .accessibilityIdentifier("param_anim")
        }
    }

    private static func speedText(_ s: Float) -> String {
        s < 1 ? "\(String(format: "%g", s).replacingOccurrences(of: "0.", with: "."))×" : "\(Int(s))×"
    }

    private func round(_ icon: String, _ label: String, _ id: String, main: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon).font(.system(size: 17, weight: .semibold))
                .foregroundStyle(main ? Color.white : Color.primary)
                .frame(width: 44, height: 44)
                .background(Circle().fill(main ? Color.accentColor : Color(uiColor: .secondarySystemGroupedBackground)))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityIdentifier(id)
    }

    private func chip(_ title: String, _ icon: String?, _ on: Bool, _ id: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            if let icon { Label(title, systemImage: icon) } else { Text(title) }
        }
        .buttonStyle(.bordered)
        .tint(on ? Color.accentColor : Color.secondary)
        .accessibilityAddTraits(on ? .isSelected : [])
        .accessibilityIdentifier(id)
    }
}

/// v64 K10 değer satırının sonundaki ek düğmeler (Android `ParamExtraChips`): Canlandır, Çözüm adımları, gezegen.
struct ParamExtraChips: View {
    let vm: EditorViewModel
    @ObservedObject var params: ParamShapeController
    let stroke: Stroke
    let model: ParamModel
    let g: Double
    let hasSteps: Bool
    @Binding var stepsOpen: Bool

    var body: some View {
        // Canlandır: şekil düzenlemeden çıkılır, alt panelde kendi sekmesi açılır
        if params.canAnimate(stroke) {
            Button { vm.animateSelected() } label: { Label(L("v64_anim_open"), systemImage: "play.circle") }
                .buttonStyle(.bordered).accessibilityIdentifier("param_anim_open")
        }
        if hasSteps {
            Button { stepsOpen.toggle() } label: { Label(L("v64_steps"), systemImage: "list.number") }
                .buttonStyle(.bordered).tint(stepsOpen ? Color.accentColor : Color.secondary)
                .accessibilityIdentifier("param_steps_toggle")
        }
        if model.def("g") != nil {
            ForEach(ParamModel.PLANETS, id: \.0) { key, value in
                Button { _ = params.setValue("g", value) } label: { Text("\(L("v64_planet_\(key)")) (g = \(ParamModel.num(value)))") }
                    .buttonStyle(.bordered)
                    .tint(abs(g - value) < 1e-6 ? Color.accentColor : Color.secondary)
                    .accessibilityIdentifier("param_planet_\(key)")
            }
        }
    }
}

/// v64 K10 (F2) çözüm adımlarının metni.
struct ParamStepsBox: View {
    let steps: [String]
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            ForEach(Array(steps.enumerated()), id: \.offset) { _, line in Text(line).font(.callout) }
        }
        .padding(.horizontal, 20)
        .accessibilityIdentifier("param_steps")
    }
}
