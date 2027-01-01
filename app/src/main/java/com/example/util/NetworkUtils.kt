package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

object NetworkUtils {

    private fun isUsableInternet(capabilities: NetworkCapabilities): Boolean {
        val hasTransport = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isCaptivePortal = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        // Do not strictly require NET_CAPABILITY_VALIDATED: some mobile carriers, VPNs,
        // Private DNS configurations, and emulators report unvalidated even with live internet.
        return hasInternet && hasTransport && !isCaptivePortal
    }

    /**
     * Returns true when the active default network has internet capability on a real
     * transport (Wi-Fi, Cellular, Ethernet, VPN, or Bluetooth) and is not a captive portal.
     */
    fun isConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return isUsableInternet(capabilities)
    }

    /**
     * Emits live connectivity updates strictly for the active default network.
     */
    fun observeIsConnected(context: Context): Flow<Boolean> = callbackFlow {
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

        trySend(isConnected(appContext))

        if (cm == null) {
            close()
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(isConnected(appContext))
            }

            override fun onLost(network: Network) {
                trySend(isConnected(appContext))
            }

            override fun onUnavailable() {
                trySend(false)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val active = if (network == cm.activeNetwork) {
                    isUsableInternet(networkCapabilities)
                } else {
                    isConnected(appContext)
                }
                trySend(active)
            }
        }

        // minSdk is 24, so registerDefaultNetworkCallback is always available and tracks
        // only the system's active default network instead of unrelated background interfaces.
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()
}
