package com.example.mpaz_tickets.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** Feriado nacional (viene de Nager.Date). */
data class Feriado(val fecha: LocalDate, val nombre: String)

/** Formato en que la app y el servidor guardan la fecha de una reserva. */
private val FORMATO_FECHA_RESERVA: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)

fun String.aFechaReservaOrNull(): LocalDate? =
    try {
        LocalDate.parse(this, FORMATO_FECHA_RESERVA)
    } catch (_: DateTimeParseException) {
        null
    }

fun LocalDate.formatoReserva(): String = format(FORMATO_FECHA_RESERVA)

/**
 * Una fecha se puede reservar si no es anterior a la mínima (mañana, por la regla de 24 h)
 * y no es feriado. Se usa para deshabilitar días en el selector de fecha.
 */
fun esFechaReservable(fecha: LocalDate, minima: LocalDate, feriados: Map<LocalDate, String>): Boolean =
    !fecha.isBefore(minima) && fecha !in feriados
