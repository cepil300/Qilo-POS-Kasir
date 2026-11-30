package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.theme.WarmCreamBg
import com.example.ui.theme.WarmCreamSurface
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.OrderType
import com.example.ui.viewmodel.PaymentMethod
import com.example.util.CurrencyFormatter
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun PaymentScreen(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    BackHandler {
        viewModel.closePaymentScreen()
    }

    val orderInfoParts = buildList {
        add("${uiState.cartItems.sumOf { it.qty }} item")
        add(
            if (uiState.tipePesanan == OrderType.DINE_IN && uiState.nomorMejaInput.isNotBlank()) {
                "${uiState.tipePesanan.label} (Meja ${uiState.nomorMejaInput})"
            } else {
                uiState.tipePesanan.label
            }
        )
        val kasirLabel = if (uiState.isKaryawanMode) {
            uiState.pengaturanToko.activeKaryawanNama.ifBlank { "Karyawan" }
        } else {
            uiState.pengaturanToko.resolvedNamaPemilik()
        }
        add("Kasir: $kasirLabel")
        if (uiState.namaPelangganAktif.isNotBlank()) add(uiState.namaPelangganAktif)
    }

    val breakdownParts = buildList {
        add("Subtotal ${CurrencyFormatter.formatRupiah(uiState.subtotal)}")
        if (uiState.diskonRupiah > 0L) {
            add("Diskon -${CurrencyFormatter.formatRupiah(uiState.diskonRupiah)}")
        }
        if (uiState.serviceChargeRupiah > 0L) {
            add("Service ${CurrencyFormatter.formatRupiah(uiState.serviceChargeRupiah)}")
        }
        if (uiState.pajakRupiah > 0L) {
            add("Pajak ${CurrencyFormatter.formatRupiah(uiState.pajakRupiah)}")
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(WarmCreamBg)
    ) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp
        val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
        val isImeVisible = imeBottom > 0

        if (isPortrait) {
            // MODE PORTRAIT PAYMENT SCREEN
            val showStickyBottomBar = !isImeVisible || maxHeight >= 650.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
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
                                        text = orderInfoParts.joinToString(" • "),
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
                                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                        Text(
                                            text = "TOTAL TAGIHAN",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldDeep
                                        )
                                        Text(
                                            text = breakdownParts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondaryMocha,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
                            PaymentOrderCustomerSection(uiState = uiState, viewModel = viewModel)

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

                if (showStickyBottomBar) {
                    Surface(
                        color = CardSurfaceLight,
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = OutlineWarm)
                            Box(modifier = Modifier.padding(12.dp)) {
                                ConfirmPaymentButton(uiState = uiState, onClick = viewModel::checkout)
                            }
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
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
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

                                    Column(modifier = Modifier.padding(end = 12.dp)) {
                                        Text(
                                            text = "Pembayaran Pesanan",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = EspressoDark
                                        )
                                        Text(
                                            text = orderInfoParts.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryMocha,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
                                                text = "Diskon: -${CurrencyFormatter.formatRupiah(uiState.diskonRupiah)} • Service: ${CurrencyFormatter.formatRupiah(uiState.serviceChargeRupiah)} • Pajak: ${CurrencyFormatter.formatRupiah(uiState.pajakRupiah)}",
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

                                    item(key = "customer_section") {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HorizontalDivider(
                                                color = OutlineWarm,
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                            PaymentOrderCustomerSection(uiState = uiState, viewModel = viewModel)
                                        }
                                    }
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

                                if (!isImeVisible || this@BoxWithConstraints.maxHeight >= 520.dp) {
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaymentOrderCustomerSection(
    uiState: KasirUiState,
    viewModel: KasirViewModel
) {
    val focusManager = LocalFocusManager.current
    val namaPelangganFocusRequester = remember { FocusRequester() }
    val customerInputsBringIntoView = remember { BringIntoViewRequester() }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    var isMejaFocused by remember { mutableStateOf(false) }
    var isNamaFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isMejaFocused, isNamaFocused, imeBottom) {
        if ((isMejaFocused || isNamaFocused) && imeBottom > 0) {
            customerInputsBringIntoView.bringIntoView()
            delay(60L)
            customerInputsBringIntoView.bringIntoView()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Tipe Pesanan",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = EspressoDark
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OrderType.entries.forEach { orderType ->
                val selected = uiState.tipePesanan == orderType
                Surface(
                    onClick = { viewModel.onTipePesananChange(orderType) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MintContainer else WarmCreamSurface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) EmeraldPrimary else OutlineWarm
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("payment_order_type_${orderType.name}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = orderType.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) EmeraldDeep else EspressoDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (uiState.tipePesanan == OrderType.DINE_IN) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(customerInputsBringIntoView)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.nomorMejaInput,
                    onValueChange = viewModel::onNomorMejaChange,
                    label = { Text("No. Meja (Opsional)") },
                    placeholder = { Text("05") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { namaPelangganFocusRequester.requestFocus() }
                    ),
                    modifier = Modifier
                        .weight(0.38f)
                        .onFocusChanged { isMejaFocused = it.isFocused }
                        .testTag("payment_table_number_input")
                )
                OutlinedTextField(
                    value = uiState.namaPelangganAktif,
                    onValueChange = viewModel::onNamaPelangganChange,
                    label = { Text("Nama Pelanggan") },
                    placeholder = { Text("Andi") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .weight(0.62f)
                        .focusRequester(namaPelangganFocusRequester)
                        .onFocusChanged { isNamaFocused = it.isFocused }
                        .testTag("payment_customer_name_input")
                )
            }
        } else {
            OutlinedTextField(
                value = uiState.namaPelangganAktif,
                onValueChange = viewModel::onNamaPelangganChange,
                label = { Text("Nama Pelanggan / Catatan (Opsional)") },
                placeholder = { Text("Misal: Andi / Ojol") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(customerInputsBringIntoView)
                    .onFocusChanged { isNamaFocused = it.isFocused }
                    .testTag("payment_customer_name_input")
            )
        }
    }
}

@Composable
private fun PaymentOrderSummaryRow(item: CartItem) {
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
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PaymentMethod.entries.forEach { method ->
            val selected = uiState.metodePembayaran == method
            val buttonLabel = when (method) {
                PaymentMethod.TUNAI -> "Tunai"
                PaymentMethod.QRIS -> "QRIS"
                PaymentMethod.SPLIT -> "Campuran"
            }
            val icon = when (method) {
                PaymentMethod.TUNAI -> Icons.Filled.Payment
                PaymentMethod.QRIS -> Icons.Filled.QrCode2
                PaymentMethod.SPLIT -> Icons.Filled.AccountBalanceWallet
            }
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
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("payment_method_${method.name}")
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = method.label,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = buttonLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    when (uiState.metodePembayaran) {
        PaymentMethod.TUNAI -> {
            val focusManager = LocalFocusManager.current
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
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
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
                                    .height(48.dp)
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
        }

        PaymentMethod.QRIS -> {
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

            StoreQrisPreviewCard(
                qrisPath = uiState.pengaturanToko.qrisImagePath,
                amountToShow = uiState.totalBayar
            )
        }

        PaymentMethod.SPLIT -> {
            val focusManager = LocalFocusManager.current
            val isSplitValid = uiState.isPaymentValid
            OutlinedTextField(
                value = uiState.nominalTunaiSplitInput,
                onValueChange = viewModel::onNominalTunaiSplitChange,
                label = { Text("Nominal Dibayar Tunai (Rp)") },
                placeholder = { Text("Masukkan porsi tunai") },
                prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                isError = uiState.nominalTunaiSplitInput.isNotBlank() && !isSplitValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_tunai_input")
            )

            val quickSplits = remember(uiState.totalBayar) {
                val total = uiState.totalBayar
                if (total < 4L) {
                    emptyList()
                } else {
                    buildList {
                        add("50% Tunai" to (total / 2L).coerceIn(1L, total - 1L))
                        if (10_000L < total) add("Rp 10.000" to 10_000L)
                        if (20_000L < total) add("Rp 20.000" to 20_000L)
                        if (50_000L < total) add("Rp 50.000" to 50_000L)
                    }.distinctBy { it.second }.take(4)
                }
            }

            if (quickSplits.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickSplits.forEach { (label, amount) ->
                        Surface(
                            onClick = { viewModel.onNominalTunaiSplitChange(amount.toString()) },
                            shape = RoundedCornerShape(10.dp),
                            color = WarmCreamSurface,
                            border = BorderStroke(1.dp, OutlineWarm),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EspressoDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = if (isSplitValid) SageGreenContainer else TerracottaContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    1.dp,
                    if (isSplitValid) SageGreen.copy(alpha = 0.4f) else TerracottaRed.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bayar Tunai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EspressoDark
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.nominalTunaiSplitParsed),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = EspressoDark
                        )
                    }
                    HorizontalDivider(color = OutlineWarm)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sisa via QRIS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSplitValid) EmeraldDeep else TerracottaRed
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.nominalQrisSplit),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = if (isSplitValid) SageGreen else TerracottaRed
                        )
                    }
                    if (!isSplitValid) {
                        Text(
                            text = if (uiState.totalBayar < 2L) {
                                "Total tagihan terlalu kecil untuk pembayaran campuran."
                            } else {
                                "Nominal tunai harus antara Rp 1 dan kurang dari ${CurrencyFormatter.formatRupiah(uiState.totalBayar)}."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TerracottaRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            StoreQrisPreviewCard(
                qrisPath = uiState.pengaturanToko.qrisImagePath,
                amountToShow = uiState.nominalQrisSplit
            )
        }
    }
}

@Composable
private fun StoreQrisPreviewCard(
    qrisPath: String,
    amountToShow: Long
) {
    val qrisBitmap: ImageBitmap? = remember(qrisPath) {
        if (qrisPath.isBlank()) {
            null
        } else {
            runCatching {
                val file = File(qrisPath)
                if (file.exists() && file.length() > 0L) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        }
    }
    var showZoomDialog by remember { mutableStateOf(false) }

    if (qrisBitmap != null) {
        Surface(
            onClick = { showZoomDialog = true },
            color = Color.White,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, OutlineWarm),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payment_qris_image")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QRIS Toko",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                    Surface(
                        color = MintContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = "Perbesar QRIS",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Perbesar",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                    }
                }

                Image(
                    bitmap = qrisBitmap,
                    contentDescription = "Kode QRIS Toko",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 240.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Text(
                    text = "Scan untuk bayar ${CurrencyFormatter.formatRupiah(amountToShow)} • Ketuk untuk memperbesar",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryMocha,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        Surface(
            color = AmberWarningContainer.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = AmberWarning,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "QRIS toko belum diunggah. Tambahkan gambar QRIS di Pengaturan > Pajak, Service & QRIS agar pelanggan bisa langsung scan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = EspressoDark
                )
            }
        }
    }

    if (showZoomDialog && qrisBitmap != null) {
        Dialog(
            onDismissRequest = { showZoomDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Scan QRIS Pembayaran",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(amountToShow),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = SageGreen
                            )
                        }
                        IconButton(
                            onClick = { showZoomDialog = false },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_qris_zoom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Tutup QRIS",
                                tint = EspressoDark
                            )
                        }
                    }

                    HorizontalDivider(color = OutlineWarm)

                    Image(
                        bitmap = qrisBitmap,
                        contentDescription = "QRIS Toko Diperbesar",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp, max = 420.dp)
                    )

                    Button(
                        onClick = { showZoomDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
                    }
                }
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

