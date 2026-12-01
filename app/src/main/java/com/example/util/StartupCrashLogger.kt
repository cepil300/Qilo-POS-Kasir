package com.example.util

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StartupCrashLogger {
    private const val TAG = "QiloStartupLogger"
    private const val CRASH_LOG_FILE_NAME = "crash_log.txt"
    private const val MAX_LOG_BYTES = 256 * 1024L

    @Volatile
    private var isInstalled = false

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (isInstalled) return
        val appContext = try {
            context.applicationContext ?: context
        } catch (_: Exception) {
            context
        }
        synchronized(this) {
            if (isInstalled) return
            try {
                previousHandler = Thread.getDefaultUncaughtExceptionHandler()
                Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                    try {
                        writeCrashReport(
                            context = appContext,
                            tag = "UNCAUGHT_EXCEPTION[${thread.name}]",
                            throwable = throwable
                        )
                    } catch (_: Exception) {
                    } finally {
                        previousHandler?.uncaughtException(thread, throwable)
                    }
                }
                isInstalled = true
            } catch (e: Exception) {
                Log.e(TAG, "Gagal memasang global exception logger", e)
            }
        }
    }

    fun logException(context: Context?, tag: String, throwable: Throwable) {
        try {
            Log.e(TAG, "[$tag] ${throwable.message}", throwable)
            if (context != null) {
                writeCrashReport(context.applicationContext ?: context, tag, throwable)
            }
        } catch (_: Exception) {
        }
    }

    private fun resolveLogFile(context: Context): File? {
        return try {
            val dir = context.externalCacheDir ?: context.cacheDir ?: return null
            if (!dir.exists()) {
                dir.mkdirs()
            }
            File(dir, CRASH_LOG_FILE_NAME)
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCrashReport(context: Context, tag: String, throwable: Throwable) {
        val logFile = resolveLogFile(context) ?: return
        try {
            if (logFile.exists() && logFile.length() > MAX_LOG_BYTES) {
                logFile.writeText("")
            }
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            val stackTrace = Log.getStackTraceString(throwable)
            val entry = buildString {
                appendLine("=== $timestamp | $tag ===")
                appendLine("App: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                appendLine("Message: ${throwable.javaClass.name}: ${throwable.message.orEmpty()}")
                appendLine(stackTrace)
                appendLine()
            }
            logFile.appendText(entry)
        } catch (_: Exception) {
        }
    }
}
