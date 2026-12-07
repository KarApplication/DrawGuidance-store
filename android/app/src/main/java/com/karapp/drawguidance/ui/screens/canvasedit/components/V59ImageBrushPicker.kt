package com.karapp.drawguidance.ui.screens.canvasedit.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.karapp.drawguidance.R
import com.karapp.drawguidance.ui.screens.canvasedit.CanvasEditViewModel

/**
 * v59 son teslim: fırça seçim penceresindeki "Resimden fırça": resim seçilir, fırça ucu olur ve verilen adla (boşsa
 * "Resimden fırça N") kişisel fırça olarak kaydedilir. (Ayrı işlev: CanvasEditScreen JVM yöntem sınırına dayanıyor.)
 */
@Composable
fun rememberImageBrushPicker(viewModel: CanvasEditViewModel, personalCount: Int): (String) -> Unit {
    var pending by remember { mutableStateOf("") }
    val label = stringResource(R.string.v56_image_brush)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.createImageBrush(uri, saveAs = pending)
    }
    return { name ->
        pending = name.ifBlank { label + " " + (personalCount + 1) }
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}
