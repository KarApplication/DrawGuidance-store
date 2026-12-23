package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.material.icons.Icons
import androidx.compose.runtime.remember
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Polyline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.state.VectorTool

/** v64 K4c Krita araçları yalnız sanatsal çizimde. */
object V64KritaRules {
    fun applies(kind: CanvasKind?): Boolean = kind == CanvasKind.SIMPLE_ART
}

/**
 * v64 K4c sanatsal çizimin Seç satırındaki Krita seçimleri: elips, çokgen (ve yol), manyetik, bitişik, benzer renk.
 * Dikdörtgen, serbest (kement) ve sihirli değnek satırda zaten var.
 */
@Composable
fun v64KritaSelectItems(viewModel: CanvasEditViewModel, pick: CanvasPick): List<ToolItem> {
    val canvas by viewModel.canvas.collectAsState()
    if (!V64KritaRules.applies(canvas?.kind)) return emptyList()
    val tool by viewModel.vectorTools.tool.collectAsState()
    fun item(p: CanvasPick, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tag: String) =
        ToolItem(icon, label, { viewModel.toggleCanvasPick(p) }, selected = pick == p, tag = tag)
    return listOf(
        item(CanvasPick.ELLIPSE_SELECT, Icons.Filled.RadioButtonUnchecked, stringResource(R.string.v64_kr_select_ellipse), "v64_kr_select_ellipse"),
        ToolItem(Icons.Filled.Polyline, stringResource(R.string.v64_kr_select_polygon), { viewModel.selectVectorTool(VectorTool.POLY_LASSO) },
            selected = tool == VectorTool.POLY_LASSO, tag = "v64_kr_select_polygon"),
        item(CanvasPick.MAGNETIC_SELECT, Icons.Filled.Timeline, stringResource(R.string.v64_kr_select_magnetic), "v64_kr_select_magnetic"),
        item(CanvasPick.CONTIGUOUS_SELECT, Icons.Filled.AutoFixHigh, stringResource(R.string.v64_kr_select_contiguous), "v64_kr_select_contiguous"),
        item(CanvasPick.SIMILAR_SELECT, Icons.Filled.Contrast, stringResource(R.string.v64_kr_select_similar), "v64_kr_select_similar"),
    )
}

/**
 * v64 K4c sanatsal çizimin Çiz satırındaki Krita araçları: etkin katman türü (boya/vektör), renklendirme maskesi
 * (açıkken Uygula), akıllı yama, ölçü ve referans görsel.
 */
@Composable
fun v64KritaDrawItems(viewModel: CanvasEditViewModel): List<ToolItem> {
    val canvas by viewModel.canvas.collectAsState()
    if (!V64KritaRules.applies(canvas?.kind)) return emptyList()
    val pick by viewModel.canvasPick.collectAsState()
    val colorize by viewModel.colorize.collectAsState()
    val active by viewModel.activeLayer.collectAsState()
    val vector = canvas?.layers?.firstOrNull { it.id == active }?.vector == true
    val refLayer = remember(canvas?.layers) { viewModel.referenceLayerId()?.let { id -> canvas?.layers?.firstOrNull { it.id == id } } }
    return listOfNotNull(
        ToolItem(
            if (vector) Icons.Filled.Polyline else Icons.Filled.Brush,
            stringResource(if (vector) R.string.v64_layer_kind_vector else R.string.v64_layer_kind_paint),
            { viewModel.setLayerVector(active, !vector) }, selected = vector, tag = "v64_kr_layer_kind",
        ),
        ToolItem(Icons.Filled.Texture, stringResource(R.string.v64_kr_colorize), viewModel::toggleColorize, selected = colorize, tag = "v64_kr_colorize"),
        if (colorize) ToolItem(Icons.Filled.Check, stringResource(R.string.v64_kr_colorize_apply), { viewModel.applyColorize() }, tag = "v64_kr_colorize_apply") else null,
        ToolItem(Icons.Filled.Healing, stringResource(R.string.v64_kr_smart_patch), { viewModel.toggleCanvasPick(CanvasPick.SMART_PATCH) },
            selected = pick == CanvasPick.SMART_PATCH, tag = "v64_kr_smart_patch"),
        ToolItem(Icons.Filled.Straighten, stringResource(R.string.v64_kr_measure), { viewModel.toggleCanvasPick(CanvasPick.MEASURE) },
            selected = pick == CanvasPick.MEASURE, tag = "v64_kr_measure"),
        ToolItem(Icons.Filled.Image, stringResource(R.string.v64_kr_reference), { viewModel.requestReference() }, tag = "v64_kr_reference"),
        // v64 K16 referans görselini gizle/göster ve kaldır (yalnız referans varken)
        refLayer?.let {
            ToolItem(
                if (it.visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                stringResource(if (it.visible) R.string.v64_kr_reference_hide else R.string.v64_kr_reference_show),
                { viewModel.toggleReferenceVisible() }, selected = !it.visible, tag = "v64_kr_reference_toggle",
            )
        },
        refLayer?.let { ToolItem(Icons.Filled.Delete, stringResource(R.string.v64_kr_reference_remove), { viewModel.removeReference() }, tag = "v64_kr_reference_remove") },
    )
}
