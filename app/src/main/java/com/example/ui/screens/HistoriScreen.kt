package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveProfit
import com.example.ui.components.CenteredMaxWidthContainer
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.theme.WarmCreamSurface
import com.example.ui.viewmodel.HistoriListTab
import com.example.ui.viewmodel.HistoriUiState
import com.example.ui.viewmodel.HistoriViewModel
import com.example.ui.viewmodel.LaporanMainTab
import com.example.ui.viewmodel.PeriodeFilter
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.PdfReceiptGenerator
import com.example.util.ThermalPrintTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private sealed interface OwnerPinActionRequest {
    data object OpenKasKecil : OwnerPinActionRequest
    data class OpenVoid(val transaksi: TransaksiWithDetails) : OwnerPinActionRequest
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoriScreen(
    viewModel: HistoriViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showKasKecilDialog by rememberSaveable { mutableStateOf(false) }
    var showDateRangeDialog by rememberSaveable { mutableStateOf(false) }
    var printerDialogTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isDirectPrintingReceipt by remember { mutableStateOf(false) }
    var pendingDirectPrintTx by remember { mutableStateOf<TransaksiWithDetails?>(null) }
    var voidDialogTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showPortraitReceiptSheet by rememberSaveable { mutableStateOf(false) }
    var pendingOwnerPinActionType by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingOwnerPinTxId by rememberSaveable { mutableStateOf<Long?>(null) }
    var authorizedKasKecilPin by rememberSaveable { mutableStateOf<String?>(null) }
    var authorizedVoidPin by rememberSaveable { mutableStateOf<String?>(null) }

    val allCandidateTransaksi = remember(uiState.selectedTransaksi, uiState.transaksiList) {
        listOfNotNull(uiState.selectedTransaksi) + uiState.transaksiList
    }
    val printerDialogTarget = remember(allCandidateTransaksi, printerDialogTargetId) {
        printerDialogTargetId?.let { id -> allCandidateTransaksi.firstOrNull { it.transaksi.id == id } }
    }
    val voidDialogTarget = remember(allCandidateTransaksi, voidDialogTargetId) {
        voidDialogTargetId?.let { id -> allCandidateTransaksi.firstOrNull { it.transaksi.id == id } }
    }
    val pendingOwnerPinAction: OwnerPinActionRequest? = remember(
        pendingOwnerPinActionType,
        pendingOwnerPinTxId,
        allCandidateTransaksi
    ) {
        when (pendingOwnerPinActionType) {
            "kas_kecil" -> OwnerPinActionRequest.OpenKasKecil
            "void" -> pendingOwnerPinTxId?.let { id ->
                allCandidateTransaksi.firstOrNull { it.transaksi.id == id }
                    ?.let { OwnerPinActionRequest.OpenVoid(it) }
            }
            else -> null
        }
    }

    fun launchDirectPrintReceipt(twd: TransaksiWithDetails) {
        if (isDirectPrintingReceipt) return
        isDirectPrintingReceipt = true
        val safeCopies = uiState.pengaturanToko.jumlahSalinanStruk.coerceIn(1, 5)
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                withTimeoutOrNull(12_000L) {
                    BluetoothPrinterHelper.printConfiguredTarget58mm(
                        context = context,
                        target = ThermalPrintTarget.CUSTOMER_RECEIPT,
                        pengaturan = uiState.pengaturanToko,
                        transaksiWithDetails = twd,
                        copies = safeCopies
                    )
                }
            }
            isDirectPrintingReceipt = false
            when {
                res == null -> {
                    Toast.makeText(
                        context,
                        "Koneksi printer timeout. Silakan pilih printer.",
                        Toast.LENGTH_SHORT
                    ).show()
                    printerDialogTargetId = twd.transaksi.id
                }
                res.isSuccess -> {
                    val printerName = res.getOrNull()?.name ?: "printer default"
                    Toast.makeText(
                        context,
                        "Struk (${safeCopies}x) berhasil dicetak ke $printerName",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                else -> {
                    val err = res.exceptionOrNull()
                    if (err !is BluetoothPrinterHelper.PrinterNotConfiguredException) {
                        Toast.makeText(
                            context,
                            err?.message ?: "Gagal mencetak ke printer tersimpan.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    printerDialogTargetId = twd.transaksi.id
                }
            }
        }
    }

    val directPrintPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val target = pendingDirectPrintTx
        pendingDirectPrintTx = null
        if (target == null) return@rememberLauncherForActivityResult
        val granted = result.values.any { it } || BluetoothPrinterHelper.hasBluetoothPermission(context)
        if (granted) {
            launchDirectPrintReceipt(target)
        } else {
            printerDialogTargetId = target.transaksi.id
        }
    }

    fun handleDirectPrintReceipt(twd: TransaksiWithDetails) {
        if (BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.CUSTOMER_RECEIPT, uiState.pengaturanToko)) {
            printerDialogTargetId = twd.transaksi.id
            return
        }
        if (!BluetoothPrinterHelper.hasBluetoothPermission(context)) {
            pendingDirectPrintTx = twd
            directPrintPermissionLauncher.launch(BluetoothPrinterHelper.requiredPermissions())
            return
        }
        launchDirectPrintReceipt(twd)
    }

    fun requestVoidTransaksi(twd: TransaksiWithDetails) {
        if (uiState.isKaryawanMode) {
            authorizedVoidPin = null
            pendingOwnerPinActionType = "void"
            pendingOwnerPinTxId = twd.transaksi.id
        } else {
            authorizedVoidPin = null
            voidDialogTargetId = twd.transaksi.id
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        if (!uiState.feedbackMessage.isNullOrBlank()) {
            viewModel.clearFeedback()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SubtleGrayBg)
    ) {
        val isPortrait = qiloIsPortraitLayout(
            maxWidth.coerceAtLeast(1.dp),
            maxHeight.coerceAtLeast(1.dp)
        )
        val isCompact = !isPortrait

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Editorial Header: Buku Laporan + Export PDF (Owner only) + Refresh
            LaporanEditorialHeader(
                showExportPdf = !uiState.isKaryawanMode,
                isCompact = isCompact,
                onExportPdf = { viewModel.exportPdf(context) },
                onRefresh = viewModel::refreshLaporan
            )

            // Material 3 Underline Navigation Strip (Mode Karyawan hanya melihat tab Riwayat)
            LaporanUnderlineTabs(
                selectedTab = uiState.activeMainTab,
                isKaryawanMode = uiState.isKaryawanMode,
                isCompact = isCompact,
                onSelectTab = viewModel::onSelectMainTab
            )

            // Period Dropdown Pill (terkunci pada Mode Karyawan) + Tombol Kas Kecil di kanan
            LaporanPeriodControlRow(
                uiState = uiState,
                isCompact = isCompact,
                onSelectPeriod = { period ->
                    if (!uiState.isKaryawanMode) {
                        if (period == PeriodeFilter.RENTANG_TANGGAL) {
                            showDateRangeDialog = true
                        } else {
                            viewModel.onSelectPeriod(period)
                        }
                    }
                },
                onOpenKasKecil = {
                    if (uiState.isKaryawanMode) {
                        authorizedKasKecilPin = null
                        pendingOwnerPinActionType = "kas_kecil"
                        pendingOwnerPinTxId = null
                    } else {
                        authorizedKasKecilPin = null
                        showKasKecilDialog = true
                    }
                }
            )

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (uiState.activeMainTab) {
                    LaporanMainTab.RINGKASAN -> {
                        LaporanRingkasanContent(
                            uiState = uiState,
                            isPortrait = isPortrait,
                            onOpenRiwayat = { viewModel.onSelectMainTab(LaporanMainTab.RIWAYAT) }
                        )
                    }
                    LaporanMainTab.PENJUALAN -> {
                        LaporanPenjualanContent(
                            uiState = uiState,
                            isPortrait = isPortrait
                        )
                    }
                    LaporanMainTab.RIWAYAT -> {
                        RiwayatDetailContent(
                            uiState = uiState,
                            isPortrait = isPortrait,
                            onSelectTab = viewModel::onSelectListTab,
                            onSelectTransaksi = { id ->
                                viewModel.onSelectTransaksi(id)
                                if (isPortrait) showPortraitReceiptSheet = true
                            },
                            onDeleteKasKecil = viewModel::hapusPengeluaranKas,
                            onShareReceiptPdf = { twd ->
                                PdfReceiptGenerator.generateAndShareReceiptPdf(
                                    context = context,
                                    transaksiWithDetails = twd,
                                    pengaturan = uiState.pengaturanToko
                                ).onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "Gagal membuat struk PDF: ${err.localizedMessage}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onPrintThermal = ::handleDirectPrintReceipt,
                            onVoidTransaksi = ::requestVoidTransaksi
                        )
                    }
                }
            }
        }
    }

    if (showPortraitReceiptSheet) {
        val selected = uiState.selectedTransaksi
        if (selected != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showPortraitReceiptSheet = false },
                sheetState = sheetState,
                sheetMaxWidth = QiloResponsiveTokens.BottomSheetMaxWidth,
                containerColor = CardSurfaceLight
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SubtleGrayBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detail Struk",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EspressoDark,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!selected.transaksi.isVoid) {
                                OutlinedButton(
                                    onClick = { requestVoidTransaksi(selected) },
                                    border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TerracottaRed),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("portrait_void_transaksi_button")
                                ) {
                                    Icon(Icons.Filled.Block, contentDescription = "Void Transaksi", modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Void", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    PdfReceiptGenerator.generateAndShareReceiptPdf(
                                        context = context,
                                        transaksiWithDetails = selected,
                                        pengaturan = uiState.pengaturanToko
                                    ).onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            "Gagal membuat struk PDF: ${err.localizedMessage}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Bagikan PDF", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bagikan", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { handleDirectPrintReceipt(selected) },
                                enabled = !isDirectPrintingReceipt,
                                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                if (isDirectPrintingReceipt) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.Print, contentDescription = "Cetak 58mm", modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cetak", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(
                                onClick = { showPortraitReceiptSheet = false },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = EspressoDark)
                            }
                        }
                    }

                    HorizontalDivider(color = OutlineWarm)

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        ReceiptPreviewCard(
                            transaksiWithDetails = selected,
                            showIngredientsBreakdown = !uiState.isKaryawanMode,
                            pengaturanToko = uiState.pengaturanToko
                        )
                    }
                }
            }
        }
    }

    if (showDateRangeDialog) {
        LaporanDateRangeDialog(
            initialStartMillis = uiState.customStartMillis,
            initialEndMillis = uiState.customEndMillis,
            onDismiss = { showDateRangeDialog = false },
            onConfirm = { start, end ->
                viewModel.onSelectCustomDateRange(start, end)
                showDateRangeDialog = false
            }
        )
    }

    if (showKasKecilDialog) {
        CatatKasKecilDialog(
            onDismiss = {
                showKasKecilDialog = false
                authorizedKasKecilPin = null
            },
            onConfirm = { keterangan, nominal, metode ->
                viewModel.tambahPengeluaranKas(
                    keterangan = keterangan,
                    nominal = nominal,
                    metodePembayaran = metode,
                    authorizedOwnerPin = authorizedKasKecilPin
                )
                showKasKecilDialog = false
                authorizedKasKecilPin = null
            }
        )
    }

    printerDialogTarget?.let { twd ->
        BluetoothPrinterPickerDialog(
            transaksiWithDetails = twd,
            pengaturanToko = uiState.pengaturanToko,
            onDismiss = { printerDialogTargetId = null }
        )
    }

    voidDialogTarget?.let { twd ->
        VoidTransaksiDialog(
            transaksiWithDetails = twd,
            onDismiss = {
                voidDialogTargetId = null
                authorizedVoidPin = null
            },
            onConfirm = { alasan, kembalikanStok ->
                viewModel.voidTransaksi(
                    transaksiId = twd.transaksi.id,
                    alasan = alasan,
                    kembalikanStok = kembalikanStok,
                    authorizedOwnerPin = authorizedVoidPin
                )
                voidDialogTargetId = null
                authorizedVoidPin = null
            }
        )
    }

    pendingOwnerPinAction?.let { action ->
        val targetLabel = when (action) {
            OwnerPinActionRequest.OpenKasKecil -> "fitur Kas Kecil"
            is OwnerPinActionRequest.OpenVoid -> "fitur Void Transaksi"
        }
        OwnerPinVerifyDialog(
            targetDescription = targetLabel,
            expectedPinLength = uiState.pengaturanToko.ownerPin.length.coerceIn(5, 6),
            onVerifyOwnerPin = { inputPin ->
                val verified = viewModel.verifyOwnerPin(inputPin)
                if (verified) {
                    when (action) {
                        OwnerPinActionRequest.OpenKasKecil -> {
                            authorizedKasKecilPin = inputPin
                            pendingOwnerPinActionType = null
                            pendingOwnerPinTxId = null
                            showKasKecilDialog = true
                        }
                        is OwnerPinActionRequest.OpenVoid -> {
                            authorizedVoidPin = inputPin
                            pendingOwnerPinActionType = null
                            pendingOwnerPinTxId = null
                            voidDialogTargetId = action.transaksi.transaksi.id
                        }
                    }
                }
                verified
            },
            onDismiss = {
                pendingOwnerPinActionType = null
                pendingOwnerPinTxId = null
            }
        )
    }
}

@Composable
private fun LaporanEditorialHeader(
    showExportPdf: Boolean,
    isCompact: Boolean = false,
    onExportPdf: () -> Unit,
    onRefresh: () -> Unit
) {
    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isCompact) 14.dp else 16.dp,
                        end = if (isCompact) 8.dp else 10.dp,
                        top = if (isCompact) 6.dp else 10.dp,
                        bottom = if (isCompact) 4.dp else 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
            Text(
                text = "Buku Laporan",
                fontSize = if (isCompact) 16.sp else 21.sp,
                fontWeight = FontWeight.Bold,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showExportPdf) {
                    Surface(
                        onClick = onExportPdf,
                        shape = RoundedCornerShape(if (isCompact) 8.dp else 10.dp),
                        color = NeutralChipSurface,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .heightIn(min = if (isCompact) 32.dp else 40.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 9.dp else 10.dp,
                                vertical = if (isCompact) 5.dp else 8.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = "Ekspor PDF",
                                tint = InkDark,
                                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                            )
                            Text(
                                text = "PDF",
                                fontSize = if (isCompact) 11.5.sp else 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .then(if (isCompact) Modifier.size(36.dp) else Modifier.minimumInteractiveComponentSize())
                        .testTag("refresh_laporan_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Perbarui Laporan",
                        tint = InkDark,
                        modifier = Modifier.size(if (isCompact) 19.dp else 22.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun LaporanUnderlineTabs(
    selectedTab: LaporanMainTab,
    isKaryawanMode: Boolean,
    isCompact: Boolean = false,
    onSelectTab: (LaporanMainTab) -> Unit
) {
    val visibleTabs = if (isKaryawanMode) {
        listOf(LaporanMainTab.RIWAYAT)
    } else {
        LaporanMainTab.entries
    }
    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                visibleTabs.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val tabIcon = when (tab) {
                        LaporanMainTab.RINGKASAN -> Icons.Outlined.AccountBalanceWallet
                        LaporanMainTab.PENJUALAN -> Icons.AutoMirrored.Filled.TrendingUp
                        LaporanMainTab.RIWAYAT -> Icons.Outlined.ReceiptLong
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (isCompact) 36.dp else 48.dp)
                            .clickable { onSelectTab(tab) }
                            .testTag("laporan_tab_${tab.name}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                vertical = if (isCompact) 6.dp else 11.dp,
                                horizontal = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 6.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (isSelected) EmeraldPrimary else InkMuted,
                                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                            )
                            Text(
                                text = tab.label,
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) EmeraldDeep else InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(if (isCompact) 2.5.dp else 3.dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        )
                    }
                    }
                }
            }
            HorizontalDivider(color = BorderLight)
        }
    }
}

@Composable
private fun LaporanPeriodControlRow(
    uiState: HistoriUiState,
    isCompact: Boolean = false,
    onSelectPeriod: (PeriodeFilter) -> Unit,
    onOpenKasKecil: () -> Unit
) {
    var periodMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompact) 12.dp else 14.dp,
                            vertical = if (isCompact) 6.dp else 8.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    Surface(
                        onClick = { if (!uiState.isKaryawanMode) periodMenuExpanded = true },
                        enabled = !uiState.isKaryawanMode,
                        shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                        color = NeutralChipSurface,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .height(if (isCompact) 34.dp else 42.dp)
                            .testTag("period_dropdown_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isCompact) 10.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DateRange,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                            )
                            Text(
                                text = uiState.periodDisplayLabel,
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (uiState.isKaryawanMode) Icons.Filled.Lock else Icons.Filled.KeyboardArrowDown,
                                contentDescription = if (uiState.isKaryawanMode) "Periode terkunci ke Hari Ini" else "Pilih Periode",
                                tint = InkMuted,
                                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                            )
                        }
                    }

                    if (!uiState.isKaryawanMode) {
                        DropdownMenu(
                            expanded = periodMenuExpanded,
                            onDismissRequest = { periodMenuExpanded = false },
                            containerColor = CanvasWhite,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.width(210.dp)
                        ) {
                            PeriodeFilter.entries.forEach { period ->
                                val isSelected = uiState.selectedPeriod == period
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = period.label,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) EmeraldDeep else InkDark
                                        )
                                    },
                                    onClick = {
                                        periodMenuExpanded = false
                                        onSelectPeriod(period)
                                    },
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) MintContainer.copy(alpha = 0.55f) else CanvasWhite
                                        )
                                        .testTag("period_${period.name}")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    onClick = onOpenKasKecil,
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                    color = MintContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(if (isCompact) 34.dp else 42.dp)
                        .testTag("catat_kas_kecil_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isCompact) 10.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircle,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                        )
                        Text(
                            text = "Kas Kecil",
                            fontSize = if (isCompact) 12.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep,
                            maxLines = 1
                        )
                    }
                }
            }
            }
            HorizontalDivider(color = BorderLight.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun RiwayatDetailContent(
    uiState: HistoriUiState,
    isPortrait: Boolean,
    onSelectTab: (HistoriListTab) -> Unit,
    onSelectTransaksi: (Long) -> Unit,
    onDeleteKasKecil: (PengeluaranKas) -> Unit,
    onShareReceiptPdf: (TransaksiWithDetails) -> Unit,
    onPrintThermal: (TransaksiWithDetails) -> Unit,
    onVoidTransaksi: (TransaksiWithDetails) -> Unit
) {
    if (isPortrait) {
        CenteredMaxWidthContainer(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            maxWidth = QiloResponsiveTokens.MainContentMaxWidth
        ) {
            HistoriListCard(
                uiState = uiState,
                onSelectTab = onSelectTab,
                onSelectTransaksi = onSelectTransaksi,
                onDeleteKasKecil = onDeleteKasKecil,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        CenteredMaxWidthContainer(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            maxWidth = QiloResponsiveTokens.MainContentMaxWidth
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            HistoriListCard(
                uiState = uiState,
                isCompact = true,
                onSelectTab = onSelectTab,
                onSelectTransaksi = onSelectTransaksi,
                onDeleteKasKecil = onDeleteKasKecil,
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
            )

            Surface(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
                color = CardSurfaceLight,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, OutlineWarm)
            ) {
                val selected = uiState.selectedTransaksi
                if (selected == null) {
                    EmptyHistoryBox("Pilih transaksi di daftar sebelah kiri untuk meninjau struk & rincian pemakaian stok.")
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NeutralChipSurface.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.transaksi.nomorStruk,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EspressoDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (uiState.isKaryawanMode) "Pratinjau Struk" else "Struk & Pemotongan Bahan",
                                    fontSize = 10.5.sp,
                                    color = InkMuted,
                                    maxLines = 1
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (!selected.transaksi.isVoid) {
                                    OutlinedButton(
                                        onClick = { onVoidTransaksi(selected) },
                                        border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TerracottaRed),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("void_transaksi_button")
                                    ) {
                                        Icon(Icons.Filled.Block, contentDescription = "Void Transaksi", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Void", fontSize = 11.5.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onShareReceiptPdf(selected) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Bagikan PDF", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Bagikan", fontSize = 11.5.sp)
                                }
                                Button(
                                    onClick = { onPrintThermal(selected) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Filled.Print, contentDescription = "Cetak 58mm", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Cetak 58mm", fontSize = 11.5.sp)
                                }
                            }
                        }

                        HorizontalDivider(color = OutlineWarm)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(SubtleGrayBg.copy(alpha = 0.5f))
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            ReceiptPreviewCard(
                                transaksiWithDetails = selected,
                                showIngredientsBreakdown = !uiState.isKaryawanMode,
                                pengaturanToko = uiState.pengaturanToko
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun HistoriListCard(
    uiState: HistoriUiState,
    onSelectTab: (HistoriListTab) -> Unit,
    onSelectTransaksi: (Long) -> Unit,
    onDeleteKasKecil: (PengeluaranKas) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = CardSurfaceLight,
        shape = RoundedCornerShape(if (isCompact) 14.dp else 20.dp),
        border = BorderStroke(1.dp, OutlineWarm)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pill Filter Sub-Tabs instead of traditional Material TabRow
            val subTabs = listOf(
                Triple(HistoriListTab.TRANSAKSI, "Transaksi", uiState.transaksiList.size),
                Triple(HistoriListTab.KAS_KECIL, "Kas", uiState.pengeluaranList.size),
                Triple(HistoriListTab.STOK, "Stock", uiState.stokLogList.size),
                Triple(HistoriListTab.WASTE, "Waste", uiState.wasteList.size)
            )

            LazyRow(
                contentPadding = PaddingValues(
                    horizontal = if (isCompact) 9.dp else 12.dp,
                    vertical = if (isCompact) 7.dp else 10.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
            ) {
                items(subTabs) { (tab, label, count) ->
                    val isSelected = uiState.activeListTab == tab
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(if (isCompact) 9.dp else 12.dp),
                        color = if (isSelected) EmeraldPrimary else NeutralChipSurface,
                        modifier = Modifier
                            .heightIn(min = if (isCompact) 32.dp else 42.dp)
                            .testTag("histori_tab_${tab.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 9.dp else 12.dp,
                                vertical = if (isCompact) 5.dp else 8.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else InkDark
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) Color.White.copy(alpha = 0.24f) else CanvasWhite
                            ) {
                                Text(
                                    text = "$count",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isCompact) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else InkMuted,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderLight)

            val listPadding = if (isCompact) 9.dp else 12.dp
            val listSpacing = if (isCompact) 7.dp else 10.dp

            when (uiState.activeListTab) {
                HistoriListTab.TRANSAKSI -> {
                    if (uiState.transaksiList.isEmpty()) {
                        EmptyHistoryBox("Belum ada transaksi pada periode ini.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(listPadding),
                            verticalArrangement = Arrangement.spacedBy(listSpacing),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.transaksiList, key = { it.transaksi.id }) { twd ->
                                val isSelected = uiState.selectedTransaksi?.transaksi?.id == twd.transaksi.id
                                TransaksiHistoryRowCard(
                                    twd = twd,
                                    isSelected = isSelected,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact,
                                    onClick = { onSelectTransaksi(twd.transaksi.id) }
                                )
                            }
                        }
                    }
                }
                HistoriListTab.KAS_KECIL -> {
                    if (uiState.pengeluaranList.isEmpty()) {
                        EmptyHistoryBox("Belum ada pengeluaran kas kecil pada periode ini.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(listPadding),
                            verticalArrangement = Arrangement.spacedBy(listSpacing),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.pengeluaranList, key = { it.id }) { kas ->
                                KasKecilRowCard(
                                    pengeluaran = kas,
                                    canDelete = !uiState.isKaryawanMode,
                                    isCompact = isCompact,
                                    onDelete = { onDeleteKasKecil(kas) }
                                )
                            }
                        }
                    }
                }
                HistoriListTab.STOK -> {
                    if (uiState.stokLogList.isEmpty()) {
                        EmptyHistoryBox("Belum ada riwayat input stock atau restock pada periode ini.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(listPadding),
                            verticalArrangement = Arrangement.spacedBy(listSpacing),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.stokLogList, key = { it.id }) { log ->
                                StockLogRowCard(
                                    log = log,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact
                                )
                            }
                        }
                    }
                }
                HistoriListTab.WASTE -> {
                    if (uiState.wasteList.isEmpty()) {
                        EmptyHistoryBox("Belum ada log bahan rusak / waste pada periode ini.")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(listPadding),
                            verticalArrangement = Arrangement.spacedBy(listSpacing),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.wasteList, key = { it.id }) { waste ->
                                WasteLogRowCard(
                                    waste = waste,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransaksiHistoryRowCard(
    twd: TransaksiWithDetails,
    isSelected: Boolean,
    isKaryawanMode: Boolean,
    isCompact: Boolean = false,
    onClick: () -> Unit
) {
    val t = twd.transaksi
    val isVoid = t.isVoid
    val laba = t.effectiveProfit()
    val accentBar = when {
        isVoid -> TerracottaRed
        isSelected -> EmeraldDeep
        else -> EmeraldPrimary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isCompact) 11.dp else 14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
        color = when {
            isSelected -> MintContainer.copy(alpha = 0.55f)
            isVoid -> TerracottaContainer.copy(alpha = 0.25f)
            else -> SubtleGrayBg
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = when {
                isSelected -> EmeraldPrimary
                isVoid -> TerracottaRed.copy(alpha = 0.45f)
                else -> BorderLight
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentBar)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(if (isCompact) 9.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = t.nomorStruk,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 12.sp else 13.sp,
                            color = if (isVoid) InkMuted else EspressoDark,
                            textDecoration = if (isVoid) TextDecoration.LineThrough else TextDecoration.None
                        )
                        if (isVoid) {
                            Surface(
                                color = TerracottaRed,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "VOID",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = if (t.metodePembayaran == "Tunai") MintContainer else WarmCreamSurface,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = t.metodePembayaran,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (t.metodePembayaran == "Tunai") EmeraldDeep else EspressoDark,
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 6.dp else 8.dp,
                                vertical = if (isCompact) 2.dp else 3.dp
                            )
                        )
                    }
                }

                val tipeLabel = if (t.tipePesanan.isNotBlank()) {
                    if (t.nomorMeja.isNotBlank()) " • ${t.tipePesanan} (${t.nomorMeja})" else " • ${t.tipePesanan}"
                } else ""

                Text(
                    text = CurrencyFormatter.formatDateTime(t.waktuTransaksi) +
                        " • Kasir: ${t.namaKasir.ifBlank { "Pemilik" }}" +
                        tipeLabel +
                        if (t.namaPelanggan.isNotBlank()) " • ${t.namaPelanggan}" else "",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    color = TextSecondaryMocha,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isKaryawanMode) {
                            "Total ${CurrencyFormatter.formatRupiah(t.totalBayar)}"
                        } else {
                            "Jual ${CurrencyFormatter.formatRupiah(t.totalBayar)}"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isVoid) InkMuted else EspressoDark,
                        textDecoration = if (isVoid) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (!isKaryawanMode) {
                        if (isVoid) {
                            Text(
                                text = "Dibatalkan",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TerracottaRed
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "HPP ${CurrencyFormatter.formatRupiah(t.totalHpp)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isCompact) 10.sp else 11.sp,
                                    color = TextSecondaryMocha
                                )
                                Text(
                                    text = "+${CurrencyFormatter.formatRupiah(laba)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KasKecilRowCard(
    pengeluaran: PengeluaranKas,
    canDelete: Boolean,
    isCompact: Boolean = false,
    onDelete: () -> Unit
) {
    val isQris = pengeluaran.metodePembayaran.equals("QRIS", ignoreCase = true)
    Surface(
        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
        color = SubtleGrayBg,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(AmberWarning)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        horizontal = if (isCompact) 9.dp else 12.dp,
                        vertical = if (isCompact) 7.dp else 10.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 28.dp else 34.dp)
                            .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                            .background(AmberWarningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isQris) Icons.Outlined.QrCode2 else Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = pengeluaran.keterangan,
                                fontSize = if (isCompact) 12.5.sp else 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = if (isQris) WarmCreamSurface else MintContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isQris) "QRIS" else "Cash",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isQris) EspressoDark else EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = CurrencyFormatter.formatDateTime(pengeluaran.waktu),
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            color = TextSecondaryMocha
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "-${CurrencyFormatter.formatRupiah(pengeluaran.nominal)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        color = TerracottaRed
                    )
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.then(
                                if (isCompact) Modifier.size(30.dp) else Modifier.minimumInteractiveComponentSize()
                            )
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Hapus kas kecil",
                                tint = TerracottaRed,
                                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockLogRowCard(
    log: LogStok,
    isKaryawanMode: Boolean,
    isCompact: Boolean = false
) {
    val isInputBaru = log.tipeAksi == "INPUT_STOK"
    val isOpname = log.tipeAksi == "OPNAME"
    val isNegative = log.jumlahTambah < 0.0
    val badgeText = when (log.tipeAksi) {
        "INPUT_STOK" -> "Input Stock"
        "OPNAME" -> "Stock Opname"
        "KULAKAN" -> "Kulakan"
        else -> "Restock"
    }
    val badgeBg = when {
        isOpname && isNegative -> TerracottaContainer
        isOpname -> AmberWarningContainer
        isInputBaru -> MintContainer
        else -> SageGreenContainer
    }
    val badgeTextColor = when {
        isOpname && isNegative -> TerracottaRed
        isOpname -> AmberWarning
        isInputBaru -> EmeraldDeep
        else -> SageGreen
    }
    val deltaPrefix = if (log.jumlahTambah >= 0.0) "+" else "-"
    val deltaAbs = kotlin.math.abs(log.jumlahTambah)

    Surface(
        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
        color = SubtleGrayBg,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.testTag("stok_log_card_${log.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(badgeTextColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(if (isCompact) 9.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 28.dp else 34.dp)
                            .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = badgeTextColor,
                            modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${log.namaItem} ($deltaPrefix${CurrencyFormatter.formatStok(deltaAbs, log.satuan)})",
                                fontSize = if (isCompact) 12.5.sp else 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                color = badgeBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeTextColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        val stokSebelumStr = CurrencyFormatter.formatStok(log.stokSebelum, log.satuan)
                        val stokSesudahStr = CurrencyFormatter.formatStok(log.stokSesudah, log.satuan)
                        val kategoriPrefix = if (log.kategoriItem == "Produk Jadi") "Produk Jadi • " else ""
                        Text(
                            text = "${kategoriPrefix}Stok: $stokSebelumStr → $stokSesudahStr • ${CurrencyFormatter.formatDateTime(log.waktu)}",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            color = TextSecondaryMocha
                        )
                        if (log.catatan.isNotBlank()) {
                            Text(
                                text = log.catatan,
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = EmeraldDeep,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (!isKaryawanMode && log.totalHargaBeli > 0L) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = CurrencyFormatter.formatRupiah(log.totalHargaBeli),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 11.5.sp else 12.sp,
                        color = EmeraldDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun WasteLogRowCard(
    waste: LogWaste,
    isKaryawanMode: Boolean,
    isCompact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
        color = AmberWarningContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(TerracottaRed)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(if (isCompact) 9.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 28.dp else 34.dp)
                            .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                            .background(TerracottaContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = TerracottaRed,
                            modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${waste.namaBahan} (-${CurrencyFormatter.formatStok(waste.jumlahRusak, waste.satuan)})",
                            fontSize = if (isCompact) 12.5.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = EspressoDark
                        )
                        Text(
                            text = "Alasan: ${waste.alasan} • ${CurrencyFormatter.formatDateTime(waste.waktu)}",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            color = TextSecondaryMocha
                        )
                    }
                }
                if (!isKaryawanMode) {
                    Text(
                        text = "Rugi ${CurrencyFormatter.formatRupiah(waste.nilaiKerugianHpp)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 11.5.sp else 12.sp,
                        color = TerracottaRed
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = TextSecondaryMocha, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondaryMocha)
        }
    }
}

@Composable
private fun CatatKasKecilDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Long, String) -> Unit
) {
    var keterangan by remember { mutableStateOf("") }
    var nominalText by remember { mutableStateOf("") }
    var metodePembayaran by remember { mutableStateOf("Cash") }
    val nominal = nominalText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Catat Pengeluaran Kas Kecil", fontWeight = FontWeight.Bold, color = InkDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (metodePembayaran == "QRIS") {
                        "Pengeluaran via QRIS dicatat sebagai QRIS Out dan mengurangi keuntungan bersih tanpa memotong tunai di laci."
                    } else {
                        "Pengeluaran via Cash dicatat sebagai Cash Out dan mengurangi estimasi uang tunai di laci kasir."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                Text(
                    text = "Metode Pengeluaran",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val methods = listOf(
                        Triple("Cash", Icons.Outlined.Payments, "kas_kecil_metode_cash"),
                        Triple("QRIS", Icons.Outlined.QrCode2, "kas_kecil_metode_qris")
                    )
                    methods.forEach { (label, icon, tag) ->
                        val selected = metodePembayaran == label
                        Surface(
                            onClick = { metodePembayaran = label },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MintContainer else NeutralChipSurface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) EmeraldPrimary else BorderLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(tag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) EmeraldDeep else InkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) EmeraldDeep else InkDark
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = keterangan,
                    onValueChange = { keterangan = it },
                    label = { Text("Keterangan Pengeluaran") },
                    placeholder = { Text("Misal: Beli Es Batu Tambahan, Bayar Parkir") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kas_kecil_keterangan_input")
                )
                OutlinedTextField(
                    value = nominalText,
                    onValueChange = { nominalText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    placeholder = { Text("25000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kas_kecil_nominal_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(keterangan, nominal, metodePembayaran) },
                enabled = keterangan.isNotBlank() && nominal > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("kas_kecil_save_button")
            ) {
                Text("Simpan Pengeluaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun VoidTransaksiDialog(
    transaksiWithDetails: TransaksiWithDetails,
    onDismiss: () -> Unit,
    onConfirm: (alasan: String, kembalikanStok: Boolean) -> Unit
) {
    val t = transaksiWithDetails.transaksi
    var alasan by remember { mutableStateOf("") }
    var kembalikanStok by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        icon = {
            Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = null,
                tint = TerracottaRed
            )
        },
        title = {
            Text(
                text = "Void Transaksi ${t.nomorStruk}?",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = TerracottaContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Total ${CurrencyFormatter.formatRupiah(t.totalBayar)} akan dikeluarkan dari omzet, laba, dan rekonsiliasi laci.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EspressoDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it },
                    label = { Text("Alasan Void (Opsional)") },
                    placeholder = { Text("Misal: Salah input menu / pelanggan batal") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("void_alasan_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { kembalikanStok = !kembalikanStok }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kembalikan Stok Terpakai",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = InkDark
                        )
                        Text(
                            text = "Bahan baku & produk jadi transaksi ini akan dikembalikan ke inventori.",
                            fontSize = 11.sp,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = kembalikanStok,
                        onCheckedChange = { kembalikanStok = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                        modifier = Modifier.testTag("void_kembalikan_stok_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(alasan, kembalikanStok) },
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                modifier = Modifier.testTag("confirm_void_transaksi_button")
            ) {
                Text("Konfirmasi Void", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkMuted)
            }
        }
    )
}
