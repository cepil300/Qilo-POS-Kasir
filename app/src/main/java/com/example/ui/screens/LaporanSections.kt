package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CenteredMaxWidthContainer
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.HistoriUiState
import com.example.ui.viewmodel.MenuSalesRankStat
import com.example.ui.viewmodel.PeriodeFilter
import com.example.util.CurrencyFormatter
import kotlin.math.roundToInt

@Composable
fun LaporanRingkasanContent(
    uiState: HistoriUiState,
    isPortrait: Boolean,
    onOpenRiwayat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = uiState.summary
    val isCompact = !isPortrait
    var expandArusKas by rememberSaveable { mutableStateOf(true) }
    var showArusKasInfo by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = if (isCompact) 12.dp else 14.dp,
            vertical = if (isCompact) 10.dp else 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
    ) {
        if (isPortrait) {
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    ExecutiveFinancialDigestCard(
                        uiState = uiState,
                        onOpenRiwayat = onOpenRiwayat
                    )
                }
            }
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    CashflowProportionCard(
                        summary = s,
                        isExpanded = expandArusKas,
                        onToggleExpand = { expandArusKas = !expandArusKas },
                        onInfoClick = { showArusKasInfo = true }
                    )
                }
            }
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    LedgerStatementCard(
                        uiState = uiState
                    )
                }
            }
        } else {
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExecutiveFinancialDigestCard(
                                uiState = uiState,
                                onOpenRiwayat = onOpenRiwayat,
                                isCompact = true
                            )
                            CashflowProportionCard(
                                summary = s,
                                isExpanded = expandArusKas,
                                onToggleExpand = { expandArusKas = !expandArusKas },
                                onInfoClick = { showArusKasInfo = true },
                                isCompact = true
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LedgerStatementCard(
                                uiState = uiState,
                                isCompact = true
                            )
                        }
                    }
                }
            }
        }

        if (uiState.transaksiList.isEmpty() && uiState.pengeluaranList.isEmpty() && uiState.wasteList.isEmpty()) {
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CanvasWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada catatan transaksi atau kas pada periode ${uiState.periodDisplayLabel}.",
                            fontSize = 12.sp,
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showArusKasInfo) {
        AlertDialog(
            onDismissRequest = { showArusKasInfo = false },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
            containerColor = CanvasWhite,
            title = { Text("Info Siklus Kas", fontWeight = FontWeight.Bold, color = InkDark) },
            text = {
                Text(
                    "Siklus kas bersih menghitung total uang masuk (penjualan Tunai & QRIS non-void) dikurangi total uang keluar (catatan pengeluaran Kas Kecil) pada periode aktif.",
                    color = InkMuted
                )
            },
            confirmButton = {
                TextButton(onClick = { showArusKasInfo = false }) { Text("Mengerti") }
            }
        )
    }
}

@Composable
private fun ExecutiveFinancialDigestCard(
    uiState: HistoriUiState,
    onOpenRiwayat: () -> Unit,
    isCompact: Boolean = false
) {
    val s = uiState.summary
    val isProfitPositive = s.keuntunganBersih >= 0L
    val accent = AppAccentTheme.fromCode(uiState.pengaturanToko.accentTheme)
    val themeGradient = Brush.linearGradient(
        colors = listOf(
            accent.lightDeep,
            lerp(accent.lightDeep, accent.lightPrimary, 0.72f)
        )
    )
    val marginPercent = if (!uiState.isKaryawanMode && s.omzetKotor > 0L) {
        ((s.keuntunganBersih.toDouble() / s.omzetKotor.toDouble()) * 100.0).roundToInt()
    } else {
        0
    }

    Surface(
        shape = RoundedCornerShape(if (isCompact) 16.dp else 22.dp),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeGradient)
                .padding(if (isCompact) 13.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (uiState.isKaryawanMode) "RINGKASAN PENJUALAN" else "LABA BERSIH USAHA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    onClick = onOpenRiwayat,
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Riwayat",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Buka tab Riwayat",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Periode ${uiState.periodDisplayLabel}",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(
                        if (uiState.isKaryawanMode) s.omzetKotor else s.keuntunganBersih
                    ),
                    fontSize = if (isCompact) 22.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.isKaryawanMode || isProfitPositive) Color.White else Color(0xFFFFE4E6)
                )
            }

            // Visual proportion bar (Owner: Laba vs Beban)
            if (!uiState.isKaryawanMode) {
                val totalBeban = (s.totalHppGabungan + s.totalKasKecil).coerceAtLeast(0L)
                val baseSum = (totalBeban + s.keuntunganBersih.coerceAtLeast(0L)).coerceAtLeast(1L)
                val bebanWeight = (totalBeban.toFloat() / baseSum.toFloat()).coerceIn(0f, 1f)
                val labaWeight = (s.keuntunganBersih.coerceAtLeast(0L).toFloat() / baseSum.toFloat()).coerceIn(0f, 1f)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        if (labaWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(labaWeight.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .background(Color.White)
                            )
                        }
                        if (bebanWeight > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(bebanWeight.coerceAtLeast(0.02f))
                                    .fillMaxHeight()
                                    .background(Color(0xFFFDE68A))
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = "Margin bersih $marginPercent%",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.92f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFDE68A))
                            )
                            Text(
                                text = "Beban ${CurrencyFormatter.formatRupiah(totalBeban)}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DigestSubCounter(
                    label = if (uiState.isKaryawanMode) "Tunai Laci" else "Total Omzet",
                    value = CurrencyFormatter.formatRupiah(
                        if (uiState.isKaryawanMode) s.estimasiTunaiDiLaci else s.omzetKotor
                    ),
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.height(28.dp)
                )
                DigestSubCounter(
                    label = "Transaksi",
                    value = "${s.jumlahTransaksi} struk",
                    modifier = Modifier
                        .weight(0.75f)
                        .padding(start = 12.dp)
                )
                VerticalDivider(
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.height(28.dp)
                )
                DigestSubCounter(
                    label = "Menu Terjual",
                    value = "${s.jenisMenuTerjual} item",
                    modifier = Modifier
                        .weight(0.75f)
                        .padding(start = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun DigestSubCounter(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun CashflowProportionCard(
    summary: FinancialSummary,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onInfoClick: () -> Unit,
    title: String = "Siklus Kas",
    isCompact: Boolean = false
) {
    val maxVolume = maxOf(summary.omzetKotor, summary.totalKasKecil, 1L)
    val masukRatio = (summary.omzetKotor.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
    val keluarRatio = (summary.totalKasKecil.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(if (isCompact) 15.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(if (isCompact) 20.dp else 26.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EmeraldPrimary)
                    )
                    Column {
                        Text(
                            text = title,
                            fontSize = if (isCompact) 13.5.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = "Selisih bersih: ${CurrencyFormatter.formatRupiah(summary.arusKasBersih)}",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.arusKasBersih >= 0L) EmeraldDeep else TerracottaRed
                        )
                    }
                }
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier
                        .then(if (isCompact) Modifier.size(32.dp) else Modifier.minimumInteractiveComponentSize())
                        .testTag("cashflow_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info Siklus Kas",
                        tint = InkMuted,
                        modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
                    )
                }
            }

            // Bar Kas Masuk
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Kas Masuk",
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkMuted
                    )
                    Text(
                        text = CurrencyFormatter.formatRupiah(summary.omzetKotor),
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                }
                LinearProgressIndicator(
                    progress = { masukRatio },
                    color = EmeraldPrimary,
                    trackColor = NeutralChipSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 6.dp else 9.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            // Bar Kas Keluar
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Kas Keluar",
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkMuted
                    )
                    Text(
                        text = CurrencyFormatter.formatRupiah(summary.totalKasKecil),
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberWarning
                    )
                }
                LinearProgressIndicator(
                    progress = { keluarRatio },
                    color = AmberWarning,
                    trackColor = NeutralChipSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 6.dp else 9.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            // Estimasi Laci Kasir Callout
            Surface(
                shape = RoundedCornerShape(if (isCompact) 10.dp else 14.dp),
                color = MintContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompact) 10.dp else 12.dp,
                            vertical = if (isCompact) 7.dp else 10.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                        )
                        Text(
                            text = "Estimasi Tunai di Laci",
                            fontSize = if (isCompact) 11.5.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatRupiah(summary.estimasiTunaiDiLaci),
                        fontSize = if (isCompact) 12.5.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = if (isCompact) 3.dp else 6.dp, horizontal = 2.dp)
                    .testTag("cashflow_details_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isExpanded) "Sembunyikan pos rekening" else "Lihat rincian pos rekening",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldPrimary
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = "Tampilkan rincian pos kas",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                    color = NeutralChipSurface.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(if (isCompact) 9.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
                    ) {
                        LaporanKeyValueRow("Penjualan Tunai", CurrencyFormatter.formatRupiah(summary.omzetTunai), isCompact = isCompact)
                        LaporanKeyValueRow("Penjualan QRIS", CurrencyFormatter.formatRupiah(summary.omzetQris), isCompact = isCompact)
                        HorizontalDivider(color = BorderLight.copy(alpha = 0.7f))
                        LaporanKeyValueRow("Kas Kecil (Cash Out)", CurrencyFormatter.formatRupiah(summary.totalKasKecilCash), isCompact = isCompact)
                        LaporanKeyValueRow("Kas Kecil QRIS (QRIS Out)", CurrencyFormatter.formatRupiah(summary.totalKasKecilQris), isCompact = isCompact)
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerStatementCard(
    uiState: HistoriUiState,
    isCompact: Boolean = false
) {
    val s = uiState.summary

    Card(
        shape = RoundedCornerShape(if (isCompact) 15.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(if (isCompact) 20.dp else 24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(EmeraldPrimary)
                )
                Column {
                    Text(
                        text = if (uiState.isKaryawanMode) "Rekap Operasional Shift" else "Laba Rugi & Stock",
                        fontSize = if (isCompact) 13.5.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Text(
                        text = "Catatan pembukuan periode ${uiState.periodDisplayLabel}",
                        fontSize = if (isCompact) 10.5.sp else 11.sp,
                        color = InkMuted
                    )
                }
            }

            if (uiState.isKaryawanMode) {
                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)) {
                    LedgerLineItem(
                        accentColor = EmeraldPrimary,
                        label = "Total Penjualan Kotor",
                        subLabel = "${s.jumlahTransaksi} transaksi aktif",
                        value = CurrencyFormatter.formatRupiah(s.omzetKotor),
                        isCompact = isCompact
                    )
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                    LedgerLineItem(
                        accentColor = AmberWarning,
                        label = "Total Kas Kecil",
                        subLabel = "Cash Out + QRIS Out",
                        value = CurrencyFormatter.formatRupiah(s.totalKasKecil),
                        isCompact = isCompact
                    )
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                    LedgerLineItem(
                        accentColor = EmeraldDeep,
                        label = "Estimasi Tunai Laci",
                        subLabel = "Penjualan tunai - kas keluar tunai",
                        value = CurrencyFormatter.formatRupiah(s.estimasiTunaiDiLaci),
                        highlight = true,
                        isCompact = isCompact
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)) {
                    LedgerLineItem(
                        accentColor = EmeraldPrimary,
                        label = "Omzet Penjualan",
                        subLabel = "Pendapatan kotor non-void",
                        value = CurrencyFormatter.formatRupiah(s.omzetKotor),
                        isCompact = isCompact
                    )
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                    LedgerLineItem(
                        accentColor = Color(0xFF4F46E5),
                        label = "Modal Bahan Terjual (HPP)",
                        subLabel = "Pemakaian resep & produk jadi",
                        value = "-${CurrencyFormatter.formatRupiah(s.hppTerpakai)}",
                        valueColor = Color(0xFF4F46E5),
                        isCompact = isCompact
                    )
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                    LedgerLineItem(
                        accentColor = EmeraldDeep,
                        label = "Laba Kotor",
                        subLabel = "Omzet dikurangi HPP terjual",
                        value = CurrencyFormatter.formatRupiah(s.labaKotor),
                        valueColor = if (s.labaKotor >= 0L) EmeraldDeep else TerracottaRed,
                        highlight = true,
                        isCompact = isCompact
                    )
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                    LedgerLineItem(
                        accentColor = AmberWarning,
                        label = "Pengeluaran Kas Kecil",
                        subLabel = "Biaya operasional harian",
                        value = "-${CurrencyFormatter.formatRupiah(s.totalKasKecil)}",
                        valueColor = AmberWarning,
                        isCompact = isCompact
                    )
                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                    LedgerLineItem(
                        accentColor = TerracottaRed,
                        label = "Kerugian Waste Bahan",
                        subLabel = "Bahan rusak / kedaluwarsa",
                        value = "-${CurrencyFormatter.formatRupiah(s.nilaiWaste)}",
                        valueColor = TerracottaRed,
                        isCompact = isCompact
                    )
                }

                // Aset Stok Terkini Banner
                Surface(
                    shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                    color = NeutralChipSurface,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isCompact) 10.dp else 12.dp,
                                vertical = if (isCompact) 8.dp else 12.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCompact) 28.dp else 34.dp)
                                    .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                                    .background(AmberWarningContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storefront,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Nilai Aset Stok Saat Ini",
                                    fontSize = if (isCompact) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark
                                )
                                Text(
                                    text = "Total modal bahan baku & produk jadi",
                                    fontSize = if (isCompact) 10.5.sp else 11.sp,
                                    color = InkMuted
                                )
                            }
                        }
                        Text(
                            text = CurrencyFormatter.formatRupiah(s.totalNilaiStok),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 12.5.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerLineItem(
    accentColor: Color,
    label: String,
    subLabel: String,
    value: String,
    valueColor: Color = InkDark,
    highlight: Boolean = false,
    isCompact: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (isCompact) 1.dp else 2.dp),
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
                    .size(if (isCompact) 7.dp else 8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Column {
                Text(
                    text = label,
                    fontSize = if (isCompact) 12.sp else 13.sp,
                    fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                    color = InkDark
                )
                Text(
                    text = subLabel,
                    fontSize = if (isCompact) 10.5.sp else 11.sp,
                    color = InkMuted
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = if (isCompact) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaporanPenjualanContent(
    uiState: HistoriUiState,
    isPortrait: Boolean,
    modifier: Modifier = Modifier
) {
    val s = uiState.summary
    val isCompact = !isPortrait
    var showPenjualanMenuSheet by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = if (isCompact) 12.dp else 14.dp,
            vertical = if (isCompact) 10.dp else 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
    ) {
        // Unified Sales Highlight Ribbon
        item {
            CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                val stats = if (uiState.isKaryawanMode) {
                    listOf(
                        Triple("Transaksi", "${s.jumlahTransaksi}", InkDark),
                        Triple("Jenis Menu", "${s.jenisMenuTerjual}", InkDark),
                        Triple("Total Penjualan", CurrencyFormatter.formatRupiah(s.omzetKotor), EmeraldDeep)
                    )
                } else {
                    listOf(
                        Triple("Transaksi", "${s.jumlahTransaksi}", InkDark),
                        Triple("Jenis Menu", "${s.jenisMenuTerjual}", InkDark),
                        Triple("Total Penjualan", CurrencyFormatter.formatRupiah(s.omzetKotor), EmeraldDeep),
                        Triple("Laba Kotor", CurrencyFormatter.formatRupiah(s.labaKotor), EmeraldPrimary)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(if (isCompact) 15.dp else 20.dp),
                    color = CanvasWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompact) 3.dp else 4.dp)
                            .background(
                                Brush.horizontalGradient(listOf(EmeraldPrimary, EmeraldDeep))
                            )
                    )
                    if (isPortrait) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            stats.chunked(2).forEachIndexed { rowIdx, pair ->
                                if (rowIdx > 0) {
                                    HorizontalDivider(color = BorderLight.copy(alpha = 0.65f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    pair.forEachIndexed { idx, (title, value, color) ->
                                        if (idx > 0) {
                                            VerticalDivider(
                                                color = BorderLight.copy(alpha = 0.7f),
                                                modifier = Modifier.height(34.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = if (idx > 0) 12.dp else 0.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = title,
                                                fontSize = 11.sp,
                                                color = InkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = value,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = color,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            stats.forEachIndexed { idx, (title, value, color) ->
                                if (idx > 0) {
                                    VerticalDivider(
                                        color = BorderLight.copy(alpha = 0.7f),
                                        modifier = Modifier.height(28.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = if (idx > 0) 10.dp else 0.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 10.5.sp,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = value,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Grafik Tren Penjualan (Canvas)
        item {
            CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                val isSingleDay = uiState.selectedPeriod == PeriodeFilter.HARI_INI ||
                    uiState.selectedPeriod == PeriodeFilter.KEMARIN ||
                    (uiState.customEndMillis - uiState.customStartMillis) <= 26L * 60L * 60L * 1000L
                SalesTrendCard(
                    points = uiState.salesTrend,
                    periodLabel = uiState.periodDisplayLabel,
                    isSingleDay = isSingleDay,
                    isCompact = isCompact
                )
            }
        }

        if (!isPortrait) {
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!uiState.isKaryawanMode) {
                                PerformaKasirCard(
                                    stats = uiState.cashierPerformance,
                                    isCompact = true
                                )
                            }
                            ProductProfitBreakdownCard(
                                uiState = uiState,
                                isCompact = true
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PenjualanMenuCard(
                                penjualanMenuUrut = uiState.penjualanMenuUrut,
                                menuPalingSeringDipesan = uiState.menuPalingSeringDipesan,
                                menuPalingJarangDipesan = uiState.menuPalingJarangDipesan,
                                onHeaderClick = if (uiState.penjualanMenuUrut.isNotEmpty()) {
                                    { showPenjualanMenuSheet = true }
                                } else {
                                    null
                                },
                                headerTestTag = "penjualan_menu_header",
                                isCompact = true
                            )
                            PeakHoursCard(uiState = uiState, isCompact = true)
                            PaymentCompositionCard(summary = s, isCompact = true)
                        }
                    }
                }
            }
        } else {
            if (!uiState.isKaryawanMode) {
                item {
                    CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                        PerformaKasirCard(stats = uiState.cashierPerformance)
                    }
                }
            }
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    ProductProfitBreakdownCard(uiState = uiState)
                }
            }
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    PenjualanMenuCard(
                        penjualanMenuUrut = uiState.penjualanMenuUrut,
                        menuPalingSeringDipesan = uiState.menuPalingSeringDipesan,
                        menuPalingJarangDipesan = uiState.menuPalingJarangDipesan,
                        onHeaderClick = if (uiState.penjualanMenuUrut.isNotEmpty()) {
                            { showPenjualanMenuSheet = true }
                        } else {
                            null
                        },
                        headerTestTag = "penjualan_menu_header"
                    )
                }
            }
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    PeakHoursCard(uiState = uiState)
                }
            }
            item {
                CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                    PaymentCompositionCard(summary = s)
                }
            }
        }

        if (uiState.transaksiList.isEmpty()) {
            item {
                Text(
                    text = "Belum ada transaksi pada periode ini.",
                    fontSize = 12.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showPenjualanMenuSheet) {
        PenjualanMenuFullListSheet(
            penjualanMenuUrut = uiState.penjualanMenuUrut,
            periodDisplayLabel = uiState.periodDisplayLabel,
            onDismiss = { showPenjualanMenuSheet = false }
        )
    }
}

@Composable
private fun ProductProfitBreakdownCard(
    uiState: HistoriUiState,
    isCompact: Boolean = false
) {
    val maxMeasure = uiState.labaPerProduk.maxOfOrNull {
        if (uiState.isKaryawanMode) it.totalPenjualan else it.laba.coerceAtLeast(0L)
    }?.coerceAtLeast(1L) ?: 1L

    LaporanSectionCard(
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        title = if (uiState.isKaryawanMode) "Penjualan per Produk" else "Kontribusi Laba Produk",
        countBadge = "${uiState.labaPerProduk.size} menu",
        isCompact = isCompact
    ) {
        if (uiState.labaPerProduk.isEmpty()) {
            Text(
                "Belum ada data penjualan produk.",
                fontSize = if (isCompact) 12.sp else 13.sp,
                color = InkMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)) {
                uiState.labaPerProduk.forEachIndexed { idx, prod ->
                    val metricVal = if (uiState.isKaryawanMode) prod.totalPenjualan else prod.laba
                    val ratio = (metricVal.coerceAtLeast(0L).toFloat() / maxMeasure.toFloat()).coerceIn(0f, 1f)
                    val barColor = if (uiState.isKaryawanMode || prod.laba >= 0L) EmeraldPrimary else TerracottaRed

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = NeutralChipSurface
                                ) {
                                    Text(
                                        text = "${prod.qtyTerjual}x",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = prod.namaMenu,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.formatRupiah(metricVal),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (uiState.isKaryawanMode || prod.laba >= 0L) EmeraldDeep else TerracottaRed
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = barColor,
                            trackColor = NeutralChipSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        if (!uiState.isKaryawanMode) {
                            Text(
                                text = "Omzet ${CurrencyFormatter.formatRupiah(prod.totalPenjualan)} • Modal ${CurrencyFormatter.formatRupiah(prod.totalHpp)}",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                color = InkMuted
                            )
                        }
                    }
                    if (idx < uiState.labaPerProduk.lastIndex) {
                        HorizontalDivider(color = BorderLight.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PeakHoursCard(
    uiState: HistoriUiState,
    isCompact: Boolean = false
) {
    val maxTrx = uiState.waktuPalingRamai.maxOfOrNull { it.transaksiCount }?.coerceAtLeast(1) ?: 1

    LaporanSectionCard(
        icon = Icons.Outlined.Schedule,
        title = "Jam Sibuk Toko",
        countBadge = if (uiState.waktuPalingRamai.isNotEmpty()) "${uiState.waktuPalingRamai.size} slot" else null,
        isCompact = isCompact
    ) {
        if (uiState.waktuPalingRamai.isEmpty()) {
            Text(
                text = "Belum ada transaksi dengan waktu yang diketahui.",
                fontSize = if (isCompact) 12.sp else 13.sp,
                color = InkMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)) {
                uiState.waktuPalingRamai.forEachIndexed { idx, slot ->
                    val ratio = (slot.transaksiCount.toFloat() / maxTrx.toFloat()).coerceIn(0.08f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pukul ${slot.timeWindow}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (isCompact) 12.sp else 13.sp,
                                    color = InkDark
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (idx == 0) MintContainer else NeutralChipSurface
                                ) {
                                    Text(
                                        text = "${slot.transaksiCount} trx",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (idx == 0) EmeraldDeep else InkMuted,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = CurrencyFormatter.formatRupiah(slot.totalOmzet),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompact) 11.5.sp else 12.sp,
                                color = EmeraldDeep
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            color = if (idx == 0) EmeraldPrimary else EmeraldPrimary.copy(alpha = 0.55f),
                            trackColor = NeutralChipSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCompact) 5.dp else 6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentCompositionCard(
    summary: FinancialSummary,
    isCompact: Boolean = false
) {
    val total = summary.omzetKotor.coerceAtLeast(1L)
    val tunaiPct = if (summary.omzetKotor > 0L) ((summary.omzetTunai.toDouble() / total) * 100.0).roundToInt() else 0
    val qrisPct = if (summary.omzetKotor > 0L) (100 - tunaiPct).coerceAtLeast(0) else 0
    val tunaiWeight = if (summary.omzetKotor > 0L) (summary.omzetTunai.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.5f
    val qrisWeight = if (summary.omzetKotor > 0L) (summary.omzetQris.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0.5f

    LaporanSectionCard(
        icon = Icons.Outlined.Payments,
        title = "Komposisi Pembayaran",
        countBadge = null,
        isCompact = isCompact
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)) {
            if (summary.omzetKotor > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 7.dp else 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(NeutralChipSurface)
                ) {
                    if (tunaiWeight > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(tunaiWeight.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(EmeraldPrimary)
                        )
                    }
                    if (qrisWeight > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(qrisWeight.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(Color(0xFF0EA5E9))
                        )
                    }
                }
            }

            LaporanKeyValueRow("Tunai ($tunaiPct%)", CurrencyFormatter.formatRupiah(summary.omzetTunai), isCompact = isCompact)
            LaporanKeyValueRow("QRIS ($qrisPct%)", CurrencyFormatter.formatRupiah(summary.omzetQris), isCompact = isCompact)
            HorizontalDivider(color = BorderLight)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Uang Masuk",
                    fontSize = if (isCompact) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(summary.omzetKotor),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = if (isCompact) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                )
            }
        }
    }
}

@Composable
internal fun PenjualanMenuCard(
    penjualanMenuUrut: List<MenuSalesRankStat>,
    menuPalingSeringDipesan: List<MenuSalesRankStat>,
    menuPalingJarangDipesan: List<MenuSalesRankStat>,
    onHeaderClick: (() -> Unit)?,
    headerTestTag: String = "penjualan_menu_header",
    subtitle: String? = null,
    isCompact: Boolean = false
) {
    LaporanSectionCard(
        icon = Icons.Outlined.Inventory2,
        title = "Penjualan Menu",
        subtitle = subtitle,
        countBadge = "${penjualanMenuUrut.size} menu",
        onHeaderClick = onHeaderClick,
        headerTestTag = headerTestTag,
        isCompact = isCompact
    ) {
        if (penjualanMenuUrut.isEmpty()) {
            Text(
                text = "Belum ada daftar menu yang terdaftar.",
                fontSize = if (isCompact) 12.sp else 13.sp,
                color = InkMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MintContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 8.dp else 10.dp,
                                vertical = if (isCompact) 3.dp else 5.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = EmeraldDeep,
                                modifier = Modifier.size(if (isCompact) 12.dp else 14.dp)
                            )
                            Text(
                                text = "3 Paling Sering Dipesan",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                    }

                    menuPalingSeringDipesan.forEachIndexed { idx, menu ->
                        MenuRankSummaryRow(
                            rank = idx + 1,
                            menu = menu,
                            badgeBg = MintContainer,
                            badgeTextColor = EmeraldDeep,
                            qtyColor = if (menu.qtyTerjual > 0) EmeraldPrimary else InkMuted,
                            isCompact = isCompact
                        )
                        if (idx < menuPalingSeringDipesan.lastIndex) {
                            HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                        }
                    }
                }

                HorizontalDivider(color = BorderLight)

                Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberWarningContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 8.dp else 10.dp,
                                vertical = if (isCompact) 3.dp else 5.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SouthWest,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(if (isCompact) 12.dp else 14.dp)
                            )
                            Text(
                                text = "3 Paling Jarang Dipesan",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                        }
                    }

                    menuPalingJarangDipesan.forEachIndexed { idx, menu ->
                        val isZero = menu.qtyTerjual == 0
                        MenuRankSummaryRow(
                            rank = idx + 1,
                            menu = menu,
                            badgeBg = if (isZero) TerracottaContainer else AmberWarningContainer,
                            badgeTextColor = if (isZero) TerracottaRed else AmberWarning,
                            qtyColor = if (isZero) TerracottaRed else AmberWarning,
                            isCompact = isCompact
                        )
                        if (idx < menuPalingJarangDipesan.lastIndex) {
                            HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PenjualanMenuFullListSheet(
    penjualanMenuUrut: List<MenuSalesRankStat>,
    periodDisplayLabel: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = QiloResponsiveTokens.DialogWideMaxWidth,
        containerColor = CanvasWhite,
        modifier = Modifier.testTag("penjualan_menu_full_list_sheet")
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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Urutan Penjualan Menu",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Text(
                        text = "Paling sering dipesan hingga paling jarang ($periodDisplayLabel)",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_penjualan_menu_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Tutup Urutan Penjualan Menu",
                        tint = InkDark
                    )
                }
            }

            HorizontalDivider(color = BorderLight)

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    items = penjualanMenuUrut,
                    key = { _, item -> item.menuId }
                ) { idx, menu ->
                    val isTopThree = idx < 3 && menu.qtyTerjual > 0
                    val isZero = menu.qtyTerjual == 0
                    val badgeBg = when {
                        isTopThree -> MintContainer
                        isZero -> TerracottaContainer
                        else -> NeutralChipSurface
                    }
                    val badgeTextColor = when {
                        isTopThree -> EmeraldDeep
                        isZero -> TerracottaRed
                        else -> InkMuted
                    }
                    val qtyColor = when {
                        menu.qtyTerjual > 0 -> EmeraldPrimary
                        else -> TerracottaRed
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MenuRankSummaryRow(
                            rank = idx + 1,
                            menu = menu,
                            badgeBg = badgeBg,
                            badgeTextColor = badgeTextColor,
                            qtyColor = qtyColor,
                            showOmzetIfSold = true
                        )
                        if (idx < penjualanMenuUrut.lastIndex) {
                            HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRankSummaryRow(
    rank: Int,
    menu: MenuSalesRankStat,
    badgeBg: Color,
    badgeTextColor: Color,
    qtyColor: Color,
    showOmzetIfSold: Boolean = false,
    isCompact: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (isCompact) 24.dp else 28.dp)
                .clip(RoundedCornerShape(if (isCompact) 7.dp else 8.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#$rank",
                fontSize = if (isCompact) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = badgeTextColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = menu.namaMenu,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isCompact) 12.5.sp else 14.sp,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                append(menu.kategori)
                append(" • ")
                append(CurrencyFormatter.formatRupiah(menu.hargaJual))
                if (showOmzetIfSold && menu.qtyTerjual > 0) {
                    append(" • Omzet ")
                    append(CurrencyFormatter.formatRupiah(menu.totalPenjualan))
                }
            }
            Text(
                text = subtitle,
                fontSize = if (isCompact) 11.sp else 12.sp,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${menu.qtyTerjual}x dipesan",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 11.sp else 12.sp,
            color = qtyColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaporanDateRangeDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartMillis,
        initialSelectedEndDateMillis = initialEndMillis
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogWideMaxWidth),
        confirmButton = {
            TextButton(
                onClick = {
                    val start = pickerState.selectedStartDateMillis
                    val end = pickerState.selectedEndDateMillis ?: start
                    if (start != null && end != null) {
                        onConfirm(start, end)
                    }
                },
                enabled = pickerState.selectedStartDateMillis != null
            ) {
                Text("Terapkan", fontWeight = FontWeight.Bold, color = EmeraldPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            title = {
                Text(
                    text = "Pilih Rentang Tanggal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp)
                )
            },
            modifier = Modifier.height(480.dp)
        )
    }
}

@Composable
private fun LaporanSectionCard(
    icon: ImageVector,
    title: String,
    countBadge: String?,
    subtitle: String? = null,
    onHeaderClick: (() -> Unit)? = null,
    headerTestTag: String? = null,
    isCompact: Boolean = false,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(if (isCompact) 15.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (isCompact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
        ) {
            val headerModifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .let { base ->
                    if (onHeaderClick != null) {
                        base
                            .let { m -> if (isCompact) m else m.minimumInteractiveComponentSize() }
                            .clickable(onClick = onHeaderClick)
                            .padding(vertical = if (isCompact) 2.dp else 4.dp)
                    } else {
                        base
                    }
                }
                .let { base ->
                    if (headerTestTag != null) base.testTag(headerTestTag) else base
                }

            Row(
                modifier = headerModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(if (isCompact) 20.dp else 24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EmeraldPrimary)
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = title,
                            fontSize = if (isCompact) 13.5.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (countBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NeutralChipSurface
                        ) {
                            Text(
                                text = countBadge,
                                fontSize = if (isCompact) 10.sp else 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkMuted,
                                modifier = Modifier.padding(
                                    horizontal = if (isCompact) 7.dp else 8.dp,
                                    vertical = if (isCompact) 2.dp else 3.dp
                                )
                            )
                        }
                    }
                    if (onHeaderClick != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Lihat urutan lengkap $title",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun LaporanKeyValueRow(
    label: String,
    value: String,
    isCompact: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = if (isCompact) 11.5.sp else 13.sp, color = InkMuted)
        Text(
            text = value,
            fontSize = if (isCompact) 11.5.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkDark
        )
    }
}
