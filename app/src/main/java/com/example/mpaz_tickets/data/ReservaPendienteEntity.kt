package com.example.mpaz_tickets.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Estados de una reserva guardada en el teléfono que todavía no llegó al servidor. */
object EstadoEnvio {
    const val EN_COLA = "EN_COLA"   // esperando conexión: se enviará sola
    const val ERROR = "ERROR"       // el servidor la rechazó (ej. horario ocupado): hay que revisarla
}

/**
 * Reserva creada sin conexión. Vive aquí hasta que el servidor la acepta (se borra y aparece
 * la reserva real con su id RES-xxxx) o hasta que el usuario la descarta.
 * Lleva el solicitante dentro, así que se envía bien aunque se cierre la sesión.
 */
@Entity(tableName = "reservas_pendientes")
data class ReservaPendienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val solicitanteId: String,
    val solicitanteNombre: String,
    val espacio: String,            // nombre del enum TipoEspacio
    val motivo: String,
    val fechaReserva: String,       // dd/MM/yyyy
    val horaInicio: String,         // HH:mm
    val horaFin: String,            // HH:mm
    val actividadEspecifica: String,
    val cursoGrupo: String,
    val cantidadParticipantes: Int,
    val creadaEn: Long,             // para enviarlas en el mismo orden en que se crearon
    val estadoEnvio: String = EstadoEnvio.EN_COLA,
    val mensajeError: String? = null
)

@Dao
@JvmSuppressWildcards
interface ReservasPendientesDao {
    @Query("SELECT * FROM reservas_pendientes ORDER BY creadaEn ASC")
    fun observar(): Flow<List<ReservaPendienteEntity>>

    @Query("SELECT * FROM reservas_pendientes WHERE estadoEnvio = :estado ORDER BY creadaEn ASC")
    suspend fun listarPorEstado(estado: String): List<ReservaPendienteEntity>

    @Query("SELECT COUNT(*) FROM reservas_pendientes WHERE estadoEnvio = 'EN_COLA'")
    suspend fun contarEnCola(): Int

    @Insert
    suspend fun insertar(reserva: ReservaPendienteEntity): Long

    @Query("DELETE FROM reservas_pendientes WHERE id = :id")
    suspend fun eliminar(id: Long): Int

    @Query("UPDATE reservas_pendientes SET estadoEnvio = 'ERROR', mensajeError = :mensaje WHERE id = :id")
    suspend fun marcarError(id: Long, mensaje: String): Int

    @Query("UPDATE reservas_pendientes SET estadoEnvio = 'EN_COLA', mensajeError = NULL WHERE id = :id")
    suspend fun volverACola(id: Long): Int
}
