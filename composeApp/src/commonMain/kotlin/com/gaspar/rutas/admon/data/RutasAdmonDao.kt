package com.gaspar.rutas.admon.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RutasAdmonDao {
    // --- AGRUPACIONES ---
    @Query("SELECT * FROM agrupaciones ORDER BY nombre ASC")
    fun getAllAgrupacionesFlow(): Flow<List<AgrupacionEntity>>

    @Query("SELECT * FROM agrupaciones")
    suspend fun getAllAgrupaciones(): List<AgrupacionEntity>

    @Query("SELECT * FROM agrupaciones WHERE id_agrupacion = :id LIMIT 1")
    suspend fun getAgrupacionById(id: String): AgrupacionEntity?

    @Upsert
    suspend fun insertAgrupacion(agrupacion: AgrupacionEntity): Long

    @Delete
    suspend fun deleteAgrupacion(agrupacion: AgrupacionEntity): Int


    // --- SENDERISTAS ---
    @Query("SELECT * FROM senderistas ORDER BY nombre ASC")
    fun getAllSenderistasFlow(): Flow<List<SenderistaEntity>>

    @Query("SELECT * FROM senderistas")
    suspend fun getAllSenderistas(): List<SenderistaEntity>

    @Query("SELECT * FROM senderistas WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getSenderistaByEmail(email: String): SenderistaEntity?

    @Query("SELECT * FROM senderistas WHERE id_agrupacion = :idAgrupacion")
    suspend fun getSenderistasByAgrupacion(idAgrupacion: String): List<SenderistaEntity>

    @Upsert
    suspend fun insertSenderista(senderista: SenderistaEntity): Long

    @Delete
    suspend fun deleteSenderista(senderista: SenderistaEntity): Int

    @Query("SELECT MAX(fupdate) FROM senderistas")
    suspend fun getMaxFupdate(): Long?


    // --- RUTAS ---
    @Query("SELECT * FROM rutas ORDER BY id DESC")
    fun getAllRutasFlow(): Flow<List<RutaEntity>>

    @Query("SELECT * FROM rutas WHERE telefono_creador = :telefono ORDER BY id DESC")
    fun getRutasByCreadorFlow(telefono: String): Flow<List<RutaEntity>>

    @Query("""
        SELECT r.* FROM rutas r
        INNER JOIN invitaciones_ruta ir ON r.id = ir.id_ruta
        INNER JOIN participantes_invitacion pi ON ir.id_invitacion = pi.id_invitacion
        WHERE pi.email_senderista = :email
        ORDER BY r.id DESC
    """)
    fun getRutasAsistidasFlow(email: String): Flow<List<RutaEntity>>

    @Query("SELECT * FROM rutas")
    suspend fun getAllRutas(): List<RutaEntity>

    @Query("SELECT * FROM rutas WHERE id = :id LIMIT 1")
    suspend fun getRutaById(id: String): RutaEntity?

    @Upsert
    suspend fun insertRuta(ruta: RutaEntity): Long

    @Query("UPDATE rutas SET telefono_creador = :telefonoCreador, email_creador = :emailCreador WHERE id = :id")
    suspend fun updateRutaCreador(id: String, telefonoCreador: String, emailCreador: String?): Int

    @Delete
    suspend fun deleteRuta(ruta: RutaEntity): Int


    // --- INVITACIONES ---
    @Query("SELECT * FROM invitaciones_ruta ORDER BY id_invitacion DESC")
    fun getAllInvitacionesFlow(): Flow<List<InvitacionRutaEntity>>

    @Query("SELECT * FROM invitaciones_ruta")
    suspend fun getAllInvitaciones(): List<InvitacionRutaEntity>

    @Query("SELECT * FROM invitaciones_ruta WHERE id_invitacion = :id LIMIT 1")
    suspend fun getInvitacionById(id: Int): InvitacionRutaEntity?

    @Upsert
    suspend fun insertInvitacion(invitacion: InvitacionRutaEntity): Long

    @Delete
    suspend fun deleteInvitacion(invitacion: InvitacionRutaEntity): Int

    @Query("SELECT equipo_requerido FROM requisitos_senderismo WHERE nivel_codigo = :nivelCodigo LIMIT 1")
    suspend fun getEquipoRequeridoPorNivel(nivelCodigo: String): String?

    @Query("SELECT COUNT(*) FROM requisitos_senderismo")
    suspend fun getRequisitosCount(): Int

    @Query("DELETE FROM requisitos_senderismo")
    suspend fun clearRequisitos(): Int

    @Upsert
    suspend fun insertRequisito(requisito: RequisitosSenderismoEntity): Long




    // --- PARTICIPANTES ---
    @Query("SELECT * FROM participantes_invitacion WHERE id_invitacion = :idInvitacion")
    fun getParticipantesForInvitacionFlow(idInvitacion: Int): Flow<List<ParticipanteInvitacionEntity>>

    @Query("SELECT * FROM participantes_invitacion WHERE id_invitacion = :idInvitacion")
    suspend fun getParticipantesForInvitacion(idInvitacion: Int): List<ParticipanteInvitacionEntity>

    @Upsert
    suspend fun insertParticipante(participante: ParticipanteInvitacionEntity): Long

    @Delete
    suspend fun deleteParticipante(participante: ParticipanteInvitacionEntity): Int
    
    @Query("DELETE FROM participantes_invitacion WHERE id_invitacion = :idInvitacion")
    suspend fun deleteParticipantesForInvitacion(idInvitacion: Int): Int

    // --- EVENTOS ESPECIALES ---
    @Query("SELECT * FROM eventos ORDER BY id_invitacion DESC")
    fun getAllEventosFlow(): Flow<List<EventoEntity>>

    @Query("SELECT * FROM eventos")
    suspend fun getAllEventos(): List<EventoEntity>

    @Query("SELECT * FROM eventos WHERE id_invitacion = :id LIMIT 1")
    suspend fun getEventoById(id: Int): EventoEntity?

    @Upsert
    suspend fun insertEvento(evento: EventoEntity): Long

    @Delete
    suspend fun deleteEvento(evento: EventoEntity): Int

    // --- LIMPIEZA DE TABLAS (LOGOUT) ---
    @androidx.room.Transaction
    @Query("SELECT * FROM invitaciones_ruta ORDER BY fecha_hora_salida DESC")
    fun getInvitacionesConRutaFlow(): Flow<List<ConvocatoriaConRuta>>

    @androidx.room.Transaction
    @Query("SELECT * FROM eventos ORDER BY fecha_hora_salida DESC")
    fun getEventosConRutaFlow(): Flow<List<EventoConRuta>>

    @Query("DELETE FROM participantes_invitacion")
    suspend fun clearParticipantes(): Int

    @Query("DELETE FROM invitaciones_ruta")
    suspend fun clearInvitaciones(): Int

    @Query("DELETE FROM rutas")
    suspend fun clearRutas(): Int

    @Query("DELETE FROM senderistas")
    suspend fun clearSenderistas(): Int

    @Query("DELETE FROM agrupaciones")
    suspend fun clearAgrupaciones(): Int

    @Query("DELETE FROM eventos")
    suspend fun clearEventos(): Int

    @Query("""
        SELECT * FROM (
            -- Senderistas que son participantes
            SELECT 
                s.id_agrupacion,
                a.nombre AS agrupacion_nombre,
                s.nombre AS senderista_nombre,
                CAST((strftime('%s', 'now') - (CAST(s.fecha_nacimiento AS REAL) / 1000)) / 31557600 AS INTEGER) AS edad,
                s.sexo,
                s.nivel_senderista,
                s.bloqueado,
                s.fupdate,
                pi.cooperacion AS cooperacion_pagada,
                replace(date(CAST(ir.fecha_hora_salida AS REAL) / 1000, 'unixepoch'), '-', '/') AS fecha_hora_salida,
                r.nombre AS ruta_nombre,
                r.conectividad AS ruta_conectividad_porcentaje,
                r.distancia_gps,
                r.desnivel_positivo
            FROM participantes_invitacion pi
            INNER JOIN senderistas s ON pi.email_senderista = s.email
            LEFT JOIN agrupaciones a ON s.id_agrupacion = a.id_agrupacion
            INNER JOIN invitaciones_ruta ir ON pi.id_invitacion = ir.id_invitacion
            INNER JOIN rutas r ON ir.id_ruta = r.id
            WHERE r.agrupacion = (SELECT nombre FROM agrupaciones WHERE id_agrupacion = :groupId LIMIT 1) OR s.id_agrupacion = :groupId
            
            UNION
            
            -- GuÃ­as (Creadores de la ruta)
            SELECT 
                s.id_agrupacion,
                a.nombre AS agrupacion_nombre,
                s.nombre AS senderista_nombre,
                CAST((strftime('%s', 'now') - (CAST(s.fecha_nacimiento AS REAL) / 1000)) / 31557600 AS INTEGER) AS edad,
                s.sexo,
                s.nivel_senderista,
                s.bloqueado,
                s.fupdate,
                0.0 AS cooperacion_pagada,
                replace(date(CAST(ir.fecha_hora_salida AS REAL) / 1000, 'unixepoch'), '-', '/') AS fecha_hora_salida,
                r.nombre AS ruta_nombre,
                r.conectividad AS ruta_conectividad_porcentaje,
                r.distancia_gps,
                r.desnivel_positivo
            FROM invitaciones_ruta ir
            INNER JOIN rutas r ON ir.id_ruta = r.id
            INNER JOIN senderistas s ON ir.telefono = s.telefono
            LEFT JOIN agrupaciones a ON s.id_agrupacion = a.id_agrupacion
            WHERE r.agrupacion = (SELECT nombre FROM agrupaciones WHERE id_agrupacion = :groupId LIMIT 1) OR s.id_agrupacion = :groupId
        )
        ORDER BY fecha_hora_salida DESC, senderista_nombre ASC
    """)
    fun getCrmDataFlow(groupId: String): Flow<List<CrmItem>>
}
suspend fun RutasAdmonDao.clearAllData() {
    clearParticipantes()
    clearInvitaciones()
    clearEventos()
    clearRutas()
    clearSenderistas()
    clearAgrupaciones()
}


