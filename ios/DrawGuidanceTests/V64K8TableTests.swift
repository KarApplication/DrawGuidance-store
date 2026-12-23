import XCTest
@testable import DrawGuidance

/// v64 K8 (Android `V64K8GridTest`): 9×9 ızgaranın hücre hesabı ve Seç panelindeki satır/sütun işlemleri.
final class V64K8TableTests: XCTestCase {
    func testCellAt() {
        let s = CGSize(width: 900, height: 900)
        XCTAssertTrue(V64Table.cellAt(5, 5, s) == (1, 1))
        XCTAssertTrue(V64Table.cellAt(350, 450, s) == (5, 4))
        XCTAssertTrue(V64Table.cellAt(2000, 2000, s) == (9, 9))
        XCTAssertTrue(V64Table.cellAt(-10, -10, s) == (1, 1))
        XCTAssertTrue(V64Table.cellAt(10, 10, .zero) == (1, 1))
    }

    func testRowColEdits() {
        let p = TableShape.create(rows: 5, cols: 4, header: true, headerCol: false, zebra: true, borderStyle: "all", preset: TableShape.presets[0])
        XCTAssertEqual(TableShape.rows(TableShape.deleteRow(p, TableShape.rows(p) - 1)), 4)
        XCTAssertEqual(TableShape.cols(TableShape.insertCol(p, TableShape.cols(p))), 5)
    }
}
