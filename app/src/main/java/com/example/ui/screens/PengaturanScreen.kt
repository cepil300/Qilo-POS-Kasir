package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.viewmodel.KaryawanPinSubPage
import com.example.ui.viewmodel.PengaturanPage
import com.example.ui.viewmodel.PengaturanUiState
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.AppUpdateCoordinator
import com.example.util.BackupFileInfo
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.DatabaseBackupHelper
import com.example.util.PairedPrinterDevice
import java.io.File
import kotlin.math.roundToLong

@Composable
fun PengaturanScreen(
    viewModel: PengaturanViewModel,
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit = {},
    onCloudLoggedOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadBackups(context)
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(uiState.shouldRecreateApp) {
        if (uiState.shouldRecreateApp) {
            viewModel.consumeRecreateFlag()
            (context as? Activity)?.recreate()
        }
    }

    Scaffold(
        containerColor = SubtleGrayBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

            if (isPortrait) {
                val activePage = uiState.activePage
                val activeSubPage = if (activePage == PengaturanPage.KARYAWAN_PIN) {
                    uiState.karyawanPinSubPage
                } else {
                    null
                }
                BackHandler(enabled = activePage != null) {
                    if (activeSubPage != null) {
                        viewModel.openKaryawanPinSubPage(null)
                    } else {
                        viewModel.openPage(null)
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    PengaturanTopBar(
                        title = activeSubPage?.title ?: activePage?.title ?: "Pengaturan",
                        onBack = {
                            when {
                                activeSubPage != null -> viewModel.openKaryawanPinSubPage(null)
                                activePage != null -> viewModel.openPage(null)
                                else -> onNavigateBack()
                            }
                        }
                    )

                    if (activePage == null) {
                        SettingsOverviewList(
                            uiState = uiState,
                            selectedPage = null,
                            onSelectPage = { page -> viewModel.openPage(page) },
                            onOpenOwnerPinSettings = { viewModel.openOwnerPinSettings() },
                            onVerifyResetPin = viewModel::verifyOwnerPin,
                            onShowFeedback = viewModel::showFeedback,
                            onSyncCloudNow = viewModel::syncCloudNow,
                            onLogoutCloudAccount = { viewModel.logoutCloudAccount(onCloudLoggedOut) },
                            onLogout = onLogout,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        Surface(
                            color = CanvasWhite,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            PengaturanDetailHost(
                                page = activePage,
                                uiState = uiState,
                                viewModel = viewModel,
                                isPortrait = true,
                                onCloudLoggedOut = onCloudLoggedOut
                            )
                        }
                    }
                }
            } else {
                val activePage = uiState.activePage ?: PengaturanPage.PROFIL_TOKO
                Column(modifier = Modifier.fillMaxSize()) {
                    PengaturanTopBar(
                        title = "Pengaturan",
                        onBack = onNavigateBack
                    )
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        SettingsOverviewList(
                            uiState = uiState,
                            selectedPage = activePage,
                            onSelectPage = { page -> viewModel.openPage(page) },
                            onOpenOwnerPinSettings = { viewModel.openOwnerPinSettings() },
                            onVerifyResetPin = viewModel::verifyOwnerPin,
                            onShowFeedback = viewModel::showFeedback,
                            onSyncCloudNow = viewModel::syncCloudNow,
                            onLogoutCloudAccount = { viewModel.logoutCloudAccount(onCloudLoggedOut) },
                            onLogout = onLogout,
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                        )
                        VerticalDivider(color = BorderLight, thickness = 1.dp)
                        Surface(
                            color = CanvasWhite,
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight()
                        ) {
                            PengaturanDetailHost(
                                page = activePage,
                                uiState = uiState,
                                viewModel = viewModel,
                                isPortrait = false,
                                onCloudLoggedOut = onCloudLoggedOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PengaturanTopBar(
    title: String,
    onBack: () -> Unit
) {
    Surface(
        color = SubtleGrayBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = InkDark
                )
            }
            Text(
                text = title,
                color = InkDark,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsOverviewList(
    uiState: PengaturanUiState,
    selectedPage: PengaturanPage?,
    onSelectPage: (PengaturanPage) -> Unit,
    onOpenOwnerPinSettings: () -> Unit,
    onVerifyResetPin: (String) -> Boolean,
    onShowFeedback: (String) -> Unit,
    onSyncCloudNow: () -> Unit,
    onLogoutCloudAccount: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showCloudLogoutDialog by remember { mutableStateOf(false) }
    var showResetPinDialog by remember { mutableStateOf(false) }
    var resetPinInput by remember { mutableStateOf("") }
    var resetPinError by remember { mutableStateOf<String?>(null) }
    var showResetPinText by remember { mutableStateOf(false) }
    val p = uiState.pengaturan
    val lastBackupSubtitle = if (p.lastBackupAt > 0L) {
        "Terakhir: ${CurrencyFormatter.formatDateTime(p.lastBackupAt)}"
    } else {
        "Belum pernah backup"
    }
    val lastCloudSyncSubtitle = if (p.lastSyncTime > 0L) {
        "Sinkron terakhir: ${CurrencyFormatter.formatDateTime(p.lastSyncTime)}"
    } else {
        "Belum pernah disinkronkan"
    }

    LazyColumn(
        modifier = modifier.background(SubtleGrayBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Section: AKUN & SINKRONISASI CLOUD (BACKOFFICE)
        item {
            SettingsSectionGroup(title = "AKUN & SINKRONISASI CLOUD (BACKOFFICE)") {
                SettingsRowItem(
                    icon = Icons.Outlined.CloudSync,
                    title = "Akun & Sinkronisasi Cloud",
                    subtitle = "${p.userEmail.ifBlank { "Belum masuk akun" }} • $lastCloudSyncSubtitle",
                    isSelected = selectedPage == PengaturanPage.CLOUD_SYNC,
                    onClick = { onSelectPage(PengaturanPage.CLOUD_SYNC) },
                    testTag = "settings_row_cloud_sync"
                )
                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.userEmail.ifBlank { "Belum login akun toko" },
                                color = InkDark,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lastCloudSyncSubtitle,
                                color = InkMuted,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (p.autoSyncEnabled) MintContainer else SubtleGrayBg
                        ) {
                            Text(
                                text = if (p.autoSyncEnabled) "Auto-Sync Aktif" else "Manual",
                                color = if (p.autoSyncEnabled) EmeraldDeep else InkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncCloudNow,
                            enabled = !uiState.isSyncingCloud && p.userId.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_cloud_sync_now_button")
                        ) {
                            if (uiState.isSyncingCloud) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Menyinkronkan...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sinkronkan Sekarang", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { showCloudLogoutDialog = true },
                            enabled = !uiState.isLoggingOutCloud && p.userId.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TerracottaRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_cloud_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Logout Akun", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section: TOKO
        item {
            SettingsSectionGroup(title = "TOKO") {
                SettingsRowItem(
                    icon = Icons.Outlined.Storefront,
                    title = "Profil Toko",
                    subtitle = p.namaToko.ifBlank { "Qilo" },
                    isSelected = selectedPage == PengaturanPage.PROFIL_TOKO,
                    onClick = { onSelectPage(PengaturanPage.PROFIL_TOKO) },
                    testTag = "settings_row_profil_toko"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.Category,
                    title = "Kategori Menu",
                    subtitle = "${uiState.kategoriList.size} kategori aktif",
                    isSelected = selectedPage == PengaturanPage.KATEGORI,
                    onClick = { onSelectPage(PengaturanPage.KATEGORI) },
                    testTag = "settings_row_kategori"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.Palette,
                    title = "Tampilan",
                    subtitle = "${AppThemeMode.fromCode(p.themeMode).label} • ${AppAccentTheme.fromCode(p.accentTheme).label}",
                    isSelected = selectedPage == PengaturanPage.TAMPILAN,
                    onClick = { onSelectPage(PengaturanPage.TAMPILAN) },
                    testTag = "settings_row_tampilan"
                )
            }
        }

        // Section: AKSES & KARYAWAN
        item {
            SettingsSectionGroup(title = "AKSES & KARYAWAN") {
                SettingsRowItem(
                    icon = Icons.Outlined.Badge,
                    title = "Manajemen Karyawan & PIN",
                    subtitle = if (p.hasOwnerPin()) {
                        "Pemilik: ${p.resolvedNamaPemilik()} • ${uiState.karyawanList.count { it.isActive }} kasir aktif"
                    } else {
                        "Pemilik: ${p.resolvedNamaPemilik()} • PIN Pemilik belum dibuat"
                    },
                    isSelected = selectedPage == PengaturanPage.KARYAWAN_PIN,
                    onClick = { onSelectPage(PengaturanPage.KARYAWAN_PIN) },
                    testTag = "settings_row_karyawan_pin"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.PointOfSale,
                    title = "Mode Shift",
                    subtitle = if (p.shiftUseModalAwal) {
                        "Menggunakan uang modal awal"
                    } else {
                        "Tanpa uang modal awal"
                    },
                    isSelected = selectedPage == PengaturanPage.MODE_SHIFT,
                    onClick = { onSelectPage(PengaturanPage.MODE_SHIFT) },
                    testTag = "settings_row_mode_shift"
                )
            }
        }

        // Section: PEMBAYARAN & STRUK
        item {
            val qrisStatus = if (p.qrisImagePath.isNotBlank()) "QRIS aktif" else "QRIS belum diatur"
            val taxSummary = "Pajak ${formatPercentDisplay(p.pajakPersen)}% • Service ${formatPercentDisplay(p.serviceChargePersen)}% • $qrisStatus"
            SettingsSectionGroup(title = "PEMBAYARAN & STRUK") {
                SettingsRowItem(
                    icon = Icons.Outlined.QrCode2,
                    title = "Pajak, Service & QRIS",
                    subtitle = taxSummary,
                    isSelected = selectedPage == PengaturanPage.PEMBAYARAN_PAJAK,
                    onClick = { onSelectPage(PengaturanPage.PEMBAYARAN_PAJAK) },
                    testTag = "settings_row_pembayaran_pajak"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Pengaturan Struk",
                    subtitle = "Logo toko, header, footer & live preview",
                    isSelected = selectedPage == PengaturanPage.STRUK,
                    onClick = { onSelectPage(PengaturanPage.STRUK) },
                    testTag = "settings_row_struk"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.Print,
                    title = "Printer Bluetooth",
                    subtitle = p.defaultPrinterName.ifBlank { "Pilih printer thermal 58mm" },
                    isSelected = selectedPage == PengaturanPage.PERANGKAT,
                    onClick = { onSelectPage(PengaturanPage.PERANGKAT) },
                    testTag = "settings_row_printer"
                )
            }
        }

        // Section: NOTIFIKASI
        item {
            SettingsSectionGroup(title = "NOTIFIKASI") {
                SettingsRowItem(
                    icon = Icons.Outlined.Notifications,
                    title = "Notifikasi",
                    subtitle = if (p.notifStokMenipis) {
                        "Peringatan stok menipis aktif"
                    } else {
                        "Peringatan stok menipis nonaktif"
                    },
                    isSelected = selectedPage == PengaturanPage.NOTIFIKASI,
                    onClick = { onSelectPage(PengaturanPage.NOTIFIKASI) },
                    testTag = "settings_row_notifikasi"
                )
            }
        }

        // Section: BACKUP & PEMULIHAN
        item {
            SettingsSectionGroup(title = "BACKUP & PEMULIHAN") {
                SettingsRowItem(
                    icon = Icons.Outlined.CloudDone,
                    title = "Backup",
                    titleColor = EmeraldPrimary,
                    subtitle = if (p.lastBackupAt > 0L) {
                        "$lastBackupSubtitle • ${uiState.backupFiles.size} file"
                    } else {
                        "Belum pernah backup • ${uiState.backupFiles.size} file"
                    },
                    isSelected = selectedPage == PengaturanPage.RIWAYAT_BACKUP,
                    onClick = { onSelectPage(PengaturanPage.RIWAYAT_BACKUP) },
                    testTag = "settings_row_backup"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.Restore,
                    title = "Restore Data",
                    subtitle = "Pulihkan database dari file backup",
                    isSelected = selectedPage == PengaturanPage.RESTORE_DATA,
                    onClick = { onSelectPage(PengaturanPage.RESTORE_DATA) },
                    testTag = "settings_row_restore"
                )
                SettingsRowDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.RestartAlt,
                    title = "Reset Data & Database",
                    subtitle = "Hapus transaksi atau reset seluruh data",
                    isSelected = selectedPage == PengaturanPage.RESET_DATA,
                    onClick = {
                        if (selectedPage != PengaturanPage.RESET_DATA) {
                            resetPinInput = ""
                            resetPinError = null
                            showResetPinText = false
                            showResetPinDialog = true
                        }
                    },
                    testTag = "settings_row_reset_data",
                    titleColor = TerracottaRed,
                    iconBgColor = TerracottaContainer.copy(alpha = 0.65f),
                    iconTintColor = TerracottaRed
                )
            }
        }

        // Section: TENTANG APLIKASI
        item {
            SettingsSectionGroup(title = "TENTANG APLIKASI") {
                SettingsRowItem(
                    icon = Icons.Outlined.Info,
                    title = "Tentang Aplikasi",
                    subtitle = "Versi Terinstal: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    isSelected = selectedPage == PengaturanPage.TENTANG_APLIKASI,
                    onClick = { onSelectPage(PengaturanPage.TENTANG_APLIKASI) },
                    testTag = "settings_row_tentang_aplikasi"
                )
                SettingsRowDivider()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://saweria.co/adiev")
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                onShowFeedback("Tidak dapat membuka Saweria di perangkat ini.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_support_qilo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Support Qilo",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Bottom Button: Kunci / Pilih Akun (hanya tampil jika PIN Pemilik sudah dibuat)
        if (p.hasOwnerPin()) {
            item {
                Surface(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    color = CanvasWhite,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("settings_row_logout")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kunci / Pilih Akun",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Bottom Button: Keluar Aplikasi
        item {
            Surface(
                onClick = { showExitConfirmDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = CanvasWhite,
                border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("settings_row_exit_app")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = TerracottaRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keluar Aplikasi",
                        color = TerracottaRed,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (showResetPinDialog) {
        if (!p.hasOwnerPin()) {
            AlertDialog(
                onDismissRequest = { showResetPinDialog = false },
                containerColor = CanvasWhite,
                title = { Text("PIN Pemilik Diperlukan", fontWeight = FontWeight.Bold) },
                text = {
                    Text("Buat PIN Pemilik 6 digit terlebih dahulu di menu Manajemen Karyawan & PIN sebelum mengakses Reset Data & Database.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showResetPinDialog = false
                            onOpenOwnerPinSettings()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Buat PIN Pemilik", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetPinDialog = false }) {
                        Text("Batal", color = InkMuted)
                    }
                }
            )
        } else {
            val expectedPinLength = p.ownerPin.length.coerceIn(5, 6)
            AlertDialog(
                onDismissRequest = { showResetPinDialog = false },
                containerColor = CanvasWhite,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = TerracottaRed
                        )
                        Text("Verifikasi PIN Pemilik", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Masukkan $expectedPinLength digit PIN Pemilik untuk membuka menu Reset Data & Database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        OutlinedTextField(
                            value = resetPinInput,
                            onValueChange = {
                                resetPinInput = it.filter { ch -> ch.isDigit() }.take(expectedPinLength)
                                resetPinError = null
                            },
                            label = { Text("PIN Pemilik ($expectedPinLength Digit)") },
                            singleLine = true,
                            visualTransformation = if (showResetPinText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            trailingIcon = {
                                IconButton(onClick = { showResetPinText = !showResetPinText }) {
                                    Icon(
                                        imageVector = if (showResetPinText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showResetPinText) "Sembunyikan PIN" else "Tampilkan PIN",
                                        tint = InkMuted
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_pin_input")
                        )
                        if (resetPinError != null) {
                            Text(
                                text = resetPinError!!,
                                color = TerracottaRed,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (onVerifyResetPin(resetPinInput)) {
                                showResetPinDialog = false
                                resetPinInput = ""
                                resetPinError = null
                                onSelectPage(PengaturanPage.RESET_DATA)
                            } else {
                                resetPinError = "PIN Pemilik salah. Silakan coba lagi."
                            }
                        },
                        enabled = resetPinInput.length == expectedPinLength,
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                        modifier = Modifier.testTag("confirm_reset_pin_button")
                    ) {
                        Text("Lanjutkan", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetPinDialog = false }) {
                        Text("Batal", color = InkMuted)
                    }
                }
            )
        }
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            containerColor = CanvasWhite,
            title = { Text("Keluar dari Qilo?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Yakin ingin menutup aplikasi sekarang?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        (context as? Activity)?.finishAffinity()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                    modifier = Modifier.testTag("confirm_exit_app_button")
                ) {
                    Text("Keluar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }

    if (showCloudLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showCloudLogoutDialog = false },
            containerColor = CanvasWhite,
            title = { Text("Logout Akun Toko?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Anda akan keluar dari akun ${p.userEmail}. Data lokal tetap tersimpan, dan Anda perlu masuk ulang untuk melanjutkan sinkronisasi cloud.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloudLogoutDialog = false
                        onLogoutCloudAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                    modifier = Modifier.testTag("confirm_cloud_logout_button")
                ) {
                    Text("Logout Akun", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloudLogoutDialog = false }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = InkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, BorderLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        color = BorderLight,
        thickness = 1.dp,
        modifier = Modifier.padding(start = 66.dp, end = 14.dp)
    )
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color = InkDark,
    iconBgColor: Color = MintContainer,
    iconTintColor: Color = EmeraldPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) MintContainer.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = titleColor,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = InkMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = InkMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PengaturanDetailHost(
    page: PengaturanPage,
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean,
    onCloudLoggedOut: () -> Unit
) {
    when (page) {
        PengaturanPage.CLOUD_SYNC -> CloudSyncPanel(
            uiState = uiState,
            viewModel = viewModel,
            onCloudLoggedOut = onCloudLoggedOut
        )
        PengaturanPage.PROFIL_TOKO -> ProfilTokoPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.KARYAWAN_PIN -> KaryawanPinPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.MODE_SHIFT -> ModeShiftPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.TAMPILAN -> TampilanPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.KATEGORI -> KategoriManagementPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.STRUK -> StrukSettingsPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.PEMBAYARAN_PAJAK -> PembayaranPajakPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.NOTIFIKASI -> NotifikasiPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.RIWAYAT_BACKUP -> RiwayatBackupPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.RESTORE_DATA -> RestoreDataPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.PERANGKAT -> DevicePrinterPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.RESET_DATA -> ResetDataPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.TENTANG_APLIKASI -> TentangAplikasiPanel(uiState = uiState, viewModel = viewModel)
    }
}

@Composable
private fun CloudSyncPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    onCloudLoggedOut: () -> Unit
) {
    val p = uiState.pengaturan
    var showConfirmLogout by remember { mutableStateOf(false) }
    val lastSyncDisplay = if (p.lastSyncTime > 0L) {
        CurrencyFormatter.formatDateTime(p.lastSyncTime)
    } else {
        "Belum pernah disinkronkan"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasWhite)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Akun & Sinkronisasi Cloud (Backoffice)",
                color = InkDark,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text(
                text = "Operasional kasir tetap berjalan 100% cepat secara lokal di perangkat, lalu data transaksi, menu, dan stok otomatis tersinkronisasi ke Web Backoffice.",
                color = InkMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SubtleGrayBg),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Email Akun Terdaftar",
                            color = InkMuted,
                            fontSize = 12.sp
                        )
                        Text(
                            text = p.userEmail.ifBlank { "Belum masuk akun" },
                            color = InkDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                HorizontalDivider(color = BorderLight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sinkronisasi Terakhir",
                        color = InkMuted,
                        fontSize = 13.sp
                    )
                    Text(
                        text = lastSyncDisplay,
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                HorizontalDivider(color = BorderLight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sinkronisasi Otomatis",
                            color = InkDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Kirim data otomatis setelah checkout, ubah menu, atau ubah stok bahan.",
                            color = InkMuted,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = p.autoSyncEnabled,
                        onCheckedChange = viewModel::setAutoSyncEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EmeraldPrimary
                        ),
                        modifier = Modifier.testTag("cloud_auto_sync_switch")
                    )
                }
            }
        }

        Button(
            onClick = viewModel::syncCloudNow,
            enabled = !uiState.isSyncingCloud && p.userId.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("detail_cloud_sync_now_button")
        ) {
            if (uiState.isSyncingCloud) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Menyinkronkan Data...", fontWeight = FontWeight.Bold)
            } else {
                Icon(
                    imageVector = Icons.Filled.CloudSync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sinkronkan Sekarang", fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = { showConfirmLogout = true },
            enabled = !uiState.isLoggingOutCloud && p.userId.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TerracottaRed,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("detail_cloud_logout_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Logout Akun", fontWeight = FontWeight.Bold)
        }
    }

    if (showConfirmLogout) {
        AlertDialog(
            onDismissRequest = { showConfirmLogout = false },
            containerColor = CanvasWhite,
            title = { Text("Logout Akun Toko?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Anda akan keluar dari sesi akun ${p.userEmail}. Data transaksi di perangkat tetap aman dan akan kembali disinkronkan saat login ulang.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmLogout = false
                        viewModel.logoutCloudAccount(onCloudLoggedOut)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                    modifier = Modifier.testTag("detail_confirm_cloud_logout_button")
                ) {
                    Text("Logout Akun", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmLogout = false }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun TentangAplikasiPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    val saweriaUrl = "https://saweria.co/adiev"
    val whatsappUrl = ""
    val instagramUrl = "https://www.instagram.com/adievmo/"
    val threadsUrl = "https://www.threads.com/@adievmo"
    val emailAddress = "supri.adiev@gmail.com"

    fun openExternalUrl(url: String, label: String) {
        if (url.isBlank()) {
            viewModel.showFeedback("Link $label belum diisi.")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            viewModel.showFeedback("Tidak dapat membuka $label di perangkat ini.")
        }
    }

    fun openGmailEmail(email: String) {
        val mailtoUri = Uri.parse("mailto:$email")
        val gmailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            setPackage("com.google.android.gm")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, "Qilo POS & Kasir")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedGmail = runCatching {
            context.startActivity(gmailIntent)
            true
        }.getOrDefault(false)

        if (!openedGmail) {
            val fallbackIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, "Qilo POS & Kasir")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(fallbackIntent)
            }.onFailure {
                viewModel.showFeedback("Aplikasi Gmail atau email tidak ditemukan di perangkat ini.")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header centered: Logo + Qilo POS & Kasir + version
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.size(84.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_qilo_about_logo),
                    contentDescription = "Logo Qilo POS & Kasir",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }
            Text(
                text = "Qilo POS & Kasir",
                color = EmeraldPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = InkMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        // About Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "About",
                color = InkMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SubtleGrayBg,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Adiev's Note",
                        color = InkDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Qilo hadir dari pemahaman kami bahwa mengurus penjualan dan menjaga ketersediaan stok sering kali menyita tenaga di balik layar. Kami ingin menjadi teman seperjalanan yang membuat pencatatan harian dan pemantauan stok terasa lebih ringan, tenang, dan tertata, sehingga Anda bisa melangkah dengan penuh kepastian dan mencurahkan energi terbaik untuk melayani pelanggan serta membesarkan usaha Anda.\n\nDukunganmu bantu kami menjaga Qilo tetap gratis dan terus update. Terimakasih 💚",
                        color = InkDark.copy(alpha = 0.88f),
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AboutSocialCircleButton(
                            icon = Icons.Outlined.Chat,
                            label = "WhatsApp",
                            onClick = { openExternalUrl(whatsappUrl, "WhatsApp") },
                            testTag = "about_social_whatsapp"
                        )
                        AboutSocialCircleButton(
                            painter = painterResource(id = R.drawable.ic_instagram),
                            label = "Instagram",
                            onClick = { openExternalUrl(instagramUrl, "Instagram") },
                            testTag = "about_social_instagram"
                        )
                        AboutSocialCircleButton(
                            icon = Icons.Outlined.AlternateEmail,
                            label = "Threads",
                            onClick = { openExternalUrl(threadsUrl, "Threads") },
                            testTag = "about_social_threads"
                        )
                        AboutSocialCircleButton(
                            icon = Icons.Filled.Email,
                            label = "Email",
                            onClick = { openGmailEmail(emailAddress) },
                            testTag = "about_social_email"
                        )
                    }
                }
            }
        }

        // Support Qilo pill button
        Button(
            onClick = { openExternalUrl(saweriaUrl, "Saweria") },
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("support_qilo_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Support Qilo",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        // Updates Section
        val updateCoordinatorState by AppUpdateCoordinator.state.collectAsStateWithLifecycle()
        val pendingUpdate = updateCoordinatorState.updateInfo
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Updates",
                color = EmeraldPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CanvasWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !uiState.isCheckingUpdate) {
                        viewModel.checkForAppUpdate()
                    }
                    .testTag("about_check_updates_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (uiState.isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = EmeraldPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = if (pendingUpdate != null) EmeraldPrimary else InkDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (uiState.isCheckingUpdate) "Memeriksa pembaruan..." else "Check for updates",
                            color = InkDark,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (pendingUpdate != null && !uiState.isCheckingUpdate) {
                            Text(
                                text = "Tersedia pembaruan ${pendingUpdate.tagName} • Ketuk untuk update",
                                color = EmeraldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSocialCircleButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    icon: ImageVector? = null,
    painter: Painter? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MintContainer),
            contentAlignment = Alignment.Center
        ) {
            when {
                painter != null -> {
                    Icon(
                        painter = painter,
                        contentDescription = label,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                icon != null -> {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Text(
            text = label,
            color = InkMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun rememberSafeImagePickerLauncher(
    onImageSelected: (Uri) -> Unit,
    onLaunchError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    var lastLaunchStartMs by remember { mutableStateOf(0L) }
    var currentCandidateIndex by remember { mutableStateOf(0) }

    fun buildCandidateIntents(): List<Intent> {
        val list = mutableListOf<Intent>()
        runCatching {
            ActivityResultContracts.PickVisualMedia().createIntent(
                context,
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.getOrNull()?.let { list += it }
        list += Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        list += Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        list += Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        list += Intent(Intent.ACTION_PICK).apply {
            setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
        }
        list += Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
        }
        list += Intent.createChooser(
            Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" },
            "Pilih Logo Toko"
        )
        return list
    }

    lateinit var launchFromIndex: (Int) -> Unit

    val activityResultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val uri = data?.data ?: data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        if (uri != null) {
            onImageSelected(uri)
        } else if (result.resultCode == Activity.RESULT_OK) {
            onLaunchError("Gambar tidak dapat dibaca dari aplikasi pemilih.")
        } else if (System.currentTimeMillis() - lastLaunchStartMs < 250L) {
            launchFromIndex(currentCandidateIndex + 1)
        }
    }

    launchFromIndex = { startIndex ->
        val candidates = buildCandidateIntents()
        val pm = context.packageManager
        var launched = false
        var lastError: Throwable? = null

        // First pass: prefer candidates that resolve cleanly; second pass: try remaining if none resolved
        val orderedIndices = buildList {
            for (i in startIndex until candidates.size) {
                val resolved = runCatching { candidates[i].resolveActivity(pm) != null }.getOrDefault(false)
                if (resolved) add(i)
            }
            if (isEmpty()) {
                for (i in startIndex until candidates.size) add(i)
            }
        }

        for (idx in orderedIndices) {
            currentCandidateIndex = idx
            lastLaunchStartMs = System.currentTimeMillis()
            val attempt = runCatching {
                activityResultLauncher.launch(candidates[idx])
            }
            if (attempt.isSuccess) {
                launched = true
                break
            } else {
                lastError = attempt.exceptionOrNull()
            }
        }

        if (!launched) {
            val detail = lastError?.javaClass?.simpleName?.takeIf { it.isNotBlank() }
            if (detail != null) {
                onLaunchError("Tidak dapat membuka pemilih gambar ($detail).")
            } else if (startIndex == 0) {
                onLaunchError("Tidak ada aplikasi galeri atau file gambar di perangkat ini.")
            } else {
                onLaunchError("Pemilih gambar tidak merespons di perangkat ini.")
            }
        }
    }

    return {
        launchFromIndex(0)
    }
}

private fun decodeLogoImageBitmapSafely(path: String): ImageBitmap? {
    if (path.isBlank()) return null
    return try {
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun ProfilTokoPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    val p = uiState.pengaturan
    val launchImagePicker = rememberSafeImagePickerLauncher(
        onImageSelected = { uri -> viewModel.saveLogoFromUri(context, uri) },
        onLaunchError = viewModel::showFeedback
    )
    val logoBitmap = remember(p.logoPath) {
        decodeLogoImageBitmapSafely(p.logoPath)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Identitas & Logo Coffee Shop",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark
        )

        Surface(
            color = SubtleGrayBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = CanvasWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap,
                                contentDescription = "Logo Toko",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                tint = InkMuted
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Logo Kedai",
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark,
                        fontSize = 14.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = launchImagePicker,
                            enabled = !uiState.isSavingLogo,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profil_pick_logo_button")
                        ) {
                            if (uiState.isSavingLogo) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Memproses...")
                            } else {
                                Text(if (logoBitmap == null) "Pilih Logo" else "Ganti Logo")
                            }
                        }
                        if (logoBitmap != null) {
                            TextButton(
                                onClick = { viewModel.removeLogo(context) },
                                enabled = !uiState.isSavingLogo,
                                modifier = Modifier.testTag("profil_remove_logo_button")
                            ) {
                                Text("Hapus", color = TerracottaRed)
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = p.namaPemilik,
            onValueChange = viewModel::onNamaPemilikChange,
            label = { Text("Nama Pemilik") },
            placeholder = { Text("Misal: Pemilik / Budi") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profil_owner_name_input")
        )

        OutlinedTextField(
            value = p.namaToko,
            onValueChange = viewModel::onNamaTokoChange,
            label = { Text("Nama Coffee Shop") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profil_store_name_input")
        )

        OutlinedTextField(
            value = p.headerTambahan,
            onValueChange = viewModel::onHeaderTambahanChange,
            label = { Text("Slogan / Tagline Toko") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = p.alamatDanTelepon,
            onValueChange = viewModel::onAlamatChange,
            label = { Text("Alamat & Nomor Telepon") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = viewModel::saveStrukSettingsNow,
            enabled = !uiState.isSavingStruk,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_profil_toko_button")
        ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Simpan Profil Toko", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TampilanPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val p = uiState.pengaturan
    val selectedMode = AppThemeMode.fromCode(p.themeMode)
    val selectedAccent = AppAccentTheme.fromCode(p.accentTheme)
    val isGrid = p.defaultKasirGrid

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Bagian 1: Mode Tema (Terang / Gelap / Ikuti Sistem)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Mode Tema",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkDark
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CanvasWhite),
                border = BorderStroke(1.dp, BorderLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEachIndexed { index, mode ->
                        val isSelected = selectedMode == mode
                        val modeIcon = when (mode) {
                            AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                            AppThemeMode.DARK -> Icons.Outlined.DarkMode
                            AppThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) MintContainer.copy(alpha = 0.55f) else Color.Transparent)
                                .clickable { viewModel.onThemeModeChange(mode.code) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("theme_mode_${mode.code}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.16f) else MintContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    color = InkDark,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = mode.description,
                                    color = InkMuted,
                                    fontSize = 12.sp
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Aktif",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (index < AppThemeMode.entries.lastIndex) {
                            SettingsRowDivider()
                        }
                    }
                }
            }
        }

        // Bagian 2: Pilihan Warna Tema
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Warna Tema",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
            Text(
                text = "Pilih warna aksen utama yang diterapkan ke tombol, ikon, dan indikator aplikasi.",
                color = InkMuted,
                fontSize = 12.sp
            )

            val rows = AppAccentTheme.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { accent ->
                            val isSelected = selectedAccent == accent
                            Surface(
                                onClick = { viewModel.onAccentThemeChange(accent.code) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MintContainer.copy(alpha = 0.7f) else CanvasWhite,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) EmeraldPrimary else BorderLight
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("accent_theme_${accent.code}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(accent.lightPrimary)
                                            .border(2.dp, accent.lightContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Terpilih",
                                                tint = if (accent == AppAccentTheme.QILO_MINT) Color(0xFF042F21) else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = accent.label,
                                        color = InkDark,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Bagian 3: Tampilan Default Daftar Menu Kasir
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Tata Letak Menu Kasir",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { viewModel.onDefaultKasirGridChange(false) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!isGrid) MintContainer else SubtleGrayBg,
                    border = BorderStroke(1.dp, if (!isGrid) EmeraldPrimary else BorderLight),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tampilan_list_option")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ViewList,
                            contentDescription = null,
                            tint = if (!isGrid) EmeraldDeep else InkMuted
                        )
                        Text(
                            text = "List Garis",
                            fontWeight = FontWeight.SemiBold,
                            color = if (!isGrid) EmeraldDeep else InkDark,
                            fontSize = 13.sp
                        )
                    }
                }

                Surface(
                    onClick = { viewModel.onDefaultKasirGridChange(true) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isGrid) MintContainer else SubtleGrayBg,
                    border = BorderStroke(1.dp, if (isGrid) EmeraldPrimary else BorderLight),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tampilan_grid_option")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = null,
                            tint = if (isGrid) EmeraldDeep else InkMuted
                        )
                        Text(
                            text = "Grid Kotak",
                            fontWeight = FontWeight.SemiBold,
                            color = if (isGrid) EmeraldDeep else InkDark,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifikasiPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val p = uiState.pengaturan

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Notifikasi & Peringatan Toko",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SubtleGrayBg,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Peringatan Stok Menipis di Beranda",
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Tampilkan banner pengingat di Beranda ketika ada bahan baku di bawah batas minimum.",
                        color = InkMuted,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = p.notifStokMenipis,
                    onCheckedChange = viewModel::onNotifStokMenipisChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                    modifier = Modifier.testTag("toggle_notif_stok_switch")
                )
            }
        }
    }
}

@Composable
private fun ModeShiftPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val p = uiState.pengaturan

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Pengaturan Mode Shift Kasir",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SubtleGrayBg,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Gunakan Uang Modal Awal",
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (p.shiftUseModalAwal) {
                            "Aktif: Kasir diminta mengisi uang modal awal di laci saat membuka shift. Uang diharapkan = modal awal + penjualan tunai - kas kecil."
                        } else {
                            "Nonaktif: Buka shift tanpa mengisi uang modal awal (Rp 0). Uang diharapkan = penjualan tunai - kas kecil."
                        },
                        color = InkMuted,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = p.shiftUseModalAwal,
                    onCheckedChange = viewModel::onShiftUseModalAwalChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                    modifier = Modifier.testTag("toggle_shift_use_modal_switch")
                )
            }
        }
    }
}

@Composable
private fun RiwayatBackupPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    var pendingRestore by remember { mutableStateOf<BackupFileInfo?>(null) }
    val p = uiState.pengaturan
    val hasCustomFolder = p.backupFolderUri.isNotBlank()
    val currentLocationLabel = if (hasCustomFolder) {
        p.backupFolderLabel.ifBlank { "Folder Pilihan Pengguna" }
    } else {
        DatabaseBackupHelper.getDefaultInternalStorageLabel()
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            viewModel.setBackupFolder(treeUri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SubtleGrayBg),
            border = BorderStroke(1.dp, BorderLight),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lokasi Penyimpanan Backup",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = InkDark
                        )
                        Text(
                            text = if (hasCustomFolder) {
                                "Lokasi manual dipilih pengguna"
                            } else {
                                "Otomatis tersimpan di internal handphone"
                            },
                            fontSize = 11.sp,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CanvasWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currentLocationLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("backup_location_label")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { folderPickerLauncher.launch(null) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CanvasWhite,
                            contentColor = EmeraldDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_backup_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasCustomFolder) "Ubah Lokasi" else "Pilih Folder Manual",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }

                    if (hasCustomFolder) {
                        TextButton(
                            onClick = { viewModel.clearBackupFolder() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_backup_folder_button")
                        ) {
                            Text(
                                text = "Default Internal",
                                color = InkMuted,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.backupNow(context) },
            enabled = !uiState.isBackingUp,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("create_backup_button")
        ) {
            if (uiState.isBackingUp) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Membuat Backup...")
            } else {
                Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buat Backup Sekarang", fontWeight = FontWeight.Bold)
            }
        }

        if (uiState.backupFiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Belum ada file backup tersimpan",
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark
                    )
                    Text(
                        text = "Ketuk tombol di atas untuk langsung menyimpan backup ke penyimpanan internal HP atau folder pilihan.",
                        color = InkMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.backupFiles, key = { it.filePath }) { backup ->
                    Surface(
                        color = SubtleGrayBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = backup.fileName,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${CurrencyFormatter.formatDateTime(backup.createdAt)} • ${
                                        DatabaseBackupHelper.formatFileSize(backup.sizeBytes)
                                    }",
                                    color = InkMuted,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = { viewModel.shareBackup(context, backup.filePath) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Bagikan Backup",
                                    tint = EmeraldPrimary
                                )
                            }
                            IconButton(
                                onClick = { pendingRestore = backup },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Restore,
                                    contentDescription = "Restore Backup Ini",
                                    tint = InkDark
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteBackup(context, backup.filePath) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Hapus Backup",
                                    tint = TerracottaRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRestore?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = CanvasWhite,
            title = { Text("Pulihkan Database?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Data saat ini akan diganti dengan backup '${backup.fileName}'. Aplikasi akan dimuat ulang setelah pemulihan selesai.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreFromBackupFile(context, backup.filePath)
                        pendingRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Pulihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun RestoreDataPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreFromUri(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Pulihkan Data dari File Backup (.db)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark
        )
        Text(
            text = "Pilih file backup Qilo (.db) dari penyimpanan perangkat atau dari daftar Backup di aplikasi.",
            color = InkMuted,
            fontSize = 13.sp
        )

        OutlinedButton(
            onClick = { openBackupLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
            enabled = !uiState.isRestoring,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pick_restore_file_button")
        ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pilih File Backup dari Penyimpanan")
        }

        if (uiState.backupFiles.isNotEmpty()) {
            Text(
                text = "Atau pulihkan dari daftar Backup:",
                fontWeight = FontWeight.SemiBold,
                color = InkDark,
                fontSize = 14.sp
            )
            uiState.backupFiles.take(5).forEach { backup ->
                Surface(
                    onClick = { viewModel.restoreFromBackupFile(context, backup.filePath) },
                    shape = RoundedCornerShape(12.dp),
                    color = SubtleGrayBg,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(backup.fileName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                            Text(CurrencyFormatter.formatDateTime(backup.createdAt), fontSize = 11.sp, color = InkMuted)
                        }
                        Icon(Icons.Outlined.Restore, contentDescription = "Pulihkan", tint = EmeraldPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun KategoriManagementPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    var editingKategori by remember { mutableStateOf<Kategori?>(null) }
    var deletingKategori by remember { mutableStateOf<Kategori?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SubtleGrayBg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Manajemen Kategori Menu",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EspressoDark
            )
            Text(
                text = "Urutan kategori di sini otomatis diterapkan pada filter chip di layar Kasir & Menu.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondaryMocha
            )
        }
        HorizontalDivider(color = OutlineWarm)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.newKategoriInput,
                    onValueChange = viewModel::onNewKategoriInputChange,
                    label = { Text("Nama Kategori Baru") },
                    placeholder = { Text("Misal: Snack, Pastry, Manual Brew") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_kategori_input")
                )
                Button(
                    onClick = viewModel::addKategori,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("add_kategori_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah", fontWeight = FontWeight.Bold)
                }
            }

            if (uiState.kategoriList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada kategori menu.", color = TextSecondaryMocha)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(uiState.kategoriList, key = { _, kat -> kat.id }) { index, kategori ->
                        Surface(
                            color = SubtleGrayBg,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = CaramelContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = EspressoDark
                                        )
                                    }
                                }

                                Text(
                                    text = kategori.nama,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EspressoDark,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = { viewModel.moveKategoriUp(index) },
                                    enabled = index > 0,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Naikkan urutan",
                                        tint = if (index > 0) EspressoDark else TextSecondaryMocha.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.moveKategoriDown(index) },
                                    enabled = index < uiState.kategoriList.lastIndex,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Turunkan urutan",
                                        tint = if (index < uiState.kategoriList.lastIndex) EspressoDark else TextSecondaryMocha.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = { editingKategori = kategori },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit kategori",
                                        tint = CaramelAccent
                                    )
                                }
                                IconButton(
                                    onClick = { deletingKategori = kategori },
                                    enabled = uiState.kategoriList.size > 1,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Hapus kategori",
                                        tint = if (uiState.kategoriList.size > 1) TerracottaRed else TextSecondaryMocha.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingKategori?.let { kat ->
        var editName by remember(kat.id) { mutableStateOf(kat.nama) }
        AlertDialog(
            onDismissRequest = { editingKategori = null },
            title = { Text("Ubah Nama Kategori") },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameKategori(kat, editName)
                        editingKategori = null
                    },
                    enabled = editName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingKategori = null }) { Text("Batal") }
            }
        )
    }

    deletingKategori?.let { kat ->
        AlertDialog(
            onDismissRequest = { deletingKategori = null },
            title = { Text("Hapus Kategori '${kat.nama}'?") },
            text = { Text("Kategori akan dihapus dari daftar filter kasir dan formulir menu.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteKategori(kat)
                        deletingKategori = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deletingKategori = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StrukSettingsPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
) {
    val context = LocalContext.current
    val launchImagePicker = rememberSafeImagePickerLauncher(
        onImageSelected = { uri -> viewModel.saveLogoFromUri(context, uri) },
        onLaunchError = viewModel::showFeedback
    )

    val sampleTransaksi = remember {
        val now = System.currentTimeMillis()
        TransaksiWithDetails(
            transaksi = Transaksi(
                id = 0L,
                nomorStruk = "KK-261128-093000",
                waktuTransaksi = now,
                subtotal = 53000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 53000L,
                totalHpp = 19000L,
                metodePembayaran = "Tunai",
                uangDiterima = 100000L,
                kembalian = 47000L,
                namaPelanggan = "Meja 03"
            ),
            details = listOf(
                DetailTransaksi(
                    transaksiId = 0L,
                    menuId = 1L,
                    namaMenu = "Kopi Susu Gula Aren",
                    qty = 1,
                    hargaSatuanMenu = 22000L,
                    addOnsSummary = "Extra Espresso Shot (+Rp 6.000)",
                    hargaTambahanAddOn = 6000L,
                    catatan = "Less ice",
                    subtotalItem = 28000L,
                    hppPerUnit = 9500L,
                    totalHppItem = 9500L,
                    rincianPotongBahan = "[]"
                ),
                DetailTransaksi(
                    transaksiId = 0L,
                    menuId = 2L,
                    namaMenu = "Butter Croissant",
                    qty = 1,
                    hargaSatuanMenu = 25000L,
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    subtotalItem = 25000L,
                    hppPerUnit = 9500L,
                    totalHppItem = 9500L,
                    rincianPotongBahan = "[]"
                )
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isPortrait) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StrukFormContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickLogo = launchImagePicker
                )
                HorizontalDivider(color = OutlineWarm)
                Text(
                    text = "Live Preview Struk",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
                ReceiptPreviewCard(
                    transaksiWithDetails = sampleTransaksi,
                    showIngredientsBreakdown = false,
                    pengaturanToko = uiState.pengaturan
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StrukFormContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onPickLogo = launchImagePicker
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "Live Preview Struk",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        ReceiptPreviewCard(
                            transaksiWithDetails = sampleTransaksi,
                            showIngredientsBreakdown = false,
                            pengaturanToko = uiState.pengaturan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrukFormContent(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    onPickLogo: () -> Unit
) {
    val context = LocalContext.current
    val p = uiState.pengaturan
    val logoBitmap = remember(p.logoPath) {
        decodeLogoImageBitmapSafely(p.logoPath)
    }

    Surface(
        color = SubtleGrayBg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, OutlineWarm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tampilkan Logo di Struk",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                    Text(
                        text = "Disimpan di penyimpanan internal aplikasi",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryMocha
                    )
                }
                Switch(
                    checked = p.tampilkanLogo,
                    onCheckedChange = viewModel::onTampilkanLogoChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = SageGreen),
                    modifier = Modifier.testTag("toggle_show_logo_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, OutlineWarm),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (logoBitmap != null) {
                            Image(
                                bitmap = logoBitmap,
                                contentDescription = "Preview Logo Toko",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                tint = TextSecondaryMocha.copy(alpha = 0.5f)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onPickLogo,
                    enabled = !uiState.isSavingLogo,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pick_logo_button")
                ) {
                    if (uiState.isSavingLogo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Memproses...")
                    } else {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (logoBitmap == null) "Pilih Logo" else "Ganti Logo")
                    }
                }

                if (logoBitmap != null) {
                    IconButton(
                        onClick = { viewModel.removeLogo(context) },
                        enabled = !uiState.isSavingLogo,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus Logo", tint = TerracottaRed)
                    }
                }
            }
        }
    }

    OutlinedTextField(
        value = p.namaToko,
        onValueChange = viewModel::onNamaTokoChange,
        label = { Text("Nama Coffee Shop") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_store_name_input")
    )

    OutlinedTextField(
        value = p.alamatDanTelepon,
        onValueChange = viewModel::onAlamatChange,
        label = { Text("Alamat / Nomor Telepon") },
        minLines = 2,
        maxLines = 3,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_store_address_input")
    )

    OutlinedTextField(
        value = p.headerTambahan,
        onValueChange = viewModel::onHeaderTambahanChange,
        label = { Text("Header Tambahan (Opsional)") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_store_header_input")
    )

    OutlinedTextField(
        value = p.footerStruk,
        onValueChange = viewModel::onFooterStrukChange,
        label = { Text("Footer / Catatan Bawah Struk") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_store_footer_input")
    )

    Button(
        onClick = viewModel::saveStrukSettingsNow,
        enabled = !uiState.isSavingStruk,
        colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("save_struk_settings_button")
    ) {
        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Simpan Pengaturan Struk", fontWeight = FontWeight.Bold)
    }
}

private fun formatPercentDisplay(value: Double): String {
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        rounded.toString()
    }
}

@Composable
private fun PembayaranPajakPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    val p = uiState.pengaturan
    val launchQrisPicker = rememberSafeImagePickerLauncher(
        onImageSelected = { uri -> viewModel.saveQrisFromUri(context, uri) },
        onLaunchError = viewModel::showFeedback
    )
    val qrisBitmap = remember(p.qrisImagePath) {
        decodeLogoImageBitmapSafely(p.qrisImagePath)
    }

    var serviceText by remember {
        mutableStateOf(if (p.serviceChargePersen == 0.0) "" else formatPercentDisplay(p.serviceChargePersen))
    }
    var pajakText by remember {
        mutableStateOf(if (p.pajakPersen == 0.0) "" else formatPercentDisplay(p.pajakPersen))
    }

    LaunchedEffect(p.serviceChargePersen) {
        val parsed = serviceText.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (kotlin.math.abs(parsed - p.serviceChargePersen) > 0.001) {
            serviceText = if (p.serviceChargePersen == 0.0) "" else formatPercentDisplay(p.serviceChargePersen)
        }
    }

    LaunchedEffect(p.pajakPersen) {
        val parsed = pajakText.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (kotlin.math.abs(parsed - p.pajakPersen) > 0.001) {
            pajakText = if (p.pajakPersen == 0.0) "" else formatPercentDisplay(p.pajakPersen)
        }
    }

    fun sanitizePercentInput(raw: String): String {
        val normalized = raw.replace(',', '.')
        val sb = StringBuilder()
        var hasDot = false
        for (ch in normalized) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !hasDot) {
                hasDot = true
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
            }
        }
        return sb.toString().take(6)
    }

    val sampleBase = 100_000L
    val servicePct = p.serviceChargePersen.coerceIn(0.0, 100.0)
    val pajakPct = p.pajakPersen.coerceIn(0.0, 100.0)
    val sampleService = ((sampleBase * servicePct) / 100.0).roundToLong()
    val samplePajak = (((sampleBase + sampleService) * pajakPct) / 100.0).roundToLong()
    val sampleTotal = sampleBase + sampleService + samplePajak

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Pajak, Service Charge & QRIS Toko",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
            Text(
                text = "Atur persentase biaya tambahan otomatis pada transaksi kasir serta gambar QRIS toko untuk pembayaran non-tunai & campuran.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }

        // Bagian Pajak & Service Charge
        Card(
            colors = CardDefaults.cardColors(containerColor = SubtleGrayBg),
            border = BorderStroke(1.dp, BorderLight),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Persentase Biaya Tambahan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkDark
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = serviceText,
                        onValueChange = { raw ->
                            val clean = sanitizePercentInput(raw)
                            serviceText = clean
                            val parsed = clean.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
                            viewModel.onServiceChargePersenChange(parsed)
                        },
                        label = { Text("Service Charge (%)") },
                        placeholder = { Text("0") },
                        suffix = { Text("%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_charge_persen_input")
                    )

                    OutlinedTextField(
                        value = pajakText,
                        onValueChange = { raw ->
                            val clean = sanitizePercentInput(raw)
                            pajakText = clean
                            val parsed = clean.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
                            viewModel.onPajakPersenChange(parsed)
                        },
                        label = { Text("Pajak / PB1 (%)") },
                        placeholder = { Text("0") },
                        suffix = { Text("%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pajak_persen_input")
                    )
                }

                // Simulasi Perhitungan
                Surface(
                    color = CanvasWhite,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Simulasi Tagihan Rp 100.000",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal", fontSize = 12.sp, color = InkMuted)
                            Text(CurrencyFormatter.formatRupiah(sampleBase), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = InkDark)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Service (${formatPercentDisplay(servicePct)}%)", fontSize = 12.sp, color = InkMuted)
                            Text(CurrencyFormatter.formatRupiah(sampleService), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = InkDark)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Pajak (${formatPercentDisplay(pajakPct)}%)", fontSize = 12.sp, color = InkMuted)
                            Text(CurrencyFormatter.formatRupiah(samplePajak), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = InkDark)
                        }
                        HorizontalDivider(color = BorderLight, modifier = Modifier.padding(vertical = 2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Tagihan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkDark)
                            Text(
                                CurrencyFormatter.formatRupiah(sampleTotal),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }

                Button(
                    onClick = viewModel::saveStrukSettingsNow,
                    enabled = !uiState.isSavingStruk,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_tax_service_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan Pajak & Service", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bagian QRIS Toko
        Card(
            colors = CardDefaults.cardColors(containerColor = SubtleGrayBg),
            border = BorderStroke(1.dp, BorderLight),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Gambar QRIS Statis Toko",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkDark
                )
                Text(
                    text = "QRIS yang diunggah akan otomatis tampil di layar Pembayaran saat memilih metode QRIS atau Campuran (Tunai + QRIS).",
                    fontSize = 12.sp,
                    color = InkMuted
                )

                Surface(
                    color = CanvasWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 240.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        if (qrisBitmap != null) {
                            Image(
                                bitmap = qrisBitmap,
                                contentDescription = "Preview QRIS Toko",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 216.dp)
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = null,
                                    tint = InkMuted,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Belum ada gambar QRIS",
                                    fontSize = 13.sp,
                                    color = InkMuted,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = launchQrisPicker,
                        enabled = !uiState.isSavingQris,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_qris_button")
                    ) {
                        if (uiState.isSavingQris) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Memproses...")
                        } else {
                            Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (qrisBitmap == null) "Pilih / Upload QRIS" else "Ganti QRIS")
                        }
                    }

                    if (qrisBitmap != null) {
                        TextButton(
                            onClick = { viewModel.removeQris(context) },
                            enabled = !uiState.isSavingQris,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("remove_qris_button")
                        ) {
                            Text("Hapus", color = TerracottaRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevicePrinterPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    val p = uiState.pengaturan

    var hasBtPermission by remember { mutableStateOf(BluetoothPrinterHelper.hasBluetoothPermission(context)) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinterDevice>>(emptyList()) }
    var btStatusMessage by remember { mutableStateOf<String?>(null) }
    var showPrinterList by remember { mutableStateOf(false) }

    fun loadPairedPrinters() {
        BluetoothPrinterHelper.getPairedPrinters(context)
            .onSuccess { list ->
                pairedPrinters = list
                btStatusMessage = if (list.isEmpty()) {
                    "Tidak ada printer Bluetooth ter-pairing. Lakukan pairing di Pengaturan Bluetooth Android terlebih dahulu."
                } else null
                showPrinterList = true
            }
            .onFailure { err ->
                btStatusMessage = err.message
                showPrinterList = true
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it } || BluetoothPrinterHelper.hasBluetoothPermission(context)
        hasBtPermission = granted
        if (granted) {
            loadPairedPrinters()
        } else {
            btStatusMessage = "Izin Bluetooth ditolak. Aktifkan izin perangkat terdekat di Pengaturan."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Printer Thermal Bluetooth Default (58mm)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = EspressoDark
        )

        Text(
            text = "PERANGKAT AKTIF",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = InkMuted
        )

        Surface(
            color = SubtleGrayBg,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, OutlineWarm),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (p.defaultPrinterName.isNotBlank()) p.defaultPrinterName else "Belum ada data perangkat aktif",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                    Text(
                        text = if (p.defaultPrinterAddress.isNotBlank()) p.defaultPrinterAddress else "Ketuk Pilih Printer untuk menyambungkan perangkat ter-pairing",
                        fontFamily = if (p.defaultPrinterAddress.isNotBlank()) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        fontSize = 12.sp,
                        color = TextSecondaryMocha
                    )
                }
                if (p.defaultPrinterAddress.isNotBlank()) {
                    TextButton(onClick = viewModel::clearDefaultPrinter) {
                        Text("Hapus", color = TerracottaRed)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (!hasBtPermission) {
                        permissionLauncher.launch(BluetoothPrinterHelper.requiredPermissions())
                    } else {
                        loadPairedPrinters()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("select_default_printer_button")
            ) {
                Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pilih Printer", maxLines = 1)
            }

            Button(
                onClick = {
                    if (!hasBtPermission) {
                        permissionLauncher.launch(BluetoothPrinterHelper.requiredPermissions())
                    } else {
                        viewModel.testPrintDefaultPrinter(context)
                    }
                },
                enabled = p.defaultPrinterAddress.isNotBlank() && !uiState.isTestingPrint,
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("test_print_button")
            ) {
                if (uiState.isTestingPrint) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test Print", maxLines = 1)
            }
        }

        if (showPrinterList) {
            HorizontalDivider(color = OutlineWarm)
            if (btStatusMessage != null) {
                Text(
                    text = btStatusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TerracottaRed
                )
            }
            pairedPrinters.forEach { device ->
                val isSelected = device.address == p.defaultPrinterAddress
                Surface(
                    color = if (isSelected) SageGreenContainer else CardSurfaceLight,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, if (isSelected) SageGreen else OutlineWarm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setDefaultPrinter(device) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                            Text(
                                text = device.address,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TextSecondaryMocha
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = SageGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetDataPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel
) {
    val context = LocalContext.current
    var showResetTransaksiConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = TerracottaContainer.copy(alpha = 0.35f)),
            border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = TerracottaRed)
                    Text(
                        text = "Pemeliharaan & Reset Data",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                }

                Text(
                    text = "Tindakan di bawah ini bersifat permanen. Pastikan Anda sudah membuat Backup Database atau mengekspor laporan CSV sebelum menghapus data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )

                OutlinedButton(
                    onClick = { showResetTransaksiConfirm = true },
                    enabled = !uiState.isResetting,
                    border = BorderStroke(1.dp, AmberWarning),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AmberWarningContainer.copy(alpha = 0.4f),
                        contentColor = EspressoDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_transaksi_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Data Transaksi", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { showResetAllConfirm = true },
                    enabled = !uiState.isResetting,
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_database_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Semua Database", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showResetTransaksiConfirm) {
        AlertDialog(
            onDismissRequest = { showResetTransaksiConfirm = false },
            title = { Text("Reset Data Transaksi?") },
            text = {
                Text("Semua riwayat penjualan, pengeluaran kas kecil, log waste, dan hold order akan dihapus permanen. Daftar menu, resep, bahan baku, kategori, dan pengaturan struk tetap aman.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetDataTransaksi()
                        showResetTransaksiConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Ya, Hapus Transaksi") }
            },
            dismissButton = {
                TextButton(onClick = { showResetTransaksiConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showResetAllConfirm) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirm = false },
            title = { Text("Reset Seluruh Database?") },
            text = {
                Text("PERINGATAN: Semua transaksi, menu buatan sendiri, bahan baku, kategori, dan pengaturan struk akan dihapus dan dikembalikan ke data awal.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetSemuaDatabase(context)
                        showResetAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Ya, Reset Total") }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun KaryawanPinPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
) {
    when (uiState.karyawanPinSubPage) {
        null -> KaryawanPinSubMenu(
            uiState = uiState,
            onSelectSubPage = viewModel::openKaryawanPinSubPage
        )
        KaryawanPinSubPage.OWNER_PIN -> OwnerPinSubPanel(
            uiState = uiState,
            viewModel = viewModel,
            showInlineBack = !isPortrait,
            onBackToSubMenu = { viewModel.openKaryawanPinSubPage(null) }
        )
        KaryawanPinSubPage.KARYAWAN_PIN -> KaryawanPinSubPanel(
            uiState = uiState,
            viewModel = viewModel,
            showInlineBack = !isPortrait,
            onBackToSubMenu = { viewModel.openKaryawanPinSubPage(null) }
        )
    }
}

@Composable
private fun KaryawanPinSubMenu(
    uiState: PengaturanUiState,
    onSelectSubPage: (KaryawanPinSubPage) -> Unit
) {
    val hasOwnerPin = uiState.pengaturan.hasOwnerPin()
    val activeKaryawanCount = uiState.karyawanList.count { it.isActive }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SubtleGrayBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Pilih pengaturan akses & PIN yang ingin Anda ubah:",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted
        )

        if (!hasOwnerPin) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberWarningContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "PIN Pemilik belum dibuat. Ketuk \"Nama & PIN Pemilik\" di bawah untuk membuat PIN 6 digit sebelum menggunakan Mode Karyawan atau kunci akun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkDark,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        SettingsSectionGroup(title = "PILIHAN PENGATURAN PIN") {
            SettingsRowItem(
                icon = Icons.Outlined.AdminPanelSettings,
                title = "Nama & PIN Pemilik",
                subtitle = if (hasOwnerPin) {
                    "Nama: ${uiState.pengaturan.resolvedNamaPemilik()} • PIN aktif • Ubah nama, PIN & Lupa PIN"
                } else {
                    "Nama: ${uiState.pengaturan.resolvedNamaPemilik()} • Buat PIN Pemilik 6 digit"
                },
                isSelected = false,
                onClick = { onSelectSubPage(KaryawanPinSubPage.OWNER_PIN) },
                testTag = "submenu_ubah_pin_owner"
            )
            SettingsRowDivider()
            SettingsRowItem(
                icon = Icons.Outlined.Badge,
                title = "Ubah PIN Karyawan",
                subtitle = "$activeKaryawanCount kasir aktif • Tambah, ubah PIN & kelola kasir",
                isSelected = false,
                onClick = { onSelectSubPage(KaryawanPinSubPage.KARYAWAN_PIN) },
                testTag = "submenu_ubah_pin_karyawan"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerPinSubPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    showInlineBack: Boolean,
    onBackToSubMenu: () -> Unit
) {
    var oldPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var securityQuestionInput by remember(uiState.pengaturan.securityQuestion) {
        mutableStateOf(uiState.pengaturan.securityQuestion)
    }
    var namaPemilikInput by remember(uiState.pengaturan.namaPemilik) {
        mutableStateOf(uiState.pengaturan.resolvedNamaPemilik())
    }
    var securityAnswerInput by remember { mutableStateOf("") }
    var securityPinConfirmInput by remember { mutableStateOf("") }
    var showOwnerPinText by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showInlineBack) {
            TextButton(
                onClick = onBackToSubMenu,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("back_to_pin_submenu_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Kembali ke Pilihan Menu PIN",
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        val hasOwnerPin = uiState.pengaturan.hasOwnerPin()
        val currentOwnerPinLength = uiState.pengaturan.ownerPin.length.coerceIn(5, 6)

        // Kartu 0: Ubah Nama Pemilik
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurfaceLight),
            border = BorderStroke(1.dp, OutlineWarm),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ubah Nama Pemilik",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EspressoDark
                        )
                        Text(
                            text = "Ditampilkan pada status mode aktif, pilihan akun, kasir, dan laporan shift.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMocha
                        )
                    }
                }

                OutlinedTextField(
                    value = namaPemilikInput,
                    onValueChange = { namaPemilikInput = it },
                    label = { Text("Nama Pemilik") },
                    placeholder = { Text("Misal: Pemilik / Budi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_name_input")
                )

                Button(
                    onClick = { viewModel.updateNamaPemilik(namaPemilikInput) },
                    enabled = namaPemilikInput.trim().isNotBlank() &&
                        namaPemilikInput.trim() != uiState.pengaturan.resolvedNamaPemilik(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_owner_name_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Nama Pemilik", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Kartu 1: Buat atau Ubah PIN Owner
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurfaceLight),
            border = BorderStroke(1.dp, OutlineWarm),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberWarningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasOwnerPin) "Ubah PIN Pemilik (6 Digit)" else "Buat PIN Pemilik (6 Digit)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EspressoDark
                        )
                        Text(
                            text = "Digunakan untuk keluar dari Mode Karyawan dan membuka Menu serta Pengaturan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMocha
                        )
                    }
                    IconButton(
                        onClick = { showOwnerPinText = !showOwnerPinText },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (showOwnerPinText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showOwnerPinText) "Sembunyikan PIN" else "Tampilkan PIN",
                            tint = InkMuted
                        )
                    }
                }

                if (!hasOwnerPin) {
                    Surface(
                        color = AmberWarningContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PIN Pemilik belum dibuat. Masukkan 6 digit PIN Pemilik untuk mengaktifkan penguncian akun dan Mode Karyawan.",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkDark,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Surface(
                        color = MintContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PIN Pemilik aktif ($currentOwnerPinLength digit). Masukkan PIN Pemilik saat ini jika ingin menggantinya.",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                val pinTransformation = if (showOwnerPinText) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                }

                if (hasOwnerPin) {
                    OutlinedTextField(
                        value = oldPinInput,
                        onValueChange = { oldPinInput = it.filter { ch -> ch.isDigit() }.take(currentOwnerPinLength) },
                        label = { Text("PIN Pemilik Lama ($currentOwnerPinLength Digit)") },
                        singleLine = true,
                        visualTransformation = pinTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_old_pin_input")
                    )
                }

                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { newPinInput = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(if (hasOwnerPin) "PIN Pemilik Baru (6 Digit)" else "Buat PIN Pemilik (6 Digit)") },
                    singleLine = true,
                    visualTransformation = pinTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_new_pin_input")
                )

                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { confirmPinInput = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text(if (hasOwnerPin) "Konfirmasi PIN Baru" else "Konfirmasi PIN Pemilik") },
                    singleLine = true,
                    visualTransformation = pinTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_confirm_pin_input")
                )

                if (!hasOwnerPin) {
                    val questionSuggestions = listOf(
                        "Siapa nama ibu kandung Anda?",
                        "Apa nama hewan peliharaan pertama Anda?",
                        "Di kota mana Anda lahir?"
                    )
                    Text(
                        text = "Pertanyaan Keamanan Lupa PIN (Opsional)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = EspressoDark
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        questionSuggestions.forEach { suggestion ->
                            val selected = securityQuestionInput == suggestion
                            Surface(
                                onClick = { securityQuestionInput = suggestion },
                                shape = RoundedCornerShape(50),
                                color = if (selected) MintContainer else SubtleGrayBg,
                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else BorderLight)
                            ) {
                                Text(
                                    text = suggestion,
                                    fontSize = 11.sp,
                                    color = if (selected) EmeraldDeep else InkDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = securityQuestionInput,
                        onValueChange = { securityQuestionInput = it },
                        label = { Text("Pertanyaan Lupa PIN (Opsional)") },
                        placeholder = { Text("Misal: Nama ibu kandung? / Nama hewan peliharaan?") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_register_security_question_input")
                    )
                    OutlinedTextField(
                        value = securityAnswerInput,
                        onValueChange = { securityAnswerInput = it },
                        label = { Text("Jawaban Pertanyaan Lupa PIN") },
                        placeholder = { Text("Jawaban untuk pemulihan PIN") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_register_security_answer_input")
                    )
                }

                Button(
                    onClick = {
                        if (hasOwnerPin) {
                            viewModel.updateOwnerPin(oldPinInput, newPinInput, confirmPinInput) {
                                oldPinInput = ""
                                newPinInput = ""
                                confirmPinInput = ""
                            }
                        } else {
                            viewModel.createOwnerPin(
                                newPin = newPinInput,
                                confirmPin = confirmPinInput,
                                securityQuestion = securityQuestionInput,
                                securityAnswer = securityAnswerInput
                            ) {
                                oldPinInput = ""
                                newPinInput = ""
                                confirmPinInput = ""
                                securityAnswerInput = ""
                            }
                        }
                    },
                    enabled = if (hasOwnerPin) {
                        oldPinInput.length == currentOwnerPinLength && newPinInput.length == 6 && confirmPinInput.length == 6
                    } else {
                        newPinInput.length == 6 &&
                            confirmPinInput.length == 6 &&
                            ((securityQuestionInput.isBlank() && securityAnswerInput.isBlank()) ||
                                (securityQuestionInput.isNotBlank() && securityAnswerInput.isNotBlank()))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_owner_pin_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasOwnerPin) "Simpan PIN Pemilik" else "Buat PIN Pemilik",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (hasOwnerPin) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurfaceLight),
                border = BorderStroke(1.dp, OutlineWarm),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Pertanyaan Keamanan (Lupa PIN)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                    Text(
                        text = if (uiState.pengaturan.securityQuestion.isNotBlank()) {
                            "Pertanyaan aktif: \"${uiState.pengaturan.securityQuestion}\""
                        } else {
                            "Belum diatur. Buat pertanyaan keamanan sendiri untuk fitur Lupa PIN di halaman login."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.pengaturan.securityQuestion.isNotBlank()) EmeraldDeep else AmberWarning
                    )
                    OutlinedTextField(
                        value = securityPinConfirmInput,
                        onValueChange = { securityPinConfirmInput = it.filter { ch -> ch.isDigit() }.take(currentOwnerPinLength) },
                        label = { Text("PIN Pemilik Saat Ini ($currentOwnerPinLength Digit)") },
                        singleLine = true,
                        visualTransformation = if (showOwnerPinText) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_question_pin_input")
                    )
                    OutlinedTextField(
                        value = securityQuestionInput,
                        onValueChange = { securityQuestionInput = it },
                        label = { Text("Pertanyaan Lupa PIN") },
                        placeholder = { Text("Misal: Nama ibu kandung? / Hewan peliharaan?") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_question_input")
                    )
                    OutlinedTextField(
                        value = securityAnswerInput,
                        onValueChange = { securityAnswerInput = it },
                        label = { Text("Jawaban Baru") },
                        placeholder = { Text("Masukkan jawaban pertanyaan") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_answer_input")
                    )
                    Button(
                        onClick = {
                            viewModel.updateOwnerSecurityQuestion(
                                currentPin = securityPinConfirmInput,
                                question = securityQuestionInput,
                                answer = securityAnswerInput
                            ) {
                                securityPinConfirmInput = ""
                                securityAnswerInput = ""
                            }
                        },
                        enabled = securityPinConfirmInput.length == currentOwnerPinLength &&
                            securityQuestionInput.isNotBlank() &&
                            securityAnswerInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_security_question_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Pertanyaan Lupa PIN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun KaryawanPinSubPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    showInlineBack: Boolean,
    onBackToSubMenu: () -> Unit
) {
    var newKaryawanNama by remember { mutableStateOf("") }
    var newKaryawanPin by remember { mutableStateOf("") }
    var editPinTarget by remember { mutableStateOf<Karyawan?>(null) }
    var editPinInput by remember { mutableStateOf("") }
    var deleteKaryawanTarget by remember { mutableStateOf<Karyawan?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showInlineBack) {
            TextButton(
                onClick = onBackToSubMenu,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("back_to_pin_submenu_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Kembali ke Pilihan Menu PIN",
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Kartu: Tambah & Ubah PIN Karyawan
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurfaceLight),
            border = BorderStroke(1.dp, OutlineWarm),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daftar & Ubah PIN Karyawan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EspressoDark
                        )
                        Text(
                            text = "Tambah karyawan baru atau ketuk ikon edit untuk mengubah PIN kasir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMocha
                        )
                    }
                }

                OutlinedTextField(
                    value = newKaryawanNama,
                    onValueChange = { newKaryawanNama = it },
                    label = { Text("Nama Karyawan / Kasir") },
                    placeholder = { Text("Misal: Rina, Budi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("karyawan_name_input")
                )

                OutlinedTextField(
                    value = newKaryawanPin,
                    onValueChange = { newKaryawanPin = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("PIN Kasir (4-6 Digit Angka)") },
                    placeholder = { Text("Misal: 1234") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("karyawan_pin_input")
                )

                Button(
                    onClick = {
                        viewModel.addKaryawan(newKaryawanNama, newKaryawanPin)
                        if (newKaryawanNama.isNotBlank() && newKaryawanPin.length in 4..6) {
                            newKaryawanNama = ""
                            newKaryawanPin = ""
                        }
                    },
                    enabled = newKaryawanNama.isNotBlank() && newKaryawanPin.length in 4..6,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_karyawan_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Karyawan", fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = OutlineWarm, modifier = Modifier.padding(vertical = 4.dp))

                if (uiState.karyawanList.isEmpty()) {
                    Text(
                        text = "Belum ada karyawan terdaftar. Tambahkan nama kasir di atas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMocha
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.karyawanList.forEach { karyawan ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SubtleGrayBg,
                                border = BorderStroke(1.dp, OutlineWarm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (karyawan.isActive) MintContainer else BorderLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = if (karyawan.isActive) EmeraldDeep else InkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = karyawan.nama,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EspressoDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "PIN: ${karyawan.pin} • ${if (karyawan.isActive) "Aktif" else "Nonaktif"}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = if (karyawan.isActive) EmeraldPrimary else InkMuted
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            editPinTarget = karyawan
                                            editPinInput = karyawan.pin
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("edit_karyawan_pin_${karyawan.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Ubah PIN ${karyawan.nama}",
                                            tint = EmeraldPrimary
                                        )
                                    }

                                    Switch(
                                        checked = karyawan.isActive,
                                        onCheckedChange = { viewModel.toggleKaryawanActive(karyawan) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = EmeraldPrimary
                                        )
                                    )

                                    IconButton(
                                        onClick = { deleteKaryawanTarget = karyawan },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("delete_karyawan_${karyawan.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Hapus ${karyawan.nama}",
                                            tint = TerracottaRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editPinTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { editPinTarget = null },
            containerColor = CanvasWhite,
            title = { Text("Ubah PIN ${target.nama}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editPinInput,
                    onValueChange = { editPinInput = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("PIN Baru (4-6 Digit Angka)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_karyawan_pin_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateKaryawanPin(target, editPinInput) {
                            editPinTarget = null
                        }
                    },
                    enabled = editPinInput.length in 4..6,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("dialog_save_karyawan_pin_button")
                ) {
                    Text("Simpan PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { editPinTarget = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }

    deleteKaryawanTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteKaryawanTarget = null },
            title = { Text("Hapus Karyawan?") },
            text = { Text("Karyawan '${target.nama}' akan dihapus dari daftar kasir.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteKaryawan(target)
                        deleteKaryawanTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteKaryawanTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

