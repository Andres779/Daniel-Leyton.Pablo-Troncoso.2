package com.example.mpaz_tickets

import android.app.Application
import androidx.room.Room
import com.example.mpaz_tickets.data.AppDatabase
import com.example.mpaz_tickets.data.ConexionMonitor
import com.example.mpaz_tickets.data.EnvioPendientesWorker
import com.example.mpaz_tickets.data.ReservasRepository
import com.example.mpaz_tickets.data.SesionStore
import com.example.mpaz_tickets.network.RetrofitClient

    //Crea UNA sola base de datos y UN solo repositorio para toda la app.
class MpazApp : Application() {

    val db: AppDatabase by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "reservas.db")
            .addMigrations(AppDatabase.MIGRACION_4_5)
            .fallbackToDestructiveMigration() // solo si viene de una versión anterior a la 4
            .build()
    }

    val conexion: ConexionMonitor by lazy { ConexionMonitor(this) }
    val sesion: SesionStore by lazy { SesionStore(this) }

    val repository: ReservasRepository by lazy {
        ReservasRepository(RetrofitClient.api, db, conexion) { EnvioPendientesWorker.programar(this) }
    }
}
