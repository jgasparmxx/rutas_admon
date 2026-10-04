package com.gaspar.rutas.admon.ui.screens

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun PlatformShareAction(url: String, onDismiss: () -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    return {
        onDismiss()
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, url)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Compartir enlace de foto")
        context.startActivity(shareIntent)
    }
}
