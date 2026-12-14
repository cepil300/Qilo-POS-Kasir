package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.PosNavTab
import com.example.R
import com.example.ui.components.CenteredMaxWidthContainer
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.DeltaNegativeOnFeatured
import com.example.ui.theme.DeltaPositiveOnFeatured
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintIndicator
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.components.NegativeStockWarningCard
import com.example.ui.components.NetworkStatusBadge
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.BerandaActivityItem
import com.example.ui.viewmodel.BerandaActivityType
import com.example.ui.viewmodel.BerandaUiState
import com.example.ui.viewmodel.BerandaViewModel
import com.example.ui.viewmodel.FinancialSummary
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.PdfZReportGenerator
import com.example.util.QiloImageCache
import com.example.util.ZReportData
import com.example.util.rememberCachedResourcePainter
import com.example.util.rememberIsOnline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val WEB_DASHBOARD_URL = "https://dashboard.qilopos.web.id/"

@Composable
fun BerandaScreen(
    viewModel: BerandaViewModel,
    onNavigateTab: (PosNavTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    activeRoleLabel: String = "Pemilik",
    onOpenModeSwitch: (() -> Unit)? = null,
    onOpenMonthlyOmzetReport: () -> Unit = { onNavigateTab(PosNavTab.HISTORI) },
    triggerBukaShift: Boolean = false,
    onConsumeTriggerBukaShift: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val openWebDashboard: () -> Unit = {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WEB_DASHBOARD_URL))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Tidak dapat membuka browser untuk $WEB_DASHBOARD_URL",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    var isCashflowExpanded by rememberSaveable { mutableStateOf(false) }
    var showCashflowInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showBukaShiftDialog by rememberSaveable { mutableStateOf(false) }
    var showTutupShiftDialog by rememberSaveable { mutableStateOf(false) }
    var tutupShiftReview by remember { mutableStateOf<TutupShiftReviewSnapshot?>(null) }
    var zReportForPrinterPicker by remember { mutableStateOf<ZReportData?>(null) }
    var showShiftHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showPenjualanMenuSheet by rememberSaveable { mutableStateOf(false) }

    val handlePrintZReportThermal: (ZReportData) -> Unit = { report ->
        val defaultAddress = uiState.pengaturanToko.defaultPrinterAddress.trim()
        if (defaultAddress.isNotBlank() && BluetoothPrinterHelper.hasBluetoothPermission(context)) {
            scope.launch {
                val printResult = withContext(Dispatchers.IO) {
                    withTimeoutOrNull(6_000L) {
                        BluetoothPrinterHelper.getPairedPrinters(context)
                            .getOrNull()
                            ?.firstOrNull { it.address.equals(defaultAddress, ignoreCase = true) }
                            ?.let { printer ->
                                BluetoothPrinterHelper.printZReport58mm(
                                    context = context,
                                    printer = printer,
                                    report = report,
                                    pengaturan = uiState.pengaturanToko
                                )
                            }
                    }
                }
                if (printResult?.isSuccess == true) {
                    Toast.makeText(
                        context,
                        "Z-Report berhasil dicetak ke printer default.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    zReportForPrinterPicker = report
                }
            }
        } else {
            zReportForPrinterPicker = report
        }
    }

    val handleExportZReportPdf: (ZReportData) -> Unit = { report ->
        PdfZReportGenerator.exportAndShareZReportPdf(
            context = context,
            report = report,
            pengaturan = uiState.pengaturanToko
        ).onFailure { err ->
            Toast.makeText(
                context,
                err.message ?: "Gagal mengekspor Z-Report PDF.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        if (!uiState.feedbackMessage.isNullOrBlank()) {
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(uiState.pendingZReportShift) {
        val closedShift = uiState.pendingZReportShift ?: return@LaunchedEffect
        tutupShiftReview = closedShift.toTutupShiftReviewSnapshot(
            useModalAwal = uiState.pengaturanToko.shiftUseModalAwal
        )
        viewModel.consumePendingZReport()
    }

    LaunchedEffect(triggerBukaShift) {
        if (triggerBukaShift) {
            if (!uiState.shiftSummary.isShiftOpen) {
                showBukaShiftDialog = true
            }
            onConsumeTriggerBukaShift()
        }
    }

    Scaffold(
        containerColor = SubtleGrayBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            val isPortrait = qiloIsPortraitLayout(
                availableWidth = maxWidth.coerceAtLeast(1.dp),
                availableHeight = maxHeight.coerceAtLeast(1.dp)
            )
            val isCompact = !isPortrait

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (isCompact) 14.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 16.dp)
            ) {
                item {
                    BerandaHeroHeader(
                        uiState = uiState,
                        activeRoleLabel = activeRoleLabel,
                        isCompact = isCompact,
                        onOpenModeSwitch = onOpenModeSwitch,
                        onOpenSettings = onOpenSettings,
                        onStatusCardClick = {
                            onNavigateTab(
                                if (uiState.lowStockCount > 0 || uiState.negativeStockWarnings.isNotEmpty()) {
                                    PosNavTab.STOK
                                } else {
                                    PosNavTab.KASIR
                                }
                            )
                        }
                    )
                }

                if (uiState.negativeStockWarnings.isNotEmpty()) {
                    item(key = "beranda_negative_stock_warning") {
                        CenteredMaxWidthContainer(
                            maxWidth = QiloResponsiveTokens.MainContentMaxWidth,
                            modifier = Modifier.padding(horizontal = if (isPortrait) 16.dp else 12.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (uiState.isKaryawanMode) Alignment.TopCenter else Alignment.CenterStart
                            ) {
                                NegativeStockWarningCard(
                                    items = uiState.negativeStockWarnings,
                                    actionLabel = "Cek Stok",
                                    onActionClick = { onNavigateTab(PosNavTab.STOK) },
                                    modifier = if (uiState.isKaryawanMode) {
                                        Modifier.widthIn(max = 600.dp)
                                    } else {
                                        Modifier.fillMaxWidth()
                                    }
                                )
                            }
                        }
                    }
                }

                if (uiState.isKaryawanMode) {
                    item {
                        CenteredMaxWidthContainer(
                            maxWidth = QiloResponsiveTokens.MainContentMaxWidth,
                            modifier = Modifier.padding(horizontal = if (isPortrait) 16.dp else 12.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                ShiftDashboardCard(
                                    shiftSummary = uiState.shiftSummary,
                                    isKaryawanMode = true,
                                    useModalAwal = uiState.pengaturanToko.shiftUseModalAwal,
                                    isCompact = isCompact,
                                    onBukaShiftClick = { showBukaShiftDialog = true },
                                    onTutupShiftClick = { showTutupShiftDialog = true },
                                    onHistoryClick = {},
                                    modifier = Modifier.widthIn(max = 600.dp)
                                )
                            }
                        }
                    }
                } else if (isPortrait) {
                    item {
                        CenteredMaxWidthContainer(
                            maxWidth = QiloResponsiveTokens.MainContentMaxWidth,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                            RingkasanHariIniSection(uiState = uiState, columns = 2)
                            OmzetBulanIniCard(
                                uiState = uiState,
                                onClick = onOpenMonthlyOmzetReport
                            )
                            ShiftDashboardCard(
                                shiftSummary = uiState.shiftSummary,
                                isKaryawanMode = false,
                                useModalAwal = uiState.pengaturanToko.shiftUseModalAwal,
                                onBukaShiftClick = { showBukaShiftDialog = true },
                                onTutupShiftClick = { showTutupShiftDialog = true },
                                onHistoryClick = { showShiftHistorySheet = true }
                            )
                            WebDashboardButton(
                                accentThemeCode = uiState.pengaturanToko.accentTheme,
                                onClick = openWebDashboard
                            )
                            CashflowProportionCard(
                                summary = FinancialSummary(
                                    omzetKotor = uiState.penjualanHariIni,
                                    omzetTunai = uiState.omzetTunaiHariIni,
                                    omzetQris = uiState.omzetQrisHariIni,
                                    totalKasKecil = uiState.pengeluaranHariIni,
                                    totalKasKecilCash = uiState.pengeluaranCashHariIni,
                                    totalKasKecilQris = uiState.pengeluaranQrisHariIni,
                                    arusKasBersih = uiState.arusKasBersihHariIni,
                                    estimasiTunaiDiLaci = uiState.estimasiTunaiDiLaci
                                ),
                                isExpanded = isCashflowExpanded,
                                onToggleExpand = { isCashflowExpanded = !isCashflowExpanded },
                                onInfoClick = { showCashflowInfoDialog = true },
                                title = "Siklus Kas"
                            )
                            PenjualanMenuCard(
                                penjualanMenuUrut = uiState.penjualanMenuUrut,
                                menuPalingSeringDipesan = uiState.menuPalingSeringDipesan,
                                menuPalingJarangDipesan = uiState.menuPalingJarangDipesan,
                                onHeaderClick = if (uiState.penjualanMenuUrut.isNotEmpty()) {
                                    { showPenjualanMenuSheet = true }
                                } else {
                                    null
                                },
                                headerTestTag = "beranda_penjualan_menu_header",
                                subtitle = "Hari ini"
                            )
                            AktivitasTerakhirSection(
                                aktivitas = uiState.aktivitasTerakhir,
                                onSeeAllClick = { onNavigateTab(PosNavTab.HISTORI) }
                            )
                            }
                        }
                    }
                } else {
                    item {
                        CenteredMaxWidthContainer(
                            maxWidth = QiloResponsiveTokens.MainContentMaxWidth,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1.05f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RingkasanHariIniSection(uiState = uiState, columns = 2, isCompact = true)
                                    OmzetBulanIniCard(
                                        uiState = uiState,
                                        onClick = onOpenMonthlyOmzetReport,
                                        isCompact = true
                                    )
                                    ShiftDashboardCard(
                                        shiftSummary = uiState.shiftSummary,
                                        isKaryawanMode = false,
                                        useModalAwal = uiState.pengaturanToko.shiftUseModalAwal,
                                        isCompact = true,
                                        onBukaShiftClick = { showBukaShiftDialog = true },
                                        onTutupShiftClick = { showTutupShiftDialog = true },
                                        onHistoryClick = { showShiftHistorySheet = true }
                                    )
                                    WebDashboardButton(
                                        accentThemeCode = uiState.pengaturanToko.accentTheme,
                                        onClick = openWebDashboard,
                                        isCompact = true
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(0.95f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CashflowProportionCard(
                                        summary = FinancialSummary(
                                            omzetKotor = uiState.penjualanHariIni,
                                            omzetTunai = uiState.omzetTunaiHariIni,
                                            omzetQris = uiState.omzetQrisHariIni,
                                            totalKasKecil = uiState.pengeluaranHariIni,
                                            totalKasKecilCash = uiState.pengeluaranCashHariIni,
                                            totalKasKecilQris = uiState.pengeluaranQrisHariIni,
                                            arusKasBersih = uiState.arusKasBersihHariIni,
                                            estimasiTunaiDiLaci = uiState.estimasiTunaiDiLaci
                                        ),
                                        isExpanded = isCashflowExpanded,
                                        onToggleExpand = { isCashflowExpanded = !isCashflowExpanded },
                                        onInfoClick = { showCashflowInfoDialog = true },
                                        title = "Siklus Kas",
                                        isCompact = true
                                    )
                                    PenjualanMenuCard(
                                        penjualanMenuUrut = uiState.penjualanMenuUrut,
                                        menuPalingSeringDipesan = uiState.menuPalingSeringDipesan,
                                        menuPalingJarangDipesan = uiState.menuPalingJarangDipesan,
                                        onHeaderClick = if (uiState.penjualanMenuUrut.isNotEmpty()) {
                                            { showPenjualanMenuSheet = true }
                                        } else {
                                            null
                                        },
                                        headerTestTag = "beranda_penjualan_menu_header",
                                        subtitle = "Hari ini",
                                        isCompact = true
                                    )
                                    AktivitasTerakhirSection(
                                        aktivitas = uiState.aktivitasTerakhir,
                                        onSeeAllClick = { onNavigateTab(PosNavTab.HISTORI) },
                                        isCompact = true
                                    )
                                }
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
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
            containerColor = CanvasWhite,
            title = {
                Text(
                    text = "Info Siklus Kas Hari Ini",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "Siklus kas bersih dihitung dari total uang masuk penjualan hari ini (Tunai & QRIS) dikurangi pengeluaran kas kecil hari ini. Ketuk 'Lihat rincian pos rekening' untuk melihat detail per metode bayar.",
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
        val kasirName = if (uiState.isKaryawanMode) {
            uiState.pengaturanToko.activeKaryawanNama.ifBlank { activeRoleLabel }
        } else {
            activeRoleLabel
        }
        BukaShiftDialog(
            namaKasir = kasirName,
            useModalAwal = uiState.pengaturanToko.shiftUseModalAwal,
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
            isKaryawanMode = uiState.isKaryawanMode,
            useModalAwal = uiState.pengaturanToko.shiftUseModalAwal,
            onDismiss = { showTutupShiftDialog = false },
            onConfirm = { uangFisik, catatan ->
                viewModel.tutupShift(uangFisik, catatan)
                showTutupShiftDialog = false
            }
        )
    }

    tutupShiftReview?.let { review ->
        TutupShiftResultDialog(
            snapshot = review,
            onDismiss = { tutupShiftReview = null },
            onPrintThermalClick = handlePrintZReportThermal,
            onExportPdfClick = handleExportZReportPdf
        )
    }

    if (showShiftHistorySheet && !uiState.isKaryawanMode) {
        val allShifts = remember(uiState.shiftSummary) {
            buildList {
                uiState.shiftSummary.activeShift?.let { add(it) }
                addAll(uiState.shiftSummary.recentClosedShifts.filter { it.id != uiState.shiftSummary.activeShift?.id })
            }
        }
        ShiftHistorySheet(
            shifts = allShifts,
            onDismiss = { showShiftHistorySheet = false },
            onPrintZReport = handlePrintZReportThermal,
            onExportZReportPdf = handleExportZReportPdf
        )
    }

    zReportForPrinterPicker?.let { zReport ->
        BluetoothPrinterPickerDialog(
            zReport = zReport,
            pengaturanToko = uiState.pengaturanToko,
            onDismiss = { zReportForPrinterPicker = null }
        )
    }

    if (showPenjualanMenuSheet && !uiState.isKaryawanMode) {
        PenjualanMenuFullListSheet(
            penjualanMenuUrut = uiState.penjualanMenuUrut,
            periodDisplayLabel = "Hari Ini",
            onDismiss = { showPenjualanMenuSheet = false }
        )
    }
}

@Composable
private fun BerandaHeroHeader(
    uiState: BerandaUiState,
    activeRoleLabel: String,
    isCompact: Boolean = false,
    onOpenModeSwitch: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    onStatusCardClick: () -> Unit
) {
    val storeName = uiState.pengaturanToko.namaToko.ifBlank { "Qilo" }
    val storeSub = uiState.pengaturanToko.headerTambahan.ifBlank { "Kasir & Operasional Toko" }
    val logoBitmap = remember(uiState.pengaturanToko.logoPath, uiState.pengaturanToko.tampilkanLogo) {
        if (uiState.pengaturanToko.tampilkanLogo && uiState.pengaturanToko.logoPath.isNotBlank()) {
            QiloImageCache.getOrDecodeFile(uiState.pengaturanToko.logoPath, maxDimensionPx = 512)
        } else {
            null
        }
    }

    val accent = AppAccentTheme.fromCode(uiState.pengaturanToko.accentTheme)
    val pageBackground = SubtleGrayBg
    val isOnline = rememberIsOnline()
    val isCloudLinked = uiState.pengaturanToko.userId.isNotBlank() &&
        !uiState.pengaturanToko.userId.startsWith("local-skip")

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
            .statusBarsPadding()
            .padding(
                start = if (isCompact) 14.dp else 16.dp,
                end = if (isCompact) 14.dp else 16.dp,
                top = if (isCompact) 8.dp else 12.dp,
                bottom = if (isCompact) 8.dp else 12.dp
            )
    ) {
        CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 38.dp else 48.dp)
                        .clip(RoundedCornerShape(if (isCompact) 10.dp else 12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(if (isCompact) 10.dp else 12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap,
                            contentDescription = "Logo $storeName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = rememberCachedResourcePainter(resId = R.drawable.img_kopikasir_icon, maxDimensionPx = 256),
                            contentDescription = "Logo $storeName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
                ) {
                    Text(
                        text = "Halo, $storeName",
                        color = Color.White,
                        fontSize = if (isCompact) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCompact) {
                            "$storeSub • ${CurrencyFormatter.formatFullDate(uiState.tanggalHariIniMillis)}"
                        } else {
                            storeSub
                        },
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = if (isCompact) 11.5.sp else 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompact) {
                        Text(
                            text = CurrencyFormatter.formatFullDate(uiState.tanggalHariIniMillis),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }

                if (isCompact) {
                    NetworkStatusBadge(
                        isOnline = isOnline,
                        isSyncingCloud = uiState.isSyncingCloud,
                        isCloudAccountLinked = isCloudLinked,
                        isOnDarkHero = true,
                        showDetailedLabel = true,
                        modifier = Modifier.testTag("beranda_network_status_badge")
                    )
                }

                if (onOpenModeSwitch != null) {
                    Surface(
                        onClick = onOpenModeSwitch,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .heightIn(min = if (isCompact) 32.dp else 40.dp)
                            .testTag("beranda_mode_switch_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 9.dp else 10.dp,
                                vertical = if (isCompact) 5.dp else 8.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwitchAccount,
                                contentDescription = "Ganti Mode",
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                            )
                            Text(
                                text = activeRoleLabel,
                                color = Color.White,
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!uiState.isKaryawanMode) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(if (isCompact) 36.dp else 48.dp)
                            .testTag("beranda_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Pengaturan",
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompact) 20.dp else 26.dp)
                        )
                    }
                }
            }

            if (!isCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NetworkStatusBadge(
                        isOnline = isOnline,
                        isSyncingCloud = uiState.isSyncingCloud,
                        isCloudAccountLinked = isCloudLinked,
                        isOnDarkHero = true,
                        showDetailedLabel = true,
                        modifier = Modifier.testTag("beranda_network_status_badge")
                    )
                }
            }

            if (!uiState.isKaryawanMode) {
                Surface(
                    onClick = onStatusCardClick,
                    shape = RoundedCornerShape(if (isCompact) 12.dp else 14.dp),
                    color = CanvasWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beranda_banner_status_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isCompact) 10.dp else 12.dp,
                                vertical = if (isCompact) 7.dp else 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp)
                    ) {
                        val hasLowStock = uiState.pengaturanToko.notifStokMenipis && uiState.lowStockCount > 0
                        Box(
                            modifier = Modifier
                                .size(if (isCompact) 32.dp else 40.dp)
                                .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                                .background(if (hasLowStock) AmberWarning else EmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasLowStock) Icons.Default.WarningAmber else Icons.Default.Storefront,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
                        ) {
                            Text(
                                text = if (hasLowStock) {
                                    "${uiState.lowStockCount} Stok Menipis"
                                } else {
                                    "Operasional Toko Siap"
                                },
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompact) 12.5.sp else 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uiState.totalMenuCount} menu aktif • ${uiState.totalBahan} bahan baku tersimpan",
                                color = InkMuted,
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun RingkasanHariIniSection(
    uiState: BerandaUiState,
    columns: Int,
    isCompact: Boolean = false
) {
    val accent = AppAccentTheme.fromCode(uiState.pengaturanToko.accentTheme)
    val themeGradient = Brush.linearGradient(
        colors = listOf(
            accent.lightDeep,
            lerp(accent.lightDeep, accent.lightPrimary, 0.72f)
        )
    )

    val hasPenjualanHariIni = uiState.penjualanHariIni > 0L && uiState.jumlahTransaksiHariIni > 0
    val penjualanBadge = if (hasPenjualanHariIni) {
        uiState.penjualanDeltaPersen?.let { pct ->
            val sign = if (pct >= 0) "+" else ""
            val pctColor = if (pct >= 0) DeltaPositiveOnFeatured else DeltaNegativeOnFeatured
            buildAnnotatedString {
                withStyle(SpanStyle(color = pctColor, fontWeight = FontWeight.Bold)) {
                    append("$sign$pct%")
                }
                append(" dari kemarin")
            }
        }
    } else {
        null
    }
    val labaBersihBadge = if (hasPenjualanHariIni) {
        uiState.labaBersihDeltaPersen?.let { pct ->
            val sign = if (pct >= 0) "+" else ""
            val pctColor = if (pct >= 0) DeltaPositiveOnFeatured else DeltaNegativeOnFeatured
            buildAnnotatedString {
                withStyle(SpanStyle(color = pctColor, fontWeight = FontWeight.Bold)) {
                    append("$sign$pct%")
                }
                append(" dari kemarin")
            }
        }
    } else {
        null
    }

    val metrics = listOf(
        SummaryMetricUi(
            title = "Penjualan",
            value = CurrencyFormatter.formatRupiah(uiState.penjualanHariIni),
            valueColor = Color.White,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            iconTint = Color.White.copy(alpha = 0.8f),
            badgeAnnotatedText = penjualanBadge,
            isFeaturedTheme = true
        ),
        SummaryMetricUi(
            title = "Laba Bersih",
            value = CurrencyFormatter.formatRupiah(uiState.labaBersihHariIni),
            valueColor = if (uiState.labaBersihHariIni >= 0L) Color.White else Color(0xFFFFE4E6),
            icon = Icons.Outlined.Payments,
            iconTint = Color.White.copy(alpha = 0.8f),
            badgeAnnotatedText = labaBersihBadge,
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

    Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)) {
        Text(
            text = "Ringkasan Hari Ini",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            fontSize = if (isCompact) 14.5.sp else 18.sp
        )

        val rows = metrics.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
                ) {
                    rowItems.forEach { item ->
                        SummaryMetricCard(
                            metric = item,
                            themeGradient = themeGradient,
                            isCompact = isCompact,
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
    val badgeText: String? = null,
    val badgeAnnotatedText: AnnotatedString? = null,
    val isFeaturedTheme: Boolean = false
)

@Composable
private fun SummaryMetricCard(
    metric: SummaryMetricUi,
    themeGradient: Brush,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val cardShape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp)
    Surface(
        modifier = modifier.heightIn(min = if (isCompact) 78.dp else 104.dp),
        shape = cardShape,
        color = if (metric.isFeaturedTheme) Color.Transparent else CanvasWhite,
        shadowElevation = if (metric.isFeaturedTheme) 3.dp else 2.dp
    ) {
        val contentModifier = if (metric.isFeaturedTheme) {
            Modifier
                .fillMaxSize()
                .background(themeGradient)
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 10.dp else 14.dp
                )
        } else {
            Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 10.dp else 14.dp
                )
        }

        Column(
            modifier = contentModifier,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = metric.title,
                    color = if (metric.isFeaturedTheme) Color.White.copy(alpha = 0.92f) else InkMuted,
                    fontSize = if (isCompact) 11.5.sp else 13.sp,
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
                        modifier = Modifier.size(if (isCompact) 16.dp else 20.dp)
                    )
                }
            }

            Text(
                text = metric.value,
                color = metric.valueColor,
                fontSize = if (isCompact) 15.5.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val renderedBadge = metric.badgeAnnotatedText ?: metric.badgeText?.let { AnnotatedString(it) }
            if (renderedBadge != null && renderedBadge.text.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 6.dp else 8.dp),
                    color = if (metric.isFeaturedTheme) {
                        Color.Black.copy(alpha = 0.16f)
                    } else {
                        NeutralChipSurface
                    }
                ) {
                    Text(
                        text = renderedBadge,
                        color = if (metric.isFeaturedTheme) Color.White else InkMuted,
                        fontSize = if (isCompact) 10.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            horizontal = if (isCompact) 6.dp else 8.dp,
                            vertical = if (isCompact) 2.dp else 3.dp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun OmzetBulanIniCard(
    uiState: BerandaUiState,
    onClick: () -> Unit,
    isCompact: Boolean = false
) {
    val isPositive = uiState.omzetBersihBulanIni >= 0L
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp),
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
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 10.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 34.dp else 40.dp)
                    .clip(RoundedCornerShape(if (isCompact) 9.dp else 10.dp))
                    .background(MintIndicator),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
            ) {
                Text(
                    text = "Omset Bulan Ini (Setelah Kas)",
                    color = InkMuted,
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.omzetBersihBulanIni),
                    color = if (isPositive) EmeraldDeep else TerracottaRed,
                    fontSize = if (isCompact) 15.5.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Omset ${CurrencyFormatter.formatRupiah(uiState.omzetKotorBulanIni)} • Kas -${CurrencyFormatter.formatRupiah(uiState.kasBulanIni)}",
                    color = EmeraldPrimary,
                    fontSize = if (isCompact) 11.sp else 12.sp,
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
private fun WebDashboardButton(
    accentThemeCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val accent = AppAccentTheme.fromCode(accentThemeCode)
    val buttonGradient = Brush.horizontalGradient(
        colors = listOf(
            accent.lightDeep,
            accent.lightPrimary
        )
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp),
        color = Color.Transparent,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (isCompact) 42.dp else 56.dp)
            .testTag("beranda_web_dashboard_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(buttonGradient)
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 8.dp else 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 30.dp else 40.dp)
                    .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (isCompact) 17.dp else 22.dp)
                )
            }

            Text(
                text = "Buka Dashboard Web",
                color = Color.White,
                fontSize = if (isCompact) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Buka Dashboard Web",
                tint = Color.White,
                modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
            )
        }
    }
}

@Composable
private fun AktivitasTerakhirSection(
    aktivitas: List<BerandaActivityItem>,
    onSeeAllClick: () -> Unit,
    isCompact: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)) {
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
                fontSize = if (isCompact) 14.5.sp else 17.sp
            )
            Text(
                text = "Lihat semua aktivitas",
                color = EmeraldPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isCompact) 11.5.sp else 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("beranda_see_all_activities")
            )
        }

        Card(
            shape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp),
            colors = CardDefaults.cardColors(containerColor = CanvasWhite),
            border = BorderStroke(1.dp, BorderLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (aktivitas.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompact) 14.dp else 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(if (isCompact) 22.dp else 28.dp)
                    )
                    Text(
                        text = "Belum ada aktivitas tercatat",
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompact) 12.5.sp else 14.sp
                    )
                    Text(
                        text = "Penjualan atau pengeluaran baru akan tampil di sini.",
                        color = InkMuted,
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    aktivitas.forEachIndexed { index, item ->
                        ActivityRowItem(item = item, isCompact = isCompact)
                        if (index < aktivitas.lastIndex) {
                            HorizontalDivider(
                                color = BorderLight,
                                thickness = 1.dp,
                                modifier = Modifier.padding(horizontal = if (isCompact) 11.dp else 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRowItem(
    item: BerandaActivityItem,
    isCompact: Boolean = false
) {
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
            .padding(
                horizontal = if (isCompact) 11.dp else 14.dp,
                vertical = if (isCompact) 8.dp else 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isCompact) 32.dp else 38.dp)
                .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.title,
                    color = if (item.isVoid) InkMuted else InkDark,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isCompact) 12.5.sp else 14.sp,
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
                            fontSize = if (isCompact) 9.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = item.subtitle,
                color = InkMuted,
                fontSize = if (isCompact) 11.sp else 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "$amountPrefix${CurrencyFormatter.formatRupiah(item.amount)}",
                color = amountColor,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 12.5.sp else 14.sp,
                textDecoration = if (item.isVoid) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(
                text = CurrencyFormatter.formatHourMinute(item.timestamp),
                color = InkMuted,
                fontSize = if (isCompact) 10.5.sp else 11.sp
            )
        }
    }
}

