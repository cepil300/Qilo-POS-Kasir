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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Badge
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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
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
import com.example.util.QrisDynamicGenerator
import java.io.File
import kotlin.math.roundToLong

private enum class QiloSettingsGroup(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val defaultPage: PengaturanPage,
    val pages: List<PengaturanPage>
) {
    PROFIL_TOKO_STRUK(
        label = "Profil Toko & Struk",
        subtitle = "Identitas, kategori, struk, QRIS & printer",
        icon = Icons.Outlined.Storefront,
        selectedIcon = Icons.Filled.Storefront,
        defaultPage = PengaturanPage.PROFIL_TOKO,
        pages = listOf(
            PengaturanPage.PROFIL_TOKO,
            PengaturanPage.STRUK,
            PengaturanPage.PEMBAYARAN_PAJAK,
            PengaturanPage.KATEGORI,
            PengaturanPage.PERANGKAT
        )
    ),
    AKSES_KARYAWAN(
        label = "Akses & Karyawan",
        subtitle = "PIN pemilik, kasir, mode shift & notifikasi",
        icon = Icons.Outlined.Badge,
        selectedIcon = Icons.Filled.Badge,
        defaultPage = PengaturanPage.KARYAWAN_PIN,
        pages = listOf(
            PengaturanPage.KARYAWAN_PIN,
            PengaturanPage.MODE_SHIFT,
            PengaturanPage.NOTIFIKASI
        )
    ),
    DATA_CLOUD_SYNC(
        label = "Data & Cloud Sync",
        subtitle = "Backoffice, backup lokal, restore & reset",
        icon = Icons.Outlined.CloudSync,
        selectedIcon = Icons.Filled.CloudSync,
        defaultPage = PengaturanPage.CLOUD_SYNC,
        pages = listOf(
            PengaturanPage.CLOUD_SYNC,
            PengaturanPage.RIWAYAT_BACKUP,
            PengaturanPage.RESTORE_DATA,
            PengaturanPage.RESET_DATA
        )
    ),
    SISTEM_APLIKASI(
        label = "Sistem & Aplikasi",
        subtitle = "Tema warna, tata letak, update & info",
        icon = Icons.Outlined.Palette,
        selectedIcon = Icons.Filled.Palette,
        defaultPage = PengaturanPage.TAMPILAN,
        pages = listOf(
            PengaturanPage.TAMPILAN,
            PengaturanPage.TENTANG_APLIKASI
        )
    )
}

private fun PengaturanPage.toQiloGroup(): QiloSettingsGroup = when (this) {
    PengaturanPage.PROFIL_TOKO,
    PengaturanPage.STRUK,
    PengaturanPage.PEMBAYARAN_PAJAK,
    PengaturanPage.KATEGORI,
    PengaturanPage.PERANGKAT -> QiloSettingsGroup.PROFIL_TOKO_STRUK

    PengaturanPage.KARYAWAN_PIN,
    PengaturanPage.MODE_SHIFT,
    PengaturanPage.NOTIFIKASI -> QiloSettingsGroup.AKSES_KARYAWAN

    PengaturanPage.CLOUD_SYNC,
    PengaturanPage.RIWAYAT_BACKUP,
    PengaturanPage.RESTORE_DATA,
    PengaturanPage.RESET_DATA -> QiloSettingsGroup.DATA_CLOUD_SYNC

    PengaturanPage.TAMPILAN,
    PengaturanPage.TENTANG_APLIKASI -> QiloSettingsGroup.SISTEM_APLIKASI
}

private fun PengaturanPage.shortTabLabel(): String = when (this) {
    PengaturanPage.PROFIL_TOKO -> "Profil Toko"
    PengaturanPage.STRUK -> "Struk & Logo"
    PengaturanPage.PEMBAYARAN_PAJAK -> "Pajak & QRIS"
    PengaturanPage.KATEGORI -> "Kategori Menu"
    PengaturanPage.PERANGKAT -> "Printer Bluetooth"
    PengaturanPage.KARYAWAN_PIN -> "Karyawan & PIN"
    PengaturanPage.MODE_SHIFT -> "Mode Shift"
    PengaturanPage.NOTIFIKASI -> "Notifikasi"
    PengaturanPage.CLOUD_SYNC -> "Cloud Backoffice"
    PengaturanPage.RIWAYAT_BACKUP -> "Backup Lokal"
    PengaturanPage.RESTORE_DATA -> "Restore Data"
    PengaturanPage.RESET_DATA -> "Reset Data"
    PengaturanPage.TAMPILAN -> "Tampilan & Tema"
    PengaturanPage.TENTANG_APLIKASI -> "Tentang & Update"
}

private fun PengaturanPage.rowTestTag(): String = when (this) {
    PengaturanPage.CLOUD_SYNC -> "settings_row_cloud_sync"
    PengaturanPage.PROFIL_TOKO -> "settings_row_profil_toko"
    PengaturanPage.KATEGORI -> "settings_row_kategori"
    PengaturanPage.TAMPILAN -> "settings_row_tampilan"
    PengaturanPage.KARYAWAN_PIN -> "settings_row_karyawan_pin"
    PengaturanPage.MODE_SHIFT -> "settings_row_mode_shift"
    PengaturanPage.PEMBAYARAN_PAJAK -> "settings_row_pembayaran_pajak"
    PengaturanPage.STRUK -> "settings_row_struk"
    PengaturanPage.PERANGKAT -> "settings_row_printer"
    PengaturanPage.NOTIFIKASI -> "settings_row_notifikasi"
    PengaturanPage.RIWAYAT_BACKUP -> "settings_row_backup"
    PengaturanPage.RESTORE_DATA -> "settings_row_restore"
    PengaturanPage.RESET_DATA -> "settings_row_reset_data"
    PengaturanPage.TENTANG_APLIKASI -> "settings_row_tentang_aplikasi"
}

private fun PengaturanPage.pageIcon(): ImageVector = when (this) {
    PengaturanPage.CLOUD_SYNC -> Icons.Outlined.CloudSync
    PengaturanPage.PROFIL_TOKO -> Icons.Outlined.Storefront
    PengaturanPage.KARYAWAN_PIN -> Icons.Outlined.Badge
    PengaturanPage.MODE_SHIFT -> Icons.Outlined.PointOfSale
    PengaturanPage.TAMPILAN -> Icons.Outlined.Palette
    PengaturanPage.KATEGORI -> Icons.Outlined.Category
    PengaturanPage.STRUK -> Icons.Outlined.ReceiptLong
    PengaturanPage.PEMBAYARAN_PAJAK -> Icons.Outlined.QrCode2
    PengaturanPage.NOTIFIKASI -> Icons.Outlined.Notifications
    PengaturanPage.RIWAYAT_BACKUP -> Icons.Outlined.CloudDone
    PengaturanPage.RESTORE_DATA -> Icons.Outlined.Restore
    PengaturanPage.PERANGKAT -> Icons.Outlined.Print
    PengaturanPage.RESET_DATA -> Icons.Outlined.RestartAlt
    PengaturanPage.TENTANG_APLIKASI -> Icons.Outlined.Info
}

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

    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showResetPinDialog by remember { mutableStateOf(false) }
    var resetPinInput by remember { mutableStateOf("") }
    var resetPinError by remember { mutableStateOf<String?>(null) }
    var showResetPinText by remember { mutableStateOf(false) }

    val p = uiState.pengaturan

    fun openPageWithPinGate(targetPage: PengaturanPage, currentPage: PengaturanPage?) {
        if (targetPage == PengaturanPage.RESET_DATA) {
            if (currentPage != PengaturanPage.RESET_DATA) {
                resetPinInput = ""
                resetPinError = null
                showResetPinText = false
                showResetPinDialog = true
            }
        } else {
            viewModel.openPage(targetPage)
        }
    }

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
                        title = activeSubPage?.title ?: activePage?.title ?: "Pengaturan Qilo",
                        subtitle = if (activePage == null) p.namaToko.ifBlank { "Qilo" } else activePage.toQiloGroup().label,
                        versionLabel = "v${BuildConfig.VERSION_NAME}",
                        onBack = {
                            when {
                                activeSubPage != null -> viewModel.openKaryawanPinSubPage(null)
                                activePage != null -> viewModel.openPage(null)
                                else -> onNavigateBack()
                            }
                        }
                    )

                    if (activePage == null) {
                        PortraitSettingsOverview(
                            uiState = uiState,
                            onSelectPage = { page -> openPageWithPinGate(page, null) },
                            onShowFeedback = viewModel::showFeedback,
                            onRequestExitApp = { showExitConfirmDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(SubtleGrayBg)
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
                val activeGroup = activePage.toQiloGroup()

                BackHandler(
                    enabled = activePage == PengaturanPage.KARYAWAN_PIN && uiState.karyawanPinSubPage != null
                ) {
                    viewModel.openKaryawanPinSubPage(null)
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    PengaturanTopBar(
                        title = "Pengaturan Qilo POS",
                        subtitle = "${activeGroup.label} • ${activePage.shortTabLabel()}",
                        versionLabel = "v${BuildConfig.VERSION_NAME}",
                        onBack = onNavigateBack
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        // Panel Kiri (~30%): Identitas Toko/Akun + 4 Tab Kategori Vertikal
                        LandscapeCategorySidebar(
                            uiState = uiState,
                            activeGroup = activeGroup,
                            onSelectGroup = { group -> viewModel.openPage(group.defaultPage) },
                            onShowFeedback = viewModel::showFeedback,
                            onRequestExitApp = { showExitConfirmDialog = true },
                            modifier = Modifier
                                .weight(0.30f)
                                .fillMaxHeight()
                        )

                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 1.dp
                        )

                        // Panel Kanan (~70%): Detail Header + Sub-Tab Pills + Kanvas Konten Modular
                        Column(
                            modifier = Modifier
                                .weight(0.70f)
                                .fillMaxHeight()
                                .background(SubtleGrayBg)
                        ) {
                            DetailPaneHeader(
                                activeGroup = activeGroup,
                                activePage = activePage,
                                onSelectSubPage = { page -> openPageWithPinGate(page, activePage) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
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
                            viewModel.openOwnerPinSettings()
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
                            if (viewModel.verifyOwnerPin(resetPinInput)) {
                                showResetPinDialog = false
                                resetPinInput = ""
                                resetPinError = null
                                viewModel.openPage(PengaturanPage.RESET_DATA)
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
}

@Composable
private fun PengaturanTopBar(
    title: String,
    subtitle: String,
    versionLabel: String,
    onBack: () -> Unit
) {
    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                color = SubtleGrayBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = InkDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    color = InkDark,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = InkMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MintContainer,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f))
            ) {
                Text(
                    text = versionLabel,
                    color = EmeraldDeep,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun StoreIdentityCard(
    pengaturan: PengaturanToko,
    modifier: Modifier = Modifier
) {
    val logoBitmap = remember(pengaturan.logoPath) {
        decodeLogoImageBitmapSafely(pengaturan.logoPath)
    }
    val isEmployeeMode = pengaturan.activeRole == "KARYAWAN"
    val roleLabel = if (isEmployeeMode) {
        "Kasir • ${pengaturan.activeKaryawanNama.ifBlank { "Kasir" }}"
    } else {
        "Pemilik • ${pengaturan.resolvedNamaPemilik()}"
    }
    val accountSubtitle = when {
        pengaturan.username.isNotBlank() && pengaturan.userEmail.isNotBlank() ->
            "@${pengaturan.username} • ${pengaturan.userEmail}"
        pengaturan.userEmail.isNotBlank() -> pengaturan.userEmail
        pengaturan.username.isNotBlank() -> "@${pengaturan.username}"
        else -> "Mode Offline / Lokal"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            CanvasWhite
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CanvasWhite,
                    border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.size(48.dp)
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
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = pengaturan.namaToko.ifBlank { "Qilo" },
                        color = InkDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = accountSubtitle,
                        color = InkMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isEmployeeMode) AmberWarningContainer else MintContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isEmployeeMode) AmberWarning.copy(alpha = 0.4f) else EmeraldPrimary.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isEmployeeMode) Icons.Filled.Person else Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = if (isEmployeeMode) AmberWarning else EmeraldDeep,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = roleLabel,
                            color = if (isEmployeeMode) InkDark else EmeraldDeep,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (pengaturan.userId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SubtleGrayBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (pengaturan.autoSyncEnabled) EmeraldPrimary else InkMuted)
                            )
                            Text(
                                text = if (pengaturan.autoSyncEnabled) "Sync" else "Manual",
                                color = InkMuted,
                                fontSize = 10.sp,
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
private fun LandscapeCategorySidebar(
    uiState: PengaturanUiState,
    activeGroup: QiloSettingsGroup,
    onSelectGroup: (QiloSettingsGroup) -> Unit,
    onShowFeedback: (String) -> Unit,
    onRequestExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val p = uiState.pengaturan

    Column(
        modifier = modifier
            .background(CanvasWhite)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StoreIdentityCard(pengaturan = p)

        Text(
            text = "KATEGORI PENGATURAN",
            color = InkMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QiloSettingsGroup.entries.forEach { group ->
                val isSelected = group == activeGroup
                Surface(
                    onClick = { onSelectGroup(group) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MintContainer.copy(alpha = 0.85f) else SubtleGrayBg.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag("settings_tab_${group.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        )

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (isSelected) EmeraldPrimary else CanvasWhite
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) group.selectedIcon else group.icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = group.label,
                                color = if (isSelected) EmeraldDeep else InkDark,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = group.subtitle,
                                color = if (isSelected) EmeraldDeep.copy(alpha = 0.85f) else InkMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_support_qilo_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Support Qilo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            OutlinedButton(
                onClick = onRequestExitApp,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = TerracottaContainer.copy(alpha = 0.25f),
                    contentColor = TerracottaRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_row_exit_app")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Keluar Aplikasi",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun DetailPaneHeader(
    activeGroup: QiloSettingsGroup,
    activePage: PengaturanPage,
    onSelectSubPage: (PengaturanPage) -> Unit
) {
    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (activePage == PengaturanPage.RESET_DATA) TerracottaContainer else MintContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = activePage.pageIcon(),
                        contentDescription = null,
                        tint = if (activePage == PengaturanPage.RESET_DATA) TerracottaRed else EmeraldDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activePage.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Text(
                        text = "${activeGroup.label} • ${activeGroup.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeGroup.pages.forEach { page ->
                    val isSelected = page == activePage
                    val isDanger = page == PengaturanPage.RESET_DATA
                    Surface(
                        onClick = { onSelectSubPage(page) },
                        shape = RoundedCornerShape(50),
                        color = when {
                            isSelected && isDanger -> TerracottaRed
                            isSelected -> EmeraldPrimary
                            isDanger -> TerracottaContainer.copy(alpha = 0.55f)
                            else -> SubtleGrayBg
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                isSelected && isDanger -> TerracottaRed
                                isSelected -> EmeraldPrimary
                                isDanger -> TerracottaRed.copy(alpha = 0.35f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(page.rowTestTag())
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = page.pageIcon(),
                                contentDescription = null,
                                tint = when {
                                    isSelected -> Color.White
                                    isDanger -> TerracottaRed
                                    else -> EmeraldPrimary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = page.shortTabLabel(),
                                color = when {
                                    isSelected -> Color.White
                                    isDanger -> TerracottaRed
                                    else -> InkDark
                                },
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitSettingsOverview(
    uiState: PengaturanUiState,
    onSelectPage: (PengaturanPage) -> Unit,
    onShowFeedback: (String) -> Unit,
    onRequestExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val p = uiState.pengaturan

    fun subtitleFor(page: PengaturanPage): String = when (page) {
        PengaturanPage.CLOUD_SYNC -> {
            val acc = p.userEmail.ifBlank { "Belum masuk akun" }
            val sync = if (p.lastSyncTime > 0L) CurrencyFormatter.formatDateTime(p.lastSyncTime) else "Belum sync"
            "$acc • $sync"
        }
        PengaturanPage.PROFIL_TOKO -> p.namaToko.ifBlank { "Qilo" }
        PengaturanPage.KATEGORI -> "${uiState.kategoriList.size} kategori aktif"
        PengaturanPage.TAMPILAN -> "${AppThemeMode.fromCode(p.themeMode).label} • ${AppAccentTheme.fromCode(p.accentTheme).label}"
        PengaturanPage.KARYAWAN_PIN -> if (p.hasOwnerPin()) {
            "Pemilik: ${p.resolvedNamaPemilik()} • ${uiState.karyawanList.count { it.isActive }} kasir aktif"
        } else {
            "Pemilik: ${p.resolvedNamaPemilik()} • PIN Pemilik belum dibuat"
        }
        PengaturanPage.MODE_SHIFT -> if (p.shiftUseModalAwal) "Menggunakan modal awal" else "Tanpa modal awal"
        PengaturanPage.PEMBAYARAN_PAJAK -> "Pajak ${formatPercentDisplay(p.pajakPersen)}% • Service ${formatPercentDisplay(p.serviceChargePersen)}%"
        PengaturanPage.STRUK -> "Logo, header, footer & live preview"
        PengaturanPage.PERANGKAT -> p.defaultPrinterName.ifBlank { "Pilih printer thermal 58mm" }
        PengaturanPage.NOTIFIKASI -> if (p.notifStokMenipis) "Peringatan stok menipis aktif" else "Nonaktif"
        PengaturanPage.RIWAYAT_BACKUP -> "${uiState.backupFiles.size} file backup lokal"
        PengaturanPage.RESTORE_DATA -> "Pulihkan database dari file .db"
        PengaturanPage.RESET_DATA -> "Hapus transaksi atau reset seluruh data"
        PengaturanPage.TENTANG_APLIKASI -> "Versi v${BuildConfig.VERSION_NAME} • Cek update"
    }

    LazyColumn(
        modifier = modifier.background(SubtleGrayBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StoreIdentityCard(pengaturan = p)
        }

        items(QiloSettingsGroup.entries, key = { it.name }) { group ->
            SettingsSectionGroup(title = group.label.uppercase()) {
                group.pages.forEachIndexed { index, page ->
                    val isDanger = page == PengaturanPage.RESET_DATA
                    SettingsRowItem(
                        icon = page.pageIcon(),
                        title = page.title,
                        subtitle = subtitleFor(page),
                        isSelected = false,
                        onClick = { onSelectPage(page) },
                        testTag = page.rowTestTag(),
                        titleColor = if (isDanger) TerracottaRed else if (page == PengaturanPage.RIWAYAT_BACKUP) EmeraldPrimary else InkDark,
                        iconBgColor = if (isDanger) TerracottaContainer.copy(alpha = 0.65f) else MintContainer,
                        iconTintColor = if (isDanger) TerracottaRed else EmeraldPrimary
                    )
                    if (index < group.pages.lastIndex) {
                        SettingsRowDivider()
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    shape = RoundedCornerShape(14.dp),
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

                OutlinedButton(
                    onClick = onRequestExitApp,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CanvasWhite,
                        contentColor = TerracottaRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_row_exit_app")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keluar Aplikasi",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun QiloElevatedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = CanvasWhite,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun QiloCardHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconBgColor: Color = MintContainer,
    iconTintColor: Color = EmeraldDeep,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
        color = MaterialTheme.colorScheme.outlineVariant,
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
            .heightIn(min = 56.dp)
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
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
            isPortrait = isPortrait,
            onCloudLoggedOut = onCloudLoggedOut
        )
        PengaturanPage.PROFIL_TOKO -> ProfilTokoPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.KARYAWAN_PIN -> KaryawanPinPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.MODE_SHIFT -> ModeShiftPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.TAMPILAN -> TampilanPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.KATEGORI -> KategoriManagementPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.STRUK -> StrukSettingsPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.PEMBAYARAN_PAJAK -> PembayaranPajakPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.NOTIFIKASI -> NotifikasiPanel(uiState = uiState, viewModel = viewModel)
        PengaturanPage.RIWAYAT_BACKUP -> RiwayatBackupPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.RESTORE_DATA -> RestoreDataPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.PERANGKAT -> DevicePrinterPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.RESET_DATA -> ResetDataPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
        PengaturanPage.TENTANG_APLIKASI -> TentangAplikasiPanel(uiState = uiState, viewModel = viewModel, isPortrait = isPortrait)
    }
}

@Composable
private fun CloudSyncPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean,
    onCloudLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val p = uiState.pengaturan
    val isOwnerRole = p.activeRole.equals("OWNER", ignoreCase = true)
    val isCloudAccount = p.userId.isNotBlank() && !p.userId.startsWith("local-skip")

    var showConfirmLogout by remember { mutableStateOf(false) }
    var showChangeUsernameDialog by remember { mutableStateOf(false) }
    var showChangeEmailDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(p.userId) {
        if (isCloudAccount) {
            viewModel.syncAuthenticatedEmail(context = context, refreshFromServer = true)
        }
    }

    val lastSyncDisplay = if (p.lastSyncTime > 0L) {
        CurrencyFormatter.formatDateTime(p.lastSyncTime)
    } else {
        "Belum pernah disinkronkan"
    }

    @Composable
    fun AccountSummaryCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.AccountCircle,
                title = if (p.username.isNotBlank()) "Akun Terdaftar (@${p.username})" else "Akun Cloud Backoffice",
                subtitle = p.userEmail.ifBlank { "Belum masuk akun" }
            )

            if (isOwnerRole) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Manajemen Akun",
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )

                    Surface(
                        onClick = {
                            viewModel.clearAccountActionFeedback()
                            showChangeUsernameDialog = true
                        },
                        enabled = isCloudAccount && !uiState.isChangingUsername && !uiState.isChangingEmail && !uiState.isChangingPassword,
                        shape = RoundedCornerShape(14.dp),
                        color = CanvasWhite,
                        border = BorderStroke(
                            1.dp,
                            if (isCloudAccount) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("account_change_username_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MintContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = "Ganti Username",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Ganti Username",
                                    color = if (isCloudAccount) InkDark else InkMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isCloudAccount) {
                                        p.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "Perbarui username akun"
                                    } else {
                                        "Login akun cloud untuk mengganti username"
                                    },
                                    color = InkMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Ganti Username",
                                tint = InkMuted
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            viewModel.clearAccountActionFeedback()
                            showChangeEmailDialog = true
                        },
                        enabled = isCloudAccount && !uiState.isChangingEmail && !uiState.isChangingPassword && !uiState.isChangingUsername,
                        shape = RoundedCornerShape(14.dp),
                        color = CanvasWhite,
                        border = BorderStroke(
                            1.dp,
                            if (isCloudAccount) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("account_change_email_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MintContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.AlternateEmail,
                                        contentDescription = "Ganti Email",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Ganti Email",
                                    color = if (isCloudAccount) InkDark else InkMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isCloudAccount) {
                                        p.userEmail.ifBlank { "Perbarui alamat email akun" }
                                    } else {
                                        "Login akun cloud untuk mengganti email"
                                    },
                                    color = InkMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = InkMuted
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            viewModel.clearAccountActionFeedback()
                            showChangePasswordDialog = true
                        },
                        enabled = isCloudAccount && !uiState.isChangingPassword && !uiState.isChangingEmail && !uiState.isChangingUsername,
                        shape = RoundedCornerShape(14.dp),
                        color = CanvasWhite,
                        border = BorderStroke(
                            1.dp,
                            if (isCloudAccount) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("account_change_password_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MintContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Ganti Password",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Ganti Password",
                                    color = if (isCloudAccount) InkDark else InkMuted,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isCloudAccount) {
                                        "Verifikasi password lama sebelum mengubah"
                                    } else {
                                        "Login akun cloud untuk mengganti password"
                                    },
                                    color = InkMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = InkMuted
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SubtleGrayBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = lastSyncDisplay,
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
                Spacer(modifier = Modifier.width(12.dp))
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

    @Composable
    fun CloudActionsCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.CloudSync,
                title = "Kontrol Sinkronisasi & Sesi",
                subtitle = "Perbarui data dua arah dengan Web Backoffice Supabase."
            )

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
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            AccountSummaryCard()
            CloudActionsCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                AccountSummaryCard(modifier = Modifier.weight(0.56f))
                CloudActionsCard(modifier = Modifier.weight(0.44f))
            }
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

    if (showChangeEmailDialog && isOwnerRole) {
        ChangeEmailDialog(
            currentEmail = p.userEmail,
            isLoading = uiState.isChangingEmail,
            errorMessage = uiState.accountActionError,
            onDismiss = {
                if (!uiState.isChangingEmail) {
                    viewModel.clearAccountActionFeedback()
                    showChangeEmailDialog = false
                }
            },
            onSubmit = { newEmail ->
                viewModel.clearAccountActionFeedback()
                viewModel.changeEmail(newEmail = newEmail, context = context) {
                    showChangeEmailDialog = false
                }
            }
        )
    }

    if (showChangePasswordDialog && isOwnerRole) {
        ChangePasswordDialog(
            isLoading = uiState.isChangingPassword,
            errorMessage = uiState.accountActionError,
            onDismiss = {
                if (!uiState.isChangingPassword) {
                    viewModel.clearAccountActionFeedback()
                    showChangePasswordDialog = false
                }
            },
            onSubmit = { currentPassword, newPassword, confirmPassword ->
                viewModel.clearAccountActionFeedback()
                viewModel.changePassword(
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword,
                    context = context
                ) {
                    showChangePasswordDialog = false
                }
            }
        )
    }

    if (showChangeUsernameDialog && isOwnerRole) {
        ChangeUsernameDialog(
            currentUsername = p.username,
            isLoading = uiState.isChangingUsername,
            errorMessage = uiState.accountActionError,
            onDismiss = {
                if (!uiState.isChangingUsername) {
                    viewModel.clearAccountActionFeedback()
                    showChangeUsernameDialog = false
                }
            },
            onSubmit = { newUsername ->
                viewModel.clearAccountActionFeedback()
                viewModel.changeUsername(newUsername = newUsername, context = context) {
                    showChangeUsernameDialog = false
                }
            }
        )
    }
}

@Composable
private fun ChangeUsernameDialog(
    currentUsername: String,
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var newUsernameInput by remember { mutableStateOf("") }
    val cleanNewUsername = newUsernameInput.trim().lowercase()
    val cleanCurrentUsername = currentUsername.trim().lowercase()
    val isUsernameValidFormat = remember(cleanNewUsername) {
        Regex("^[a-z0-9._-]{3,30}$").matches(cleanNewUsername)
    }
    val isDifferentFromCurrent = cleanCurrentUsername.isBlank() || cleanNewUsername != cleanCurrentUsername
    val canSubmit = !isLoading && cleanNewUsername.isNotBlank() && isUsernameValidFormat && isDifferentFromCurrent

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CanvasWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = EmeraldPrimary
                )
                Text(
                    text = "Ganti Username Akun",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = if (cleanCurrentUsername.isNotBlank()) "@$cleanCurrentUsername" else "-",
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Username Saat Ini") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_username_current_display")
                )

                OutlinedTextField(
                    value = newUsernameInput,
                    onValueChange = { raw ->
                        newUsernameInput = raw.filter { !it.isWhitespace() }.lowercase()
                    },
                    label = { Text("Username Baru") },
                    placeholder = { Text("contoh: kopiqilo") },
                    singleLine = true,
                    enabled = !isLoading,
                    isError = newUsernameInput.isNotBlank() && (!isUsernameValidFormat || !isDifferentFromCurrent),
                    supportingText = when {
                        newUsernameInput.isNotBlank() && !isUsernameValidFormat -> {
                            { Text("Minimal 3-30 karakter (huruf kecil, angka, titik, _ atau -).") }
                        }
                        newUsernameInput.isNotBlank() && !isDifferentFromCurrent -> {
                            { Text("Username baru harus berbeda dari username saat ini.") }
                        }
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_username_new_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintContainer,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Username digunakan untuk masuk ke akun cloud bersama password Anda.",
                            color = EmeraldDeep,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TerracottaContainer,
                        border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = errorMessage,
                            color = TerracottaRed,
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
                onClick = { onSubmit(cleanNewUsername) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_username_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menyimpan...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_username_cancel_button")
            ) {
                Text("Batal", color = InkMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun ChangeEmailDialog(
    currentEmail: String,
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var newEmailInput by remember { mutableStateOf("") }
    val cleanNewEmail = newEmailInput.trim().lowercase()
    val isEmailValidFormat = remember(cleanNewEmail) {
        Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(cleanNewEmail)
    }
    val isDifferentFromCurrent = currentEmail.isBlank() ||
        !cleanNewEmail.equals(currentEmail.trim(), ignoreCase = true)
    val canSubmit = !isLoading && cleanNewEmail.isNotBlank() && isEmailValidFormat && isDifferentFromCurrent

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CanvasWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AlternateEmail,
                    contentDescription = null,
                    tint = EmeraldPrimary
                )
                Text(
                    text = "Ganti Email Akun",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = currentEmail.ifBlank { "-" },
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Email Saat Ini") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_email_current_display")
                )

                OutlinedTextField(
                    value = newEmailInput,
                    onValueChange = { newEmailInput = it },
                    label = { Text("Email Baru") },
                    placeholder = { Text("contoh@domain.com") },
                    singleLine = true,
                    enabled = !isLoading,
                    isError = newEmailInput.isNotBlank() && (!isEmailValidFormat || !isDifferentFromCurrent),
                    supportingText = when {
                        newEmailInput.isNotBlank() && !isEmailValidFormat -> {
                            { Text("Masukkan alamat email yang valid.") }
                        }
                        newEmailInput.isNotBlank() && !isDifferentFromCurrent -> {
                            { Text("Email baru harus berbeda dari email saat ini.") }
                        }
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_email_new_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintContainer,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tautan konfirmasi akan dikirim ke alamat email baru Anda. Klik tautan tersebut untuk mengaktifkan email baru.",
                            color = EmeraldDeep,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TerracottaContainer,
                        border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = errorMessage,
                            color = TerracottaRed,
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
                onClick = { onSubmit(cleanNewEmail) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_email_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mengirim...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Kirim Konfirmasi", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_email_cancel_button")
            ) {
                Text("Batal", color = InkMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (currentPassword: String, newPassword: String, confirmPassword: String) -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var showCurrentPassword by remember { mutableStateOf(false) }
    var showNewPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    val isNewLengthValid = newPassword.length >= 6
    val isSameAsCurrent = newPassword.isNotEmpty() && newPassword == currentPassword
    val isConfirmMatch = confirmPassword.isNotEmpty() && confirmPassword == newPassword
    val canSubmit = !isLoading &&
        currentPassword.isNotEmpty() &&
        isNewLengthValid &&
        !isSameAsCurrent &&
        isConfirmMatch

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CanvasWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = EmeraldPrimary
                )
                Text(
                    text = "Ganti Password Akun",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text("Password Lama") },
                    singleLine = true,
                    enabled = !isLoading,
                    visualTransformation = if (showCurrentPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showCurrentPassword = !showCurrentPassword },
                            modifier = Modifier.testTag("change_password_current_toggle")
                        ) {
                            Icon(
                                imageVector = if (showCurrentPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showCurrentPassword) "Sembunyikan password lama" else "Tampilkan password lama",
                                tint = InkMuted
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_current_input")
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Password Baru (Min. 6 Karakter)") },
                    singleLine = true,
                    enabled = !isLoading,
                    isError = newPassword.isNotEmpty() && (!isNewLengthValid || isSameAsCurrent),
                    supportingText = when {
                        newPassword.isNotEmpty() && !isNewLengthValid -> {
                            { Text("Minimal 6 karakter.") }
                        }
                        isSameAsCurrent -> {
                            { Text("Password baru harus berbeda dari password lama.") }
                        }
                        else -> null
                    },
                    visualTransformation = if (showNewPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showNewPassword = !showNewPassword },
                            modifier = Modifier.testTag("change_password_new_toggle")
                        ) {
                            Icon(
                                imageVector = if (showNewPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showNewPassword) "Sembunyikan password baru" else "Tampilkan password baru",
                                tint = InkMuted
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_new_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi Password Baru") },
                    singleLine = true,
                    enabled = !isLoading,
                    isError = confirmPassword.isNotEmpty() && !isConfirmMatch,
                    supportingText = if (confirmPassword.isNotEmpty() && !isConfirmMatch) {
                        { Text("Konfirmasi password tidak cocok.") }
                    } else null,
                    visualTransformation = if (showConfirmPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = { showConfirmPassword = !showConfirmPassword },
                            modifier = Modifier.testTag("change_password_confirm_toggle")
                        ) {
                            Icon(
                                imageVector = if (showConfirmPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showConfirmPassword) "Sembunyikan konfirmasi password" else "Tampilkan konfirmasi password",
                                tint = InkMuted
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_confirm_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TerracottaContainer,
                        border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = errorMessage,
                            color = TerracottaRed,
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
                onClick = { onSubmit(currentPassword, newPassword, confirmPassword) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_password_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menyimpan...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Simpan Password", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_password_cancel_button")
            ) {
                Text("Batal", color = InkMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun TentangAplikasiPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
) {
    val context = LocalContext.current
    val saweriaUrl = "https://saweria.co/adiev"
    val whatsappUrl = ""
    val instagramUrl = "https://www.instagram.com/adievmo/"
    val threadsUrl = "https://www.threads.com/@adievmo"
    val emailAddress = "support@qilopos.web.id"
    val updateCoordinatorState by AppUpdateCoordinator.state.collectAsStateWithLifecycle()
    val pendingUpdate = updateCoordinatorState.updateInfo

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

    @Composable
    fun BrandAndUpdatesColumn(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            QiloElevatedCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SubtleGrayBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        color = InkMuted,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = { openExternalUrl(saweriaUrl, "Saweria") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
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
                            fontSize = 14.sp
                        )
                    }
                }
            }

            QiloElevatedCard(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = !uiState.isCheckingUpdate) {
                        viewModel.checkForAppUpdate()
                    }
                    .testTag("about_check_updates_row")
            ) {
                QiloCardHeader(
                    icon = Icons.Filled.Download,
                    title = "Pembaruan Aplikasi",
                    subtitle = when {
                        uiState.isCheckingUpdate -> "Memeriksa pembaruan..."
                        pendingUpdate != null -> "Tersedia pembaruan ${pendingUpdate.tagName} • Ketuk untuk update"
                        else -> "Ketuk untuk cek rilis terbaru Qilo POS & Kasir"
                    },
                    iconBgColor = if (pendingUpdate != null) MintContainer else SubtleGrayBg,
                    iconTintColor = if (pendingUpdate != null) EmeraldPrimary else EmeraldDeep,
                    trailing = {
                        if (uiState.isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = EmeraldPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Periksa Pembaruan Aplikasi",
                                tint = if (pendingUpdate != null) EmeraldPrimary else InkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            }
        }
    }

    @Composable
    fun StoryAndSocialColumn(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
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
                lineHeight = 21.sp
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            BrandAndUpdatesColumn()
            StoryAndSocialColumn()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                BrandAndUpdatesColumn(modifier = Modifier.weight(0.42f))
                StoryAndSocialColumn(modifier = Modifier.weight(0.58f))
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
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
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

    @Composable
    fun LogoBrandCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Filled.Image,
                title = "Logo Kedai",
                subtitle = "Tampil di identitas & struk"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = SubtleGrayBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(104.dp)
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
                                tint = InkMuted,
                                modifier = Modifier.size(34.dp)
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
                    onClick = launchImagePicker,
                    enabled = !uiState.isSavingLogo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profil_remove_logo_button")
                    ) {
                        Text("Hapus", color = TerracottaRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    @Composable
    fun StoreDetailsFormCard(modifier: Modifier = Modifier) {
        val isOwnerRole = p.activeRole.equals("OWNER", ignoreCase = true)
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.Storefront,
                title = "Identitas & Informasi Toko",
                subtitle = "Ditampilkan di header aplikasi, laporan & struk pelanggan"
            )

            if (!isOwnerRole) {
                OutlinedTextField(
                    value = p.namaToko,
                    onValueChange = viewModel::onNamaTokoChange,
                    label = { Text("Nama Coffee Shop") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profil_store_name_input")
                )
            } else if (isPortrait) {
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
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = p.namaPemilik,
                        onValueChange = viewModel::onNamaPemilikChange,
                        label = { Text("Nama Pemilik") },
                        placeholder = { Text("Misal: Pemilik / Budi") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profil_owner_name_input")
                    )

                    OutlinedTextField(
                        value = p.namaToko,
                        onValueChange = viewModel::onNamaTokoChange,
                        label = { Text("Nama Coffee Shop") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profil_store_name_input")
                    )
                }
            }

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
                shape = RoundedCornerShape(14.dp),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            LogoBrandCard()
            StoreDetailsFormCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                LogoBrandCard(modifier = Modifier.weight(0.36f))
                StoreDetailsFormCard(modifier = Modifier.weight(0.64f))
            }
        }
    }
}

@Composable
private fun TampilanPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
) {
    val p = uiState.pengaturan
    val selectedMode = AppThemeMode.fromCode(p.themeMode)
    val selectedAccent = AppAccentTheme.fromCode(p.accentTheme)
    val isGrid = p.defaultKasirGrid

    @Composable
    fun ModeAndLayoutColumn(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            QiloElevatedCard {
                QiloCardHeader(
                    icon = Icons.Outlined.SettingsBrightness,
                    title = "Mode Tema",
                    subtitle = "Sesuaikan tampilan terang atau gelap"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        val isSelected = selectedMode == mode
                        val modeIcon = when (mode) {
                            AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                            AppThemeMode.DARK -> Icons.Outlined.DarkMode
                            AppThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                        }

                        Surface(
                            onClick = { viewModel.onThemeModeChange(mode.code) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MintContainer.copy(alpha = 0.65f) else SubtleGrayBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_mode_${mode.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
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
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = mode.description,
                                        color = InkMuted,
                                        fontSize = 11.sp
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Aktif",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            QiloElevatedCard {
                QiloCardHeader(
                    icon = Icons.Filled.GridView,
                    title = "Tata Letak Menu Kasir",
                    subtitle = "Tampilan default daftar produk di Kasir"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { viewModel.onDefaultKasirGridChange(false) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (!isGrid) MintContainer else SubtleGrayBg,
                        border = BorderStroke(
                            1.dp,
                            if (!isGrid) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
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
                        border = BorderStroke(
                            1.dp,
                            if (isGrid) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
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
    fun AccentColorsCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.Palette,
                title = "Warna Tema",
                subtitle = "Pilih warna aksen utama yang diterapkan ke tombol, ikon, dan indikator aplikasi."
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
                                color = if (isSelected) MintContainer.copy(alpha = 0.75f) else SubtleGrayBg,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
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
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            ModeAndLayoutColumn()
            AccentColorsCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                ModeAndLayoutColumn(modifier = Modifier.weight(0.46f))
                AccentColorsCard(modifier = Modifier.weight(0.54f))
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
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        QiloElevatedCard {
            QiloCardHeader(
                icon = Icons.Outlined.Notifications,
                title = "Notifikasi & Peringatan Toko",
                subtitle = "Kelola pengingat operasional harian di halaman Beranda"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SubtleGrayBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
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
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        QiloElevatedCard {
            QiloCardHeader(
                icon = Icons.Outlined.PointOfSale,
                title = "Pengaturan Mode Shift Kasir",
                subtitle = "Tentukan alur kas laci saat kasir membuka dan menutup shift"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SubtleGrayBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
}

@Composable
private fun RiwayatBackupPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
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

    @Composable
    fun BackupControlsCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.FolderOpen,
                title = "Lokasi Penyimpanan Backup",
                subtitle = if (hasCustomFolder) {
                    "Lokasi manual dipilih pengguna"
                } else {
                    "Otomatis tersimpan di internal handphone"
                }
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SubtleGrayBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentLocationLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 10.dp)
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
                    shape = RoundedCornerShape(12.dp),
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

            Button(
                onClick = { viewModel.backupNow(context) },
                enabled = !uiState.isBackingUp,
                shape = RoundedCornerShape(14.dp),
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
        }
    }

    @Composable
    fun BackupListCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.History,
                title = "Riwayat File Backup (${uiState.backupFiles.size})",
                subtitle = "Bagikan, pulihkan, atau kelola cadangan database"
            )

            if (uiState.backupFiles.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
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
                        text = "Ketuk tombol Buat Backup Sekarang untuk menyimpan cadangan ke penyimpanan internal atau folder pilihan.",
                        color = InkMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.backupFiles.forEach { backup ->
                        Surface(
                            color = SubtleGrayBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Bagikan Backup",
                                        tint = EmeraldPrimary
                                    )
                                }
                                IconButton(
                                    onClick = { pendingRestore = backup },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Restore,
                                        contentDescription = "Restore Backup Ini",
                                        tint = InkDark
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteBackup(context, backup.filePath) },
                                    modifier = Modifier.size(44.dp)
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
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            BackupControlsCard()
            BackupListCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                BackupControlsCard(modifier = Modifier.weight(0.45f))
                BackupListCard(modifier = Modifier.weight(0.55f))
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
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
) {
    val context = LocalContext.current
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreFromUri(context, uri)
        }
    }

    @Composable
    fun PickBackupFileCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.Restore,
                title = "Pulihkan Data dari File Backup (.db)",
                subtitle = "Pilih file backup Qilo (.db) dari penyimpanan perangkat Anda."
            )

            OutlinedButton(
                onClick = { openBackupLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                enabled = !uiState.isRestoring,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_restore_file_button")
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pilih File Backup dari Penyimpanan", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    @Composable
    fun QuickRestoreListCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.History,
                title = "Atau Pulihkan dari Daftar Backup",
                subtitle = "Daftar file backup lokal terbaru yang tersedia"
            )

            if (uiState.backupFiles.isEmpty()) {
                Text(
                    text = "Belum ada file backup lokal tersedia.",
                    color = InkMuted,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.backupFiles.take(5).forEach { backup ->
                        Surface(
                            onClick = { viewModel.restoreFromBackupFile(context, backup.filePath) },
                            shape = RoundedCornerShape(12.dp),
                            color = SubtleGrayBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            PickBackupFileCard()
            if (uiState.backupFiles.isNotEmpty()) {
                QuickRestoreListCard()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                PickBackupFileCard(modifier = Modifier.weight(0.46f))
                QuickRestoreListCard(modifier = Modifier.weight(0.54f))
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        QiloElevatedCard {
            QiloCardHeader(
                icon = Icons.Outlined.Category,
                title = "Manajemen Kategori Menu",
                subtitle = "Urutan kategori otomatis diterapkan pada filter chip di layar Kasir & Menu."
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("add_kategori_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.kategoriList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada kategori menu.", color = TextSecondaryMocha)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(uiState.kategoriList, key = { _, kat -> kat.id }) { index, kategori ->
                        Surface(
                            color = SubtleGrayBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    shape = RoundedCornerShape(10.dp),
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
                                    modifier = Modifier.size(44.dp)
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
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Turunkan urutan",
                                        tint = if (index < uiState.kategoriList.lastIndex) EspressoDark else TextSecondaryMocha.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = { editingKategori = kategori },
                                    modifier = Modifier.size(44.dp)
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
                                    modifier = Modifier.size(44.dp)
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
            containerColor = CanvasWhite,
            title = { Text("Ubah Nama Kategori", fontWeight = FontWeight.Bold) },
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
            containerColor = CanvasWhite,
            title = { Text("Hapus Kategori '${kat.nama}'?", fontWeight = FontWeight.Bold) },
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

    if (isPortrait) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StrukFormContent(
                uiState = uiState,
                viewModel = viewModel,
                onPickLogo = launchImagePicker,
                isWide = false
            )
            QiloElevatedCard {
                QiloCardHeader(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Live Preview Struk"
                )
                ReceiptPreviewCard(
                    transaksiWithDetails = sampleTransaksi,
                    showIngredientsBreakdown = false,
                    pengaturanToko = uiState.pengaturan
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StrukFormContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickLogo = launchImagePicker,
                    isWide = true
                )
            }

            QiloElevatedCard(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
            ) {
                QiloCardHeader(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Live Preview Struk",
                    subtitle = "Pratinjau langsung hasil cetak thermal 58mm"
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

@Composable
private fun StrukFormContent(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    onPickLogo: () -> Unit,
    isWide: Boolean
) {
    val context = LocalContext.current
    val p = uiState.pengaturan
    val logoBitmap = remember(p.logoPath) {
        decodeLogoImageBitmapSafely(p.logoPath)
    }

    QiloElevatedCard {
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
                    style = MaterialTheme.typography.bodySmall,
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
                color = SubtleGrayBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                shape = RoundedCornerShape(12.dp),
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

    QiloElevatedCard {
        QiloCardHeader(
            icon = Icons.Outlined.ReceiptLong,
            title = "Teks Header & Footer Struk",
            subtitle = "Informasi toko yang tercetak pada setiap transaksi"
        )

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = p.namaToko,
                    onValueChange = viewModel::onNamaTokoChange,
                    label = { Text("Nama Coffee Shop") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_store_name_input")
                )

                OutlinedTextField(
                    value = p.headerTambahan,
                    onValueChange = viewModel::onHeaderTambahanChange,
                    label = { Text("Header Tambahan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_store_header_input")
                )
            }
        } else {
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
                value = p.headerTambahan,
                onValueChange = viewModel::onHeaderTambahanChange,
                label = { Text("Header Tambahan (Opsional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_store_header_input")
            )
        }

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
            shape = RoundedCornerShape(14.dp),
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
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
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

    @Composable
    fun TaxServiceCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.ReceiptLong,
                title = "Persentase Biaya Tambahan",
                subtitle = "Diterapkan otomatis pada perhitungan checkout kasir"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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

            Surface(
                color = SubtleGrayBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 2.dp))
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
                shape = RoundedCornerShape(14.dp),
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

    var qrisPayloadInput by remember { mutableStateOf(p.qrisStaticPayload) }
    LaunchedEffect(p.qrisStaticPayload) {
        if (qrisPayloadInput != p.qrisStaticPayload) {
            qrisPayloadInput = p.qrisStaticPayload
        }
    }
    val savedPayloadValidation = remember(p.qrisStaticPayload) {
        if (p.qrisStaticPayload.isBlank()) null else QrisDynamicGenerator.validatePayload(p.qrisStaticPayload)
    }
    val draftPayloadValidation = remember(qrisPayloadInput) {
        if (qrisPayloadInput.isBlank()) null else QrisDynamicGenerator.validatePayload(qrisPayloadInput)
    }
    val generatedPayloadPreviewBitmap = remember(p.qrisStaticPayload, savedPayloadValidation) {
        if (savedPayloadValidation?.isValid == true) {
            QrisDynamicGenerator.generateQrBitmap(savedPayloadValidation.normalizedPayload, 480)?.asImageBitmap()
        } else null
    }

    @Composable
    fun QrisCard(modifier: Modifier = Modifier) {
        val isDynamicActive = savedPayloadValidation?.isValid == true
        val previewBitmap = generatedPayloadPreviewBitmap ?: qrisBitmap
        val statusText = when {
            isDynamicActive -> "QRIS Dinamis Aktif"
            qrisBitmap != null -> "Mode QRIS Statis (Gambar)"
            else -> "Belum Dikonfigurasi"
        }
        val statusContainerColor = when {
            isDynamicActive -> MintContainer
            qrisBitmap != null -> AmberWarningContainer
            else -> SubtleGrayBg
        }
        val statusContentColor = when {
            isDynamicActive -> EmeraldDeep
            qrisBitmap != null -> AmberWarning
            else -> InkMuted
        }

        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.QrCode2,
                title = "QRIS Statis & Konversi Dinamis",
                subtitle = "Unggah gambar QRIS atau tempel payload agar nominal terisi otomatis saat checkout"
            )

            Surface(
                color = statusContainerColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isDynamicActive) Icons.Filled.CheckCircle else Icons.Outlined.QrCode2,
                        contentDescription = null,
                        tint = statusContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusContentColor
                        )
                        val merchantDesc = listOfNotNull(
                            savedPayloadValidation?.merchantName,
                            savedPayloadValidation?.merchantCity
                        ).joinToString(" • ")
                        if (merchantDesc.isNotBlank()) {
                            Text(
                                text = merchantDesc,
                                fontSize = 11.sp,
                                color = InkDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                color = if (previewBitmap != null) CanvasWhite else SubtleGrayBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 250.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Preview QRIS Toko",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 150.dp, max = 220.dp)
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
                                text = "Belum ada gambar atau payload QRIS",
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
                    shape = RoundedCornerShape(12.dp),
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
                        Text("Membaca QR...")
                    } else {
                        Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (qrisBitmap == null) "Upload & Baca QRIS" else "Ganti Gambar QRIS")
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
                        Text("Hapus Gambar", color = TerracottaRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "String Payload QRIS Statis (EMVCo)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = InkDark
            )

            OutlinedTextField(
                value = qrisPayloadInput,
                onValueChange = { qrisPayloadInput = it },
                label = { Text("Payload QRIS (000201...)") },
                placeholder = { Text("Otomatis terisi dari gambar atau tempel manual") },
                minLines = 2,
                maxLines = 4,
                isError = qrisPayloadInput.isNotBlank() && draftPayloadValidation?.isValid == false,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qris_static_payload_input")
            )

            when {
                qrisPayloadInput.isBlank() -> {
                    Text(
                        text = "Tip: Saat mengunggah gambar QRIS di atas, sistem otomatis membaca string EMVCo untuk mengaktifkan nominal dinamis.",
                        fontSize = 11.sp,
                        color = InkMuted
                    )
                }
                draftPayloadValidation?.isValid == true -> {
                    val infoSuffix = listOfNotNull(
                        draftPayloadValidation.merchantName,
                        draftPayloadValidation.merchantCity
                    ).joinToString(" • ")
                    Text(
                        text = if (infoSuffix.isNotBlank()) {
                            "Valid EMVCo QRIS • CRC-16 OK ($infoSuffix)"
                        } else {
                            "Valid EMVCo QRIS • Checksum CRC-16 cocok"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldPrimary
                    )
                }
                else -> {
                    Text(
                        text = draftPayloadValidation?.errorMessage ?: "Format QRIS tidak valid.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TerracottaRed
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { viewModel.saveQrisStaticPayload(qrisPayloadInput) },
                    enabled = qrisPayloadInput.isNotBlank() && draftPayloadValidation?.isValid == true,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_qris_payload_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Payload QRIS", fontWeight = FontWeight.Bold)
                }

                if (p.qrisStaticPayload.isNotBlank() || qrisPayloadInput.isNotBlank()) {
                    TextButton(
                        onClick = {
                            qrisPayloadInput = ""
                            if (p.qrisStaticPayload.isNotBlank()) {
                                viewModel.clearQrisStaticPayload()
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_qris_payload_button")
                    ) {
                        Text("Hapus", color = TerracottaRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            TaxServiceCard()
            QrisCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                TaxServiceCard(modifier = Modifier.weight(0.54f))
                QrisCard(modifier = Modifier.weight(0.46f))
            }
        }
    }
}

@Composable
private fun DevicePrinterPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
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

    @Composable
    fun ActivePrinterCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.Print,
                title = "Printer Thermal Bluetooth Default (58mm)",
                subtitle = "PERANGKAT AKTIF"
            )

            Surface(
                color = SubtleGrayBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!hasBtPermission) {
                            permissionLauncher.launch(BluetoothPrinterHelper.requiredPermissions())
                        } else {
                            loadPairedPrinters()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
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
                    shape = RoundedCornerShape(14.dp),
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
        }
    }

    @Composable
    fun PairedPrintersListCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Filled.Bluetooth,
                title = "Perangkat Bluetooth Ter-Pairing",
                subtitle = "Ketuk salah satu printer untuk menjadikannya default"
            )

            if (!showPrinterList) {
                Text(
                    text = "Tekan tombol \"Pilih Printer\" untuk memindai daftar perangkat Bluetooth yang sudah di-pairing pada tablet/HP ini.",
                    color = InkMuted,
                    fontSize = 13.sp
                )
            } else {
                if (btStatusMessage != null) {
                    Text(
                        text = btStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TerracottaRed
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pairedPrinters.forEach { device ->
                        val isSelected = device.address == p.defaultPrinterAddress
                        Surface(
                            color = if (isSelected) SageGreenContainer else SubtleGrayBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) SageGreen else MaterialTheme.colorScheme.outlineVariant
                            ),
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
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isPortrait) {
            ActivePrinterCard()
            if (showPrinterList) {
                PairedPrintersListCard()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                ActivePrinterCard(modifier = Modifier.weight(0.52f))
                PairedPrintersListCard(modifier = Modifier.weight(0.48f))
            }
        }
    }
}

@Composable
private fun ResetDataPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean
) {
    val context = LocalContext.current
    var showResetTransaksiConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        QiloElevatedCard(
            containerColor = TerracottaContainer.copy(alpha = 0.28f),
            borderColor = TerracottaRed.copy(alpha = 0.35f)
        ) {
            QiloCardHeader(
                icon = Icons.Filled.WarningAmber,
                title = "Pemeliharaan & Reset Data",
                subtitle = "Tindakan di bawah ini bersifat permanen. Pastikan Anda sudah membuat Backup Database atau mengekspor laporan CSV sebelum menghapus data.",
                iconBgColor = TerracottaContainer,
                iconTintColor = TerracottaRed
            )

            if (isPortrait) {
                OutlinedButton(
                    onClick = { showResetTransaksiConfirm = true },
                    enabled = !uiState.isResetting,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberWarning),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AmberWarningContainer.copy(alpha = 0.45f),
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
                    shape = RoundedCornerShape(14.dp),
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
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showResetTransaksiConfirm = true },
                        enabled = !uiState.isResetting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberWarning),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AmberWarningContainer.copy(alpha = 0.45f),
                            contentColor = EspressoDark
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("reset_transaksi_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Data Transaksi", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { showResetAllConfirm = true },
                        enabled = !uiState.isResetting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("reset_database_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Semua Database", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showResetTransaksiConfirm) {
        AlertDialog(
            onDismissRequest = { showResetTransaksiConfirm = false },
            containerColor = CanvasWhite,
            title = { Text("Reset Data Transaksi?", fontWeight = FontWeight.Bold) },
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
            containerColor = CanvasWhite,
            title = { Text("Reset Seluruh Database?", fontWeight = FontWeight.Bold) },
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
            isPortrait = isPortrait,
            onSelectSubPage = viewModel::openKaryawanPinSubPage
        )
        KaryawanPinSubPage.OWNER_PIN -> OwnerPinSubPanel(
            uiState = uiState,
            viewModel = viewModel,
            isPortrait = isPortrait,
            showInlineBack = !isPortrait,
            onBackToSubMenu = { viewModel.openKaryawanPinSubPage(null) }
        )
        KaryawanPinSubPage.KARYAWAN_PIN -> KaryawanPinSubPanel(
            uiState = uiState,
            viewModel = viewModel,
            isPortrait = isPortrait,
            showInlineBack = !isPortrait,
            onBackToSubMenu = { viewModel.openKaryawanPinSubPage(null) }
        )
    }
}

@Composable
private fun KaryawanPinSubMenu(
    uiState: PengaturanUiState,
    isPortrait: Boolean,
    onSelectSubPage: (KaryawanPinSubPage) -> Unit
) {
    val hasOwnerPin = uiState.pengaturan.hasOwnerPin()
    val activeKaryawanCount = uiState.karyawanList.count { it.isActive }

    @Composable
    fun OwnerPinEntryCard(modifier: Modifier = Modifier) {
        Card(
            onClick = { onSelectSubPage(KaryawanPinSubPage.OWNER_PIN) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = modifier
                .fillMaxWidth()
                .testTag("submenu_ubah_pin_owner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QiloCardHeader(
                    icon = Icons.Outlined.AdminPanelSettings,
                    title = "Nama & PIN Pemilik",
                    subtitle = if (hasOwnerPin) {
                        "Nama: ${uiState.pengaturan.resolvedNamaPemilik()} • PIN aktif"
                    } else {
                        "Nama: ${uiState.pengaturan.resolvedNamaPemilik()} • Buat PIN Pemilik 6 digit"
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = InkMuted
                        )
                    }
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hasOwnerPin) MintContainer else AmberWarningContainer
                ) {
                    Text(
                        text = if (hasOwnerPin) "PIN Pemilik Aktif • Ubah Nama, PIN & Lupa PIN" else "Belum Diatur • Ketuk untuk buat PIN",
                        color = if (hasOwnerPin) EmeraldDeep else InkDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun KaryawanPinEntryCard(modifier: Modifier = Modifier) {
        Card(
            onClick = { onSelectSubPage(KaryawanPinSubPage.KARYAWAN_PIN) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = modifier
                .fillMaxWidth()
                .testTag("submenu_ubah_pin_karyawan")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QiloCardHeader(
                    icon = Icons.Outlined.Badge,
                    title = "Ubah PIN Karyawan",
                    subtitle = "$activeKaryawanCount kasir aktif • Tambah, ubah PIN & kelola kasir",
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = InkMuted
                        )
                    }
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SubtleGrayBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "${uiState.karyawanList.size} Kasir Terdaftar",
                        color = InkDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!hasOwnerPin) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AmberWarningContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "PIN Pemilik belum dibuat. Ketuk \"Nama & PIN Pemilik\" di bawah untuk membuat PIN 6 digit sebelum menggunakan Mode Karyawan atau kunci akun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkDark,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (isPortrait) {
            OwnerPinEntryCard()
            KaryawanPinEntryCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                OwnerPinEntryCard(modifier = Modifier.weight(1f))
                KaryawanPinEntryCard(modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerPinSubPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean,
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

    val hasOwnerPin = uiState.pengaturan.hasOwnerPin()
    val currentOwnerPinLength = uiState.pengaturan.ownerPin.length.coerceIn(5, 6)

    @Composable
    fun OwnerNameCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Filled.Person,
                title = "Ubah Nama Pemilik",
                subtitle = "Ditampilkan pada status mode aktif, pilihan akun, kasir, dan laporan shift."
            )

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
                shape = RoundedCornerShape(14.dp),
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

    @Composable
    fun OwnerPinCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Filled.Lock,
                title = if (hasOwnerPin) "Ubah PIN Pemilik (6 Digit)" else "Buat PIN Pemilik (6 Digit)",
                subtitle = "Digunakan untuk keluar dari Mode Karyawan dan membuka Menu serta Pengaturan.",
                iconBgColor = AmberWarningContainer,
                iconTintColor = AmberWarning,
                trailing = {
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
            )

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
                shape = RoundedCornerShape(14.dp),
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

    @Composable
    fun SecurityQuestionCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.AdminPanelSettings,
                title = "Pertanyaan Keamanan (Lupa PIN)",
                subtitle = if (uiState.pengaturan.securityQuestion.isNotBlank()) {
                    "Pertanyaan aktif: \"${uiState.pengaturan.securityQuestion}\""
                } else {
                    "Belum diatur. Buat pertanyaan keamanan sendiri untuk fitur Lupa PIN di halaman login."
                }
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
                shape = RoundedCornerShape(14.dp),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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

        val isOwnerRole = uiState.pengaturan.activeRole.equals("OWNER", ignoreCase = true)
        if (isPortrait) {
            if (isOwnerRole) {
                OwnerNameCard()
            }
            OwnerPinCard()
            if (hasOwnerPin) {
                SecurityQuestionCard()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (isOwnerRole || hasOwnerPin) {
                    Column(
                        modifier = Modifier.weight(0.46f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (isOwnerRole) {
                            OwnerNameCard()
                        }
                        if (hasOwnerPin) {
                            SecurityQuestionCard()
                        }
                    }
                    OwnerPinCard(modifier = Modifier.weight(0.54f))
                } else {
                    OwnerPinCard(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun KaryawanPinSubPanel(
    uiState: PengaturanUiState,
    viewModel: PengaturanViewModel,
    isPortrait: Boolean,
    showInlineBack: Boolean,
    onBackToSubMenu: () -> Unit
) {
    var newKaryawanNama by remember { mutableStateOf("") }
    var newKaryawanPin by remember { mutableStateOf("") }
    var editPinTarget by remember { mutableStateOf<Karyawan?>(null) }
    var editPinInput by remember { mutableStateOf("") }
    var deleteKaryawanTarget by remember { mutableStateOf<Karyawan?>(null) }

    @Composable
    fun AddKaryawanCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Filled.PersonAdd,
                title = "Tambah Karyawan Baru",
                subtitle = "Buat akun kasir baru beserta PIN login 4-6 digit."
            )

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
                shape = RoundedCornerShape(14.dp),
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
        }
    }

    @Composable
    fun KaryawanListCard(modifier: Modifier = Modifier) {
        QiloElevatedCard(modifier = modifier) {
            QiloCardHeader(
                icon = Icons.Outlined.Badge,
                title = "Daftar & Ubah PIN Karyawan",
                subtitle = "Ketuk ikon edit untuk mengubah PIN atau switch untuk menonaktifkan kasir."
            )

            if (uiState.karyawanList.isEmpty()) {
                Text(
                    text = "Belum ada karyawan terdaftar. Tambahkan nama kasir di sebelah kiri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.karyawanList.forEach { karyawan ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SubtleGrayBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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

        if (isPortrait) {
            AddKaryawanCard()
            KaryawanListCard()
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                AddKaryawanCard(modifier = Modifier.weight(0.42f))
                KaryawanListCard(modifier = Modifier.weight(0.58f))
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
            containerColor = CanvasWhite,
            title = { Text("Hapus Karyawan?", fontWeight = FontWeight.Bold) },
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
