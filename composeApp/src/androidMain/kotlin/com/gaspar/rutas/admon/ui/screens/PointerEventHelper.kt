package com.gaspar.rutas.admon.ui.screens

import androidx.compose.ui.Modifier

actual fun Modifier.onDesktopScroll(onScroll: (Float) -> Unit): Modifier {
    return this
}

actual fun Modifier.onDesktopRightClick(onRightClick: () -> Unit): Modifier {
    return this
}
