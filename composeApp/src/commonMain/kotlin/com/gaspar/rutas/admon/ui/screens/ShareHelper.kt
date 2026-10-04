package com.gaspar.rutas.admon.ui.screens

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformShareAction(url: String, onDismiss: () -> Unit): (() -> Unit)?
