package com.example.mpaz_tickets

import com.example.mpaz_tickets.model.aFechaReservaOrNull
import com.example.mpaz_tickets.model.esFechaReservable
import com.example.mpaz_tickets.model.formatoReserva
import com.example.mpaz_tickets.network.FeriadoDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FeriadosTest {

    private val navidad = LocalDate.of(2026, 12, 25)
    private val minima = LocalDate.of(2026, 12, 9)
    private val feriados = mapOf(navidad to "Navidad")

    @Test
    fun unFeriadoNoSePuedeReservar() {
        assertFalse(esFechaReservable(navidad, minima, feriados))
    }

    @Test
    fun unDiaNormalPosteriorALaMinimaSePuedeReservar() {
        assertTrue(esFechaReservable(LocalDate.of(2026, 12, 28), minima, feriados))
    }

    @Test
    fun laFechaMinimaMismaSePuedeReservar() {
        assertTrue(esFechaReservable(minima, minima, feriados))
    }

    @Test
    fun unaFechaAnteriorALaMinimaNoSePuedeReservar() {
        assertFalse(esFechaReservable(LocalDate.of(2026, 12, 8), minima, feriados))
    }

    @Test
    fun sinFeriadosCargadosSoloImportaLaFechaMinima() {
        assertTrue(esFechaReservable(navidad, minima, emptyMap()))
    }

    @Test
    fun convierteElFormatoDeReservaEnFecha() {
        assertEquals(navidad, "25/12/2026".aFechaReservaOrNull())
        assertEquals("25/12/2026", navidad.formatoReserva())
    }

    @Test
    fun unTextoInvalidoNoEsFecha() {
        assertNull("".aFechaReservaOrNull())
        assertNull("2026-12-25".aFechaReservaOrNull())
        assertNull("32/13/2026".aFechaReservaOrNull())
    }

    @Test
    fun unFeriadoNacionalDeLaApiSeConvierte() {
        val dto = FeriadoDto("2026-12-25", "Navidad", "Christmas Day", true, listOf("Public"))
        val feriado = dto.toFeriado()
        assertNotNull(feriado)
        assertEquals(navidad, feriado!!.fecha)
        assertEquals("Navidad", feriado.nombre)
    }

    @Test
    fun unFeriadoRegionalSeDescarta() {
        val dto = FeriadoDto("2026-06-07", "Asalto y Toma del Morro de Arica", "Arica", false, listOf("Public"))
        assertNull(dto.toFeriado())
    }

    @Test
    fun unaFechaMalFormadaSeDescarta() {
        assertNull(FeriadoDto("25-12-2026", "Navidad", "Christmas Day", true, listOf("Public")).toFeriado())
        assertNull(FeriadoDto(null, "Navidad", "Christmas Day", true, listOf("Public")).toFeriado())
    }
}
