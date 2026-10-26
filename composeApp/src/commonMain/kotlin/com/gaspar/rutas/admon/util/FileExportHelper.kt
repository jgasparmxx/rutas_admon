package com.gaspar.rutas.admon.util

expect fun exportToCsv(fileName: String, content: String): Boolean
expect fun getCurrentDateTimeString(): String
expect fun getFormattedDateTimeString(): String
expect fun formatTimestampMillis(millisStr: String): String

data class PdfParticipantData(
    val nombre: String,
    val email: String,
    val telefono: String,
    val pago: Double,
    val estado: String
)

data class PdfExportData(
    val agrupacion: String,
    val fechaEmision: String,
    val rutaNombre: String,
    val fechaSalida: String,
    val costo: Double = 0.0,
    val cooperacionMinima: Double = 0.0,
    val participantes: List<PdfParticipantData>
)

expect suspend fun exportFlyerToJpg(
    fileName: String,
    convocatoria: com.gaspar.rutas.admon.data.InvitacionRutaEntity,
    backgroundBytes: ByteArray,
    fullTextMsg: String,
    transparency: Float = 95f,
    groupName: String = ""
): String?

expect fun saveAndOpenDocument(fileName: String, bytes: ByteArray): String?


expect fun exportToPdf(fileName: String, data: PdfExportData): Boolean

