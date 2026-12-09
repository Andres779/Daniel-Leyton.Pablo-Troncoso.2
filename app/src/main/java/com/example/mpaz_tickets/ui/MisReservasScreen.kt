package com.example.mpaz_tickets.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.mpaz_tickets.data.EstadoEnvio
import com.example.mpaz_tickets.data.ReservaPendienteEntity
import com.example.mpaz_tickets.model.EstadoReserva
import com.example.mpaz_tickets.model.tipoEspacioDesdeNombre
import com.example.mpaz_tickets.model.Reserva
import com.example.mpaz_tickets.model.ReservaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisReservasScreen(viewModel: ReservaViewModel) {
    val reservasGlobales by viewModel.reservas.collectAsState()
    val pendientes by viewModel.reservasPendientes.collectAsState()
    val usuarioActual by viewModel.usuarioActual.collectAsState()
    val fotoEvidencia by viewModel.fotoEvidencia.collectAsState()
    val context = LocalContext.current

    val reservas = remember(reservasGlobales, usuarioActual) {
        viewModel.obtenerReservasPersonales()
    }

    // Guardamos solo el ID y buscamos la reserva en la lista actual:
    // así, si Inspectoría cambia el estado, el panel se actualiza solo.
    var reservaSeleccionadaId by remember { mutableStateOf<String?>(null) }
    val reservaSeleccionada = reservas.find { it.id == reservaSeleccionadaId }
    var reservaACancelar by remember { mutableStateOf<Reserva?>(null) }

    // 1. Lanzador de la cámara nativa
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        // Si el usuario cancela, bitmap es null: NO borramos la foto anterior
        if (bitmap != null) viewModel.guardarFotoEvidencia(bitmap)
    }

    fun abrirCamara() {
        try {
            cameraLauncher.launch(null)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una app de cámara disponible", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(context, "Falta el permiso de cámara", Toast.LENGTH_SHORT).show()
        }
    }

    // 2. Lanzador de permiso de cámara
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) abrirCamara()
        else Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
    }

    fun pedirCamara() {
        val tienePermiso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (tienePermiso) abrirCamara() else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // 3. Calendario nativo
    fun agendarEnCalendario(reserva: Reserva) {
        try {
            val intent = viewModel.obtenerIntentCalendarioNativo(
                espacioNombre = reserva.espacio.displayName,
                actividad = reserva.actividadEspecifica,
                motivo = reserva.motivo,
                fecha = reserva.fechaReserva,
                horaInicio = reserva.horaInicio,
                horaFin = reserva.horaFin
            )
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una app de calendario instalada", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo abrir el calendario", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Gestión de Reservas",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (reservas.isEmpty() && pendientes.isEmpty()) {
                item { EstadoVacioMisReservas() }
            }

            // Reservas creadas sin internet: aún no están en el servidor
            items(pendientes, key = { "pendiente-${it.id}" }) { pendiente ->
                TarjetaReservaPendiente(
                    pendiente = pendiente,
                    onDescartar = { viewModel.descartarPendiente(pendiente.id) },
                    onReintentar = { viewModel.reintentarPendiente(pendiente.id) }
                )
            }

            items(reservas, key = { it.id }) { reserva ->
                // Animacion: el color del estado cambia suavemente
                val colorEstado by animateColorAsState(
                    targetValue = colorDeEstado(reserva.estado),
                    animationSpec = tween(durationMillis = 600),
                    label = "colorEstado"
                )
                val seleccionada = reserva.id == reservaSeleccionadaId

                Card(
                    onClick = { reservaSeleccionadaId = reserva.id },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = if (seleccionada) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        // Franja lateral con el color del estado
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(colorEstado)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    reserva.espacio.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                EstadoPill(reserva.estado.displayName, colorEstado)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Solicitante: ${reserva.solicitanteNombre}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Curso: ${reserva.cursoGrupo}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Actividad: ${reserva.actividadEspecifica}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Fecha: ${reserva.fechaReserva} | ${reserva.horaInicio} - ${reserva.horaFin}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("Motivo: ${reserva.motivo}", style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        reservaSeleccionada?.let { selected ->
            // Animacion 2: el panel de opciones aparece desplegándose con fundido.
            key(selected.id) {
                AnimatedVisibility(
                    visibleState = remember { MutableTransitionState(false).apply { targetState = true } },
                    enter = expandVertically(animationSpec = tween(350)) + fadeIn(animationSpec = tween(350))
                ) {
                    // Panel tipo "hoja" con esquinas redondeadas y sombra
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 8.dp
                    ) {
                        // Panel con scroll para que los botones nunca queden fuera de pantalla
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {
                            Text(
                                "Opciones para la reserva: ${selected.id}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                if (selected.estado == EstadoReserva.PENDIENTE || selected.estado == EstadoReserva.APROBADA) {
                                    Button(
                                        onClick = { reservaACancelar = selected },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text("Cancelar")
                                    }
                                }

                                // Funciones nativas: solo para reservas aprobadas
                                if (selected.estado == EstadoReserva.APROBADA) {
                                    Button(
                                        onClick = { agendarEnCalendario(selected) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("Agendar")
                                    }

                                    Button(
                                        onClick = { pedirCamara() },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                    ) {
                                        Text("Cámara")
                                    }
                                }
                            }

                            // Aviso para que se entienda por qué no aparecen Agendar / Cámara
                            if (selected.estado == EstadoReserva.PENDIENTE) {
                                Text(
                                    text = "Las opciones Agendar y Cámara se habilitan cuando Inspectoría apruebe la reserva.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }

                            // Previsualización de la foto tomada
                            fotoEvidencia?.let { bitmap ->
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Evidencia capturada:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Evidencia de estado del espacio",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .padding(top = 8.dp)
                                )
                                TextButton(
                                    onClick = { viewModel.limpiarFotoEvidencia() },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Borrar foto", color = MaterialTheme.colorScheme.error)
                                }
                            }

                            if (selected.estado != EstadoReserva.PENDIENTE && selected.estado != EstadoReserva.APROBADA) {
                                Text(
                                    text = "Esta reserva se encuentra ${selected.estado.displayName.lowercase()} y no puede ser modificada.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = { reservaSeleccionadaId = null },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .align(Alignment.CenterHorizontally)
                            ) {
                                Text("Cerrar")
                            }
                        }
                    }
                }
            }
        }
    }

    // --- MODAL DE CONFIRMACIÓN DE CANCELACIÓN ---
    reservaACancelar?.let { reserva ->
        AlertDialog(
            onDismissRequest = { reservaACancelar = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Confirmar Cancelación") },
            text = { Text("¿Estás seguro de que deseas cancelar tu reserva para ${reserva.espacio.displayName} el día ${reserva.fechaReserva}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.actualizarEstado(reserva.id, EstadoReserva.CANCELADA)
                        reservaACancelar = null
                        reservaSeleccionadaId = null
                    }
                ) {
                    Text("Sí, cancelar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { reservaACancelar = null }) {
                    Text("Volver")
                }
            }
        )
    }
}

@Composable
private fun EstadoVacioMisReservas() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Icon(
                Icons.Default.EventAvailable,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "No hay reservas por ahora",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "Cuando se cree una solicitud, aparecerá aquí.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Reserva guardada en el teléfono porque no había internet.
 *  - EN_COLA: se enviará sola al volver la conexión (se puede descartar).
 *  - ERROR:   el servidor la rechazó; se muestra su mensaje y se puede reintentar o descartar.
 */
@Composable
private fun TarjetaReservaPendiente(
    pendiente: ReservaPendienteEntity,
    onDescartar: () -> Unit,
    onReintentar: () -> Unit
) {
    val conError = pendiente.estadoEnvio == EstadoEnvio.ERROR
    val color = if (conError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    val nombreEspacio = tipoEspacioDesdeNombre(pendiente.espacio)?.displayName ?: pendiente.espacio

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, color)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    nombreEspacio,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    if (conError) Icons.Default.ErrorOutline else Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    if (conError) "No se pudo enviar" else "Pendiente de envío",
                    style = MaterialTheme.typography.labelMedium,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Curso: ${pendiente.cursoGrupo}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Actividad: ${pendiente.actividadEspecifica}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Fecha: ${pendiente.fechaReserva} | ${pendiente.horaInicio} - ${pendiente.horaFin}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                if (conError) {
                    "El servidor la rechazó: ${pendiente.mensajeError.orEmpty()}"
                } else {
                    "Guardada en tu teléfono. Se enviará sola cuando vuelva internet."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (conError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (conError) {
                    TextButton(onClick = onReintentar) { Text("Reintentar") }
                }
                TextButton(onClick = onDescartar) {
                    Text("Descartar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
