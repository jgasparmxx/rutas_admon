@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.gaspar.rutas.admon.ui.screens

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.PointerButton

actual fun Modifier.onDesktopScroll(onScroll: (Float) -> Unit): Modifier {
    return this.onPointerEvent(PointerEventType.Scroll) { event ->
        val delta = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
        onScroll(delta)
    }
}

actual fun Modifier.onDesktopRightClick(onRightClick: () -> Unit): Modifier {
    return this.onPointerEvent(PointerEventType.Press) { event ->
        if (event.button == PointerButton.Secondary) {
            onRightClick()
        }
    }
}
