package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.OrderType
import com.example.ui.viewmodel.PaymentMethod
import com.example.util.CurrencyFormatter
import com.example.util.QrisDynamicGenerator
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun PaymentScreen(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    var showQrisEntryConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isPaymentScreenOpen, uiState.metodePembayaran) {
        if (!uiState.isPaymentScreenOpen ||
            (uiState.metodePembayaran != PaymentMethod.QRIS && uiState.metodePembayaran != PaymentMethod.SPLIT)
        ) {
            showQrisEntryConfirmDialog = false
        }
    }

    val onPrimaryPayClick: () -> Unit = {
        if (uiState.metodePembayaran == PaymentMethod.QRIS || uiState.metodePembayaran == PaymentMethod.SPLIT) {
            showQrisEntryConfirmDialog = true
        } else {
            viewModel.checkout()
        }
    }

    BackHandler {
        if (showQrisEntryConfirmDialog) {
            showQrisEntryConfirmDialog = false
        } else {
            viewModel.closePaymentScreen()
        }
    }

    val totalQty = uiState.cartItems.sumOf { it.qty }
    val orderInfoParts = buildList {
        add("$totalQty item")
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
            .background(SubtleGrayBg)
    ) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp
        val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
        val isImeVisible = imeBottom > 0

        if (isPortrait) {
            val showStickyBottomBar = !isImeVisible || maxHeight >= 650.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Surface(
                    color = CanvasWhite,
                    contentColor = InkDark,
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
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = SubtleGrayBg,
                                        contentColor = InkDark
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("back_to_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Kembali ke Pesanan",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Ubah",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pembayaran Pesanan",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = orderInfoParts.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            TotalTagihanHeroCard(
                                totalBayar = uiState.totalBayar,
                                breakdownText = breakdownParts.joinToString(" • "),
                                isCompact = true
                            )
                        }
                        HorizontalDivider(color = BorderLight)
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
                        color = CanvasWhite,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        color = CanvasWhite,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PaymentOrderCustomerSection(uiState = uiState, viewModel = viewModel)

                            HorizontalDivider(color = BorderLight, modifier = Modifier.padding(vertical = 2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rincian Pesanan",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark
                                )
                                Surface(
                                    color = MintContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$totalQty item",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            uiState.cartItems.forEach { item ->
                                PaymentOrderSummaryRow(item = item)
                            }
                        }
                    }
                }

                if (showStickyBottomBar) {
                    Surface(
                        color = CanvasWhite,
                        tonalElevation = 2.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = BorderLight)
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                ConfirmPaymentButton(uiState = uiState, onClick = onPrimaryPayClick)
                            }
                        }
                    }
                }
            }
        } else {
            // MODE LANDSCAPE: Split-Pane Pembayaran Qilo POS
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .background(SubtleGrayBg)
            ) {
                Surface(
                    color = CanvasWhite,
                    contentColor = InkDark,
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
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = SubtleGrayBg,
                                        contentColor = InkDark
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(46.dp)
                                        .testTag("back_to_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Kembali ke Pesanan",
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ubah Pesanan", fontWeight = FontWeight.SemiBold)
                                }

                                Column(modifier = Modifier.padding(end = 12.dp)) {
                                    Text(
                                        text = "Pembayaran Pesanan",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                    Text(
                                        text = orderInfoParts.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            TotalTagihanHeroCard(
                                totalBayar = uiState.totalBayar,
                                breakdownText = breakdownParts.joinToString(" • "),
                                isCompact = false
                            )
                        }
                        HorizontalDivider(color = BorderLight)
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Kolom Kiri (42%): Rincian Pesanan & Info Pelanggan
                    Surface(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        color = CanvasWhite,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(MintContainer.copy(alpha = 0.65f), CanvasWhite)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EmeraldPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ReceiptLong,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "Rincian Pesanan",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InkDark
                                        )
                                    }
                                    Surface(
                                        color = MintContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "$totalQty item",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldDeep,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = BorderLight)

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(SubtleGrayBg.copy(alpha = 0.55f)),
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
                                            color = BorderLight,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                        Surface(
                                            color = CanvasWhite,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Box(modifier = Modifier.padding(12.dp)) {
                                                PaymentOrderCustomerSection(uiState = uiState, viewModel = viewModel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Kolom Kanan (58%): Metode Pembayaran & Konfirmasi
                    Surface(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        color = CanvasWhite,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp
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
                                HorizontalDivider(color = BorderLight)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SubtleGrayBg)
                                        .padding(14.dp)
                                ) {
                                    ConfirmPaymentButton(uiState = uiState, onClick = onPrimaryPayClick)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrisEntryConfirmDialog) {
        val isSplit = uiState.metodePembayaran == PaymentMethod.SPLIT
        val qrisAmount = if (isSplit) uiState.nominalQrisSplit else uiState.totalBayar
        AlertDialog(
            onDismissRequest = { showQrisEntryConfirmDialog = false },
            containerColor = CanvasWhite,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AmberWarningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Apakah Pembayaran QRIS Sudah Masuk?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isSplit) {
                            "Pastikan pembayaran Campuran berikut sudah diterima lengkap sebelum transaksi diselesaikan:"
                        } else {
                            "Pastikan pembayaran QRIS pelanggan sudah masuk ke rekening / aplikasi merchant Anda sebelum menyelesaikan transaksi:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkDark
                    )
                    Surface(
                        color = MintContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSplit) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Tunai", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(uiState.nominalTunaiSplitParsed),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkDark
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isSplit) "QRIS Masuk" else "Nominal QRIS",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(
                                    text = CurrencyFormatter.formatRupiah(qrisAmount),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                    Text(
                        text = "Silakan cek notifikasi atau mutasi pembayaran masuk di aplikasi merchant.",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showQrisEntryConfirmDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qris_entry_confirm_cancel_button")
                ) {
                    Text("Belum, Cek Lagi", fontWeight = FontWeight.SemiBold, color = InkDark)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showQrisEntryConfirmDialog = false
                        viewModel.checkout()
                    },
                    enabled = uiState.canCheckout,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qris_entry_confirm_proceed_button")
                ) {
                    Text("Ya, Sudah Masuk", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun TotalTagihanHeroCard(
    totalBayar: Long,
    breakdownText: String,
    isCompact: Boolean
) {
    Surface(
        color = MintContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.45f)),
        modifier = if (isCompact) Modifier.fillMaxWidth() else Modifier
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MintContainer.copy(alpha = 0.9f),
                            CanvasWhite.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(horizontal = if (isCompact) 14.dp else 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = if (isCompact) Modifier.weight(1f) else Modifier,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "TOTAL TAGIHAN",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = breakdownText,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = CurrencyFormatter.formatRupiah(totalBayar),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 22.sp else 24.sp,
                color = EmeraldPrimary
            )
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
    val customerInputsBringIntoView = remember { BringIntoViewRequester() }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    var isNamaFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isNamaFocused, imeBottom) {
        if (isNamaFocused && imeBottom > 0) {
            customerInputsBringIntoView.bringIntoView()
            delay(60L)
            customerInputsBringIntoView.bringIntoView()
        }
    }

    OutlinedTextField(
        value = uiState.namaPelangganAktif,
        onValueChange = viewModel::onNamaPelangganChange,
        label = { Text("Nama Pelanggan / Catatan (Opsional)") },
        placeholder = { Text("Misal: Andi / Ojol") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = EmeraldDeep,
                modifier = Modifier.size(18.dp)
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SubtleGrayBg,
            unfocusedContainerColor = SubtleGrayBg,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = EmeraldPrimary
        ),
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

@Composable
private fun PaymentOrderSummaryRow(item: CartItem) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CanvasWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = MintContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${item.qty}x",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.menuWithResep.menu.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                if (item.addOnsSummary.isNotBlank()) {
                    Text(
                        text = "+ ${item.addOnsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (item.catatan.isNotBlank()) {
                    Text(
                        text = "Catatan: ${item.catatan}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Text(
                    text = "@ ${CurrencyFormatter.formatRupiah(item.unitPrice)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = InkMuted
                )
            }
            Text(
                text = CurrencyFormatter.formatRupiah(item.subtotal),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = EmeraldPrimary
            )
        }
    }
}

@Composable
private fun PaymentMethodAndCashControls(
    uiState: KasirUiState,
    viewModel: KasirViewModel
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
                imageVector = Icons.Filled.Payment,
                contentDescription = null,
                tint = EmeraldDeep,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = "Pilih Metode Pembayaran",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = InkDark
        )
    }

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
            val bgColor by animateColorAsState(
                targetValue = if (selected) MintContainer else SubtleGrayBg,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pm_bg"
            )
            Surface(
                onClick = { viewModel.onMetodePembayaranChange(method) },
                color = bgColor,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("payment_method_${method.name}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = method.label,
                        tint = if (selected) EmeraldDeep else InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = buttonLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) EmeraldDeep else InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                prefix = {
                    Text(
                        text = "Rp ",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = InkDark
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SubtleGrayBg,
                    unfocusedContainerColor = SubtleGrayBg,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = EmeraldPrimary
                ),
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
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted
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
                            val isExactCash = label == "Uang Pas"
                            val isSelected = uiState.uangDiterimaParsed == amount && amount > 0L
                            Surface(
                                onClick = { viewModel.setQuickCash(amount) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isSelected -> MintContainer
                                    isExactCash -> MintContainer.copy(alpha = 0.55f)
                                    else -> NeutralChipSurface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> EmeraldPrimary
                                        isExactCash -> EmeraldPrimary.copy(alpha = 0.4f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected || isExactCash) EmeraldDeep else InkDark,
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
                color = if (kurang > 0L) TerracottaContainer else MintContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (kurang > 0L) TerracottaRed.copy(alpha = 0.4f) else EmeraldPrimary.copy(alpha = 0.45f)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (kurang > 0L) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (kurang > 0L) TerracottaRed else EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (kurang > 0L) "Uang Masih Kurang" else "Kembalian",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (kurang > 0L) TerracottaRed else EmeraldDeep
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatRupiah(if (kurang > 0L) kurang else uiState.kembalian),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = if (kurang > 0L) TerracottaRed else EmeraldPrimary
                    )
                }
            }
        }

        PaymentMethod.QRIS -> {
            StoreQrisPreviewCard(
                qrisStaticPayload = uiState.pengaturanToko.qrisStaticPayload,
                qrisPath = uiState.pengaturanToko.qrisImagePath,
                amountToShow = uiState.totalBayar
            )

            Surface(
                color = MintContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Pembayaran Non-Tunai (QRIS / Transfer)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                    }
                    Text(
                        text = "Nominal terisi otomatis sesuai total tagihan. Pastikan pembayaran pelanggan telah berhasil masuk sebelum menekan tombol konfirmasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkDark
                    )
                }
            }
        }

        PaymentMethod.SPLIT -> {
            val focusManager = LocalFocusManager.current
            val isSplitValid = uiState.isPaymentValid
            OutlinedTextField(
                value = uiState.nominalTunaiSplitInput,
                onValueChange = viewModel::onNominalTunaiSplitChange,
                label = { Text("Nominal Dibayar Tunai (Rp)") },
                placeholder = { Text("Masukkan porsi tunai") },
                prefix = {
                    Text(
                        text = "Rp ",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = InkDark
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SubtleGrayBg,
                    unfocusedContainerColor = SubtleGrayBg,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = EmeraldPrimary
                ),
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
                        val isSelected = uiState.nominalTunaiSplitParsed == amount
                        Surface(
                            onClick = { viewModel.onNominalTunaiSplitChange(amount.toString()) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MintContainer else NeutralChipSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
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
                                    color = if (isSelected) EmeraldDeep else InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = if (isSplitValid) MintContainer else TerracottaContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isSplitValid) EmeraldPrimary.copy(alpha = 0.45f) else TerracottaRed.copy(alpha = 0.4f)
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
                            color = if (isSplitValid) EmeraldPrimary else TerracottaRed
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
                qrisStaticPayload = uiState.pengaturanToko.qrisStaticPayload,
                qrisPath = uiState.pengaturanToko.qrisImagePath,
                amountToShow = uiState.nominalQrisSplit
            )
        }
    }
}

private data class ResolvedPaymentQrisState(
    val bitmap: ImageBitmap? = null,
    val isDynamic: Boolean = false,
    val merchantName: String? = null,
    val fallbackWarning: String? = null
)

@Composable
private fun StoreQrisPreviewCard(
    qrisStaticPayload: String,
    qrisPath: String,
    amountToShow: Long
) {
    val staticFileBitmap: ImageBitmap? = remember(qrisPath) {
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

    val qrisState = remember(qrisStaticPayload, amountToShow, staticFileBitmap) {
        val cleanPayload = QrisDynamicGenerator.normalizeRawPayload(qrisStaticPayload)
        if (cleanPayload.isNotBlank() && amountToShow > 0L) {
            val validation = QrisDynamicGenerator.validatePayload(cleanPayload)
            val dynamicResult = QrisDynamicGenerator.toDynamicQris(cleanPayload, amountToShow)
            val dynamicBitmap = dynamicResult.getOrNull()?.let { dynamicString ->
                QrisDynamicGenerator.generateQrBitmap(dynamicString, 720)?.asImageBitmap()
            }
            if (dynamicBitmap != null) {
                ResolvedPaymentQrisState(
                    bitmap = dynamicBitmap,
                    isDynamic = true,
                    merchantName = validation.merchantName
                )
            } else {
                ResolvedPaymentQrisState(
                    bitmap = staticFileBitmap,
                    isDynamic = false,
                    merchantName = validation.merchantName,
                    fallbackWarning = dynamicResult.exceptionOrNull()?.message
                        ?: "Gagal membuat QRIS dinamis. Menampilkan gambar QRIS statis."
                )
            }
        } else if (cleanPayload.isNotBlank() && amountToShow <= 0L) {
            ResolvedPaymentQrisState(
                bitmap = staticFileBitmap,
                isDynamic = false,
                fallbackWarning = "Masukkan nominal pembayaran QRIS yang valid untuk membuat QR dinamis."
            )
        } else {
            ResolvedPaymentQrisState(
                bitmap = staticFileBitmap,
                isDynamic = false
            )
        }
    }

    var showZoomDialog by remember { mutableStateOf(false) }
    val displayBitmap = qrisState.bitmap

    if (displayBitmap != null) {
        Surface(
            onClick = { showZoomDialog = true },
            color = CanvasWhite,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (qrisState.isDynamic) EmeraldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payment_qris_image")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (qrisState.isDynamic) "QRIS Dinamis" else "QRIS Statis Toko",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            if (qrisState.isDynamic) {
                                Surface(
                                    color = MintContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("dynamic_qris_badge")
                                ) {
                                    Text(
                                        text = "Nominal Otomatis",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        val merchantLabel = qrisState.merchantName
                        if (!merchantLabel.isNullOrBlank()) {
                            Text(
                                text = merchantLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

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

                if (amountToShow > 0L) {
                    Text(
                        text = CurrencyFormatter.formatRupiah(amountToShow),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = EmeraldPrimary,
                        modifier = Modifier.testTag("payment_qris_amount")
                    )
                }

                // Latar putih tetap dipertahankan khusus untuk keterbacaan barcode QRIS
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = displayBitmap,
                        contentDescription = if (qrisState.isDynamic) {
                            "Kode QRIS Dinamis Pembayaran"
                        } else {
                            "Kode QRIS Statis Toko"
                        },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 230.dp)
                    )
                }

                if (!qrisState.fallbackWarning.isNullOrBlank()) {
                    Surface(
                        color = AmberWarningContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = qrisState.fallbackWarning,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = if (qrisState.isDynamic) {
                        "Nominal ${CurrencyFormatter.formatRupiah(amountToShow)} sudah terisi otomatis di QR • Ketuk untuk memperbesar"
                    } else {
                        "QRIS statis: pelanggan perlu input nominal ${CurrencyFormatter.formatRupiah(amountToShow)} secara manual • Ketuk untuk memperbesar"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = AmberWarningContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Catatan Kasir: Pastikan notifikasi pembayaran QRIS sebesar ${CurrencyFormatter.formatRupiah(amountToShow)} sudah masuk ke rekening/aplikasi merchant sebelum konfirmasi.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkDark
                        )
                    }
                }
            }
        }
    } else {
        Surface(
            color = AmberWarningContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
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
                    text = qrisState.fallbackWarning
                        ?: "QRIS toko belum dikonfigurasi. Tambahkan gambar atau payload QRIS di Pengaturan > Pajak, Service & QRIS agar pelanggan bisa langsung scan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkDark
                )
            }
        }
    }

    if (showZoomDialog && displayBitmap != null) {
        Dialog(
            onDismissRequest = { showZoomDialog = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BackHandler {
                showZoomDialog = false
            }
            Surface(
                color = CanvasWhite,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("qris_fullscreen_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (qrisState.isDynamic) {
                                        "QRIS Dinamis"
                                    } else {
                                        "QRIS Pembayaran"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark
                                )
                                if (qrisState.isDynamic) {
                                    Surface(
                                        color = MintContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "Nominal Otomatis",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldDeep,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            if (!qrisState.merchantName.isNullOrBlank()) {
                                Text(
                                    text = qrisState.merchantName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                tint = InkDark
                            )
                        }
                    }

                    HorizontalDivider(
                        color = BorderLight,
                        modifier = Modifier.padding(top = 10.dp)
                    )

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val qrTargetSize = minOf(maxWidth - 24.dp, maxHeight - 120.dp)
                            .coerceIn(150.dp, 420.dp)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp)
                        ) {
                            if (amountToShow > 0L) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "TOTAL PEMBAYARAN",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkMuted,
                                        letterSpacing = 0.6.sp
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(amountToShow),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 30.sp,
                                        color = EmeraldPrimary
                                    )
                                }
                            }

                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 4.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(qrTargetSize)
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = displayBitmap,
                                        contentDescription = "QRIS Toko Layar Penuh",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .aspectRatio(1f)
                                    )
                                }
                            }

                            Text(
                                text = if (qrisState.isDynamic) {
                                    "Silakan scan QRIS di atas dengan e-wallet atau mobile banking Anda. Nominal sudah terisi otomatis."
                                } else {
                                    "Silakan scan QRIS di atas dan masukkan nominal ${CurrencyFormatter.formatRupiah(amountToShow)}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Button(
                        onClick = { showZoomDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .height(52.dp)
                    ) {
                        Text("Tutup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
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
