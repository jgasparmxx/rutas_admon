package com.gaspar.rutas.admon.sync

import com.gaspar.rutas.admon.data.AgrupacionEntity
import com.gaspar.rutas.admon.data.SenderistaEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.EventoEntity

expect class SyncManager() {
    suspend fun getRemoteGroup(groupId: String): Result<AgrupacionEntity?>
    suspend fun syncAll(db: RutasAdmonDatabase, onProgress: (String) -> Unit): Result<Unit>
    suspend fun uploadAgrupacion(agrupacion: AgrupacionEntity): Result<Unit>
    suspend fun uploadSenderista(senderista: SenderistaEntity): Result<Unit>
    suspend fun fetchSenderistaFromCloud(email: String): Result<SenderistaEntity?>
    suspend fun syncSenderistasOnly(db: RutasAdmonDatabase): Result<Unit>
    suspend fun removeSenderistaFromGroupOnServer(email: String): Result<Unit>
    suspend fun syncRoutesForHiker(db: RutasAdmonDatabase, email: String): Result<Unit>
    suspend fun deleteParticipanteOnServer(idInvitacion: Int, emailSenderista: String): Result<Unit>
    suspend fun deleteInvitacionOnServer(idInvitacion: Int): Result<Unit>
    suspend fun uploadEvento(evento: EventoEntity): Result<Unit>
    suspend fun deleteEventoOnServer(idInvitacion: Int): Result<Unit>
    suspend fun updateRouteCreator(routeId: String, newTelefono: String, newEmail: String?): Result<Unit>
    suspend fun verifyAndCleanupRoutes(db: RutasAdmonDatabase): Result<Unit>
    suspend fun getRemoteMaxFupdate(): Result<Long?>
    suspend fun downloadComprobante(idInvitacion: Int, emailSenderista: String): Result<ByteArray?>
}
