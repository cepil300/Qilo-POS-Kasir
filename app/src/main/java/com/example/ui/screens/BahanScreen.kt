package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.BahanKategori
import com.example.data.local.entity.BahanSatuan
import com.example.data.local.entity.Menu
import com.example.ui.components.CenteredMaxWidthContainer
import com.example.ui.components.NegativeStockWarningCard
import com.example.ui.components.QiloCompactTextField
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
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

    var restockTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var wasteTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var restockProdukTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editProdukTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var wasteProdukTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var portraitShowForm by rememberSaveable { mutableStateOf(false) }
    var showOpnameDialog by rememberSaveable { mutableStateOf(false) }

    val restockTarget = remember(uiState.allBahan, restockTargetId) {
        restockTargetId?.let { id -> uiState.allBahan.firstOrNull { it.id == id } }
    }
    val editTarget = remember(uiState.allBahan, editTargetId) {
        editTargetId?.let { id -> uiState.allBahan.firstOrNull { it.id == id } }
    }
    val wasteTarget = remember(uiState.allBahan, wasteTargetId) {
        wasteTargetId?.let { id -> uiState.allBahan.firstOrNull { it.id == id } }
    }
    val deleteTarget = remember(uiState.allBahan, deleteTargetId) {
        deleteTargetId?.let { id -> uiState.allBahan.firstOrNull { it.id == id } }
    }
    val restockProdukTarget = remember(uiState.allProdukJadi, restockProdukTargetId) {
        restockProdukTargetId?.let { id -> uiState.allProdukJadi.firstOrNull { it.id == id } }
    }
    val editProdukTarget = remember(uiState.allProdukJadi, editProdukTargetId) {
        editProdukTargetId?.let { id -> uiState.allProdukJadi.firstOrNull { it.id == id } }
    }
    val wasteProdukTarget = remember(uiState.allProdukJadi, wasteProdukTargetId) {
        wasteProdukTargetId?.let { id -> uiState.allProdukJadi.firstOrNull { it.id == id } }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        if (!uiState.feedbackMessage.isNullOrBlank()) {
            viewModel.clearFeedback()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasWhite)
    ) {
        val isPortrait = qiloIsPortraitLayout(
            maxWidth.coerceAtLeast(1.dp),
            maxHeight.coerceAtLeast(1.dp)
        )

        if (isPortrait) {
            BackHandler(enabled = !uiState.isKaryawanMode && portraitShowForm) {
                portraitShowForm = false
            }

            Column(modifier = Modifier.fillMaxSize()) {
                StokEditorialHeader(
                    title = if (!uiState.isKaryawanMode && portraitShowForm) {
                        "Input Bahan"
                    } else {
                        "Inventori Stok"
                    },
                    subtitle = if (!uiState.isKaryawanMode && portraitShowForm) {
                        "Daftarkan master bahan baku baru untuk stok & resep"
                    } else {
                        "${uiState.allBahan.size} bahan baku • ${uiState.allProdukJadi.size} produk jadi"
                    },
                    isKaryawanMode = uiState.isKaryawanMode,
                    showPortraitToggle = !uiState.isKaryawanMode,
                    portraitShowForm = portraitShowForm,
                    onTogglePortraitForm = { portraitShowForm = it }
                )

                CenteredMaxWidthContainer(
                    modifier = Modifier.weight(1f),
                    maxWidth = QiloResponsiveTokens.MainContentMaxWidth
                ) {
                    if (!uiState.isKaryawanMode && portraitShowForm) {
                        BahanFormPanel(
                            uiState = uiState,
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        BahanInventoryListPanel(
                            uiState = uiState,
                            onSubTabChange = viewModel::onSubTabChange,
                            onSearchChange = viewModel::onSearchQueryChange,
                            onSelectKategoriFilter = viewModel::onSelectKategoriFilter,
                            onToggleLowStock = viewModel::onToggleOnlyLowStock,
                            onQuickRestock = { restockTargetId = it.id },
                            onEditBahan = { editTargetId = it.id },
                            onQuickWaste = { wasteTargetId = it.id },
                            onDelete = { deleteTargetId = it.id },
                            onRestockProdukJadi = { restockProdukTargetId = it.id },
                            onEditProdukJadi = { editProdukTargetId = it.id },
                            onWasteProdukJadi = { wasteProdukTargetId = it.id },
                            onOpenOpname = { showOpnameDialog = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                StokEditorialHeader(
                    title = "Inventori Stok",
                    subtitle = "${uiState.allBahan.size} bahan baku • ${uiState.allProdukJadi.size} produk jadi" +
                        if (uiState.totalLowStockCount > 0) " • ${uiState.totalLowStockCount} perlu perhatian" else "",
                    isKaryawanMode = uiState.isKaryawanMode,
                    showPortraitToggle = false,
                    portraitShowForm = false,
                    onTogglePortraitForm = {},
                    isCompact = true
                )

                CenteredMaxWidthContainer(
                    modifier = Modifier.weight(1f),
                    maxWidth = QiloResponsiveTokens.MainContentMaxWidth
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (!uiState.isKaryawanMode) {
                            BahanFormPanel(
                                uiState = uiState,
                                viewModel = viewModel,
                                isCompact = true,
                                modifier = Modifier
                                    .weight(0.40f)
                                    .fillMaxHeight()
                            )
                            VerticalDivider(
                                color = InkDark.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxHeight()
                            )
                        }

                        BahanInventoryListPanel(
                            uiState = uiState,
                            onSubTabChange = viewModel::onSubTabChange,
                            onSearchChange = viewModel::onSearchQueryChange,
                            onSelectKategoriFilter = viewModel::onSelectKategoriFilter,
                            onToggleLowStock = viewModel::onToggleOnlyLowStock,
                            onQuickRestock = { restockTargetId = it.id },
                            onEditBahan = { editTargetId = it.id },
                            onQuickWaste = { wasteTargetId = it.id },
                            onDelete = { deleteTargetId = it.id },
                            onRestockProdukJadi = { restockProdukTargetId = it.id },
                            onEditProdukJadi = { editProdukTargetId = it.id },
                            onWasteProdukJadi = { wasteProdukTargetId = it.id },
                            onOpenOpname = { showOpnameDialog = true },
                            isCompact = true,
                            modifier = Modifier
                                .weight(if (uiState.isKaryawanMode) 1f else 0.60f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }

    if (!uiState.isKaryawanMode) {
        restockTarget?.let { bahan ->
            QuickRestockDialog(
                bahan = bahan,
                onDismiss = { restockTargetId = null },
                onConfirm = { jumlahTambah, totalHarga, batasMinimum, pakaiKemasan, namaKemasan, isiPerKemasan, qtyKemasan ->
                    viewModel.quickRestock(
                        bahan = bahan,
                        jumlahTambah = jumlahTambah,
                        totalHargaBeli = totalHarga,
                        batasMinimum = batasMinimum,
                        pakaiKemasanInput = pakaiKemasan,
                        namaKemasanInput = namaKemasan,
                        isiPerKemasanInput = isiPerKemasan,
                        qtyKemasan = qtyKemasan
                    )
                    restockTargetId = null
                }
            )
        }

        editTarget?.let { bahan ->
            EditBahanDialog(
                bahan = bahan,
                existingBahanList = uiState.allBahan,
                onDismiss = { editTargetId = null },
                onConfirm = { nama, satuan, stok, modalPerSatuan, batasMinimum, pakaiKemasan, namaKemasan, isiPerKemasan, kategori ->
                    viewModel.updateBahan(
                        bahan = bahan,
                        nama = nama,
                        satuan = satuan,
                        stok = stok,
                        hargaModalPerSatuan = modalPerSatuan,
                        batasMinimum = batasMinimum,
                        pakaiKemasan = pakaiKemasan,
                        namaKemasan = namaKemasan,
                        isiPerKemasan = isiPerKemasan,
                        kategori = kategori
                    )
                    editTargetId = null
                }
            )
        }

        restockProdukTarget?.let { menu ->
            RestockProdukJadiDialog(
                menu = menu,
                onDismiss = { restockProdukTargetId = null },
                onConfirm = { jumlahTambah, hargaBeliPerPcs, batasMinimum ->
                    viewModel.restockProdukJadi(menu, jumlahTambah, hargaBeliPerPcs, batasMinimum)
                    restockProdukTargetId = null
                }
            )
        }

        editProdukTarget?.let { menu ->
            EditProdukJadiStokDialog(
                menu = menu,
                onDismiss = { editProdukTargetId = null },
                onConfirm = { nama, stokBaru, hppBaru, batasMinimum ->
                    viewModel.updateProdukJadiStok(menu, nama, stokBaru, hppBaru, batasMinimum)
                    editProdukTargetId = null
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
            onDismiss = { wasteTargetId = null },
            onConfirm = { jumlahRusak, alasan ->
                viewModel.catatWaste(bahan, jumlahRusak, alasan)
                wasteTargetId = null
            }
        )
    }

    wasteProdukTarget?.let { menu ->
        WasteProdukJadiDialog(
            menu = menu,
            isKaryawanMode = uiState.isKaryawanMode,
            onDismiss = { wasteProdukTargetId = null },
            onConfirm = { jumlahRusak, alasan ->
                viewModel.catatWasteProdukJadi(menu, jumlahRusak, alasan)
                wasteProdukTargetId = null
            }
        )
    }

    if (!uiState.isKaryawanMode) {
        deleteTarget?.let { bahan ->
            AlertDialog(
                onDismissRequest = { deleteTargetId = null },
                properties = QiloDialogProperties,
                modifier = Modifier.qiloDialogBounds(480.dp),
                containerColor = CanvasWhite,
                title = { Text("Hapus Bahan Baku?", fontWeight = FontWeight.Bold, color = InkDark) },
                text = {
                    Text(
                        "Bahan '${bahan.nama}' akan dihapus dari inventori (komposisi resep terkait juga akan terlepas).",
                        color = InkMuted
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteBahan(bahan)
                            deleteTargetId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                    ) { Text("Hapus", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTargetId = null }) {
                        Text("Batal", color = InkMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun StokEditorialHeader(
    title: String,
    subtitle: String,
    isKaryawanMode: Boolean,
    showPortraitToggle: Boolean,
    portraitShowForm: Boolean,
    onTogglePortraitForm: (Boolean) -> Unit,
    isCompact: Boolean = false
) {
    Surface(
        color = CanvasWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompact) 14.dp else 16.dp,
                        vertical = if (isCompact) 7.dp else 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isCompact && !showPortraitToggle) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• $subtitle",
                            fontSize = 11.5.sp,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showPortraitToggle && !isKaryawanMode) {
                    if (portraitShowForm) {
                        Surface(
                            onClick = { onTogglePortraitForm(false) },
                            shape = RoundedCornerShape(12.dp),
                            color = NeutralChipSurface.copy(alpha = 0.75f),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("stok_portrait_back_to_list_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali ke Daftar Stok",
                                    tint = InkDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Daftar Stok",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { onTogglePortraitForm(true) },
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("stok_portrait_input_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Input Bahan",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = InkDark.copy(alpha = 0.08f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BahanFormPanel(
    uiState: BahanUiState,
    viewModel: BahanViewModel,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp)
    val subtleDivider = InkDark.copy(alpha = 0.08f)
    val unitOptions = remember { BahanSatuan.OPTIONS }
    val activeSatuan = BahanSatuan.normalize(uiState.satuanInput)
    var satuanDropdownExpanded by rememberSaveable { mutableStateOf(false) }
    val duplicateExisting = uiState.duplicateExisting

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 14.dp else 16.dp,
                    vertical = if (isCompact) 10.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 30.dp else 38.dp)
                    .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                    .background(MintContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddBox,
                    contentDescription = null,
                    tint = EmeraldDeep,
                    modifier = Modifier.size(if (isCompact) 16.dp else 20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Input Bahan",
                    fontSize = if (isCompact) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Daftarkan bahan baku baru (restock via daftar stok)",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HorizontalDivider(color = subtleDivider)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(if (isCompact) 14.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                QiloCompactTextField(
                    value = uiState.namaInput,
                    onValueChange = viewModel::onNamaChange,
                    isCompact = isCompact,
                    label = { Text("Nama Bahan Baku") },
                    placeholder = { Text("Misal: Biji Kopi, Susu UHT") },
                    isError = duplicateExisting != null,
                    supportingText = duplicateExisting?.let { existing ->
                        {
                            Text(
                                text = "Bahan '${existing.nama}' sudah ada. Gunakan Restock atau Edit di daftar stok.",
                                color = TerracottaRed
                            )
                        }
                    },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bahan_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = satuanDropdownExpanded,
                    onExpandedChange = { satuanDropdownExpanded = it },
                    modifier = Modifier.width(if (isCompact) 114.dp else 136.dp)
                ) {
                    QiloCompactTextField(
                        value = activeSatuan,
                        onValueChange = {},
                        isCompact = isCompact,
                        readOnly = true,
                        singleLine = true,
                        label = {
                            Text(
                                text = "Satuan Dasar",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = satuanDropdownExpanded)
                        },
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("bahan_satuan_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = satuanDropdownExpanded,
                        onDismissRequest = { satuanDropdownExpanded = false },
                        containerColor = CanvasWhite
                    ) {
                        unitOptions.forEach { unitValue ->
                            val selected = activeSatuan.equals(unitValue, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = unitValue,
                                        fontSize = if (isCompact) 12.sp else 13.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) EmeraldDeep else InkDark
                                    )
                                },
                                onClick = {
                                    viewModel.onSatuanChange(unitValue)
                                    satuanDropdownExpanded = false
                                },
                                modifier = Modifier
                                    .background(if (selected) MintContainer.copy(alpha = 0.5f) else Color.Transparent)
                                    .testTag("satuan_option_${unitValue}")
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)) {
                Text(
                    text = "Kategori Bahan",
                    fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BahanKategori.OPTIONS.forEach { kat ->
                        val selected = BahanKategori.normalize(uiState.kategoriInput) == kat
                        Surface(
                            onClick = { viewModel.onKategoriInputChange(kat) },
                            color = if (selected) MintContainer else NeutralChipSurface.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = if (isCompact) 32.dp else 36.dp)
                                .testTag("bahan_kategori_option_${BahanKategori.testTagSuffix(kat)}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(
                                    horizontal = if (isCompact) 10.dp else 12.dp,
                                    vertical = if (isCompact) 6.dp else 8.dp
                                )
                            ) {
                                Text(
                                    text = kat,
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) EmeraldDeep else InkMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = { viewModel.onTogglePakaiKemasan(!uiState.pakaiKemasanInput) },
                color = if (uiState.pakaiKemasanInput) MintContainer.copy(alpha = 0.55f) else NeutralChipSurface.copy(alpha = 0.45f),
                shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompact) 10.dp else 12.dp,
                            vertical = if (isCompact) 6.dp else 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Beli per Kemasan (Botol / Pack / Dus)",
                            fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark
                        )
                        Text(
                            text = if (uiState.pakaiKemasanInput) {
                                "Aktif: input Qty kemasan, stok otomatis dikonversi ke ${uiState.satuanInput}"
                            } else {
                                "Nonaktif: input langsung dalam ${uiState.satuanInput} (bahan curah/timbangan)"
                            },
                            fontSize = if (isCompact) 10.5.sp else 11.sp,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = uiState.pakaiKemasanInput,
                        onCheckedChange = viewModel::onTogglePakaiKemasan,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CanvasWhite,
                            checkedTrackColor = EmeraldPrimary,
                            uncheckedThumbColor = InkMuted,
                            uncheckedTrackColor = CanvasWhite
                        ),
                        modifier = Modifier.testTag("bahan_pakai_kemasan_switch")
                    )
                }
            }

            if (uiState.pakaiKemasanInput) {
                val namaKemasanDisplay = uiState.namaKemasanInput.trim().ifBlank { "Kemasan" }
                QiloCompactTextField(
                    value = uiState.namaKemasanInput,
                    onValueChange = viewModel::onNamaKemasanChange,
                    isCompact = isCompact,
                    label = { Text("Nama Kemasan") },
                    placeholder = { Text("Botol / Pack") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_nama_kemasan_input")
                )
                QiloCompactTextField(
                    value = uiState.isiPerKemasanInput,
                    onValueChange = viewModel::onIsiPerKemasanChange,
                    isCompact = isCompact,
                    label = { Text("Isi / $namaKemasanDisplay ($activeSatuan)") },
                    placeholder = {
                        Text(
                            when (activeSatuan) {
                                BahanSatuan.ML, BahanSatuan.GRAM -> "1000"
                                BahanSatuan.KG, BahanSatuan.LITER -> "5"
                                else -> "12"
                            }
                        )
                    },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_isi_kemasan_input")
                )
                QiloCompactTextField(
                    value = uiState.qtyKemasanInput,
                    onValueChange = viewModel::onQtyKemasanChange,
                    isCompact = isCompact,
                    label = { Text("Qty Beli Awal ($namaKemasanDisplay)") },
                    placeholder = { Text("1") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_qty_kemasan_input")
                )
            } else {
                QiloCompactTextField(
                    value = uiState.jumlahStokInput,
                    onValueChange = viewModel::onJumlahStokChange,
                    isCompact = isCompact,
                    label = { Text("Stok Awal ($activeSatuan)") },
                    placeholder = {
                        Text(
                            when (activeSatuan) {
                                BahanSatuan.GRAM, BahanSatuan.ML -> "1000"
                                BahanSatuan.KG, BahanSatuan.LITER -> "5"
                                else -> "50"
                            }
                        )
                    },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_qty_input")
                )
            }

            QiloCompactTextField(
                value = uiState.totalHargaBeliInput,
                onValueChange = viewModel::onTotalHargaBeliChange,
                isCompact = isCompact,
                label = { Text("Total Harga Beli (Rp)") },
                placeholder = { Text("30000") },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bahan_price_input")
            )

            QiloCompactTextField(
                value = uiState.batasMinimumInput,
                onValueChange = viewModel::onBatasMinimumChange,
                isCompact = isCompact,
                label = { Text("Batas Stok Menipis ($activeSatuan)") },
                placeholder = {
                    Text(
                        when (activeSatuan) {
                            BahanSatuan.GRAM, BahanSatuan.ML -> "200"
                            BahanSatuan.KG, BahanSatuan.LITER -> "1"
                            else -> "5"
                        }
                    )
                },
                supportingText = {
                    Text("Masuk filter Menipis jika sisa stok ≤ angka ini")
                },
                singleLine = true,
                shape = fieldShape,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bahan_min_stock_input")
            )

            if (uiState.totalStokMasukParsed > 0.0 && uiState.totalHargaBeliInput.isNotBlank()) {
                Surface(
                    color = MintContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(if (isCompact) 10.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 5.dp)
                    ) {
                        Text(
                            text = "Simulasi Bahan Baru",
                            fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Stok Awal", fontSize = if (isCompact) 11.5.sp else 12.5.sp, color = InkDark)
                            Text(
                                text = CurrencyFormatter.formatStok(uiState.totalStokMasukParsed, uiState.satuanInput),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Modal / ${uiState.satuanInput}",
                                fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                color = InkDark
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(uiState.previewModalMasukPerSatuan),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Batas Stok Menipis", fontSize = if (isCompact) 11.5.sp else 12.5.sp, color = InkDark)
                            Text(
                                text = CurrencyFormatter.formatStok(uiState.previewBatasMinimumBaru, uiState.satuanInput),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = subtleDivider)

        Box(modifier = Modifier.padding(horizontal = if (isCompact) 12.dp else 16.dp, vertical = if (isCompact) 10.dp else 12.dp)) {
            Button(
                onClick = viewModel::simpanBahanBaru,
                enabled = duplicateExisting == null,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(if (isCompact) 10.dp else 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 40.dp else 50.dp)
                    .testTag("save_bahan_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(if (isCompact) 16.dp else 18.dp))
                Spacer(modifier = Modifier.width(if (isCompact) 6.dp else 8.dp))
                Text(
                    text = "Simpan Bahan Baru",
                    fontSize = if (isCompact) 13.sp else 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BahanInventoryListPanel(
    uiState: BahanUiState,
    onSubTabChange: (StokSubTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectKategoriFilter: (String) -> Unit,
    onToggleLowStock: (Boolean) -> Unit,
    onQuickRestock: (BahanBaku) -> Unit,
    onEditBahan: (BahanBaku) -> Unit,
    onQuickWaste: (BahanBaku) -> Unit,
    onDelete: (BahanBaku) -> Unit,
    onRestockProdukJadi: (Menu) -> Unit,
    onEditProdukJadi: (Menu) -> Unit,
    onWasteProdukJadi: (Menu) -> Unit,
    onOpenOpname: () -> Unit,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isProdukJadiTab = uiState.activeSubTab == StokSubTab.PRODUK_JADI
    val lowStockCount = uiState.totalLowStockCount
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    val searchExpanded = showSearchBar || uiState.searchQuery.isNotEmpty()
    val twoColThreshold = if (isCompact) 430.dp else 540.dp
    val listContentPadding = PaddingValues(
        horizontal = if (isCompact) 14.dp else 16.dp,
        vertical = if (isCompact) 6.dp else 8.dp
    )
    val subtleDivider = InkDark.copy(alpha = 0.08f)
    val itemDivider = InkDark.copy(alpha = 0.06f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasWhite)
    ) {
        // Qilo Underline Navigation Tabs (Bahan Baku vs Produk Jadi)
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCompact) 6.dp else 8.dp)
            ) {
                StokSubTab.entries.forEach { tab ->
                    val isSelected = !uiState.onlyLowStock && uiState.activeSubTab == tab
                    val count = if (tab == StokSubTab.BAHAN_BAKU) uiState.allBahan.size else uiState.allProdukJadi.size
                    val tabIcon = if (tab == StokSubTab.BAHAN_BAKU) {
                        Icons.Outlined.Inventory2
                    } else {
                        Icons.Outlined.ShoppingBag
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (isCompact) 36.dp else 48.dp)
                            .clickable { onSubTabChange(tab) }
                            .testTag("stok_tab_${tab.name}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                vertical = if (isCompact) 6.dp else 11.dp,
                                horizontal = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 6.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (isSelected) EmeraldPrimary else InkMuted,
                                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                            )
                            Text(
                                text = "${tab.label} ($count)",
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) EmeraldDeep else InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(if (isCompact) 2.5.dp else 3.dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(if (isSelected) EmeraldPrimary else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = subtleDivider)
        }

        // Control Bar: Filter Menipis + Opname + Tombol Cari
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 14.dp else 16.dp,
                    vertical = if (isCompact) 8.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                ) {
                    Surface(
                        onClick = { onToggleLowStock(!uiState.onlyLowStock) },
                        color = when {
                            uiState.onlyLowStock -> TerracottaRed
                            lowStockCount > 0 -> TerracottaContainer.copy(alpha = 0.78f)
                            else -> NeutralChipSurface.copy(alpha = 0.6f)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("stok_filter_menipis")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 10.dp else 12.dp,
                                vertical = if (isCompact) 5.dp else 7.dp
                            )
                        ) {
                            if (lowStockCount > 0) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (uiState.onlyLowStock) Color.White else TerracottaRed,
                                    modifier = Modifier.size(if (isCompact) 12.dp else 14.dp)
                                )
                            }
                            Text(
                                text = "Menipis ($lowStockCount)",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = if (uiState.onlyLowStock || lowStockCount > 0) FontWeight.Bold else FontWeight.Medium,
                                color = if (uiState.onlyLowStock) Color.White else if (lowStockCount > 0) TerracottaRed else InkMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (!uiState.isKaryawanMode) {
                        Surface(
                            onClick = onOpenOpname,
                            color = MintContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("stok_open_opname_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(
                                    horizontal = if (isCompact) 10.dp else 12.dp,
                                    vertical = if (isCompact) 5.dp else 7.dp
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FactCheck,
                                    contentDescription = null,
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(if (isCompact) 12.dp else 14.dp)
                                )
                                Text(
                                    text = "Opname",
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (searchExpanded) {
                            onSearchChange("")
                            showSearchBar = false
                        } else {
                            showSearchBar = true
                        }
                    },
                    color = if (searchExpanded) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .size(if (isCompact) 32.dp else 38.dp)
                        .testTag("stok_search_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari Stok",
                            tint = if (searchExpanded) EmeraldDeep else InkMuted,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                val searchPlaceholder = when {
                    uiState.onlyLowStock -> "Cari bahan baku atau produk jadi menipis..."
                    isProdukJadiTab -> "Cari nama produk jadi..."
                    else -> "Cari nama bahan baku..."
                }
                QiloCompactTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    isCompact = isCompact,
                    placeholder = { Text(searchPlaceholder) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Cari Stok",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSearchChange("")
                                showSearchBar = false
                            }
                        ) {
                            Icon(
                                Icons.Filled.Clear,
                                contentDescription = "Tutup Pencarian",
                                tint = InkMuted,
                                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                    colors = stokDialogFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stok_search_input")
                )
            }

            if (!isProdukJadiTab) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bahan_kategori_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(BahanKategori.FILTER_OPTIONS, key = { it }) { kat ->
                        val selected = uiState.selectedKategoriFilter.equals(kat, ignoreCase = true)
                        Surface(
                            onClick = { onSelectKategoriFilter(kat) },
                            color = if (selected) MintContainer else NeutralChipSurface.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = if (isCompact) 32.dp else 36.dp)
                                .testTag("bahan_kategori_filter_${BahanKategori.testTagSuffix(kat)}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(
                                    horizontal = if (isCompact) 11.dp else 13.dp,
                                    vertical = if (isCompact) 6.dp else 7.dp
                                )
                            ) {
                                Text(
                                    text = kat,
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) EmeraldDeep else InkMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = subtleDivider)

        if (uiState.isKaryawanMode) {
            Surface(
                color = AmberWarningContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Mode Karyawan • Pantau sisa stok & catat stok rusak/terbuang (Waste).",
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkDark,
                    modifier = Modifier.padding(
                        horizontal = if (isCompact) 14.dp else 16.dp,
                        vertical = if (isCompact) 6.dp else 8.dp
                    )
                )
            }
            HorizontalDivider(color = subtleDivider)
        }

        if (uiState.negativeStockWarnings.isNotEmpty()) {
            NegativeStockWarningCard(
                items = uiState.negativeStockWarnings,
                actionLabel = if (!uiState.isKaryawanMode) "Opname" else null,
                onActionClick = if (!uiState.isKaryawanMode) onOpenOpname else null,
                maxListHeightDp = if (isCompact) 120 else 160,
                modifier = Modifier.padding(
                    horizontal = if (isCompact) 14.dp else 16.dp,
                    vertical = if (isCompact) 8.dp else 10.dp
                )
            )
            HorizontalDivider(color = subtleDivider)
        }

        if (uiState.onlyLowStock) {
            if (uiState.filteredBahan.isEmpty() && uiState.filteredProdukJadi.isEmpty()) {
                EmptyStokPlaceholder(
                    if (uiState.searchQuery.isNotBlank()) {
                        "Tidak ada stok menipis yang cocok."
                    } else {
                        "Semua stok bahan baku dan produk jadi masih aman."
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
                    val useTwoColumns = safeMaxWidth >= twoColThreshold
                    if (useTwoColumns) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = listContentPadding,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (uiState.filteredBahan.isNotEmpty()) {
                                item(
                                    key = "header_low_bahan",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    Text(
                                        text = "Bahan Baku Menipis (${uiState.filteredBahan.size})",
                                        fontSize = if (isCompact) 11.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TerracottaRed,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                gridItems(uiState.filteredBahan, key = { "bahan_${it.id}" }) { bahan ->
                                    QiloBahanStockCard(
                                        bahan = bahan,
                                        isKaryawanMode = uiState.isKaryawanMode,
                                        isCompact = isCompact,
                                        showBottomDivider = true,
                                        dividerColor = itemDivider,
                                        onRestock = { onQuickRestock(bahan) },
                                        onEdit = { onEditBahan(bahan) },
                                        onWaste = { onQuickWaste(bahan) },
                                        onDelete = { onDelete(bahan) }
                                    )
                                }
                            }
                            if (uiState.filteredProdukJadi.isNotEmpty()) {
                                item(
                                    key = "header_low_produk_jadi",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    Text(
                                        text = "Produk Jadi Menipis (${uiState.filteredProdukJadi.size})",
                                        fontSize = if (isCompact) 11.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TerracottaRed,
                                        modifier = Modifier.padding(
                                            top = if (uiState.filteredBahan.isNotEmpty()) 8.dp else 4.dp,
                                            bottom = 4.dp
                                        )
                                    )
                                }
                                gridItems(uiState.filteredProdukJadi, key = { "produk_${it.id}" }) { menu ->
                                    QiloProdukJadiStockCard(
                                        menu = menu,
                                        isKaryawanMode = uiState.isKaryawanMode,
                                        isCompact = isCompact,
                                        showBottomDivider = true,
                                        dividerColor = itemDivider,
                                        onRestock = { onRestockProdukJadi(menu) },
                                        onEdit = { onEditProdukJadi(menu) },
                                        onWaste = { onWasteProdukJadi(menu) }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = listContentPadding,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (uiState.filteredBahan.isNotEmpty()) {
                                item(key = "header_low_bahan") {
                                    Text(
                                        text = "Bahan Baku Menipis (${uiState.filteredBahan.size})",
                                        fontSize = if (isCompact) 11.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TerracottaRed,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                itemsIndexed(uiState.filteredBahan, key = { _, item -> "bahan_${item.id}" }) { index, bahan ->
                                    QiloBahanStockCard(
                                        bahan = bahan,
                                        isKaryawanMode = uiState.isKaryawanMode,
                                        isCompact = isCompact,
                                        showBottomDivider = index < uiState.filteredBahan.lastIndex || uiState.filteredProdukJadi.isNotEmpty(),
                                        dividerColor = itemDivider,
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
                                        text = "Produk Jadi Menipis (${uiState.filteredProdukJadi.size})",
                                        fontSize = if (isCompact) 11.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TerracottaRed,
                                        modifier = Modifier.padding(
                                            top = if (uiState.filteredBahan.isNotEmpty()) 8.dp else 4.dp,
                                            bottom = 4.dp
                                        )
                                    )
                                }
                                itemsIndexed(uiState.filteredProdukJadi, key = { _, item -> "produk_${item.id}" }) { index, menu ->
                                    QiloProdukJadiStockCard(
                                        menu = menu,
                                        isKaryawanMode = uiState.isKaryawanMode,
                                        isCompact = isCompact,
                                        showBottomDivider = index < uiState.filteredProdukJadi.lastIndex,
                                        dividerColor = itemDivider,
                                        onRestock = { onRestockProdukJadi(menu) },
                                        onEdit = { onEditProdukJadi(menu) },
                                        onWaste = { onWasteProdukJadi(menu) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (isProdukJadiTab) {
            if (uiState.filteredProdukJadi.isEmpty()) {
                EmptyStokPlaceholder(
                    if (uiState.allProdukJadi.isEmpty()) {
                        "Belum ada Produk Jadi. Tambahkan di tab Menu > Produk Jadi (Tanpa Racikan)."
                    } else {
                        "Tidak ada produk jadi yang cocok."
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
                    if (safeMaxWidth >= twoColThreshold) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = listContentPadding,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItems(uiState.filteredProdukJadi, key = { it.id }) { menu ->
                                QiloProdukJadiStockCard(
                                    menu = menu,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact,
                                    showBottomDivider = true,
                                    dividerColor = itemDivider,
                                    onRestock = { onRestockProdukJadi(menu) },
                                    onEdit = { onEditProdukJadi(menu) },
                                    onWaste = { onWasteProdukJadi(menu) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = listContentPadding,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(uiState.filteredProdukJadi, key = { _, item -> item.id }) { index, menu ->
                                QiloProdukJadiStockCard(
                                    menu = menu,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact,
                                    showBottomDivider = index < uiState.filteredProdukJadi.lastIndex,
                                    dividerColor = itemDivider,
                                    onRestock = { onRestockProdukJadi(menu) },
                                    onEdit = { onEditProdukJadi(menu) },
                                    onWaste = { onWasteProdukJadi(menu) }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (uiState.filteredBahan.isEmpty()) {
                EmptyStokPlaceholder(
                    when {
                        uiState.allBahan.isEmpty() ->
                            "Belum ada bahan baku tercatat. Ketuk Input Stok untuk menambahkan."
                        uiState.searchQuery.isBlank() && uiState.selectedKategoriFilter != BahanKategori.SEMUA ->
                            "Belum ada bahan baku di kategori ${uiState.selectedKategoriFilter}."
                        else ->
                            "Tidak ada bahan baku yang cocok."
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
                    if (safeMaxWidth >= twoColThreshold) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = listContentPadding,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItems(uiState.filteredBahan, key = { it.id }) { bahan ->
                                QiloBahanStockCard(
                                    bahan = bahan,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact,
                                    showBottomDivider = true,
                                    dividerColor = itemDivider,
                                    onRestock = { onQuickRestock(bahan) },
                                    onEdit = { onEditBahan(bahan) },
                                    onWaste = { onQuickWaste(bahan) },
                                    onDelete = { onDelete(bahan) }
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = listContentPadding,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(uiState.filteredBahan, key = { _, item -> item.id }) { index, bahan ->
                                QiloBahanStockCard(
                                    bahan = bahan,
                                    isKaryawanMode = uiState.isKaryawanMode,
                                    isCompact = isCompact,
                                    showBottomDivider = index < uiState.filteredBahan.lastIndex,
                                    dividerColor = itemDivider,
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
}

@Composable
private fun QiloBahanStockCard(
    bahan: BahanBaku,
    isKaryawanMode: Boolean,
    onRestock: () -> Unit,
    onEdit: () -> Unit,
    onWaste: () -> Unit,
    onDelete: () -> Unit,
    isCompact: Boolean = false,
    showBottomDivider: Boolean = true,
    dividerColor: Color = InkDark.copy(alpha = 0.06f)
) {
    val isLow = bahan.stok <= bahan.batasMinimum + 1e-6
    val isOut = bahan.stok <= 0.0
    val isNegative = bahan.stok < -1e-6
    val assetValue = (bahan.stok * bahan.hargaModalPerSatuan).roundToLong()

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isCompact) 9.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 30.dp else 34.dp)
                        .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                        .background(if (isLow) TerracottaContainer else MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLow) Icons.Filled.Warning else Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = if (isLow) TerracottaRed else EmeraldDeep,
                        modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = bahan.nama,
                            fontSize = if (isCompact) 13.sp else 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = if (isLow) TerracottaContainer else MintContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = when {
                                    isNegative -> "MINUS"
                                    isOut -> "HABIS"
                                    isLow -> "MENIPIS"
                                    else -> "AMAN"
                                },
                                fontSize = if (isCompact) 8.5.sp else 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLow) TerracottaRed else EmeraldDeep,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val kategoriLabel = BahanKategori.normalize(bahan.kategori)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = NeutralChipSurface.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("bahan_item_kategori_${bahan.id}")
                        ) {
                            Text(
                                text = kategoriLabel,
                                fontSize = if (isCompact) 9.sp else 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkMuted,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        val displaySatuan = BahanSatuan.normalize(bahan.satuan)
                        Text(
                            text = if (isKaryawanMode) {
                                "Min: ${CurrencyFormatter.formatStok(bahan.batasMinimum, displaySatuan)}"
                            } else {
                                "Min ${CurrencyFormatter.formatStok(bahan.batasMinimum, displaySatuan)} • Modal ${CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan)}/$displaySatuan"
                            },
                            fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (bahan.pakaiKemasan && bahan.isiPerKemasan > 1.0) {
                        val namaKemasanLabel = bahan.namaKemasan.ifBlank { "Kemasan" }
                        val stokDalamKemasan = bahan.stok / bahan.isiPerKemasan
                        Text(
                            text = "1 $namaKemasanLabel = ${CurrencyFormatter.formatStok(bahan.isiPerKemasan, bahan.satuan)} (≈ ${CurrencyFormatter.formatNumber(stokDalamKemasan)} $namaKemasanLabel)",
                            fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmeraldDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = CurrencyFormatter.formatStok(bahan.stok, bahan.satuan),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 12.5.sp else 14.sp,
                        color = if (isLow) TerracottaRed else EmeraldDeep,
                        maxLines = 1
                    )
                    if (!isKaryawanMode) {
                        Text(
                            text = "Aset ${CurrencyFormatter.formatRupiah(assetValue)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                            color = InkMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            // Compact Single-Row Borderless Action Bar
            val actionHeight = if (isCompact) 32.dp else 38.dp
            val actionRadius = RoundedCornerShape(if (isCompact) 8.dp else 10.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isKaryawanMode) {
                    Surface(
                        onClick = onRestock,
                        color = EmeraldPrimary,
                        shape = actionRadius,
                        modifier = Modifier
                            .weight(1f)
                            .height(actionHeight)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Restock",
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompact) 13.dp else 15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Restock",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    onClick = onWaste,
                    color = AmberWarningContainer.copy(alpha = 0.7f),
                    shape = actionRadius,
                    modifier = Modifier
                        .weight(1f)
                        .height(actionHeight)
                        .testTag("waste_button_${bahan.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RemoveCircleOutline,
                            contentDescription = "Rusak / Waste",
                            tint = AmberWarning,
                            modifier = Modifier.size(if (isCompact) 13.dp else 15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isKaryawanMode) "Catat Waste" else "Waste",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberWarning,
                            maxLines = 1
                        )
                    }
                }

                if (!isKaryawanMode) {
                    Surface(
                        onClick = onEdit,
                        color = MintContainer,
                        shape = actionRadius,
                        modifier = Modifier
                            .size(actionHeight)
                            .testTag("edit_bahan_${bahan.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit bahan",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onDelete,
                        color = TerracottaContainer,
                        shape = actionRadius,
                        modifier = Modifier
                            .size(actionHeight)
                            .testTag("delete_bahan_${bahan.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Hapus bahan",
                                tint = TerracottaRed,
                                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                            )
                        }
                    }
                }
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(color = dividerColor)
        }
    }
}

@Composable
private fun QiloProdukJadiStockCard(
    menu: Menu,
    isKaryawanMode: Boolean,
    onRestock: () -> Unit,
    onEdit: () -> Unit,
    onWaste: () -> Unit,
    isCompact: Boolean = false,
    showBottomDivider: Boolean = true,
    dividerColor: Color = InkDark.copy(alpha = 0.06f)
) {
    val isLow = menu.stokLangsung <= menu.stokMinimumLangsung + 1e-6
    val isOut = menu.stokLangsung <= 0.0
    val isNegative = menu.stokLangsung < -1e-6
    val assetValue = (menu.stokLangsung * menu.hppLangsung).roundToLong()

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isCompact) 9.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 30.dp else 34.dp)
                        .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                        .background(if (isLow) TerracottaContainer else MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLow) Icons.Filled.Warning else Icons.Outlined.ShoppingBag,
                        contentDescription = null,
                        tint = if (isLow) TerracottaRed else EmeraldDeep,
                        modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = menu.nama,
                            fontSize = if (isCompact) 13.sp else 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = NeutralChipSurface.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = menu.kategori,
                                fontSize = if (isCompact) 8.5.sp else 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = InkDark,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = if (isLow) TerracottaContainer else MintContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = when {
                                    isNegative -> "MINUS"
                                    isOut -> "HABIS"
                                    isLow -> "MENIPIS"
                                    else -> "AMAN"
                                },
                                fontSize = if (isCompact) 8.5.sp else 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLow) TerracottaRed else EmeraldDeep,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isKaryawanMode) {
                            "Min: ${CurrencyFormatter.formatStok(menu.stokMinimumLangsung, "pcs")}"
                        } else {
                            "Min ${CurrencyFormatter.formatStok(menu.stokMinimumLangsung, "pcs")} • Modal ${CurrencyFormatter.formatRupiah(menu.hppLangsung)}/pcs"
                        },
                        fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = CurrencyFormatter.formatStok(menu.stokLangsung, "pcs"),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 12.5.sp else 14.sp,
                        color = if (isLow) TerracottaRed else EmeraldDeep,
                        maxLines = 1
                    )
                    if (!isKaryawanMode) {
                        Text(
                            text = "Aset ${CurrencyFormatter.formatRupiah(assetValue)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                            color = InkMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            val actionHeight = if (isCompact) 32.dp else 38.dp
            val actionRadius = RoundedCornerShape(if (isCompact) 8.dp else 10.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isKaryawanMode) {
                    Surface(
                        onClick = onRestock,
                        color = EmeraldPrimary,
                        shape = actionRadius,
                        modifier = Modifier
                            .weight(1f)
                            .height(actionHeight)
                            .testTag("stok_restock_produk_${menu.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Restock",
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompact) 13.dp else 15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Restock",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    onClick = onWaste,
                    color = AmberWarningContainer.copy(alpha = 0.7f),
                    shape = actionRadius,
                    modifier = Modifier
                        .weight(1f)
                        .height(actionHeight)
                        .testTag("stok_waste_produk_${menu.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RemoveCircleOutline,
                            contentDescription = "Rusak / Waste",
                            tint = AmberWarning,
                            modifier = Modifier.size(if (isCompact) 13.dp else 15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isKaryawanMode) "Catat Waste" else "Waste",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberWarning,
                            maxLines = 1
                        )
                    }
                }

                if (!isKaryawanMode) {
                    Surface(
                        onClick = onEdit,
                        color = MintContainer,
                        shape = actionRadius,
                        modifier = Modifier
                            .size(actionHeight)
                            .testTag("stok_edit_produk_${menu.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit stok produk jadi",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                            )
                        }
                    }
                }
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(color = dividerColor)
        }
    }
}

@Composable
private fun EmptyStokPlaceholder(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MintContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = message,
                fontSize = 13.5.sp,
                color = InkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuickRestockDialog(
    bahan: BahanBaku,
    onDismiss: () -> Unit,
    onConfirm: (
        jumlahTambah: Double,
        totalHargaBeli: Double,
        batasMinimum: Double?,
        pakaiKemasan: Boolean,
        namaKemasan: String,
        isiPerKemasan: Double,
        qtyKemasan: Double?
    ) -> Unit
) {
    val namaKemasanDefault = bahan.namaKemasan.ifBlank { "Kemasan" }
    var pakaiKemasan by remember(bahan.id) { mutableStateOf(bahan.pakaiKemasan) }
    var isiPerKemasanText by remember(bahan.id) {
        mutableStateOf(
            if (bahan.pakaiKemasan && bahan.isiPerKemasan > 0.0) {
                formatQtyInput(bahan.isiPerKemasan)
            } else {
                ""
            }
        )
    }
    var qtyKemasanText by remember(bahan.id) { mutableStateOf("") }
    var qtyCurahText by remember(bahan.id) { mutableStateOf("") }
    var totalPriceText by remember(bahan.id) { mutableStateOf("") }
    var batasMinText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.batasMinimum)) }

    val isiPerKemasanVal = if (pakaiKemasan) {
        isiPerKemasanText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
    } else {
        1.0
    }
    val qtyKemasanVal = if (pakaiKemasan) {
        qtyKemasanText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
    } else {
        0.0
    }
    val qtyCurahVal = qtyCurahText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
    val totalStokMasuk = if (pakaiKemasan) qtyKemasanVal * isiPerKemasanVal else qtyCurahVal
    val totalHarga = totalPriceText.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
    val batasMinVal = batasMinText.toDoubleOrNull()?.coerceAtLeast(0.0)

    val stokBaru = bahan.stok + totalStokMasuk
    val stokLamaEfektif = maxOf(0.0, bahan.stok)
    val totalBasis = stokLamaEfektif + totalStokMasuk
    val modalMasukPerSatuan = if (totalStokMasuk > 0.0) totalHarga / totalStokMasuk else 0.0
    val hargaModalBaru = if (totalStokMasuk > 0.0 && totalBasis > 0.0) {
        ((stokLamaEfektif * bahan.hargaModalPerSatuan) + totalHarga) / totalBasis
    } else {
        bahan.hargaModalPerSatuan
    }

    val canSave = totalStokMasuk > 0.0 && totalPriceText.isNotBlank() && (!pakaiKemasan || (isiPerKemasanVal > 0.0 && qtyKemasanVal > 0.0))
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Kulakan / Restock: ${bahan.nama}", fontWeight = FontWeight.Bold, color = InkDark) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val displaySatuan = BahanSatuan.normalize(bahan.satuan)
                Text(
                    text = "Stok saat ini: ${CurrencyFormatter.formatStok(bahan.stok, displaySatuan)} • Modal: ${CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan)}/$displaySatuan",
                    fontSize = 12.5.sp,
                    color = InkMuted
                )

                Surface(
                    onClick = { pakaiKemasan = !pakaiKemasan },
                    color = if (pakaiKemasan) MintContainer.copy(alpha = 0.6f) else NeutralChipSurface.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Restock per $namaKemasanDefault",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark
                            )
                            Text(
                                text = if (pakaiKemasan) {
                                    "Konversi otomatis dari qty $namaKemasanDefault"
                                } else {
                                    "Mode curah / eceran (${bahan.satuan})"
                                },
                                fontSize = 11.sp,
                                color = InkMuted
                            )
                        }
                        Switch(
                            checked = pakaiKemasan,
                            onCheckedChange = { pakaiKemasan = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CanvasWhite,
                                checkedTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("dialog_restock_pakai_kemasan_switch")
                        )
                    }
                }

                if (pakaiKemasan) {
                    val isIsiLocked = bahan.pakaiKemasan && bahan.isiPerKemasan > 0.0
                    OutlinedTextField(
                        value = qtyKemasanText,
                        onValueChange = { qtyKemasanText = sanitizeDecimalInput(it) },
                        label = { Text("Qty Beli $namaKemasanDefault") },
                        placeholder = { Text("2") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_restock_qty_kemasan")
                    )
                    OutlinedTextField(
                        value = isiPerKemasanText,
                        onValueChange = { if (!isIsiLocked) isiPerKemasanText = sanitizeDecimalInput(it) },
                        enabled = !isIsiLocked,
                        readOnly = isIsiLocked,
                        label = { Text("Isi / $namaKemasanDefault (${bahan.satuan})") },
                        placeholder = { Text("1000") },
                        supportingText = if (isIsiLocked) {
                            { Text("Tetap sesuai pengaturan bahan (ubah via menu Edit)") }
                        } else null,
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_restock_isi_kemasan")
                    )
                } else {
                    OutlinedTextField(
                        value = qtyCurahText,
                        onValueChange = { qtyCurahText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Jumlah Tambahan (${bahan.satuan})") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_restock_qty_curah")
                    )
                }

                OutlinedTextField(
                    value = totalPriceText,
                    onValueChange = { totalPriceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Total Harga Beli Baru (Rp)") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_total_price")
                )
                OutlinedTextField(
                    value = batasMinText,
                    onValueChange = { batasMinText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Batas Stok Menipis (${bahan.satuan})") },
                    supportingText = { Text("Masuk tab Menipis jika sisa stok ≤ angka ini") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_bahan_min_stock")
                )
                if (totalStokMasuk > 0.0 && totalPriceText.isNotBlank()) {
                    Surface(
                        color = MintContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_restock_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val displaySatuan = BahanSatuan.normalize(bahan.satuan)
                            Text(
                                text = "Masuk: +${CurrencyFormatter.formatStok(totalStokMasuk, displaySatuan)} (${CurrencyFormatter.formatRupiah(modalMasukPerSatuan)}/$displaySatuan)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "Stok: ${CurrencyFormatter.formatStok(bahan.stok, displaySatuan)} → ${CurrencyFormatter.formatStok(stokBaru, displaySatuan)}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            Text(
                                text = "Modal (WAC): ${CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan)} → ${CurrencyFormatter.formatRupiah(hargaModalBaru)}/$displaySatuan",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "Batas stok menipis: ${CurrencyFormatter.formatStok(batasMinVal ?: bahan.batasMinimum, bahan.satuan)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberWarning
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        totalStokMasuk,
                        totalHarga,
                        batasMinVal,
                        pakaiKemasan,
                        namaKemasanDefault,
                        isiPerKemasanVal,
                        if (pakaiKemasan) qtyKemasanVal else null
                    )
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("dialog_restock_bahan_confirm")
            ) {
                Text("Simpan Restock", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = InkMuted) }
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
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Catat Waste / Rusak: ${bahan.nama}", fontWeight = FontWeight.Bold, color = InkDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isKaryawanMode) {
                        "Mengurangi stok akibat basi/tumpah/salah buat. Sisa stok: ${CurrencyFormatter.formatStok(bahan.stok, bahan.satuan)}"
                    } else {
                        "Mengurangi stok akibat basi/tumpah/salah buat (tercatat di HPP Waste). Sisa stok: ${CurrencyFormatter.formatStok(bahan.stok, bahan.satuan)}"
                    },
                    fontSize = 12.5.sp,
                    color = InkMuted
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
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Alasan:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkDark)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Tumpah", "Basi", "Salah Buat", "Lainnya").forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintContainer,
                                selectedLabelColor = EmeraldDeep,
                                containerColor = NeutralChipSurface.copy(alpha = 0.6f),
                                labelColor = InkMuted
                            )
                        )
                    }
                }
                if (selectedReason == "Lainnya") {
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it },
                        label = { Text("Keterangan alasan") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (validQty && !isKaryawanMode) {
                    Surface(color = TerracottaContainer, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "Estimasi nilai kerugian HPP: ${CurrencyFormatter.formatRupiah(estimasiRugi)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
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
                Text("Kurangi Stok", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = InkMuted) }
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
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Restock Produk Jadi: ${menu.nama}", fontWeight = FontWeight.Bold, color = InkDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stok saat ini: ${CurrencyFormatter.formatStok(menu.stokLangsung, "pcs")} • Modal saat ini: ${CurrencyFormatter.formatRupiah(menu.hppLangsung)}/pcs",
                    fontSize = 12.5.sp,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Jumlah Tambahan (pcs)") },
                    placeholder = { Text("12") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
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
                    shape = fieldShape,
                    colors = fieldColors,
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
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_restock_produk_min_stock")
                )
                if (qty > 0.0 && buyPricePerPcsText.isNotBlank()) {
                    Surface(
                        color = MintContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Stok baru: ${CurrencyFormatter.formatStok(newStok, "pcs")}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            Text(
                                text = "Rata-rata modal baru: ${CurrencyFormatter.formatRupiah(newHppAvg)}/pcs",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "Batas stok menipis: ${CurrencyFormatter.formatStok(batasMinVal ?: menu.stokMinimumLangsung, "pcs")}",
                                fontSize = 12.5.sp,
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
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("dialog_restock_produk_confirm")
            ) {
                Text("Simpan Restock", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = InkMuted) }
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
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Catat Waste Produk: ${menu.nama}", fontWeight = FontWeight.Bold, color = InkDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isKaryawanMode) {
                        "Mengurangi stok barang rusak/kedaluwarsa. Sisa stok: ${CurrencyFormatter.formatStok(menu.stokLangsung, "pcs")}"
                    } else {
                        "Mengurangi stok barang rusak/kedaluwarsa (tercatat di HPP Waste). Sisa stok: ${CurrencyFormatter.formatStok(menu.stokLangsung, "pcs")}"
                    },
                    fontSize = 12.5.sp,
                    color = InkMuted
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
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_waste_produk_qty")
                )

                Text("Alasan:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkDark)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Kedaluwarsa", "Kemasan Rusak", "Hilang", "Lainnya").forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintContainer,
                                selectedLabelColor = EmeraldDeep,
                                containerColor = NeutralChipSurface.copy(alpha = 0.6f),
                                labelColor = InkMuted
                            )
                        )
                    }
                }
                if (selectedReason == "Lainnya") {
                    OutlinedTextField(
                        value = customReason,
                        onValueChange = { customReason = it },
                        label = { Text("Keterangan alasan") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (validQty && !isKaryawanMode) {
                    Surface(color = TerracottaContainer, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "Estimasi nilai kerugian HPP: ${CurrencyFormatter.formatRupiah(estimasiRugi)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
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
                Text("Kurangi Stok", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = InkMuted) }
        }
    )
}

private fun formatQtyInput(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

@Composable
private fun stokDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary.copy(alpha = 0.55f),
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    errorBorderColor = TerracottaRed.copy(alpha = 0.65f),
    focusedContainerColor = NeutralChipSurface.copy(alpha = 0.65f),
    unfocusedContainerColor = NeutralChipSurface.copy(alpha = 0.5f),
    disabledContainerColor = NeutralChipSurface.copy(alpha = 0.35f),
    errorContainerColor = TerracottaContainer.copy(alpha = 0.3f),
    focusedLabelColor = EmeraldPrimary,
    unfocusedLabelColor = InkMuted,
    disabledLabelColor = InkMuted,
    disabledTextColor = InkDark,
    disabledSupportingTextColor = InkMuted
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditBahanDialog(
    bahan: BahanBaku,
    existingBahanList: List<BahanBaku>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Double, Double, Boolean, String, Double, String) -> Unit
) {
    var namaText by remember(bahan.id) { mutableStateOf(bahan.nama) }
    var satuanSelected by remember(bahan.id) { mutableStateOf(BahanSatuan.normalize(bahan.satuan)) }
    var kategoriSelected by remember(bahan.id) { mutableStateOf(BahanKategori.normalize(bahan.kategori)) }
    var stokText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.stok)) }
    var modalText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.hargaModalPerSatuan)) }
    var batasMinText by remember(bahan.id) { mutableStateOf(formatQtyInput(bahan.batasMinimum)) }
    var pakaiKemasan by remember(bahan.id) { mutableStateOf(bahan.pakaiKemasan) }
    var namaKemasanText by remember(bahan.id) { mutableStateOf(bahan.namaKemasan.ifBlank { "Kemasan" }) }
    var isiPerKemasanText by remember(bahan.id) {
        mutableStateOf(
            if (bahan.pakaiKemasan && bahan.isiPerKemasan > 0.0) {
                formatQtyInput(bahan.isiPerKemasan)
            } else {
                ""
            }
        )
    }

    val cleanNama = namaText.trim()
    val isDuplicate = cleanNama.isNotEmpty() && existingBahanList.any {
        it.id != bahan.id && it.nama.trim().equals(cleanNama, ignoreCase = true)
    }
    val stokVal = stokText.toDoubleOrNull()
    val modalVal = modalText.toDoubleOrNull()
    val batasMinVal = batasMinText.toDoubleOrNull()
    val isiKemasanVal = if (pakaiKemasan) {
        isiPerKemasanText.toDoubleOrNull()?.takeIf { it > 0.0 }
    } else {
        1.0
    }
    val canSave = cleanNama.isNotBlank() &&
        !isDuplicate &&
        stokVal != null && !stokVal.isNaN() && !stokVal.isInfinite() &&
        modalVal != null && modalVal >= 0.0 &&
        batasMinVal != null && batasMinVal >= 0.0 &&
        isiKemasanVal != null && !isiKemasanVal.isNaN() && !isiKemasanVal.isInfinite()
    val fieldColors = stokDialogFieldColors()
    val fieldShape = RoundedCornerShape(12.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Edit Bahan Baku", fontWeight = FontWeight.Bold, color = InkDark) },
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
                    Text("Satuan:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BahanSatuan.OPTIONS.forEach { unitValue ->
                            val selected = satuanSelected.equals(unitValue, ignoreCase = true)
                            Surface(
                                onClick = { satuanSelected = unitValue },
                                color = if (selected) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("dialog_edit_bahan_satuan_$unitValue")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = unitValue,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) EmeraldDeep else InkMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kategori:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = InkMuted)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BahanKategori.OPTIONS.forEach { kat ->
                            val selected = kategoriSelected == kat
                            Surface(
                                onClick = { kategoriSelected = kat },
                                color = if (selected) MintContainer else NeutralChipSurface.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .testTag("dialog_edit_bahan_kategori_${BahanKategori.testTagSuffix(kat)}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = kat,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) EmeraldDeep else InkMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    onClick = { pakaiKemasan = !pakaiKemasan },
                    color = if (pakaiKemasan) MintContainer.copy(alpha = 0.6f) else NeutralChipSurface.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Beli per Kemasan",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark
                            )
                            Text(
                                text = "Aktifkan untuk restock per botol/pack/dus",
                                fontSize = 11.sp,
                                color = InkMuted
                            )
                        }
                        Switch(
                            checked = pakaiKemasan,
                            onCheckedChange = { pakaiKemasan = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CanvasWhite,
                                checkedTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("dialog_edit_bahan_pakai_kemasan")
                        )
                    }
                }

                if (pakaiKemasan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = namaKemasanText,
                            onValueChange = { namaKemasanText = it },
                            label = { Text("Nama Kemasan") },
                            placeholder = { Text("Botol / Pack") },
                            singleLine = true,
                            shape = fieldShape,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_edit_bahan_nama_kemasan")
                        )
                        OutlinedTextField(
                            value = isiPerKemasanText,
                            onValueChange = { isiPerKemasanText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Isi ($satuanSelected)") },
                            placeholder = { Text("1000") },
                            singleLine = true,
                            shape = fieldShape,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_edit_bahan_isi_kemasan")
                        )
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
                    if (stokVal != null && modalVal != null && batasMinVal != null && isiKemasanVal != null) {
                        onConfirm(
                            cleanNama,
                            BahanSatuan.normalize(satuanSelected),
                            stokVal,
                            modalVal,
                            batasMinVal,
                            pakaiKemasan,
                            namaKemasanText.trim().ifBlank { "Kemasan" },
                            isiKemasanVal,
                            kategoriSelected
                        )
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("dialog_edit_bahan_confirm")
            ) {
                Text("Simpan Perubahan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = InkMuted) }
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
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        title = { Text("Edit Stok Produk Jadi", fontWeight = FontWeight.Bold, color = InkDark) },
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
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("dialog_edit_produk_confirm")
            ) {
                Text("Simpan Perubahan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = InkMuted) }
        }
    )
}

private fun filterSignedDecimalInput(input: String): String {
    var hasDot = false
    return buildString {
        input.forEachIndexed { index, ch ->
            val normalized = if (ch == ',') '.' else ch
            if (normalized.isDigit() || (normalized == '-' && index == 0)) {
                append(normalized)
            } else if (normalized == '.' && !hasDot) {
                hasDot = true
                append('.')
            }
        }
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    var hasDot = false
    return buildString {
        raw.forEach { ch ->
            val normalized = if (ch == ',') '.' else ch
            if (normalized.isDigit()) {
                append(normalized)
            } else if (normalized == '.' && !hasDot) {
                hasDot = true
                append('.')
            }
        }
    }
}
