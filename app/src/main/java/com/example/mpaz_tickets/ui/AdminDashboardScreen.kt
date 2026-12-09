package com.example.mpaz_tickets.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mpaz_tickets.model.EstadoReserva
import com.example.mpaz_tickets.model.RolUsuario
import com.example.mpaz_tickets.model.ReservaViewModel
import com.example.mpaz_tickets.model.transicionesPermitidas
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun AdminDashboardScreen(
    viewModel: ReservaViewModel,
    onBloquearEspacio: () -> Unit = {}
) {
    val reservas by viewModel.reservas.collectAsState()
    val usuarios by viewModel.usuarios.collectAsState()
    val fotoEvidencia by viewModel.fotoEvidencia.collectAsState() // Observamos la foto
    val context = LocalContext.current // Necesario para los Toast

    var mostrarDialogoCrear by remember { mutableStateOf(false) }
    var pestañaSeleccionada by remember { mutableStateOf(0) } // 0: Reservas, 1: Usuarios

    // Estados para los modales de confirmación
    var reservaParaCambioEstado by remember { mutableStateOf<Pair<String, EstadoReserva>?>(null) }
    var usuarioAEliminar by remember { mutableStateOf<String?>(null) }

    // 1. Lanzador para la cámara nativa del administrador
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        viewModel.guardarFotoEvidencia(bitmap)
    }

    // 2. Lanzador para pedir permisos de cámara en tiempo de ejecución, esto es para que no se nos cierre la aplicacion al intentar abrir la camara sin permisos
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            try {
                cameraLauncher.launch(null)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "No se encontró aplicación de cámara", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }
    }

    if (mostrarDialogoCrear) {
        DialogoCrearUsuario(viewModel) { mostrarDialogoCrear = false }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Panel Inspectoría",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onBloquearEspacio) {
                Icon(
                    Icons.Default.Block,
                    contentDescription = "Bloquear espacio",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = { mostrarDialogoCrear = true },
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Usuario")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TabRow(
            selectedTabIndex = pestañaSeleccionada,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = pestañaSeleccionada == 0,
                onClick = { pestañaSeleccionada = 0 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = { Text("Reservas", fontWeight = if (pestañaSeleccionada == 0) FontWeight.Bold else FontWeight.Normal) }
            )
            Tab(
                selected = pestañaSeleccionada == 1,
                onClick = { pestañaSeleccionada = 1 },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = { Text("Usuarios", fontWeight = if (pestañaSeleccionada == 1) FontWeight.Bold else FontWeight.Normal) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (pestañaSeleccionada == 0) {
            // VISTA DE RESERVAS

            // Si el admin tomó una foto, mostramos la previsualización arriba de la lista
            fotoEvidencia?.let { bitmap ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Evidencia capturada en auditoría:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Evidencia de estado del espacio",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .padding(vertical = 8.dp)
                        )
                        TextButton(onClick = { viewModel.limpiarFotoEvidencia() }) {
                            Text("Limpiar evidencia", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (reservas.isEmpty()) {
                    item {
                        EstadoVacioAdmin(
                            titulo = "No hay reservas registradas",
                            mensaje = "Las solicitudes del colegio aparecerán aquí."
                        )
                    }
                }

                items(reservas) { reserva ->
                    var menuExpandido by remember { mutableStateOf(false) }
                    val colorEstado = colorDeEstado(reserva.estado)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            reserva.id,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            reserva.solicitanteNombre,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Solo se ofrecen los cambios válidos desde el estado actual.
                                    // Si es un estado final, la pastilla no es tocable y no lleva flecha.
                                    val opcionesEstado = reserva.estado.transicionesPermitidas()
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .then(
                                                    if (opcionesEstado.isNotEmpty()) Modifier.clickable { menuExpandido = true }
                                                    else Modifier
                                                ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            EstadoPill(reserva.estado.displayName, colorEstado)
                                            if (opcionesEstado.isNotEmpty()) {
                                                Icon(
                                                    Icons.Default.ArrowDropDown,
                                                    contentDescription = "Cambiar estado",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        DropdownMenu(expanded = menuExpandido, onDismissRequest = { menuExpandido = false }) {
                                            opcionesEstado.forEach { estado ->
                                                DropdownMenuItem(
                                                    text = { Text(estado.displayName) },
                                                    onClick = {
                                                        reservaParaCambioEstado = Pair(reserva.id, estado)
                                                        menuExpandido = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Espacio: ${reserva.espacio.displayName}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("Curso: ${reserva.cursoGrupo}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Actividad: ${reserva.actividadEspecifica}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Fecha: ${reserva.fechaReserva} | Horario: ${reserva.horaInicio} - ${reserva.horaFin}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text("Motivo: ${reserva.motivo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                // Botón nativo: pide permisos primero
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tomar evidencia")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // VISTA DE USUARIOS
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(usuarios) { usuario ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar con la inicial del nombre
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        usuario.nombre.firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(usuario.correo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        usuario.rol.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            FilledTonalButton(
                                onClick = { usuarioAEliminar = usuario.id },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            ) {
                                Text("Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal de Confirmación o Justificación para Cambiar Estado de Reserva
    reservaParaCambioEstado?.let { (idReserva, nuevoEstado) ->
        var justificacion by remember { mutableStateOf("") }
        val requiereJustificacion = nuevoEstado == EstadoReserva.RECHAZADA || nuevoEstado == EstadoReserva.CANCELADA

        AlertDialog(
            onDismissRequest = { reservaParaCambioEstado = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text(if (requiereJustificacion) "Justificar ${nuevoEstado.displayName}" else "Confirmar Acción") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Estás seguro de cambiar el estado de la reserva $idReserva a ${nuevoEstado.displayName}?")

                    if (requiereJustificacion) {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = justificacion,
                            onValueChange = { justificacion = it },
                            label = { Text("Motivo / Justificación obligatoria") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.actualizarEstado(idReserva, nuevoEstado, justificacion)
                        reservaParaCambioEstado = null
                    },
                    enabled = !requiereJustificacion || justificacion.isNotBlank()
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { reservaParaCambioEstado = null }) { Text("Cancelar") }
            }
        )
    }

    // Modal de Confirmación para Eliminar Usuario
    usuarioAEliminar?.let { idUsuario ->
        AlertDialog(
            onDismissRequest = { usuarioAEliminar = null },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Eliminar Usuario") },
            text = { Text("¿Estás seguro de que deseas eliminar a este usuario del sistema? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.eliminarUsuario(idUsuario)
                        usuarioAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { usuarioAEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoCrearUsuario(viewModel: ReservaViewModel, onDismiss: () -> Unit) {
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("@colegiomarcelapaz.cl") }
    var contrasenia by remember { mutableStateOf("") }
    var rolSeleccionado by remember { mutableStateOf(RolUsuario.AUTORIZADO) }
    var expandedRol by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf("") }

    val formaCampo = RoundedCornerShape(14.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Nuevo Usuario Institucional") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nombre, onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    shape = formaCampo, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = correo, onValueChange = { correo = it },
                    label = { Text("Correo") },
                    shape = formaCampo, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contrasenia, onValueChange = { contrasenia = it },
                    label = { Text("Contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    shape = formaCampo, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(expanded = expandedRol, onExpandedChange = { expandedRol = it }) {
                    OutlinedTextField(
                        value = rolSeleccionado.displayName, onValueChange = {}, readOnly = true,
                        label = { Text("Rol") }, shape = formaCampo,
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedRol) }
                    )
                    ExposedDropdownMenu(expanded = expandedRol, onDismissRequest = { expandedRol = false }) {
                        RolUsuario.values().forEach { rol ->
                            DropdownMenuItem(text = { Text(rol.displayName) }, onClick = { rolSeleccionado = rol; expandedRol = false })
                        }
                    }
                }
                if (mensajeError.isNotEmpty()) Text(mensajeError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                viewModel.crearUsuario(nombre, correo, rolSeleccionado, contrasenia) { resultado ->
                    if (resultado == "Éxito") onDismiss() else mensajeError = resultado
                }
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun EstadoVacioAdmin(titulo: String, mensaje: String) {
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
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}