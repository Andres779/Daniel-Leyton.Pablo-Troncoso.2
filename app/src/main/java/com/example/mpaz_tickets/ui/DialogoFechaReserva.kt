package com.example.mpaz_tickets.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mpaz_tickets.model.esFechaReservable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** El DatePicker de Material trabaja en milisegundos UTC a medianoche. */
private fun Long.aFechaUtc(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/**
 * Selector de fecha de reserva. Los días anteriores a [minima] y los [feriados]
 * aparecen deshabilitados (en gris) y no se pueden elegir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoFechaReserva(
    feriados: Map<LocalDate, String>,
    minima: LocalDate,
    onFechaElegida: (LocalDate) -> Unit,
    onCerrar: () -> Unit
) {
    val fechasPermitidas = remember(feriados, minima) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                esFechaReservable(utcTimeMillis.aFechaUtc(), minima, feriados)

            override fun isSelectableYear(year: Int): Boolean = year >= minima.year
        }
    }
    val estado = rememberDatePickerState(
        selectableDates = fechasPermitidas,
        yearRange = minima.year..(minima.year + 1)
    )

    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(
                enabled = estado.selectedDateMillis != null,
                onClick = {
                    estado.selectedDateMillis?.let { onFechaElegida(it.aFechaUtc()) }
                    onCerrar()
                }
            ) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    ) {
        DatePicker(
            state = estado,
            title = {
                Text(
                    if (feriados.isNotEmpty()) "Selecciona la fecha (feriados no disponibles)"
                    else "Selecciona la fecha",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}
