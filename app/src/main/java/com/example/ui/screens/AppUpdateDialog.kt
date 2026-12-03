package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.util.AppUpdateDialogState
import com.example.util.AppUpdateInfo
import java.util.Locale

@Composable
fun AppUpdatePromptOverlay(
    state: AppUpdateDialogState,
    onUpdateNow: () -> Unit,
    onDismissLater: () -> Unit,
    onRecheckMandatory: () -> Unit,
    onRetryDownload: () -> Unit,
    onDismissError: () -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onContinueInstall: () -> Unit
) {
    val update = state.updateInfo

    if (state.isDownloading) {
        DownloadProgressDialog(
            update = update,
            progressPercent = state.downloadProgress,
            downloadedBytes = state.downloadedBytes,
            totalBytes = state.totalBytes
        )
        return
    }

    val downloadError = state.downloadError
    if (!downloadError.isNullOrBlank()) {
        UpdateDownloadErrorDialog(
            errorMessage = downloadError,
            isMandatory = update?.isMandatory == true,
            onRetry = onRetryDownload,
            onDismiss = onDismissError
        )
        return
    }

    if (state.isWaitingInstallPermission) {
        InstallPermissionWaitingDialog(
            update = update,
            inlineNotice = state.inlineNotice,
            isMandatory = update?.isMandatory == true,
            onOpenSettings = onOpenInstallPermissionSettings,
            onContinueInstall = onContinueInstall,
            onDismissLater = onDismissLater
        )
        return
    }

    if (update == null || !state.isPromptVisible) return

    if (update.isMandatory) {
        MandatoryUpdateBlockingScreen(
            update = update,
            inlineNotice = state.inlineNotice,
            isDownloadStarted = state.isDownloadStarted,
            isRechecking = state.isCheckingMandatoryRecheck,
            onUpdateNow = onUpdateNow,
            onRecheck = onRecheckMandatory
        )
    } else {
        OptionalUpdateDialog(
            update = update,
            inlineNotice = state.inlineNotice,
            onUpdateNow = onUpdateNow,
            onDismissLater = onDismissLater
        )
    }
}

@Composable
private fun DownloadProgressDialog(
    update: AppUpdateInfo?,
    progressPercent: Int,
    downloadedBytes: Long,
    totalBytes: Long
) {
    val view = LocalView.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    BackHandler(enabled = true) {}

    DisposableEffect(view, activity) {
        val prevKeepScreenOn = view.keepScreenOn
        val window = activity?.window
        val hadKeepScreenFlag = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0

        view.keepScreenOn = true
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onDispose {
            view.keepScreenOn = prevKeepScreenOn
            if (!hadKeepScreenFlag) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, BorderLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .qiloDialogBounds(480.dp)
                .testTag("download_progress_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Mengunduh pembaruan",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mengunduh Pembaruan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = if (update != null) {
                                "Qilo POS ${update.tagName} • qilo-update.apk"
                            } else {
                                "Menyiapkan file qilo-update.apk"
                            },
                            fontSize = 12.sp,
                            color = InkMuted
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                            color = EmeraldPrimary,
                            trackColor = SubtleGrayBg,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("download_progress_bar")
                        )
                    } else {
                        LinearProgressIndicator(
                            color = EmeraldPrimary,
                            trackColor = SubtleGrayBg,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("download_progress_bar")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeText = if (totalBytes > 0L) {
                            "${formatSizeMb(downloadedBytes)} / ${formatSizeMb(totalBytes)}"
                        } else {
                            "${formatSizeMb(downloadedBytes)} diunduh"
                        }
                        Text(
                            text = sizeText,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkMuted
                        )
                        Text(
                            text = if (totalBytes > 0L) "$progressPercent%" else "...",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                    }
                }

                Surface(
                    color = AmberWarningContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, AmberWarning),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("download_warning_box")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Peringatan",
                            tint = Color(0xFFB45309),
                            modifier = Modifier
                                .size(22.dp)
                                .padding(top = 1.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "PERINGATAN",
                                color = Color(0xFF92400E),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Jangan menutup aplikasi atau berpindah ke aplikasi lain selama proses pengunduhan dan pembaruan berlangsung.",
                                color = InkDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateDownloadErrorDialog(
    errorMessage: String,
    isMandatory: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (isMandatory) {
        BackHandler(enabled = true) {}
    }

    AlertDialog(
        onDismissRequest = { if (!isMandatory) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory,
            usePlatformDefaultWidth = false
        ),
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TerracottaContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Gagal mengunduh",
                    tint = TerracottaRed,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Unduhan Pembaruan Gagal",
                fontWeight = FontWeight.Bold,
                color = InkDark,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Surface(
                color = TerracottaContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_error_dialog")
            ) {
                Text(
                    text = errorMessage,
                    color = InkDark,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_error_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Coba Lagi", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (isMandatory) "Kembali" else "Tutup",
                    color = InkMuted,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun InstallPermissionWaitingDialog(
    update: AppUpdateInfo?,
    inlineNotice: String?,
    isMandatory: Boolean,
    onOpenSettings: () -> Unit,
    onContinueInstall: () -> Unit,
    onDismissLater: () -> Unit
) {
    if (isMandatory) {
        BackHandler(enabled = true) {}
    }

    AlertDialog(
        onDismissRequest = { if (!isMandatory) onDismissLater() },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory,
            usePlatformDefaultWidth = false
        ),
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmberWarningContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = "Izin instalasi aplikasi",
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Izinkan Pemasangan Aplikasi",
                fontWeight = FontWeight.Bold,
                color = InkDark,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("install_permission_dialog")
            ) {
                Text(
                    text = "File pembaruan ${update?.tagName.orEmpty()} sudah selesai diunduh. Aktifkan izin instalasi aplikasi dari sumber ini di Pengaturan Android, lalu kembali untuk langsung memasang.",
                    color = InkDark,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                if (!inlineNotice.isNullOrBlank()) {
                    Surface(
                        color = AmberWarningContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = inlineNotice,
                            color = InkDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_install_permission_button")
            ) {
                Text("Buka Pengaturan Izin", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isMandatory) {
                    TextButton(
                        onClick = onDismissLater,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Nanti", color = InkMuted, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = onContinueInstall,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Lanjut Pasang", color = EmeraldDeep, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

@Composable
private fun OptionalUpdateDialog(
    update: AppUpdateInfo,
    inlineNotice: String?,
    onUpdateNow: () -> Unit,
    onDismissLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissLater,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        ),
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        icon = {
            Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Update Tersedia (v${update.versionName})",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MintContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Versi terinstal: v${BuildConfig.VERSION_NAME} → Versi baru: ${update.tagName}",
                        color = EmeraldDeep,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Text(
                    text = "Catatan Pembaruan:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = InkDark
                )

                Surface(
                    color = SubtleGrayBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    Text(
                        text = update.changelog,
                        color = InkDark,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    )
                }

                if (!inlineNotice.isNullOrBlank()) {
                    Surface(
                        color = AmberWarningContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = inlineNotice,
                            color = InkDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auto_update_now_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Update Sekarang", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissLater,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auto_update_later_button")
            ) {
                Text("Nanti", color = InkMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun MandatoryUpdateBlockingScreen(
    update: AppUpdateInfo,
    inlineNotice: String?,
    isDownloadStarted: Boolean,
    isRechecking: Boolean,
    onUpdateNow: () -> Unit,
    onRecheck: () -> Unit
) {
    // Blokir tombol kembali agar aplikasi tidak bisa dipakai sebelum diperbarui.
    BackHandler(enabled = true) {}

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .testTag("mandatory_update_blocking_screen"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(TerracottaContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = "Pembaruan Wajib",
                        tint = TerracottaRed,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Surface(
                    color = TerracottaContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "PEMBARUAN WAJIB",
                        color = TerracottaRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = "Wajib Update ke v${update.versionName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Pembaruan ini wajib dipasang sebelum aplikasi Qilo POS dapat digunakan kembali.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = AmberWarningContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Versi saat ini: v${BuildConfig.VERSION_NAME}  →  Wajib: ${update.tagName}",
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Catatan Pembaruan:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = InkDark
                    )
                    Surface(
                        color = SubtleGrayBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Text(
                            text = update.changelog,
                            color = InkDark,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }

                if (!inlineNotice.isNullOrBlank()) {
                    Surface(
                        color = if (isDownloadStarted) MintContainer else AmberWarningContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = inlineNotice,
                            color = if (isDownloadStarted) EmeraldDeep else InkDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Button(
                    onClick = onUpdateNow,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mandatory_update_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDownloadStarted) "Unduh Ulang Pembaruan" else "Update Sekarang",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onRecheck,
                    enabled = !isRechecking,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mandatory_update_recheck_button")
                ) {
                    if (isRechecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = EmeraldPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Memeriksa Status...", color = InkDark, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = InkDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cek Ulang Status Update", color = InkDark, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun formatSizeMb(bytes: Long): String {
    val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
