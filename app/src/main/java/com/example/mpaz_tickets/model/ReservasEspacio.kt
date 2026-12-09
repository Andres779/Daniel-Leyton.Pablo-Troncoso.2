package com.example.mpaz_tickets.model

import java.time.LocalDate

/** Un espacio en mantenimiento o fuera de servicio no se puede reservar. */
fun espacioReservable(estado: String): Boolean =
    estado != "En Mantenimiento" && estado != "Fuera de Servicio"

/** Convierte el nombre que viaja en la ruta ("BIBLIOTECA") en el espacio; null si no existe. */
fun tipoEspacioDesdeNombre(nombre: String?): TipoEspacio? =
    TipoEspacio.entries.firstOrNull { it.name == nombre }

/**
 * Reservas pendientes o aprobadas de un usuario en un espacio, desde [hoy] en adelante,
 * ordenadas por fecha y hora. Las que tengan una fecha mal formada se ignoran.
 */
fun proximasReservasDe(
    reservas: List<Reserva>,
    usuarioId: String?,
    espacio: TipoEspacio,
    hoy: LocalDate
): List<Reserva> =
    reservas
        .filter { it.solicitanteId == usuarioId && it.espacio == espacio }
        .filter { it.estado == EstadoReserva.PENDIENTE || it.estado == EstadoReserva.APROBADA }
        .mapNotNull { r -> r.fechaReserva.aFechaReservaOrNull()?.let { fecha -> fecha to r } }
        .filter { (fecha, _) -> !fecha.isBefore(hoy) }
        .sortedWith(compareBy({ it.first }, { it.second.horaInicio }))
        .map { it.second }
