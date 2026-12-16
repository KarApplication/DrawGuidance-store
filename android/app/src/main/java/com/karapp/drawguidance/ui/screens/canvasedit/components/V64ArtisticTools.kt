package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.stringResource
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.V56Flags
import com.karapp.drawguidance.ui.drawing.ShapeKind
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorTool

/**
 * v64 K4 madde 7: sanatsal çizimin Çiz satırındaki çizim araçları. Çizgi, elips, dikdörtgen ve çokgen şekil aracıdır
 * (seçili fırçanın rengiyle); çoklu çizgi ve Bezier eğrisi kalem aracıdır (dokunmak köşe, sürüklemek eğri noktası);
 * serbest yol vektör kalemdir (titreme alınır, sadeleşir); dinamik fırça çizim hızına göre kalınlığı değiştirir.
 */
@Composable
fun v64ArtisticToolItems(viewModel: CanvasEditViewModel): List<ToolItem> {
    if (!viewModel.v56(V56Flags.Feature.ARTISTIC_TOOLS)) return emptyList()
    val dynamic = viewModel.brushSettings.collectAsState().value.tuning.pen.velocity != null
    val freehand = viewModel.vectorTools.tool.collectAsState().value == VectorTool.PENCIL
    return listOf(
        ToolItem(Icons.Filled.HorizontalRule, stringResource(R.string.v64_at_line), { viewModel.artisticShape(ShapeKind.LINE) }, tag = "v64_at_line"),
        ToolItem(Icons.Filled.RadioButtonUnchecked, stringResource(R.string.v64_at_ellipse), { viewModel.artisticShape(ShapeKind.ELLIPSE) }, tag = "v64_at_ellipse"),
        ToolItem(Icons.Filled.CropSquare, stringResource(R.string.v64_at_rect), { viewModel.artisticShape(ShapeKind.RECTANGLE) }, tag = "v64_at_rect"),
        ToolItem(Icons.Filled.Pentagon, stringResource(R.string.v64_at_polygon), { viewModel.artisticShape(ShapeKind.HEXAGON) }, tag = "v64_at_polygon"),
        ToolItem(Icons.Filled.Polyline, stringResource(R.string.v64_at_polyline), { viewModel.artisticPen() }, tag = "v64_at_polyline"),
        ToolItem(Icons.Filled.Gesture, stringResource(R.string.v64_at_bezier), { viewModel.artisticPen() }, tag = "v64_at_bezier"),
        ToolItem(Icons.Filled.Draw, stringResource(R.string.v64_at_freehand), { viewModel.artisticFreehand() }, selected = freehand, tag = "v64_at_freehand"),
        ToolItem(Icons.Filled.Speed, stringResource(R.string.v64_at_dynamic), { viewModel.toggleDynamicBrush() }, selected = dynamic, tag = "v64_at_dynamic"),
    )
}
