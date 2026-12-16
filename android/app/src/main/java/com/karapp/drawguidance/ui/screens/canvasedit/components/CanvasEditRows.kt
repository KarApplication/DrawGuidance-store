package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BorderBottom
import androidx.compose.material.icons.filled.BorderLeft
import androidx.compose.material.icons.filled.BorderRight
import androidx.compose.material.icons.filled.BorderTop
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.screens.canvasedit.editor.ViewportState

/** Düzenleyicinin Taşı (ok düğmeleri, ortala) ve Genişlet (kenarlar, sığdır) satırları. */
@Composable
fun moveAndFrameItems(viewModel: CanvasEditViewModel, viewport: ViewportState, hasSelection: Boolean, step: Float, fitText: String): Pair<List<ToolItem>, List<ToolItem>> {
    val moveItems = listOf(
        ToolItem(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.move_nudge_left), { viewModel.moveSelected(-step, 0f) }, enabled = hasSelection),
        ToolItem(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_nudge_up), { viewModel.moveSelected(0f, -step) }, enabled = hasSelection),
        ToolItem(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_nudge_down), { viewModel.moveSelected(0f, step) }, enabled = hasSelection),
        ToolItem(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.move_nudge_right), { viewModel.moveSelected(step, 0f) }, enabled = hasSelection),
        ToolItem(Icons.Filled.CenterFocusStrong, stringResource(R.string.move_center), viewModel::centerSelection, enabled = hasSelection),
    )
    // Genişlet: kenarlardan (%10) genişletme ve kağıdı sığdırma
    val frameItems = listOf(
        ToolItem(Icons.Filled.BorderLeft, stringResource(R.string.expand_left), { viewModel.expandSide(CanvasEditViewModel.Side.LEFT) }),
        ToolItem(Icons.Filled.BorderTop, stringResource(R.string.expand_top), { viewModel.expandSide(CanvasEditViewModel.Side.TOP) }),
        ToolItem(Icons.Filled.BorderBottom, stringResource(R.string.expand_bottom), { viewModel.expandSide(CanvasEditViewModel.Side.BOTTOM) }),
        ToolItem(Icons.Filled.BorderRight, stringResource(R.string.expand_right), { viewModel.expandSide(CanvasEditViewModel.Side.RIGHT) }),
        ToolItem(Icons.Filled.ZoomOutMap, fitText, viewport::fit),
    )
    return moveItems to frameItems
}
