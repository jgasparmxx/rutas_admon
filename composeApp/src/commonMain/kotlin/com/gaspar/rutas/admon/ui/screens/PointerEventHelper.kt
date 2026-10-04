package com.gaspar.rutas.admon.ui.screens

import androidx.compose.ui.Modifier

expect fun Modifier.onDesktopScroll(onScroll: (Float) -> Unit): Modifier
expect fun Modifier.onDesktopRightClick(onRightClick: () -> Unit): Modifier
