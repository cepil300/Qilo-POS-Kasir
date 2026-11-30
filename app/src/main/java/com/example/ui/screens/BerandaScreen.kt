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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
    modifier: Modifier = Modifier,
    activeRoleLabel: String = "Owner",
    onOpenModeSwitch: (() -> Unit)? = null,
    onOpenMonthlyOmzetReport: () -> Unit = { onNavigateTab(PosNavTab.HISTORI) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var isCashflowExpanded by rememberSaveable { mutableStateOf(false) }
    var showCashflowInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showBukaShiftDialog by remember { mutableStateOf(false) }
    var showTutupShiftDialog by remember { mutableStateOf(false) }
    var showShiftHistorySheet by remember { mutableStateOf(false) }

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
                        activeRoleLabel = activeRoleLabel,
                        onOpenModeSwitch = onOpenModeSwitch,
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
                            ShiftDashboardCard(
                                shiftSummary = uiState.shiftSummary,
                                onBukaShiftClick = { showBukaShiftDialog = true },
                                onTutupShiftClick = { showTutupShiftDialog = true },
                                onHistoryClick = { showShiftHistorySheet = true }
                            )
                            OmzetBulanIniCard(
                                uiState = uiState,
                                onClick = onOpenMonthlyOmzetReport
                            )
                            ArusKasSection(
                                uiState = uiState,
                                isExpanded = isCashflowExpanded,
                                onToggleExpand = { isCashflowExpanded = !isCashflowExpanded },
                                onInfoClick = { showCashflowInfoDialog = true }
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
                                ShiftDashboardCard(
                                    shiftSummary = uiState.shiftSummary,
                                    onBukaShiftClick = { showBukaShiftDialog = true },
                                    onTutupShiftClick = { showTutupShiftDialog = true },
                                    onHistoryClick = { showShiftHistorySheet = true }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                OmzetBulanIniCard(
                                    uiState = uiState,
                                    onClick = onOpenMonthlyOmzetReport
                                )
                                ArusKasSection(
                                    uiState = uiState,
                                    isExpanded = isCashflowExpanded,
                                    onToggleExpand = { isCashflowExpanded = !isCashflowExpanded },
                                    onInfoClick = { showCashflowInfoDialog = true }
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

    if (showBukaShiftDialog) {
        val kasirName = uiState.pengaturanToko.activeKaryawanNama.ifBlank { activeRoleLabel }
        BukaShiftDialog(
            namaKasir = kasirName,
            onDismiss = { showBukaShiftDialog = false },
            onConfirm = { modalAwal, catatan ->
                viewModel.bukaShift(modalAwal, catatan)
                showBukaShiftDialog = false
            }
        )
    }

    if (showTutupShiftDialog) {
        TutupShiftDialog(
            shiftSummary = uiState.shiftSummary,
            onDismiss = { showTutupShiftDialog = false },
            onConfirm = { uangFisik, catatan ->
                viewModel.tutupShift(uangFisik, catatan)
                showTutupShiftDialog = false
            }
        )
    }

    if (showShiftHistorySheet) {
        val allShifts = remember(uiState.shiftSummary) {
            buildList {
                uiState.shiftSummary.activeShift?.let { add(it) }
                addAll(uiState.shiftSummary.recentClosedShifts.filter { it.id != uiState.shiftSummary.activeShift?.id })
            }
        }
        ShiftHistorySheet(
            shifts = allShifts,
            onDismiss = { showShiftHistorySheet = false }
        )
    }
}

@Composable
private fun BerandaHeroHeader(
    uiState: BerandaUiState,
    activeRoleLabel: String,
    onOpenModeSwitch: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    onStatusCardClick: () -> Unit
) {
    val storeName = uiState.pengaturanToko.namaToko.ifBlank { "KopiKasir" }
    val storeSub = uiState.pengaturanToko.headerTambahan.ifBlank { "Kasir & Operasional Toko" }
    val logoBitmap = remember(uiState.pengaturanToko.logoPath, uiState.pengaturanToko.tampilkanLogo) {
        if (uiState.pengaturanToko.tampilkanLogo && uiState.pengaturanToko.logoPath.isNotBlank()) {
            try {
                val file = File(uiState.pengaturanToko.logoPath)
                if (file.exists() && file.length() > 0L) BitmapFactory.decodeFile(file.absolutePath) else null
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    val accent = AppAccentTheme.fromCode(uiState.pengaturanToko.accentTheme)
    val pageBackground = SubtleGrayBg

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to accent.lightDeep,
                    0.46f to accent.lightPrimary,
                    0.78f to lerp(accent.lightPrimary, pageBackground, 0.58f),
                    1.0f to pageBackground
                )
            )
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

                if (onOpenModeSwitch != null) {
                    Surface(
                        onClick = onOpenModeSwitch,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("beranda_mode_switch_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwitchAccount,
                                contentDescription = "Ganti Mode",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeRoleLabel,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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
    val accent = AppAccentTheme.fromCode(uiState.pengaturanToko.accentTheme)
    val themeGradient = Brush.linearGradient(
        colors = listOf(
            accent.lightDeep,
            lerp(accent.lightDeep, accent.lightPrimary, 0.72f)
        )
    )

    val penjualanBadge = uiState.penjualanDeltaPersen?.let { pct ->
        val sign = if (pct >= 0) "+" else ""
        "$sign$pct% dari kemarin"
    }
    val labaBersihBadge = uiState.labaBersihDeltaPersen?.let { pct ->
        val sign = if (pct >= 0) "+" else ""
        "$sign$pct%"
    }

    val metrics = listOf(
        SummaryMetricUi(
            title = "Penjualan",
            value = CurrencyFormatter.formatRupiah(uiState.penjualanHariIni),
            valueColor = Color.White,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            iconTint = Color.White.copy(alpha = 0.8f),
            badgeText = penjualanBadge,
            isFeaturedTheme = true
        ),
        SummaryMetricUi(
            title = "Laba Bersih",
            value = CurrencyFormatter.formatRupiah(uiState.labaBersihHariIni),
            valueColor = if (uiState.labaBersihHariIni >= 0L) Color.White else Color(0xFFFFE4E6),
            icon = Icons.Outlined.Payments,
            iconTint = Color.White.copy(alpha = 0.8f),
            badgeText = labaBersihBadge,
            isFeaturedTheme = true
        ),
        SummaryMetricUi(
            title = "Laba Kotor",
            value = CurrencyFormatter.formatRupiah(uiState.labaKotorHariIni),
            valueColor = if (uiState.labaKotorHariIni >= 0L) InkDark else TerracottaRed,
            icon = Icons.AutoMirrored.Filled.ShowChart,
            iconTint = InkDark,
            badgeText = null
        ),
        SummaryMetricUi(
            title = "Transaksi",
            value = "${uiState.jumlahTransaksiHariIni} Transaksi",
            valueColor = InkDark,
            icon = Icons.Outlined.ReceiptLong,
            iconTint = InkDark,
            badgeText = null
        ),
        SummaryMetricUi(
            title = "Pengeluaran",
            value = CurrencyFormatter.formatRupiah(uiState.pengeluaranHariIni),
            valueColor = AmberWarning,
            icon = Icons.Outlined.AccountBalanceWallet,
            iconTint = InkDark,
            badgeText = null
        ),
        SummaryMetricUi(
            title = "HPP Bahan",
            value = CurrencyFormatter.formatRupiah(uiState.totalHppGabunganHariIni),
            valueColor = InkDark,
            icon = null,
            iconTint = InkMuted,
            badgeText = if (uiState.nilaiWasteHariIni > 0L) "Termasuk waste" else "Modal terpakai"
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Ringkasan Hari Ini",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            fontSize = 18.sp
        )

        val rows = metrics.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { item ->
                        SummaryMetricCard(
                            metric = item,
                            themeGradient = themeGradient,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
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
    val icon: ImageVector?,
    val iconTint: Color,
    val badgeText: String?,
    val isFeaturedTheme: Boolean = false
)

@Composable
private fun SummaryMetricCard(
    metric: SummaryMetricUi,
    themeGradient: Brush,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier.heightIn(min = 104.dp),
        shape = cardShape,
        color = if (metric.isFeaturedTheme) Color.Transparent else CanvasWhite,
        shadowElevation = if (metric.isFeaturedTheme) 3.dp else 2.dp
    ) {
        val contentModifier = if (metric.isFeaturedTheme) {
            Modifier
                .fillMaxSize()
                .background(themeGradient)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        } else {
            Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        }

        Column(
            modifier = contentModifier,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = metric.title,
                    color = if (metric.isFeaturedTheme) Color.White.copy(alpha = 0.92f) else InkMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (metric.icon != null) {
                    Icon(
                        imageVector = metric.icon,
                        contentDescription = null,
                        tint = metric.iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = metric.value,
                color = metric.valueColor,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!metric.badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (metric.isFeaturedTheme) {
                        Color.Black.copy(alpha = 0.16f)
                    } else {
                        NeutralChipSurface
                    }
                ) {
                    Text(
                        text = metric.badgeText,
                        color = if (metric.isFeaturedTheme) Color.White else InkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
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
private fun OmzetBulanIniCard(
    uiState: BerandaUiState,
    onClick: () -> Unit
) {
    val isPositive = uiState.omzetBersihBulanIni >= 0L
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("beranda_monthly_omzet_card")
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
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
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
                    text = "Omset Bulan Ini (Setelah Kas)",
                    color = InkMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.omzetBersihBulanIni),
                    color = if (isPositive) EmeraldDeep else TerracottaRed,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Omset ${CurrencyFormatter.formatRupiah(uiState.omzetKotorBulanIni)} • Kas -${CurrencyFormatter.formatRupiah(uiState.kasBulanIni)}",
                    color = EmeraldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Lihat laporan bulan ini",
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
    val iconContainer = when {
        item.isVoid -> TerracottaContainer
        item.type == BerandaActivityType.PENJUALAN -> MintContainer
        item.type == BerandaActivityType.PENGELUARAN -> TerracottaContainer
        else -> AmberWarningContainer
    }
    val iconTint = when {
        item.isVoid -> TerracottaRed
        item.type == BerandaActivityType.PENJUALAN -> EmeraldPrimary
        item.type == BerandaActivityType.PENGELUARAN -> TerracottaRed
        else -> AmberWarning
    }
    val iconVector = when (item.type) {
        BerandaActivityType.PENJUALAN -> Icons.Outlined.PointOfSale
        BerandaActivityType.PENGELUARAN -> Icons.Outlined.ReceiptLong
        BerandaActivityType.WASTE -> Icons.Outlined.WarningAmber
    }
    val amountColor = when {
        item.isVoid -> InkMuted
        item.isInflow -> EmeraldPrimary
        else -> TerracottaRed
    }
    val amountPrefix = if (item.isVoid) "" else if (item.isInflow) "+" else "-"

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.title,
                    color = if (item.isVoid) InkMuted else InkDark,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textDecoration = if (item.isVoid) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.isVoid) {
                    Surface(
                        color = TerracottaContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "VOID",
                            color = TerracottaRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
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
                fontSize = 14.sp,
                textDecoration = if (item.isVoid) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(
                text = CurrencyFormatter.formatHourMinute(item.timestamp),
                color = InkMuted,
                fontSize = 11.sp
            )
        }
    }
}

