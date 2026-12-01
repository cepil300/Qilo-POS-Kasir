package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlin.coroutines.coroutineContext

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
    val isDownloading: Boolean = false,
    val downloadProgress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val downloadError: String? = null,
    val pendingApkPath: String? = null,
    val isWaitingInstallPermission: Boolean = false,
    val inlineNotice: String? = null
)

sealed class AppUpdateStartResult {
    data class DownloadStarted(val message: String, val isMandatory: Boolean) : AppUpdateStartResult()
    data class PermissionRequired(val message: String) : AppUpdateStartResult()
    data class Failed(val message: String) : AppUpdateStartResult()
}

object AppUpdateCoordinator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AppUpdateDialogState())
    val state: StateFlow<AppUpdateDialogState> = _state.asStateFlow()

    private var isBackgroundCheckRunning = false
    private var lastBackgroundCheckAtMs = 0L
    private var dismissedOptionalTag: String? = null
    private var activeDownloadJob: Job? = null

    fun checkOnAppOpen(force: Boolean = false) {
        try {
            val currentState = _state.value
            if (currentState.isDownloading ||
                currentState.isWaitingInstallPermission ||
                currentState.downloadError != null ||
                (currentState.updateInfo?.isMandatory == true && currentState.isPromptVisible)
            ) {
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
                    val latestState = _state.value
                    if (latestState.isDownloading || latestState.isWaitingInstallPermission) {
                        return@launch
                    }
                    val shouldShow = update.isMandatory || dismissedOptionalTag != update.tagName
                    if (shouldShow) {
                        _state.update {
                            it.copy(
                                updateInfo = update,
                                isPromptVisible = true,
                                isDownloadStarted = false,
                                downloadError = null,
                                inlineNotice = null
                            )
                        }
                    } else {
                        _state.update { it.copy(updateInfo = update) }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                } finally {
                    isBackgroundCheckRunning = false
                }
            }
        } catch (_: Exception) {
            isBackgroundCheckRunning = false
        }
    }

    suspend fun checkManually(): Result<AppUpdateInfo?> {
        if (_state.value.isDownloading) {
            return Result.success(_state.value.updateInfo)
        }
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
                        downloadError = null,
                        isWaitingInstallPermission = false,
                        inlineNotice = null
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        updateInfo = null,
                        isPromptVisible = false,
                        isCheckingManual = false,
                        downloadError = null,
                        isWaitingInstallPermission = false,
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
        if (_state.value.isCheckingMandatoryRecheck || _state.value.isDownloading) return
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
                            downloadError = null,
                            isWaitingInstallPermission = false,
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
        if (current.isDownloading) return
        val update = current.updateInfo
        if (update?.isMandatory == true) return
        if (update != null) {
            dismissedOptionalTag = update.tagName
        }
        _state.update {
            it.copy(
                isPromptVisible = false,
                downloadError = null,
                isWaitingInstallPermission = false,
                inlineNotice = null
            )
        }
    }

    fun dismissDownloadError() {
        val current = _state.value
        val isMandatory = current.updateInfo?.isMandatory == true
        _state.update {
            it.copy(
                downloadError = null,
                isDownloading = false,
                isPromptVisible = isMandatory
            )
        }
    }

    fun startUpdate(context: Context): AppUpdateStartResult {
        val current = _state.value
        val update = current.updateInfo
            ?: return AppUpdateStartResult.Failed("Data pembaruan tidak ditemukan.")

        if (current.isDownloading && activeDownloadJob?.isActive == true) {
            return AppUpdateStartResult.DownloadStarted(
                message = "Pengunduhan ${update.tagName} sedang berlangsung.",
                isMandatory = update.isMandatory
            )
        }

        if (update.apkDownloadUrl.isBlank()) {
            val msg = "File APK untuk versi ${update.tagName} belum tersedia di rilis GitHub."
            _state.update {
                it.copy(
                    isPromptVisible = true,
                    isDownloading = false,
                    downloadError = msg,
                    inlineNotice = null
                )
            }
            return AppUpdateStartResult.Failed(msg)
        }

        val appContext = context.applicationContext
        _state.update {
            it.copy(
                isPromptVisible = true,
                isDownloadStarted = true,
                isDownloading = true,
                downloadProgress = 0,
                downloadedBytes = 0L,
                totalBytes = -1L,
                downloadError = null,
                pendingApkPath = null,
                isWaitingInstallPermission = false,
                inlineNotice = null
            )
        }

        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            var lastReportedPercent = -1
            var lastReportedAtMs = 0L

            val downloadResult = AppUpdateHelper.downloadApkToCache(
                context = appContext,
                apkUrl = update.apkDownloadUrl,
                onProgress = { downloadedBytes, totalBytes, percent ->
                    val now = System.currentTimeMillis()
                    val shouldEmit = percent != lastReportedPercent ||
                        (now - lastReportedAtMs >= 120L) ||
                        (totalBytes > 0L && downloadedBytes >= totalBytes)
                    if (shouldEmit) {
                        lastReportedPercent = percent
                        lastReportedAtMs = now
                        _state.update { state ->
                            if (!state.isDownloading) state
                            else state.copy(
                                downloadProgress = percent,
                                downloadedBytes = downloadedBytes,
                                totalBytes = totalBytes
                            )
                        }
                    }
                }
            )

            downloadResult.onSuccess { apkFile ->
                val finalSize = apkFile.length()
                _state.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 100,
                        downloadedBytes = finalSize,
                        totalBytes = maxOf(it.totalBytes, finalSize),
                        pendingApkPath = apkFile.absolutePath,
                        downloadError = null
                    )
                }

                if (AppUpdateHelper.canInstallPackages(appContext)) {
                    launchInstallerForFile(context, apkFile, update.isMandatory)
                } else {
                    _state.update {
                        it.copy(
                            isPromptVisible = true,
                            isWaitingInstallPermission = true,
                            inlineNotice = "Izinkan Qilo POS untuk memasang aplikasi, lalu kembali ke aplikasi agar instalasi berjalan otomatis."
                        )
                    }
                    AppUpdateHelper.openUnknownAppSourcesSettings(context)
                }
            }.onFailure { err ->
                if (err is CancellationException) return@onFailure
                _state.update {
                    it.copy(
                        isPromptVisible = true,
                        isDownloading = false,
                        downloadProgress = 0,
                        downloadedBytes = 0L,
                        totalBytes = -1L,
                        downloadError = err.message
                            ?: "Gagal mengunduh file pembaruan. Periksa koneksi internet Anda lalu coba lagi.",
                        isWaitingInstallPermission = false
                    )
                }
            }
        }

        return AppUpdateStartResult.DownloadStarted(
            message = "Mengunduh pembaruan ${update.tagName} di dalam aplikasi...",
            isMandatory = update.isMandatory
        )
    }

    fun retryDownload(context: Context): AppUpdateStartResult {
        _state.update { it.copy(downloadError = null) }
        return startUpdate(context)
    }

    fun resumePendingInstallIfReady(context: Context) {
        try {
            val current = _state.value
            if (!current.isWaitingInstallPermission) return

            if (!AppUpdateHelper.canInstallPackages(context)) {
                return
            }

            val pendingPath = current.pendingApkPath
            val apkFile = pendingPath
                ?.let { File(it) }
                ?.takeIf { it.exists() && it.length() > 0L }

            if (apkFile != null) {
                val isMandatory = current.updateInfo?.isMandatory == true
                launchInstallerForFile(context, apkFile, isMandatory)
            } else {
                _state.update { it.copy(isWaitingInstallPermission = false) }
                startUpdate(context)
            }
        } catch (e: Exception) {
            StartupCrashLogger.logException(context, "ResumePendingInstall", e)
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        AppUpdateHelper.openUnknownAppSourcesSettings(context)
    }

    fun tryContinuePendingInstall(context: Context) {
        val current = _state.value
        if (!AppUpdateHelper.canInstallPackages(context)) {
            _state.update {
                it.copy(
                    inlineNotice = "Izin pemasangan belum aktif. Ketuk Buka Pengaturan Izin dan aktifkan izin untuk Qilo POS."
                )
            }
            AppUpdateHelper.openUnknownAppSourcesSettings(context)
            return
        }

        val apkFile = current.pendingApkPath
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }

        if (apkFile != null) {
            val isMandatory = current.updateInfo?.isMandatory == true
            launchInstallerForFile(context, apkFile, isMandatory)
        } else {
            _state.update { it.copy(isWaitingInstallPermission = false) }
            startUpdate(context)
        }
    }

    private fun launchInstallerForFile(
        context: Context,
        apkFile: File,
        isMandatory: Boolean
    ) {
        val installResult = AppUpdateHelper.installApkFile(context, apkFile)
        installResult.onSuccess {
            _state.update {
                it.copy(
                    isWaitingInstallPermission = false,
                    downloadError = null,
                    isPromptVisible = isMandatory,
                    inlineNotice = if (isMandatory) {
                        "Pemasang aplikasi dibuka. Selesaikan instalasi pembaruan wajib untuk melanjutkan."
                    } else {
                        null
                    }
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isWaitingInstallPermission = false,
                    isPromptVisible = true,
                    downloadError = err.message
                        ?: "Tidak dapat membuka pemasang APK. Silakan coba lagi."
                )
            }
        }
    }
}

object AppUpdateHelper {
    private const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/cepil300/Qilo-POS-Kasir/releases/latest"
    private const val UPDATE_APK_FILE_NAME = "qilo-update.apk"
    private const val MAX_REDIRECT_HOPS = 6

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
            var apkFileName = UPDATE_APK_FILE_NAME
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

    suspend fun downloadApkToCache(
        context: Context,
        apkUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val cacheDir = resolveUpdateCacheDir(context.applicationContext)
        val apkFile = File(cacheDir, UPDATE_APK_FILE_NAME)
        val tempFile = File(cacheDir, "$UPDATE_APK_FILE_NAME.part")

        if (apkFile.exists()) apkFile.delete()
        if (tempFile.exists()) tempFile.delete()

        var connection: HttpURLConnection? = null
        try {
            var currentUrl = URL(apkUrl)
            var redirectCount = 0
            while (true) {
                coroutineContext.ensureActive()
                connection?.disconnect()
                connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                    setRequestProperty("User-Agent", "Qilo-POS-Kasir-Android/${BuildConfig.VERSION_NAME}")
                }

                val responseCode = connection.responseCode
                val isRedirect = responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
                    responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
                    responseCode == HttpURLConnection.HTTP_SEE_OTHER ||
                    responseCode == 307 ||
                    responseCode == 308

                if (isRedirect) {
                    if (redirectCount >= MAX_REDIRECT_HOPS) {
                        throw IOException("Terlalu banyak pengalihan URL saat mengunduh APK.")
                    }
                    val location = connection.getHeaderField("Location")?.trim()
                        ?: throw IOException("URL pengalihan unduhan APK tidak valid.")
                    currentUrl = URL(currentUrl, location)
                    redirectCount++
                    continue
                }

                if (responseCode !in 200..299) {
                    throw IOException("Server mengembalikan kode HTTP $responseCode saat mengunduh APK.")
                }
                break
            }

            val activeConn = connection
            val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                activeConn.contentLengthLong
            } else {
                activeConn.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
            }

            var downloadedBytes = 0L
            onProgress(0L, totalBytes, 0)

            activeConn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        val percent = if (totalBytes > 0L) {
                            ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                        } else {
                            0
                        }
                        onProgress(downloadedBytes, totalBytes, percent)
                    }
                    output.flush()
                }
            }

            if (!tempFile.exists() || tempFile.length() <= 0L) {
                throw IOException("File APK yang diunduh kosong atau rusak.")
            }
            if (totalBytes > 0L && tempFile.length() < totalBytes) {
                throw IOException("Unduhan terputus sebelum selesai (${tempFile.length()} / $totalBytes byte).")
            }

            if (!tempFile.renameTo(apkFile)) {
                tempFile.copyTo(apkFile, overwrite = true)
                tempFile.delete()
            }

            if (!apkFile.exists() || apkFile.length() <= 0L) {
                throw IOException("Gagal menyimpan file qilo-update.apk ke direktori cache.")
            }

            onProgress(apkFile.length(), maxOf(totalBytes, apkFile.length()), 100)
            Result.success(apkFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            apkFile.delete()
            throw e
        } catch (e: UnknownHostException) {
            tempFile.delete()
            apkFile.delete()
            Result.failure(
                IOException("Tidak ada koneksi internet atau server GitHub tidak dapat dijangkau.")
            )
        } catch (e: SocketTimeoutException) {
            tempFile.delete()
            apkFile.delete()
            Result.failure(
                IOException("Koneksi timeout saat mengunduh pembaruan. Silakan coba lagi.")
            )
        } catch (e: Exception) {
            tempFile.delete()
            apkFile.delete()
            Result.failure(
                IOException(
                    e.message?.takeIf { it.isNotBlank() }
                        ?: "Koneksi terputus saat mengunduh pembaruan."
                )
            )
        } finally {
            connection?.disconnect()
        }
    }

    fun resolveUpdateCacheDir(context: Context): File {
        val external = context.externalCacheDir
        if (external != null && (external.exists() || external.mkdirs()) && external.canWrite()) {
            return external
        }
        return context.cacheDir.apply { mkdirs() }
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

    fun installApkFile(context: Context, apkFile: File): Result<Unit> {
        return runCatching {
            if (!apkFile.exists() || apkFile.length() <= 0L) {
                throw IOException("File qilo-update.apk tidak ditemukan atau rusak.")
            }
            val appContext = context.applicationContext
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(installIntent)
        }
    }
}
