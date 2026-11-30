package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MintContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.util.AppUpdateDialogState
import com.example.util.AppUpdateInfo

@Composable
fun AppUpdatePromptOverlay(
    state: AppUpdateDialogState,
    onUpdateNow: () -> Unit,
    onDismissLater: () -> Unit,
    onRecheckMandatory: () -> Unit
) {
    val update = state.updateInfo ?: return
    if (!state.isPromptVisible) return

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
            dismissOnClickOutside = true
        ),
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
                .fillMaxWidth()
                .widthIn(max = 440.dp)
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
