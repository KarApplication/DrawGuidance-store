package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BorderAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.Stroke
import com.karapp.drawguidance.ui.drawing.TableShape
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel
import com.karapp.drawguidance.ui.theme.NeuTheme

/** v64 K8 not alma tablosu: 9×9 seçici ve Seç panelindeki tablo araçları. */
object V64Table {
    const val GRID = 9

    /** Izgarada dokunulan (ya da sürüklenen) noktanın satır/sütun sayısı (1…9). */
    fun cellAt(x: Float, y: Float, size: IntSize): Pair<Int, Int> {
        if (size.width <= 0 || size.height <= 0) return 1 to 1
        val c = (x / size.width * GRID).toInt().coerceIn(0, GRID - 1)
        val r = (y / size.height * GRID).toInt().coerceIn(0, GRID - 1)
        return (r + 1) to (c + 1)
    }
}

/**
 * 9×9 pasif ızgara: dokunulan ya da sürüklenen hücreye kadar olan alan tablonun satır ve sütun sayısıdır. Daha büyük
 * tablo için altındaki sayaçlar (en çok [TableShape.MAX_ROWS] × [TableShape.MAX_COLS]) kullanılır.
 */
@Composable
fun V64TableGrid(rows: Int, cols: Int, onPick: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.v64_table_grid_label, rows, cols), style = MaterialTheme.typography.titleMedium,
            color = colors.content, modifier = Modifier.testTag("v64_table_grid_label"),
        )
        Box(
            Modifier.fillMaxWidth().widthIn(max = 320.dp).aspectRatio(1f).testTag("v64_table_grid")
                .pointerInput(Unit) { detectTapGestures { o -> V64Table.cellAt(o.x, o.y, size).let { onPick(it.first, it.second) } } }
                .pointerInput(Unit) {
                    detectDragGestures(onDragStart = { o -> V64Table.cellAt(o.x, o.y, size).let { onPick(it.first, it.second) } }) { ch, _ ->
                        V64Table.cellAt(ch.position.x, ch.position.y, size).let { onPick(it.first, it.second) }
                    }
                },
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (r in 0 until V64Table.GRID) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (c in 0 until V64Table.GRID) {
                            val on = r < rows && c < cols
                            Box(
                                Modifier.weight(1f).fillMaxHeight()
                                    .background(if (on) colors.accent.copy(alpha = 0.35f) else colors.background, RoundedCornerShape(3.dp))
                                    .border(1.dp, if (on) colors.accent else colors.contentMuted.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                                    .testTag("v64_table_cell_${r}_$c"),
                            )
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.v64_table_grid_hint), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted)
    }
}

/** Seç panelinde tek seçili tablonun araçları: satır/sütun ekle-sil, başlıklar, dönüşümlü renk, çizgiler, ayarlar. */
@Composable
fun v64TableSelectItems(viewModel: CanvasEditViewModel, table: Stroke?): List<ToolItem> {
    if (table == null) return emptyList()
    val p = table.shape?.params.orEmpty()
    val t = viewModel.tables
    val nr = TableShape.rows(p); val nc = TableShape.cols(p)
    return listOf(
        ToolItem(Icons.Filled.Edit, stringResource(R.string.v52_table_edit), { t.editSelected() }, tag = "v64_table_settings"),
        ToolItem(Icons.Filled.TableRows, stringResource(R.string.v52_table_add_below), { t.addRow() }, enabled = nr < TableShape.MAX_ROWS, tag = "v64_table_row_add"),
        ToolItem(Icons.Filled.ViewStream, stringResource(R.string.v64_table_row_remove), { t.removeRow() }, enabled = nr > 1, tag = "v64_table_row_remove"),
        ToolItem(Icons.Filled.ViewColumn, stringResource(R.string.v52_table_add_right), { t.addCol() }, enabled = nc < TableShape.MAX_COLS, tag = "v64_table_col_add"),
        ToolItem(Icons.Filled.ViewWeek, stringResource(R.string.v64_table_col_remove), { t.removeCol() }, enabled = nc > 1, tag = "v64_table_col_remove"),
        ToolItem(Icons.Filled.Title, stringResource(R.string.v52_table_header_row), { t.toggleHeaderRow() }, selected = TableShape.flag(p, "hr", true), tag = "v64_table_hr"),
        ToolItem(Icons.Filled.Title, stringResource(R.string.v52_table_header_col), { t.toggleHeaderCol() }, selected = TableShape.flag(p, "hc", false), tag = "v64_table_hc"),
        ToolItem(Icons.Filled.Reorder, stringResource(R.string.v52_table_zebra), { t.toggleZebra() }, selected = TableShape.flag(p, "zebra", true), tag = "v64_table_zebra"),
        ToolItem(Icons.Filled.BorderAll, stringResource(R.string.v52_table_borders), { t.nextBorder() }, tag = "v64_table_border"),
    )
}
