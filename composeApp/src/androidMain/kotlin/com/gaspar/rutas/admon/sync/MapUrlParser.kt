package com.gaspar.rutas.admon.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

actual object MapUrlParser {
    actual suspend fun resolveShortUrl(url: String): String = withContext(Dispatchers.IO) {
        var currentUrl = url
        try {
            var count = 0
            while (count < 5) {
                val conn = URL(currentUrl).openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.requestMethod = "HEAD"
                conn.connectTimeout = 3000
                conn.readTimeout = 3000
                conn.useCaches = false
                
                val status = conn.responseCode
                if (status in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: break
                    currentUrl = if (loc.startsWith("http")) loc else {
                        val base = URL(currentUrl)
                        URL(base, loc).toString()
                    }
                    count++
                } else {
                    break
                }
            }
        } catch (e: Exception) {
            // Silence or log
        }
        currentUrl
    }
}
