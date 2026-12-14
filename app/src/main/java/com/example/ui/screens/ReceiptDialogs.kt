package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveProfit
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.ReceiptBadgeSurface
import com.example.ui.theme.ReceiptDividerColor
import com.example.ui.theme.ReceiptInkBlack
import com.example.ui.theme.ReceiptPaperWhite
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.theme.WarmCreamSurface
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.PairedPrinterDevice
import com.example.util.PdfReceiptGenerator
import com.example.util.QiloImageCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun ReceiptPreviewCard(
    transaksiWithDetails: TransaksiWithDetails,
    showIngredientsBreakdown: Boolean,
    pengaturanToko: PengaturanToko = PengaturanToko(),
    modifier: Modifier = Modifier
) {
    val t = transaksiWithDetails.transaksi
    val logoBitmap = remember(pengaturanToko.logoPath, pengaturanToko.tampilkanLogo) {
        if (pengaturanToko.tampilkanLogo && pengaturanToko.logoPath.isNotBlank()) {
            QiloImageCache.getOrDecodeFile(pengaturanToko.logoPath, maxDimensionPx = 512)
        } else null
    }

    val aggregatedIngredients = remember(transaksiWithDetails) {
        val map = linkedMapOf<Long, PotonganBahanItem>()
        transaksiWithDetails.details.forEach { detail ->
            PotonganBahanItem.fromJson(detail.rincianPotongBahan).forEach { item ->
                val existing = map[item.bahanId]
                map[item.bahanId] = if (existing == null) {
                    item
                } else {
                    existing.copy(
                        jumlahTerpotong = existing.jumlahTerpotong + item.jumlahTerpotong,
                        nilaiHpp = existing.nilaiHpp + item.nilaiHpp
                    )
                }
            }
        }
        map.values.toList()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ReceiptPaperWhite),
        border = BorderStroke(1.dp, ReceiptDividerColor),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap,
                        contentDescription = "Logo Toko",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .heightIn(max = 64.dp)
                            .widthIn(max = 140.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    text = pengaturanToko.namaToko.ifBlank { "Qilo" },
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.SansSerif),
                    color = ReceiptInkBlack,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (pengaturanToko.headerTambahan.isNotBlank()) {
                    Text(
                        text = pengaturanToko.headerTambahan,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                        color = ReceiptInkBlack,
                        textAlign = TextAlign.Center
                    )
                }
                if (pengaturanToko.alamatDanTelepon.isNotBlank()) {
                    Text(
                        text = pengaturanToko.alamatDanTelepon,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                        color = ReceiptInkBlack,
                        textAlign = TextAlign.Center
                    )
                }
                if (pengaturanToko.nomorHp.isNotBlank()) {
                    Text(
                        text = pengaturanToko.nomorHp,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                        color = ReceiptInkBlack,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = ReceiptBadgeSurface,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = t.nomorStruk,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = ReceiptInkBlack,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (t.isVoid) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = TerracottaContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ReceiptDividerColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "TRANSAKSI VOID / DIBATALKAN",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = ReceiptInkBlack
                        )
                        val reason = t.alasanVoid.ifBlank { "Tanpa alasan" }
                        val by = t.voidOleh.ifBlank { "Pemilik" }
                        Text(
                            text = "Oleh $by • Alasan: $reason",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                            color = ReceiptInkBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = ReceiptDividerColor)
            Spacer(modifier = Modifier.height(6.dp))

            val compactMetaLines = remember(t) { buildCompactReceiptMetaLines(t) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_meta_section")
            ) {
                compactMetaLines.forEach { metaLine ->
                    ReceiptCompactMetaRow(metaLine)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = ReceiptDividerColor)
            Spacer(modifier = Modifier.height(8.dp))

            transaksiWithDetails.details.forEach { d ->
                val unitPrice = d.hargaSatuanMenu + d.hargaTambahanAddOn
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${d.qty}x ${d.namaMenu}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ReceiptInkBlack
                        )
                        if (d.addOnsSummary.isNotBlank()) {
                            Text(
                                text = "  + ${d.addOnsSummary}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                                color = ReceiptInkBlack
                            )
                        }
                        if (d.catatan.isNotBlank()) {
                            Text(
                                text = "  Catatan: ${d.catatan}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                                color = ReceiptInkBlack
                            )
                        }
                        Text(
                            text = "  @ ${CurrencyFormatter.formatRupiah(unitPrice)}",
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontFeatureSettings = "tnum",
                                fontSize = 11.5.sp
                            ),
                            color = ReceiptInkBlack
                        )
                    }
                    Text(
                        text = CurrencyFormatter.formatRupiah(d.subtotalItem),
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = ReceiptInkBlack
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            HorizontalDivider(color = ReceiptDividerColor)
            Spacer(modifier = Modifier.height(8.dp))

            ReceiptMoneyRow(
                label = "Subtotal",
                value = CurrencyFormatter.formatRupiah(t.subtotal),
                testTag = "receipt_money_subtotal"
            )
            if (t.diskonRupiah > 0L) {
                val diskonLabel = if (t.tipeDiskon.equals("PERSEN", ignoreCase = true) && t.nilaiDiskon > 0L) {
                    "Diskon (${t.nilaiDiskon}%)"
                } else {
                    "Diskon"
                }
                ReceiptMoneyRow(
                    label = diskonLabel,
                    value = "-${CurrencyFormatter.formatRupiah(t.diskonRupiah)}",
                    testTag = "receipt_money_diskon"
                )
                if (t.keteranganDiskon.isNotBlank()) {
                    Text(
                        text = "  Ket: ${t.keteranganDiskon}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                        color = ReceiptInkBlack,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
            if (t.serviceChargeRupiah > 0L) {
                ReceiptMoneyRow(
                    label = "Service (${formatReceiptPercent(t.serviceChargePersen)}%)",
                    value = CurrencyFormatter.formatRupiah(t.serviceChargeRupiah),
                    testTag = "receipt_money_service"
                )
            }
            if (t.pajakRupiah > 0L) {
                ReceiptMoneyRow(
                    label = "Pajak (${formatReceiptPercent(t.pajakPersen)}%)",
                    value = CurrencyFormatter.formatRupiah(t.pajakRupiah),
                    testTag = "receipt_money_pajak"
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            ReceiptMoneyRow(
                label = if (t.isVoid) "TOTAL (VOID)" else "TOTAL BAYAR",
                value = CurrencyFormatter.formatRupiah(t.totalBayar),
                isTotal = true,
                emphasize = true,
                testTag = "receipt_money_total"
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (t.nominalTunai > 0L && t.nominalQris > 0L) {
                ReceiptMoneyRow(
                    label = "Bayar Tunai",
                    value = CurrencyFormatter.formatRupiah(t.nominalTunai),
                    testTag = "receipt_money_tunai"
                )
                ReceiptMoneyRow(
                    label = "Bayar QRIS",
                    value = CurrencyFormatter.formatRupiah(t.nominalQris),
                    testTag = "receipt_money_qris"
                )
            } else {
                ReceiptMoneyRow(
                    label = "Diterima (${t.metodePembayaran})",
                    value = CurrencyFormatter.formatRupiah(t.uangDiterima),
                    testTag = "receipt_money_received"
                )
                if (t.metodePembayaran == "Tunai") {
                    ReceiptMoneyRow(
                        label = "Kembalian",
                        value = CurrencyFormatter.formatRupiah(t.kembalian),
                        emphasize = true,
                        testTag = "receipt_money_change"
                    )
                }
            }

            if (pengaturanToko.footerStruk.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = ReceiptDividerColor)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pengaturanToko.footerStruk,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                    color = ReceiptInkBlack,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showIngredientsBreakdown) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = ReceiptDividerColor)
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Rincian Pemotongan Bahan Baku & HPP",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.SansSerif),
                    color = ReceiptInkBlack,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (aggregatedIngredients.isEmpty()) {
                    Text(
                        text = "Tidak ada bahan baku terhubung ke resep.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                        color = ReceiptInkBlack
                    )
                } else {
                    Surface(
                        color = ReceiptBadgeSurface,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            aggregatedIngredients.forEach { ing ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${ing.namaBahan} (-${CurrencyFormatter.formatStok(ing.jumlahTerpotong, ing.satuan)})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                                        color = ReceiptInkBlack,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(ing.nilaiHpp),
                                        style = TextStyle(
                                            fontFamily = FontFamily.SansSerif,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 12.sp
                                        ),
                                        color = ReceiptInkBlack
                                    )
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = ReceiptDividerColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Total HPP Transaksi",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.SansSerif),
                                    fontWeight = FontWeight.Bold,
                                    color = ReceiptInkBlack
                                )
                                Text(
                                    text = CurrencyFormatter.formatRupiah(t.totalHpp),
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = ReceiptInkBlack
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (t.isVoid) "Laba Kotor (VOID)" else "Laba Kotor Transaksi",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.SansSerif),
                                    fontWeight = FontWeight.Bold,
                                    color = ReceiptInkBlack
                                )
                                Text(
                                    text = if (t.isVoid) "Rp 0" else CurrencyFormatter.formatRupiah(t.effectiveProfit()),
                                    style = TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = ReceiptInkBlack
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class CompactReceiptMetaLine(
    val label: String,
    val primaryValue: String,
    val suffixValue: String = "",
    val testTag: String
)

internal fun buildCompactReceiptMetaLines(t: Transaksi): List<CompactReceiptMetaLine> {
    val kasir = t.namaKasir.ifBlank { "Pemilik" }
    val tipeDisplay = if (t.tipePesanan.isNotBlank()) {
        if (t.nomorMeja.isNotBlank()) "${t.tipePesanan} (Meja ${t.nomorMeja})" else t.tipePesanan
    } else {
        null
    }
    val pesananSummary = listOfNotNull(
        tipeDisplay,
        t.metodePembayaran.takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    return buildList {
        add(
            CompactReceiptMetaLine(
                label = "Kasir",
                primaryValue = kasir,
                suffixValue = CurrencyFormatter.formatDateTime(t.waktuTransaksi),
                testTag = "receipt_meta_row_1"
            )
        )
        add(
            CompactReceiptMetaLine(
                label = "Pesanan",
                primaryValue = pesananSummary,
                testTag = "receipt_meta_row_2"
            )
        )
        if (t.namaPelanggan.isNotBlank()) {
            add(
                CompactReceiptMetaLine(
                    label = "Pelanggan",
                    primaryValue = t.namaPelanggan,
                    testTag = "receipt_meta_row_3"
                )
            )
        }
    }
}

@Composable
private fun ReceiptCompactMetaRow(meta: CompactReceiptMetaLine) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(meta.testTag)
            .padding(vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = meta.label,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
            color = ReceiptInkBlack,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(68.dp)
        )
        Text(
            text = ": ",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
            color = ReceiptInkBlack,
            maxLines = 1,
            softWrap = false
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = meta.primaryValue,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                fontWeight = FontWeight.Medium,
                color = ReceiptInkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (meta.suffixValue.isNotBlank()) {
                    Modifier.weight(1f, fill = false)
                } else {
                    Modifier
                }
            )
            if (meta.suffixValue.isNotBlank()) {
                Text(
                    text = " • ${meta.suffixValue}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.SansSerif),
                    color = ReceiptInkBlack,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ReceiptMoneyRow(
    label: String,
    value: String,
    isTotal: Boolean = false,
    emphasize: Boolean = isTotal,
    valueColor: Color = ReceiptInkBlack,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(vertical = if (isTotal) 2.dp else 1.5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = when {
                isTotal -> MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                emphasize -> MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                else -> MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal
                )
            },
            color = ReceiptInkBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline()
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontFeatureSettings = "tnum",
                fontWeight = if (isTotal || emphasize) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            color = valueColor,
            maxLines = 1,
            modifier = Modifier.alignByBaseline()
        )
    }
}

private fun formatReceiptPercent(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(java.util.Locale.getDefault(), "%.1f", value)
}

@Composable
fun ReceiptSuccessDialog(
    transaksiWithDetails: TransaksiWithDetails,
    pengaturanToko: PengaturanToko = PengaturanToko(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showPrinterPicker by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(transaksiWithDetails.transaksi.id, pengaturanToko.defaultPrinterAddress) {
        val targetAddress = pengaturanToko.defaultPrinterAddress.trim()
        if (targetAddress.isBlank()) return@LaunchedEffect
        if (!BluetoothPrinterHelper.hasBluetoothPermission(context)) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(6_000L) {
                BluetoothPrinterHelper.getPairedPrinters(context)
                    .getOrNull()
                    ?.firstOrNull { it.address.equals(targetAddress, ignoreCase = true) }
                    ?.let { printer ->
                        BluetoothPrinterHelper.printReceipt58mm(
                            context = context,
                            printer = printer,
                            transaksiWithDetails = transaksiWithDetails,
                            pengaturan = pengaturanToko
                        )
                    }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val safeMaxHeight = maxHeight.coerceAtLeast(1.dp)
            val minDialogHeight = 360.dp.coerceAtMost(safeMaxHeight)
            val maxDialogHeight = (safeMaxHeight * 0.90f).coerceIn(
                minDialogHeight,
                640.dp.coerceAtLeast(minDialogHeight)
            )
            Surface(
                modifier = Modifier
                    .qiloDialogBounds(QiloResponsiveTokens.DialogWideMaxWidth)
                    .heightIn(max = maxDialogHeight),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(SageGreenContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Pembayaran berhasil",
                            tint = SageGreen
                        )
                    }
                    Column {
                        Text(
                            text = "Pembayaran Berhasil!",
                            style = MaterialTheme.typography.titleLarge,
                            color = EspressoDark
                        )
                        Text(
                            text = "Stok bahan baku telah diperbarui otomatis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMocha
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    ReceiptPreviewCard(
                        transaksiWithDetails = transaksiWithDetails,
                        showIngredientsBreakdown = false,
                        pengaturanToko = pengaturanToko
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            PdfReceiptGenerator.generateAndShareReceiptPdf(
                                context = context,
                                transaksiWithDetails = transaksiWithDetails,
                                pengaturan = pengaturanToko
                            ).onFailure { err ->
                                Toast.makeText(
                                    context,
                                    "Gagal membagikan struk PDF: ${err.localizedMessage}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Bagikan Struk PDF", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan Struk", maxLines = 1)
                    }

                    Button(
                        onClick = { showPrinterPicker = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("print_bluetooth_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = "Cetak Thermal", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak 58mm", maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("close_receipt_dialog_button")
                ) {
                    Text("Selesai / Transaksi Baru")
                }
            }
        }
        }
    }

    if (showPrinterPicker) {
        BluetoothPrinterPickerDialog(
            transaksiWithDetails = transaksiWithDetails,
            pengaturanToko = pengaturanToko,
            onDismiss = { showPrinterPicker = false }
        )
    }
}

@Composable
fun BluetoothPrinterPickerDialog(
    transaksiWithDetails: TransaksiWithDetails,
    pengaturanToko: PengaturanToko = PengaturanToko(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember { mutableStateOf(BluetoothPrinterHelper.hasBluetoothPermission(context)) }
    var printers by remember { mutableStateOf<List<PairedPrinterDevice>>(emptyList()) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isPrinting by remember { mutableStateOf(false) }

    fun loadDevices(ctx: Context) {
        BluetoothPrinterHelper.getPairedPrinters(ctx)
            .onSuccess { list ->
                printers = list.sortedByDescending { it.address == pengaturanToko.defaultPrinterAddress }
                statusText = if (list.isEmpty()) {
                    "Belum ada printer Bluetooth yang ter-pairing di Pengaturan Android."
                } else null
            }
            .onFailure { err ->
                statusText = err.message
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it } || BluetoothPrinterHelper.hasBluetoothPermission(context)
        hasPermission = granted
        if (granted) {
            loadDevices(context)
        } else {
            statusText = "Izin Bluetooth ditolak. Aktifkan izin perangkat terdekat di Pengaturan."
        }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            loadDevices(context)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isPrinting) onDismiss() },
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        icon = { Icon(Icons.Filled.Bluetooth, contentDescription = "Printer Bluetooth") },
        title = { Text("Pilih Printer Thermal 58mm") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (!hasPermission) {
                    Text(
                        text = "Aplikasi memerlukan izin Bluetooth untuk terhubung ke printer thermal 58mm.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            permissionLauncher.launch(BluetoothPrinterHelper.requiredPermissions())
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Izinkan Akses Bluetooth")
                    }
                } else {
                    if (isPrinting) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Mengirim data struk ESC/POS...")
                        }
                    } else if (statusText != null && printers.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = TextSecondaryMocha,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = statusText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = TextSecondaryMocha
                            )
                        }
                    } else {
                        if (statusText != null) {
                            Text(
                                text = statusText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TerracottaRed,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                            items(printers, key = { it.address }) { device ->
                                val isDefault = device.address == pengaturanToko.defaultPrinterAddress
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            isPrinting = true
                                            statusText = null
                                            scope.launch {
                                                val res = BluetoothPrinterHelper.printReceipt58mm(
                                                    context = context,
                                                    printer = device,
                                                    transaksiWithDetails = transaksiWithDetails,
                                                    pengaturan = pengaturanToko
                                                )
                                                isPrinting = false
                                                res.onSuccess {
                                                    Toast
                                                        .makeText(
                                                            context,
                                                            "Struk berhasil dicetak ke ${device.name}",
                                                            Toast.LENGTH_SHORT
                                                        )
                                                        .show()
                                                    onDismiss()
                                                }.onFailure { e ->
                                                    statusText = e.message
                                                }
                                            }
                                        },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isDefault) CaramelContainer.copy(alpha = 0.5f) else WarmCreamSurface,
                                    border = BorderStroke(1.dp, if (isDefault) CaramelAccent else OutlineWarm)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Filled.Print,
                                            contentDescription = null,
                                            tint = EspressoDark
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = EspressoDark
                                            )
                                            Text(
                                                text = device.address,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = TextSecondaryMocha
                                            )
                                        }
                                        if (isDefault) {
                                            Surface(
                                                color = SageGreen,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "Default",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
        },
        confirmButton = {
            if (hasPermission && !isPrinting) {
                TextButton(onClick = { loadDevices(context) }) {
                    Text("Refresh")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isPrinting
            ) {
                Text("Tutup")
            }
        }
    )
}
