import SwiftUI

/// v64 K10 (F1) canlandırma çubuğu (Android `ParamAnimBar`): hareket ya da parametre tarama; oynat/duraklat,
/// hız (0.25×–2×), zaman çubuğu, döngü, iz, "Bu kareyi sabitle".
struct ParamAnimBar: View {
    @ObservedObject var params: ParamShapeController
    let stroke: Stroke
    let model: ParamModel

    private static let speeds: [Float] = [0.25, 0.5, 1, 2]

    var body: some View {
        let a = params.anim?.strokeId == stroke.id ? params.anim : nil
        let hasMotion = model.motionPeriod(model.values(stroke.shape?.params)) != nil
        if params.canAnimate(stroke) {
            VStack(alignment: .leading, spacing: 4) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        if let a {
                            chip(L(a.playing ? "v64_anim_pause" : "v64_anim_play"), a.playing ? "pause.fill" : "play.fill", a.playing, "param_anim_play") { params.togglePlay() }
                            chip(L("v64_anim_stop"), "stop.fill", false, "param_anim_stop") { params.stopAnim() }
                            chip(L("v64_anim_freeze"), "pin.fill", false, "param_anim_freeze") { params.freezeFrame() }
                            ForEach(Self.speeds, id: \.self) { s in
                                chip(Self.speedText(s), nil, a.speed == s, "param_anim_speed_\(s)") { params.setSpeed(s) }
                            }
                            chip(L("v64_anim_loop"), "repeat", a.loop, "param_anim_loop") { params.toggleLoop() }
                            if hasMotion && a.sweep == nil { chip(L("v64_anim_trace"), "scribble", a.trace, "param_anim_trace") { params.toggleTrace() } }
                            if hasMotion { chip(L("v64_anim_motion"), nil, a.sweep == nil, "param_anim_motion") { params.setSweep(nil) } }
                            ForEach(model.sweepable(), id: \.key) { d in
                                chip(L("v64_anim_sweep", d.symbol), nil, a.sweep == d.key, "param_anim_sweep_\(d.key)") { params.setSweep(d.key) }
                            }
                        } else {
                            chip(L("v64_anim_open"), "play.circle", false, "param_anim_open") { params.startAnim() }
                        }
                    }
                    .padding(.horizontal, 12)
                }
                if let a {
                    HStack(spacing: 8) {
                        Text(L("v64_anim_time")).font(.caption)
                        Slider(value: Binding(
                            get: { min(max(a.t.truncatingRemainder(dividingBy: a.period) / a.period, 0), 1) },
                            set: { params.seek($0) }
                        ))
                        .accessibilityIdentifier("param_anim_scrub")
                        Text("\(ParamModel.num(a.t.truncatingRemainder(dividingBy: a.period), 1)) s").font(.caption).frame(width: 48)
                    }
                    .padding(.horizontal, 16)
                }
            }
            .accessibilityIdentifier("param_anim")
            .onDisappear { params.stopAnim() }
            .onChange(of: stroke.id) { _ in params.stopAnim() }
        }
    }

    private static func speedText(_ s: Float) -> String {
        s < 1 ? "\(String(format: "%g", s).replacingOccurrences(of: "0.", with: "."))×" : "\(Int(s))×"
    }

    @ViewBuilder private func chip(_ title: String, _ icon: String?, _ on: Bool, _ id: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            if let icon { Label(title, systemImage: icon) } else { Text(title) }
        }
        .buttonStyle(.bordered)
        .tint(on ? Color.accentColor : Color.secondary)
        .accessibilityIdentifier(id)
    }
}

/// v64 K10 (F2) yer çekimi seçimi (g değeri olan şekillerde), tek seçim.
struct ParamPlanetRow: View {
    @ObservedObject var params: ParamShapeController
    let model: ParamModel
    let g: Double

    var body: some View {
        if model.def("g") != nil {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    Text(L("v64_planet") + ":").font(.caption)
                    ForEach(ParamModel.PLANETS, id: \.0) { key, value in
                        Button { _ = params.setValue("g", value) } label: { Text("\(L("v64_planet_\(key)")) \(ParamModel.num(value))") }
                            .buttonStyle(.bordered)
                            .tint(abs(g - value) < 1e-6 ? Color.accentColor : Color.secondary)
                            .accessibilityIdentifier("param_planet_\(key)")
                    }
                }
                .padding(.horizontal, 12)
            }
            .accessibilityIdentifier("param_planets")
        }
    }
}

/// v64 K10 (F2) "Çözüm adımları": formül → değerler yerine konmuş → sonuç.
struct ParamStepsBox: View {
    let steps: [String]
    @State private var open = false

    var body: some View {
        if !steps.isEmpty {
            VStack(alignment: .leading, spacing: 2) {
                Button { open.toggle() } label: { Label(L("v64_steps"), systemImage: "list.number") }
                    .buttonStyle(.bordered)
                    .tint(open ? Color.accentColor : Color.secondary)
                    .accessibilityIdentifier("param_steps_toggle")
                if open {
                    VStack(alignment: .leading, spacing: 2) {
                        ForEach(Array(steps.enumerated()), id: \.offset) { _, line in Text(line).font(.callout) }
                    }
                    .padding(.leading, 8)
                    .accessibilityIdentifier("param_steps")
                }
            }
            .padding(.horizontal, 12)
        }
    }
}
