package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MintContainer
import com.example.ui.theme.NeutralChipSurface
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.util.CurrencyFormatter
import kotlin.math.abs

private enum class OpnameTab(val label: String) {
    BAHAN("Bahan Baku"),
    PRODUK("Produk Jadi")
}

@Composable
fun StockOpnameDialog(
    allBahan: List<BahanBaku>,
    allProdukJadi: List<Menu>,
    onDismiss: () -> Unit,
    onConfirm: (bahanEntries: Map<Long, Double>, produkEntries: Map<Long, Double>) -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(OpnameTab.BAHAN) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val bahanInputs = remember(allBahan) { mutableStateMapOf<Long, String>() }
    val produkInputs = remember(allProdukJadi) { mutableStateMapOf<Long, String>() }

    val modifiedBahan = remember(allBahan, bahanInputs.toMap()) {
        buildMap<Long, Double> {
            allBahan.forEach { b ->
                val raw = bahanInputs[b.id] ?: return@forEach
                val parsed = raw.toDoubleOrNull() ?: return@forEach
                if (parsed >= 0.0 && abs(parsed - b.stok) > 1e-6) {
                    put(b.id, parsed)
                }
            }
        }
    }

    val modifiedProduk = remember(allProdukJadi, produkInputs.toMap()) {
        buildMap<Long, Double> {
            allProdukJadi.forEach { m ->
                val raw = produkInputs[m.id] ?: return@forEach
                val parsed = raw.toDoubleOrNull() ?: return@forEach
                if (parsed >= 0.0 && abs(parsed - m.stokLangsung) > 1e-6) {
                    put(m.id, parsed)
                }
            }
        }
    }

    val hasInvalidInput = bahanInputs.values.any { it.isNotBlank() && (it.toDoubleOrNull()?.let { v -> v < 0.0 } ?: true) } ||
        produkInputs.values.any { it.isNotBlank() && (it.toDoubleOrNull()?.let { v -> v < 0.0 } ?: true) }

    val totalModified = modifiedBahan.size + modifiedProduk.size

    val filteredBahan = remember(allBahan, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allBahan else allBahan.filter { it.nama.lowercase().contains(q) }
    }
    val filteredProduk = remember(allProdukJadi, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allProdukJadi else allProdukJadi.filter { it.nama.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val safeHeight = maxHeight.coerceAtLeast(1.dp)
            val maxDialogHeight = (safeHeight * 0.90f).coerceIn(
                360.dp.coerceAtMost(safeHeight),
                680.dp.coerceAtLeast(360.dp.coerceAtMost(safeHeight))
            )
            val minDialogHeight = maxDialogHeight.coerceAtMost(400.dp)
            val subtleDivider = InkDark.copy(alpha = 0.08f)
            val itemDivider = InkDark.copy(alpha = 0.06f)

            Surface(
                modifier = Modifier
                    .qiloDialogBounds(QiloResponsiveTokens.DialogExtraWideMaxWidth)
                    .heightIn(min = minDialogHeight, max = maxDialogHeight),
                shape = RoundedCornerShape(20.dp),
                color = CanvasWhite,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CanvasWhite)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MintContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FactCheck,
                                contentDescription = null,
                                tint = EmeraldDeep,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stock Opname Massal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            Text(
                                text = "Masukkan stok fisik aktual untuk penyesuaian massal",
                                fontSize = 12.sp,
                                color = InkMuted
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_opname_dialog")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup Stock Opname", tint = InkDark)
                        }
                    }

                    HorizontalDivider(color = subtleDivider)

                    // Sub-tabs + Search
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OpnameTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val count = if (tab == OpnameTab.BAHAN) allBahan.size else allProdukJadi.size
                                val editedInTab = if (tab == OpnameTab.BAHAN) modifiedBahan.size else modifiedProduk.size
                                Surface(
                                    onClick = { activeTab = tab },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("opname_tab_${tab.name}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (editedInTab > 0) {
                                                "${tab.label} ($count) • $editedInTab ubah"
                                            } else {
                                                "${tab.label} ($count)"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) EmeraldDeep else InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Cari item stok...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari", tint = InkMuted) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Hapus Pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f),
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
                                unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("opname_search_input")
                        )
                    }

                    HorizontalDivider(color = subtleDivider)

                    // List
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        if (activeTab == OpnameTab.BAHAN) {
                            if (filteredBahan.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Tidak ada bahan baku yang cocok.", color = InkMuted, fontSize = 13.sp)
                                    }
                                }
                            } else {
                                itemsIndexed(filteredBahan, key = { _, item -> item.id }) { index, bahan ->
                                    val rawText = bahanInputs[bahan.id] ?: formatOpnameQty(bahan.stok)
                                    OpnameItemRow(
                                        nama = bahan.nama,
                                        satuan = bahan.satuan,
                                        stokSistem = bahan.stok,
                                        fisikText = rawText,
                                        onFisikChange = { newText ->
                                            val clean = newText.filter { it.isDigit() || it == '.' }
                                            if (clean == formatOpnameQty(bahan.stok)) {
                                                bahanInputs.remove(bahan.id)
                                            } else {
                                                bahanInputs[bahan.id] = clean
                                            }
                                        },
                                        testTag = "opname_bahan_input_${bahan.id}"
                                    )
                                    if (index < filteredBahan.lastIndex) {
                                        HorizontalDivider(color = itemDivider)
                                    }
                                }
                            }
                        } else {
                            if (filteredProduk.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Tidak ada produk jadi yang cocok.", color = InkMuted, fontSize = 13.sp)
                                    }
                                }
                            } else {
                                itemsIndexed(filteredProduk, key = { _, item -> item.id }) { index, produk ->
                                    val rawText = produkInputs[produk.id] ?: formatOpnameQty(produk.stokLangsung)
                                    OpnameItemRow(
                                        nama = produk.nama,
                                        satuan = "pcs",
                                        stokSistem = produk.stokLangsung,
                                        fisikText = rawText,
                                        onFisikChange = { newText ->
                                            val clean = newText.filter { it.isDigit() || it == '.' }
                                            if (clean == formatOpnameQty(produk.stokLangsung)) {
                                                produkInputs.remove(produk.id)
                                            } else {
                                                produkInputs[produk.id] = clean
                                            }
                                        },
                                        testTag = "opname_produk_input_${produk.id}"
                                    )
                                    if (index < filteredProduk.lastIndex) {
                                        HorizontalDivider(color = itemDivider)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = subtleDivider)

                    // Footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CanvasWhite)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (totalModified > 0) "$totalModified item disesuaikan" else "Belum ada perubahan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (totalModified > 0) EmeraldDeep else InkMuted
                            )
                            if (hasInvalidInput) {
                                Text(
                                    text = "Periksa kolom yang kosong/tidak valid",
                                    fontSize = 11.sp,
                                    color = TerracottaRed
                                )
                            }
                        }
                        Button(
                            onClick = { onConfirm(modifiedBahan, modifiedProduk) },
                            enabled = totalModified > 0 && !hasInvalidInput,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_opname_button")
                        ) {
                            Text("Simpan Penyesuaian", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpnameItemRow(
    nama: String,
    satuan: String,
    stokSistem: Double,
    fisikText: String,
    onFisikChange: (String) -> Unit,
    testTag: String
) {
    val parsedFisik = fisikText.toDoubleOrNull()
    val isValid = parsedFisik != null && parsedFisik >= 0.0
    val delta = if (parsedFisik != null) parsedFisik - stokSistem else 0.0
    val hasDiff = isValid && abs(delta) > 1e-6

    val rowHighlight = when {
        !isValid -> TerracottaContainer.copy(alpha = 0.25f)
        hasDiff -> MintContainer.copy(alpha = 0.28f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(rowHighlight)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = nama,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val isNegativeSistem = stokSistem < -1e-6
            Text(
                text = "Sistem: ${CurrencyFormatter.formatStok(stokSistem, satuan)}",
                fontSize = 12.sp,
                fontWeight = if (isNegativeSistem) FontWeight.Bold else FontWeight.Normal,
                color = if (isNegativeSistem) TerracottaRed else InkMuted
            )

            val diffLabel = when {
                !isValid -> "Angka tidak valid"
                !hasDiff -> "Sesuai sistem"
                delta > 0 -> "+${CurrencyFormatter.formatStok(delta, satuan)}"
                else -> "-${CurrencyFormatter.formatStok(abs(delta), satuan)}"
            }
            val diffBg = when {
                !isValid -> TerracottaContainer
                !hasDiff -> NeutralChipSurface.copy(alpha = 0.65f)
                delta > 0 -> MintContainer
                else -> TerracottaContainer
            }
            val diffColor = when {
                !isValid -> TerracottaRed
                !hasDiff -> InkMuted
                delta > 0 -> EmeraldDeep
                else -> TerracottaRed
            }

            Surface(color = diffBg, shape = RoundedCornerShape(50)) {
                Text(
                    text = diffLabel,
                    fontSize = 11.sp,
                    fontWeight = if (hasDiff || !isValid) FontWeight.Bold else FontWeight.Medium,
                    color = diffColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        OutlinedTextField(
            value = fisikText,
            onValueChange = onFisikChange,
            label = { Text("Fisik ($satuan)", fontSize = 11.sp) },
            singleLine = true,
            isError = !isValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f),
                unfocusedBorderColor = Color.Transparent,
                errorBorderColor = TerracottaRed.copy(alpha = 0.65f),
                focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
                unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
                errorContainerColor = TerracottaContainer.copy(alpha = 0.3f)
            ),
            modifier = Modifier
                .width(126.dp)
                .testTag(testTag)
        )
    }
}

private fun formatOpnameQty(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
