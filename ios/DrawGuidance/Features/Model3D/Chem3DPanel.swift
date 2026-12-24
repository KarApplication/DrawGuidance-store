import SwiftUI

/// v64 K13 (fen planı Madde 4) 3B Kimya kategorisinin üstünde (Android `Chem3DPanel`): yazılan formül ya da addan molekül
/// (top-çubuk, dolu küre, tel kafes) ve kristal örgüsü (tür, görünüm, hücre sayısı). Kutuya dokununca `onPick` o modeli verir.
struct Chem3DPanel: View {
    var selected: String?
    var tile: CGFloat = 72
    let onPick: (CatalogItem) -> Void
    @State private var text = ""
    @State private var view = Chem3D.BALL
    @State private var kind = "nacl"
    @State private var fill = false
    @State private var cells = 1

    static func viewName(_ v: String) -> String { L(v == Chem3D.FILL ? "v64_mol_cpk" : v == Chem3D.WIRE ? "v64_mol_wire" : "v45_mol_3d") }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            card { molecule }
            card { lattice }
        }
        .accessibilityIdentifier("chem3d_panel")
    }

    private func card<C: View>(@ViewBuilder _ c: () -> C) -> some View {
        VStack(alignment: .leading, spacing: 8) { c() }
            .padding(10).frame(maxWidth: .infinity, alignment: .leading)
            .background(Color.accentColor.opacity(0.06), in: RoundedRectangle(cornerRadius: 14))
    }

    @ViewBuilder private var molecule: some View {
        Text(L("v64_m3_formula")).font(.subheadline.weight(.semibold))
        TextField(L("v64_m3_formula_hint"), text: $text)
            .textFieldStyle(.roundedBorder).autocorrectionDisabled().textInputAutocapitalization(.never)
            .accessibilityIdentifier("chem3d_formula")
        ChipRow3 { ForEach(Chem3D.views, id: \.self) { v in Chip3(Self.viewName(v), v == view) { view = v }.accessibilityIdentifier("chem3d_view_\(v)") } }
        if !text.trimmingCharacters(in: .whitespaces).isEmpty {
            let read = Chem.tryRead(text)
            if let e = read.1 { SciErrorBox(error: ParamError(code: .CHEMISTRY, detail: "\(e.code)", chem: e), input: text, model: nil) { text = $0 } }
            if let r = read.0 {
                if let item = Catalog3D.byId(Chem3D.molId(view, text)) {
                    HStack(spacing: 10) {
                        tileView(item).accessibilityIdentifier("chem3d_result")
                        VStack(alignment: .leading, spacing: 4) {
                            SciNotes(codes: r.warnings.map(\.rawValue))
                            if Embed3D.puckers(r.mol.explicitH()) { Text(L("v64_m3_ring_note")).font(.caption).foregroundStyle(.secondary).accessibilityIdentifier("chem3d_ring_note") }
                        }
                    }
                } else { Text(L("v64_m3_large", Chem3D.MAX_ATOMS)).font(.subheadline).foregroundStyle(.red).accessibilityIdentifier("chem3d_large") }
            }
        }
    }

    @ViewBuilder private var lattice: some View {
        Text(L("v64_m3_lattice")).font(.subheadline.weight(.semibold))
        ChipRow3 { ForEach(Chem3D.lattices, id: \.kind) { l in Chip3(l.title.tr, l.kind == kind) { kind = l.kind }.accessibilityIdentifier("chem3d_lattice_\(l.kind)") } }
        ChipRow3 {
            Chip3(Self.viewName(Chem3D.BALL), !fill) { fill = false }.accessibilityIdentifier("chem3d_lat_ball")
            Chip3(Self.viewName(Chem3D.FILL), fill) { fill = true }.accessibilityIdentifier("chem3d_lat_fill")
            Text(L("v64_m3_cells")).font(.caption).foregroundStyle(.secondary)
            ForEach(1...Chem3D.MAX_CELLS, id: \.self) { n in Chip3("\(n)", n == cells) { cells = n }.accessibilityIdentifier("chem3d_cells_\(n)") }
        }
        if let item = Catalog3D.byId(Chem3D.latId(kind, fill ? Chem3D.FILL : Chem3D.BALL, cells)) {
            HStack(spacing: 10) {
                tileView(item).accessibilityIdentifier("chem3d_lattice_result")
                Text(item.description.tr).font(.caption).foregroundStyle(.secondary)
            }
        }
    }

    private func tileView(_ item: CatalogItem) -> some View {
        Button { onPick(item) } label: {
            VStack(spacing: 2) {
                AsyncThumb(key: "cat-\(item.id)") { CatalogThumbs.get(item) }
                    .id(item.id)
                    .frame(width: tile, height: tile)
                    .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 10))
                Text(item.name.tr).font(.caption2).lineLimit(2).multilineTextAlignment(.center)
            }
            .padding(4).frame(width: tile + 24)
            .background(item.id == selected ? Color.accentColor.opacity(0.16) : .clear, in: RoundedRectangle(cornerRadius: 12))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(item.name.tr)
    }
}
