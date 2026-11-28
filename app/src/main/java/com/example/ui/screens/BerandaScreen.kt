package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.PosNavTab
import com.example.R
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintIndicator
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.BerandaActivityItem
import com.example.ui.viewmodel.BerandaActivityType
import com.example.ui.viewmodel.BerandaUiState
import com.example.ui.viewmodel.BerandaViewModel
import com.example.util.CurrencyFormatter
import java.io.File

@Composable
fun BerandaScreen(
    viewModel: BerandaViewModel,
    onNavigateTab: (PosNavTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var isCashflowExpanded by rememberSaveable { mutableStateOf(false) }
    var showAddExpenseDialog by rememberSaveable { mutableStateOf(false) }
    var showCashflowInfoDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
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
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    BerandaHeroHeader(
                        uiState = uiState,
                        onOpenSettings = onOpenSettings,
                        onStatusCardClick = {
                            onNavigateTab(
                                if (uiState.lowStockCount > 0) PosNavTab.STOK else PosNavTab.KASIR
                            )
                        }
                    )
                }

                if (isPortrait) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            RingkasanHariIniSection(uiState = uiState, columns = 2)
                            AksiCepatSection(
                                onNavigateTab = onNavigateTab,
                                onOpenAddExpense = { showAddExpenseDialog = true }
                            )
                            ArusKasSection(
                                uiState = uiState,
                                isExpanded = isCashflowExpanded,
                                onToggleExpand = { isCashflowExpanded = !isCashflowExpanded },
                                onInfoClick = { showCashflowInfoDialog = true }
                            )
                            NilaiStokCard(
                                uiState = uiState,
                                onClick = { onNavigateTab(PosNavTab.STOK) }
                            )
                            AktivitasTerakhirSection(
                                aktivitas = uiState.aktivitasTerakhir,
                                onSeeAllClick = { onNavigateTab(PosNavTab.HISTORI) }
                            )
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1.05f),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                RingkasanHariIniSection(uiState = uiState, columns = 2)
                                AksiCepatSection(
                                    onNavigateTab = onNavigateTab,
                                    onOpenAddExpense = { showAddExpenseDialog = true }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                ArusKasSection(
                                    uiState = uiState,
                                    isExpanded = isCashflowExpanded,
                                    onToggleExpand = { isCashflowExpanded = !isCashflowExpanded },
                                    onInfoClick = { showCashflowInfoDialog = true }
                                )
                                NilaiStokCard(
                                    uiState = uiState,
                                    onClick = { onNavigateTab(PosNavTab.STOK) }
                                )
                                AktivitasTerakhirSection(
                                    aktivitas = uiState.aktivitasTerakhir,
                                    onSeeAllClick = { onNavigateTab(PosNavTab.HISTORI) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpenseDialog) {
        BerandaAddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSave = { keterangan, nominal ->
                viewModel.tambahPengeluaranKas(keterangan, nominal)
                showAddExpenseDialog = false
            }
        )
    }

    if (showCashflowInfoDialog) {
        AlertDialog(
            onDismissRequest = { showCashflowInfoDialog = false },
            containerColor = CanvasWhite,
            title = {
                Text(
                    text = "Info Arus Kas Hari Ini",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "Arus kas bersih dihitung dari total uang masuk penjualan hari ini (Tunai & QRIS) dikurangi pengeluaran kas kecil hari ini. Ketuk 'Rincian arus kas' untuk melihat detail per metode bayar.",
                    color = InkMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showCashflowInfoDialog = false }) {
                    Text("Mengerti", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun BerandaHeroHeader(
    uiState: BerandaUiState,
    onOpenSettings: () -> Unit,
    onStatusCardClick: () -> Unit
) {
    val storeName = uiState.pengaturanToko.namaToko.ifBlank { "KopiKasir" }
    val storeSub = uiState.pengaturanToko.headerTambahan.ifBlank { "Kasir & Operasional Toko" }
    val logoBitmap = remember(uiState.pengaturanToko.logoPath, uiState.pengaturanToko.tampilkanLogo) {
        if (uiState.pengaturanToko.tampilkanLogo && uiState.pengaturanToko.logoPath.isNotBlank()) {
            val file = File(uiState.pengaturanToko.logoPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } else {
            null
        }
    }

    val accent = AppAccentTheme.fromCode(uiState.pengaturanToko.accentTheme)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(accent.lightPrimary, accent.lightDeep)
                )
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = "Logo $storeName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_kopikasir_icon),
                            contentDescription = "Logo $storeName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Halo, $storeName",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = storeSub,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = CurrencyFormatter.formatFullDate(uiState.tanggalHariIniMillis),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("beranda_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Pengaturan",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Surface(
                onClick = onStatusCardClick,
                shape = RoundedCornerShape(14.dp),
                color = CanvasWhite,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("beranda_banner_status_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val hasLowStock = uiState.pengaturanToko.notifStokMenipis && uiState.lowStockCount > 0
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasLowStock) AmberWarning else EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hasLowStock) Icons.Default.WarningAmber else Icons.Default.Storefront,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (hasLowStock) {
                                "${uiState.lowStockCount} Bahan Stok Menipis"
                            } else {
                                "Operasional Toko Siap"
                            },
                            color = InkDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.totalMenuCount} menu aktif • ${uiState.totalBahan} bahan baku tersimpan",
                            color = InkMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RingkasanHariIniSection(
    uiState: BerandaUiState,
    columns: Int
) {
    val metrics = listOf(
        SummaryMetricUi(
            title = "Penjualan",
            value = CurrencyFormatter.formatRupiah(uiState.penjualanHariIni),
            valueColor = EmeraldPrimary,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            iconTint = EmeraldPrimary,
            badgeText = "${uiState.jumlahTransaksiHariIni} transaksi"
        ),
        SummaryMetricUi(
            title = "Laba Bersih",
            value = CurrencyFormatter.formatRupiah(uiState.labaBersihHariIni),
            valueColor = if (uiState.labaBersihHariIni >= 0L) EmeraldPrimary else TerracottaRed,
            icon = Icons.Outlined.AccountBalanceWallet,
            iconTint = if (uiState.labaBersihHariIni >= 0L) EmeraldPrimary else TerracottaRed,
            badgeText = null
        ),
        SummaryMetricUi(
            title = "Pengeluaran",
            value = CurrencyFormatter.formatRupiah(uiState.pengeluaranHariIni),
            valueColor = AmberWarning,
            icon = Icons.Outlined.ReceiptLong,
            iconTint = AmberWarning,
            badgeText = null
        ),
        SummaryMetricUi(
            title = "HPP Bahan",
            value = CurrencyFormatter.formatRupiah(uiState.totalHppGabunganHariIni),
            valueColor = InkDark,
            icon = Icons.Outlined.Inventory2,
            iconTint = InkMuted,
            badgeText = if (uiState.nilaiWasteHariIni > 0L) "Termasuk waste" else "Modal terpakai"
        ),
        SummaryMetricUi(
            title = "Transaksi",
            value = uiState.jumlahTransaksiHariIni.toString(),
            valueColor = EmeraldPrimary,
            icon = Icons.Outlined.Receipt,
            iconTint = EmeraldPrimary,
            badgeText = null
        ),
        SummaryMetricUi(
            title = "Laba Kotor",
            value = CurrencyFormatter.formatRupiah(uiState.labaKotorHariIni),
            valueColor = if (uiState.labaKotorHariIni >= 0L) EmeraldPrimary else TerracottaRed,
            icon = Icons.AutoMirrored.Filled.ShowChart,
            iconTint = EmeraldPrimary,
            badgeText = null
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Ringkasan Hari Ini",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            fontSize = 17.sp
        )

        val rows = metrics.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        SummaryMetricCard(
                            metric = item,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class SummaryMetricUi(
    val title: String,
    val value: String,
    val valueColor: Color,
    val icon: ImageVector,
    val iconTint: Color,
    val badgeText: String?
)

@Composable
private fun SummaryMetricCard(
    metric: SummaryMetricUi,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.heightIn(min = 96.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = metric.icon,
                    contentDescription = null,
                    tint = metric.iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = metric.title,
                    color = InkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = metric.value,
                color = metric.valueColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!metric.badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = NeutralChipSurface
                ) {
                    Text(
                        text = metric.badgeText,
                        color = InkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AksiCepatSection(
    onNavigateTab: (PosNavTab) -> Unit,
    onOpenAddExpense: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Aksi Cepat",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            fontSize = 17.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickPrimaryPill(
                label = "Catat Penjualan",
                icon = Icons.Outlined.PointOfSale,
                containerColor = MintContainer,
                contentColor = EmeraldDeep,
                borderColor = EmeraldPrimary.copy(alpha = 0.28f),
                onClick = { onNavigateTab(PosNavTab.KASIR) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_action_kasir")
            )
            QuickPrimaryPill(
                label = "Kelola Menu",
                icon = Icons.Outlined.Coffee,
                containerColor = CanvasWhite,
                contentColor = InkDark,
                borderColor = BorderLight,
                onClick = { onNavigateTab(PosNavTab.MENU) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_action_menu")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickSecondaryTile(
                label = "Tambah Stok",
                icon = Icons.Outlined.AddBox,
                onClick = { onNavigateTab(PosNavTab.STOK) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_action_stok")
            )
            QuickSecondaryTile(
                label = "Pengeluaran",
                icon = Icons.Outlined.ReceiptLong,
                onClick = onOpenAddExpense,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_action_pengeluaran")
            )
            QuickSecondaryTile(
                label = "Riwayat",
                icon = Icons.Default.History,
                onClick = { onNavigateTab(PosNavTab.HISTORI) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_action_riwayat")
            )
        }
    }
}

@Composable
private fun QuickPrimaryPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickSecondaryTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CanvasWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.heightIn(min = 72.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = InkDark,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArusKasSection(
    uiState: BerandaUiState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onInfoClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = "Arus Kas Hari Ini",
                    color = InkDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("cashflow_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Informasi arus kas",
                        tint = InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Arus kas bersih",
                    color = InkMuted,
                    fontSize = 13.sp
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.arusKasBersihHariIni),
                    color = if (uiState.arusKasBersihHariIni >= 0L) EmeraldPrimary else TerracottaRed,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SubtleGrayBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallReceived,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Uang masuk",
                                color = InkMuted,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.penjualanHariIni),
                            color = InkDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SubtleGrayBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallMade,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Uang keluar",
                                color = InkMuted,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.pengeluaranHariIni),
                            color = InkDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 6.dp)
                    .testTag("cashflow_details_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rincian arus kas",
                    color = InkDark,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Tutup rincian" else "Lihat rincian",
                    tint = InkMuted
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    HorizontalDivider(color = BorderLight)
                    CashflowDetailRow("Penjualan Tunai", CurrencyFormatter.formatRupiah(uiState.omzetTunaiHariIni), EmeraldPrimary)
                    CashflowDetailRow("Penjualan QRIS / Transfer", CurrencyFormatter.formatRupiah(uiState.omzetQrisHariIni), EmeraldPrimary)
                    CashflowDetailRow("Pengeluaran Kas Kecil", "-${CurrencyFormatter.formatRupiah(uiState.pengeluaranHariIni)}", TerracottaRed)
                    CashflowDetailRow("Estimasi Tunai di Laci", CurrencyFormatter.formatRupiah(uiState.estimasiTunaiDiLaci), InkDark)
                    if (uiState.nilaiWasteHariIni > 0L) {
                        CashflowDetailRow("Nilai Waste Bahan", "-${CurrencyFormatter.formatRupiah(uiState.nilaiWasteHariIni)}", AmberWarning)
                    }
                }
            }
        }
    }
}

@Composable
private fun CashflowDetailRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = InkMuted,
            fontSize = 12.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun NilaiStokCard(
    uiState: BerandaUiState,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("beranda_stock_value_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(MintContainer, CanvasWhite)
                    )
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MintIndicator),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Nilai Stok Saat Ini",
                    color = InkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.totalNilaiStok),
                    color = EmeraldDeep,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${uiState.totalBahan} bahan baku • ${
                        if (uiState.lowStockCount > 0) "${uiState.lowStockCount} stok menipis" else "Semua stok aman"
                    }",
                    color = if (uiState.lowStockCount > 0) AmberWarning else EmeraldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Lihat stok",
                tint = InkMuted
            )
        }
    }
}

@Composable
private fun AktivitasTerakhirSection(
    aktivitas: List<BerandaActivityItem>,
    onSeeAllClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Aktivitas Terakhir",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkDark,
                fontSize = 17.sp
            )
            Text(
                text = "Lihat semua aktivitas",
                color = EmeraldPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("beranda_see_all_activities")
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, BorderLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (aktivitas.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Belum ada aktivitas tercatat",
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Penjualan atau pengeluaran baru akan tampil di sini.",
                        color = InkMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    aktivitas.forEachIndexed { index, item ->
                        ActivityRowItem(item = item)
                        if (index < aktivitas.lastIndex) {
                            HorizontalDivider(
                                color = BorderLight,
                                thickness = 1.dp,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRowItem(item: BerandaActivityItem) {
    val iconContainer = when (item.type) {
        BerandaActivityType.PENJUALAN -> MintContainer
        BerandaActivityType.PENGELUARAN -> TerracottaContainer
        BerandaActivityType.WASTE -> AmberWarningContainer
    }
    val iconTint = when (item.type) {
        BerandaActivityType.PENJUALAN -> EmeraldPrimary
        BerandaActivityType.PENGELUARAN -> TerracottaRed
        BerandaActivityType.WASTE -> AmberWarning
    }
    val iconVector = when (item.type) {
        BerandaActivityType.PENJUALAN -> Icons.Outlined.PointOfSale
        BerandaActivityType.PENGELUARAN -> Icons.Outlined.ReceiptLong
        BerandaActivityType.WASTE -> Icons.Outlined.WarningAmber
    }
    val amountColor = if (item.isInflow) EmeraldPrimary else TerracottaRed
    val amountPrefix = if (item.isInflow) "+" else "-"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.title,
                color = InkDark,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                color = InkMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$amountPrefix${CurrencyFormatter.formatRupiah(item.amount)}",
                color = amountColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = CurrencyFormatter.formatHourMinute(item.timestamp),
                color = InkMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun BerandaAddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (keterangan: String, nominal: Long) -> Unit
) {
    var keterangan by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }
    val nominal = nominalText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isValid = keterangan.trim().isNotEmpty() && nominal > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CanvasWhite,
        title = {
            Text(
                text = "Catat Pengeluaran Kas",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keterangan,
                    onValueChange = { keterangan = it },
                    label = { Text("Keterangan (mis. Beli Es Batu)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beranda_expense_note_input")
                )
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { nominalText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beranda_expense_amount_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(keterangan, nominal) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("beranda_expense_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkMuted)
            }
        }
    )
}
