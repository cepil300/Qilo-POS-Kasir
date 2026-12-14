package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalOffer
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.ui.components.CenteredMaxWidthContainer
import com.example.ui.components.QiloCompactTextField
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.AppAccentTheme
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
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.DiscountType
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.OrderType
import com.example.ui.viewmodel.PaymentMethod
import com.example.util.CashRoundingHelper
import com.example.util.CurrencyFormatter
import com.example.util.QiloImageCache
import com.example.util.QrisDynamicGenerator
import kotlinx.coroutines.delay

@Composable
fun PaymentScreen(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    var showQrisEntryConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var zoomedQrisData by remember { mutableStateOf<ZoomedQrisData?>(null) }

    LaunchedEffect(uiState.isPaymentScreenOpen, uiState.metodePembayaran) {
        if (!uiState.isPaymentScreenOpen ||
            (uiState.metodePembayaran != PaymentMethod.QRIS && uiState.metodePembayaran != PaymentMethod.SPLIT)
        ) {
            showQrisEntryConfirmDialog = false
            zoomedQrisData = null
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
        when {
            showQrisEntryConfirmDialog -> showQrisEntryConfirmDialog = false
            zoomedQrisData != null -> zoomedQrisData = null
            else -> viewModel.closePaymentScreen()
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
            val diskonLabel = buildString {
                append("Diskon")
                if (uiState.tipeDiskon == DiscountType.PERSEN && uiState.nilaiDiskonParsed in 1L..100L) {
                    append(" ${uiState.nilaiDiskonParsed}%")
                }
                append(" -${CurrencyFormatter.formatRupiah(uiState.diskonRupiah)}")
            }
            add(diskonLabel)
        }
        if (uiState.serviceChargeRupiah > 0L) {
            add("Service ${CurrencyFormatter.formatRupiah(uiState.serviceChargeRupiah)}")
        }
        if (uiState.pajakRupiah > 0L) {
            add("Pajak ${CurrencyFormatter.formatRupiah(uiState.pajakRupiah)}")
        }
        if (uiState.pembulatanRupiah != 0L) {
            add("Pembulatan ${CashRoundingHelper.formatSignedRupiah(uiState.pembulatanRupiah)}")
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .blockAllPointerEvents()
            .testTag("payment_screen_root"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
        val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
        val safeMaxHeight = maxHeight.coerceAtLeast(1.dp)
        val isPortrait = qiloIsPortraitLayout(safeMaxWidth, safeMaxHeight)
        val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
        val isImeVisible = imeBottom > 0

        val subtleDivider = InkDark.copy(alpha = 0.08f)

        if (isPortrait) {
            val showStickyBottomBar = !isImeVisible || maxHeight >= 650.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = viewModel::closePaymentScreen,
                                    color = NeutralChipSurface.copy(alpha = 0.75f),
                                    contentColor = InkDark,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("back_to_order_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Kembali ke Pesanan",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Ubah",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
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
                    }
                    HorizontalDivider(color = subtleDivider)
                }

                CenteredMaxWidthContainer(
                    modifier = Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.background),
                    maxWidth = QiloResponsiveTokens.MainContentMaxWidth
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PaymentDiscountSection(
                            uiState = uiState,
                            viewModel = viewModel,
                            isCompact = false
                        )

                        HorizontalDivider(color = subtleDivider)

                        PaymentMethodAndCashControls(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenQrisZoom = { zoomedQrisData = it }
                        )

                        HorizontalDivider(color = subtleDivider)

                        PaymentOrderCustomerSection(
                            uiState = uiState,
                            viewModel = viewModel,
                            isCompact = true
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

                            uiState.cartItems.forEachIndexed { index, item ->
                                PaymentOrderSummaryRow(item = item)
                                if (index < uiState.cartItems.lastIndex) {
                                    HorizontalDivider(
                                        color = InkDark.copy(alpha = 0.05f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showStickyBottomBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        HorizontalDivider(color = subtleDivider)
                        CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                ConfirmPaymentButton(uiState = uiState, onClick = onPrimaryPayClick)
                            }
                        }
                    }
                }
            }
        } else {
            // MODE LANDSCAPE TABLET: Split-Pane Borderless Pembayaran Qilo POS
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    CenteredMaxWidthContainer(maxWidth = QiloResponsiveTokens.MainContentMaxWidth) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    onClick = viewModel::closePaymentScreen,
                                    color = NeutralChipSurface.copy(alpha = 0.75f),
                                    contentColor = InkDark,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("back_to_order_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Kembali ke Pesanan",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text("Ubah Pesanan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Column(modifier = Modifier.padding(end = 10.dp)) {
                                    Text(
                                        text = "Pembayaran Pesanan",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                    Text(
                                        text = orderInfoParts.joinToString(" • "),
                                        fontSize = 11.sp,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            TotalTagihanHeroCard(
                                totalBayar = uiState.totalBayar,
                                breakdownText = breakdownParts.joinToString(" • "),
                                isCompact = false,
                                dense = true
                            )
                        }
                    }
                    HorizontalDivider(color = subtleDivider)
                }

                CenteredMaxWidthContainer(
                    modifier = Modifier.weight(1f),
                    maxWidth = QiloResponsiveTokens.MainContentMaxWidth
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Kolom Kiri (42%): Rincian Pesanan & Info Pelanggan (Borderless)
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Rincian Pesanan",
                                        fontSize = 14.sp,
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
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = subtleDivider)

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(uiState.cartItems.size, key = { uiState.cartItems[it].lineId }) { index ->
                                    PaymentOrderSummaryRow(item = uiState.cartItems[index], isCompact = true)
                                    if (index < uiState.cartItems.lastIndex) {
                                        HorizontalDivider(color = InkDark.copy(alpha = 0.05f))
                                    }
                                }

                                item(key = "customer_section") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        HorizontalDivider(color = subtleDivider)
                                        PaymentOrderCustomerSection(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            isCompact = true
                                        )
                                    }
                                }
                            }
                        }

                        VerticalDivider(
                            color = subtleDivider,
                            modifier = Modifier.fillMaxHeight()
                        )

                        // Kolom Kanan (58%): Diskon, Metode Pembayaran & Konfirmasi (Borderless)
                        Column(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PaymentDiscountSection(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    isCompact = true
                                )
                                HorizontalDivider(color = subtleDivider)
                                PaymentMethodAndCashControls(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenQrisZoom = { zoomedQrisData = it },
                                    isCompact = true
                                )
                            }

                            if (!isImeVisible || this@BoxWithConstraints.maxHeight >= 460.dp) {
                                HorizontalDivider(color = subtleDivider)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.background)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    ConfirmPaymentButton(
                                        uiState = uiState,
                                        onClick = onPrimaryPayClick,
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

    if (showQrisEntryConfirmDialog) {
        val isSplit = uiState.metodePembayaran == PaymentMethod.SPLIT
        val qrisAmount = if (isSplit) uiState.nominalQrisSplit else uiState.totalBayar
        AlertDialog(
            onDismissRequest = { showQrisEntryConfirmDialog = false },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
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
            dismissButton = null,
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showQrisEntryConfirmDialog = false },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("qris_entry_confirm_cancel_button")
                    ) {
                        Text(
                            text = "Belum, Cek Lagi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Button(
                        onClick = {
                            showQrisEntryConfirmDialog = false
                            viewModel.checkout()
                        },
                        enabled = uiState.canCheckout,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("qris_entry_confirm_proceed_button")
                    ) {
                        Text(
                            text = "Ya, Sudah Masuk",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        )
    }

        AnimatedVisibility(
            visible = zoomedQrisData != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            zoomedQrisData?.let { data ->
                QrisFullscreenOverlay(
                    data = data,
                    accentThemeCode = uiState.pengaturanToko.accentTheme,
                    onDismiss = { zoomedQrisData = null }
                )
            }
        }
        }
    }
}

private fun Modifier.blockAllPointerEvents(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
private fun TotalTagihanHeroCard(
    totalBayar: Long,
    breakdownText: String,
    isCompact: Boolean,
    dense: Boolean = false
) {
    Row(
        modifier = (if (isCompact) Modifier.fillMaxWidth() else Modifier)
            .padding(
                horizontal = if (dense) 4.dp else 2.dp,
                vertical = if (dense) 2.dp else 4.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(if (dense) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = if (isCompact) Modifier.weight(1f) else Modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "TOTAL TAGIHAN",
                fontSize = if (dense) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldDeep,
                letterSpacing = 0.5.sp
            )
            Text(
                text = breakdownText,
                fontSize = if (dense) 10.5.sp else 11.5.sp,
                color = InkMuted,
                maxLines = if (dense) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = CurrencyFormatter.formatRupiah(totalBayar),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (dense) 19.sp else if (isCompact) 24.sp else 26.sp,
            color = EmeraldPrimary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaymentOrderCustomerSection(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    isCompact: Boolean = false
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

    QiloCompactTextField(
        value = uiState.namaPelangganAktif,
        onValueChange = viewModel::onNamaPelangganChange,
        isCompact = isCompact,
        label = { Text("Nama Pelanggan / Catatan (Opsional)") },
        placeholder = { Text("Misal: Andi / Ojol") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = EmeraldDeep,
                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
            unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f)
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
private fun PaymentOrderSummaryRow(
    item: CartItem,
    isCompact: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 2.dp,
                vertical = if (isCompact) 7.dp else 9.dp
            ),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            color = MintContainer,
            shape = RoundedCornerShape(if (isCompact) 6.dp else 8.dp)
        ) {
            Text(
                text = "${item.qty}x",
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (isCompact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldDeep,
                modifier = Modifier.padding(
                    horizontal = if (isCompact) 6.dp else 8.dp,
                    vertical = if (isCompact) 3.dp else 4.dp
                )
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.menuWithResep.menu.nama,
                fontSize = if (isCompact) 12.5.sp else 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkDark
            )
            if (item.addOnsSummary.isNotBlank()) {
                Text(
                    text = "+ ${item.addOnsSummary}",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Medium
                )
            }
            if (item.catatan.isNotBlank()) {
                Text(
                    text = "Catatan: ${item.catatan}",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    color = InkMuted
                )
            }
            Text(
                text = "@ ${CurrencyFormatter.formatRupiah(item.unitPrice)}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (isCompact) 10.sp else 11.sp,
                color = InkMuted
            )
        }
        Text(
            text = CurrencyFormatter.formatRupiah(item.subtotal),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 12.5.sp else 14.sp,
            color = EmeraldPrimary
        )
    }
}

@Composable
private fun PaymentDiscountSection(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    isCompact: Boolean = false
) {
    val focusManager = LocalFocusManager.current
    val hasAnyDiscountInput = uiState.nilaiDiskonInput.isNotBlank() || uiState.keteranganDiskonInput.isNotBlank()
    var isExpanded by rememberSaveable(uiState.isPaymentScreenOpen) { mutableStateOf(false) }

    LaunchedEffect(uiState.isDiskonValid) {
        if (!uiState.isDiskonValid) {
            isExpanded = true
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
    ) {
        // Baris aksi ringkas (default tertutup)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    val nextExpanded = !isExpanded
                    if (nextExpanded && !hasAnyDiscountInput && uiState.tipeDiskon != DiscountType.PERSEN) {
                        viewModel.onTipeDiskonChange(DiscountType.PERSEN)
                    }
                    isExpanded = nextExpanded
                }
                .heightIn(min = if (isCompact) 40.dp else 46.dp)
                .padding(horizontal = 2.dp, vertical = 4.dp)
                .testTag("discount_toggle_button"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalOffer,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = if (hasAnyDiscountInput) {
                            buildString {
                                append("Diskon")
                                if (uiState.tipeDiskon == DiscountType.PERSEN && uiState.nilaiDiskonParsed in 1L..100L) {
                                    append(" ${uiState.nilaiDiskonParsed}%")
                                }
                            }
                        } else {
                            "+ Tambah Diskon"
                        },
                        fontSize = if (isCompact) 13.sp else 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasAnyDiscountInput) InkDark else EmeraldDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isExpanded && uiState.keteranganDiskonInput.isNotBlank()) {
                        Text(
                            text = uiState.keteranganDiskonInput,
                            fontSize = 11.sp,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.diskonRupiah > 0L && uiState.isDiskonValid) {
                    Surface(
                        color = TerracottaContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("discount_applied_badge")
                    ) {
                        Text(
                            text = "-${CurrencyFormatter.formatRupiah(uiState.diskonRupiah)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 11.sp else 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TerracottaRed,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (!hasAnyDiscountInput && !isExpanded) {
                    Text(
                        text = "Opsional",
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        color = InkMuted
                    )
                }

                if (hasAnyDiscountInput) {
                    Surface(
                        onClick = {
                            viewModel.clearDiskon()
                            isExpanded = false
                        },
                        color = NeutralChipSurface,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(if (isCompact) 28.dp else 32.dp)
                            .testTag("discount_clear_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Hapus Diskon",
                                tint = InkDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = if (isExpanded) "Tutup form diskon" else "Buka form diskon",
                    tint = InkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Input nilai diskon + segmented pemilih tipe % / Rp dalam 1 baris sejajar (tanpa border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QiloCompactTextField(
                        value = uiState.nilaiDiskonInput,
                        onValueChange = viewModel::onNilaiDiskonChange,
                        isCompact = true,
                        placeholder = {
                            Text(
                                if (uiState.tipeDiskon == DiscountType.NOMINAL) {
                                    "Nominal diskon"
                                } else {
                                    "Persentase (1-100)"
                                }
                            )
                        },
                        prefix = if (uiState.tipeDiskon == DiscountType.NOMINAL) {
                            {
                                Text(
                                    text = "Rp ",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EmeraldPrimary
                                )
                            }
                        } else null,
                        suffix = if (uiState.tipeDiskon == DiscountType.PERSEN) {
                            {
                                Text(
                                    text = "%",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = EmeraldPrimary
                                )
                            }
                        } else null,
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 14.sp else 15.sp,
                            color = InkDark
                        ),
                        singleLine = true,
                        isError = !uiState.isDiskonValid,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
                            unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
                            errorContainerColor = TerracottaContainer.copy(alpha = 0.45f),
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f),
                            errorBorderColor = TerracottaRed.copy(alpha = 0.7f)
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("discount_value_input")
                    )

                    Surface(
                        color = NeutralChipSurface.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(DiscountType.PERSEN, DiscountType.NOMINAL).forEach { type ->
                                val selected = uiState.tipeDiskon == type
                                val bgColor by animateColorAsState(
                                    targetValue = if (selected) MintContainer else Color.Transparent,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "disc_type_bg"
                                )
                                Surface(
                                    onClick = { viewModel.onTipeDiskonChange(type) },
                                    color = bgColor,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .height(if (isCompact) 34.dp else 36.dp)
                                        .widthIn(min = 42.dp)
                                        .testTag("discount_mode_${type.name}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = type.label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) EmeraldDeep else InkMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.tipeDiskon == DiscountType.PERSEN) {
                    val quickPercents = listOf(5L, 10L, 15L, 20L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPercents.forEach { pct ->
                            val isSelected = uiState.nilaiDiskonParsed == pct
                            Surface(
                                onClick = { viewModel.onNilaiDiskonChange(pct.toString()) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("discount_quick_$pct")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$pct%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) EmeraldDeep else InkDark
                                    )
                                }
                            }
                        }
                    }
                }

                val discountError = uiState.diskonErrorMessage
                if (discountError != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(TerracottaContainer)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = TerracottaRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = discountError,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TerracottaRed,
                            modifier = Modifier.testTag("discount_error_text")
                        )
                    }
                } else if (uiState.diskonRupiah > 0L) {
                    Text(
                        text = "Potongan -${CurrencyFormatter.formatRupiah(uiState.diskonRupiah)} • Setelah diskon: ${CurrencyFormatter.formatRupiah(uiState.setelahDiskon)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = EmeraldDeep,
                        modifier = Modifier.testTag("discount_summary_text")
                    )
                }

                QiloCompactTextField(
                    value = uiState.keteranganDiskonInput,
                    onValueChange = viewModel::onKeteranganDiskonChange,
                    isCompact = true,
                    placeholder = { Text("Keterangan diskon (opsional, mis. Promo Member)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
                        unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discount_note_input")
                )
            }
        }
    }
}

@Composable
private fun PaymentMethodAndCashControls(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    onOpenQrisZoom: (ZoomedQrisData) -> Unit,
    isCompact: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Payment,
            contentDescription = null,
            tint = EmeraldDeep,
            modifier = Modifier.size(if (isCompact) 17.dp else 19.dp)
        )
        Text(
            text = "Metode Pembayaran",
            fontSize = if (isCompact) 14.sp else 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = InkDark
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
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
                targetValue = if (selected) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pm_bg"
            )
            Surface(
                onClick = { viewModel.onMetodePembayaranChange(method) },
                color = bgColor,
                shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(if (isCompact) 40.dp else 50.dp)
                    .testTag("payment_method_${method.name}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isCompact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = method.label,
                        tint = if (selected) EmeraldDeep else InkMuted,
                        modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                    )
                    Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 6.dp))
                    Text(
                        text = buttonLabel,
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) EmeraldDeep else InkMuted,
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
            QiloCompactTextField(
                value = uiState.uangDiterimaInput,
                onValueChange = viewModel::onUangDiterimaChange,
                isCompact = isCompact,
                label = { Text("Uang Tunai Diterima (Rp)") },
                placeholder = { Text("Masukkan nominal uang diterima") },
                prefix = {
                    Text(
                        text = "Rp ",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 14.sp else 16.sp,
                        color = EmeraldPrimary
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 16.sp else 20.sp,
                    color = InkDark
                ),
                singleLine = true,
                shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
                    unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f)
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pilihan Nominal Cepat",
                    fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted
                )
                val quickCashOptions = remember(uiState.totalBayar) {
                    listOf(
                        "Uang Pas" to uiState.totalBayar,
                        "Rp 20.000" to 20_000L,
                        "Rp 50.000" to 50_000L,
                        "Rp 100.000" to 100_000L,
                        "Rp 150.000" to 150_000L,
                        "Rp 200.000" to 200_000L
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(quickCashOptions, key = { it.first }) { (label, amount) ->
                        val isExactCash = label == "Uang Pas"
                        val isSelected = uiState.uangDiterimaParsed == amount && amount > 0L
                        Surface(
                            onClick = { viewModel.setQuickCash(amount) },
                            modifier = Modifier.height(if (isCompact) 36.dp else 42.dp),
                            shape = RoundedCornerShape(if (isCompact) 9.dp else 11.dp),
                            color = when {
                                isSelected -> MintContainer
                                isExactCash -> MintContainer.copy(alpha = 0.45f)
                                else -> NeutralChipSurface.copy(alpha = 0.6f)
                            }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = if (isCompact) 12.dp else 14.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected || isExactCash) EmeraldDeep else InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.pembulatanRupiah != 0L) {
                Surface(
                    color = MintContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(if (isCompact) 9.dp else 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_cash_rounding_info")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = if (isCompact) 7.dp else 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pembulatan Tunai (Rp ${uiState.cashRoundingStep} • ${uiState.cashRoundingMode.label})",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "Tagihan awal ${CurrencyFormatter.formatRupiah(uiState.totalSebelumPembulatan)}",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                color = InkMuted
                            )
                        }
                        Text(
                            text = CashRoundingHelper.formatSignedRupiah(uiState.pembulatanRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 12.sp else 13.5.sp,
                            color = EmeraldDeep
                        )
                    }
                }
            }

            val kurang = (uiState.totalBayar - uiState.uangDiterimaParsed).coerceAtLeast(0L)
            Surface(
                color = if (kurang > 0L) TerracottaContainer else MintContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompact) 10.dp else 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                    ) {
                        Icon(
                            imageVector = if (kurang > 0L) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (kurang > 0L) TerracottaRed else EmeraldDeep,
                            modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
                        )
                        Text(
                            text = if (kurang > 0L) "Uang Masih Kurang" else "Kembalian",
                            fontSize = if (isCompact) 13.5.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (kurang > 0L) TerracottaRed else EmeraldDeep
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatRupiah(if (kurang > 0L) kurang else uiState.kembalian),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 17.sp else 22.sp,
                        color = if (kurang > 0L) TerracottaRed else EmeraldPrimary
                    )
                }
            }
        }

        PaymentMethod.QRIS -> {
            StoreQrisPreviewCard(
                qrisStaticPayload = uiState.pengaturanToko.qrisStaticPayload,
                qrisPath = uiState.pengaturanToko.qrisImagePath,
                amountToShow = uiState.totalBayar,
                onZoomClick = onOpenQrisZoom,
                isCompact = isCompact
            )
        }

        PaymentMethod.SPLIT -> {
            val focusManager = LocalFocusManager.current
            val isSplitValid = uiState.isPaymentValid
            QiloCompactTextField(
                value = uiState.nominalTunaiSplitInput,
                onValueChange = viewModel::onNominalTunaiSplitChange,
                isCompact = isCompact,
                label = { Text("Nominal Dibayar Tunai (Rp)") },
                placeholder = { Text("Masukkan porsi tunai") },
                prefix = {
                    Text(
                        text = "Rp ",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 14.sp else 16.sp,
                        color = EmeraldPrimary
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 16.sp else 20.sp,
                    color = InkDark
                ),
                singleLine = true,
                shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
                    unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f)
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
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(quickSplits, key = { it.first }) { (label, amount) ->
                        val isSelected = uiState.nominalTunaiSplitParsed == amount
                        Surface(
                            onClick = { viewModel.onNominalTunaiSplitChange(amount.toString()) },
                            shape = RoundedCornerShape(if (isCompact) 9.dp else 11.dp),
                            color = if (isSelected) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                            modifier = Modifier.height(if (isCompact) 34.dp else 40.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) EmeraldDeep else InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = if (isSplitValid) MintContainer.copy(alpha = 0.72f) else TerracottaContainer,
                shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompact) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sisa via QRIS",
                            fontSize = if (isCompact) 13.5.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSplitValid) EmeraldDeep else TerracottaRed
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.nominalQrisSplit),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 17.sp else 21.sp,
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
                            fontSize = if (isCompact) 10.5.sp else 11.sp,
                            color = TerracottaRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            StoreQrisPreviewCard(
                qrisStaticPayload = uiState.pengaturanToko.qrisStaticPayload,
                qrisPath = uiState.pengaturanToko.qrisImagePath,
                amountToShow = uiState.nominalQrisSplit,
                onZoomClick = onOpenQrisZoom,
                isCompact = isCompact
            )
        }
    }
}

private data class ZoomedQrisData(
    val bitmap: ImageBitmap,
    val isDynamic: Boolean,
    val merchantName: String?,
    val amountToShow: Long
)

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
    amountToShow: Long,
    onZoomClick: (ZoomedQrisData) -> Unit,
    isCompact: Boolean = false
) {
    val staticFileBitmap: ImageBitmap? = remember(qrisPath) {
        QiloImageCache.getOrDecodeFile(qrisPath, maxDimensionPx = 1024)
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

    val displayBitmap = qrisState.bitmap

    if (displayBitmap != null) {
        Surface(
            onClick = {
                onZoomClick(
                    ZoomedQrisData(
                        bitmap = displayBitmap,
                        isDynamic = qrisState.isDynamic,
                        merchantName = qrisState.merchantName,
                        amountToShow = amountToShow
                    )
                )
            },
            color = NeutralChipSurface.copy(alpha = 0.35f),
            shape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payment_qris_image")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompact) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)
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
                                fontSize = if (isCompact) 13.sp else 14.sp,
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
                                        fontSize = if (isCompact) 9.5.sp else 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        val merchantLabel = qrisState.merchantName
                        if (!merchantLabel.isNullOrBlank()) {
                            Text(
                                text = merchantLabel,
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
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
                            modifier = Modifier.padding(horizontal = if (isCompact) 8.dp else 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = "Perbesar QRIS",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Perbesar",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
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
                        fontSize = if (isCompact) 16.sp else 20.sp,
                        color = EmeraldPrimary,
                        modifier = Modifier.testTag("payment_qris_amount")
                    )
                }

                // Latar putih tetap dipertahankan khusus untuk keterbacaan barcode QRIS
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(if (isCompact) 6.dp else 10.dp),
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
                            .heightIn(
                                min = if (isCompact) 120.dp else 180.dp,
                                max = if (isCompact) 160.dp else 230.dp
                            )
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
                    fontSize = if (isCompact) 10.sp else 11.sp,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        Surface(
            color = AmberWarningContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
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
                        ?: "QRIS toko belum dikonfigurasi. Tambahkan gambar QRIS di Pengaturan > Pembayaran agar pelanggan bisa langsung scan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkDark
                )
            }
        }
    }
}

@Composable
private fun QrisFullscreenOverlay(
    data: ZoomedQrisData,
    accentThemeCode: String,
    onDismiss: () -> Unit
) {
    val accent = AppAccentTheme.fromCode(accentThemeCode)
    val bottomColor = if (accent == AppAccentTheme.QILO_MINT) {
        lerp(accent.lightDeep, accent.lightPrimary, 0.45f)
    } else {
        accent.lightPrimary
    }
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            accent.lightDeep,
            bottomColor
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .blockAllPointerEvents()
            .testTag("qris_fullscreen_popup")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val safeMaxW = (maxWidth - 24.dp).coerceAtLeast(1.dp)
                val safeMaxH = (maxHeight - 120.dp).coerceAtLeast(1.dp)
                val availableQr = minOf(safeMaxW, safeMaxH)
                val minQr = 150.dp.coerceAtMost(availableQr)
                val qrTargetSize = availableQr.coerceIn(minQr, 420.dp.coerceAtLeast(minQr))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    if (data.amountToShow > 0L) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "TOTAL PEMBAYARAN",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.88f),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(data.amountToShow),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 6.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .size(qrTargetSize)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = data.bitmap,
                                contentDescription = "QRIS Toko Layar Penuh",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .aspectRatio(1f)
                            )
                        }
                    }

                    Text(
                        text = if (data.isDynamic) {
                            "Silakan scan QRIS di atas dengan e-wallet atau mobile banking Anda. Nominal sudah terisi otomatis."
                        } else {
                            "Silakan scan QRIS di atas dan masukkan nominal ${CurrencyFormatter.formatRupiah(data.amountToShow)}."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .height(52.dp)
                    .testTag("close_qris_zoom_button")
            ) {
                Text(
                    text = "Tutup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
private fun ConfirmPaymentButton(
    uiState: KasirUiState,
    onClick: () -> Unit,
    isCompact: Boolean = false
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
        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isCompact) 42.dp else 54.dp)
            .testTag("confirm_payment_button")
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
        )
        Spacer(modifier = Modifier.width(if (isCompact) 6.dp else 8.dp))
        Text(
            text = if (uiState.isProcessingCheckout) {
                "Memproses Transaksi..."
            } else {
                "BAYAR SEKARANG • ${CurrencyFormatter.formatRupiah(uiState.totalBayar)}"
            },
            fontSize = if (isCompact) 13.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
