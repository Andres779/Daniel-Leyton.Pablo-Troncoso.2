package com.example.mpaz_tickets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mpaz_tickets.model.EstadoReserva
import com.example.mpaz_tickets.model.ReservaViewModel
import com.example.mpaz_tickets.model.TipoEspacio
import com.example.mpaz_tickets.model.espacioReservable
import com.example.mpaz_tickets.model.proximasReservasDe
import com.example.mpaz_tickets.ui.theme.ColorAprobada
import com.example.mpaz_tickets.ui.theme.ColorPendiente
import com.example.mpaz_tickets.ui.theme.ColorRechazada
import java.time.LocalDate

/** Color según el estado del espacio; lo usan el catálogo y el detalle. */
@Composable
fun colorEstadoEspacio(estado: String): Color = when (estado) {
    "Disponible" -> ColorAprobada
    "Ocupado" -> ColorPendiente
    "En Mantenimiento" -> MaterialTheme.colorScheme.secondary
    else -> ColorRechazada
}

/**
 * Segundo nivel de la navegación: Espacios → Detalle del espacio → Nueva reserva.
 * [onReservar] abre el formulario con este espacio ya elegido.
 */
@Composable
fun DetalleEspacioScreen(
    viewModel: ReservaViewModel,
    tipo: TipoEspacio,
    onReservar: () -> Unit
) {
    val espacios by viewModel.espaciosDetalle.collectAsState()
    val reservas by viewModel.reservas.collectAsState()
    val usuario by viewModel.usuarioActual.collectAsState()

    // Si el catálogo aún no cargó, se muestra lo que ya se sabe del tipo de espacio
    val espacio = espacios.firstOrNull { it.tipo == tipo }
    val estado = espacio?.estado ?: "Disponible"
    val capacidad = espacio?.capacidad ?: tipo.capacidadMaxima
    val descripcion = espacio?.descripcion.orEmpty()
    val ubicacion = espacio?.ubicacion.orEmpty()
    val colorEstado = colorEstadoEspacio(estado)
    val reservable = espacioReservable(estado)

    val proximas = remember(reservas, usuario, tipo) {
        proximasReservasDe(reservas, usuario?.id, tipo, LocalDate.now())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Ficha del espacio
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tipo.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        EstadoPill(estado, colorEstado)
                    }

                    if (descripcion.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            descripcion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Spacer(Modifier.height(12.dp))

                    if (ubicacion.isNotBlank()) {
                        FilaDato(Icons.Default.LocationOn, "Ubicación", ubicacion)
                        Spacer(Modifier.height(8.dp))
                    }
                    FilaDato(Icons.Default.Groups, "Capacidad máxima", "$capacidad personas")
                }
            }

            // ---- Reglas que aplican al reservar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Antes de reservar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("• Se reserva con al menos 24 horas de anticipación.", style = MaterialTheme.typography.bodyMedium)
                    Text("• No se pueden reservar los feriados.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Máximo $capacidad participantes en este espacio.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Inspectoría revisa y aprueba cada solicitud.", style = MaterialTheme.typography.bodyMedium)
                }
            }

            // ---- Reservas propias en este espacio
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tus próximas reservas aquí", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (proximas.isEmpty()) {
                        Text(
                            "Todavía no tienes reservas pendientes o aprobadas en este espacio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        proximas.forEach { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Default.EventAvailable,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("${r.fechaReserva} · ${r.horaInicio} - ${r.horaFin}", style = MaterialTheme.typography.bodyMedium)
                                }
                                EstadoPill(
                                    r.estado.displayName,
                                    if (r.estado == EstadoReserva.APROBADA) ColorAprobada else ColorPendiente
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---- Acción principal siempre visible
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (!reservable) {
                Text(
                    "Este espacio está $estado y no se puede reservar por ahora.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = onReservar,
                enabled = reservable,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Reservar este espacio")
            }
        }
    }
}

@Composable
private fun FilaDato(icono: androidx.compose.ui.graphics.vector.ImageVector, titulo: String, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = titulo, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
