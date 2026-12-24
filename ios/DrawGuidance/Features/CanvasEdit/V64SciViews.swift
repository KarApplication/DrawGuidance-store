import SwiftUI

/// v64 K9 (fen planı 1.2 ve 1.4) ortak hata kutusu (Android `V64SciUi.kt`): ne oldu, nerede (altı çizili), neden ve
/// dokununca uygulanan öneriler; uyarılar sarı; "Neler destekleniyor?".
enum V64Sci {
    static func applyHint(_ input: String, _ e: ParamError, _ hint: String) -> String {
        guard let c = e.chem, c.code != .UNKNOWN_NAME, c.pos >= 0, c.pos <= input.count else { return hint }
        var chars = Array(input)
        let end = min(c.end > c.pos ? c.end : c.pos + max(c.arg.count, 1), chars.count)
        chars.replaceSubrange(c.pos..<end, with: Array(hint))
        return String(chars)
    }

    static func span(_ input: String, _ e: ParamError) -> (Int, Int)? {
        let p: Int, q: Int
        if let c = e.chem, c.pos >= 0 { p = c.pos; q = c.end > c.pos ? c.end : c.pos + 1 }
        else if let m = e.math, m.pos >= 0 { p = m.pos; q = m.pos + 1 }
        else { return nil }
        if input.isEmpty || p >= input.count { return nil }
        return (p, min(max(q, p + 1), input.count))
    }

    static func hints(_ e: ParamError) -> [String] {
        (e.chem?.hint ?? e.hint).split(separator: "|").map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }
    }

    /// "İlk hız (v)": ad önce, simge parantezde (9 dil).
    static func name(_ d: ParamDef) -> String {
        let t = I18n.tr(d.title)
        return d.symbol.isEmpty || d.symbol == t ? t : "\(t) (\(d.symbol))"
    }

    static func unit(_ d: ParamDef, _ raw: [String: String] = [:]) -> String { let u = Units.name(raw, d.unit); return u.isEmpty || u == "°" ? u : " " + u }
    /// Adım gösterilen birimde.
    static func step(_ d: ParamDef, _ raw: [String: String]) -> String { Units.chosen(raw, d.unit).map { Units.num(d.step * $0.k) } ?? ParamModel.num(d.step, 2) }

    static func chemTitle(_ c: ChemError) -> String {
        switch c.code {
        case .EMPTY: return L("v45_chem_empty")
        case .SYNTAX: return L("v64_sci_syntax")
        case .UNKNOWN_SYMBOL, .UNKNOWN_ELEMENT: return L("v64_sci_unknown_symbol", c.arg)
        case .UNSUPPORTED_ELEMENT: return L("v64_sci_unsupported_element", c.arg)
        case .VALENCE: return L("v45_chem_valence", c.arg)
        case .HYDROGEN_COUNT: return L("v45_chem_hydrogen")
        case .TOO_LARGE: return L("v64_sci_too_large")
        case .IONIC: return L("v45_chem_ionic", c.arg)
        case .PARENTHESIS: return L("v45_chem_parenthesis")
        case .RING: return L("v45_chem_ring", c.arg)
        case .CHARGE: return L("v64_sci_charge")
        case .UNKNOWN_NAME: return L("v64_sci_unknown_name")
        // v64 K11 denklem
        case .NO_ARROW: return L("v64_eq_no_arrow")
        case .UNBALANCED:
            let p = c.detail.split(separator: "/").map(String.init)
            let el = c.arg == "±" ? L("v64_eq_charge") : c.arg
            return p.count == 2 ? L("v64_eq_unbalanced", el, p[0], p[1]) : L("v64_eq_cannot")
        case .CANNOT_BALANCE: return L("v64_eq_cannot")
        }
    }

    static func chemWhy(_ c: ChemError) -> String? {
        let p = c.detail.split(separator: "/").map(String.init)
        switch c.code {
        case .SYNTAX: return L("v64_sci_why_syntax")
        case .UNKNOWN_SYMBOL, .UNKNOWN_ELEMENT: return L("v64_sci_why_symbol")
        case .UNSUPPORTED_ELEMENT: return L("v64_sci_why_bracket")
        case .VALENCE: return p.count == 2 ? L("v64_sci_why_valence", c.arg, p[0], p[1]) : nil
        case .HYDROGEN_COUNT: return L("v64_sci_why_hydrogen")
        case .TOO_LARGE: return p.count == 2 ? L("v64_sci_why_large", p[0], p[1]) : nil
        case .IONIC: return L("v64_sci_why_ionic")
        case .PARENTHESIS, .RING: return L("v64_sci_why_pair")
        case .UNKNOWN_NAME: return L("v64_sci_why_name")
        case .NO_ARROW: return L("v64_eq_why_no_arrow")
        case .UNBALANCED: return L("v64_eq_why_unbalanced")
        case .CANNOT_BALANCE: return L("v64_eq_why_cannot")
        default: return nil
        }
    }

    static func noteText(_ code: String) -> String? {
        // v64 K13 yeni şekillerin uyarıları içerik tablosundadır
        if let t = SciChoices.notes[code] { return I18n.tr(t) }
        switch code {
        case "EXAMPLE_ISOMER": return L("v64_sci_note_isomer")
        case "STEREO_IGNORED": return L("v64_sci_note_stereo")
        case "LARGE": return L("v64_sci_note_large")
        case "APPROX_ELEMENT": return L("v64_sci_note_approx")
        case "TOTAL_REFLECTION": return L("v64_note_total_reflection")
        case "EQ_NOT_IONIC": return L("v64_eq_note_not_ionic")
        case "EQ_STATES_ASSUMED": return L("v64_eq_note_states")
        case "EQ_NO_NET": return L("v64_eq_note_no_net")
        case "VIEW_NOT_APPLICABLE": return L("v64_sci_note_view")
        case "NO_SLIDE": return L("v64_note_no_slide")
        case "OUT_OF_SCALE": return L("v64_note_out_of_scale")
        default: return nil
        }
    }
}

struct SciErrorBox: View {
    let error: ParamError
    let input: String
    let model: ParamModel?
    let onApply: (String) -> Void
    @State private var why = false

    var body: some View {
        let title = error.chem.map(V64Sci.chemTitle) ?? ParamControlsBar.errorText(error)
        let explain: String? = {
            if let c = error.chem { return V64Sci.chemWhy(c) }
            if error.code == .OUT_OF_RANGE, let d = model?.defs.first(where: { $0.key == error.key || $0.symbol == error.detail }) {
                return L("v64_param_help_range", V64Sci.name(d), ParamModel.num(d.min, 2), ParamModel.num(d.max, 2), V64Sci.unit(d).trimmingCharacters(in: .whitespaces))
            }
            return nil
        }()
        VStack(alignment: .leading, spacing: 6) {
            Text(title).font(.callout).foregroundStyle(.red).accessibilityIdentifier("param_error_title")
            if let sp = V64Sci.span(input, error) {
                let chars = Array(input)
                (Text(String(chars[0..<sp.0])) + Text(String(chars[sp.0..<sp.1])).foregroundColor(.red).underline() + Text(String(chars[sp.1...])))
                    .font(.callout.monospaced())
                    .accessibilityIdentifier("param_error_where")
            }
            if let explain {
                Button(L("v64_sci_why")) { why.toggle() }.font(.caption.weight(.semibold)).accessibilityIdentifier("param_error_why")
                if why { Text(explain).font(.caption).foregroundStyle(.secondary).accessibilityIdentifier("param_error_explain") }
            }
            let hints = V64Sci.hints(error)
            if !hints.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        Text(L("v64_sci_try")).font(.caption).foregroundStyle(.secondary)
                        ForEach(Array(hints.enumerated()), id: \.offset) { i, h in
                            Button { onApply(V64Sci.applyHint(input, error, h)) } label: { Label(h, systemImage: "wand.and.stars") }
                                .buttonStyle(.bordered).accessibilityIdentifier("param_error_hint_\(i)")
                        }
                    }
                }
            }
        }
        .padding(10)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.red.opacity(0.08), in: RoundedRectangle(cornerRadius: 12))
        .accessibilityIdentifier("param_error")
    }
}

struct SciNotes: View {
    let codes: [String]
    var body: some View {
        let lines = codes.compactMap(V64Sci.noteText)
        if !lines.isEmpty {
            VStack(alignment: .leading, spacing: 2) { ForEach(lines, id: \.self) { Text($0).font(.caption) } }
                .padding(8).frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.yellow.opacity(0.2), in: RoundedRectangle(cornerRadius: 10))
                .accessibilityIdentifier("param_notes")
        }
    }
}

/// "?" düğmesi: tam ad, geçerli aralık ve adım.
/// v64 K13 (F2) hangi okların, etiketlerin ve değerlerin görüneceği; yanında birim seçimi (Android `ParamShowRow`).
struct ParamShowRow: View {
    @ObservedObject var params: ParamShapeController
    let model: ParamModel
    let raw: [String: String]

    var body: some View {
        let hidden = raw[ParamValues.HIDE] ?? ""
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                ForEach(Array(model.hideableParts(raw)), id: \.self) { p in
                    chip(L(p == "a" ? "v64_show_arrows" : p == "n" ? "v64_show_names" : "v64_show_values"), !hidden.contains(p), "param_show_\(p)") { params.toggleHidden(p) }
                }
                ForEach(model.unitBases(raw), id: \.self) { base in
                    Divider().frame(height: 22)
                    ForEach([base] + Units.options(base).map(\.name), id: \.self) { u in chip(u, Units.name(raw, base) == u, "param_unit_\(base)_\(u)") { params.setUnit(base, u) } }
                }
            }
            .padding(.horizontal, 12)
        }
        .accessibilityIdentifier("param_show_row")
    }

    private func chip(_ t: String, _ on: Bool, _ id: String, _ act: @escaping () -> Void) -> some View {
        Button(t, action: act).buttonStyle(.bordered).tint(on ? Color.accentColor : Color.secondary).accessibilityIdentifier(id).accessibilityAddTraits(on ? .isSelected : [])
    }
}

struct ParamHelpButton: View {
    let d: ParamDef
    var raw: [String: String] = [:]
    @State private var open = false
    var body: some View {
        Button { open = true } label: { Image(systemName: "questionmark.circle") }
            .accessibilityLabel(L("v64_param_help", V64Sci.name(d)))
            .accessibilityIdentifier("param_help_\(d.key)")
            .alert(V64Sci.name(d), isPresented: $open) {
                Button(L("v64_sci_close"), role: .cancel) {}
            } message: {
                Text(L("v64_param_help_range", V64Sci.name(d), Units.shown(raw, d.unit, d.min), Units.shown(raw, d.unit, d.max), V64Sci.unit(d, raw).trimmingCharacters(in: .whitespaces))
                     + "\n" + L("v64_param_help_step", V64Sci.step(d, raw) + V64Sci.unit(d, raw)))
            }
    }
}

/// v64 K13 (fen planı Madde 7) kapalı formülün başka yapıları (Android `ParamVariantChips`): "Başka yapı (2/7)" sıradakine
/// geçer; adı bilinen yapılar ayrı düğme. İzomerler arka planda hesaplanır.
struct ParamVariantChips: View {
    @ObservedObject var params: ParamShapeController
    let model: ParamModel
    let raw: [String: String]
    @State private var found: ParamVariants?

    var body: some View {
        HStack(spacing: 8) {
            if let v = found {
                Button { params.setText(v.key, v.items[(v.current + 1) % v.items.count].text) } label: {
                    Label(L("v64_iso_next", v.current + 1, v.items.count), systemImage: "wand.and.stars")
                }
                .buttonStyle(.bordered).accessibilityIdentifier("param_variant_next")
                ForEach(Array(v.items.enumerated()).filter { !$0.element.name.isEmpty }, id: \.offset) { i, item in
                    Button(item.name) { params.setText(v.key, item.text) }
                        .buttonStyle(.bordered)
                        .tint(i == v.current ? Color.accentColor : Color.secondary)
                        .accessibilityIdentifier("param_variant_\(i)")
                }
            }
        }
        .task(id: [model.id: model.id].merging(raw) { a, _ in a }) {
            let m = model, r = raw
            let v = await Task.detached(priority: .userInitiated) { m.variants(r) }.value
            if !Task.isCancelled { found = v }
        }
    }
}
