package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.ShiftLiveSummary
import com.example.ui.components.QiloDialogProperties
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
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.ZReportData

@Composable
fun ShiftDashboardCard(
    shiftSummary: ShiftLiveSummary,
    onBukaShiftClick: () -> Unit,
    onTutupShiftClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier,
    isKaryawanMode: Boolean = false,
    useModalAwal: Boolean = true,
    isCompact: Boolean = false
) {
    val isOpen = shiftSummary.isShiftOpen
    val active = shiftSummary.activeShift
    val lastClosed = shiftSummary.recentClosedShifts.firstOrNull { it.status == "TUTUP" }

    Card(
        shape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(
            1.dp,
            if (isOpen) EmeraldPrimary.copy(alpha = 0.35f) else BorderLight
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shift_dashboard_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 11.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 34.dp else 40.dp)
                        .clip(RoundedCornerShape(if (isCompact) 9.dp else 10.dp))
                        .background(if (isOpen) MintContainer else AmberWarningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOpen) Icons.Filled.LockOpen else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (isOpen) EmeraldDeep else AmberWarning,
                        modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Shift Kasir",
                            color = InkDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 14.sp else 16.sp
                        )
                        Surface(
                            color = if (isOpen) MintContainer else NeutralChipSurface,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isOpen) "Aktif" else "Tutup",
                                color = if (isOpen) EmeraldDeep else InkMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompact) 10.sp else 11.sp,
                                modifier = Modifier.padding(
                                    horizontal = if (isCompact) 6.dp else 8.dp,
                                    vertical = if (isCompact) 1.dp else 2.dp
                                )
                            )
                        }
                    }

                    Text(
                        text = if (isOpen && active != null) {
                            "Kasir: ${active.namaKasir} • Buka ${CurrencyFormatter.formatHourMinute(active.waktuBuka)}"
                        } else if (!isKaryawanMode && lastClosed != null) {
                            "Terakhir ditutup ${CurrencyFormatter.formatDateTime(lastClosed.waktuTutup)}"
                        } else {
                            "Buka shift saat mulai bertugas & tutup saat selesai"
                        },
                        color = InkMuted,
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isKaryawanMode) {
                    OutlinedButton(
                        onClick = onHistoryClick,
                        shape = RoundedCornerShape(if (isCompact) 8.dp else 10.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompact) 8.dp else 10.dp,
                            vertical = 0.dp
                        ),
                        modifier = Modifier
                            .heightIn(min = if (isCompact) 32.dp else 40.dp)
                            .testTag("shift_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Riwayat Shift",
                            tint = InkDark,
                            modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Riwayat",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark
                        )
                    }
                }
            }

            if (isOpen && !isKaryawanMode) {
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                    color = SubtleGrayBg,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(if (isCompact) 9.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Uang Tunai Diharapkan di Laci",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                color = InkMuted
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(shiftSummary.uangDiharapkan),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompact) 13.5.sp else 15.sp,
                                color = EmeraldDeep
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (useModalAwal || shiftSummary.modalAwal > 0L) {
                                    "Modal: ${CurrencyFormatter.formatRupiahCompact(shiftSummary.modalAwal)}"
                                } else {
                                    "Tanpa modal awal"
                                },
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                color = InkMuted
                            )
                            Text(
                                text = "Tunai +${CurrencyFormatter.formatRupiahCompact(shiftSummary.penjualanTunai)} • ${shiftSummary.jumlahTransaksi} trx",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Button(
                onClick = if (isOpen) onTutupShiftClick else onBukaShiftClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isOpen) TerracottaRed else EmeraldPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 38.dp else 48.dp)
                    .testTag(if (isOpen) "tutup_shift_button" else "buka_shift_button")
            ) {
                Icon(
                    imageVector = if (isOpen) Icons.Outlined.Lock else Icons.Filled.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(if (isCompact) 6.dp else 8.dp))
                Text(
                    text = if (isOpen) "Tutup Shift & Hitung Laci" else "Buka Shift",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 12.5.sp else 14.sp
                )
            }
        }
    }
}

@Composable
fun KasirShiftStatusChip(
    shiftSummary: ShiftLiveSummary,
    onClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val isOpen = shiftSummary.isShiftOpen
    val active = shiftSummary.activeShift

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
            color = if (isOpen) MintContainer else AmberWarningContainer,
            border = BorderStroke(
                1.dp,
                if (isOpen) EmeraldPrimary.copy(alpha = 0.35f) else AmberWarning.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = if (isCompact) 36.dp else 44.dp)
                .testTag("kasir_shift_status_chip")
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (isCompact) 9.dp else 10.dp,
                    vertical = if (isCompact) 4.dp else 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isOpen) Icons.Filled.PointOfSale else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (isOpen) EmeraldDeep else AmberWarning,
                        modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                    )
                    Text(
                        text = if (isOpen && active != null) {
                            "Shift ${active.namaKasir} • Laci ${CurrencyFormatter.formatRupiahCompact(shiftSummary.uangDiharapkan)}"
                        } else {
                            "Shift belum dibuka • Ketuk untuk Buka Shift"
                        },
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOpen) EmeraldDeep else InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (isOpen) "Tutup" else "Buka",
                    fontSize = if (isCompact) 10.5.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOpen) TerracottaRed else EmeraldDeep,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }

        Surface(
            onClick = onHistoryClick,
            shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
            color = CanvasWhite,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier
                .size(if (isCompact) 36.dp else 44.dp)
                .testTag("kasir_shift_history_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = "Riwayat Shift Kasir",
                    tint = InkDark,
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BukaShiftDialog(
    namaKasir: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit,
    useModalAwal: Boolean = true
) {
    var modalText by remember(useModalAwal) {
        mutableStateOf(if (useModalAwal) "200000" else "0")
    }
    var catatanText by remember { mutableStateOf("") }
    val modalVal = if (useModalAwal) {
        modalText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    } else {
        0L
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LockOpen,
                    contentDescription = null,
                    tint = EmeraldPrimary
                )
                Text("Buka Shift Kasir", fontWeight = FontWeight.Bold, color = InkDark)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Kasir bertugas: ${namaKasir.ifBlank { "Pemilik" }}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldDeep
                )
                if (useModalAwal) {
                    OutlinedTextField(
                        value = modalText,
                        onValueChange = { modalText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Modal Awal Laci (Rp)") },
                        prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buka_shift_modal_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0L, 100_000L, 200_000L, 300_000L, 500_000L).forEach { preset ->
                            Surface(
                                onClick = { modalText = preset.toString() },
                                shape = RoundedCornerShape(50),
                                color = if (modalVal == preset) MintContainer else NeutralChipSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (modalVal == preset) EmeraldPrimary else BorderLight
                                )
                            ) {
                                Text(
                                    text = if (preset == 0L) "Rp 0" else CurrencyFormatter.formatRupiahCompact(preset),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (modalVal == preset) EmeraldDeep else InkDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MintContainer,
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buka_shift_no_modal_info")
                    ) {
                        Text(
                            text = "Mode shift tanpa uang modal awal aktif (Modal awal: Rp 0).",
                            fontSize = 12.sp,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = catatanText,
                    onValueChange = { catatanText = it },
                    label = { Text("Catatan Buka Shift (Opsional)") },
                    placeholder = { Text("Misal: Shift Pagi, uang receh lengkap") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buka_shift_catatan_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(modalVal, catatanText) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_buka_shift_button")
            ) {
                Text("Buka Shift", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkMuted)
            }
        }
    )
}

@Composable
fun TutupShiftDialog(
    shiftSummary: ShiftLiveSummary,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit,
    isKaryawanMode: Boolean = false,
    useModalAwal: Boolean = true
) {
    var fisikText by remember(shiftSummary.activeShift?.id, isKaryawanMode) {
        mutableStateOf(
            if (isKaryawanMode) "" else shiftSummary.uangDiharapkan.coerceAtLeast(0L).toString()
        )
    }
    var catatanText by remember { mutableStateOf("") }
    val fisikVal = fisikText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val canConfirm = !isKaryawanMode || fisikText.isNotBlank()
    val showFinancialDetails = !isKaryawanMode
    val totalPenjualan = shiftSummary.penjualanTunai + shiftSummary.penjualanQris
    val selisih = fisikVal - shiftSummary.uangDiharapkan
    val active = shiftSummary.activeShift

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = TerracottaRed
                )
                Text("Tutup Shift & Hitung Laci", fontWeight = FontWeight.Bold, color = InkDark)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (active != null) {
                    Text(
                        text = "Kasir: ${active.namaKasir} • Buka ${CurrencyFormatter.formatDateTime(active.waktuBuka)}",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }

                if (isKaryawanMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberWarningContainer,
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Masukkan jumlah uang fisik aktual di laci, lalu tekan tombol Tutup Shift. Rincian penjualan, modal awal, dan selisih kas akan ditampilkan setelah shift ditutup.",
                            fontSize = 12.sp,
                            color = InkDark,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = fisikText,
                    onValueChange = { fisikText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Uang Fisik Aktual di Laci (Rp)") },
                    placeholder = { Text("Masukkan jumlah uang fisik") },
                    prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutup_shift_fisik_input")
                )

                if (showFinancialDetails) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SubtleGrayBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tutup_shift_detail_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (useModalAwal || shiftSummary.modalAwal > 0L) {
                                ShiftKeyValueRow("Modal Awal", CurrencyFormatter.formatRupiah(shiftSummary.modalAwal))
                            }
                            ShiftKeyValueRow("Penjualan Tunai", "+${CurrencyFormatter.formatRupiah(shiftSummary.penjualanTunai)}", EmeraldPrimary)
                            ShiftKeyValueRow("Penjualan QRIS (Non-Tunai)", CurrencyFormatter.formatRupiah(shiftSummary.penjualanQris), InkMuted)
                            ShiftKeyValueRow("Penjualan Total", CurrencyFormatter.formatRupiah(totalPenjualan))
                            ShiftKeyValueRow("Kas Kecil Tunai", "-${CurrencyFormatter.formatRupiah(shiftSummary.kasKecilCash)}", TerracottaRed)
                            HorizontalDivider(color = BorderLight)
                            ShiftKeyValueRow(
                                label = "Uang Tunai Diharapkan",
                                value = CurrencyFormatter.formatRupiah(shiftSummary.uangDiharapkan),
                                valueColor = EmeraldDeep,
                                bold = true
                            )
                        }
                    }

                    SelisihKasLaciCard(selisih = selisih)
                }

                OutlinedTextField(
                    value = catatanText,
                    onValueChange = { catatanText = it },
                    label = { Text("Catatan Tutup Shift (Opsional)") },
                    placeholder = { Text("Misal: Setor ke brankas / selisih kembalian") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutup_shift_catatan_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fisikVal, catatanText) },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_tutup_shift_button")
            ) {
                Text("Tutup Shift", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkMuted)
            }
        }
    )
}

data class TutupShiftReviewSnapshot(
    val shiftId: Long = 0L,
    val namaKasir: String,
    val waktuBuka: Long,
    val waktuTutup: Long = System.currentTimeMillis(),
    val modalAwal: Long,
    val penjualanTunai: Long,
    val penjualanQris: Long,
    val kasKecilCash: Long,
    val uangDiharapkan: Long,
    val uangFisikAktual: Long,
    val jumlahTransaksi: Int = 0,
    val catatanBuka: String = "",
    val catatan: String = "",
    val useModalAwal: Boolean = true
)

fun TutupShiftReviewSnapshot.toZReportData(): ZReportData = ZReportData(
    shiftId = shiftId,
    namaKasir = namaKasir.ifBlank { "Pemilik" },
    waktuBuka = waktuBuka,
    waktuTutup = if (waktuTutup > 0L) waktuTutup else System.currentTimeMillis(),
    modalAwal = modalAwal,
    penjualanTunai = penjualanTunai,
    penjualanQris = penjualanQris,
    kasKecilCash = kasKecilCash,
    uangDiharapkan = uangDiharapkan,
    uangFisikAktual = uangFisikAktual,
    selisih = uangFisikAktual - uangDiharapkan,
    jumlahTransaksi = jumlahTransaksi,
    catatanBuka = catatanBuka.trim(),
    catatanTutup = catatan.trim(),
    useModalAwal = useModalAwal
)

fun ShiftKasir.toTutupShiftReviewSnapshot(useModalAwal: Boolean = true): TutupShiftReviewSnapshot =
    TutupShiftReviewSnapshot(
        shiftId = id,
        namaKasir = namaKasir,
        waktuBuka = waktuBuka,
        waktuTutup = if (waktuTutup > 0L) waktuTutup else System.currentTimeMillis(),
        modalAwal = modalAwal,
        penjualanTunai = totalPenjualanTunai,
        penjualanQris = totalPenjualanQris,
        kasKecilCash = totalKasKecilCash,
        uangDiharapkan = uangDiharapkan,
        uangFisikAktual = uangFisikAkhir,
        jumlahTransaksi = jumlahTransaksi,
        catatanBuka = catatanBuka.trim(),
        catatan = catatanTutup.trim(),
        useModalAwal = useModalAwal
    )

@Composable
fun TutupShiftResultDialog(
    snapshot: TutupShiftReviewSnapshot,
    onDismiss: () -> Unit,
    onPrintThermalClick: ((ZReportData) -> Unit)? = null,
    onExportPdfClick: ((ZReportData) -> Unit)? = null
) {
    val totalPenjualan = snapshot.penjualanTunai + snapshot.penjualanQris
    val selisih = snapshot.uangFisikAktual - snapshot.uangDiharapkan
    val zReportData = remember(snapshot) { snapshot.toZReportData() }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PointOfSale,
                    contentDescription = null,
                    tint = EmeraldPrimary
                )
                Text("Z-Report Tutup Shift", fontWeight = FontWeight.Bold, color = InkDark)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Kasir: ${snapshot.namaKasir} • ${snapshot.jumlahTransaksi} transaksi",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark
                )
                Text(
                    text = "${CurrencyFormatter.formatDateTime(snapshot.waktuBuka)} → ${CurrencyFormatter.formatHourMinute(snapshot.waktuTutup)}",
                    fontSize = 11.5.sp,
                    color = InkMuted
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SubtleGrayBg,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutup_shift_detail_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (snapshot.useModalAwal || snapshot.modalAwal > 0L) {
                            ShiftKeyValueRow("Kas Awal (Modal)", CurrencyFormatter.formatRupiah(snapshot.modalAwal))
                        }
                        ShiftKeyValueRow("Omzet Tunai", "+${CurrencyFormatter.formatRupiah(snapshot.penjualanTunai)}", EmeraldPrimary)
                        ShiftKeyValueRow("Omzet QRIS (Non-Tunai)", CurrencyFormatter.formatRupiah(snapshot.penjualanQris), InkMuted)
                        ShiftKeyValueRow("Total Omzet", CurrencyFormatter.formatRupiah(totalPenjualan), InkDark, bold = true)
                        ShiftKeyValueRow("Pengeluaran Kas Tunai", "-${CurrencyFormatter.formatRupiah(snapshot.kasKecilCash)}", TerracottaRed)
                        HorizontalDivider(color = BorderLight)
                        ShiftKeyValueRow(
                            label = "Kas Tunai Diharapkan",
                            value = CurrencyFormatter.formatRupiah(snapshot.uangDiharapkan),
                            valueColor = EmeraldDeep,
                            bold = true
                        )
                        ShiftKeyValueRow(
                            label = "Uang Fisik Aktual",
                            value = CurrencyFormatter.formatRupiah(snapshot.uangFisikAktual),
                            valueColor = InkDark,
                            bold = true
                        )
                    }
                }

                SelisihKasLaciCard(selisih = selisih)

                if (snapshot.catatanBuka.isNotBlank() || snapshot.catatan.isNotBlank()) {
                    val notes = listOfNotNull(
                        snapshot.catatanBuka.takeIf { it.isNotBlank() }?.let { "Buka: $it" },
                        snapshot.catatan.takeIf { it.isNotBlank() }?.let { "Tutup: $it" }
                    ).joinToString(" • ")
                    Text(
                        text = "Catatan: $notes",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }

                if (onPrintThermalClick != null || onExportPdfClick != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onPrintThermalClick != null) {
                            OutlinedButton(
                                onClick = { onPrintThermalClick(zReportData) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("print_zreport_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Print,
                                    contentDescription = "Cetak Z-Report 58mm",
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Cetak 58mm",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep,
                                    maxLines = 1
                                )
                            }
                        }
                        if (onExportPdfClick != null) {
                            OutlinedButton(
                                onClick = { onExportPdfClick(zReportData) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("export_zreport_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = "Ekspor Z-Report PDF",
                                    tint = InkDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ekspor PDF",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_tutup_shift_result_button")
            ) {
                Text("Selesai", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SelisihKasLaciCard(
    selisih: Long,
    modifier: Modifier = Modifier
) {
    val selisihBg = if (selisih >= 0L) MintContainer else TerracottaContainer
    val selisihColor = if (selisih >= 0L) EmeraldDeep else TerracottaRed
    val selisihStatus = when {
        selisih == 0L -> "Klop"
        selisih > 0L -> "Lebih"
        else -> "Kurang"
    }
    val selisihAmount = when {
        selisih == 0L -> "Rp 0"
        selisih > 0L -> "+${CurrencyFormatter.formatRupiah(selisih)}"
        else -> "-${CurrencyFormatter.formatRupiah(-selisih)}"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = selisihBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tutup_shift_selisih_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Selisih Kas Laci",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkMuted
                )
                Text(
                    text = selisihStatus,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = selisihColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = selisihAmount,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = selisihColor,
                maxLines = 1,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun ShiftKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = InkDark,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = if (bold) 13.sp else 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) InkDark else InkMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = if (bold) 14.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftHistorySheet(
    shifts: List<ShiftKasir>,
    onDismiss: () -> Unit,
    onPrintZReport: ((ZReportData) -> Unit)? = null,
    onExportZReportPdf: ((ZReportData) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = QiloResponsiveTokens.DialogWideMaxWidth,
        containerColor = CanvasWhite,
        modifier = Modifier.testTag("shift_history_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Riwayat Shift Kasir",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Text(
                        text = "${shifts.size} catatan shift tersimpan",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup Riwayat Shift", tint = InkDark)
                }
            }

            HorizontalDivider(color = BorderLight)

            if (shifts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada riwayat shift kasir.",
                        color = InkMuted,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shifts, key = { it.id }) { shift ->
                        val isOpen = shift.status == "BUKA"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SubtleGrayBg,
                            border = BorderStroke(
                                1.dp,
                                if (isOpen) EmeraldPrimary.copy(alpha = 0.45f) else BorderLight
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            tint = if (isOpen) EmeraldPrimary else InkMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = shift.namaKasir,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = InkDark
                                        )
                                    }
                                    Surface(
                                        color = if (isOpen) MintContainer else NeutralChipSurface,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (isOpen) "SEDANG BUKA" else "DITUTUP",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOpen) EmeraldDeep else InkMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (isOpen) {
                                        "Buka: ${CurrencyFormatter.formatDateTime(shift.waktuBuka)}"
                                    } else {
                                        "${CurrencyFormatter.formatDateTime(shift.waktuBuka)} → ${CurrencyFormatter.formatHourMinute(shift.waktuTutup)}"
                                    },
                                    fontSize = 12.sp,
                                    color = InkMuted
                                )

                                ShiftKeyValueRow("Kas Awal", CurrencyFormatter.formatRupiah(shift.modalAwal))
                                if (!isOpen) {
                                    ShiftKeyValueRow(
                                        "Omzet Tunai • QRIS",
                                        "${CurrencyFormatter.formatRupiahCompact(shift.totalPenjualanTunai)} • ${CurrencyFormatter.formatRupiahCompact(shift.totalPenjualanQris)}"
                                    )
                                    ShiftKeyValueRow(
                                        "Total Omzet (${shift.jumlahTransaksi} trx)",
                                        CurrencyFormatter.formatRupiah(shift.totalPenjualanTunai + shift.totalPenjualanQris)
                                    )
                                    ShiftKeyValueRow(
                                        "Pengeluaran Tunai",
                                        "-${CurrencyFormatter.formatRupiah(shift.totalKasKecilCash)}",
                                        TerracottaRed
                                    )
                                    ShiftKeyValueRow("Diharapkan di Laci", CurrencyFormatter.formatRupiah(shift.uangDiharapkan))
                                    ShiftKeyValueRow("Fisik Aktual", CurrencyFormatter.formatRupiah(shift.uangFisikAkhir))
                                    val selisihColor = if (shift.selisih >= 0L) EmeraldDeep else TerracottaRed
                                    val selisihStr = when {
                                        shift.selisih == 0L -> "Klop (Rp 0)"
                                        shift.selisih > 0L -> "+${CurrencyFormatter.formatRupiah(shift.selisih)}"
                                        else -> "-${CurrencyFormatter.formatRupiah(-shift.selisih)}"
                                    }
                                    ShiftKeyValueRow("Selisih", selisihStr, selisihColor, bold = true)
                                }
                                if (shift.catatanBuka.isNotBlank() || shift.catatanTutup.isNotBlank()) {
                                    val note = listOfNotNull(
                                        shift.catatanBuka.takeIf { it.isNotBlank() }?.let { "Buka: $it" },
                                        shift.catatanTutup.takeIf { it.isNotBlank() }?.let { "Tutup: $it" }
                                    ).joinToString(" • ")
                                    Text(
                                        text = note,
                                        fontSize = 11.sp,
                                        color = InkMuted
                                    )
                                }
                                if (!isOpen && (onPrintZReport != null || onExportZReportPdf != null)) {
                                    val zReport = remember(shift) {
                                        BluetoothPrinterHelper.buildZReportData(shift)
                                    }
                                    HorizontalDivider(
                                        color = BorderLight,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (onPrintZReport != null) {
                                            OutlinedButton(
                                                onClick = { onPrintZReport(zReport) },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("print_zreport_history_${shift.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Print,
                                                    contentDescription = "Cetak Z-Report",
                                                    tint = EmeraldDeep,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Cetak Z-Report",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldDeep,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (onExportZReportPdf != null) {
                                            OutlinedButton(
                                                onClick = { onExportZReportPdf(zReport) },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, BorderLight),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("export_zreport_history_${shift.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PictureAsPdf,
                                                    contentDescription = "Ekspor Z-Report PDF",
                                                    tint = InkDark,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Ekspor PDF",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InkDark,
                                                    maxLines = 1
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
        }
    }
}
