package com.example.mpaz_tickets

import com.example.mpaz_tickets.model.EstadoReserva
import com.example.mpaz_tickets.model.Reserva
import com.example.mpaz_tickets.model.TipoEspacio
import com.example.mpaz_tickets.model.espacioReservable
import com.example.mpaz_tickets.model.proximasReservasDe
import com.example.mpaz_tickets.model.tipoEspacioDesdeNombre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReservasEspacioTest {

    private val hoy = LocalDate.of(2026, 12, 9)

    private fun reserva(
        id: String,
        fecha: String,
        hora: String = "08:00",
        estado: EstadoReserva = EstadoReserva.APROBADA,
        espacio: TipoEspacio = TipoEspacio.BIBLIOTECA,
        usuario: String = "u1"
    ) = Reserva(
        id = id, solicitanteId = usuario, solicitanteNombre = "Docente", espacio = espacio,
        motivo = "Clase", fechaReserva = fecha, horaInicio = hora, horaFin = "09:00",
        estado = estado, fechaSolicitud = "01/12/2026 10:00"
    )

    @Test
    fun elNombreDeLaRutaSeConvierteEnEspacio() {
        assertEquals(TipoEspacio.BIBLIOTECA, tipoEspacioDesdeNombre("BIBLIOTECA"))
    }

    @Test
    fun unNombreInvalidoONuloNoEsEspacio() {
        assertNull(tipoEspacioDesdeNombre("NO_EXISTE"))
        assertNull(tipoEspacioDesdeNombre(null))
    }

    @Test
    fun mantenimientoYFueraDeServicioNoSeReservan() {
        assertFalse(espacioReservable("En Mantenimiento"))
        assertFalse(espacioReservable("Fuera de Servicio"))
    }

    @Test
    fun disponibleYOcupadoSiSeReservan() {
        assertTrue(espacioReservable("Disponible"))
        assertTrue(espacioReservable("Ocupado"))
    }

    @Test
    fun soloSeListanReservasDelUsuarioYDelEspacio() {
        val lista = listOf(
            reserva("1", "10/12/2026"),
            reserva("2", "10/12/2026", usuario = "otro"),
            reserva("3", "10/12/2026", espacio = TipoEspacio.HUERTO)
        )

        val resultado = proximasReservasDe(lista, "u1", TipoEspacio.BIBLIOTECA, hoy)

        assertEquals(listOf("1"), resultado.map { it.id })
    }

    @Test
    fun soloPendientesYAprobadas() {
        val lista = listOf(
            reserva("1", "10/12/2026", estado = EstadoReserva.PENDIENTE),
            reserva("2", "10/12/2026", estado = EstadoReserva.APROBADA),
            reserva("3", "10/12/2026", estado = EstadoReserva.RECHAZADA),
            reserva("4", "10/12/2026", estado = EstadoReserva.CANCELADA),
            reserva("5", "10/12/2026", estado = EstadoReserva.FINALIZADA)
        )

        val resultado = proximasReservasDe(lista, "u1", TipoEspacio.BIBLIOTECA, hoy)

        assertEquals(listOf("1", "2"), resultado.map { it.id })
    }

    @Test
    fun seDescartanLasFechasPasadasYSeIncluyeHoy() {
        val lista = listOf(
            reserva("ayer", "08/12/2026"),
            reserva("hoy", "09/12/2026"),
            reserva("manana", "10/12/2026")
        )

        val resultado = proximasReservasDe(lista, "u1", TipoEspacio.BIBLIOTECA, hoy)

        assertEquals(listOf("hoy", "manana"), resultado.map { it.id })
    }

    @Test
    fun seOrdenanPorFechaYLuegoPorHora() {
        val lista = listOf(
            reserva("c", "15/12/2026", hora = "08:00"),
            reserva("b", "10/12/2026", hora = "14:00"),
            reserva("a", "10/12/2026", hora = "08:00")
        )

        val resultado = proximasReservasDe(lista, "u1", TipoEspacio.BIBLIOTECA, hoy)

        assertEquals(listOf("a", "b", "c"), resultado.map { it.id })
    }

    @Test
    fun unaFechaMalFormadaSeIgnoraSinFallar() {
        val lista = listOf(reserva("1", "2026-12-10"), reserva("2", "10/12/2026"))

        val resultado = proximasReservasDe(lista, "u1", TipoEspacio.BIBLIOTECA, hoy)

        assertEquals(listOf("2"), resultado.map { it.id })
    }

    @Test
    fun sinUsuarioNoHayReservas() {
        val lista = listOf(reserva("1", "10/12/2026"))

        assertTrue(proximasReservasDe(lista, null, TipoEspacio.BIBLIOTECA, hoy).isEmpty())
    }
}
