package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.components.NeuIconButton
import com.karapp.drawguidance.ui.components.NeuSurface
import com.karapp.drawguidance.ui.theme.NeuTheme

/**
 * v59 K24 vektörel çizimde alt menüden açılan işlemlerin ayarları ayrı pencere yerine alt menüde açılır alan olarak
 * gösterilir. [AlertDialog] ile aynı biçimde çağrılır (başlık, içerik, onay ve vazgeç düğmeleri); bulunduğu yerde (alt
 * paneldeki düğmenin altında) bir kart olarak açılır, kapatma düğmesi [onDismissRequest]'i çağırır.
 */
@Composable
fun InlineDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") containerColor: Color = Color.Unspecified,
) {
    val colors = NeuTheme.colors
    NeuSurface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).testTag("v59_inline_panel"),
        shape = RoundedCornerShape(18.dp), elevation = 4.dp,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    ProvideTextStyle(MaterialTheme.typography.titleSmall) { title?.invoke() }
                }
                NeuIconButton(Icons.Filled.Close, stringResource(R.string.close), onDismissRequest, size = 32.dp, modifier = Modifier.testTag("v59_inline_close"))
            }
            if (text != null) {
                Box(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    CompositionLocalProvider(LocalContentColor provides colors.content) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}

/**
 * v59 K24 ekranın altına yerleşen açılır alan yuvası (alt menünün üstünde): araç satırındaki bir düğmenin ayarları
 * ([InlineDialog]) buraya açılır; tuvalin geri kalanı kullanılabilir kalır.
 */
@Composable
fun InlineDock(bottomPadding: androidx.compose.ui.unit.Dp = 88.dp, content: @Composable () -> Unit) {
    // Açılır alan en üstte durur (alttaki araç satırları ve tuval hareketleri onu örtmez); arkası karartılmaz ve
    // dokununca kapanmaz: tuval görünür kalır
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.ui.window.Popup(
        alignment = Alignment.BottomCenter,
        offset = with(density) { androidx.compose.ui.unit.IntOffset(0, -bottomPadding.roundToPx()) },
        properties = androidx.compose.ui.window.PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Box(Modifier.widthIn(max = 560.dp).navigationBarsPadding().testTag("v59_inline_dock")) { content() }
    }
}
