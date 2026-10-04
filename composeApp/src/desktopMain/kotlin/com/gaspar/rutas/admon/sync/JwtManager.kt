package com.gaspar.rutas.admon.sync

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Implementación de generación de JWT HS256 para Desktop (JVM).
 */
actual object JwtManager {

    actual fun generateToken(
        email: String,
        telefono: String,
        rol: String,
        idAgrupacion: String?,
        validityDays: Int
    ): String {
        val cleanEmail = email.trim().lowercase()
        val cleanTelefono = telefono.trim()
        val cleanRol = rol.trim().uppercase().ifEmpty { "A" }

        val header = JSONObject().apply {
            put("alg", "HS256")
            put("typ", "JWT")
        }

        val nowSeconds = System.currentTimeMillis() / 1000L
        val expSeconds = nowSeconds + (validityDays.toLong() * 24L * 60L * 60L)

        val payload = JSONObject().apply {
            put("role", "senderista") // Rol de conexión en PostgreSQL
            put("rol", cleanRol)      // 'A' (Admin Agrupación) o 'O' (Dueño)
            put("email", cleanEmail)
            if (cleanTelefono.isNotEmpty()) {
                put("telefono", cleanTelefono)
            }
            if (!idAgrupacion.isNullOrBlank()) {
                put("id_agrupacion", idAgrupacion.trim())
            }
            put("iat", nowSeconds)
            put("exp", expSeconds)
        }

        val headerBase64 = base64UrlEncode(header.toString().toByteArray(StandardCharsets.UTF_8))
        val payloadBase64 = base64UrlEncode(payload.toString().toByteArray(StandardCharsets.UTF_8))
        val signingInput = "$headerBase64.$payloadBase64"

        val secretBytes = SecureCredentialsManager.getJwtSecret().toByteArray(StandardCharsets.UTF_8)
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secretBytes, "HmacSHA256"))
        val signatureBytes = mac.doFinal(signingInput.toByteArray(StandardCharsets.UTF_8))
        val signatureBase64 = base64UrlEncode(signatureBytes)

        return "$signingInput.$signatureBase64"
    }

    private fun base64UrlEncode(bytes: ByteArray): String {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
