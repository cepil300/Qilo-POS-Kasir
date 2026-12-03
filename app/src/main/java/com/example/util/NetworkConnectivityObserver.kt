package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

object NetworkConnectivityObserver {

    internal fun hasValidatedInternet(hasInternet: Boolean, hasValidated: Boolean): Boolean {
        return hasInternet && hasValidated
    }

    fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(network) ?: return false
            hasValidatedInternet(
                hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                hasValidated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            )
        } catch (_: Throwable) {
            false
        }
    }

    fun observeIsOnline(context: Context): Flow<Boolean> {
        val appContext = context.applicationContext ?: context
        return callbackFlow {
            trySend(isOnline(appContext))
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm == null) {
                awaitClose {}
                return@callbackFlow
            }

            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(isOnline(appContext))
                }

                override fun onLost(network: Network) {
                    trySend(isOnline(appContext))
                }

                override fun onUnavailable() {
                    trySend(false)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    val isNetworkValid = hasValidatedInternet(
                        hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                        hasValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    )
                    trySend(isNetworkValid || isOnline(appContext))
                }
            }

            val registered = try {
                cm.registerDefaultNetworkCallback(callback)
                true
            } catch (_: Throwable) {
                false
            }

            awaitClose {
                if (registered) {
                    try {
                        cm.unregisterNetworkCallback(callback)
                    } catch (_: Throwable) {
                        // Already unregistered or system unavailable
                    }
                }
            }
        }.distinctUntilChanged()
    }
}

@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val initialOnline = remember(context) { NetworkConnectivityObserver.isOnline(context) }
    val onlineFlow = remember(context) { NetworkConnectivityObserver.observeIsOnline(context) }
    val isOnline by onlineFlow.collectAsStateWithLifecycle(initialValue = initialOnline)
    return isOnline
}
