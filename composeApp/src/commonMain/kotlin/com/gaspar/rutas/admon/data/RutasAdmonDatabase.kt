package com.gaspar.rutas.admon.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

@Database(
    entities = [
        AgrupacionEntity::class,
        SenderistaEntity::class,
        RutaEntity::class,
        InvitacionRutaEntity::class,
        ParticipanteInvitacionEntity::class,
        RequisitosSenderismoEntity::class,
        EventoEntity::class
    ],
    version = 16,
    exportSchema = false
)
@ConstructedBy(RutasAdmonDatabaseConstructor::class)
abstract class RutasAdmonDatabase : RoomDatabase() {
    abstract fun rutasAdmonDao(): RutasAdmonDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object RutasAdmonDatabaseConstructor : RoomDatabaseConstructor<RutasAdmonDatabase> {
    override fun initialize(): RutasAdmonDatabase
}
