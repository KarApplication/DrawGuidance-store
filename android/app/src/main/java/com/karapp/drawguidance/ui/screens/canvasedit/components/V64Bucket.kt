package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.data.model.CanvasKind
import com.karapp.drawguidance.data.model.GradientSpec
import com.karapp.drawguidance.ui.common.hexToColor
import com.karapp.drawguidance.ui.components.NeuButton
import com.karapp.drawguidance.ui.components.NeuSheet
import com.karapp.drawguidance.ui.components.V64GradientTool
import com.karapp.drawguidance.ui.i18n.Text
import com.karapp.drawguidance.ui.theme.NeuTheme

/**
 * v64 K4e Boya kutusunun boyası: düz renk ya da gradyan (biri dolu). Boya kutusu etkinken tuvale her dokunuş
 * dokunulan elemanı seçer ve bu boyayı uygular (bkz. [com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel.bucketAt]).
 */
data class BucketPaint(val colorHex: String? = null, val gradient: GradientSpec? = null) {
    val isGradient: Boolean get() = gradient != null
}

/** v64 K4e: yeni Boya kutusu ve Gradyan aracı yalnız sanatsal ve vektörel çizimde. */
object V64BucketRules {
    fun applies(kind: CanvasKind?): Boolean = kind == CanvasKind.ART || kind == CanvasKind.SIMPLE_ART
}

/**
 * v64 K4e Boya kutusu / Gradyan penceresi. Renk kipinde hızlı renkler ve HSV/RGB seçici; gradyan kipinde özel gradyan
 * aracı. "Boyamaya başla" ile pencere kapanır ve boya kutusu etkin olur: dokunulan eleman (şekil ya da kapalı kalem
 * çizimi) seçilip boyanır, hiçbir şeye dokunulmazsa arka plan boyanır.
 */
@Composable
fun V64BucketSheet(
    gradientMode: Boolean,
    initialColorHex: String,
    initialGradient: GradientSpec?,
    onStart: (BucketPaint) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NeuTheme.colors
    var hex by remember { mutableStateOf(initialColorHex.uppercase()) }
    var gradient by remember { mutableStateOf(initialGradient ?: com.karapp.drawguidance.ui.components.V64Gradient.DEFAULT) }
    var pickerKey by remember { mutableIntStateOf(0) }
    NeuSheet(onDismiss) {
        Column(
            Modifier.fillMaxWidth().testTag(if (gradientMode) "v64_gradient_sheet" else "v64_bucket_sheet")
                .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(if (gradientMode) R.string.v64_gradient_tool else R.string.fill_color), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(if (gradientMode) R.string.v64_gradient_hint else R.string.v64_bucket_hint),
                style = MaterialTheme.typography.bodySmall, color = colors.contentMuted,
            )
            if (gradientMode) {
                V64GradientTool(gradient, { if (it != null) gradient = it }, allowNone = false)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickColors.forEach { q ->
                        val on = q.equals(hex, true)
                        Box(
                            Modifier.weight(1f).size(26.dp).clip(CircleShape).background(hexToColor(q))
                                .border(if (on) 3.dp else 1.dp, if (on) colors.accent else colors.contentMuted.copy(alpha = 0.4f), CircleShape)
                                .clickable { hex = q; pickerKey++ }
                                .testTag("v64_bucket_quick_${q.removePrefix("#")}")
                                .semantics { contentDescription = q },
                        )
                    }
                }
                key(pickerKey) { HsvColorPicker(colorHex = hex, onColorChange = { hex = it.uppercase() }) }
            }
            NeuButton(
                stringResource(R.string.v64_bucket_start),
                { onStart(if (gradientMode) BucketPaint(gradient = gradient) else BucketPaint(colorHex = hex)); onDismiss() },
                Modifier.fillMaxWidth().testTag("v64_bucket_start"), primary = true, icon = Icons.Filled.FormatColorFill,
            )
        }
    }
}
