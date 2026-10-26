package com.gaspar.rutas.admon.ui.components

import androidx.compose.runtime.Composable

@Composable
expect fun ImagePicker(
    onImagePicked: (ByteArray?) -> Unit,
    content: @Composable (onClick: () -> Unit) -> Unit
)
