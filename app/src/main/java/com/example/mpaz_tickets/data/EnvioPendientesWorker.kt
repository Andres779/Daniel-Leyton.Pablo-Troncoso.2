package com.example.mpaz_tickets.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.mpaz_tickets.MpazApp
import java.util.concurrent.TimeUnit

/**
 * Envía las reservas guardadas sin conexión. Android lo ejecuta solo cuando vuelve internet,
 * incluso si la app está cerrada.
 */
class EnvioPendientesWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as MpazApp).repository
        return if (repo.enviarPendientes().hayQueReintentar) Result.retry() else Result.success()
    }

    companion object {
        private const val NOMBRE = "envio_reservas_pendientes"

        /** Programa un envío para cuando haya internet. Llamarlo varias veces no duplica el trabajo. */
        fun programar(context: Context) {
            val pedido = OneTimeWorkRequestBuilder<EnvioPendientesWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(NOMBRE, ExistingWorkPolicy.KEEP, pedido)
        }
    }
}
