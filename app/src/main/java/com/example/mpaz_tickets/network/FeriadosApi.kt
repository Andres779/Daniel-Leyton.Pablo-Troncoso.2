package com.example.mpaz_tickets.network

import com.example.mpaz_tickets.model.Feriado
import retrofit2.http.GET
import retrofit2.http.Path
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** API pública Nager.Date (no requiere clave): https://date.nager.at */
interface FeriadosApi {
    @GET("api/v3/PublicHolidays/{anio}/{pais}")
    suspend fun feriados(@Path("anio") anio: Int, @Path("pais") pais: String): List<FeriadoDto>
}

/** Solo los campos que usamos; todos opcionales porque Gson no respeta los tipos no nulos de Kotlin. */
data class FeriadoDto(
    val date: String?,
    val localName: String?,
    val name: String?,
    val global: Boolean?,
    val types: List<String>?
) {
    /** Devuelve null si es un feriado regional o si la fecha viene mal. */
    fun toFeriado(): Feriado? {
        if (global == false) return null
        if (!types.isNullOrEmpty() && "Public" !in types) return null
        val texto = date ?: return null
        val fecha = try {
            LocalDate.parse(texto) // yyyy-MM-dd
        } catch (_: DateTimeParseException) {
            return null
        }
        return Feriado(fecha, localName ?: name ?: "Feriado")
    }
}
