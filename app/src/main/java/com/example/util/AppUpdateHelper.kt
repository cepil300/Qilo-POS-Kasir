package com.example.util

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val changelog: String,
    val apkDownloadUrl: String,
    val fileName: String
)

object AppUpdateHelper {
    private const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/cepil300/Qilo-POS-Kasir/releases/latest"

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(GITHUB_LATEST_RELEASE_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Qilo-POS-Kasir-Android/${BuildConfig.VERSION_NAME}")
            }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext Result.failure(
                    IllegalStateException("Belum ada rilis tersedia di repositori GitHub.")
                )
            }
            if (responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Gagal memeriksa pembaruan (HTTP $responseCode).")
                )
            }

            val bodyText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(bodyText)

            val rawTag = json.optString("tag_name", "").trim()
            if (rawTag.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Format tag rilis GitHub tidak valid.")
                )
            }

            val cleanRemoteVersion = rawTag.removePrefix("v").removePrefix("V").trim()
            if (!isNewerVersion(cleanRemoteVersion, currentVersion)) {
                return@withContext Result.success(null)
            }

            val changelog = json.optString("body", "").trim().ifBlank {
                "Pembaruan sistem dan peningkatan performa aplikasi."
            }

            var apkUrl = ""
            var apkFileName = "Qilo-POS-$cleanRemoteVersion.apk"
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "").trim()
                    val downloadUrl = asset.optString("browser_download_url", "").trim()
                    if (assetName.endsWith(".apk", ignoreCase = true) ||
                        downloadUrl.endsWith(".apk", ignoreCase = true)
                    ) {
                        apkUrl = downloadUrl
                        if (assetName.isNotBlank()) {
                            apkFileName = assetName
                        }
                        break
                    }
                }
            }

            if (apkUrl.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Versi $rawTag tersedia, tetapi file APK belum diunggah pada rilis GitHub.")
                )
            }

            Result.success(
                AppUpdateInfo(
                    versionName = cleanRemoteVersion,
                    tagName = rawTag,
                    changelog = changelog,
                    apkDownloadUrl = apkUrl,
                    fileName = apkFileName
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Tidak dapat terhubung ke GitHub. Periksa koneksi internet Anda (${e.localizedMessage ?: "error"})."
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseSemanticParts(remoteVersion)
        val currentParts = parseSemanticParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val remoteNum = remoteParts.getOrElse(i) { 0 }
            val currentNum = currentParts.getOrElse(i) { 0 }
            if (remoteNum > currentNum) return true
            if (remoteNum < currentNum) return false
        }
        return false
    }

    private fun parseSemanticParts(version: String): List<Int> {
        val cleaned = version
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return listOf(0)
        return cleaned.split('.').map { part ->
            part.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        }
    }

    fun downloadAndInstallApk(context: Context, apkUrl: String, fileName: String): Boolean {
        if (!canInstallPackages(context)) {
            openUnknownAppSourcesSettings(context)
            return false
        }

        val appContext = context.applicationContext
        val sanitizedName = fileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

        val downloadDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        downloadDir?.mkdirs()
        val destFile = downloadDir?.let { File(it, sanitizedName) }
        if (destFile != null && destFile.exists()) {
            destFile.delete()
        }

        val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle("Update Qilo POS")
            .setDescription("Mengunduh $sanitizedName")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setDestinationInExternalFilesDir(
                appContext,
                Environment.DIRECTORY_DOWNLOADS,
                sanitizedName
            )

        val downloadId = downloadManager.enqueue(request)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val completedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (completedId != downloadId) return

                try {
                    appContext.unregisterReceiver(this)
                } catch (_: Exception) {
                }

                val query = DownloadManager.Query().setFilterById(downloadId)
                downloadManager.query(query)?.use { cursor ->
                    if (!cursor.moveToFirst()) return
                    val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_FAILED
                    if (status != DownloadManager.STATUS_SUCCESSFUL) return

                    val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                    val localUriStr = if (localUriIdx >= 0) cursor.getString(localUriIdx) else null
                    val downloadedFile = localUriStr
                        ?.let { Uri.parse(it).path }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() }
                        ?: destFile?.takeIf { it.exists() }
                        ?: return

                    val contentUri = FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        downloadedFile
                    )

                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    appContext.startActivity(installIntent)
                }
            }
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
        return true
    }
}
