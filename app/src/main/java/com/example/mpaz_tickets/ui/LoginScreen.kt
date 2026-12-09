package com.example.mpaz_tickets.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.mpaz_tickets.R
import com.example.mpaz_tickets.Screen
import com.example.mpaz_tickets.model.ReservaViewModel

@Composable
fun LoginScreen(viewModel: ReservaViewModel, navController: NavController) {
    // Los campos ahora inician vacíos
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasenia by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    var mensajeError by rememberSaveable { mutableStateOf("Credenciales incorrectas") }
    var cargando by remember { mutableStateOf(false) }
    var verContrasenia by rememberSaveable { mutableStateOf(false) }

    // Degradado de marca: verde azulado -> azul marino
    val oscuro = isSystemInDarkTheme()
    val colorArriba = if (oscuro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
    val colorAbajo = if (oscuro) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colorArriba, colorAbajo)))
    ) {
        // ---------- Parte superior: logo y títulos ----------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // El logo tiene fondo blanco: va en una tarjeta blanca redondeada
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.size(128.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_mejorado),
                    contentDescription = "Logo Escritora Marcela Paz",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "MPAZ Reservas",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Gestión de espacios institucionales",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }

        // ---------- Parte inferior: formulario ----------
        Surface(
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Text(
                    "Inicia sesión",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it; error = false },
                    label = { Text("Correo Institucional") },
                    placeholder = { Text("ejemplo@colegiomarcelapaz.cl") }, // texto de ayuda
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    isError = error
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = contrasenia,
                    onValueChange = { contrasenia = it; error = false },
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { verContrasenia = !verContrasenia }) {
                            Icon(
                                imageVector = if (verContrasenia) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (verContrasenia) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = if (verContrasenia) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    isError = error
                )

                if (error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        mensajeError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        cargando = true
                        viewModel.iniciarSesion(correo, contrasenia) { mensaje ->
                            cargando = false
                            if (mensaje == null) {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                }
                            } else {
                                mensajeError = mensaje
                                error = true
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    // Evita que el usuario haga clic si los campos están vacíos
                    enabled = correo.isNotBlank() && contrasenia.isNotBlank() && !cargando
                ) {
                    Text(if (cargando) "Ingresando..." else "Iniciar Sesión", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}