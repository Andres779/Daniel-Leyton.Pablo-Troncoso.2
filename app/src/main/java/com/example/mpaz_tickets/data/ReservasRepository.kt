package com.example.mpaz_tickets.data

import com.example.mpaz_tickets.model.EspacioDetalle
import com.example.mpaz_tickets.model.EstadoReserva
import com.example.mpaz_tickets.model.EventoAuditoria
import com.example.mpaz_tickets.model.Reserva
import com.example.mpaz_tickets.model.RolUsuario
import com.example.mpaz_tickets.model.TipoEspacio
import com.example.mpaz_tickets.model.Usuario
import androidx.room.withTransaction
import com.example.mpaz_tickets.network.ApiService
import com.example.mpaz_tickets.network.AuditoriaRequest
import com.example.mpaz_tickets.network.BloqueoRequest
import com.example.mpaz_tickets.network.CambiarEstadoEspacioRequest
import com.example.mpaz_tickets.network.CambiarEstadoReservaRequest
import com.example.mpaz_tickets.network.CrearReservaRequest
import com.example.mpaz_tickets.network.CrearUsuarioRequest
import com.example.mpaz_tickets.network.LoginRequest
import com.example.mpaz_tickets.model.aFechaReservaOrNull
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import retrofit2.HttpException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Único punto de acceso a datos.
 *  - Neon (vía Spring Boot) es la fuente de verdad: las reglas de negocio las valida el servidor
 *    y, cuando algo falla, el Result trae su mensaje ({"mensaje": "..."}).
 *  - Room es el almacenamiento local: la pantalla siempre lee de Room, y `sincronizar...()`
 *    lo refresca con lo que devuelve la API. Si no hay conexión se siguen viendo los últimos datos.
 */
class ReservasRepository(
    private val api: ApiService,
    private val db: AppDatabase,
    private val conexion: ConexionMonitor,
    /** Pide a WorkManager que envíe la cola apenas haya internet (se inyecta para poder probar sin Android). */
    private val programarEnvio: () -> Unit = {}
) {

    /** Evita que el Worker y la pantalla envíen la cola al mismo tiempo (y dupliquen reservas). */
    private val candadoEnvio = Mutex()

    // ---------- Lectura local (Room) ----------
    fun observarUsuarios(): Flow<List<Usuario>> =
        db.usuariosDao().listar().map { lista -> lista.map { it.toUsuario() } }

    fun observarReservas(): Flow<List<Reserva>> =
        db.reservasDao().listar().map { lista -> lista.map { it.toReserva() } }

    fun observarHistorial(): Flow<List<EventoAuditoria>> =
        db.auditoriaDao().listar().map { lista -> lista.map { it.toEvento() } }

    fun observarEspacios(): Flow<List<EspacioDetalle>> =
        db.espaciosDao().listar().map { lista ->
            lista.mapNotNull { it.toEspacioDetalle() }.sortedBy { it.tipo.ordinal }
        }

    // ---------- Sincronización API -> Room ----------
    suspend fun sincronizarUsuarios(): Result<Unit> = llamar {
        val lista = api.usuarios().map { it.toUsuario().toEntity() }
        db.withTransaction {
            db.usuariosDao().vaciarCache()
            db.usuariosDao().insertarTodos(lista)
        }
        Unit
    }

    suspend fun sincronizarReservas(): Result<Unit> = llamar {
        val lista = api.reservas().map { it.toReserva().toEntity() }
        db.withTransaction {
            db.reservasDao().vaciarCache()
            db.reservasDao().insertarTodas(lista)
        }
        Unit
    }

    suspend fun sincronizarHistorial(): Result<Unit> = llamar {
        val lista = api.auditoria().map { it.toEntity() }
        db.withTransaction {
            db.auditoriaDao().vaciarCache()
            db.auditoriaDao().insertarTodos(lista)
        }
        Unit
    }

    suspend fun sincronizarEspacios(): Result<Unit> = llamar {
        val lista = api.espacios().mapNotNull { it.toEspacioDetalle()?.toEntity() }
        db.withTransaction {
            db.espaciosDao().vaciarCache()
            db.espaciosDao().insertarTodos(lista)
        }
        Unit
    }

    // ---------- Auth / usuarios ----------
    suspend fun iniciarSesion(correo: String, contrasenia: String): Result<Usuario> =
        llamar { api.login(LoginRequest(correo.trim(), contrasenia)).toUsuario() }

    suspend fun crearUsuario(
        actorId: String, nombre: String, correo: String, contrasenia: String, rol: RolUsuario
    ): Result<Usuario> =
        llamar { api.crearUsuario(CrearUsuarioRequest(actorId, nombre, correo, contrasenia, rol)).toUsuario() }

    suspend fun eliminarUsuario(actorId: String, idUsuario: String): Result<Unit> =
        llamar { api.eliminarUsuario(idUsuario, actorId) }

    // ---------- Espacios ----------
    suspend fun cambiarEstadoEspacio(actorId: String, tipo: TipoEspacio, estado: String): Result<Unit> =
        llamar { api.cambiarEstadoEspacio(tipo.name, CambiarEstadoEspacioRequest(actorId, estado)); Unit }

    // ---------- Reservas creadas sin conexión ----------
    fun observarPendientes(): Flow<List<ReservaPendienteEntity>> = db.reservasPendientesDao().observar()

    fun hayInternet(): Boolean = conexion.hayInternet()

    fun observarConexion(): Flow<Boolean> = conexion.observar()

    suspend fun hayPendientesEnCola(): Boolean = db.reservasPendientesDao().contarEnCola() > 0

    /**
     * Crea la reserva. Con internet va directo al servidor (que valida todo). Sin internet,
     * o si la conexión se corta a mitad de camino, queda guardada en el teléfono y se envía sola.
     * Si el servidor responde con un error de reglas (capacidad, 24 h, choque de horario...)
     * NO se encola: se devuelve el mensaje para que el usuario corrija el formulario.
     */
    suspend fun crearReservaConCola(
        solicitanteId: String,
        solicitanteNombre: String,
        espacio: TipoEspacio,
        motivo: String,
        fechaReserva: String,
        horaInicio: String,
        horaFin: String,
        actividadEspecifica: String,
        cursoGrupo: String,
        cantidadParticipantes: Int
    ): ResultadoCrear {
        if (conexion.hayInternet()) {
            try {
                val creada = api.crearReserva(
                    CrearReservaRequest(
                        solicitanteId, espacio, motivo, fechaReserva, horaInicio, horaFin,
                        actividadEspecifica, cursoGrupo, cantidadParticipantes
                    )
                ).toReserva()
                db.reservasDao().insertarTodas(listOf(creada.toEntity()))
                return ResultadoCrear.Enviada(creada)
            } catch (e: HttpException) {
                return ResultadoCrear.Rechazada(mensajeDelServidor(e))
            } catch (_: IOException) {
                // se cortó la conexión: sigue abajo y se guarda para enviarla después
            }
        }

        val error = validarLocalmente(
            solicitanteId, espacio, fechaReserva, horaInicio, horaFin, cantidadParticipantes
        )
        if (error != null) return ResultadoCrear.Rechazada(error)

        db.reservasPendientesDao().insertar(
            ReservaPendienteEntity(
                solicitanteId = solicitanteId, solicitanteNombre = solicitanteNombre,
                espacio = espacio.name, motivo = motivo.trim(), fechaReserva = fechaReserva,
                horaInicio = horaInicio, horaFin = horaFin,
                actividadEspecifica = actividadEspecifica.trim(), cursoGrupo = cursoGrupo.trim(),
                cantidadParticipantes = cantidadParticipantes, creadaEn = System.currentTimeMillis()
            )
        )
        programarEnvio()
        return ResultadoCrear.EnCola
    }

    /**
     * Envía al servidor las reservas guardadas sin conexión, en el orden en que se crearon.
     *  - Se envía bien           -> se borra de la cola y entra a la lista real.
     *  - El servidor la rechaza  -> queda marcada con ERROR y su mensaje (no se reintenta sola).
     *  - Sin red / servidor caído (5xx, Render dormido) -> se deja en cola y se reintenta luego.
     */
    suspend fun enviarPendientes(): ResultadoEnvio = candadoEnvio.withLock {
        val dao = db.reservasPendientesDao()
        var enviadas = 0
        var conError = 0
        var reintentar = false

        for (p in dao.listarPorEstado(EstadoEnvio.EN_COLA)) {
            try {
                val creada = api.crearReserva(p.aRequest()).toReserva()
                db.withTransaction {
                    db.reservasDao().insertarTodas(listOf(creada.toEntity()))
                    dao.eliminar(p.id)
                }
                enviadas++
            } catch (e: HttpException) {
                when {
                    e.code() >= 500 -> { reintentar = true; break } // servidor dormido o caído: más tarde
                    e.code() == 409 && yaExisteEnServidor(p) -> {
                        // Un envío anterior sí llegó pero la respuesta se perdió: no es un error real.
                        dao.eliminar(p.id)
                        enviadas++
                    }
                    else -> {
                        dao.marcarError(p.id, mensajeDelServidor(e))
                        conError++
                    }
                }
            } catch (_: IOException) {
                reintentar = true
                break
            }
        }
        ResultadoEnvio(enviadas, conError, reintentar)
    }

    /** ¿El servidor ya tiene esta misma reserva? (caso: se envió pero no llegó la respuesta) */
    private suspend fun yaExisteEnServidor(p: ReservaPendienteEntity): Boolean = try {
        api.reservas(p.solicitanteId).any {
            it.espacio.name == p.espacio && it.fechaReserva == p.fechaReserva &&
                it.horaInicio == p.horaInicio && it.horaFin == p.horaFin &&
                it.estado == EstadoReserva.PENDIENTE
        }
    } catch (_: Exception) {
        false
    }

    suspend fun descartarPendiente(id: Long) { db.reservasPendientesDao().eliminar(id) }

    suspend fun reintentarPendiente(id: Long) {
        db.reservasPendientesDao().volverACola(id)
        programarEnvio()
    }

    /**
     * Reglas que la app puede comprobar sin internet, para no guardar algo que seguro será rechazado.
     * El servidor las vuelve a validar todas al recibir la reserva (es quien manda).
     */
    private suspend fun validarLocalmente(
        solicitanteId: String, espacio: TipoEspacio, fecha: String,
        horaInicio: String, horaFin: String, cantidad: Int
    ): String? {
        if (cantidad > espacio.capacidadMaxima) {
            return "La cantidad de participantes ($cantidad) supera la capacidad máxima de " +
                "'${espacio.displayName}' (${espacio.capacidadMaxima} personas)."
        }
        val dia = fecha.aFechaReservaOrNull() ?: return "Formato de fecha inválido. Usa dd/MM/yyyy."
        val inicio = try { LocalTime.parse(horaInicio) } catch (_: Exception) { return "Formato de hora inválido." }
        val fin = try { LocalTime.parse(horaFin) } catch (_: Exception) { return "Formato de hora inválido." }
        if (!fin.isAfter(inicio)) return "La hora de término debe ser posterior a la de inicio."

        val ahora = LocalDateTime.now(ZONA_COLEGIO)
        if (Duration.between(ahora, LocalDateTime.of(dia, inicio)).toHours() < 24) {
            return "Las reservas deben realizarse con al menos 24 horas de anticipación."
        }

        fun choca(otraInicio: String, otraFin: String): Boolean = try {
            inicio.isBefore(LocalTime.parse(otraFin)) && LocalTime.parse(otraInicio).isBefore(fin)
        } catch (_: Exception) { false }

        // Contra lo último que se sincronizó (puede estar desactualizado: el servidor decide al final)
        val choqueConCache = db.reservasDao().listar().first().any { r ->
            r.espacio == espacio.name && r.fechaReserva == fecha &&
                (r.estado == EstadoReserva.PENDIENTE.name || r.estado == EstadoReserva.APROBADA.name ||
                    r.motivo.startsWith("BLOQUEO:")) &&
                choca(r.horaInicio, r.horaFin)
        }
        // Contra otras reservas que también están esperando conexión
        val choqueConCola = db.reservasPendientesDao().listarPorEstado(EstadoEnvio.EN_COLA).any { p ->
            p.espacio == espacio.name && p.fechaReserva == fecha && choca(p.horaInicio, p.horaFin)
        }
        if (choqueConCache || choqueConCola) {
            return "El espacio '${espacio.displayName}' ya se encuentra reservado u ocupado en ese horario."
        }
        return null
    }

    private fun ReservaPendienteEntity.aRequest() = CrearReservaRequest(
        solicitanteId = solicitanteId,
        espacio = TipoEspacio.valueOf(espacio),
        motivo = motivo, fechaReserva = fechaReserva, horaInicio = horaInicio, horaFin = horaFin,
        actividadEspecifica = actividadEspecifica, cursoGrupo = cursoGrupo,
        cantidadParticipantes = cantidadParticipantes
    )

    // ---------- Reservas ----------
    suspend fun crearReserva(
        solicitanteId: String,
        espacio: TipoEspacio,
        motivo: String,
        fechaReserva: String,
        horaInicio: String,
        horaFin: String,
        actividadEspecifica: String,
        cursoGrupo: String,
        cantidadParticipantes: Int
    ): Result<Reserva> = llamar {
        api.crearReserva(
            CrearReservaRequest(
                solicitanteId, espacio, motivo, fechaReserva, horaInicio, horaFin,
                actividadEspecifica, cursoGrupo, cantidadParticipantes
            )
        ).toReserva()
    }

    suspend fun cambiarEstadoReserva(
        reservaId: String, actorId: String, nuevoEstado: EstadoReserva, justificacion: String
    ): Result<Reserva> = llamar {
        api.cambiarEstadoReserva(
            reservaId,
            CambiarEstadoReservaRequest(actorId, nuevoEstado, justificacion.ifBlank { null })
        ).toReserva()
    }

    suspend fun bloquearEspacio(
        actorId: String, espacio: TipoEspacio, fecha: String, horaInicio: String, horaFin: String, motivo: String
    ): Result<Reserva> =
        llamar { api.bloquear(BloqueoRequest(actorId, espacio, fecha, horaInicio, horaFin, motivo)).toReserva() }

    // ---------- Auditoría ----------
    /** Solo para eventos que genera la app (Logout, Evidencia fotográfica); el servidor pone la fecha. */
    suspend fun registrarEvento(usuario: String, accion: String, detalle: String): Result<Unit> =
        llamar { api.registrarAuditoria(AuditoriaRequest(usuario, accion, detalle)); Unit }

    // ---------- Manejo de errores ----------
    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: HttpException) {
        Result.failure(Exception(mensajeDelServidor(e)))
    } catch (e: IOException) {
        Result.failure(Exception("No se pudo conectar con el servidor. Revisa tu conexión."))
    }

    private fun mensajeDelServidor(e: HttpException): String = try {
        val cuerpo = e.response()?.errorBody()?.string().orEmpty()
        JsonParser.parseString(cuerpo).asJsonObject.get("mensaje").asString
    } catch (_: Exception) {
        "Error del servidor (${e.code()})"
    }

    // ---------- Conversiones modelo <-> Room ----------
    private fun Usuario.toEntity() = UsuarioEntity(
        id = id, nombre = nombre, correo = correo, contrasenia = "", rol = rol.name // la contraseña nunca se guarda
    )

    private fun UsuarioEntity.toUsuario() = Usuario(
        id = id, nombre = nombre, correo = correo, contrasenia = "", rol = RolUsuario.valueOf(rol)
    )

    private fun EspacioDetalle.toEntity() = EspacioEntity(
        tipo = tipo.name, descripcion = descripcion, ubicacion = ubicacion, capacidad = capacidad, estado = estado
    )

    private fun EspacioEntity.toEspacioDetalle(): EspacioDetalle? {
        val t = TipoEspacio.values().find { it.name == tipo } ?: return null
        return EspacioDetalle(t, descripcion, ubicacion, capacidad, estado)
    }

    private fun com.example.mpaz_tickets.network.AuditoriaDto.toEntity() = AuditoriaEntity(
        id = id, fechaHora = fechaHora, usuario = usuario, accion = accion, detalle = detalle.orEmpty()
    )

    private fun AuditoriaEntity.toEvento() = EventoAuditoria(
        id = id.toString(), fechaHora = fechaHora, usuario = usuario, accion = accion, detalle = detalle
    )

    private fun Reserva.toEntity(): SolicitudReserva {
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val inicio = formato.parse("$fechaReserva $horaInicio")?.time ?: 0L
        return SolicitudReserva(
            id = id, solicitanteId = solicitanteId, solicitanteNombre = solicitanteNombre,
            espacio = espacio.name, motivo = motivo, fechaReserva = fechaReserva,
            horaInicio = horaInicio, horaFin = horaFin, estado = estado.name,
            fechaSolicitud = fechaSolicitud, actividadEspecifica = actividadEspecifica,
            cursoGrupo = cursoGrupo, cantidadParticipantes = cantidadParticipantes,
            fechaHoraInicio = inicio
        )
    }

    private fun SolicitudReserva.toReserva() = Reserva(
        id = id, solicitanteId = solicitanteId, solicitanteNombre = solicitanteNombre,
        espacio = TipoEspacio.valueOf(espacio), motivo = motivo, fechaReserva = fechaReserva,
        horaInicio = horaInicio, horaFin = horaFin, estado = EstadoReserva.valueOf(estado),
        fechaSolicitud = fechaSolicitud, actividadEspecifica = actividadEspecifica,
        cursoGrupo = cursoGrupo, cantidadParticipantes = cantidadParticipantes
    )
}


/** Resultado de intentar crear una reserva. */
sealed interface ResultadoCrear {
    data class Enviada(val reserva: Reserva) : ResultadoCrear
    /** Sin conexión: quedó guardada en el teléfono y se enviará sola. */
    data object EnCola : ResultadoCrear
    /** Error de reglas (o de validación local): el mensaje es para mostrar al usuario. */
    data class Rechazada(val mensaje: String) : ResultadoCrear
}

data class ResultadoEnvio(val enviadas: Int, val conError: Int, val hayQueReintentar: Boolean)

private val ZONA_COLEGIO: ZoneId = ZoneId.of("America/Santiago")
