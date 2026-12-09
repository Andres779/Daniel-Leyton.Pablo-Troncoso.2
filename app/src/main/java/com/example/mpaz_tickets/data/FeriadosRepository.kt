package com.example.mpaz_tickets.data

import com.example.mpaz_tickets.model.Feriado
import com.example.mpaz_tickets.network.FeriadosApi
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException

/**
 * Feriados de Chile desde Nager.Date. Es información de apoyo: si no hay red o la API falla,
 * se devuelve un Result de error y la app sigue funcionando sin marcar feriados.
 */
class FeriadosRepository(
    private val api: FeriadosApi,
    private val pais: String = "CL"
) {
    // Los feriados de un año no cambian: se piden una sola vez por año mientras la app esté abierta
    private val cache = ConcurrentHashMap<Int, List<Feriado>>()

    suspend fun feriadosDelAnio(anio: Int): Result<List<Feriado>> {
        cache[anio]?.let { return Result.success(it) }
        return try {
            val lista = api.feriados(anio, pais).mapNotNull { it.toFeriado() }
            if (lista.isNotEmpty()) cache[anio] = lista
            Result.success(lista)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin red, error HTTP o JSON inesperado: nada de esto debe tumbar la app
            Result.failure(e)
        }
    }
}
