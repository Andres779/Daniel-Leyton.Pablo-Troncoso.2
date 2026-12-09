package com.example.mpaz_tickets.data

import android.content.Context
import com.example.mpaz_tickets.model.RolUsuario
import com.example.mpaz_tickets.model.Usuario

/**
 * Guarda quién tiene la sesión abierta para que la app abra directo en Inicio, con o sin internet.
 * Solo se guardan id, nombre, correo y rol. La contraseña NUNCA se guarda en el teléfono.
 */
class SesionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    fun guardar(usuario: Usuario) {
        prefs.edit()
            .putString(K_ID, usuario.id)
            .putString(K_NOMBRE, usuario.nombre)
            .putString(K_CORREO, usuario.correo)
            .putString(K_ROL, usuario.rol.name)
            .apply()
    }

    fun leer(): Usuario? {
        val id = prefs.getString(K_ID, null) ?: return null
        val nombre = prefs.getString(K_NOMBRE, null) ?: return null
        val correo = prefs.getString(K_CORREO, null) ?: return null
        val rol = RolUsuario.entries.firstOrNull { it.name == prefs.getString(K_ROL, null) } ?: return null
        return Usuario(id = id, nombre = nombre, correo = correo, contrasenia = "", rol = rol)
    }

    fun borrar() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val K_ID = "id"
        const val K_NOMBRE = "nombre"
        const val K_CORREO = "correo"
        const val K_ROL = "rol"
    }
}
