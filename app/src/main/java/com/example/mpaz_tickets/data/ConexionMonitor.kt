package com.example.mpaz_tickets.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Dice si el teléfono tiene internet y avisa cuando aparece o desaparece. */
class ConexionMonitor(context: Context) {
    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun hayInternet(): Boolean {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /** Emite true/false cada vez que cambia la conexión (y el valor actual al empezar a observar). */
    fun observar(): Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(hayInternet()) }
            override fun onLost(network: Network) { trySend(hayInternet()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(hayInternet()) }
        }
        trySend(hayInternet())
        cm.registerNetworkCallback(
            NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
            callback
        )
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
