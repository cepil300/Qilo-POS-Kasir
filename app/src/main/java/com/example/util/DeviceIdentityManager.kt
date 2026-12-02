package com.example.util

import android.content.Context
import java.util.UUID

object DeviceIdentityManager {
    private const val PREFS_NAME = "qilo_device_identity"
    private const val KEY_DEVICE_ID = "device_id"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cachedDeviceId: String? = null

    private val testFallbackDeviceId: String by lazy { UUID.randomUUID().toString() }

    fun initialize(context: Context): String {
        return try {
            appContext = context.applicationContext ?: context
            getOrCreateDeviceId(appContext)
        } catch (e: Exception) {
            StartupCrashLogger.logException(context, "DeviceIdentityInitialize", e)
            cachedDeviceId?.takeIf { it.isNotBlank() } ?: testFallbackDeviceId.also {
                cachedDeviceId = it
            }
        }
    }

    fun getAppContextOrNull(): Context? = appContext

    fun getOrCreateDeviceId(context: Context? = appContext): String {
        cachedDeviceId?.takeIf { it.isNotBlank() }?.let { return it }

        val targetContext = try {
            context?.applicationContext ?: context ?: appContext
        } catch (_: Exception) {
            appContext
        }
        if (targetContext == null) {
            return testFallbackDeviceId
        }

        return try {
            synchronized(this) {
                cachedDeviceId?.takeIf { it.isNotBlank() }?.let { return@synchronized it }
                val prefs = targetContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val existing = prefs.getString(KEY_DEVICE_ID, null)?.trim().orEmpty()
                val resolved = if (existing.isNotBlank()) {
                    existing
                } else {
                    UUID.randomUUID().toString().also { newId ->
                        prefs.edit().putString(KEY_DEVICE_ID, newId).apply()
                    }
                }
                cachedDeviceId = resolved
                resolved
            }
        } catch (e: Exception) {
            StartupCrashLogger.logException(targetContext, "DeviceIdentityReadWrite", e)
            cachedDeviceId?.takeIf { it.isNotBlank() } ?: testFallbackDeviceId.also {
                cachedDeviceId = it
            }
        }
    }
}
