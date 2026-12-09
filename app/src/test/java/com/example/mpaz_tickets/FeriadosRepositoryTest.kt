package com.example.mpaz_tickets

import com.example.mpaz_tickets.data.FeriadosRepository
import com.example.mpaz_tickets.network.FeriadoDto
import com.example.mpaz_tickets.network.FeriadosApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class FeriadosRepositoryTest {

    /** API falsa: cuenta las llamadas y puede simular que no hay red. */
    private class ApiFalsa(var sinRed: Boolean = false) : FeriadosApi {
        var llamadas = 0

        override suspend fun feriados(anio: Int, pais: String): List<FeriadoDto> {
            llamadas++
            if (sinRed) throw IOException("sin red")
            return listOf(
                FeriadoDto("$anio-12-25", "Navidad", "Christmas Day", true, listOf("Public")),
                FeriadoDto("$anio-06-07", "Feriado regional", "Regional", false, listOf("Public"))
            )
        }
    }

    @Test
    fun devuelveSoloLosFeriadosNacionales() = runTest {
        val repo = FeriadosRepository(ApiFalsa())

        val lista = repo.feriadosDelAnio(2026).getOrThrow()

        assertEquals(1, lista.size)
        assertEquals(LocalDate.of(2026, 12, 25), lista.first().fecha)
    }

    @Test
    fun pideCadaAnioUnaSolaVez() = runTest {
        val api = ApiFalsa()
        val repo = FeriadosRepository(api)

        repo.feriadosDelAnio(2026)
        repo.feriadosDelAnio(2026)
        repo.feriadosDelAnio(2027)

        assertEquals(2, api.llamadas)
    }

    @Test
    fun sinRedDevuelveErrorEnVezDeFallar() = runTest {
        val repo = FeriadosRepository(ApiFalsa(sinRed = true))

        assertTrue(repo.feriadosDelAnio(2026).isFailure)
    }

    @Test
    fun despuesDeUnFalloVuelveAIntentarlo() = runTest {
        val api = ApiFalsa(sinRed = true)
        val repo = FeriadosRepository(api)

        repo.feriadosDelAnio(2026)
        api.sinRed = false

        assertTrue(repo.feriadosDelAnio(2026).isSuccess)
        assertEquals(2, api.llamadas)
    }
}
