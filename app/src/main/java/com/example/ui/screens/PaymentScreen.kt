package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.theme.WarmCreamBg
import com.example.ui.theme.WarmCreamSurface
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.PaymentMethod
import com.example.util.CurrencyFormatter

@Composable
fun PaymentScreen(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.closePaymentScreen()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(WarmCreamBg)
    ) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

        if (isPortrait) {
            // MODE PORTRAIT PAYMENT SCREEN
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            ) {
                Surface(
                    color = CardSurfaceLight,
                    contentColor = EspressoDark,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::closePaymentScreen,
                                    border = BorderStroke(1.dp, OutlineWarm),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = WarmCreamSurface,
                                        contentColor = EspressoDark
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(42.dp)
                                        .testTag("back_to_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Kembali ke Pesanan",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ubah", style = MaterialTheme.typography.labelLarge)
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pembayaran Pesanan",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EspressoDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${uiState.cartItems.sumOf { it.qty }} item pesanan" +
                                            " • Kasir: ${uiState.pengaturanToko.activeKaryawanNama.ifBlank { "Owner" }}" +
                                            if (uiState.namaPelangganAktif.isNotBlank()) " • ${uiState.namaPelangganAktif}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryMocha,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                color = SageGreenContainer,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "TOTAL TAGIHAN",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldDeep
                                        )
                                        Text(
                                            text = "Subtotal ${CurrencyFormatter.formatRupiah(uiState.subtotal)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryMocha
                                        )
                                    }
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = SageGreen
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = OutlineWarm)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = CardSurfaceLight,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PaymentMethodAndCashControls(uiState = uiState, viewModel = viewModel)
                        }
                    }

                    Surface(
                        color = CardSurfaceLight,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.namaPelangganAktif,
                                onValueChange = viewModel::onNamaPelangganChange,
                                label = { Text("Nama Pelanggan / No. Meja (Opsional)") },
                                placeholder = { Text("Misal: Meja 05 / Andi") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(color = OutlineWarm, modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "Rincian Pesanan (${uiState.cartItems.sumOf { it.qty }} item)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )

                            uiState.cartItems.forEach { item ->
                                PaymentOrderSummaryRow(item = item)
                            }
                        }
                    }
                }

                Surface(
                    color = CardSurfaceLight,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(color = OutlineWarm)
                        Box(modifier = Modifier.padding(12.dp)) {
                            ConfirmPaymentButton(uiState = uiState, onClick = viewModel::checkout)
                        }
                    }
                }
            }
        } else {
            // MODE LANDSCAPE PAYMENT SCREEN
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                color = WarmCreamBg
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Bar + Ringkasan Total Tagihan di Bagian Atas
                    Surface(
                        color = Color.White,
                        contentColor = EspressoDark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = viewModel::closePaymentScreen,
                                        border = BorderStroke(1.dp, OutlineWarm),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = WarmCreamSurface,
                                            contentColor = EspressoDark
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(46.dp)
                                            .testTag("back_to_order_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Kembali ke Pesanan",
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ubah Pesanan", fontWeight = FontWeight.SemiBold)
                                    }

                                    Column {
                                        Text(
                                            text = "Pembayaran Pesanan",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = EspressoDark
                                        )
                                        Text(
                                            text = "${uiState.cartItems.sumOf { it.qty }} item pesanan" +
                                                " • Kasir: ${uiState.pengaturanToko.activeKaryawanNama.ifBlank { "Owner" }}" +
                                                if (uiState.namaPelangganAktif.isNotBlank()) " • ${uiState.namaPelangganAktif}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryMocha
                                        )
                                    }
                                }

                                // Ringkasan Total Tagihan di Bagian Atas
                                Surface(
                                    color = SageGreenContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Subtotal: ${CurrencyFormatter.formatRupiah(uiState.subtotal)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EspressoDark
                                            )
                                            Text(
                                                text = "Potongan: -${CurrencyFormatter.formatRupiah(uiState.diskonRupiah)} | Pajak: ${CurrencyFormatter.formatRupiah(uiState.pajakRupiah)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (uiState.diskonRupiah > 0L) TerracottaRed else TextSecondaryMocha
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "TOTAL TAGIHAN",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldDeep
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 24.sp,
                                                color = SageGreen
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = OutlineWarm)
                        }
                    }

                    // Area Utama Full-Screen 2 Kolom
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Kolom Kiri (42%): Ringkasan Daftar Item & Info Pelanggan
                        Surface(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight(),
                            color = CardSurfaceLight,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SubtleGrayBg)
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Rincian Pesanan",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EspressoDark
                                    )
                                }

                                HorizontalDivider(color = OutlineWarm)

                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(uiState.cartItems, key = { it.lineId }) { item ->
                                        PaymentOrderSummaryRow(item = item)
                                    }
                                }

                                HorizontalDivider(color = OutlineWarm)

                                Column(modifier = Modifier.padding(12.dp)) {
                                    OutlinedTextField(
                                        value = uiState.namaPelangganAktif,
                                        onValueChange = viewModel::onNamaPelangganChange,
                                        label = { Text("Nama Pelanggan / No. Meja (Opsional)") },
                                        placeholder = { Text("Misal: Meja 05 / Andi") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Kolom Kanan (58%): Metode Pembayaran, Uang Diterima, Kembalian, & Konfirmasi Bayar
                        Surface(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight(),
                            color = CardSurfaceLight,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    PaymentMethodAndCashControls(uiState = uiState, viewModel = viewModel)
                                }

                                HorizontalDivider(color = OutlineWarm)

                                Box(modifier = Modifier.padding(16.dp)) {
                                    ConfirmPaymentButton(uiState = uiState, onClick = viewModel::checkout)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentOrderSummaryRow(item: com.example.ui.viewmodel.CartItem) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = SubtleGrayBg,
        border = BorderStroke(1.dp, OutlineWarm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.qty}x ${item.menuWithResep.menu.nama}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
                if (item.addOnsSummary.isNotBlank()) {
                    Text(
                        text = "+ ${item.addOnsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SageGreen
                    )
                }
                if (item.catatan.isNotBlank()) {
                    Text(
                        text = "Catatan: ${item.catatan}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMocha
                    )
                }
                Text(
                    text = "@ ${CurrencyFormatter.formatRupiah(item.unitPrice)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = TextSecondaryMocha
                )
            }
            Text(
                text = CurrencyFormatter.formatRupiah(item.subtotal),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = EspressoDark
            )
        }
    }
}

@Composable
private fun PaymentMethodAndCashControls(
    uiState: KasirUiState,
    viewModel: KasirViewModel
) {
    Text(
        text = "Pilih Metode Pembayaran",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = EspressoDark
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PaymentMethod.entries.forEach { method ->
            val selected = uiState.metodePembayaran == method
            OutlinedButton(
                onClick = { viewModel.onMetodePembayaranChange(method) },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (selected) SageGreenContainer else CardSurfaceLight,
                    contentColor = if (selected) EmeraldDeep else EspressoDark
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) SageGreen else OutlineWarm
                ),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("payment_method_${method.name}")
            ) {
                Icon(
                    imageVector = if (method == PaymentMethod.TUNAI) Icons.Filled.Payment else Icons.Filled.QrCode2,
                    contentDescription = method.label,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = method.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (uiState.metodePembayaran == PaymentMethod.TUNAI) {
        OutlinedTextField(
            value = uiState.uangDiterimaInput,
            onValueChange = viewModel::onUangDiterimaChange,
            label = { Text("Uang Tunai Diterima (Rp)") },
            placeholder = { Text("Masukkan nominal uang diterima") },
            prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cash_received_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Pilihan Nominal Cepat",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondaryMocha
            )
            val row1 = listOf(
                "Uang Pas" to uiState.totalBayar,
                "Rp 20.000" to 20000L,
                "Rp 50.000" to 50000L
            )
            val row2 = listOf(
                "Rp 100.000" to 100000L,
                "Rp 150.000" to 150000L,
                "Rp 200.000" to 200000L
            )
            listOf(row1, row2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (label, amount) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clickable { viewModel.setQuickCash(amount) },
                            shape = RoundedCornerShape(12.dp),
                            color = WarmCreamSurface,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EspressoDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        val kurang = (uiState.totalBayar - uiState.uangDiterimaParsed).coerceAtLeast(0L)
        Surface(
            color = if (kurang > 0L) TerracottaContainer else SageGreenContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(
                1.dp,
                if (kurang > 0L) TerracottaRed.copy(alpha = 0.4f) else SageGreen.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (kurang > 0L) "Uang Masih Kurang" else "Kembalian",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (kurang > 0L) TerracottaRed else SageGreen
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(if (kurang > 0L) kurang else uiState.kembalian),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = if (kurang > 0L) TerracottaRed else SageGreen
                )
            }
        }
    } else {
        Surface(
            color = SageGreenContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Pembayaran Non-Tunai (QRIS / Transfer)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SageGreen
                )
                Text(
                    text = "Nominal terisi otomatis sesuai total tagihan. Pastikan pembayaran pelanggan telah berhasil masuk sebelum menekan tombol konfirmasi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EspressoDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = SageGreen
                )
            }
        }
    }
}

@Composable
private fun ConfirmPaymentButton(
    uiState: KasirUiState,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = uiState.canCheckout,
        colors = ButtonDefaults.buttonColors(
            containerColor = SageGreen,
            disabledContainerColor = WarmCreamSurface,
            disabledContentColor = TextSecondaryMocha
        ),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("confirm_payment_button")
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (uiState.isProcessingCheckout) {
                "Memproses Transaksi..."
            } else {
                "BAYAR SEKARANG • ${CurrencyFormatter.formatRupiah(uiState.totalBayar)}"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
