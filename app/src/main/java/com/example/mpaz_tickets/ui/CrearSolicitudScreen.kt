package com.example.mpaz_tickets.ui

import android.widget.Toast
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.example.mpaz_tickets.model.RESULTADO_EN_COLA
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mpaz_tickets.model.TipoEspacio
import com.example.mpaz_tickets.model.ReservaViewModel
import com.example.mpaz_tickets.model.aFechaReservaOrNull
import com.example.mpaz_tickets.model.formatoReserva
import java.time.LocalDate

/** Tarjeta que agrupa un bloque de campos del formulario bajo un título. */
@Composable
private fun SeccionFormulario(
    titulo: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearReservaScreen(
    viewModel: ReservaViewModel,
    espacioInicial: TipoEspacio? = null, // viene del detalle del espacio
    onReservaCreada: () -> Unit
) {
    var espacio by rememberSaveable { mutableStateOf(espacioInicial ?: TipoEspacio.LABORATORIO) }
    var fechaReserva by rememberSaveable { mutableStateOf("") }

    var actividadEspecifica by rememberSaveable { mutableStateOf("") }
    var cursoGrupo by rememberSaveable { mutableStateOf("") }
    var cantidadParticipantes by rememberSaveable { mutableStateOf("") }
    var observaciones by rememberSaveable { mutableStateOf("") }
    var motivo by rememberSaveable { mutableStateOf("") }
    var mensajeError by rememberSaveable { mutableStateOf("") }

    var mostrarDialogoConfirmacion by rememberSaveable { mutableStateOf(false) }
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }

    // Feriados de Chile (Nager.Date): se deshabilitan en el calendario y se avisa si la fecha elegida lo es
    val feriados by viewModel.feriados.collectAsState()
    val nombreFeriado = fechaReserva.aFechaReservaOrNull()?.let { feriados[it] }

    val context = LocalContext.current
    val formaCampo = RoundedCornerShape(14.dp)

    val bloquesHorarios = listOf(
        "08:00 - 08:45",
        "08:45 - 09:30",
        "09:45 - 10:30",
        "10:30 - 11:15",
        "11:30 - 12:15",
        "12:15 - 13:00",
        "14:00 - 14:45",
        "14:45 - 15:30"
    )

    val opcionesCursoGrupo = listOf(
        "Pre-Kínder A", "Pre-Kínder B", "Kínder A", "Kínder B",
        "1° Básico A", "1° Básico B", "2° Básico A", "2° Básico B",
        "3° Básico A", "3° Básico B", "4° Básico A", "4° Básico B",
        "5° Básico A", "5° Básico B", "6° Básico A", "6° Básico B",
        "7° Básico A", "7° Básico B", "8° Básico A", "8° Básico B",
        "Grupo PIE", "Equipo Docente / UTP", "Otro grupo"
    )

    var horaInicio by rememberSaveable { mutableStateOf(bloquesHorarios[0]) }
    var horaFin by rememberSaveable { mutableStateOf(bloquesHorarios[1]) }

    var expandedEspacio by rememberSaveable { mutableStateOf(false) }
    var expandedInicio by rememberSaveable { mutableStateOf(false) }
    var expandedFin by rememberSaveable { mutableStateOf(false) }
    var expandedCurso by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                "Crear Solicitud de Reserva",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Completa los datos para solicitar un espacio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---------- Sección 1: espacio, fecha y horario ----------
        SeccionFormulario("Espacio y horario") {
            // Selector de Espacio
            ExposedDropdownMenuBox(
                expanded = expandedEspacio,
                onExpandedChange = { expandedEspacio = it }
            ) {
                OutlinedTextField(
                    value = espacio.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Espacio a reservar") },
                    shape = formaCampo,
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedEspacio) }
                )
                ExposedDropdownMenu(
                    expanded = expandedEspacio,
                    onDismissRequest = { expandedEspacio = false }
                ) {
                    TipoEspacio.values().forEach { esp ->
                        DropdownMenuItem(
                            text = { Text(esp.displayName) },
                            onClick = {
                                espacio = esp
                                expandedEspacio = false
                            }
                        )
                    }
                }
            }

            // Campo de Fecha interactivo con Calendario
            OutlinedTextField(
                value = fechaReserva,
                onValueChange = {},
                readOnly = true,
                label = { Text("Fecha de Reserva") },
                placeholder = { Text("Seleccione una fecha") },
                shape = formaCampo,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mostrarCalendario = true },
                isError = nombreFeriado != null,
                supportingText = {
                    when {
                        nombreFeriado != null -> Text(
                            "Ese día es feriado ($nombreFeriado). Elige otra fecha.",
                            color = MaterialTheme.colorScheme.error
                        )
                        feriados.isNotEmpty() -> Text("Los feriados de Chile no se pueden reservar.")
                        else -> Unit
                    }
                },
                enabled = false,
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                ),
                trailingIcon = {
                    IconButton(onClick = { mostrarCalendario = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Abrir Calendario")
                    }
                }
            )

            // Selectores de Hora basados en bloques de 45 minutos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Bloque de Inicio
                ExposedDropdownMenuBox(
                    expanded = expandedInicio,
                    onExpandedChange = { expandedInicio = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = horaInicio,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Hora Inicio") },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedInicio) }
                    )
                    ExposedDropdownMenu(
                        expanded = expandedInicio,
                        onDismissRequest = { expandedInicio = false }
                    ) {
                        bloquesHorarios.forEach { bloque ->
                            DropdownMenuItem(
                                text = { Text(bloque) },
                                onClick = {
                                    horaInicio = bloque
                                    expandedInicio = false
                                }
                            )
                        }
                    }
                }

                // Bloque de Fin
                ExposedDropdownMenuBox(
                    expanded = expandedFin,
                    onExpandedChange = { expandedFin = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = horaFin,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Hora Fin") },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFin) }
                    )
                    ExposedDropdownMenu(
                        expanded = expandedFin,
                        onDismissRequest = { expandedFin = false }
                    ) {
                        bloquesHorarios.forEach { bloque ->
                            DropdownMenuItem(
                                text = { Text(bloque) },
                                onClick = {
                                    horaFin = bloque
                                    expandedFin = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // ---------- Sección 2: detalles de la actividad ----------
        SeccionFormulario("Detalles de la actividad") {
            // 1. Actividad específica (etiqueta corta, el ejemplo va como ayuda)
            OutlinedTextField(
                value = actividadEspecifica,
                onValueChange = { actividadEspecifica = it },
                label = { Text("Actividad específica") },
                placeholder = { Text("Ej: Taller de Programación") },
                shape = formaCampo,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 2. Curso o grupo participante (selector desplegable)
            ExposedDropdownMenuBox(
                expanded = expandedCurso,
                onExpandedChange = { expandedCurso = it }
            ) {
                OutlinedTextField(
                    value = cursoGrupo,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Curso o Grupo Participante") },
                    placeholder = { Text("Seleccione un curso o grupo") },
                    shape = formaCampo,
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCurso) }
                )
                ExposedDropdownMenu(
                    expanded = expandedCurso,
                    onDismissRequest = { expandedCurso = false }
                ) {
                    opcionesCursoGrupo.forEach { opcion ->
                        DropdownMenuItem(
                            text = { Text(opcion) },
                            onClick = {
                                cursoGrupo = opcion
                                expandedCurso = false
                            }
                        )
                    }
                }
            }

            // 3. Cantidad aproximada de participantes (Validación numérica)
            OutlinedTextField(
                value = cantidadParticipantes,
                onValueChange = { if (it.all { char -> char.isDigit() }) cantidadParticipantes = it },
                label = { Text("Cantidad de Participantes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = formaCampo,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // 4. Motivo de la reserva
            OutlinedTextField(
                value = motivo,
                onValueChange = { if (it.length <= 500) motivo = it },
                label = { Text("Motivo de la reserva") },
                shape = formaCampo,
                modifier = Modifier.fillMaxWidth().height(90.dp),
                maxLines = 3
            )

            // 5. Observaciones (Opcional)
            OutlinedTextField(
                value = observaciones,
                onValueChange = { if (it.length <= 300) observaciones = it },
                label = { Text("Observaciones (Opcional)") },
                shape = formaCampo,
                modifier = Modifier.fillMaxWidth().height(80.dp),
                maxLines = 2
            )
        }

        // Muestra el mensaje de error si hay un conflicto de reserva duplicada
        if (mensajeError.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = mensajeError,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Botón de Envío (Validando que los campos clave no estén vacíos)
        val formularioValido = fechaReserva.isNotBlank() &&
                nombreFeriado == null &&
                actividadEspecifica.isNotBlank() &&
                cursoGrupo.isNotBlank() &&
                cantidadParticipantes.isNotBlank() &&
                motivo.isNotBlank()

        Button(
            onClick = { mostrarDialogoConfirmacion = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            enabled = formularioValido
        ) {
            Text("Solicitar Reserva", fontWeight = FontWeight.SemiBold)
        }
    }

    if (mostrarDialogoConfirmacion) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoConfirmacion = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Confirmar Solicitud") },
            text = {
                Text(
                    "¿Estás seguro de enviar la solicitud?\n\n" +
                            "• Espacio: ${espacio.displayName}\n" +
                            "• Fecha: $fechaReserva ($horaInicio - $horaFin)\n" +
                            "• Actividad: $actividadEspecifica\n" +
                            "• Curso: $cursoGrupo\n" +
                            "• Participantes: $cantidadParticipantes"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val partesInicio = horaInicio.split(" - ")
                        val partesFin = horaFin.split(" - ")

                        mostrarDialogoConfirmacion = false

                        viewModel.crearReserva(
                            espacio = espacio,
                            motivo = motivo,
                            fechaReserva = fechaReserva,
                            horaInicio = partesInicio[0],
                            horaFin = partesFin[1],
                            actividadEspecifica = actividadEspecifica,
                            cursoGrupo = cursoGrupo,
                            cantidadParticipantesStr = cantidadParticipantes
                        ) { resultado ->
                            if (resultado == "Éxito") {
                                onReservaCreada()
                            } else if (resultado == RESULTADO_EN_COLA) {
                                // Sin internet: quedó guardada en el teléfono y se envía sola
                                Toast.makeText(
                                    context,
                                    "Sin conexión: tu reserva quedó guardada y se enviará sola cuando vuelva internet.",
                                    Toast.LENGTH_LONG
                                ).show()
                                onReservaCreada()
                            } else {
                                // Error del servidor (capacidad excedida, 24 h, choque de horario...)
                                mensajeError = resultado
                            }
                        }
                    }
                ) {
                    Text("Sí, enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoConfirmacion = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarCalendario) {
        DialogoFechaReserva(
            feriados = feriados,
            minima = LocalDate.now().plusDays(1), // 1 día de anticipación como mínimo
            onFechaElegida = { fechaReserva = it.formatoReserva() },
            onCerrar = { mostrarCalendario = false }
        )
    }
}