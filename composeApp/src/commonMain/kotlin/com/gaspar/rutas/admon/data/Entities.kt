package com.gaspar.rutas.admon.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "agrupaciones")
data class AgrupacionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id_agrupacion")
    val idAgrupacion: String,
    
    @ColumnInfo(name = "nombre")
    val nombre: String,
    
    @ColumnInfo(name = "responsable")
    val responsable: String,
    
    @ColumnInfo(name = "telefono")
    val telefono: String,
    
    @ColumnInfo(name = "email")
    val email: String,
    
    @ColumnInfo(name = "fecha_creacion")
    val fechaCreacion: String = "",
    
    @ColumnInfo(name = "clave")
    val clave: String? = null,
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L
)

@Entity(
    tableName = "senderistas",
    foreignKeys = [
        ForeignKey(
            entity = AgrupacionEntity::class,
            parentColumns = ["id_agrupacion"],
            childColumns = ["id_agrupacion"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        androidx.room.Index(value = ["id_agrupacion"])
    ]
)
data class SenderistaEntity(
    @PrimaryKey
    @ColumnInfo(name = "email")
    val email: String,
    
    @ColumnInfo(name = "rol")
    val rol: String = "S",
    
    @ColumnInfo(name = "telefono")
    val telefono: String,
    
    @ColumnInfo(name = "nombre")
    val nombre: String,
    
    @ColumnInfo(name = "sexo")
    val sexo: String = "M", // 'M' o 'F'
    
    @ColumnInfo(name = "id_agrupacion")
    val idAgrupacion: String? = null,
    
    @ColumnInfo(name = "fecha_nacimiento")
    val fechaNacimiento: String = "", // dd/MM/yyyy
    
    @ColumnInfo(name = "a_quienes_avisar")
    val aQuienesAvisar: String = "",
    
    @ColumnInfo(name = "a_quien_avisar_telefono1")
    val aQuienAvisarTelefono1: String = "",
    
    @ColumnInfo(name = "a_quien_avisar_telefono2")
    val aQuienAvisarTelefono2: String? = null,
    
    @ColumnInfo(name = "tiene_enfermedad_cronica")
    val tieneEnfermedadCronica: String = "N", // 'S' o 'N'
    
    @ColumnInfo(name = "enfermedad_cronica1")
    val enfermedadCronica1: String? = null,
    
    @ColumnInfo(name = "enfermedad_cronica2")
    val enfermedadCronica2: String? = null,
    
    @ColumnInfo(name = "tiene_auto")
    val tieneAuto: String? = "N",
    
    @ColumnInfo(name = "direccion")
    val direccion: String? = null,
    
    @ColumnInfo(name = "lleva_mascota")
    val llevaMascota: String? = "N",
    
    @ColumnInfo(name = "alergias")
    val alergias: String? = null,
    
    @ColumnInfo(name = "tipo_sangre")
    val tipoSangre: String = "O+",
    
    @ColumnInfo(name = "seguro_medico")
    val seguroMedico: String? = null,
    
    @ColumnInfo(name = "nivel_senderista")
    val nivelSenderista: String = "principiante",
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L,
    
    @ColumnInfo(name = "id_beacon")
    val idBeacon: String? = null,
    
    @ColumnInfo(name = "minimo_longitud")
    val minimoLongitud: Double? = null,
    
    @ColumnInfo(name = "bloqueado")
    val bloqueado: Boolean = false,
    
    @ColumnInfo(name = "consentimiento_terminos")
    val consentimientoTerminos: Boolean = false,
    
    @ColumnInfo(name = "consentimiento_ficha_medica")
    val consentimientoFichaMedica: Boolean = false,
    
    @ColumnInfo(name = "consentimiento_gps_multimedia")
    val consentimientoGpsMultimedia: Boolean = false,
    
    @ColumnInfo(name = "timestamp_consentimiento_utc")
    val timestampConsentimientoUtc: Long? = null
)

@Entity(tableName = "rutas")
data class RutaEntity(
    @PrimaryKey
    val id: String, // 5-character ID
    
    val nombre: String,
    val fecha: String,
    val agrupacion: String,
    
    @ColumnInfo(name = "latitud_orig")
    val latitudOrig: Double,
    
    @ColumnInfo(name = "longitud_orig")
    val longitudOrig: Double,
    
    @ColumnInfo(name = "telefono_creador")
    val telefonoCreador: String,
    
    val descripcion: String,
    
    @ColumnInfo(name = "distancia_gps")
    val distanciaGps: Double = 0.0,
    
    @ColumnInfo(name = "distancia_beacons")
    val distanciaBeacons: Double = 0.0,
    
    @ColumnInfo(name = "fecha_hora_inicio")
    val fechaHoraInicio: String? = null,
    
    @ColumnInfo(name = "fecha_hora_fin")
    val fechaHoraFin: String? = null,
    
    @ColumnInfo(name = "duracion_segundos")
    val duracionSegundos: Long = 0L,
    
    @ColumnInfo(name = "desnivel_positivo")
    val desnivelPositivo: Double = 0.0,
    
    @ColumnInfo(name = "desnivel_negativo")
    val desnivelNegativo: Double = 0.0,
    
    @ColumnInfo(name = "contador_subidas")
    val contadorSubidas: Int = 0,
    
    @ColumnInfo(name = "contador_bajadas")
    val contadorBajadas: Int = 0,
    
    @ColumnInfo(name = "datos_encriptados")
    val datosEncriptados: String? = null,
    
    @ColumnInfo(name = "fecha_registro_nube")
    val fechaRegistroNube: String? = null,
    
    @ColumnInfo(name = "email_creador")
    val emailCreador: String? = null,

    @ColumnInfo(name = "conectividad")
    val conectividad: Double = 0.0,
    
    @ColumnInfo(name = "codigo")
    val codigo: String? = null,
    
    @ColumnInfo(name = "publico")
    val publico: Boolean = false,
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L
)

@Entity(
    tableName = "invitaciones_ruta",
    foreignKeys = [
        ForeignKey(
            entity = RutaEntity::class,
            parentColumns = ["id"],
            childColumns = ["id_ruta"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        androidx.room.Index(value = ["id_ruta"])
    ]
)
data class InvitacionRutaEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id_invitacion")
    val idInvitacion: Int = 0,
    
    @ColumnInfo(name = "id_ruta")
    val idRuta: String,
    
    val telefono: String,
    
    @ColumnInfo(name = "fecha_hora_salida")
    val fechaHoraSalida: String,
    
    @ColumnInfo(name = "punto_reunion")
    val puntoReunion: String,
    
    @ColumnInfo(name = "link_google_maps")
    val linkGoogleMaps: String? = null,
    
    @ColumnInfo(name = "cooperacion_minima")
    val cooperacionMinima: Double = 0.0,
    
    @ColumnInfo(name = "fecha_limite_registro")
    val fechaLimiteRegistro: String? = null,
    
    @ColumnInfo(name = "fecha_creacion")
    val fechaCreacion: String = "",
    
    val nivel: String = "",
    val instrucciones: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    
    @ColumnInfo(name = "nombre_agrupacion")
    val nombreAgrupacion: String = "",
    
    @ColumnInfo(name = "costo")
    val costo: Double = 0.0,
    
    @ColumnInfo(name = "comentario")
    val comentario: String? = null,
    
    @ColumnInfo(name = "desglose_costos")
    val desgloseCostos: String? = null,
    
    @ColumnInfo(name = "tipo_ruta")
    val tipoRuta: String = "S",
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L,

    @ColumnInfo(name = "es_publico", defaultValue = "1")
    val esPublico: Boolean = true
)

@Entity(tableName = "requisitos_senderismo")
data class RequisitosSenderismoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    @ColumnInfo(name = "nivel_codigo")
    val nivelCodigo: String,
    
    @ColumnInfo(name = "nivel_nombre")
    val nivelNombre: String,
    
    @ColumnInfo(name = "descripcion_terreno")
    val descripcionTerreno: String,
    
    @ColumnInfo(name = "equipo_requerido")
    val equipoRequerido: String,
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L
)

@Entity(
    tableName = "participantes_invitacion",
    primaryKeys = ["id_invitacion", "email_senderista", "tipo_ruta"],
    foreignKeys = [
        ForeignKey(
            entity = SenderistaEntity::class,
            parentColumns = ["email"],
            childColumns = ["email_senderista"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        androidx.room.Index(value = ["id_invitacion", "tipo_ruta"]),
        androidx.room.Index(value = ["email_senderista"])
    ]
)
data class ParticipanteInvitacionEntity(
    @ColumnInfo(name = "id_invitacion")
    val idInvitacion: Int,
    
    @ColumnInfo(name = "email_senderista")
    val emailSenderista: String,
    
    @ColumnInfo(name = "tipo_ruta")
    val tipoRuta: String = "S",
    
    @ColumnInfo(name = "telefono_senderista")
    val telefonoSenderista: String,
    
    val cooperacion: Double = 0.0,
    
    @ColumnInfo(name = "fecha_cooperacion")
    val fechaCooperacion: String? = null,
    
    @ColumnInfo(name = "fecha_registro")
    val fechaRegistro: String = "",
    
    @ColumnInfo(name = "comprobante_pago", typeAffinity = ColumnInfo.BLOB)
    val comprobantePago: ByteArray? = null,
    
    @ColumnInfo(name = "fecha_comprobante")
    val fechaComprobante: String? = null,
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L
)

data class CrmItem(
    // AgrupaciÃ³n
    @ColumnInfo(name = "id_agrupacion") val idAgrupacion: String?,
    @ColumnInfo(name = "agrupacion_nombre") val agrupacionNombre: String?,

    // Senderista
    @ColumnInfo(name = "senderista_nombre") val senderistaNombre: String,
    @ColumnInfo(name = "edad") val edad: Int,
    @ColumnInfo(name = "sexo") val sexo: String,
    @ColumnInfo(name = "nivel_senderista") val nivelSenderista: String,
    @ColumnInfo(name = "bloqueado") val bloqueado: Boolean,
    @ColumnInfo(name = "fupdate") val fupdate: Long,

    // ParticipaciÃ³n
    @ColumnInfo(name = "cooperacion_pagada") val cooperacionPagada: Double,

    // InvitaciÃ³n
    @ColumnInfo(name = "fecha_hora_salida") val fechaHoraSalida: String,

    // Ruta
    @ColumnInfo(name = "ruta_nombre") val rutaNombre: String,
    @ColumnInfo(name = "ruta_conectividad_porcentaje") val rutaConectividadPorcentaje: Double,
    @ColumnInfo(name = "distancia_gps") val distanciaGps: Double,
    @ColumnInfo(name = "desnivel_positivo") val desnivelPositivo: Double
) {
    val dificultad: String
        get() {
            return if (distanciaGps >= 15.0 || desnivelPositivo >= 800.0) "DifÃ­cil"
            else if (distanciaGps < 8.0 && desnivelPositivo < 300.0) "FÃ¡cil"
            else "Moderada"
        }
}

@Entity(tableName = "eventos")
data class EventoEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id_invitacion")
    val idInvitacion: Int = 0,
    
    @ColumnInfo(name = "id_ruta")
    val idRuta: String,
    
    val telefono: String,
    
    @ColumnInfo(name = "fecha_hora_salida")
    val fechaHoraSalida: String,
    
    @ColumnInfo(name = "punto_reunion")
    val puntoReunion: String,
    
    @ColumnInfo(name = "link_google_maps")
    val linkGoogleMaps: String? = null,
    
    @ColumnInfo(name = "cooperacion_minima")
    val cooperacionMinima: Double = 0.0,
    
    @ColumnInfo(name = "fecha_limite_registro")
    val fechaLimiteRegistro: String? = null,
    
    @ColumnInfo(name = "fecha_creacion")
    val fechaCreacion: String = "",
    
    val nivel: String = "",
    val instrucciones: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    
    @ColumnInfo(name = "nombre_agrupacion")
    val nombreAgrupacion: String = "",
    
    @ColumnInfo(name = "costo")
    val costo: Double = 0.0,
    
    @ColumnInfo(name = "comentario")
    val comentario: String? = null,
    
    @ColumnInfo(name = "desglose_costos")
    val desgloseCostos: String? = null,
    
    @ColumnInfo(name = "tipo_ruta")
    val tipoRuta: String = "E",
    
    @ColumnInfo(name = "fupdate")
    val fupdate: Long = 0L,

    @ColumnInfo(name = "es_publico", defaultValue = "1")
    val esPublico: Boolean = true
)

data class ConvocatoriaConRuta(
    @androidx.room.Embedded
    val invitacion: InvitacionRutaEntity,
    
    @androidx.room.Relation(
        parentColumn = "id_ruta",
        entityColumn = "id"
    )
    val ruta: RutaEntity?
)

data class EventoConRuta(
    @androidx.room.Embedded
    val evento: EventoEntity,
    
    @androidx.room.Relation(
        parentColumn = "id_ruta",
        entityColumn = "id"
    )
    val ruta: RutaEntity?
)

fun EventoEntity.toInvitacionRutaEntity(): InvitacionRutaEntity {
    return InvitacionRutaEntity(
        idInvitacion = this.idInvitacion,
        idRuta = this.idRuta,
        telefono = this.telefono,
        fechaHoraSalida = this.fechaHoraSalida,
        puntoReunion = this.puntoReunion,
        linkGoogleMaps = this.linkGoogleMaps,
        cooperacionMinima = this.cooperacionMinima,
        fechaLimiteRegistro = this.fechaLimiteRegistro,
        fechaCreacion = this.fechaCreacion,
        nivel = this.nivel,
        instrucciones = this.instrucciones,
        latitud = this.latitud,
        longitud = this.longitud,
        nombreAgrupacion = this.nombreAgrupacion,
        costo = this.costo,
        comentario = this.comentario,
        desgloseCostos = this.desgloseCostos,
        tipoRuta = this.tipoRuta,
        fupdate = this.fupdate,
        esPublico = this.esPublico
    )
}

fun EventoConRuta.toConvocatoriaConRuta(): ConvocatoriaConRuta {
    return ConvocatoriaConRuta(
        invitacion = this.evento.toInvitacionRutaEntity(),
        ruta = this.ruta
    )
}
