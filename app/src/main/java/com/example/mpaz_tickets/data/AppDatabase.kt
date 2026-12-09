package com.example.mpaz_tickets.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Almacenamiento local: copia (caché) de lo que guarda el servidor en Neon
 * + la cola de reservas creadas sin conexión (`reservas_pendientes`).
 *
 * OJO: la cola NO es caché, es información del usuario que aún no llegó al servidor.
 * Por eso la versión 4 -> 5 tiene una migración que conserva todo (no se debe destruir).
 */
@Database(
    entities = [
        SolicitudReserva::class,
        UsuarioEntity::class,
        AuditoriaEntity::class,
        EspacioEntity::class,
        ReservaPendienteEntity::class
    ],
    version = 5
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reservasDao(): ReservasDao
    abstract fun usuariosDao(): UsuariosDao
    abstract fun auditoriaDao(): AuditoriaDao
    abstract fun espaciosDao(): EspaciosDao
    abstract fun reservasPendientesDao(): ReservasPendientesDao

    companion object {
        val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reservas_pendientes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`solicitanteId` TEXT NOT NULL, " +
                        "`solicitanteNombre` TEXT NOT NULL, " +
                        "`espacio` TEXT NOT NULL, " +
                        "`motivo` TEXT NOT NULL, " +
                        "`fechaReserva` TEXT NOT NULL, " +
                        "`horaInicio` TEXT NOT NULL, " +
                        "`horaFin` TEXT NOT NULL, " +
                        "`actividadEspecifica` TEXT NOT NULL, " +
                        "`cursoGrupo` TEXT NOT NULL, " +
                        "`cantidadParticipantes` INTEGER NOT NULL, " +
                        "`creadaEn` INTEGER NOT NULL, " +
                        "`estadoEnvio` TEXT NOT NULL, " +
                        "`mensajeError` TEXT)"
                )
            }
        }
    }
}
