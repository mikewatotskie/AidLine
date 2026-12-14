package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Monitors the active system default network using [ConnectivityManager.registerDefaultNetworkCallback].
 * Handles live online/offline transitions cleanly, including when Android's [onLost] callback fires
 * while [ConnectivityManager.getActiveNetwork] still briefly references the departing network.
 */
class NetworkStatusMonitor(context: Context) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun isCurrentlyOnline(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        return isNetworkOnline(activeNetwork)
    }

    private fun isNetworkOnline(network: Network): Boolean {
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return hasActiveInternet(capabilities)
    }

    private fun hasActiveInternet(capabilities: NetworkCapabilities): Boolean {
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    val isOnlineFlow: Flow<Boolean> = callbackFlow {
        trySend(isCurrentlyOnline())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = connectivityManager.getNetworkCapabilities(network)
                val online = caps?.let { hasActiveInternet(it) } ?: true
                trySend(online)
            }

            override fun onLost(network: Network) {
                // Critical: Android can invoke onLost() while activeNetwork still points to the
                // departing network for a brief window. Only report online if a DIFFERENT active
                // network currently has internet capability.
                val currentActive = connectivityManager.activeNetwork
                val online = if (currentActive == null || currentActive == network) {
                    false
                } else {
                    isNetworkOnline(currentActive)
                }
                trySend(online)
            }

            override fun onUnavailable() {
                trySend(false)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(hasActiveInternet(networkCapabilities))
            }

            override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                if (blocked) {
                    trySend(false)
                } else {
                    trySend(isNetworkOnline(network))
                }
            }
        }

        val registered = runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching {
                    connectivityManager.unregisterNetworkCallback(callback)
                }
            }
        }
    }.distinctUntilChanged()
}
