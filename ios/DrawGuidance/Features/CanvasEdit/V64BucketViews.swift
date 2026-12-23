import SwiftUI

/// v64 K4e Boya kutusunun boyası (Android `BucketPaint`): düz renk ya da gradyan.
struct BucketPaint: Equatable {
    var colorHex: String?
    var gradient: GradientSpec?
    var isGradient: Bool { gradient != nil }
}

/// v64 K4e yeni Boya kutusu ve Gradyan aracı yalnız sanatsal ve vektörel çizimde (Android `V64BucketRules`).
enum V64BucketRules {
    static func applies(_ kind: CanvasKind?) -> Bool { kind == .ART || kind == .SIMPLE_ART }
}

/// v64 K4e gradyan aracının kuralları (Android `V64Gradient`).
enum V64Gradient {
    static let maxStops = 6
    static let defaultSpec = GradientSpec(colors: ["#7C3AED", "#EC4899"], angle: 90)

    static func addStop(_ g: GradientSpec, _ at: Int) -> (GradientSpec, Int) {
        if g.colors.count >= maxStops { return (g, at) }
        let i = min(max(at, 0), g.colors.count - 1)
        var n = g; n.colors.insert(g.colors[i], at: i + 1)
        return (n, i + 1)
    }

    static func removeStop(_ g: GradientSpec, _ at: Int) -> (GradientSpec, Int) {
        if g.colors.count <= 2 { return (g, at) }
        let i = min(max(at, 0), g.colors.count - 1)
        var n = g; n.colors.remove(at: i)
        return (n, max(i - 1, 0))
    }

    static func moveStop(_ g: GradientSpec, _ at: Int, _ dir: Int) -> (GradientSpec, Int) {
        let j = at + dir
        guard g.colors.indices.contains(at), g.colors.indices.contains(j) else { return (g, at) }
        var n = g; n.colors.swapAt(at, j)
        return (n, j)
    }

    static func setStop(_ g: GradientSpec, _ at: Int, _ hex: String) -> GradientSpec {
        var n = g
        if n.colors.indices.contains(at) { n.colors[at] = hex.uppercased() }
        return n
    }

    static func reverse(_ g: GradientSpec) -> GradientSpec { var n = g; n.colors.reverse(); return n }

    static func angle(_ g: GradientSpec, _ degrees: Float) -> GradientSpec {
        var n = g
        n.angle = (degrees.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
        n.radial = false
        return n
    }
}

/// v64 K4e HSV ya da RGB kaydırıcılarıyla renk seçimi (onaltılık kod da yazılabilir; Android `HsvColorPicker` kanalları).
struct V64ColorChannels: View {
    @Binding var hex: String
    @State private var rgbMode = false

    private var rgb: (Double, Double, Double) {
        let c = ArgbColor.parse(hex) ?? 0xFF00_0000
        return (Double((c >> 16) & 0xFF), Double((c >> 8) & 0xFF), Double(c & 0xFF))
    }

    private var hsv: (Double, Double, Double) {
        let (r, g, b) = rgb
        var h: CGFloat = 0, s: CGFloat = 0, v: CGFloat = 0, a: CGFloat = 0
        UIColor(red: r / 255, green: g / 255, blue: b / 255, alpha: 1).getHue(&h, saturation: &s, brightness: &v, alpha: &a)
        return (Double(h) * 360, Double(s), Double(v))
    }

    private func setRGB(_ r: Double, _ g: Double, _ b: Double) {
        hex = String(format: "#%02X%02X%02X", Int(r.rounded()), Int(g.rounded()), Int(b.rounded()))
    }

    private func setHSV(_ h: Double, _ s: Double, _ v: Double) {
        var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
        UIColor(hue: CGFloat(h / 360), saturation: CGFloat(s), brightness: CGFloat(v), alpha: 1).getRed(&r, green: &g, blue: &b, alpha: &a)
        setRGB(Double(r) * 255, Double(g) * 255, Double(b) * 255)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Picker("", selection: $rgbMode) {
                    Text("HSV").tag(false)
                    Text("RGB").tag(true)
                }
                .pickerStyle(.segmented)
                .frame(maxWidth: 160)
                .accessibilityIdentifier("v64_color_mode")
                Spacer()
                RoundedRectangle(cornerRadius: 6).fill(Color(hex: hex) ?? .black).frame(width: 28, height: 28)
                TextField("#RRGGBB", text: Binding(get: { hex }, set: { t in
                    let v = String(t.uppercased().prefix(7))
                    if ArgbColor.parse(v) != nil && v.count == 7 { hex = v }
                }))
                .font(.body.monospaced())
                .frame(width: 96)
                .textFieldStyle(.roundedBorder)
                .accessibilityIdentifier("v64_color_hex")
            }
            if rgbMode {
                let (r, g, b) = rgb
                channel("R", r, 0...255) { setRGB($0, g, b) }
                channel("G", g, 0...255) { setRGB(r, $0, b) }
                channel("B", b, 0...255) { setRGB(r, g, $0) }
            } else {
                let (h, s, v) = hsv
                channel("H", h, 0...360) { setHSV($0, s, v) }
                channel("S", s * 100, 0...100) { setHSV(h, $0 / 100, v) }
                channel("V", v * 100, 0...100) { setHSV(h, s, $0 / 100) }
            }
        }
        .accessibilityIdentifier("v64_color_channels")
    }

    private func channel(_ label: String, _ value: Double, _ range: ClosedRange<Double>, _ set: @escaping (Double) -> Void) -> some View {
        HStack {
            Text(label).font(.caption.bold()).foregroundStyle(Color.accentColor).frame(width: 16)
            Slider(value: Binding(get: { value }, set: set), in: range)
            Text("\(Int(value.rounded()))").font(.caption).foregroundStyle(.secondary).frame(width: 36)
        }
    }
}

/// v64 K4e özel gradyan aracı (Android `V64GradientTool`): hazır gradyanlar, 2–6 renk durağı (ekle, sil, taşı, rengi
/// HSV/RGB), doğrusal/dairesel, açı (0–360°), ters çevir ve önizleme.
struct V64GradientTool: View {
    @Binding var value: GradientSpec?
    var allowNone = true
    @State private var editing = 0

    private func preview(_ g: GradientSpec) -> some View {
        let colors = g.colors.compactMap { Color(hex: $0) }
        return Group {
            if g.radial {
                RadialGradient(colors: colors, center: .center, startRadius: 0, endRadius: 120)
            } else {
                let a = Double(g.angle) * .pi / 180
                LinearGradient(colors: colors, startPoint: UnitPoint(x: 0.5 - cos(a) / 2, y: 0.5 + sin(a) / 2),
                               endPoint: UnitPoint(x: 0.5 + cos(a) / 2, y: 0.5 - sin(a) / 2))
            }
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L("v64_grad_presets")).font(.caption.bold()).foregroundStyle(.secondary)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    if allowNone {
                        Button { value = nil } label: {
                            Image(systemName: "nosign").frame(width: 44, height: 44)
                                .overlay(RoundedRectangle(cornerRadius: 12).stroke(value == nil ? Color.accentColor : .secondary.opacity(0.4), lineWidth: value == nil ? 3 : 1))
                        }
                        .buttonStyle(.plain).accessibilityIdentifier("v64_grad_none")
                    }
                    ForEach(Array(Gradients.presets.enumerated()), id: \.offset) { i, g in
                        Button { value = g; editing = 0 } label: {
                            preview(g).frame(width: 44, height: 44).clipShape(RoundedRectangle(cornerRadius: 12))
                                .overlay(RoundedRectangle(cornerRadius: 12).stroke(value == g ? Color.accentColor : .secondary.opacity(0.3), lineWidth: value == g ? 3 : 1))
                        }
                        .buttonStyle(.plain).accessibilityIdentifier("v64_grad_preset_\(i)")
                    }
                }
            }
            if let g = value {
                let at = min(max(editing, 0), g.colors.count - 1)
                preview(g).frame(height: 48).clipShape(RoundedRectangle(cornerRadius: 12)).accessibilityIdentifier("v64_grad_preview")
                Text(L("v64_grad_stops")).font(.caption.bold()).foregroundStyle(.secondary)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(Array(g.colors.enumerated()), id: \.offset) { i, hex in
                            Button { editing = i } label: {
                                Circle().fill(Color(hex: hex) ?? .black).frame(width: 34, height: 34)
                                    .overlay(Circle().stroke(at == i ? Color.accentColor : .secondary, lineWidth: at == i ? 3 : 1))
                            }
                            .buttonStyle(.plain).accessibilityIdentifier("v64_grad_stop_\(i)")
                        }
                        stopButton("plus", "v64_grad_add", enabled: g.colors.count < V64Gradient.maxStops) { let r = V64Gradient.addStop(g, at); value = r.0; editing = r.1 }
                        stopButton("trash", "v64_grad_remove", enabled: g.colors.count > 2) { let r = V64Gradient.removeStop(g, at); value = r.0; editing = r.1 }
                        stopButton("arrow.left", "v64_grad_left", enabled: at > 0) { let r = V64Gradient.moveStop(g, at, -1); value = r.0; editing = r.1 }
                        stopButton("arrow.right", "v64_grad_right", enabled: at < g.colors.count - 1) { let r = V64Gradient.moveStop(g, at, 1); value = r.0; editing = r.1 }
                        stopButton("arrow.left.arrow.right", "v64_grad_reverse", enabled: true) { value = V64Gradient.reverse(g); editing = g.colors.count - 1 - at }
                    }
                }
                V64ColorChannels(hex: Binding(get: { g.colors[at] }, set: { value = V64Gradient.setStop(g, at, $0) }))
                Picker("", selection: Binding(get: { g.radial }, set: { r in var n = g; n.radial = r; value = n })) {
                    Text(L("v64_grad_linear")).tag(false)
                    Text(L("v64_grad_radial")).tag(true)
                }
                .pickerStyle(.segmented)
                .accessibilityIdentifier("v64_grad_type")
                if !g.radial {
                    HStack {
                        Text(L("v64_grad_angle")).font(.subheadline)
                        Slider(value: Binding(get: { Double(g.angle) }, set: { value = V64Gradient.angle(g, Float($0.rounded())) }), in: 0...359)
                            .accessibilityIdentifier("v64_grad_angle")
                        Text("\(Int(g.angle))°").font(.caption).foregroundStyle(.secondary).frame(width: 40)
                    }
                }
            } else {
                Button(L("v64_grad_custom")) { value = V64Gradient.defaultSpec; editing = 0 }
                    .accessibilityIdentifier("v64_grad_custom")
            }
        }
        .accessibilityIdentifier("v64_gradient_tool")
    }

    private func stopButton(_ icon: String, _ id: String, enabled: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) { Image(systemName: icon).frame(width: 34, height: 34) }
            .buttonStyle(.bordered).disabled(!enabled).accessibilityIdentifier(id)
            .accessibilityLabel(L(id))
    }
}

/// v64 K4e Boya kutusu / Gradyan penceresi (Android `V64BucketSheet`): renk (hızlı renkler + HSV/RGB) ya da gradyan
/// seçilir; "Boyamaya başla" ile pencere kapanır ve boya kutusu etkin olur.
struct V64BucketSheet: View {
    @ObservedObject var vm: EditorViewModel
    let gradientMode: Bool
    @Environment(\.dismiss) private var dismiss
    @State private var hex: String = "#E53935"
    @State private var gradient: GradientSpec? = V64Gradient.defaultSpec

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(L(gradientMode ? "v64_gradient_hint" : "v64_bucket_hint")).font(.caption).foregroundStyle(.secondary)
                    if gradientMode {
                        V64GradientTool(value: $gradient, allowNone: false)
                    } else {
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 6), spacing: 10) {
                            ForEach(V63ColorSheet.quick, id: \.self) { q in
                                let on = q.caseInsensitiveCompare(hex) == .orderedSame
                                Button { hex = q } label: {
                                    Circle().fill(Color(hex: q) ?? .black).frame(width: 34, height: 34)
                                        .overlay(Circle().stroke(on ? Color.accentColor : .secondary.opacity(0.4), lineWidth: on ? 3 : 1))
                                }
                                .buttonStyle(.plain).accessibilityIdentifier("v64_bucket_quick_\(q.dropFirst())")
                            }
                        }
                        V64ColorChannels(hex: $hex)
                    }
                    Button {
                        vm.startBucket(gradientMode ? BucketPaint(gradient: gradient ?? V64Gradient.defaultSpec) : BucketPaint(colorHex: hex))
                        dismiss()
                    } label: {
                        Label(L("v64_bucket_start"), systemImage: "drop.fill").frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent)
                    .accessibilityIdentifier("v64_bucket_start")
                }
                .padding(16)
            }
            .navigationTitle(L(gradientMode ? "v64_gradient_tool" : "fill_color"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(L("close")) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
        .accessibilityIdentifier(gradientMode ? "v64_gradient_sheet" : "v64_bucket_sheet")
        .onAppear {
            if let b = vm.bucket { hex = b.colorHex ?? hex; if let g = b.gradient { gradient = g } } else { hex = vm.brush.settings.colorHex.uppercased() }
        }
    }
}
