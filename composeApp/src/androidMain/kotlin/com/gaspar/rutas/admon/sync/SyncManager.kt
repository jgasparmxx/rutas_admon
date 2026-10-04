package com.gaspar.rutas.admon.sync

import com.gaspar.rutas.admon.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

actual class SyncManager actual constructor() {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(35, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private fun baseUrl(): String = SecureCredentialsManager.getPostgrestBaseUrl().trimEnd('/')

    @Volatile
    private var cachedJwtToken: String? = null
    @Volatile
    private var cachedJwtRole: String? = null

    private fun getActiveJwtToken(): String {
        val groupId = SessionManager.getLoggedInGroupId()
        val email = SessionManager.getAdminEmail() ?: "jgasparmxx@gmail.com"
        val phone = SessionManager.getAdminPhone() ?: "9616603835"
        val role = SessionManager.getAdminRole() ?: if (email.equals("jgasparmxx@gmail.com", ignoreCase = true)) "O" else "A"

        if (cachedJwtToken != null && cachedJwtRole == role) {
            return cachedJwtToken!!
        }

        val token = JwtManager.generateToken(
            email = email,
            telefono = phone,
            rol = role,
            idAgrupacion = if (role == "O") null else groupId
        )
        cachedJwtToken = token
        cachedJwtRole = role
        return token
    }

    @Volatile
    private var isJwtSupportedByServer: Boolean = true
    @Volatile
    private var lastJwtCheckTime: Long = 0L

    private fun shouldAttemptJwt(): Boolean {
        if (isJwtSupportedByServer) return true
        val now = System.currentTimeMillis()
        if (now - lastJwtCheckTime > 5 * 60 * 1000L) {
            return true
        }
        return false
    }

    private fun isJwtSecretMissingError(code: Int, body: String): Boolean {
        return (code == 500 || code == 401) && (
            body.contains("Server lacks JWT secret", ignoreCase = true) ||
            body.contains("PGRST300", ignoreCase = true) ||
            body.contains("JWT secret not found", ignoreCase = true) ||
            body.contains("secret not found", ignoreCase = true)
        )
    }

    private fun encode(str: String): String = URLEncoder.encode(str, "UTF-8")

    // --- Helpers de Fecha y Timestamp ---

    private fun parseIsoOrMillisToMillis(raw: Any?): Long? {
        if (raw == null) return null
        val str = raw.toString().trim()
        if (str.isEmpty() || str == "null") return null
        str.toLongOrNull()?.let { return it }
        return try {
            val isoClean = if (str.endsWith("Z") || str.contains("+")) str else "${str}Z"
            OffsetDateTime.parse(isoClean).toInstant().toEpochMilli()
        } catch (e: Exception) {
            try {
                LocalDateTime.parse(str.replace(" ", "T")).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (e2: Exception) {
                try {
                    LocalDate.parse(str).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                } catch (e3: Exception) {
                    null
                }
            }
        }
    }

    private fun formatMillisToIsoTimestamp(raw: Any?): String? {
        if (raw == null) return null
        val str = raw.toString().trim()
        if (str.isEmpty() || str == "null") return null
        val millis = str.toLongOrNull()
        if (millis != null) {
            return Instant.ofEpochMilli(millis).toString()
        }
        return str
    }

    private fun formatMillisToDateOnly(raw: Any?): String? {
        if (raw == null) return null
        val str = raw.toString().trim()
        if (str.isEmpty() || str == "null") return null
        val millis = str.toLongOrNull()
        if (millis != null) {
            return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        }
        return str
    }

    // --- Métodos de Ejecución HTTP ---

    private fun executeGet(endpointAndQuery: String, overrideToken: String? = null): String {
        val url = "${baseUrl()}/$endpointAndQuery"

        fun buildRequest(useToken: Boolean): Request {
            val builder = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
            if (useToken) {
                val token = overrideToken ?: getActiveJwtToken()
                if (token.isNotEmpty()) {
                    builder.header("Authorization", "Bearer $token")
                }
            }
            return builder.build()
        }

        val tryJwt = shouldAttemptJwt()
        val initialRequest = buildRequest(useToken = tryJwt)

        client.newCall(initialRequest).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (tryJwt && isJwtSecretMissingError(response.code, bodyStr)) {
                isJwtSupportedByServer = false
                lastJwtCheckTime = System.currentTimeMillis()
                client.newCall(buildRequest(useToken = false)).execute().use { retryResp ->
                    val retryBody = retryResp.body?.string() ?: ""
                    if (!retryResp.isSuccessful) {
                        val errMsg = "HTTP ${retryResp.code} en GET $endpointAndQuery: $retryBody"
                        try { java.io.File("errores_sync.txt").appendText(errMsg + "\n") } catch (e2: Exception) {}
                        throw Exception(errMsg)
                    }
                    return retryBody
                }
            }

            if (!response.isSuccessful) {
                val errMsg = "HTTP ${response.code} en GET $endpointAndQuery: $bodyStr"
                try { java.io.File("errores_sync.txt").appendText(errMsg + "\n") } catch (e2: Exception) {}
                throw Exception(errMsg)
            }
            if (tryJwt) {
                isJwtSupportedByServer = true
            }
            return bodyStr
        }
    }

    private fun executePost(
        endpoint: String,
        jsonPayload: String,
        prefer: String = "resolution=merge-duplicates,return=representation",
        overrideToken: String? = null
    ): String {
        val url = "${baseUrl()}/$endpoint"

        fun buildRequest(useToken: Boolean): Request {
            val builder = Request.Builder()
                .url(url)
                .post(jsonPayload.toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
            if (prefer.isNotEmpty()) {
                builder.header("Prefer", prefer)
            }
            if (useToken) {
                val token = overrideToken ?: getActiveJwtToken()
                if (token.isNotEmpty()) {
                    builder.header("Authorization", "Bearer $token")
                }
            }
            return builder.build()
        }

        val tryJwt = shouldAttemptJwt()
        val initialRequest = buildRequest(useToken = tryJwt)

        client.newCall(initialRequest).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (tryJwt && isJwtSecretMissingError(response.code, bodyStr)) {
                isJwtSupportedByServer = false
                lastJwtCheckTime = System.currentTimeMillis()
                client.newCall(buildRequest(useToken = false)).execute().use { retryResp ->
                    val retryBody = retryResp.body?.string() ?: ""
                    if (!retryResp.isSuccessful) {
                        throw Exception("HTTP ${retryResp.code} en POST $endpoint: $retryBody")
                    }
                    return retryBody
                }
            }

            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code} en POST $endpoint: $bodyStr")
            }
            if (tryJwt) {
                isJwtSupportedByServer = true
            }
            return bodyStr
        }
    }

    private fun executePatch(
        endpointAndQuery: String,
        jsonPayload: String,
        prefer: String = "return=representation",
        overrideToken: String? = null
    ): String {
        val url = "${baseUrl()}/$endpointAndQuery"

        fun buildRequest(useToken: Boolean): Request {
            val builder = Request.Builder()
                .url(url)
                .patch(jsonPayload.toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
            if (prefer.isNotEmpty()) {
                builder.header("Prefer", prefer)
            }
            if (useToken) {
                val token = overrideToken ?: getActiveJwtToken()
                if (token.isNotEmpty()) {
                    builder.header("Authorization", "Bearer $token")
                }
            }
            return builder.build()
        }

        val tryJwt = shouldAttemptJwt()
        val initialRequest = buildRequest(useToken = tryJwt)

        client.newCall(initialRequest).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (tryJwt && isJwtSecretMissingError(response.code, bodyStr)) {
                isJwtSupportedByServer = false
                lastJwtCheckTime = System.currentTimeMillis()
                client.newCall(buildRequest(useToken = false)).execute().use { retryResp ->
                    val retryBody = retryResp.body?.string() ?: ""
                    if (!retryResp.isSuccessful) {
                        throw Exception("HTTP ${retryResp.code} en PATCH $endpointAndQuery: $retryBody")
                    }
                    return retryBody
                }
            }

            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code} en PATCH $endpointAndQuery: $bodyStr")
            }
            if (tryJwt) {
                isJwtSupportedByServer = true
            }
            return bodyStr
        }
    }

    private fun executeDelete(endpointAndQuery: String, overrideToken: String? = null): Int {
        val url = "${baseUrl()}/$endpointAndQuery"

        fun buildRequest(useToken: Boolean): Request {
            val builder = Request.Builder()
                .url(url)
                .delete()
                .header("Prefer", "count=exact")
            if (useToken) {
                val token = overrideToken ?: getActiveJwtToken()
                if (token.isNotEmpty()) {
                    builder.header("Authorization", "Bearer $token")
                }
            }
            return builder.build()
        }

        val tryJwt = shouldAttemptJwt()
        val initialRequest = buildRequest(useToken = tryJwt)

        client.newCall(initialRequest).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (tryJwt && isJwtSecretMissingError(response.code, bodyStr)) {
                isJwtSupportedByServer = false
                lastJwtCheckTime = System.currentTimeMillis()
                client.newCall(buildRequest(useToken = false)).execute().use { retryResp ->
                    if (!retryResp.isSuccessful) {
                        val retryBody = retryResp.body?.string() ?: ""
                        throw Exception("HTTP ${retryResp.code} en DELETE $endpointAndQuery: $retryBody")
                    }
                    val contentRange = retryResp.header("Content-Range")
                    return contentRange?.substringAfterLast('/')?.toIntOrNull() ?: if (retryResp.code == 204) 1 else 0
                }
            }

            if (!response.isSuccessful) {
                throw Exception("HTTP ${response.code} en DELETE $endpointAndQuery: $bodyStr")
            }
            if (tryJwt) {
                isJwtSupportedByServer = true
            }
            val contentRange = response.header("Content-Range")
            return contentRange?.substringAfterLast('/')?.toIntOrNull() ?: if (response.code == 204) 1 else 0
        }
    }

    // --- Mapeos JSON <-> Entities ---

    private fun AgrupacionEntity.toJson(): JSONObject {
        return JSONObject().apply {
            put("id_agrupacion", idAgrupacion)
            put("nombre", nombre)
            put("responsable", responsable)
            put("telefono", telefono)
            put("email", email)
            formatMillisToIsoTimestamp(fechaCreacion)?.let { put("fecha_creacion", it) }
            if (!clave.isNullOrBlank()) {
                put("clave", clave)
            }
            val effectiveFupdate = if (fupdate > 0) fupdate else System.currentTimeMillis()
            formatMillisToIsoTimestamp(effectiveFupdate)?.let { put("fupdate", it) }
        }
    }

    private fun jsonToAgrupacionEntity(obj: JSONObject): AgrupacionEntity {
        val fcMillis = parseIsoOrMillisToMillis(obj.opt("fecha_creacion"))?.toString() ?: ""
        return AgrupacionEntity(
            idAgrupacion = obj.optString("id_agrupacion", "").trim(),
            nombre = obj.optString("nombre", ""),
            responsable = obj.optString("responsable", ""),
            telefono = obj.optString("telefono", ""),
            email = obj.optString("email", ""),
            fechaCreacion = fcMillis,
            clave = if (obj.has("clave") && !obj.isNull("clave")) obj.optString("clave") else null,
            fupdate = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L
        )
    }

    private fun SenderistaEntity.toJson(): JSONObject {
        return JSONObject().apply {
            put("email", email.trim().lowercase())
            put("rol", rol)
            put("telefono", telefono)
            put("nombre", nombre)
            put("sexo", sexo)
            if (!idAgrupacion.isNullOrBlank()) put("id_agrupacion", idAgrupacion) else put("id_agrupacion", JSONObject.NULL)
            formatMillisToDateOnly(fechaNacimiento)?.let { put("fecha_nacimiento", it) }
            put("a_quienes_avisar", aQuienesAvisar)
            put("a_quien_avisar_telefono1", aQuienAvisarTelefono1)
            if (!aQuienAvisarTelefono2.isNullOrBlank()) put("a_quien_avisar_telefono2", aQuienAvisarTelefono2) else put("a_quien_avisar_telefono2", JSONObject.NULL)
            put("tiene_enfermedad_cronica", tieneEnfermedadCronica)
            if (!enfermedadCronica1.isNullOrBlank()) put("enfermedad_cronica1", enfermedadCronica1) else put("enfermedad_cronica1", JSONObject.NULL)
            if (!enfermedadCronica2.isNullOrBlank()) put("enfermedad_cronica2", enfermedadCronica2) else put("enfermedad_cronica2", JSONObject.NULL)
            put("tiene_auto", tieneAuto ?: "N")
            if (!direccion.isNullOrBlank()) put("direccion", direccion) else put("direccion", JSONObject.NULL)
            put("lleva_mascota", llevaMascota ?: "N")
            if (!alergias.isNullOrBlank()) put("alergias", alergias) else put("alergias", JSONObject.NULL)
            put("tipo_sangre", tipoSangre)
            if (!seguroMedico.isNullOrBlank()) put("seguro_medico", seguroMedico) else put("seguro_medico", JSONObject.NULL)
            put("nivel_senderista", nivelSenderista)
            val effectiveFupdate = if (fupdate > 0) fupdate else System.currentTimeMillis()
            formatMillisToIsoTimestamp(effectiveFupdate)?.let { put("fupdate", it) }
            if (!idBeacon.isNullOrBlank()) put("id_beacon", idBeacon) else put("id_beacon", JSONObject.NULL)
            if (minimoLongitud != null) put("minimo_longitud", minimoLongitud) else put("minimo_longitud", JSONObject.NULL)
            put("bloqueado", bloqueado)
            put("consentimiento_terminos", consentimientoTerminos)
            put("consentimiento_ficha_medica", consentimientoFichaMedica)
            put("consentimiento_gps_multimedia", consentimientoGpsMultimedia)
            if (timestampConsentimientoUtc != null) put("timestamp_consentimiento_utc", timestampConsentimientoUtc) else put("timestamp_consentimiento_utc", JSONObject.NULL)
        }
    }

    private fun jsonToSenderistaEntity(obj: JSONObject): SenderistaEntity {
        val fnMillis = parseIsoOrMillisToMillis(obj.opt("fecha_nacimiento"))?.toString() ?: obj.optString("fecha_nacimiento", "")
        val fupdateMillis = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L
        return SenderistaEntity(
            email = obj.optString("email", "").trim(),
            rol = obj.optString("rol", "S"),
            telefono = obj.optString("telefono", ""),
            nombre = obj.optString("nombre", ""),
            sexo = obj.optString("sexo", "M"),
            idAgrupacion = if (obj.has("id_agrupacion") && !obj.isNull("id_agrupacion")) obj.optString("id_agrupacion").trim().ifBlank { null } else null,
            fechaNacimiento = fnMillis,
            aQuienesAvisar = obj.optString("a_quienes_avisar", ""),
            aQuienAvisarTelefono1 = obj.optString("a_quien_avisar_telefono1", ""),
            aQuienAvisarTelefono2 = if (obj.has("a_quien_avisar_telefono2") && !obj.isNull("a_quien_avisar_telefono2")) obj.optString("a_quien_avisar_telefono2") else null,
            tieneEnfermedadCronica = obj.optString("tiene_enfermedad_cronica", "N"),
            enfermedadCronica1 = if (obj.has("enfermedad_cronica1") && !obj.isNull("enfermedad_cronica1")) obj.optString("enfermedad_cronica1") else null,
            enfermedadCronica2 = if (obj.has("enfermedad_cronica2") && !obj.isNull("enfermedad_cronica2")) obj.optString("enfermedad_cronica2") else null,
            tieneAuto = obj.optString("tiene_auto", "N"),
            direccion = if (obj.has("direccion") && !obj.isNull("direccion")) obj.optString("direccion") else null,
            llevaMascota = obj.optString("lleva_mascota", "N"),
            alergias = if (obj.has("alergias") && !obj.isNull("alergias")) obj.optString("alergias") else null,
            tipoSangre = obj.optString("tipo_sangre", "O+"),
            seguroMedico = if (obj.has("seguro_medico") && !obj.isNull("seguro_medico")) obj.optString("seguro_medico") else null,
            nivelSenderista = obj.optString("nivel_senderista", "principiante"),
            fupdate = fupdateMillis,
            idBeacon = if (obj.has("id_beacon") && !obj.isNull("id_beacon")) obj.optString("id_beacon") else null,
            minimoLongitud = if (obj.has("minimo_longitud") && !obj.isNull("minimo_longitud")) obj.optDouble("minimo_longitud") else null,
            bloqueado = obj.optBoolean("bloqueado", false),
            consentimientoTerminos = obj.optBoolean("consentimiento_terminos", false),
            consentimientoFichaMedica = obj.optBoolean("consentimiento_ficha_medica", false),
            consentimientoGpsMultimedia = obj.optBoolean("consentimiento_gps_multimedia", false),
            timestampConsentimientoUtc = if (obj.has("timestamp_consentimiento_utc") && !obj.isNull("timestamp_consentimiento_utc")) obj.optLong("timestamp_consentimiento_utc") else null
        )
    }

    private fun jsonToRutaEntity(obj: JSONObject): RutaEntity {
        val fechaMillis = parseIsoOrMillisToMillis(obj.opt("fecha"))?.toString() ?: obj.optString("fecha", "")
        val fInicioMillis = parseIsoOrMillisToMillis(obj.opt("fecha_hora_inicio"))?.toString()
        val fFinMillis = parseIsoOrMillisToMillis(obj.opt("fecha_hora_fin"))?.toString()
        val fNubeMillis = parseIsoOrMillisToMillis(obj.opt("fecha_registro_nube"))?.toString()

        return RutaEntity(
            id = obj.optString("id", ""),
            nombre = obj.optString("nombre", ""),
            fecha = fechaMillis,
            agrupacion = obj.optString("agrupacion", ""),
            latitudOrig = obj.optDouble("latitud_orig", 0.0),
            longitudOrig = obj.optDouble("longitud_orig", 0.0),
            telefonoCreador = obj.optString("telefono_creador", ""),
            descripcion = obj.optString("descripcion", ""),
            distanciaGps = obj.optDouble("distancia_gps", 0.0),
            distanciaBeacons = obj.optDouble("distancia_beacons", 0.0),
            fechaHoraInicio = fInicioMillis,
            fechaHoraFin = fFinMillis,
            duracionSegundos = obj.optLong("duracion_segundos", 0L),
            desnivelPositivo = obj.optDouble("desnivel_positivo", 0.0),
            desnivelNegativo = obj.optDouble("desnivel_negativo", 0.0),
            contadorSubidas = obj.optInt("contador_subidas", 0),
            contadorBajadas = obj.optInt("contador_bajadas", 0),
            datosEncriptados = if (obj.has("datos_encriptados") && !obj.isNull("datos_encriptados")) obj.optString("datos_encriptados") else null,
            fechaRegistroNube = fNubeMillis,
            emailCreador = if (obj.has("email_creador") && !obj.isNull("email_creador")) obj.optString("email_creador") else null,
            conectividad = obj.optDouble("conectividad", 0.0),
            codigo = if (obj.has("codigo") && !obj.isNull("codigo")) obj.optString("codigo") else null,
            publico = obj.optBoolean("publico", false),
            fupdate = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L
        )
    }

    private fun InvitacionRutaEntity.toJson(includeId: Boolean = false): JSONObject {
        return JSONObject().apply {
            if (includeId && idInvitacion > 0) put("id_invitacion", idInvitacion)
            put("id_ruta", idRuta)
            put("telefono", telefono)
            formatMillisToIsoTimestamp(fechaHoraSalida)?.let { put("fecha_hora_salida", it) }
            put("punto_reunion", puntoReunion)
            if (!linkGoogleMaps.isNullOrBlank()) put("link_google_maps", linkGoogleMaps) else put("link_google_maps", JSONObject.NULL)
            put("cooperacion_minima", cooperacionMinima)
            formatMillisToIsoTimestamp(fechaLimiteRegistro)?.let { put("fecha_limite_registro", it) } ?: put("fecha_limite_registro", JSONObject.NULL)
            put("nivel", nivel)
            put("instrucciones", instrucciones)
            if (latitud != null) put("latitud", latitud) else put("latitud", JSONObject.NULL)
            if (longitud != null) put("longitud", longitud) else put("longitud", JSONObject.NULL)
            put("nombre_agrupacion", nombreAgrupacion)
            put("costo", costo)
            if (!comentario.isNullOrBlank()) put("comentario", comentario) else put("comentario", JSONObject.NULL)
            if (!desgloseCostos.isNullOrBlank()) put("desglose_costos", desgloseCostos) else put("desglose_costos", JSONObject.NULL)
            val effectiveFupdate = if (fupdate > 0) fupdate else System.currentTimeMillis()
            formatMillisToIsoTimestamp(effectiveFupdate)?.let { put("fupdate", it) }
        }
    }

    private fun jsonToInvitacionEntity(obj: JSONObject): InvitacionRutaEntity {
        val fSalidaMillis = parseIsoOrMillisToMillis(obj.opt("fecha_hora_salida"))?.toString() ?: ""
        val fLimiteMillis = parseIsoOrMillisToMillis(obj.opt("fecha_limite_registro"))?.toString()
        val fCreacionMillis = parseIsoOrMillisToMillis(obj.opt("fecha_creacion"))?.toString() ?: ""

        return InvitacionRutaEntity(
            idInvitacion = obj.optInt("id_invitacion", 0),
            idRuta = obj.optString("id_ruta", ""),
            telefono = obj.optString("telefono", ""),
            fechaHoraSalida = fSalidaMillis,
            puntoReunion = obj.optString("punto_reunion", ""),
            linkGoogleMaps = if (obj.has("link_google_maps") && !obj.isNull("link_google_maps")) obj.optString("link_google_maps") else null,
            cooperacionMinima = obj.optDouble("cooperacion_minima", 0.0),
            fechaLimiteRegistro = fLimiteMillis,
            fechaCreacion = fCreacionMillis,
            nivel = obj.optString("nivel", ""),
            instrucciones = obj.optString("instrucciones", ""),
            latitud = if (obj.has("latitud") && !obj.isNull("latitud")) obj.optDouble("latitud") else null,
            longitud = if (obj.has("longitud") && !obj.isNull("longitud")) obj.optDouble("longitud") else null,
            nombreAgrupacion = obj.optString("nombre_agrupacion", ""),
            costo = obj.optDouble("costo", 0.0),
            comentario = if (obj.has("comentario") && !obj.isNull("comentario")) obj.optString("comentario") else null,
            desgloseCostos = if (obj.has("desglose_costos") && !obj.isNull("desglose_costos")) obj.optString("desglose_costos") else null,
            fupdate = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L
        )
    }

    private fun ParticipanteInvitacionEntity.toJson(): JSONObject {
        return JSONObject().apply {
            put("id_invitacion", idInvitacion)
            put("email_senderista", emailSenderista.trim().lowercase())
            put("telefono_senderista", telefonoSenderista)
            put("cooperacion", cooperacion)
            formatMillisToIsoTimestamp(fechaCooperacion)?.let { put("fecha_cooperacion", it) } ?: put("fecha_cooperacion", JSONObject.NULL)
            formatMillisToIsoTimestamp(fechaComprobante)?.let { put("fecha_subida_comprobante", it) } ?: put("fecha_subida_comprobante", JSONObject.NULL)
            if (comprobantePago != null) {
                put("comprobante_pago", java.util.Base64.getEncoder().encodeToString(comprobantePago))
            } else {
                put("comprobante_pago", JSONObject.NULL)
            }
            val effectiveFupdate = if (fupdate > 0) fupdate else System.currentTimeMillis()
            formatMillisToIsoTimestamp(effectiveFupdate)?.let { put("fupdate", it) }
        }
    }

        private fun EventoEntity.toJson(includeId: Boolean = false): JSONObject {
        return JSONObject().apply {
            if (includeId && idInvitacion > 0) put("id_invitacion", idInvitacion)
            put("id_ruta", idRuta)
            put("telefono", telefono)
            formatMillisToIsoTimestamp(fechaHoraSalida)?.let { put("fecha_hora_salida", it) }
            put("punto_reunion", puntoReunion)
            if (!linkGoogleMaps.isNullOrBlank()) put("link_google_maps", linkGoogleMaps) else put("link_google_maps", JSONObject.NULL)
            put("cooperacion_minima", cooperacionMinima)
            formatMillisToIsoTimestamp(fechaLimiteRegistro)?.let { put("fecha_limite_registro", it) } ?: put("fecha_limite_registro", JSONObject.NULL)
            put("nivel", nivel)
            put("instrucciones", instrucciones)
            if (latitud != null) put("latitud", latitud) else put("latitud", JSONObject.NULL)
            if (longitud != null) put("longitud", longitud) else put("longitud", JSONObject.NULL)
            put("nombre_agrupacion", nombreAgrupacion)
            put("costo", costo)
            if (!comentario.isNullOrBlank()) put("comentario", comentario) else put("comentario", JSONObject.NULL)
            if (!desgloseCostos.isNullOrBlank()) put("desglose_costos", desgloseCostos) else put("desglose_costos", JSONObject.NULL)
            put("tipo_ruta", tipoRuta)
            val effectiveFupdate = if (fupdate > 0) fupdate else System.currentTimeMillis()
            put("fupdate", effectiveFupdate)
        }
    }

    private fun jsonToEventoEntity(obj: JSONObject): EventoEntity {
        val fSalidaMillis = parseIsoOrMillisToMillis(obj.opt("fecha_hora_salida"))?.toString() ?: ""
        val fLimiteMillis = parseIsoOrMillisToMillis(obj.opt("fecha_limite_registro"))?.toString()
        val fCreacionMillis = parseIsoOrMillisToMillis(obj.opt("fecha_creacion"))?.toString() ?: ""

        return EventoEntity(
            idInvitacion = obj.optInt("id_invitacion", 0),
            idRuta = obj.optString("id_ruta", ""),
            telefono = obj.optString("telefono", ""),
            fechaHoraSalida = fSalidaMillis,
            puntoReunion = obj.optString("punto_reunion", ""),
            linkGoogleMaps = if (obj.has("link_google_maps") && !obj.isNull("link_google_maps")) obj.optString("link_google_maps") else null,
            cooperacionMinima = obj.optDouble("cooperacion_minima", 0.0),
            fechaLimiteRegistro = fLimiteMillis,
            fechaCreacion = fCreacionMillis,
            nivel = obj.optString("nivel", ""),
            instrucciones = obj.optString("instrucciones", ""),
            latitud = if (obj.has("latitud") && !obj.isNull("latitud")) obj.optDouble("latitud") else null,
            longitud = if (obj.has("longitud") && !obj.isNull("longitud")) obj.optDouble("longitud") else null,
            nombreAgrupacion = obj.optString("nombre_agrupacion", ""),
            costo = obj.optDouble("costo", 0.0),
            comentario = if (obj.has("comentario") && !obj.isNull("comentario")) obj.optString("comentario") else null,
            desgloseCostos = if (obj.has("desglose_costos") && !obj.isNull("desglose_costos")) obj.optString("desglose_costos") else null,
            tipoRuta = obj.optString("tipo_ruta", "E"),
            fupdate = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L
        )
    }

    private fun jsonToParticipanteEntity(obj: JSONObject): ParticipanteInvitacionEntity {
        val fCoopMillis = parseIsoOrMillisToMillis(obj.opt("fecha_cooperacion"))?.toString()
        val fComprobanteMillis = parseIsoOrMillisToMillis(obj.opt("fecha_subida_comprobante"))?.toString()
        val fRegMillis = parseIsoOrMillisToMillis(obj.opt("fecha_registro"))?.toString() ?: ""

        val comprobanteBase64 = obj.optString("comprobante_pago", "")
        val comprobanteBytes = if (comprobanteBase64.isNotEmpty() && comprobanteBase64 != "null") {
            try {
                if (comprobanteBase64.startsWith("\\x")) {
                    val hex = comprobanteBase64.substring(2)
                    ByteArray(hex.length / 2) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
                } else {
                    java.util.Base64.getDecoder().decode(comprobanteBase64)
                }
            } catch (e: Exception) {
                null
            }
        } else null

        val fupdateMillis = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L

        return ParticipanteInvitacionEntity(
            idInvitacion = obj.optInt("id_invitacion", 0),
            emailSenderista = obj.optString("email_senderista", "").trim(),
            telefonoSenderista = obj.optString("telefono_senderista", ""),
            cooperacion = obj.optDouble("cooperacion", 0.0),
            fechaCooperacion = fCoopMillis,
            fechaRegistro = fRegMillis,
            comprobantePago = comprobanteBytes,
            fechaComprobante = fComprobanteMillis,
            fupdate = fupdateMillis
        )
    }

    // --- Sincronización Completa ---

    actual suspend fun syncAll(db: RutasAdmonDatabase, onProgress: (String) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val loggedInGroupId = SessionManager.getLoggedInGroupId()
                ?: return@withContext Result.failure(Exception("No hay sesión de agrupación activa."))

            onProgress("Conectando con API REST PostgREST...")
            val pingStr = executeGet("agrupaciones?limit=1")
            if (pingStr.isEmpty()) {
                throw Exception("No se recibió respuesta válida del API REST.")
            }

            val localMax = db.rutasAdmonDao().getMaxFupdate() ?: 0L

            onProgress("Sincronizando Agrupación ($loggedInGroupId)...")
            syncAgrupaciones(db, loggedInGroupId, localMax)

            onProgress("Sincronizando Senderistas...")
            syncSenderistas(db, localMax)

            onProgress("Sincronizando Catálogo de Rutas...")
            syncRutas(db, localMax)

            onProgress("Sincronizando Invitaciones a Rutas...")
            syncInvitaciones(db, localMax)

            onProgress("Sincronizando Eventos...")
            syncEventos(db, localMax)

            onProgress("Sincronizando Asistencia de Participantes...")
            syncParticipantes(db, localMax)

            onProgress("Sincronización completada con éxito.")
            Result.success(Unit)
        } catch (e: Exception) {
            onProgress("Error en sincronización: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun syncAgrupaciones(db: RutasAdmonDatabase, groupId: String, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val isOrganizador = SessionManager.getAdminRole() == "O" || groupId == "ORGANIZADOR"
        val response = if (isOrganizador) {
            executeGet("agrupaciones?fupdate=gt.$localMaxStr")
        } else {
            executeGet("agrupaciones?id_agrupacion=eq.${encode(groupId)}&fupdate=gt.$localMaxStr")
        }
        val array = JSONArray(response)
        for (i in 0 until array.length()) {
            val entity = jsonToAgrupacionEntity(array.getJSONObject(i))
            val local = dao.getAgrupacionById(entity.idAgrupacion)
            if (local == null || entity.fupdate >= local.fupdate) {
                dao.insertAgrupacion(entity)
            }
        }
    }

    private suspend fun syncSenderistas(db: RutasAdmonDatabase, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val isOrganizador = SessionManager.getAdminRole() == "O"
        if (isOrganizador) {
            val response = executeGet("senderistas?fupdate=gt.$localMaxStr&limit=10000")
            val array = JSONArray(response)
            for (i in 0 until array.length()) {
                val remote = jsonToSenderistaEntity(array.getJSONObject(i))
                val local = dao.getSenderistaByEmail(remote.email)
                if (local == null || remote.fupdate >= local.fupdate || local.rol != remote.rol || local.nivelSenderista != remote.nivelSenderista) {
                    val grpId = remote.idAgrupacion?.trim()?.ifBlank { null }
                    if (grpId != null && dao.getAgrupacionById(grpId) == null) {
                        dao.insertAgrupacion(
                            AgrupacionEntity(
                                idAgrupacion = grpId,
                                nombre = grpId,
                                responsable = "",
                                telefono = "",
                                email = ""
                            )
                        )
                    }
                    dao.insertSenderista(remote)
                    syncRoutesForHikerInternal(db, remote.email)
                }
            }
            return
        }

        val localGroups = dao.getAllAgrupaciones()
        for (group in localGroups) {
            val groupId = group.idAgrupacion
            val remoteEmails = mutableSetOf<String>()
            val response = executeGet("senderistas?id_agrupacion=eq.${encode(groupId)}&fupdate=gt.$localMaxStr&limit=10000")
            val array = JSONArray(response)

            for (i in 0 until array.length()) {
                val remote = jsonToSenderistaEntity(array.getJSONObject(i))
                remoteEmails.add(remote.email)

                val local = dao.getSenderistaByEmail(remote.email)
                if (local == null || remote.fupdate >= local.fupdate || local.rol != remote.rol || local.nivelSenderista != remote.nivelSenderista) {
                    val grpId = remote.idAgrupacion?.trim()?.ifBlank { null }
                    if (grpId != null && dao.getAgrupacionById(grpId) == null) {
                        dao.insertAgrupacion(
                            AgrupacionEntity(
                                idAgrupacion = grpId,
                                nombre = grpId,
                                responsable = "",
                                telefono = "",
                                email = ""
                            )
                        )
                    }
                    dao.insertSenderista(remote)
                    syncRoutesForHikerInternal(db, remote.email)
                }
            }

            // Limpiar senderistas locales que ya no pertenezcan al grupo en la nube
            // Desactivado para sincronización delta (Opción B)
            /*
            val localHikers = dao.getSenderistasByAgrupacion(groupId)
            for (localHiker in localHikers) {
                if (localHiker.email !in remoteEmails) {
                    dao.deleteSenderista(localHiker)
                }
            }
            */
        }
    }

    private suspend fun syncRutas(db: RutasAdmonDatabase, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val remoteIds = mutableSetOf<String>()
        val response = executeGet("rutas?fupdate=gt.$localMaxStr&order=fecha.desc&limit=10000")
        val array = JSONArray(response)

        for (i in 0 until array.length()) {
            val remote = jsonToRutaEntity(array.getJSONObject(i))
            remoteIds.add(remote.id)
            val local = dao.getRutaById(remote.id)
            if (local == null || remote.fupdate >= local.fupdate) {
                dao.insertRuta(remote)
            }
        }

        // Eliminar rutas locales que ya no existan remotamente
        // Desactivado para sincronización delta (Opción B)
        /*
        val localRutas = dao.getAllRutas()
        for (localRuta in localRutas) {
            if (localRuta.id !in remoteIds) {
                dao.deleteRuta(localRuta)
            }
        }
        */
    }

        private suspend fun syncEventos(db: RutasAdmonDatabase, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val locals = dao.getAllEventos()

        // 1. Subir/actualizar eventos locales a la nube
        for (local in locals) {
            if (local.fupdate > 0L) continue
            
            var remoteId: Int? = null

            if (local.idInvitacion > 0) {
                try {
                    val resp = executeGet("eventos?id_invitacion=eq.${local.idInvitacion}")
                    val arr = JSONArray(resp)
                    if (arr.length() > 0) {
                        remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    }
                } catch (e: Exception) {}
            }

            if (remoteId == null) {
                val isoSalida = formatMillisToIsoTimestamp(local.fechaHoraSalida)
                if (!isoSalida.isNullOrBlank()) {
                    try {
                        val resp = executeGet("eventos?id_ruta=eq.${encode(local.idRuta)}&fecha_hora_salida=eq.${encode(isoSalida)}")
                        val arr = JSONArray(resp)
                        if (arr.length() > 0) {
                            remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                        }
                    } catch (e: Exception) {}
                }
            }

            if (remoteId != null) {
                val updatePayload = local.toJson(includeId = false).toString()
                executePatch("eventos?id_invitacion=eq.$remoteId", updatePayload)

                if (local.idInvitacion != remoteId || local.fupdate == 0L) {
                    dao.deleteEvento(local)
                    dao.insertEvento(local.copy(idInvitacion = remoteId, fupdate = System.currentTimeMillis()))
                }
            } else {
                val insertPayload = local.toJson(includeId = false).toString()
                val insertResp = executePost("eventos", insertPayload, prefer = "return=representation")
                val arr = JSONArray(insertResp)
                if (arr.length() > 0) {
                    val newRemoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    dao.deleteEvento(local)
                    dao.insertEvento(local.copy(idInvitacion = newRemoteId, fupdate = System.currentTimeMillis()))
                }
            }
        }

        // 2. Descargar actualizaciones remotas
        val getResp = executeGet("eventos?fupdate=gt.$localMaxStr&limit=10000")
        val remoteArr = JSONArray(getResp)
        for (i in 0 until remoteArr.length()) {
            val remote = jsonToEventoEntity(remoteArr.getJSONObject(i))
            val local = dao.getEventoById(remote.idInvitacion)
            if (local == null || remote.fupdate >= local.fupdate) {
                dao.insertEvento(remote)
            }
        }
    }

    private suspend fun syncInvitaciones(db: RutasAdmonDatabase, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val locals = dao.getAllInvitaciones()

        // 1. Subir/actualizar invitaciones locales a la nube
        for (local in locals) {
            // Solo subir si fupdate es 0 (nuevo o editado localmente)
            if (local.fupdate > 0L) continue
            
            var remoteId: Int? = null

            // A. Verificar si existe remotamente por ID de invitación
            if (local.idInvitacion > 0) {
                try {
                    val resp = executeGet("invitaciones_ruta?id_invitacion=eq.${local.idInvitacion}&id_ruta=eq.${encode(local.idRuta)}")
                    val arr = JSONArray(resp)
                    if (arr.length() > 0) {
                        remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    }
                } catch (e: Exception) {
                    // continuar
                }
            }

            // B. Si no existe por ID, verificar por la clave lógica (id_ruta y fecha_hora_salida)
            if (remoteId == null) {
                val isoSalida = formatMillisToIsoTimestamp(local.fechaHoraSalida)
                if (!isoSalida.isNullOrBlank()) {
                    try {
                        val resp = executeGet("invitaciones_ruta?id_ruta=eq.${encode(local.idRuta)}&fecha_hora_salida=eq.${encode(isoSalida)}")
                        val arr = JSONArray(resp)
                        if (arr.length() > 0) {
                            remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                        }
                    } catch (e: Exception) {
                        // continuar
                    }
                }
            }

            if (remoteId != null) {
                // Existe remotamente: actualizar
                val updatePayload = local.toJson(includeId = false).toString()
                executePatch("invitaciones_ruta?id_invitacion=eq.$remoteId", updatePayload)

                if (local.idInvitacion != remoteId || local.fupdate == 0L) {
                    // Remapear ID local con el ID de la nube y marcar como actualizado
                    val participants = dao.getParticipantesForInvitacion(local.idInvitacion)
                    dao.deleteInvitacion(local)
                    dao.insertInvitacion(local.copy(idInvitacion = remoteId, fupdate = System.currentTimeMillis()))
                    for (part in participants) {
                        dao.insertParticipante(part.copy(idInvitacion = remoteId))
                    }
                }
            } else {
                // No existe remotamente: insertar nueva y recuperar ID autogenerado
                val insertPayload = local.toJson(includeId = false).toString()
                val insertResp = executePost("invitaciones_ruta", insertPayload, prefer = "return=representation")
                val arr = JSONArray(insertResp)
                if (arr.length() > 0) {
                    val newRemoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    val participants = dao.getParticipantesForInvitacion(local.idInvitacion)
                    dao.deleteInvitacion(local)
                    dao.insertInvitacion(local.copy(idInvitacion = newRemoteId, fupdate = System.currentTimeMillis()))
                    for (part in participants) {
                        dao.insertParticipante(part.copy(idInvitacion = newRemoteId))
                    }
                }
            }
        }

        // 2. Descargar actualizaciones remotas
        val getResp = executeGet("invitaciones_ruta?fupdate=gt.$localMaxStr&order=fecha_hora_salida.asc&limit=10000")
        val remoteArr = JSONArray(getResp)
        for (i in 0 until remoteArr.length()) {
            val remote = jsonToInvitacionEntity(remoteArr.getJSONObject(i))
            if (dao.getRutaById(remote.idRuta) != null) {
                val local = dao.getInvitacionById(remote.idInvitacion)
                if (local == null || remote.fupdate >= local.fupdate) {
                    dao.insertInvitacion(remote)
                }
            }
        }
    }

    private suspend fun syncParticipantes(db: RutasAdmonDatabase, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val invitaciones = dao.getAllInvitaciones()

        // 1. Obtener los emails válidos en la nube para no violar la Foreign Key
        val validRemoteEmails = try {
            val resp = executeGet("senderistas?select=email")
            val arr = JSONArray(resp)
            val set = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val email = arr.getJSONObject(i).optString("email")?.trim()?.lowercase()
                if (!email.isNullOrBlank()) {
                    set.add(email)
                }
            }
            set
        } catch (e: Exception) {
            emptySet<String>()
        }

        // Obtener los IDs de invitaciones existentes en la nube
        val validRemoteInvIds = try {
            val resp = executeGet("invitaciones_ruta?select=id_invitacion&limit=10000")
            val arr = JSONArray(resp)
            val set = mutableSetOf<Int>()
            for (i in 0 until arr.length()) {
                set.add(arr.getJSONObject(i).getInt("id_invitacion"))
            }
            set
        } catch (e: Exception) {
            emptySet<Int>()
        }

        // 2. Subir participantes locales válidos mediante Upsert
        val uploadArray = JSONArray()
        for (inv in invitaciones) {
            if (validRemoteInvIds.isNotEmpty() && !validRemoteInvIds.contains(inv.idInvitacion)) {
                continue
            }
            val locals = dao.getParticipantesForInvitacion(inv.idInvitacion)
            for (local in locals) {
                val cleanEmail = local.emailSenderista.trim().lowercase()
                val isSimulated = cleanEmail.endsWith("@ejemplo.com") || cleanEmail.endsWith("@example.com")
                val existsInCloud = validRemoteEmails.isEmpty() || validRemoteEmails.contains(cleanEmail)
                // Solo subir si fue creado o modificado localmente (fupdate == 0L)
                if (!isSimulated && existsInCloud && local.fupdate == 0L) {
                    uploadArray.put(local.toJson())
                }
            }
        }
        if (uploadArray.length() > 0) {
            try {
                executePost("participantes_invitacion", uploadArray.toString(), prefer = "resolution=merge-duplicates,return=representation")
            } catch (e: Exception) {
                println("Aviso al subir participantes: ${e.message}")
            }
        }

        // 3. Descargar participantes remotos (excluyendo el blob)
        val remoteKeys = mutableSetOf<Pair<Int, String>>()
        try {
            val getResp = executeGet("participantes_invitacion?fupdate=gt.$localMaxStr&select=id_invitacion,email_senderista,telefono_senderista,cooperacion,fecha_cooperacion,fecha_registro,fecha_subida_comprobante,fupdate&limit=10000")
            val remoteArr = JSONArray(getResp)

            for (i in 0 until remoteArr.length()) {
                var remote = jsonToParticipanteEntity(remoteArr.getJSONObject(i))
                val cleanRemoteEmail = remote.emailSenderista.trim().lowercase()
                remoteKeys.add(Pair(remote.idInvitacion, cleanRemoteEmail))

                val parentInv = dao.getInvitacionById(remote.idInvitacion)
                val parentSenderista = dao.getSenderistaByEmail(remote.emailSenderista)
                if (parentInv != null && parentSenderista != null) {
                    val local = dao.getParticipantesForInvitacion(remote.idInvitacion).find { it.emailSenderista == remote.emailSenderista }
                    if (local == null || remote.fupdate >= local.fupdate) {
                        // Mantener comprobante local si ya existe
                        if (local?.comprobantePago != null) {
                            remote = remote.copy(comprobantePago = local.comprobantePago)
                        }
                        dao.insertParticipante(remote)
                    }
                }
            }
        } catch (e: Exception) {
            println("Aviso al descargar participantes: ${e.message}")
        }

        // 4. Limpiar participantes locales eliminados en la nube (respetando los simulados locales)
        // Desactivado para sincronización delta (Opción B)
        /*
        for (inv in invitaciones) {
            val locals = dao.getParticipantesForInvitacion(inv.idInvitacion)
            for (local in locals) {
                val cleanEmail = local.emailSenderista.trim().lowercase()
                val isSimulated = cleanEmail.endsWith("@ejemplo.com") || cleanEmail.endsWith("@example.com")
                if (!isSimulated && !remoteKeys.contains(Pair(local.idInvitacion, cleanEmail))) {
                    dao.deleteParticipante(local)
                }
            }
        }
        */
    }

    // --- Métodos Públicos Requeridos por el Contrato ---

    actual suspend fun uploadAgrupacion(agrupacion: AgrupacionEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = agrupacion.toJson().toString()
            executePost("agrupaciones", payload, prefer = "resolution=merge-duplicates,return=representation")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun uploadSenderista(senderista: SenderistaEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = senderista.toJson().toString()
            executePost("senderistas", payload, prefer = "resolution=merge-duplicates,return=representation")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun fetchSenderistaFromCloud(email: String): Result<SenderistaEntity?> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim()
            var resp = executeGet("senderistas?email=eq.${encode(cleanEmail.lowercase())}")
            var arr = JSONArray(resp)
            if (arr.length() == 0) {
                resp = executeGet("senderistas?email=ilike.${encode(cleanEmail)}")
                arr = JSONArray(resp)
            }
            if (arr.length() > 0) {
                Result.success(jsonToSenderistaEntity(arr.getJSONObject(0)))
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun syncSenderistasOnly(db: RutasAdmonDatabase): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            syncSenderistas(db)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun removeSenderistaFromGroupOnServer(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim().lowercase()
            val nowIso = formatMillisToIsoTimestamp(System.currentTimeMillis()) ?: ""
            val payload = JSONObject().apply {
                put("id_agrupacion", "L")
                put("fupdate", nowIso)
            }.toString()

            executePatch("senderistas?email=eq.${encode(cleanEmail)}", payload)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun syncRoutesForHikerInternal(db: RutasAdmonDatabase, email: String) {
        val dao = db.rutasAdmonDao()
        val hiker = dao.getSenderistaByEmail(email)
        val telefono = hiker?.telefono ?: ""
        if (telefono.isEmpty()) return

        val resp = executeGet("rutas?telefono_creador=eq.${encode(telefono)}")
        val arr = JSONArray(resp)
        for (i in 0 until arr.length()) {
            val remote = jsonToRutaEntity(arr.getJSONObject(i))
            dao.insertRuta(remote)
        }
    }

    actual suspend fun syncRoutesForHiker(db: RutasAdmonDatabase, email: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            syncRoutesForHikerInternal(db, email)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun getRemoteGroup(groupId: String): Result<AgrupacionEntity?> = withContext(Dispatchers.IO) {
        try {
            val cleanId = groupId.trim()
            var resp = executeGet("agrupaciones?id_agrupacion=eq.${encode(cleanId)}")
            var arr = JSONArray(resp)
            if (arr.length() == 0) {
                // Intento ilike por si hay diferencia de mayúsculas/minúsculas
                resp = executeGet("agrupaciones?id_agrupacion=ilike.${encode(cleanId)}")
                arr = JSONArray(resp)
            }
            if (arr.length() > 0) {
                Result.success(jsonToAgrupacionEntity(arr.getJSONObject(0)))
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun deleteParticipanteOnServer(idInvitacion: Int, emailSenderista: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = emailSenderista.trim().lowercase()
            executeDelete("participantes_invitacion?id_invitacion=eq.$idInvitacion&email_senderista=eq.${encode(cleanEmail)}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun deleteInvitacionOnServer(idInvitacion: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            executeDelete("participantes_invitacion?id_invitacion=eq.$idInvitacion")
            executeDelete("invitaciones_ruta?id_invitacion=eq.$idInvitacion")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

            }.toString()

            val resp = executePatch("rutas?id=eq.${encode(routeId)}", payload, prefer = "return=representation")
            val arr = JSONArray(resp)
            if (arr.length() == 0) {
                return@withContext Result.failure(Exception("No se encontró la ruta con ID $routeId en la nube."))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

                } catch (e: Exception) {}
            }
            if (remoteId != null) {
                val updatePayload = evento.toJson(includeId = false).toString()
                executePatch("eventos?id_invitacion=eq.$remoteId", updatePayload)
            } else {
                val insertPayload = evento.toJson(includeId = false).toString()
                executePost("eventos", insertPayload, prefer = "return=representation")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    }

    private fun EventoEntity.toJson(includeId: Boolean = false): JSONObject {
        return JSONObject().apply {
            if (includeId && idInvitacion > 0) put("id_invitacion", idInvitacion)
            put("id_ruta", idRuta)
            put("telefono", telefono)
            formatMillisToIsoTimestamp(fechaHoraSalida)?.let { put("fecha_hora_salida", it) }
            put("punto_reunion", puntoReunion)
            if (!linkGoogleMaps.isNullOrBlank()) put("link_google_maps", linkGoogleMaps) else put("link_google_maps", JSONObject.NULL)
            put("cooperacion_minima", cooperacionMinima)
            formatMillisToIsoTimestamp(fechaLimiteRegistro)?.let { put("fecha_limite_registro", it) } ?: put("fecha_limite_registro", JSONObject.NULL)
            put("nivel", nivel)
            put("instrucciones", instrucciones)
            if (latitud != null) put("latitud", latitud) else put("latitud", JSONObject.NULL)
            if (longitud != null) put("longitud", longitud) else put("longitud", JSONObject.NULL)
            put("nombre_agrupacion", nombreAgrupacion)
            put("costo", costo)
            if (!comentario.isNullOrBlank()) put("comentario", comentario) else put("comentario", JSONObject.NULL)
            if (!desgloseCostos.isNullOrBlank()) put("desglose_costos", desgloseCostos) else put("desglose_costos", JSONObject.NULL)
            put("tipo_ruta", tipoRuta)
            val effectiveFupdate = if (fupdate > 0) fupdate else System.currentTimeMillis()
            formatMillisToIsoTimestamp(effectiveFupdate)?.let { put("fupdate", it) }
        }
    }

    private fun jsonToEventoEntity(obj: JSONObject): EventoEntity {
        val fSalidaMillis = parseIsoOrMillisToMillis(obj.opt("fecha_hora_salida"))?.toString() ?: ""
        val fLimiteMillis = parseIsoOrMillisToMillis(obj.opt("fecha_limite_registro"))?.toString()
        val fCreacionMillis = parseIsoOrMillisToMillis(obj.opt("fecha_creacion"))?.toString() ?: ""

        return EventoEntity(
            idInvitacion = obj.optInt("id_invitacion", 0),
            idRuta = obj.optString("id_ruta", ""),
            telefono = obj.optString("telefono", ""),
            fechaHoraSalida = fSalidaMillis,
            puntoReunion = obj.optString("punto_reunion", ""),
            linkGoogleMaps = if (obj.has("link_google_maps") && !obj.isNull("link_google_maps")) obj.optString("link_google_maps") else null,
            cooperacionMinima = obj.optDouble("cooperacion_minima", 0.0),
            fechaLimiteRegistro = fLimiteMillis,
            fechaCreacion = fCreacionMillis,
            nivel = obj.optString("nivel", ""),
            instrucciones = obj.optString("instrucciones", ""),
            latitud = if (obj.has("latitud") && !obj.isNull("latitud")) obj.optDouble("latitud") else null,
            longitud = if (obj.has("longitud") && !obj.isNull("longitud")) obj.optDouble("longitud") else null,
            nombreAgrupacion = obj.optString("nombre_agrupacion", ""),
            costo = obj.optDouble("costo", 0.0),
            comentario = if (obj.has("comentario") && !obj.isNull("comentario")) obj.optString("comentario") else null,
            desgloseCostos = if (obj.has("desglose_costos") && !obj.isNull("desglose_costos")) obj.optString("desglose_costos") else null,
            tipoRuta = obj.optString("tipo_ruta", "E"),
            fupdate = parseIsoOrMillisToMillis(obj.opt("fupdate")) ?: 0L
        )
    }

    private suspend fun syncEventos(db: RutasAdmonDatabase, localMax: Long = 0L) {
        val dao = db.rutasAdmonDao()
        val localMaxStr = java.net.URLEncoder.encode(formatMillisToIsoTimestamp(localMax) ?: "1970-01-01T00:00:00Z", "UTF-8")
        val locals = dao.getAllEventos()

        for (local in locals) {
            if (local.fupdate > 0L) continue
            var remoteId: Int? = null
            if (local.idInvitacion > 0) {
                try {
                    val resp = executeGet("eventos?id_invitacion=eq.${local.idInvitacion}")
                    val arr = JSONArray(resp)
                    if (arr.length() > 0) remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                } catch (e: Exception) {}
            }
            if (remoteId == null) {
                val isoSalida = formatMillisToIsoTimestamp(local.fechaHoraSalida)
                if (!isoSalida.isNullOrBlank()) {
                    try {
                        val resp = executeGet("eventos?id_ruta=eq.${encode(local.idRuta)}&fecha_hora_salida=eq.${encode(isoSalida)}")
                        val arr = JSONArray(resp)
                        if (arr.length() > 0) remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    } catch (e: Exception) {}
                }
            }
            if (remoteId != null) {
                val updatePayload = local.toJson(includeId = false).toString()
                executePatch("eventos?id_invitacion=eq.$remoteId", updatePayload)
                if (local.idInvitacion != remoteId || local.fupdate == 0L) {
                    dao.deleteEvento(local)
                    dao.insertEvento(local.copy(idInvitacion = remoteId, fupdate = System.currentTimeMillis()))
                }
            } else {
                val insertPayload = local.toJson(includeId = false).toString()
                val insertResp = executePost("eventos", insertPayload, prefer = "return=representation")
                val arr = JSONArray(insertResp)
                if (arr.length() > 0) {
                    val newRemoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    dao.deleteEvento(local)
                    dao.insertEvento(local.copy(idInvitacion = newRemoteId, fupdate = System.currentTimeMillis()))
                }
            }
        }

        val getResp = executeGet("eventos?fupdate=gt.$localMax&limit=10000")
        val remoteArr = JSONArray(getResp)
        for (i in 0 until remoteArr.length()) {
            val remote = jsonToEventoEntity(remoteArr.getJSONObject(i))
            val local = dao.getEventoById(remote.idInvitacion)
            if (local == null || remote.fupdate >= local.fupdate) {
                dao.insertEvento(remote)
            }
        }
    }

            if (remoteId != null) {
                val updatePayload = evento.toJson(includeId = false).toString()
                executePatch("eventos?id_invitacion=eq.$remoteId", updatePayload)
            } else {
                val insertPayload = evento.toJson(includeId = false).toString()
                executePost("eventos", insertPayload, prefer = "return=representation")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    }

    actual suspend fun verifyAndCleanupRoutes(db: RutasAdmonDatabase): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val dao = db.rutasAdmonDao()
            val localRoutes = dao.getAllRutas()
            if (localRoutes.isEmpty()) return@withContext Result.success(Unit)

            val resp = executeGet("rutas?select=id")
            val arr = JSONArray(resp)
            val remoteIds = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val id = arr.getJSONObject(i).optString("id", "")
                if (id.isNotEmpty()) remoteIds.add(id)
            }

            for (localRoute in localRoutes) {
                if (localRoute.id !in remoteIds) {
                    dao.deleteRuta(localRoute)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun getRemoteMaxFupdate(): Result<Long?> = withContext(Dispatchers.IO) {
        try {
            val resp = executeGet("senderistas?select=fupdate&order=fupdate.desc&limit=1")
            val arr = JSONArray(resp)
            if (arr.length() > 0) {
                val fupdate = parseIsoOrMillisToMillis(arr.getJSONObject(0).opt("fupdate"))
                Result.success(fupdate)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun downloadComprobante(idInvitacion: Int, emailSenderista: String): Result<ByteArray?> = withContext(Dispatchers.IO) {
        try {
            val emailParam = URLEncoder.encode(emailSenderista, "UTF-8")
            val getResp = executeGet("participantes_invitacion?select=comprobante_pago&id_invitacion=eq.$idInvitacion&email_senderista=eq.$emailParam")
            val arr = JSONArray(getResp)
            if (arr.length() > 0) {
                val obj = arr.getJSONObject(0)
                val comprobanteBase64 = obj.optString("comprobante_pago", "")
                if (comprobanteBase64.isNotEmpty() && comprobanteBase64 != "null") {
                    val bytes = if (comprobanteBase64.startsWith("\\x")) {
                        val hex = comprobanteBase64.substring(2)
                        ByteArray(hex.length / 2) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
                    } else {
                        java.util.Base64.getDecoder().decode(comprobanteBase64)
                    }
                    Result.success(bytes)
                } else {
                    Result.success(null)
                }
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    actual suspend fun updateRouteCreator(routeId: String, newTelefono: String, newEmail: String?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("telefono_creador", newTelefono)
                if (newEmail != null) {
                    put("email_creador", newEmail.trim().lowercase())
                } else {
                    put("email_creador", JSONObject.NULL)
                }
            }.toString()

            val resp = executePatch("rutas?id=eq.${encode(routeId)}", payload, prefer = "return=representation")
            val arr = JSONArray(resp)
            if (arr.length() == 0) {
                return@withContext Result.failure(Exception("No se encontro la ruta con ID $routeId en la nube."))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun uploadEvento(evento: EventoEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            var remoteId: Int? = null
            if (evento.idInvitacion > 0) {
                try {
                    val resp = executeGet("eventos?id_invitacion=eq.${evento.idInvitacion}")
                    val arr = JSONArray(resp)
                    if (arr.length() > 0) {
                        remoteId = arr.getJSONObject(0).getInt("id_invitacion")
                    }
                } catch (e: Exception) {}
            }
            if (remoteId != null) {
                val updatePayload = evento.toJson(includeId = false).toString()
                executePatch("eventos?id_invitacion=eq.$remoteId", updatePayload)
            } else {
                val insertPayload = evento.toJson(includeId = false).toString()
                executePost("eventos", insertPayload, prefer = "return=representation")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual suspend fun deleteEventoOnServer(idInvitacion: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            executeDelete("eventos?id_invitacion=eq.$idInvitacion")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
