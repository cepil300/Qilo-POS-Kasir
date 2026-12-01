package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.components.NegativeStockWarningCard
import com.example.ui.viewmodel.BahanUiState
import com.example.ui.viewmodel.BahanViewModel
import com.example.ui.viewmodel.StokSubTab
import com.example.util.CurrencyFormatter
import kotlin.math.roundToLong

@Composable
fun BahanScreen(
    viewModel: BahanViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var restockTarget by remember { mutableStateOf<BahanBaku?>(null) }
    var editTarget by remember { mutableStateOf<BahanBaku?>(null) }
    var wasteTarget by remember { mutableStateOf<BahanBaku?>(null) }
    var deleteTarget by remember { mutableStateOf<BahanBaku?>(null) }
    var restockProdukTarget by remember { mutableStateOf<Menu?>(null) }
    var editProdukTarget by remember { mutableStateOf<Menu?>(null) }
    var wasteProdukTarget by remember { mutableStateOf<Menu?>(null) }
    var portraitShowForm by rememberSaveable { mutableStateOf(false) }
    var showOpnameDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

        if (isPortrait) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!uiState.isKaryawanMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { portraitShowForm = false },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!portraitShowForm) SageGreenContainer else CardSurfaceLight,
                                contentColor = if (!portraitShowForm) EmeraldDeep else EspressoDark
                            ),
                            border = BorderStroke(1.dp, if (!portraitShowForm) SageGreen else OutlineWarm),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text("Daftar Stok", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { portraitShowForm = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (portraitShowForm) SageGreenContainer else CardSurfaceLight,
                                contentColor = if (portraitShowForm) EmeraldDeep else EspressoDark
                            ),
                            border = BorderStroke(1.dp, if (portraitShowForm) SageGreen else OutlineWarm),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text("+ Input / Restock", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                if (!uiState.isKaryawanMode && portraitShowForm) {
                    BahanFormPanel(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    BahanInventoryListPanel(
                        uiState = uiState,
                        isPortrait = true,
                        onSubTabChange = viewModel::onSubTabChange,
                        onSearchChange = viewModel::onSearchQueryChange,
                        onToggleLowStock = viewModel::onToggleOnlyLowStock,
                        onQuickRestock = { restockTarget = it },
                        onEditBahan = { editTarget = it },
                        onQuickWaste = { wasteTarget = it },
                        onDelete = { deleteTarget = it },
                        onRestockProdukJadi = { restockProdukTarget = it },
                        onEditProdukJadi = { editProdukTarget = it },
                        onWasteProdukJadi = { wasteProdukTarget = it },
                        onOpenOpname = { showOpnameDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!uiState.isKaryawanMode) {
                    // KOLOM KIRI (40% lebar): Form Input & Restock Otomatis (Weighted Average Cost)
                    BahanFormPanel(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight()
                    )
                }

                // KOLOM KANAN: Daftar Inventori Bahan Baku & Stok Produk Jadi
                BahanInventoryListPanel(
                    uiState = uiState,
                    isPortrait = false,
                    onSubTabChange = viewModel::onSubTabChange,
                    onSearchChange = viewModel::onSearchQueryChange,
                    onToggleLowStock = viewModel::onToggleOnlyLowStock,
                    onQuickRestock = { restockTarget = it },
                    onEditBahan = { editTarget = it },
                    onQuickWaste = { wasteTarget = it },
                    onDelete = { deleteTarget = it },
                    onRestockProdukJadi = { restockProdukTarget = it },
                    onEditProdukJadi = { editProdukTarget = it },
                    onWasteProdukJadi = { wasteProdukTarget = it },
                    onOpenOpname = { showOpnameDialog = true },
                    modifier = Modifier
                        .weight(if (uiState.isKaryawanMode) 1f else 0.60f)
                        .fillMaxHeight()
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (!uiState.isKaryawanMode) {
        restockTarget?.let { bahan ->
            QuickRestockDialog(
                bahan = bahan,
                onDismiss = { restockTarget = null },
                onConfirm = { jumlah, totalHarga, batasMinimum ->
                    viewModel.quickRestock(bahan, jumlah, totalHarga, batasMinimum)
                    restockTarget = null
                }
            )
        }

        editTarget?.let { bahan ->
            EditBahanDialog(
                bahan = bahan,
                existingBahanList = uiState.allBahan,
                onDismiss = { editTarget = null },
                onConfirm = { nama, satuan, stok, modalPerSatuan, batasMinimum ->
                    viewModel.updateBahan(bahan, nama, satuan, stok, modalPerSatuan, batasMinimum)
                    editTarget = null
                }
            )
        }

        restockProdukTarget?.let { menu ->
            RestockProdukJadiDialog(
                menu = menu,
                onDismiss = { restockProdukTarget = null },
                onConfirm = { jumlahTambah, hargaBeliPerPcs, batasMinimum ->
                    viewModel.restockProdukJadi(menu, jumlahTambah, hargaBeliPerPcs, batasMinimum)
                    restockProdukTarget = null
                }
            )
        }

        editProdukTarget?.let { menu ->
            EditProdukJadiStokDialog(
                menu = menu,
                onDismiss = { editProdukTarget = null },
                onConfirm = { nama, stokBaru, hppBaru, batasMinimum ->
                    viewModel.updateProdukJadiStok(menu, nama, stokBaru, hppBaru, batasMinimum)
                    editProdukTarget = null
                }
            )
        }

        if (showOpnameDialog) {
            StockOpnameDialog(
                allBahan = uiState.allBahan,
                allProdukJadi = uiState.allProdukJadi,
                onDismiss = { showOpnameDialog = false },
                onConfirm = { bahanEntries, produkEntries ->
                    viewModel.submitStockOpnameMassal(bahanEntries, produkEntries)
                    showOpnameDialog = false
                }
            )
        }
    }

    wasteTarget?.let { bahan ->
        WasteStockOpnameDialog(
            bahan = bahan,
            isKaryawanMode = uiState.isKaryawanMode,
            onDismiss = { wasteTarget = null },
            onConfirm = { jumlahRusak, alasan ->
                viewModel.catatWaste(bahan, jumlahRusak, alasan)
                wasteTarget = null
            }
        )
    }

    wasteProdukTarget?.let { menu ->
        WasteProdukJadiDialog(
            menu = menu,
            isKaryawanMode = uiState.isKaryawanMode,
            onDismiss = { wasteProdukTarget = null },
            onConfirm = { jumlahRusak, alasan ->
                viewModel.catatWasteProdukJadi(menu, jumlahRusak, alasan)
                wasteProdukTarget = null
            }
        )
    }

    if (!uiState.isKaryawanMode) {
        deleteTarget?.let { bahan ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Hapus Bahan Baku?") },
                text = { Text("Bahan '${bahan.nama}' akan dihapus dari inventori (komposisi resep terkait juga akan terlepas).") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteBahan(bahan)
                            deleteTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                    ) { Text("Hapus") }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
                }
            )
        }
    }
}

@Composable
private fun BahanFormPanel(
    uiState: BahanUiState,
    viewModel: BahanViewModel,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CardSurfaceLight,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, OutlineWarm),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SubtleGrayBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Input / Restock Bahan Baku",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
                Text(
                    text = "Nama yang sama otomatis dihitung dengan Weighted Average Cost",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
            }

            HorizontalDivider(color = OutlineWarm)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.namaInput,
                    onValueChange = viewModel::onNamaChange,
                    label = { Text("Nama Bahan Baku") },
                    placeholder = { Text("Misal: Biji Kopi, Susu UHT, Gula Aren") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_name_input")
                )

                // Autocomplete Saran Nama Bahan yang Sudah Ada
                if (uiState.suggestions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Saran bahan terdaftar:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryMocha
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            uiState.suggestions.take(3).forEach { suggestion ->
                                Surface(
                                    modifier = Modifier.clickable { viewModel.onSelectSuggestion(suggestion) },
                                    color = CaramelContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, CaramelAccent.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = suggestion.nama,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EspressoDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Banner deteksi otomatis Restock
                uiState.matchedExisting?.let { existing ->
                    Surface(
                        color = AmberWarningContainer,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Mode Restock Otomatis (${existing.nama})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                            Text(
                                text = "Sisa: ${CurrencyFormatter.formatStok(existing.stok, existing.satuan)} • Modal lama: ${CurrencyFormatter.formatRupiah(existing.hargaModalPerSatuan)}/${existing.satuan}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryMocha
                            )
                        }
                    }
                }

                // Pilihan Satuan: GRAM / ML / KG / PCS
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Satuan:", style = MaterialTheme.typography.labelLarge, color = EspressoDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val unitOptions = listOf(
                            "gram" to "GRAM",
                            "ml" to "ML",
                            "kg" to "KG",
                            "pcs" to "PCS"
                        )
                        val isLockedByExisting = uiState.matchedExisting != null
                        unitOptions.forEach { (unitValue, unitLabel) ->
                            val selected = uiState.satuanInput.equals(unitValue, ignoreCase = true)
                            OutlinedButton(
                                onClick = { if (!isLockedByExisting) viewModel.onSatuanChange(unitValue) },
                                enabled = !isLockedByExisting || selected,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) SageGreenContainer else CardSurfaceLight,
                                    contentColor = if (selected) EmeraldDeep else EspressoDark
                                ),
                                border = BorderStroke(1.dp, if (selected) SageGreen else OutlineWarm),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("satuan_option_${unitValue}")
                            ) {
                                Text(
                                    text = unitLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.jumlahStokInput,
                    onValueChange = viewModel::onJumlahStokChange,
                    label = { Text("Jumlah Stok (${uiState.satuanInput})") },
                    placeholder = {
                        Text(
                            when (uiState.satuanInput.lowercase()) {
                                "gram", "ml" -> "1000"
                                "kg" -> "5"
                                else -> "50"
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_qty_input")
                )

                OutlinedTextField(
                    value = uiState.totalHargaBeliInput,
                    onValueChange = viewModel::onTotalHargaBeliChange,
                    label = { Text("Total Harga Beli Stok (Rp)") },
                    placeholder = { Text("220000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_price_input")
                )

                OutlinedTextField(
                    value = uiState.batasMinimumInput,
                    onValueChange = viewModel::onBatasMinimumChange,
                    label = { Text("Batas Stok Menipis (${uiState.satuanInput})") },
                    placeholder = {
                        Text(
                            when (uiState.satuanInput.lowercase()) {
                                "gram", "ml" -> "200"
                                "kg" -> "1"
                                else -> "5"
                            }
                        )
                    },
                    supportingText = {
                        Text("Item otomatis masuk tab Menipis jika sisa stok ≤ angka ini")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_min_stock_input")
                )

                // Preview Weighted Average Cost
                if (uiState.jumlahParsed > 0.0 && uiState.totalHargaBeliInput.isNotBlank()) {
                    Surface(
                        color = SageGreenContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Simulasi Setelah Disimpan",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SageGreen
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Stok Akhir", style = MaterialTheme.typography.bodySmall, color = EspressoDark)
                                Text(
                                    text = CurrencyFormatter.formatStok(uiState.previewStokBaru, uiState.satuanInput),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = EspressoDark
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Harga Modal / ${uiState.satuanInput}", style = MaterialTheme.typography.bodySmall, color = EspressoDark)
                                Text(
                                    text = CurrencyFormatter.formatRupiah(uiState.previewModalBaru),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = SageGreen
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Batas Stok Menipis", style = MaterialTheme.typography.bodySmall, color = EspressoDark)
                                Text(
                                    text = CurrencyFormatter.formatStok(uiState.previewBatasMinimumBaru, uiState.satuanInput),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberWarning
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = OutlineWarm)

            Box(modifier = Modifier.padding(12.dp)) {
                Button(
                    onClick = viewModel::simpanAtauRestock,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_bahan_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.matchedExisting != null) "Restock Bahan Baku" else "Simpan Bahan Baru",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BahanInventoryListPanel(
    uiState: BahanUiState,
    isPortrait: Boolean,
    onSubTabChange: (StokSubTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleLowStock: (Boolean) -> Unit,
    onQuickRestock: (BahanBaku) -> Unit,
    onEditBahan: (BahanBaku) -> Unit,
    onQuickWaste: (BahanBaku) -> Unit,
    onDelete: (BahanBaku) -> Unit,
    onRestockProdukJadi: (Menu) -> Unit,
    onEditProdukJadi: (Menu) -> Unit,
    onWasteProdukJadi: (Menu) -> Unit,
    onOpenOpname: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isProdukJadiTab = uiState.activeSubTab == StokSubTab.PRODUK_JADI
    val lowStockCount = uiState.totalLowStockCount
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    val searchExpanded = showSearchBar || uiState.searchQuery.isNotEmpty()

    Surface(
        modifier = modifier,
        color = CardSurfaceLight,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, OutlineWarm)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Barisan chip sejajar: Bahan Baku, Produk Jadi, Menipis (gabungan) + ikon kaca pembesar di kanan
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SubtleGrayBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StokSubTab.entries.forEach { tab ->
                            val selected = !uiState.onlyLowStock && uiState.activeSubTab == tab
                            val count = if (tab == StokSubTab.BAHAN_BAKU) uiState.allBahan.size else uiState.allProdukJadi.size
                            Surface(
                                color = if (selected) SageGreenContainer else CardSurfaceLight,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SageGreen.copy(alpha = 0.55f) else OutlineWarm
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSubTabChange(tab) }
                                    .testTag("stok_tab_${tab.name}")
                            ) {
                                Text(
                                    text = "${tab.label} ($count)",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) EmeraldDeep else EspressoDark,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }

                        VerticalDivider(
                            color = OutlineWarm,
                            modifier = Modifier.height(18.dp)
                        )

                        Surface(
                            color = if (uiState.onlyLowStock) TerracottaRed else CardSurfaceLight,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    uiState.onlyLowStock -> TerracottaRed
                                    lowStockCount > 0 -> TerracottaRed.copy(alpha = 0.45f)
                                    else -> OutlineWarm
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleLowStock(!uiState.onlyLowStock) }
                                .testTag("stok_filter_menipis")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                            ) {
                                if (lowStockCount > 0) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = if (uiState.onlyLowStock) Color.White else TerracottaRed,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = "Menipis ($lowStockCount)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (uiState.onlyLowStock) Color.White else EspressoDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (!uiState.isKaryawanMode) {
                            Surface(
                                color = CardSurfaceLight,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onOpenOpname)
                                    .testTag("stok_open_opname_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FactCheck,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Opname",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldDeep,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (searchExpanded) {
                                    onSearchChange("")
                                    showSearchBar = false
                                } else {
                                    showSearchBar = true
                                }
                            }
                            .testTag("stok_search_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = if (searchExpanded) SageGreenContainer else CardSurfaceLight,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (searchExpanded) SageGreen.copy(alpha = 0.45f) else OutlineWarm
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Cari Stok",
                                    tint = if (searchExpanded) EmeraldDeep else EspressoDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = searchExpanded) {
                    val searchPlaceholder = when {
                        uiState.onlyLowStock -> "Cari bahan baku atau produk jadi menipis..."
                        isProdukJadiTab -> "Cari nama produk jadi..."
                        else -> "Cari nama bahan baku..."
                    }
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari Stok") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    onSearchChange("")
                                    showSearchBar = false
                                }
                            ) {
                                Icon(Icons.Filled.Clear, contentDescription = "Tutup Pencarian")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = stokDialogFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stok_search_input")
                    )
                }
            }

            HorizontalDivider(color = OutlineWarm)

            if (uiState.isKaryawanMode) {
                Surface(
                    color = AmberWarningContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mode Karyawan • Hanya pantau sisa stok & catat stok rusak/terbuang (Waste).",
                        style = MaterialTheme.typography.labelMedium,
                        color = EspressoDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                HorizontalDivider(color = OutlineWarm)
            }

            if (uiState.negativeStockWarnings.isNotEmpty()) {
                NegativeStockWarningCard(
                    items = uiState.negativeStockWarnings,
                    actionLabel = if (!uiState.isKaryawanMode) "Opname" else null,
                    onActionClick = if (!uiState.isKaryawanMode) onOpenOpname else null,
                    maxListHeightDp = 160,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = OutlineWarm)
            }

            if (uiState.onlyLowStock) {
                if (uiState.filteredBahan.isEmpty() && uiState.filteredProdukJadi.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null, tint = TextSecondaryMocha, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) {
                                    "Tidak ada stok menipis yang cocok."
                                } else {
                                    "Tidak ada bahan baku atau produk jadi yang menipis saat ini."
                                },
                                color = TextSecondaryMocha
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (uiState.filteredBahan.isNotEmpty()) {
                            item(key = "header_low_bahan") {
                                Text(
                                    text = "Bahan Baku (${uiState.filteredBahan.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TerracottaRed,
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                                )
                            }
                            items(uiState.filteredBahan, key = { "bahan_${it.id}" }) { bahan ->
                                BahanInventoryRowCard(
                                    bahan = bahan,
                                    isPortrait = isPortrait,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    onRestock = { onQuickRestock(bahan) },
                                    onEdit = { onEditBahan(bahan) },
                                    onWaste = { onQuickWaste(bahan) },
                                    onDelete = { onDelete(bahan) }
                                )
                            }
                        }
                        if (uiState.filteredProdukJadi.isNotEmpty()) {
                            item(key = "header_low_produk_jadi") {
                                Text(
                                    text = "Produk Jadi (${uiState.filteredProdukJadi.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TerracottaRed,
                                    modifier = Modifier.padding(
                                        start = 2.dp,
                                        end = 2.dp,
                                        top = if (uiState.filteredBahan.isNotEmpty()) 8.dp else 2.dp,
                                        bottom = 2.dp
                                    )
                                )
                            }
                            items(uiState.filteredProdukJadi, key = { "produk_${it.id}" }) { menu ->
                                ProdukJadiInventoryRowCard(
                                    menu = menu,
                                    isPortrait = isPortrait,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    onRestock = { onRestockProdukJadi(menu) },
                                    onEdit = { onEditProdukJadi(menu) },
                                    onWaste = { onWasteProdukJadi(menu) }
                                )
                            }
                        }
                    }
                }
            } else if (isProdukJadiTab) {
                if (uiState.filteredProdukJadi.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null, tint = TextSecondaryMocha, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiState.allProdukJadi.isEmpty()) {
                                    "Belum ada Produk Jadi. Tambahkan di tab Menu > Produk Jadi (Tanpa Racikan)."
                                } else {
                                    "Tidak ada produk jadi yang cocok."
                                },
                                color = TextSecondaryMocha
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.filteredProdukJadi, key = { it.id }) { menu ->
                            ProdukJadiInventoryRowCard(
                                menu = menu,
                                isPortrait = isPortrait,
                                isKaryawanMode = uiState.isKaryawanMode,
                                onRestock = { onRestockProdukJadi(menu) },
                                onEdit = { onEditProdukJadi(menu) },
                                onWaste = { onWasteProdukJadi(menu) }
                            )
                        }
                    }
                }
            } else {
                if (uiState.filteredBahan.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null, tint = TextSecondaryMocha, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tidak ada bahan baku yang cocok.",
                                color = TextSecondaryMocha
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.filteredBahan, key = { it.id }) { bahan ->
                            BahanInventoryRowCard(
                                bahan = bahan,
                                isPortrait = isPortrait,
                                isKaryawanMode = uiState.isKaryawanMode,
                                onRestock = { onQuickRestock(bahan) },
                                onEdit = { onEditBahan(bahan) },
                                onWaste = { onQuickWaste(bahan) },
                                onDelete = { onDelete(bahan) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BahanInventoryRowCard(
    bahan: BahanBaku,
    isPortrait: Boolean,
    isKaryawanMode: Boolean,
    onRestock: () -> Unit,
    onEdit: () -> Unit,
    onWaste: () -> Unit,
    onDelete: () -> Unit
) {
    val isLow = bahan.stok <= bahan.batasMinimum + 1e-6
    val isOut = bahan.stok <= 0.0
    val assetValue = (bahan.stok * bahan.hargaModalPerSatuan).roundToLong()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isLow) TerracottaContainer.copy(alpha = 0.45f) else SubtleGrayBg
        ),
        border = BorderStroke(1.dp, if (isLow) TerracottaRed.copy(alpha = 0.5f) else OutlineWarm),
        shape = MaterialTheme.shapes.medium
    ) {
        if (isPortrait) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BahanInventoryInfoBlock(
                    bahan = bahan,
                    isLow = isLow,
                    isOut = isOut,
                    assetValue = assetValue,
                    showCostInfo = !isKaryawanMode
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isKaryawanMode) {
                        Button(
                            onClick = onRestock,
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Restock", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restock", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onWaste,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                        border = BorderStroke(1.dp, AmberWarning),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("waste_button_${bahan.id}")
                    ) {
                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Rusak / Waste", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isKaryawanMode) "Catat Waste" else "Waste",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    if (!isKaryawanMode) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_bahan_${bahan.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit bahan", tint = EmeraldDeep)
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_bahan_${bahan.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus bahan", tint = TerracottaRed)
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    BahanInventoryInfoBlock(
                        bahan = bahan,
                        isLow = isLow,
                        isOut = isOut,
                        assetValue = assetValue,
                        showCostInfo = !isKaryawanMode
                    )
                }

                // Tombol Aksi Cepat (Restock, Edit & Hapus disembunyikan saat Mode Karyawan)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!isKaryawanMode) {
                        Button(
                            onClick = onRestock,
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Restock", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restock", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedButton(
                        onClick = onWaste,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                        border = BorderStroke(1.dp, AmberWarning),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("waste_button_${bahan.id}")
                    ) {
                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Rusak / Waste", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isKaryawanMode) "Catat Waste" else "Waste",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (!isKaryawanMode) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_bahan_${bahan.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit bahan", tint = EmeraldDeep)
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_bahan_${bahan.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus bahan", tint = TerracottaRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProdukJadiInventoryRowCard(
    menu: Menu,
    isPortrait: Boolean,
    isKaryawanMode: Boolean,
    onRestock: () -> Unit,
    onEdit: () -> Unit,
    onWaste: () -> Unit
) {
    val isLow = menu.stokLangsung <= menu.stokMinimumLangsung + 1e-6
    val isOut = menu.stokLangsung <= 0.0
    val assetValue = (menu.stokLangsung * menu.hppLangsung).roundToLong()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isLow) TerracottaContainer.copy(alpha = 0.45f) else SubtleGrayBg
        ),
        border = BorderStroke(1.dp, if (isLow) TerracottaRed.copy(alpha = 0.5f) else OutlineWarm),
        shape = MaterialTheme.shapes.medium
    ) {
        if (isPortrait) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProdukJadiInventoryInfoBlock(
                    menu = menu,
                    isLow = isLow,
                    isOut = isOut,
                    assetValue = assetValue,
                    showCostInfo = !isKaryawanMode
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isKaryawanMode) {
                        Button(
                            onClick = onRestock,
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("stok_restock_produk_${menu.id}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Restock", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restock", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onWaste,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                        border = BorderStroke(1.dp, AmberWarning),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("stok_waste_produk_${menu.id}")
                    ) {
                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Rusak / Waste", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isKaryawanMode) "Catat Waste" else "Waste",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    if (!isKaryawanMode) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stok_edit_produk_${menu.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit stok produk jadi", tint = EmeraldDeep)
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ProdukJadiInventoryInfoBlock(
                        menu = menu,
                        isLow = isLow,
                        isOut = isOut,
                        assetValue = assetValue,
                        showCostInfo = !isKaryawanMode
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!isKaryawanMode) {
                        Button(
                            onClick = onRestock,
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("stok_restock_produk_${menu.id}")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Restock", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restock", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedButton(
                        onClick = onWaste,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                        border = BorderStroke(1.dp, AmberWarning),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("stok_waste_produk_${menu.id}")
                    ) {
                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Rusak / Waste", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isKaryawanMode) "Catat Waste" else "Waste",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (!isKaryawanMode) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stok_edit_produk_${menu.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit stok produk jadi", tint = EmeraldDeep)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BahanInventoryInfoBlock(
    bahan: BahanBaku,
    isLow: Boolean,
    isOut: Boolean,
    assetValue: Long,
    showCostInfo: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = bahan.nama,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EspressoDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (isLow) {
                val isNegative = bahan.stok < -1e-6
                Surface(
                    color = TerracottaRed,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = when {
                            isNegative -> "STOK MINUS"
                            isOut -> "HABIS"
                            else -> "STOK MENIPIS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                Text("Sisa Stok", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                Text(
                    text = CurrencyFormatter.formatStok(bahan.stok, bahan.satuan),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isLow) TerracottaRed else EspressoDark
                )
            }
            Column {
                Text("Batas Menipis", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                Text(
                    text = CurrencyFormatter.formatStok(bahan.batasMinimum, bahan.satuan),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (isLow) TerracottaRed else AmberWarning
                )
            }
            if (showCostInfo) {
                Column {
                    Text("Modal / ${bahan.satuan}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                    Text(
                        text = CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TextSecondaryMocha
                    )
                }
                Column {
                    Text("Nilai Aset", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                    Text(
                        text = CurrencyFormatter.formatRupiah(assetValue),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = CaramelAccent
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProdukJadiInventoryInfoBlock(
    menu: Menu,
    isLow: Boolean,
    isOut: Boolean,
    assetValue: Long,
    showCostInfo: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = menu.nama,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EspressoDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Surface(
                color = CaramelContainer,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = menu.kategori,
                    style = MaterialTheme.typography.labelSmall,
                    color = EspressoDark,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (isLow) {
                val isNegative = menu.stokLangsung < -1e-6
                Surface(
                    color = TerracottaRed,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = when {
                            isNegative -> "STOK MINUS"
                            isOut -> "HABIS"
                            else -> "STOK MENIPIS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                Text("Sisa Stok", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                Text(
                    text = CurrencyFormatter.formatStok(menu.stokLangsung, "pcs"),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isLow) TerracottaRed else EspressoDark
                )
            }
            Column {
                Text("Batas Menipis", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                Text(
                    text = CurrencyFormatter.formatStok(menu.stokMinimumLangsung, "pcs"),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (isLow) TerracottaRed else AmberWarning
                )
            }
            if (showCostInfo) {
                Column {
                    Text("Modal / pcs", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                    Text(
                        text = CurrencyFormatter.formatRupiah(menu.hppLangsung),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TextSecondaryMocha
                    )
                }
                Column {
                    Text("Nilai Aset", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
                    Text(
                        text = CurrencyFormatter.formatRupiah(assetValue),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = CaramelAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickRestockDialog(
    bahan: BahanBaku,
    onDismiss: () -> Unit,
    onConfirm: (Double, Double, Double?) -> Unit
) {
    var qtyText by remember(bahan.id) { mutableStateOf("") }
    var totalPriceText by remember(bahan.id) { mutableStateOf("") }
    var batasMinText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.batasMinimum)) }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val totalHarga = totalPriceText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
    val batasMinVal = batasMinText.toDoubleOrNull()?.coerceAtLeast(0.0)
    val newStok = bahan.stok + qty
    val stokLamaPositif = bahan.stok.coerceAtLeast(0.0)
    val totalBasis = stokLamaPositif + qty
    val newModal = if (qty > 0.0 && totalBasis > 0.0) {
        ((stokLamaPositif * bahan.hargaModalPerSatuan) + totalHarga) / totalBasis
    } else bahan.hargaModalPerSatuan

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restock: ${bahan.nama}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stok saat ini: ${CurrencyFormatter.formatStok(bahan.stok, bahan.satuan)} • Modal: ${CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan)}/${bahan.satuan}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Jumlah Tambahan (${bahan.satuan})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalPriceText,
                    onValueChange = { totalPriceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Total Harga Beli Baru (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = batasMinText,
                    onValueChange = { batasMinText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Batas Stok Menipis (${bahan.satuan})") },
                    supportingText = { Text("Masuk tab Menipis jika sisa stok ≤ angka ini") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_bahan_min_stock")
                )
                if (qty > 0.0 && totalPriceText.isNotBlank()) {
                    Surface(color = SageGreenContainer, shape = MaterialTheme.shapes.small) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Stok baru: ${CurrencyFormatter.formatStok(newStok, bahan.satuan)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                            Text(
                                text = "Rata-rata modal baru: ${CurrencyFormatter.formatRupiah(newModal)}/${bahan.satuan}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SageGreen
                            )
                            Text(
                                text = "Batas stok menipis: ${CurrencyFormatter.formatStok(batasMinVal ?: bahan.batasMinimum, bahan.satuan)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(qty, totalHarga, batasMinVal) },
                enabled = qty > 0.0 && totalPriceText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen)
            ) {
                Text("Simpan Restock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WasteStockOpnameDialog(
    bahan: BahanBaku,
    isKaryawanMode: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var qtyText by remember { mutableStateOf("") }
    var selectedReason by remember { mutableStateOf("Tumpah") }
    var customReason by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val estimasiRugi = (qty * bahan.hargaModalPerSatuan).roundToLong()
    val validQty = qty > 0.0 && qty <= bahan.stok
    val finalReason = if (selectedReason == "Lainnya") customReason.ifBlank { "Lainnya" } else selectedReason

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Waste / Rusak: ${bahan.nama}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isKaryawanMode) {
                        "Mengurangi stok akibat basi/tumpah/salah buat. Sisa stok: ${CurrencyFormatter.formatStok(bahan.stok, bahan.satuan)}"
                    } else {
                        "Mengurangi stok akibat basi/tumpah/salah buat (tidak masuk omzet penjualan, tercatat di HPP Waste). Sisa stok: ${CurrencyFormatter.formatStok(bahan.stok, bahan.satuan)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Jumlah Rusak / Terbuang (${bahan.satuan})") },
                    isError = qty > bahan.stok,
                    supportingText = if (qty > bahan.stok) {
                        { Text("Melebihi sisa stok saat ini!") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Alasan:", style = MaterialTheme.typography.labelLarge, color = EspressoDark)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Tumpah", "Basi", "Salah Buat", "Lainnya").forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) }
                        )
                    }
                }
                if (selectedReason == "Lainnya") {
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it },
                        label = { Text("Keterangan alasan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (validQty && !isKaryawanMode) {
                    Surface(color = TerracottaContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = "Estimasi nilai kerugian HPP: ${CurrencyFormatter.formatRupiah(estimasiRugi)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TerracottaRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(qty, finalReason) },
                enabled = validQty,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
            ) {
                Text("Kurangi Stok")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
internal fun RestockProdukJadiDialog(
    menu: Menu,
    onDismiss: () -> Unit,
    onConfirm: (Double, Long, Double?) -> Unit
) {
    var qtyText by remember(menu.id) { mutableStateOf("") }
    var buyPricePerPcsText by remember(menu.id) { mutableStateOf(menu.hppLangsung.toString()) }
    var batasMinText by remember(menu.id) { mutableStateOf(formatQtyInput(menu.stokMinimumLangsung)) }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val buyPricePerPcs = buyPricePerPcsText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val batasMinVal = batasMinText.toDoubleOrNull()?.coerceAtLeast(0.0)
    val newStok = menu.stokLangsung + qty
    val stokLamaPositif = menu.stokLangsung.coerceAtLeast(0.0)
    val totalBasis = stokLamaPositif + qty
    val newHppAvg = if (qty > 0.0 && totalBasis > 0.0) {
        val nilaiLama = stokLamaPositif * menu.hppLangsung.coerceAtLeast(0L).toDouble()
        val nilaiBaru = qty * buyPricePerPcs.toDouble()
        ((nilaiLama + nilaiBaru) / totalBasis).roundToLong()
    } else {
        menu.hppLangsung
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restock Produk Jadi: ${menu.nama}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stok saat ini: ${CurrencyFormatter.formatStok(menu.stokLangsung, "pcs")} • Modal saat ini: ${CurrencyFormatter.formatRupiah(menu.hppLangsung)}/pcs",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Jumlah Tambahan (pcs)") },
                    placeholder = { Text("12") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_produk_qty")
                )
                OutlinedTextField(
                    value = buyPricePerPcsText,
                    onValueChange = { buyPricePerPcsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Harga Beli Baru per Pcs (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_produk_price")
                )
                OutlinedTextField(
                    value = batasMinText,
                    onValueChange = { batasMinText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Batas Stok Menipis (pcs)") },
                    supportingText = { Text("Masuk tab Menipis jika sisa stok ≤ angka ini") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_produk_min_stock")
                )
                if (qty > 0.0 && buyPricePerPcsText.isNotBlank()) {
                    Surface(color = SageGreenContainer, shape = MaterialTheme.shapes.small) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Stok baru: ${CurrencyFormatter.formatStok(newStok, "pcs")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                            Text(
                                text = "Rata-rata modal baru: ${CurrencyFormatter.formatRupiah(newHppAvg)}/pcs",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SageGreen
                            )
                            Text(
                                text = "Batas stok menipis: ${CurrencyFormatter.formatStok(batasMinVal ?: menu.stokMinimumLangsung, "pcs")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(qty, buyPricePerPcs, batasMinVal) },
                enabled = qty > 0.0 && buyPricePerPcsText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                modifier = Modifier.testTag("dialog_restock_produk_confirm")
            ) {
                Text("Simpan Restock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WasteProdukJadiDialog(
    menu: Menu,
    isKaryawanMode: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var qtyText by remember(menu.id) { mutableStateOf("") }
    var selectedReason by remember { mutableStateOf("Kedaluwarsa") }
    var customReason by remember { mutableStateOf("") }

    val qty = qtyText.toDoubleOrNull() ?: 0.0
    val estimasiRugi = (qty * menu.hppLangsung.coerceAtLeast(0L)).roundToLong()
    val validQty = qty > 0.0 && qty <= menu.stokLangsung + 1e-6
    val finalReason = if (selectedReason == "Lainnya") customReason.ifBlank { "Lainnya" } else selectedReason

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Waste Produk: ${menu.nama}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isKaryawanMode) {
                        "Mengurangi stok barang rusak/kedaluwarsa. Sisa stok: ${CurrencyFormatter.formatStok(menu.stokLangsung, "pcs")}"
                    } else {
                        "Mengurangi stok barang rusak/kedaluwarsa (tercatat di HPP Waste). Sisa stok: ${CurrencyFormatter.formatStok(menu.stokLangsung, "pcs")}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Jumlah Rusak / Kedaluwarsa (pcs)") },
                    isError = qty > menu.stokLangsung + 1e-6,
                    supportingText = if (qty > menu.stokLangsung + 1e-6) {
                        { Text("Melebihi sisa stok saat ini!") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_waste_produk_qty")
                )

                Text("Alasan:", style = MaterialTheme.typography.labelLarge, color = EspressoDark)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Kedaluwarsa", "Kemasan Rusak", "Hilang", "Lainnya").forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) }
                        )
                    }
                }
                if (selectedReason == "Lainnya") {
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it },
                        label = { Text("Keterangan alasan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (validQty && !isKaryawanMode) {
                    Surface(color = TerracottaContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = "Estimasi nilai kerugian HPP: ${CurrencyFormatter.formatRupiah(estimasiRugi)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TerracottaRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(qty, finalReason) },
                enabled = validQty,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                modifier = Modifier.testTag("dialog_waste_produk_confirm")
            ) {
                Text("Kurangi Stok")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

private fun formatQtyInput(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

@Composable
private fun stokDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = InkMuted.copy(alpha = 0.45f),
    focusedContainerColor = CanvasWhite,
    unfocusedContainerColor = SubtleGrayBg,
    errorContainerColor = SubtleGrayBg,
    focusedLabelColor = EmeraldPrimary,
    unfocusedLabelColor = TextSecondaryMocha
)

@Composable
private fun EditBahanDialog(
    bahan: BahanBaku,
    existingBahanList: List<BahanBaku>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Double, Double) -> Unit
) {
    var namaText by remember(bahan.id) { mutableStateOf(bahan.nama) }
    var satuanSelected by remember(bahan.id) { mutableStateOf(bahan.satuan) }
    var stokText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.stok)) }
    var modalText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.hargaModalPerSatuan)) }
    var batasMinText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.batasMinimum)) }

    val cleanNama = namaText.trim()
    val isDuplicate = cleanNama.isNotEmpty() && existingBahanList.any {
        it.id != bahan.id && it.nama.trim().equals(cleanNama, ignoreCase = true)
    }
    val stokVal = stokText.toDoubleOrNull()
    val modalVal = modalText.toDoubleOrNull()
    val batasMinVal = batasMinText.toDoubleOrNull()
    val canSave = cleanNama.isNotBlank() &&
        !isDuplicate &&
        stokVal != null && !stokVal.isNaN() && !stokVal.isInfinite() &&
        modalVal != null && modalVal >= 0.0 &&
        batasMinVal != null && batasMinVal >= 0.0
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceLight,
        title = { Text("Edit Bahan Baku") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = namaText,
                    onValueChange = { namaText = it },
                    label = { Text("Nama Bahan Baku") },
                    isError = isDuplicate,
                    supportingText = if (isDuplicate) {
                        { Text("Nama bahan sudah digunakan") }
                    } else null,
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_bahan_nama")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Satuan:", style = MaterialTheme.typography.labelLarge, color = EspressoDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "gram" to "GRAM",
                            "ml" to "ML",
                            "kg" to "KG",
                            "pcs" to "PCS"
                        ).forEach { (unitValue, unitLabel) ->
                            val selected = satuanSelected.equals(unitValue, ignoreCase = true)
                            OutlinedButton(
                                onClick = { satuanSelected = unitValue },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) SageGreenContainer else CardSurfaceLight,
                                    contentColor = if (selected) EmeraldDeep else EspressoDark
                                ),
                                border = BorderStroke(1.dp, if (selected) SageGreen else InkMuted.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Text(
                                    text = unitLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = stokText,
                    onValueChange = { stokText = filterSignedDecimalInput(it) },
                    label = { Text("Sisa Stok ($satuanSelected)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_bahan_stok")
                )

                OutlinedTextField(
                    value = modalText,
                    onValueChange = { modalText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Modal per $satuanSelected (Rp)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_bahan_modal")
                )

                OutlinedTextField(
                    value = batasMinText,
                    onValueChange = { batasMinText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Batas Stok Menipis ($satuanSelected)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_bahan_min")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (stokVal != null && modalVal != null && batasMinVal != null) {
                        onConfirm(cleanNama, satuanSelected, stokVal, modalVal, batasMinVal)
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                modifier = Modifier.testTag("dialog_edit_bahan_confirm")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun EditProdukJadiStokDialog(
    menu: Menu,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Long, Double) -> Unit
) {
    var namaText by remember(menu.id) { mutableStateOf(menu.nama) }
    var stokText by remember(menu.id) { mutableStateOf(formatQtyInput(menu.stokLangsung)) }
    var hppText by remember(menu.id) { mutableStateOf(menu.hppLangsung.toString()) }
    var batasMinText by remember(menu.id) { mutableStateOf(formatQtyInput(menu.stokMinimumLangsung)) }

    val cleanNama = namaText.trim()
    val stokVal = stokText.toDoubleOrNull()
    val hppVal = hppText.filter { it.isDigit() }.toLongOrNull()
    val batasMinVal = batasMinText.toDoubleOrNull()
    val canSave = cleanNama.isNotBlank() &&
        stokVal != null && !stokVal.isNaN() && !stokVal.isInfinite() &&
        hppVal != null && hppVal >= 0L &&
        batasMinVal != null && batasMinVal >= 0.0
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceLight,
        title = { Text("Edit Stok Produk Jadi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = namaText,
                    onValueChange = { namaText = it },
                    label = { Text("Nama Produk") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_produk_nama")
                )
                OutlinedTextField(
                    value = stokText,
                    onValueChange = { stokText = filterSignedDecimalInput(it) },
                    label = { Text("Sisa Stok (pcs)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_produk_stok")
                )
                OutlinedTextField(
                    value = hppText,
                    onValueChange = { hppText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Modal / HPP per Pcs (Rp)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_produk_hpp")
                )
                OutlinedTextField(
                    value = batasMinText,
                    onValueChange = { batasMinText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Batas Stok Menipis (pcs)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_edit_produk_min")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (stokVal != null && hppVal != null && batasMinVal != null) {
                        onConfirm(cleanNama, stokVal, hppVal, batasMinVal)
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                modifier = Modifier.testTag("dialog_edit_produk_confirm")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

private fun filterSignedDecimalInput(input: String): String {
    return buildString {
        input.forEachIndexed { index, ch ->
            if (ch.isDigit() || ch == '.' || (ch == '-' && index == 0)) {
                append(ch)
            }
        }
    }
}
