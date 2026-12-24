import SwiftUI

/// Şekil düzenleme araçları (Android `EditorToolbar` SHAPE_EDIT satırı): noktalar, nokta ekle, bağla, çizgiler,
/// bölge boya; grafiklerde Grafik, parametreli şekillerde Değerler.
struct ShapeEditToolRow: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var shapes: ShapeController
    /// v57: Düzenle satırının içinde (Uygula düğmesi alttaki çubukta; Döndür, Ölçekle… satırda kalır)
    var inEditRow: Bool = false

    private var tools: [ShapeTool] {
        var out: [ShapeTool] = []
        if shapes.paramShapes.model() != nil { out.append(.PARAMS) }
        if shapes.selectedIsGraph() { out.append(.GRAPH) }
        return out + [.NODES, .ADD_NODE, .CONNECT, .LINES, .FILL]
    }

    var body: some View {
        ForEach(tools, id: \.self) { t in
            ToolButton(icon: Self.icon(t), label: Self.label(t), selected: shapes.tool == t, id: "shape_tool_\(t)") {
                shapes.paramShapes.clearError()
                shapes.selectTool(t)
            }
        }
        if shapes.tool.nodeFamily && shapes.canSimplify() {
            ToolButton(icon: "wand.and.stars", label: L("tool_subdivide"), id: "shape_simplify") { shapes.simplifySelected() }
        }
        if !inEditRow {
            ToolButton(icon: "checkmark", label: L("apply_button"), id: "finish_action") { vm.finishAction() }
        }
    }

    static func icon(_ t: ShapeTool) -> String {
        switch t {
        case .NODES: return "point.topleft.down.to.point.bottomright.curvepath"
        case .ADD_NODE: return "plus.circle"
        case .CONNECT: return "point.3.connected.trianglepath.dotted"
        case .LINES: return "line.diagonal"
        case .FILL: return "drop.fill"
        case .GRAPH: return "chart.xyaxis.line"
        case .PARAMS: return "function"
        }
    }

    static func label(_ t: ShapeTool) -> String {
        switch t {
        case .NODES: return L("tool_nodes")
        case .ADD_NODE: return L("tool_add_node")
        case .CONNECT: return L("tool_connect")
        case .LINES: return L("tool_lines")
        case .FILL: return L("tool_region_fill")
        case .GRAPH: return L("tool_graph")
        case .PARAMS: return L("v45_tool_params")
        }
    }
}

/// v45 parametreli şeklin düzenleyicisi (Android `ParamControls`): formül (dokununca yazma penceresi), değer
/// adımlayıcıları, molekül görünümü ve "Vektör düzenle". Hata kırmızı yazılır; şekil son geçerli hâlinde kalır.
struct ParamControlsBar: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore
    @ObservedObject var shapes: ShapeController
    @ObservedObject var params: ParamShapeController
    @State private var editing = false
    @State private var draft = ""
    @State private var support = false
    @State private var stepsOpen = false
    @State private var showOpen = false

    var body: some View {
        if let stroke = shapes.selectedShape, let model = params.model(stroke) {
            let raw = params.raw(stroke)
            let values = model.values(raw)
            let formula = model.editText(raw)
            VStack(alignment: .leading, spacing: 6) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        Button { draft = formula; editing = true } label: {
                            Label(formula, systemImage: "function").lineLimit(1).frame(maxWidth: 320)
                        }
                        .buttonStyle(.bordered)
                        .accessibilityIdentifier("param_formula")
                        // v64 K13 kapalı formülün başka yapıları (izomerler)
                        ParamVariantChips(params: params, model: model, raw: raw)
                        ForEach(model.defs, id: \.key) { d in defControl(d, values) }
                        // v64 K13 (F2) gösterilecekler ve birimler
                        if !model.unitBases(raw).isEmpty || !model.hideableParts(raw).isEmpty {
                            Button { showOpen.toggle() } label: { Label(L("v64_show_units"), systemImage: "ruler") }
                                .buttonStyle(.bordered).tint(showOpen ? Color.accentColor : Color.secondary)
                                .accessibilityIdentifier("param_show_toggle")
                        }
                        // v64 K10 canlandır, çözüm adımları, gezegen (satır sonunda)
                        ParamExtraChips(params: params, stroke: stroke, model: model, g: values["g"],
                                        hasSteps: params.error == nil && !model.steps(values).isEmpty, stepsOpen: $stepsOpen)
                        // v51 not almada vektör düzenleme yok
                        if store.canvas?.kind.isNotes != true {
                            Button { params.clearError(); shapes.selectTool(.NODES) } label: {
                                Label(L("v45_vector_edit"), systemImage: "scope")
                            }
                            .buttonStyle(.bordered)
                            .accessibilityIdentifier("param_vector_edit")
                        }
                    }
                    .padding(.horizontal, 12)
                }
                if showOpen { ParamShowRow(params: params, model: model, raw: raw) }
                // v64 K10 canlandırma (hareket ya da parametre tarama)
                ParamAnimBar(params: params, stroke: stroke, model: model)
                if stepsOpen && params.error == nil { ParamStepsBox(steps: model.steps(values)) }
                // v64 K9 hata kutusu, uyarılar ve "Neler destekleniyor?"
                if let e = params.error {
                    SciErrorBox(error: e, input: params.lastInput, model: model) { _ = params.applyFormula($0) }.padding(.horizontal, 12)
                } else {
                    SciNotes(codes: model.notes(values)).padding(.horizontal, 12)
                }
                if model.defs.contains(where: { $0.key == "formula" }) {
                    Button(L("v64_sci_support_title")) { support = true }.font(.caption).padding(.horizontal, 16)
                        .accessibilityIdentifier("param_support_open")
                        .alert(L("v64_sci_support_title"), isPresented: $support) {
                            Button(L("v64_sci_close"), role: .cancel) {}
                        } message: { Text(L("v64_sci_support_body")) }
                }
            }
            .padding(.vertical, 8)
            .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 16))
            .padding(.horizontal, 8)
            .accessibilityIdentifier("param_controls")
            .alert(L("v45_param_formula"), isPresented: $editing) {
                TextField(L("v45_param_formula_hint"), text: $draft)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                Button(L("apply_button")) { _ = params.applyFormula(draft) }
                Button(L("cancel_button"), role: .cancel) {}
            } message: { Text(L("v45_param_formula_hint")) }
        }
    }

    @ViewBuilder private func defControl(_ d: ParamDef, _ values: ParamValues) -> some View {
        if let m = params.model(shapes.selectedShape), !m.shown(d, values) {
            EmptyView() // v64 K13 bu görünümde gerekmeyen alan
        } else if d.kind == .TEXT && !d.choices.isEmpty {
            let cur = values.text(d.key)
            ForEach((params.model(shapes.selectedShape)?.choicesFor(d, values) ?? d.choices).filter { LessonLevel.choice($0, cur, vm.basicLessons) }, id: \.self) { c in
                // v64 K13 tek seçenekli metin aç/kapa düğmesidir (bilgi katmanları)
                Button { params.setText(d.key, d.choices.count == 1 && cur == c ? "" : c) } label: { Text(Self.molViewLabel(c)) }
                    .buttonStyle(.bordered)
                    .tint(cur == c ? Color.accentColor : Color.secondary)
                    .accessibilityIdentifier("param_choice_\(c)")
            }
        } else if d.kind != .TEXT && !d.advanced {
            let v = values[d.key]
            // v64 K9 tam ad: "İlk hız (v): 20 m/s" (kesilmez; satır yana kayar), yanında "?" yardımı
            let label = "\(V64Sci.name(d)): \(Units.shown(values.raw, d.unit, v))\(V64Sci.unit(d, values.raw))"
            HStack(spacing: 4) {
                Button { _ = params.setValue(d.key, v - d.step) } label: { Image(systemName: "minus") }
                    .accessibilityLabel(L("v45_param_less", label))
                Text(label).font(.callout.weight(.medium)).lineLimit(1).padding(.horizontal, 4)
                Button { _ = params.setValue(d.key, v + d.step) } label: { Image(systemName: "plus") }
                    .accessibilityLabel(L("v45_param_more", label))
            }
            .padding(.horizontal, 10)
            .frame(height: 38)
            .background(Capsule().fill(Color(uiColor: .secondarySystemBackground)))
            .overlay(Capsule().stroke(params.error?.key == d.key ? Color.red : Color.clear, lineWidth: 2))
            .accessibilityIdentifier("param_step_\(d.key)")
            ParamHelpButton(d: d, raw: values.raw)
        }
    }

    static func molViewLabel(_ view: String) -> String {
        if let t = ThermometerModel.choiceText(view) { return t }
        if let t = SciChoices.names[view] { return I18n.tr(t) }
        switch view {
        case MolView.CONDENSED: return L("v45_mol_condensed")
        case MolView.SKELETAL: return L("v45_mol_skeletal")
        case MolView.BALL: return L("v45_mol_3d")
        // v64 K13
        case MolView.LEWIS, MolView.WEDGE, MolView.CPK, MolView.WIRE, MolView.NEWMAN, MolView.FISCHER, MolView.HAWORTH: return L("v64_mol_\(view)")
        case "eq_formulas", "eq_structures", "eq_ionic", "eq_net": return L("v64_\(view)")
        // v64 K13 (F4) fizik şekilleri
        case MagnetModel.ONE, MagnetModel.ATTRACT, MagnetModel.REPEL, MagnetModel.FLIP, CircuitModel.CLOSED: return L("v64_\(view)")
        case "alpha": return "α"
        case "beta": return "β"
        case let c where MolView.layers.contains(c): return L("v64_mol_\(c)")
        case "kind": return L("v64_pt_kind")
        case "en": return L("v64_pt_en")
        default: return L("v45_mol_structural")
        }
    }

    static func mathErrorText(_ e: MathError) -> String {
        let at = max(e.pos + 1, 1)
        switch e.code {
        case .EMPTY: return L("v45_math_empty")
        case .UNEXPECTED: return L("v45_math_unexpected", e.detail, at)
        case .PARENTHESIS: return L("v45_math_parenthesis", at)
        case .MISSING_OPERAND: return L("v45_math_missing", at)
        case .UNKNOWN_NAME: return L("v45_math_unknown", e.detail)
        case .ARGUMENTS: return L("v45_math_arguments", e.detail)
        case .DIVISION_BY_ZERO: return L("v45_math_div_zero")
        case .DOMAIN: return L("v45_math_domain", e.detail)
        case .RELATION: return L("v45_math_relation")
        case .OVERFLOW: return L("v45_math_overflow")
        }
    }

    static func chemErrorText(_ detail: String) -> String {
        let parts = detail.split(separator: ":", maxSplits: 1).map(String.init)
        let code = parts.first.flatMap { ChemError.Code(rawValue: $0) }
        let arg = parts.count > 1 ? parts[1] : ""
        switch code {
        case .EMPTY: return L("v45_chem_empty")
        case .UNKNOWN_ELEMENT, .UNKNOWN_SYMBOL: return L("v64_sci_unknown_symbol", arg)
        case .UNSUPPORTED_ELEMENT: return L("v64_sci_unsupported_element", arg)
        case .CHARGE: return L("v64_sci_charge")
        case .UNKNOWN_NAME: return L("v64_sci_unknown_name")
        case .VALENCE: return L("v45_chem_valence", arg)
        case .HYDROGEN_COUNT: return L("v45_chem_hydrogen")
        case .TOO_LARGE: return L("v45_chem_too_large", arg)
        case .IONIC: return L("v45_chem_ionic", arg)
        case .PARENTHESIS: return L("v45_chem_parenthesis")
        case .RING: return L("v45_chem_ring", arg)
        case .NO_ARROW: return L("v64_eq_no_arrow")
        case .UNBALANCED, .CANNOT_BALANCE: return L("v64_eq_cannot")
        case .SYNTAX, nil: return L("v45_chem_syntax")
        }
    }

    static func errorText(_ e: ParamError) -> String {
        switch e.code {
        case .SYNTAX: return e.math.map(mathErrorText) ?? L("v45_math_empty")
        case .UNKNOWN_SYMBOL: return L("v45_math_unknown", e.detail)
        case .OUT_OF_RANGE: return L("v45_param_out_of_range", e.detail)
        case .NO_MATCH: return L("v45_param_no_match")
        case .NOT_NUMBER: return e.math.map(mathErrorText) ?? L("v45_math_div_zero")
        case .CHEMISTRY: return chemErrorText(e.detail)
        }
    }
}
