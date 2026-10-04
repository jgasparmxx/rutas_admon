package com.gaspar.rutas.admon.ui

import androidx.compose.ui.graphics.ImageBitmap

expect object ImageLoader {
    suspend fun loadImage(url: String): ImageBitmap?
    fun decodeImage(bytes: ByteArray): ImageBitmap?
}
