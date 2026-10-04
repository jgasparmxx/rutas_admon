package com.gaspar.rutas.admon.sync

/**
 * Contrato multiplataforma para generación de tokens JWT (HS256)
 * requeridos por la API REST PostgREST y políticas RLS en PostgreSQL.
 */
expect object JwtManager {
    fun generateToken(
        email: String,
        telefono: String = "",
        rol: String = "A",
        idAgrupacion: String? = null,
        validityDays: Int = 365
    ): String
}
