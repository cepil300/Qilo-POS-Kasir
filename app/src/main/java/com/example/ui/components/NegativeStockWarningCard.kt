package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.InkDark
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.util.CurrencyFormatter
import java.util.Locale

data class NegativeStockWarningItem(
    val key: String,
    val namaItem: String,
    val jumlahFormatted: String,
    val isProdukJadi: Boolean,
    val itemId: Long
) {
    val warningMessage: String
        get() = "Peringatan Selisih Offline: Stok $namaItem minus ($jumlahFormatted). Harap cek fisik barang atau sesuaikan stok."
}

fun buildNegativeStockWarnings(
    bahanList: List<BahanBaku>,
    menuList: List<Menu>
): List<NegativeStockWarningItem> {
    val bahanWarnings = bahanList
        .filter { it.stok < -1e-6 }
        .map { bahan ->
            NegativeStockWarningItem(
                key = "bahan_${bahan.id}",
                namaItem = bahan.nama,
                jumlahFormatted = CurrencyFormatter.formatStok(bahan.stok, bahan.satuan),
                isProdukJadi = false,
                itemId = bahan.id
            )
        }
    val produkWarnings = menuList
        .filter { it.isProdukJadi && it.stokLangsung < -1e-6 }
        .map { menu ->
            NegativeStockWarningItem(
                key = "produk_${menu.id}",
                namaItem = menu.nama,
                jumlahFormatted = CurrencyFormatter.formatStok(menu.stokLangsung, "pcs"),
                isProdukJadi = true,
                itemId = menu.id
            )
        }
    return (bahanWarnings + produkWarnings).sortedBy { it.namaItem.lowercase(Locale.getDefault()) }
}

@Composable
fun NegativeStockWarningCard(
    items: List<NegativeStockWarningItem>,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    maxListHeightDp: Int? = null
) {
    if (items.isEmpty()) return

    Card(
        colors = CardDefaults.cardColors(containerColor = TerracottaContainer),
        border = BorderStroke(1.5.dp, TerracottaRed),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onActionClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onActionClick)
                } else {
                    Modifier
                }
            )
            .testTag("negative_stock_warning_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TerracottaRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Peringatan Selisih Offline",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (items.size == 1) {
                            "Peringatan Selisih Offline"
                        } else {
                            "Peringatan Selisih Offline (${items.size} Item)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TerracottaRed
                    )
                }

                if (onActionClick != null && !actionLabel.isNullOrBlank()) {
                    Surface(
                        onClick = onActionClick,
                        color = TerracottaRed,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("negative_stock_warning_action_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            val listModifier = if (maxListHeightDp != null && items.size > 2) {
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeightDp.dp)
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }

            Column(
                modifier = listModifier,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { warningItem ->
                    Surface(
                        color = CanvasWhite.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = warningItem.warningMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp,
                            color = InkDark,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("negative_stock_warning_text_${warningItem.key}")
                        )
                    }
                }
            }
        }
    }
}
