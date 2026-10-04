package com.gaspar.rutas.admon.sync

expect object MapUrlParser {
    suspend fun resolveShortUrl(url: String): String
}

object MapUrlHelper {
    private val regexAt = Regex("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)")
    private val regexPlace = Regex("/place/(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)")
    private val regexParam = Regex("[?&](q|ll|cbll|daddr|saddr)=(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)")

    fun extractCoordinates(url: String): Pair<Double, Double>? {
        val matchAt = regexAt.find(url)
        if (matchAt != null) {
            val lat = matchAt.groupValues[1].toDoubleOrNull()
            val lng = matchAt.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null) return Pair(lat, lng)
        }

        val matchPlace = regexPlace.find(url)
        if (matchPlace != null) {
            val lat = matchPlace.groupValues[1].toDoubleOrNull()
            val lng = matchPlace.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null) return Pair(lat, lng)
        }

        val matchParam = regexParam.find(url)
        if (matchParam != null) {
            val lat = matchParam.groupValues[2].toDoubleOrNull()
            val lng = matchParam.groupValues[3].toDoubleOrNull()
            if (lat != null && lng != null) return Pair(lat, lng)
        }

        return null
    }

    suspend fun extractCoordinatesFromUrl(url: String): Pair<Double, Double>? {
        val direct = extractCoordinates(url)
        if (direct != null) return direct

        if (url.contains("maps.app.goo.gl") || url.contains("goo.gl/maps")) {
            val resolved = try {
                MapUrlParser.resolveShortUrl(url)
            } catch (e: Exception) {
                url
            }
            return extractCoordinates(resolved)
        }
        return null
    }
}
