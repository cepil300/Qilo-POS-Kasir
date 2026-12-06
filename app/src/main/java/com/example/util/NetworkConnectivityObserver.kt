package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

object NetworkConnectivityObserver {

    private val lock = Any()
    private var registeredCallback: ConnectivityManager.NetworkCallback? = null
    private var registeredCm: ConnectivityManager? = null
    private val _isOnlineFlow = MutableStateFlow(false)
    val isOnlineFlow: StateFlow<Boolean> = _isOnlineFlow.asStateFlow()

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

    fun start(context: Context) {
        val appContext = context.applicationContext ?: context
        synchronized(lock) {
            _isOnlineFlow.value = isOnline(appContext)
            if (registeredCallback != null) return
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return

            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnlineFlow.value = isOnline(appContext)
                }

                override fun onLost(network: Network) {
                    _isOnlineFlow.value = isOnline(appContext)
                }

                override fun onUnavailable() {
                    _isOnlineFlow.value = false
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    val isNetworkValid = hasValidatedInternet(
                        hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                        hasValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    )
                    _isOnlineFlow.value = isNetworkValid || isOnline(appContext)
                }
            }

            val registered = try {
                cm.registerDefaultNetworkCallback(callback)
                true
            } catch (_: Throwable) {
                false
            }
            if (registered) {
                registeredCallback = callback
                registeredCm = cm
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            val callback = registeredCallback
            val cm = registeredCm
            registeredCallback = null
            registeredCm = null
            if (callback != null && cm != null) {
                try {
                    cm.unregisterNetworkCallback(callback)
                } catch (_: Throwable) {
                    // Already unregistered or system unavailable
                }
            }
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
    val appContext = context.applicationContext ?: context
    LaunchedEffect(appContext) {
        NetworkConnectivityObserver.start(appContext)
    }
    val isOnline by NetworkConnectivityObserver.isOnlineFlow.collectAsStateWithLifecycle()
    return isOnline
}
