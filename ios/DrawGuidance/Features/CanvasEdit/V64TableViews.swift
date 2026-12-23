import SwiftUI

/// v64 K8 not alma tablosu: 9×9 seçici (Android `V64Table`).
enum V64Table {
    static let grid = 9

    /// Izgarada dokunulan noktanın satır/sütun sayısı (1…9).
    static func cellAt(_ x: CGFloat, _ y: CGFloat, _ size: CGSize) -> (Int, Int) {
        guard size.width > 0, size.height > 0 else { return (1, 1) }
        let c = min(max(Int(x / size.width * CGFloat(grid)), 0), grid - 1)
        let r = min(max(Int(y / size.height * CGFloat(grid)), 0), grid - 1)
        return (r + 1, c + 1)
    }
}

/// 9×9 pasif ızgara: dokunulan ya da sürüklenen hücreye kadar olan alan tablonun satır ve sütun sayısıdır.
struct V64TableGrid: View {
    let rows: Int
    let cols: Int
    let onPick: (Int, Int) -> Void

    var body: some View {
        VStack(spacing: 6) {
            Text(String(format: L("v64_table_grid_label"), rows, cols)).font(.headline).accessibilityIdentifier("v64_table_grid_label")
            GeometryReader { geo in
                VStack(spacing: 3) {
                    ForEach(0..<V64Table.grid, id: \.self) { r in
                        HStack(spacing: 3) {
                            ForEach(0..<V64Table.grid, id: \.self) { c in
                                let on = r < rows && c < cols
                                RoundedRectangle(cornerRadius: 3)
                                    .fill(on ? Color.accentColor.opacity(0.35) : Color(.secondarySystemBackground))
                                    .overlay(RoundedRectangle(cornerRadius: 3).stroke(on ? Color.accentColor : Color.secondary.opacity(0.35), lineWidth: 1))
                                    .accessibilityIdentifier("v64_table_cell_\(r)_\(c)")
                            }
                        }
                    }
                }
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0).onChanged { g in
                    let (r, c) = V64Table.cellAt(g.location.x, g.location.y, geo.size)
                    if r != rows || c != cols { onPick(r, c) }
                })
            }
            .aspectRatio(1, contentMode: .fit)
            .frame(maxWidth: 320)
            .accessibilityIdentifier("v64_table_grid")
            Text(L("v64_table_grid_hint")).font(.caption).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
    }
}

/// Seç satırında tek seçili tablonun araçları (Android `v64TableSelectItems`).
struct V64TableSelectTools: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var store: EditorStore

    var body: some View {
        if let t = vm.tables.selectedTable {
            let p = t.shape?.params ?? [:], nr = TableShape.rows(p), nc = TableShape.cols(p), ctl = vm.tables!
            ChromeButton(icon: "pencil", label: L("v52_table_edit"), id: "v64_table_settings") { ctl.editSelected() }
            ChromeButton(icon: "rectangle.split.1x2", label: L("v52_table_add_below"), enabled: nr < TableShape.MAX_ROWS, id: "v64_table_row_add") { ctl.addRow() }
            ChromeButton(icon: "rectangle.compress.vertical", label: L("v64_table_row_remove"), enabled: nr > 1, id: "v64_table_row_remove") { ctl.removeRow() }
            ChromeButton(icon: "rectangle.split.2x1", label: L("v52_table_add_right"), enabled: nc < TableShape.MAX_COLS, id: "v64_table_col_add") { ctl.addCol() }
            ChromeButton(icon: "rectangle.compress.horizontal", label: L("v64_table_col_remove"), enabled: nc > 1, id: "v64_table_col_remove") { ctl.removeCol() }
            ChromeButton(icon: "textformat", label: L("v52_table_header_row"), selected: TableShape.flag(p, "hr", true), id: "v64_table_hr") { ctl.toggleHeaderRow() }
            ChromeButton(icon: "textformat.size", label: L("v52_table_header_col"), selected: TableShape.flag(p, "hc", false), id: "v64_table_hc") { ctl.toggleHeaderCol() }
            ChromeButton(icon: "line.3.horizontal", label: L("v52_table_zebra"), selected: TableShape.flag(p, "zebra", true), id: "v64_table_zebra") { ctl.toggleZebra() }
            ChromeButton(icon: "squareshape.split.3x3", label: L("v52_table_borders"), id: "v64_table_border") { ctl.nextBorder() }
        }
    }
}
