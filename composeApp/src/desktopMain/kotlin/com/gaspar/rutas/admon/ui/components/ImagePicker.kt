package com.gaspar.rutas.admon.ui.components

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
actual fun ImagePicker(
    onImagePicked: (ByteArray?) -> Unit,
    content: @Composable (onClick: () -> Unit) -> Unit
) {
    content {
        CoroutineScope(Dispatchers.IO).launch {
            val dialog = FileDialog(null as Frame?, "Seleccionar Imagen", FileDialog.LOAD)
            dialog.setFilenameFilter { _, name -> 
                val lower = name.lowercase()
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")
            }
            dialog.isVisible = true
            val file = dialog.file
            val dir = dialog.directory
            var result: ByteArray? = null
            if (file != null && dir != null) {
                val f = File(dir, file)
                if (f.exists()) {
                    result = f.readBytes()
                }
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onImagePicked(result)
            }
        }
    }
}
