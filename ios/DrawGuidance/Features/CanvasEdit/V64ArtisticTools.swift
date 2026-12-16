import SwiftUI

/// v64 K4 madde 7 (Android `V64ArtisticTools.kt`): sanatsal çizimin Çiz satırındaki çizgi, elips, dikdörtgen, çokgen
/// (şekil aracı), çoklu çizgi ve Bezier eğrisi (kalem aracı), serbest yol (vektör kalem) ve dinamik fırça.
struct V64ArtisticTools: View {
    @ObservedObject var vm: EditorViewModel
    @ObservedObject var vt: VectorToolsController
    @ObservedObject var brush: BrushController

    var body: some View {
        ChromeButton(icon: "line.diagonal", label: L("v64_at_line"), id: "v64_at_line") { vm.artisticShape(.LINE) }
        ChromeButton(icon: "oval", label: L("v64_at_ellipse"), id: "v64_at_ellipse") { vm.artisticShape(.ELLIPSE) }
        ChromeButton(icon: "rectangle", label: L("v64_at_rect"), id: "v64_at_rect") { vm.artisticShape(.RECTANGLE) }
        ChromeButton(icon: "hexagon", label: L("v64_at_polygon"), id: "v64_at_polygon") { vm.artisticShape(.HEXAGON) }
        ChromeButton(icon: "point.topleft.down.to.point.bottomright.curvepath", label: L("v64_at_polyline"), id: "v64_at_polyline") { vm.artisticPen() }
        ChromeButton(icon: "scribble.variable", label: L("v64_at_bezier"), id: "v64_at_bezier") { vm.artisticPen() }
        ChromeButton(icon: "scribble", label: L("v64_at_freehand"), selected: vt.tool == .PENCIL, id: "v64_at_freehand") { vm.artisticFreehand() }
        ChromeButton(icon: "speedometer", label: L("v64_at_dynamic"), selected: brush.settings.tuning.pen.velocity != nil, id: "v64_at_dynamic") { vm.toggleDynamicBrush() }
    }
}
