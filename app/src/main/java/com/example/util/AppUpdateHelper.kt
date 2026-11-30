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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val fileName: String,
    val releasePageUrl: String = "",
    val isMandatory: Boolean = false,
    val minRequiredVersion: String? = null
)

data class AppUpdateDialogState(
    val updateInfo: AppUpdateInfo? = null,
    val isPromptVisible: Boolean = false,
    val isCheckingManual: Boolean = false,
    val isCheckingMandatoryRecheck: Boolean = false,
    val isDownloadStarted: Boolean = false,
    val inlineNotice: String? = null
)

sealed class AppUpdateStartResult {
    data class DownloadStarted(val message: String, val isMandatory: Boolean) : AppUpdateStartResult()
    data class PermissionRequired(val message: String) : AppUpdateStartResult()
    data class FallbackBrowserOpened(val message: String) : AppUpdateStartResult()
    data class Failed(val message: String) : AppUpdateStartResult()
}

object AppUpdateCoordinator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AppUpdateDialogState())
    val state: StateFlow<AppUpdateDialogState> = _state.asStateFlow()

    private var isBackgroundCheckRunning = false
    private var lastBackgroundCheckAtMs = 0L
    private var dismissedOptionalTag: String? = null

    fun checkOnAppOpen(force: Boolean = false) {
        val currentState = _state.value
        if (currentState.updateInfo?.isMandatory == true && currentState.isPromptVisible) {
            return
        }
        val now = System.currentTimeMillis()
        if (!force && now - lastBackgroundCheckAtMs < 15_000L) {
            return
        }
        if (isBackgroundCheckRunning) return
        isBackgroundCheckRunning = true
        lastBackgroundCheckAtMs = now

        scope.launch {
            try {
                val result = AppUpdateHelper.checkLatestRelease(BuildConfig.VERSION_NAME)
                val update = result.getOrNull() ?: return@launch
                val shouldShow = update.isMandatory || dismissedOptionalTag != update.tagName
                if (shouldShow) {
                    _state.update {
                        it.copy(
                            updateInfo = update,
                            isPromptVisible = true,
                            isDownloadStarted = false,
                            inlineNotice = null
                        )
                    }
                } else {
                    _state.update { it.copy(updateInfo = update) }
                }
            } finally {
                isBackgroundCheckRunning = false
            }
        }
    }

    suspend fun checkManually(): Result<AppUpdateInfo?> {
        _state.update { it.copy(isCheckingManual = true) }
        val result = AppUpdateHelper.checkLatestRelease(BuildConfig.VERSION_NAME)
        result.onSuccess { update ->
            if (update != null) {
                _state.update {
                    it.copy(
                        updateInfo = update,
                        isPromptVisible = true,
                        isCheckingManual = false,
                        isDownloadStarted = false,
                        inlineNotice = null
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        updateInfo = null,
                        isPromptVisible = false,
                        isCheckingManual = false,
                        inlineNotice = null
                    )
                }
            }
        }.onFailure {
            _state.update { it.copy(isCheckingManual = false) }
        }
        return result
    }

    fun recheckMandatoryUpdate() {
        if (_state.value.isCheckingMandatoryRecheck) return
        scope.launch {
            _state.update { it.copy(isCheckingMandatoryRecheck = true, inlineNotice = null) }
            val result = AppUpdateHelper.checkLatestRelease(BuildConfig.VERSION_NAME)
            result.onSuccess { update ->
                if (update == null) {
                    _state.update {
                        it.copy(
                            updateInfo = null,
                            isPromptVisible = false,
                            isCheckingMandatoryRecheck = false,
                            inlineNotice = null
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            updateInfo = update,
                            isPromptVisible = true,
                            isCheckingMandatoryRecheck = false,
                            inlineNotice = if (update.isMandatory) {
                                "Pembaruan wajib ${update.tagName} masih diperlukan sebelum aplikasi dapat digunakan."
                            } else {
                                null
                            }
                        )
                    }
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isCheckingMandatoryRecheck = false,
                        inlineNotice = err.message ?: "Gagal memeriksa pembaruan. Periksa koneksi internet Anda."
                    )
                }
            }
        }
    }

    fun dismissOptionalUpdate() {
        val current = _state.value
        val update = current.updateInfo
        if (update?.isMandatory == true) return
        if (update != null) {
            dismissedOptionalTag = update.tagName
        }
        _state.update {
            it.copy(
                isPromptVisible = false,
                inlineNotice = null
            )
        }
    }

    fun startUpdate(context: Context): AppUpdateStartResult {
        val update = _state.value.updateInfo
            ?: return AppUpdateStartResult.Failed("Data pembaruan tidak ditemukan.")

        if (update.apkDownloadUrl.isBlank()) {
            return if (update.releasePageUrl.isNotBlank() &&
                AppUpdateHelper.openReleasePage(context, update.releasePageUrl)
            ) {
                val msg = "Membuka halaman rilis GitHub untuk mengunduh ${update.tagName}."
                _state.update {
                    it.copy(
                        isPromptVisible = update.isMandatory,
                        inlineNotice = if (update.isMandatory) msg else null
                    )
                }
                AppUpdateStartResult.FallbackBrowserOpened(msg)
            } else {
                val msg = "File APK untuk versi ${update.tagName} belum tersedia."
                _state.update { it.copy(inlineNotice = msg) }
                AppUpdateStartResult.Failed(msg)
            }
        }

        val started = AppUpdateHelper.downloadAndInstallApk(
            context = context,
            apkUrl = update.apkDownloadUrl,
            fileName = update.fileName
        )

        return if (started) {
            val msg = if (update.isMandatory) {
                "Mengunduh pembaruan wajib ${update.tagName}. Setelah selesai, pasang APK untuk melanjutkan penggunaan aplikasi."
            } else {
                "Mengunduh pembaruan ${update.tagName}. Progres tampil di bilah notifikasi."
            }
            _state.update {
                it.copy(
                    isPromptVisible = update.isMandatory,
                    isDownloadStarted = true,
                    inlineNotice = if (update.isMandatory) msg else null
                )
            }
            AppUpdateStartResult.DownloadStarted(msg, update.isMandatory)
        } else {
            val msg = "Izinkan instalasi dari sumber ini di Pengaturan, lalu ketuk Update Sekarang lagi."
            _state.update {
                it.copy(
                    isPromptVisible = true,
                    inlineNotice = msg
                )
            }
            AppUpdateStartResult.PermissionRequired(msg)
        }
    }
}

object AppUpdateHelper {
    private const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/cepil300/Qilo-POS-Kasir/releases/latest"

    private val MANDATORY_FLAG_REGEX = Regex(
        """(?i)(?:\[(?:WAJIB_UPDATE|FORCE_UPDATE)]|#(WAJIB_UPDATE|FORCE_UPDATE)\b|(?:WAJIB_UPDATE|FORCE_UPDATE)\s*[:=]\s*true\b)"""
    )
    private val MIN_VERSION_REGEX = Regex(
        """(?i)\[?\bMIN_VERSION\s*[:=]\s*v?([0-9]+(?:\.[0-9]+)*)\]?"""
    )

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

            val releaseName = json.optString("name", "").trim()
            val rawBody = json.optString("body", "").trim()
            val htmlUrl = json.optString("html_url", "").trim()
            val combinedMetaText = "$releaseName\n$rawBody"

            val hasMandatoryFlag = MANDATORY_FLAG_REGEX.containsMatchIn(combinedMetaText)
            val minVersionMatch = MIN_VERSION_REGEX.find(combinedMetaText)
            val minRequiredVersion = minVersionMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
            val requiresMinVersionUpdate = minRequiredVersion != null && isNewerVersion(minRequiredVersion, currentVersion)
            val isMandatory = hasMandatoryFlag || requiresMinVersionUpdate

            val cleanedChangelog = rawBody
                .replace(MANDATORY_FLAG_REGEX, "")
                .replace(MIN_VERSION_REGEX, "")
                .lines()
                .map { it.trimEnd() }
                .dropWhile { it.isBlank() }
                .dropLastWhile { it.isBlank() }
                .joinToString("\n")
                .ifBlank {
                    if (isMandatory) {
                        "Pembaruan penting wajib dipasang untuk keamanan dan kelancaran operasional kasir."
                    } else {
                        "Pembaruan sistem dan peningkatan performa aplikasi."
                    }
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

            if (apkUrl.isBlank() && !isMandatory) {
                return@withContext Result.failure(
                    IllegalStateException("Versi $rawTag tersedia, tetapi file APK belum diunggah pada rilis GitHub.")
                )
            }

            Result.success(
                AppUpdateInfo(
                    versionName = cleanRemoteVersion,
                    tagName = rawTag,
                    changelog = cleanedChangelog,
                    apkDownloadUrl = apkUrl,
                    fileName = apkFileName,
                    releasePageUrl = htmlUrl,
                    isMandatory = isMandatory,
                    minRequiredVersion = minRequiredVersion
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

    fun openReleasePage(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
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
