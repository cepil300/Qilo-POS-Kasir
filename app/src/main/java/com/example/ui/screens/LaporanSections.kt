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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.viewmodel.HistoriUiState
import com.example.ui.viewmodel.MenuSalesRankStat
import com.example.ui.viewmodel.PeriodeFilter
import com.example.util.CurrencyFormatter

@Composable
fun LaporanRingkasanContent(
    uiState: HistoriUiState,
    isPortrait: Boolean,
    onOpenRiwayat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = uiState.summary
    var expandArusKas by remember { mutableStateOf(true) }
    var showArusKasInfo by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Card: Laba Bersih (Owner) atau Ringkasan Penjualan (Karyawan)
        item {
            val isProfitPositive = s.keuntunganBersih >= 0L
            val heroTitle = if (uiState.isKaryawanMode) {
                "Penjualan ${uiState.periodDisplayLabel}"
            } else {
                "Laba Bersih ${uiState.periodDisplayLabel}"
            }
            val heroValue = if (uiState.isKaryawanMode) {
                CurrencyFormatter.formatRupiah(s.omzetKotor)
            } else {
                CurrencyFormatter.formatRupiah(s.keuntunganBersih)
            }
            val heroColor = if (uiState.isKaryawanMode || isProfitPositive) EmeraldPrimary else TerracottaRed

            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(MintContainer, CanvasWhite)
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = heroTitle,
                                fontSize = 12.sp,
                                color = InkMuted,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = heroValue,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = heroColor
                            )
                        }
                    }

                    HorizontalDivider(color = BorderLight.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CanvasWhite.copy(alpha = 0.75f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = if (uiState.isKaryawanMode) "Tunai / Laci" else "Omzet",
                                    fontSize = 11.sp,
                                    color = InkMuted
                                )
                                Text(
                                    text = CurrencyFormatter.formatRupiah(
                                        if (uiState.isKaryawanMode) s.estimasiTunaiDiLaci else s.omzetKotor
                                    ),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark
                                )
                            }
                        }

                        VerticalDivider(
                            color = BorderLight,
                            modifier = Modifier.height(28.dp)
                        )

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenRiwayat)
                                .padding(start = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${s.jumlahTransaksi} Transaksi",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark
                            )
                        }
                    }
                }
            }
        }

        // Card: Arus Kas
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CanvasWhite),
                border = BorderStroke(1.dp, BorderLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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
                                    imageVector = Icons.Outlined.SwapVert,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Arus Kas",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                        }
                        IconButton(
                            onClick = { showArusKasInfo = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Info Arus Kas",
                                tint = InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Arus kas bersih", fontSize = 13.sp, color = InkMuted)
                        Text(
                            text = CurrencyFormatter.formatRupiah(s.arusKasBersih),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (s.arusKasBersih >= 0L) EmeraldPrimary else TerracottaRed
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeutralChipSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SouthWest,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Uang masuk", fontSize = 12.sp, color = InkMuted)
                                }
                                Text(
                                    text = CurrencyFormatter.formatRupiah(s.omzetKotor),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeutralChipSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NorthEast,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Uang keluar", fontSize = 12.sp, color = InkMuted)
                                }
                                Text(
                                    text = CurrencyFormatter.formatRupiah(s.totalKasKecil),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark,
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
                            .clickable { expandArusKas = !expandArusKas }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rincian arus kas",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark
                        )
                        Icon(
                            imageVector = if (expandArusKas) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Tampilkan rincian",
                            tint = EmeraldPrimary
                        )
                    }

                    AnimatedVisibility(visible = expandArusKas) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LaporanKeyValueRow("Penjualan tunai", CurrencyFormatter.formatRupiah(s.omzetTunai))
                            LaporanKeyValueRow("Penjualan QRIS", CurrencyFormatter.formatRupiah(s.omzetQris))
                            LaporanKeyValueRow("Kas Kecil (Cash Out)", CurrencyFormatter.formatRupiah(s.totalKasKecilCash))
                            LaporanKeyValueRow("Kas Kecil QRIS (QRIS Out)", CurrencyFormatter.formatRupiah(s.totalKasKecilQris))
                            LaporanKeyValueRow("Estimasi tunai di laci", CurrencyFormatter.formatRupiah(s.estimasiTunaiDiLaci))
                        }
                    }
                }
            }
        }

        // Metric Grid (2 columns in Portrait, 3 columns in Landscape; Karyawan hanya melihat Omzet & Kas Kecil)
        item {
            val metrics = if (uiState.isKaryawanMode) {
                listOf(
                    MiniMetricSpec(
                        title = "Omzet",
                        value = CurrencyFormatter.formatRupiah(s.omzetKotor),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = EmeraldPrimary,
                        iconBg = MintContainer
                    ),
                    MiniMetricSpec(
                        title = "Kas Kecil",
                        value = CurrencyFormatter.formatRupiah(s.totalKasKecil),
                        icon = Icons.Outlined.Payments,
                        accentColor = AmberWarning,
                        iconBg = AmberWarningContainer
                    )
                )
            } else {
                listOf(
                    MiniMetricSpec(
                        title = "Omzet",
                        value = CurrencyFormatter.formatRupiah(s.omzetKotor),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = EmeraldPrimary,
                        iconBg = MintContainer
                    ),
                    MiniMetricSpec(
                        title = "Laba Kotor",
                        value = CurrencyFormatter.formatRupiah(s.labaKotor),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = EmeraldPrimary,
                        iconBg = MintContainer
                    ),
                    MiniMetricSpec(
                        title = "Modal Terjual",
                        value = CurrencyFormatter.formatRupiah(s.hppTerpakai),
                        icon = Icons.Outlined.ShoppingCart,
                        accentColor = Color(0xFF4F46E5),
                        iconBg = Color(0xFFE0E7FF)
                    ),
                    MiniMetricSpec(
                        title = "Kas Kecil",
                        value = CurrencyFormatter.formatRupiah(s.totalKasKecil),
                        icon = Icons.Outlined.Payments,
                        accentColor = AmberWarning,
                        iconBg = AmberWarningContainer
                    ),
                    MiniMetricSpec(
                        title = "Waste Bahan",
                        value = CurrencyFormatter.formatRupiah(s.nilaiWaste),
                        icon = Icons.Outlined.WarningAmber,
                        accentColor = TerracottaRed,
                        iconBg = TerracottaContainer
                    ),
                    MiniMetricSpec(
                        title = "Nilai Stok Saat Ini",
                        value = CurrencyFormatter.formatRupiah(s.totalNilaiStok),
                        icon = Icons.Outlined.Storefront,
                        accentColor = AmberWarning,
                        iconBg = AmberWarningContainer
                    )
                )
            }

            val cols = if (isPortrait) 2 else if (uiState.isKaryawanMode) 2 else 3
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                metrics.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { spec ->
                            MiniMetricTile(
                                spec = spec,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (uiState.transaksiList.isEmpty() && uiState.pengeluaranList.isEmpty() && uiState.wasteList.isEmpty()) {
            item {
                Text(
                    text = "Belum ada transaksi pada periode ini.\nTekan tombol refresh untuk memperbarui.",
                    fontSize = 12.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                )
            }
        }
    }

    if (showArusKasInfo) {
        AlertDialog(
            onDismissRequest = { showArusKasInfo = false },
            title = { Text("Info Arus Kas") },
            text = {
                Text(
                    "Arus kas bersih menghitung selisih Uang Masuk (total penjualan Tunai & QRIS) dikurangi Uang Keluar (catatan pengeluaran Kas Kecil) pada periode terpilih."
                )
            },
            confirmButton = {
                TextButton(onClick = { showArusKasInfo = false }) { Text("Mengerti") }
            }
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
    var showPenjualanMenuSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Stat Grid (Laba Kotor disembunyikan saat Mode Karyawan)
        item {
            val stats = if (uiState.isKaryawanMode) {
                listOf(
                    "Total Transaksi" to "${s.jumlahTransaksi}",
                    "Jenis Menu Terjual" to "${s.jenisMenuTerjual}",
                    "Total Penjualan" to CurrencyFormatter.formatRupiah(s.omzetKotor)
                )
            } else {
                listOf(
                    "Total Transaksi" to "${s.jumlahTransaksi}",
                    "Jenis Menu Terjual" to "${s.jenisMenuTerjual}",
                    "Total Penjualan" to CurrencyFormatter.formatRupiah(s.omzetKotor),
                    "Laba Kotor" to CurrencyFormatter.formatRupiah(s.labaKotor)
                )
            }
            val cols = if (isPortrait) 2 else stats.size
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.chunked(cols).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { (title, valText) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CanvasWhite,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 11.sp,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = valText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(cols - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Grafik Tren Penjualan (Canvas)
        item {
            val isSingleDay = uiState.selectedPeriod == PeriodeFilter.HARI_INI ||
                uiState.selectedPeriod == PeriodeFilter.KEMARIN ||
                (uiState.customEndMillis - uiState.customStartMillis) <= 26L * 60L * 60L * 1000L
            SalesTrendCard(
                points = uiState.salesTrend,
                periodLabel = uiState.periodDisplayLabel,
                isSingleDay = isSingleDay
            )
        }

        // Performa Kasir (Khusus Owner)
        if (!uiState.isKaryawanMode) {
            item {
                PerformaKasirCard(stats = uiState.cashierPerformance)
            }
        }

        // Laba / Penjualan per Produk
        item {
            LaporanSectionCard(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                title = if (uiState.isKaryawanMode) "Penjualan per Produk" else "Laba per Produk",
                countBadge = "${uiState.labaPerProduk.size}"
            ) {
                if (uiState.labaPerProduk.isEmpty()) {
                    Text("Belum ada data.", fontSize = 13.sp, color = InkMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.labaPerProduk.forEachIndexed { idx, prod ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prod.namaMenu,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = InkDark
                                    )
                                    Text(
                                        text = if (uiState.isKaryawanMode) {
                                            "${prod.qtyTerjual} terjual"
                                        } else {
                                            "${prod.qtyTerjual} terjual • Omzet ${CurrencyFormatter.formatRupiah(prod.totalPenjualan)}"
                                        },
                                        fontSize = 12.sp,
                                        color = InkMuted
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatRupiah(
                                        if (uiState.isKaryawanMode) prod.totalPenjualan else prod.laba
                                    ),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (uiState.isKaryawanMode || prod.laba >= 0L) EmeraldPrimary else TerracottaRed
                                )
                            }
                            if (idx < uiState.labaPerProduk.lastIndex) {
                                HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // Penjualan Menu (3 Paling Sering Dipesan & 3 Paling Jarang Dipesan)
        item {
            LaporanSectionCard(
                icon = Icons.Outlined.Inventory2,
                title = "Penjualan Menu",
                subtitle = "Ketuk judul untuk lihat urutan lengkap",
                countBadge = "${uiState.penjualanMenuUrut.size} menu",
                onHeaderClick = if (uiState.penjualanMenuUrut.isNotEmpty()) {
                    { showPenjualanMenuSheet = true }
                } else {
                    null
                },
                headerTestTag = "penjualan_menu_header"
            ) {
                if (uiState.penjualanMenuUrut.isEmpty()) {
                    Text(
                        text = "Belum ada daftar menu yang terdaftar.",
                        fontSize = 13.sp,
                        color = InkMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Bagian Atas: 3 Menu Paling Sering Dipesan
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MintContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "3 Paling Sering Dipesan",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                }
                            }

                            uiState.menuPalingSeringDipesan.forEachIndexed { idx, menu ->
                                MenuRankSummaryRow(
                                    rank = idx + 1,
                                    menu = menu,
                                    badgeBg = MintContainer,
                                    badgeTextColor = EmeraldDeep,
                                    qtyColor = if (menu.qtyTerjual > 0) EmeraldPrimary else InkMuted
                                )
                                if (idx < uiState.menuPalingSeringDipesan.lastIndex) {
                                    HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                                }
                            }
                        }

                        HorizontalDivider(color = BorderLight)

                        // Bagian Bawah: 3 Menu Paling Jarang Dipesan
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AmberWarningContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SouthWest,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "3 Paling Jarang Dipesan",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberWarning
                                    )
                                }
                            }

                            uiState.menuPalingJarangDipesan.forEachIndexed { idx, menu ->
                                val isZero = menu.qtyTerjual == 0
                                MenuRankSummaryRow(
                                    rank = idx + 1,
                                    menu = menu,
                                    badgeBg = if (isZero) TerracottaContainer else AmberWarningContainer,
                                    badgeTextColor = if (isZero) TerracottaRed else AmberWarning,
                                    qtyColor = if (isZero) TerracottaRed else AmberWarning
                                )
                                if (idx < uiState.menuPalingJarangDipesan.lastIndex) {
                                    HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Waktu Paling Ramai
        item {
            LaporanSectionCard(
                icon = Icons.Outlined.Schedule,
                title = "Waktu Paling Ramai",
                countBadge = null
            ) {
                if (uiState.waktuPalingRamai.isEmpty()) {
                    Text(
                        text = "Belum ada transaksi dengan waktu yang diketahui.",
                        fontSize = 13.sp,
                        color = InkMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.waktuPalingRamai.forEachIndexed { idx, slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Pukul ${slot.timeWindow}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = InkDark
                                    )
                                    Text(
                                        text = "${slot.transaksiCount} transaksi",
                                        fontSize = 12.sp,
                                        color = InkMuted
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatRupiah(slot.totalOmzet),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EmeraldPrimary
                                )
                            }
                            if (idx < uiState.waktuPalingRamai.lastIndex) {
                                HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // Rincian Uang Masuk (Tunai & QRIS saja, tanpa Transfer/Piutang yang tidak ada)
        item {
            LaporanSectionCard(
                icon = Icons.Outlined.Payments,
                title = "Rincian Uang Masuk",
                countBadge = null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LaporanKeyValueRow("Tunai", CurrencyFormatter.formatRupiah(s.omzetTunai))
                    LaporanKeyValueRow("QRIS", CurrencyFormatter.formatRupiah(s.omzetQris))
                    HorizontalDivider(color = BorderLight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total uang masuk",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(s.omzetKotor),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                    }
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
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPenjualanMenuSheet = false },
            sheetState = sheetState,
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
                            text = "Paling sering dipesan hingga paling jarang (${uiState.periodDisplayLabel})",
                            fontSize = 12.sp,
                            color = InkMuted
                        )
                    }
                    IconButton(
                        onClick = { showPenjualanMenuSheet = false },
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
                        items = uiState.penjualanMenuUrut,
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
                            if (idx < uiState.penjualanMenuUrut.lastIndex) {
                                HorizontalDivider(color = BorderLight.copy(alpha = 0.6f))
                            }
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
    showOmzetIfSold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#$rank",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = badgeTextColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = menu.namaMenu,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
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
                fontSize = 12.sp,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${menu.qtyTerjual}x dipesan",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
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

private data class MiniMetricSpec(
    val title: String,
    val value: String,
    val icon: ImageVector,
    val accentColor: Color,
    val iconBg: Color
)

@Composable
private fun MiniMetricTile(
    spec: MiniMetricSpec,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CanvasWhite,
        border = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(spec.iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = spec.title,
                    fontSize = 11.sp,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.value,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = spec.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CanvasWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val headerModifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .let { base ->
                    if (onHeaderClick != null) {
                        base
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onHeaderClick)
                            .padding(vertical = 4.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                fontSize = 11.sp,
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
                        Text(
                            text = countBadge,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMuted
                        )
                    }
                    if (onHeaderClick != null) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Lihat urutan lengkap $title",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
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
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = InkMuted)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkDark
        )
    }
}
