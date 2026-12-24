package com.karapp.drawguidance.ui.screens.model3d

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.content.library.science.ParamError
import com.karapp.drawguidance.content.library.science.chem.Chem
import com.karapp.drawguidance.content.library.science.chem.Embed3D
import com.karapp.drawguidance.content.model3d.Catalog3D
import com.karapp.drawguidance.content.model3d.CatalogItem
import com.karapp.drawguidance.content.model3d.Chem3D
import com.karapp.drawguidance.ui.components.NeuChip
import com.karapp.drawguidance.ui.components.NeuTextField
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.screens.canvasedit.components.SciErrorBox
import com.karapp.drawguidance.ui.screens.canvasedit.components.SciNotes
import com.karapp.drawguidance.ui.theme.NeuTheme

/** Görünümün adı (uygulama dilinde). */
@Composable
private fun viewName(v: String): String = stringResource(when (v) { Chem3D.FILL -> R.string.v64_mol_cpk; Chem3D.WIRE -> R.string.v64_mol_wire; else -> R.string.v45_mol_3d })

/**
 * v64 K13 (fen planı Madde 4) 3B Kimya kategorisinin üstünde: yazılan formül ya da addan molekül (top-çubuk, dolu küre, tel kafes)
 * ve kristal örgüsü (tür, görünüm, hücre sayısı). Kutuya dokununca [onPick] o modeli verir; hata ve uyarılar 2B molekül şeklindeki
 * gibidir.
 */
@Composable
fun Chem3DPanel(selected: String?, onPick: (CatalogItem) -> Unit, tile: Dp = 72.dp, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    var view by rememberSaveable { mutableStateOf(Chem3D.BALL) }
    var kind by rememberSaveable { mutableStateOf("nacl") }
    var fill by rememberSaveable { mutableStateOf(false) }
    var cells by rememberSaveable { mutableIntStateOf(1) }
    val read = remember(text) { if (text.isBlank()) null else Chem.tryRead(text) }
    val card = Modifier.fillMaxWidth().background(colors.accent.copy(alpha = 0.06f), RoundedCornerShape(14.dp)).padding(10.dp)
    Column(modifier.fillMaxWidth().testTag("chem3d_panel"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuTextField(
                text, { text = it }, stringResource(R.string.v64_m3_formula), Modifier.fillMaxWidth().testTag("chem3d_formula"),
                placeholder = stringResource(R.string.v64_m3_formula_hint), isError = read?.second != null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chem3D.views.forEach { v -> NeuChip(viewName(v), v == view, { view = v }, Modifier.testTag("chem3d_view_$v")) }
            }
            val r = read?.first
            read?.second?.let { e -> SciErrorBox(ParamError(ParamError.Code.CHEMISTRY, e.toString(), chem = e), text, null, onApply = { text = it }) }
            if (r != null) {
                val item = remember(text, view) { Catalog3D.byId(Chem3D.molId(view, text)) }
                if (item == null) {
                    Text(stringResource(R.string.v64_m3_large, Chem3D.MAX_ATOMS), color = colors.danger, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("chem3d_large"))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CatalogTile(item, tile, item.id == selected, onPick, Modifier.width(tile + 24.dp).testTag("chem3d_result"))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SciNotes(r.warnings.map { it.name })
                            val bent = remember(text) { Embed3D.puckers(r.mol.explicitH()) }
                            if (bent) Text(stringResource(R.string.v64_m3_ring_note), style = MaterialTheme.typography.bodySmall, color = colors.contentMuted, modifier = Modifier.testTag("chem3d_ring_note"))
                        }
                    }
                }
            }
        }
        Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.v64_m3_lattice), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chem3D.lattices.forEach { l -> NeuChip(l.title, l.kind == kind, { kind = l.kind }, Modifier.testTag("chem3d_lattice_${l.kind}")) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuChip(viewName(Chem3D.BALL), !fill, { fill = false }, Modifier.testTag("chem3d_lat_ball"))
                NeuChip(viewName(Chem3D.FILL), fill, { fill = true }, Modifier.testTag("chem3d_lat_fill"))
                Text(stringResource(R.string.v64_m3_cells), style = MaterialTheme.typography.labelMedium, color = colors.contentMuted)
                for (n in 1..Chem3D.MAX_CELLS) NeuChip("$n", n == cells, { cells = n }, Modifier.testTag("chem3d_cells_$n"))
            }
            val item = remember(kind, fill, cells) { Catalog3D.byId(Chem3D.latId(kind, if (fill) Chem3D.FILL else Chem3D.BALL, cells)) }
            if (item != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CatalogTile(item, tile, item.id == selected, onPick, Modifier.width(tile + 24.dp).testTag("chem3d_lattice_result"))
                Text(item.description, style = MaterialTheme.typography.bodySmall, color = colors.contentMuted, modifier = Modifier.weight(1f))
            }
        }
    }
}
