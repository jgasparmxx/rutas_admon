package com.gaspar.rutas.admon.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.gaspar.rutas.admon.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

actual object ImageLoader {
    actual suspend fun loadImage(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val baseDir = File(MainActivity.appContext.filesDir, "rutas_fotos")
            if (!baseDir.exists()) {
                baseDir.mkdirs()
            }

            val fileName = if (url.contains("tile.openstreetmap.org")) {
                "osm_" + url.substringAfter("tile.openstreetmap.org/").replace("/", "_")
            } else if (url.contains("/")) {
                url.substringAfterLast("/")
            } else {
                "${url.hashCode()}.jpg"
            }
            val localFile = File(baseDir, fileName)

            val bytes = if (localFile.exists()) {
                localFile.readBytes()
            } else {
                val connection = URL(url).openConnection()
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                val downloadedBytes = connection.getInputStream().use { it.readBytes() }
                try {
                    localFile.writeBytes(downloadedBytes)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                downloadedBytes
            }

            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            bitmap?.asImageBitmap()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    actual fun decodeImage(bytes: ByteArray): ImageBitmap? {
        return try {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            bitmap?.asImageBitmap()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
