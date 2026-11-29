package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuWithResep
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintContainer
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.theme.WarmCreamSurface
import com.example.ui.viewmodel.MenuItemType
import com.example.ui.viewmodel.MenuUiState
import com.example.ui.viewmodel.MenuViewModel
import com.example.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun MenuScreen(
    viewModel: MenuViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDeleteMenu by remember { mutableStateOf<MenuWithResep?>(null) }
    var pendingDeleteAddOn by remember { mutableStateOf<AddOnWithResep?>(null) }
    var restockProdukTarget by remember { mutableStateOf<Menu?>(null) }
    var wasteProdukTarget by remember { mutableStateOf<Menu?>(null) }
    var portraitShowForm by rememberSaveable { mutableStateOf(false) }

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
                        Text("Daftar Menu", fontWeight = FontWeight.Bold, maxLines = 1)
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
                        Text(
                            text = if (uiState.editingId == null) "+ Buat Menu" else "Edit Menu",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                if (portraitShowForm) {
                    MenuRecipeFormPanel(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    MenuAndAddOnListPanel(
                        uiState = uiState,
                        onTabChange = viewModel::onActiveListTabChange,
                        onEditMenu = {
                            viewModel.startEditMenu(it)
                            portraitShowForm = true
                        },
                        onDeleteMenu = { pendingDeleteMenu = it },
                        onRestockProdukJadi = { restockProdukTarget = it },
                        onWasteProdukJadi = { wasteProdukTarget = it },
                        onEditAddOn = {
                            viewModel.startEditAddOn(it)
                            portraitShowForm = true
                        },
                        onDeleteAddOn = { pendingDeleteAddOn = it },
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
                // KOLOM KIRI (44% lebar): Form Input/Edit Resep Menu, Produk Jadi & Add-on
                MenuRecipeFormPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                )

                // KOLOM KANAN (56% lebar): Daftar Menu & Add-on dengan tab filter
                MenuAndAddOnListPanel(
                    uiState = uiState,
                    onTabChange = viewModel::onActiveListTabChange,
                    onEditMenu = viewModel::startEditMenu,
                    onDeleteMenu = { pendingDeleteMenu = it },
                    onRestockProdukJadi = { restockProdukTarget = it },
                    onWasteProdukJadi = { wasteProdukTarget = it },
                    onEditAddOn = viewModel::startEditAddOn,
                    onDeleteAddOn = { pendingDeleteAddOn = it },
                    modifier = Modifier
                        .weight(0.56f)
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

    restockProdukTarget?.let { menu ->
        RestockProdukJadiDialog(
            menu = menu,
            persenStokMenipis = uiState.persenStokMenipis,
            onDismiss = { restockProdukTarget = null },
            onConfirm = { jumlahTambah, hargaBeliPerPcs ->
                viewModel.restockProdukJadi(menu, jumlahTambah, hargaBeliPerPcs)
                restockProdukTarget = null
            }
        )
    }

    wasteProdukTarget?.let { menu ->
        WasteProdukJadiDialog(
            menu = menu,
            isKaryawanMode = false,
            onDismiss = { wasteProdukTarget = null },
            onConfirm = { jumlahRusak, alasan ->
                viewModel.catatWasteProdukJadi(menu, jumlahRusak, alasan)
                wasteProdukTarget = null
            }
        )
    }

    pendingDeleteMenu?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMenu = null },
            title = { Text("Hapus Menu?") },
            text = {
                Text(
                    if (item.menu.isProdukJadi) {
                        "Produk jadi '${item.menu.nama}' akan dihapus permanen."
                    } else {
                        "Menu '${item.menu.nama}' dan resepnya akan dihapus permanen."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMenu(item)
                        pendingDeleteMenu = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMenu = null }) { Text("Batal") }
            }
        )
    }

    pendingDeleteAddOn?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAddOn = null },
            title = { Text("Hapus Add-on?") },
            text = { Text("Varian / Add-on '${item.addOn.nama}' akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAddOn(item)
                        pendingDeleteAddOn = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAddOn = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuRecipeFormPanel(
    uiState: MenuUiState,
    viewModel: MenuViewModel,
    modifier: Modifier = Modifier
) {
    var bahanDropdownExpanded by remember { mutableStateOf(false) }
    var showKategoriSheet by remember { mutableStateOf(false) }
    var showAddKategoriDialog by remember { mutableStateOf(false) }
    var editingKategori by remember { mutableStateOf<Kategori?>(null) }
    var deletingKategori by remember { mutableStateOf<Kategori?>(null) }

    val isProdukJadiMode = uiState.formType == MenuItemType.MENU_UTAMA && uiState.isProdukJadi

    Surface(
        modifier = modifier,
        color = CardSurfaceLight,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, OutlineWarm),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SubtleGrayBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.editingId == null) {
                            "Buat Menu / Add-on Baru"
                        } else if (isProdukJadiMode) {
                            "Edit Produk Jadi"
                        } else {
                            "Edit ${uiState.formType.label}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                    Text(
                        text = if (isProdukJadiMode) {
                            "Input stok, harga beli, dan harga jual barang tanpa racikan"
                        } else {
                            "Atur komposisi bahan baku untuk kalkulasi HPP otomatis"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMocha
                    )
                }
                if (uiState.editingId != null) {
                    TextButton(onClick = viewModel::resetForm) {
                        Icon(Icons.Filled.Close, contentDescription = "Batal Edit", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Batal")
                    }
                }
            }

            HorizontalDivider(color = OutlineWarm)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Pilihan Tipe Item: Menu Utama vs Add-on
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuItemType.entries.forEach { type ->
                        val selected = uiState.formType == type
                        OutlinedButton(
                            onClick = { viewModel.onFormTypeChange(type) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) SageGreenContainer else CardSurfaceLight,
                                contentColor = if (selected) EmeraldDeep else EspressoDark
                            ),
                            border = BorderStroke(1.dp, if (selected) SageGreen else OutlineWarm),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("form_type_${type.name}")
                        ) {
                            Text(type.label, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Segmented Button 2 opsi: Menu Racikan (Pakai Resep) vs Produk Jadi (Tanpa Racikan)
                if (uiState.formType == MenuItemType.MENU_UTAMA) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = !uiState.isProdukJadi,
                            onClick = { viewModel.onIsProdukJadiChange(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = SageGreenContainer,
                                activeContentColor = EmeraldDeep,
                                activeBorderColor = SageGreen,
                                inactiveContainerColor = CardSurfaceLight,
                                inactiveContentColor = EspressoDark,
                                inactiveBorderColor = OutlineWarm
                            ),
                            modifier = Modifier.testTag("menu_mode_racikan")
                        ) {
                            Text(
                                text = "Menu Racikan (Pakai Resep)",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        SegmentedButton(
                            selected = uiState.isProdukJadi,
                            onClick = { viewModel.onIsProdukJadiChange(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = SageGreenContainer,
                                activeContentColor = EmeraldDeep,
                                activeBorderColor = SageGreen,
                                inactiveContainerColor = CardSurfaceLight,
                                inactiveContentColor = EspressoDark,
                                inactiveBorderColor = OutlineWarm
                            ),
                            modifier = Modifier.testTag("menu_mode_produk_jadi")
                        ) {
                            Text(
                                text = "Produk Jadi (Tanpa Racikan)",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.namaInput,
                    onValueChange = viewModel::onNamaChange,
                    label = {
                        Text(
                            when {
                                uiState.formType == MenuItemType.ADD_ON -> "Nama Varian / Add-on"
                                uiState.isProdukJadi -> "Nama Produk Jadi"
                                else -> "Nama Menu"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when {
                                uiState.formType == MenuItemType.ADD_ON -> "Misal: Extra Espresso Shot"
                                uiState.isProdukJadi -> "Misal: Teh Botol, Chitato, Indomie Goreng"
                                else -> "Misal: Caramel Macchiato"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_name_input")
                )

                if (uiState.formType == MenuItemType.MENU_UTAMA) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = uiState.kategoriInput,
                                onValueChange = {},
                                readOnly = true,
                                enabled = false,
                                label = { Text("Kategori") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Category,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Pilih kategori",
                                        tint = InkMuted
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = InkDark,
                                    disabledBorderColor = BorderLight,
                                    disabledLabelColor = InkMuted,
                                    disabledLeadingIconColor = EmeraldPrimary,
                                    disabledTrailingIconColor = InkMuted,
                                    disabledContainerColor = SubtleGrayBg
                                ),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showKategoriSheet = true }
                                    .testTag("menu_kategori_selector")
                            )
                        }

                        OutlinedButton(
                            onClick = { showAddKategoriDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CanvasWhite,
                                contentColor = EmeraldPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .height(54.dp)
                                .testTag("menu_add_kategori_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah Kategori",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tambah",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.hargaJualInput,
                    onValueChange = viewModel::onHargaJualChange,
                    label = {
                        Text(
                            if (uiState.formType == MenuItemType.MENU_UTAMA) "Harga Jual (Rp)"
                            else "Harga Tambahan (Rp)"
                        )
                    },
                    placeholder = { Text(if (isProdukJadiMode) "5000" else "25000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_price_input")
                )

                if (uiState.formType == MenuItemType.MENU_UTAMA && !uiState.isProdukJadi) {
                    Surface(
                        color = WarmCreamSurface.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, OutlineWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Aktifkan Pilihan Add-on untuk Menu Ini",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EspressoDark
                                    )
                                    Text(
                                        text = if (uiState.hasAddOn) {
                                            "Kasir akan memilih add-on di bawah saat menu diklik"
                                        } else {
                                            "Menu langsung masuk keranjang saat diklik di kasir"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryMocha
                                    )
                                }
                                Switch(
                                    checked = uiState.hasAddOn,
                                    onCheckedChange = viewModel::onHasAddOnChange,
                                    colors = SwitchDefaults.colors(checkedTrackColor = SageGreen),
                                    modifier = Modifier.testTag("menu_has_addon_switch")
                                )
                            }

                            if (uiState.hasAddOn) {
                                HorizontalDivider(color = OutlineWarm)
                                if (uiState.addOnList.isEmpty()) {
                                    Text(
                                        text = "Belum ada data Varian / Add-on. Buat terlebih dahulu di tab Varian / Add-on.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryMocha
                                    )
                                } else {
                                    Text(
                                        text = "Pilih Add-on yang Berlaku:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EspressoDark
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        uiState.addOnList.forEach { addOnItem ->
                                            val checked = addOnItem.addOn.id in uiState.selectedAddOnIds
                                            Surface(
                                                color = if (checked) CaramelContainer.copy(alpha = 0.55f) else CardSurfaceLight,
                                                shape = MaterialTheme.shapes.small,
                                                border = BorderStroke(1.dp, if (checked) CaramelAccent else OutlineWarm),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { viewModel.onToggleMenuAddOn(addOnItem.addOn.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { viewModel.onToggleMenuAddOn(addOnItem.addOn.id) }
                                                    )
                                                    Text(
                                                        text = addOnItem.addOn.nama,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = EspressoDark,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = "+${CurrencyFormatter.formatRupiah(addOnItem.addOn.hargaTambahan)}",
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = CaramelAccent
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

                HorizontalDivider(color = OutlineWarm)

                if (isProdukJadiMode) {
                    Text(
                        text = "Stok & Harga Modal Produk Jadi (Per Pcs)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )

                    OutlinedTextField(
                        value = uiState.hppLangsungInput,
                        onValueChange = viewModel::onHppLangsungChange,
                        label = { Text("Harga Modal / Beli per Pcs (Rp)") },
                        placeholder = { Text("3200") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("produk_jadi_hpp_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.stokLangsungInput,
                            onValueChange = viewModel::onStokLangsungChange,
                            label = {
                                Text(if (uiState.editingId == null) "Jumlah Stok Awal (Pcs)" else "Stok Saat Ini (Pcs)")
                            },
                            placeholder = { Text("24") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("produk_jadi_stok_input")
                        )

                        OutlinedTextField(
                            value = uiState.stokMinimumLangsungInput,
                            onValueChange = viewModel::onStokMinimumLangsungChange,
                            label = { Text("Batas Stok Minimum (Pcs)") },
                            supportingText = { Text("Otomatis ${uiState.persenStokMenipis}% saat restock") },
                            placeholder = { Text("5") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("produk_jadi_min_stok_input")
                        )
                    }
                } else {
                    Text(
                        text = "Komposisi Bahan Baku (Resep per 1 Porsi)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )

                    // Dropdown pilih bahan baku + takaran
                    ExposedDropdownMenuBox(
                        expanded = bahanDropdownExpanded,
                        onExpandedChange = { bahanDropdownExpanded = !bahanDropdownExpanded }
                    ) {
                        val selectedText = uiState.selectedBahanForAdd?.let {
                            "${it.nama} (${it.satuan})"
                        } ?: "Belum ada bahan baku"

                        OutlinedTextField(
                            value = selectedText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Pilih Bahan Baku") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = bahanDropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = bahanDropdownExpanded,
                            onDismissRequest = { bahanDropdownExpanded = false }
                        ) {
                            uiState.allBahan.forEach { bahan ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${bahan.nama} (${bahan.satuan})")
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                color = TextSecondaryMocha
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.onSelectBahanForRecipe(bahan)
                                        bahanDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val unitLabel = uiState.selectedBahanForAdd?.satuan ?: "gram/pcs"
                        OutlinedTextField(
                            value = uiState.takaranInput,
                            onValueChange = viewModel::onTakaranChange,
                            label = { Text("Takaran ($unitLabel)") },
                            placeholder = { Text("18") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recipe_qty_input")
                        )

                        Button(
                            onClick = viewModel::addIngredientToRecipe,
                            colors = ButtonDefaults.buttonColors(containerColor = CaramelAccent),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("add_ingredient_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah Bahan")
                        }
                    }

                    // Daftar Bahan yang sudah dimasukkan
                    if (uiState.resepDraft.isNotEmpty()) {
                        Surface(
                            color = WarmCreamSurface,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, OutlineWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                uiState.resepDraft.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.bahan.nama,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EspressoDark
                                            )
                                            Text(
                                                text = "${CurrencyFormatter.formatStok(item.jumlahPakai, item.bahan.satuan)} • Modal ${CurrencyFormatter.formatRupiah(item.subtotalModal)}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = TextSecondaryMocha
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeIngredientFromRecipe(item.bahan.id) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Hapus bahan dari resep",
                                                tint = TerracottaRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Kartu Kalkulasi HPP & Laba Kotor Real-time
                val isProfitable = uiState.estimasiLabaKotor >= 0L
                Surface(
                    color = if (isProfitable) SageGreenContainer else TerracottaContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, if (isProfitable) SageGreen.copy(alpha = 0.35f) else TerracottaRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isProdukJadiMode) "Harga Modal / Pcs" else "Estimasi HPP / Porsi",
                                style = MaterialTheme.typography.bodySmall,
                                color = EspressoDark
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(uiState.estimasiHpp),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = EspressoDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isProdukJadiMode) "Laba Kotor per Pcs" else "Estimasi Laba Kotor",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfitable) SageGreen else TerracottaRed
                            )
                            Text(
                                text = "${CurrencyFormatter.formatRupiah(uiState.estimasiLabaKotor)} (${String.format("%.1f", uiState.marginPersen)}%)",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfitable) SageGreen else TerracottaRed
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = OutlineWarm)

            Box(modifier = Modifier.padding(12.dp)) {
                val saveTargetLabel = when {
                    isProdukJadiMode -> "Produk Jadi"
                    else -> uiState.formType.label
                }
                Button(
                    onClick = viewModel::saveItem,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_menu_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.editingId == null) "Simpan $saveTargetLabel" else "Perbarui $saveTargetLabel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showKategoriSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showKategoriSheet = false },
            sheetState = sheetState,
            containerColor = CanvasWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Kategori",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    IconButton(
                        onClick = { showKategoriSheet = false },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Tutup",
                            tint = InkMuted
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.kategoriList, key = { it.id }) { kat ->
                        val isSelected = uiState.kategoriInput == kat.nama
                        val canDelete = uiState.kategoriList.size > 1
                        Surface(
                            onClick = {
                                viewModel.onKategoriChange(kat.nama)
                                showKategoriSheet = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MintContainer else SubtleGrayBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) EmeraldPrimary else BorderLight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kategori_sheet_item_${kat.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.14f) else MintContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Category,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Text(
                                    text = kat.nama,
                                    color = InkDark,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Terpilih",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { editingKategori = kat },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("edit_kategori_${kat.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Ubah kategori ${kat.nama}",
                                        tint = InkMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { deletingKategori = kat },
                                    enabled = canDelete,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("delete_kategori_${kat.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Hapus kategori ${kat.nama}",
                                        tint = if (canDelete) TerracottaRed else InkMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddKategoriDialog) {
        var newKategoriName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddKategoriDialog = false },
            containerColor = CanvasWhite,
            title = {
                Text("Tambah Kategori Baru", fontWeight = FontWeight.Bold, color = InkDark)
            },
            text = {
                OutlinedTextField(
                    value = newKategoriName,
                    onValueChange = { newKategoriName = it },
                    label = { Text("Nama Kategori") },
                    placeholder = { Text("Misal: Snack, Pastry, Signature") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_new_kategori_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addKategori(newKategoriName)
                        showAddKategoriDialog = false
                    },
                    enabled = newKategoriName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("dialog_save_kategori_button")
                ) {
                    Text("Tambah")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddKategoriDialog = false }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }

    editingKategori?.let { kat ->
        var editName by remember(kat.id) { mutableStateOf(kat.nama) }
        AlertDialog(
            onDismissRequest = { editingKategori = null },
            containerColor = CanvasWhite,
            title = {
                Text("Ubah Nama Kategori", fontWeight = FontWeight.Bold, color = InkDark)
            },
            text = {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameKategori(kat, editName)
                        editingKategori = null
                    },
                    enabled = editName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingKategori = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }

    deletingKategori?.let { kat ->
        AlertDialog(
            onDismissRequest = { deletingKategori = null },
            containerColor = CanvasWhite,
            title = {
                Text("Hapus Kategori '${kat.nama}'?", fontWeight = FontWeight.Bold, color = InkDark)
            },
            text = {
                Text("Kategori ini akan dihapus dari daftar kategori aplikasi.", color = InkMuted)
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteKategori(kat)
                        deletingKategori = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingKategori = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun MenuAndAddOnListPanel(
    uiState: MenuUiState,
    onTabChange: (MenuItemType) -> Unit,
    onEditMenu: (MenuWithResep) -> Unit,
    onDeleteMenu: (MenuWithResep) -> Unit,
    onRestockProdukJadi: (Menu) -> Unit,
    onWasteProdukJadi: (Menu) -> Unit,
    onEditAddOn: (AddOnWithResep) -> Unit,
    onDeleteAddOn: (AddOnWithResep) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CardSurfaceLight,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, OutlineWarm)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val selectedTabIdx = if (uiState.activeListTab == MenuItemType.MENU_UTAMA) 0 else 1
            TabRow(
                selectedTabIndex = selectedTabIdx,
                containerColor = CardSurfaceLight,
                contentColor = SageGreen
            ) {
                Tab(
                    selected = selectedTabIdx == 0,
                    onClick = { onTabChange(MenuItemType.MENU_UTAMA) },
                    text = {
                        Text(
                            "Menu Utama (${uiState.menuList.size})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                Tab(
                    selected = selectedTabIdx == 1,
                    onClick = { onTabChange(MenuItemType.ADD_ON) },
                    text = {
                        Text(
                            "Varian / Add-on (${uiState.addOnList.size})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }

            if (uiState.activeListTab == MenuItemType.MENU_UTAMA) {
                if (uiState.menuList.isEmpty()) {
                    EmptyMenuPlaceholder("Belum ada Menu Utama. Buat menu baru di form kiri.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.menuList, key = { it.menu.id }) { mwr ->
                            val menu = mwr.menu
                            val hpp = if (menu.isProdukJadi) {
                                menu.hppLangsung
                            } else {
                                mwr.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                            }
                            val laba = menu.hargaJual - hpp
                            val stokCountText = if (menu.stokLangsung % 1.0 == 0.0) {
                                menu.stokLangsung.toInt().toString()
                            } else {
                                String.format(Locale.US, "%.1f", menu.stokLangsung)
                            }
                            val isLowStock = menu.isProdukJadi && menu.stokLangsung <= menu.stokMinimumLangsung + 1e-6
                            val produkJadiBadgeText = if (menu.isProdukJadi) {
                                "Produk Jadi • Stok: $stokCountText pcs"
                            } else null
                            val addOnInfo = when {
                                menu.isProdukJadi -> "Barang kemasan / langsung jual tanpa resep racikan"
                                menu.hasAddOn && mwr.allowedAddOns.isNotEmpty() ->
                                    "Add-on: ${mwr.allowedAddOns.joinToString(", ") { it.nama }}"
                                else -> "Tanpa Add-on (langsung masuk keranjang)"
                            }
                            RecipeSummaryCard(
                                title = menu.nama,
                                badge = menu.kategori,
                                produkJadiBadge = produkJadiBadgeText,
                                isLowProdukJadi = isLowStock,
                                isProdukJadi = menu.isProdukJadi,
                                hargaJual = menu.hargaJual,
                                hpp = hpp,
                                laba = laba,
                                ingredients = if (menu.isProdukJadi) emptyList() else mwr.resepList.map {
                                    "${it.bahan.nama}: ${CurrencyFormatter.formatStok(it.resep.jumlahPakai, it.bahan.satuan)}"
                                },
                                addOnNote = addOnInfo,
                                onEdit = { onEditMenu(mwr) },
                                onDelete = { onDeleteMenu(mwr) },
                                onRestock = if (menu.isProdukJadi) {
                                    { onRestockProdukJadi(menu) }
                                } else null,
                                onWaste = if (menu.isProdukJadi) {
                                    { onWasteProdukJadi(menu) }
                                } else null,
                                menuIdForTestTag = menu.id
                            )
                        }
                    }
                }
            } else {
                if (uiState.addOnList.isEmpty()) {
                    EmptyMenuPlaceholder("Belum ada Varian / Add-on. Buat add-on di form kiri.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.addOnList, key = { it.addOn.id }) { aor ->
                            val hpp = aor.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                            val laba = aor.addOn.hargaTambahan - hpp
                            RecipeSummaryCard(
                                title = aor.addOn.nama,
                                badge = "Add-on",
                                hargaJual = aor.addOn.hargaTambahan,
                                hpp = hpp,
                                laba = laba,
                                ingredients = aor.resepList.map {
                                    "${it.bahan.nama}: ${CurrencyFormatter.formatStok(it.resep.jumlahPakai, it.bahan.satuan)}"
                                },
                                onEdit = { onEditAddOn(aor) },
                                onDelete = { onDeleteAddOn(aor) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeSummaryCard(
    title: String,
    badge: String,
    produkJadiBadge: String? = null,
    isLowProdukJadi: Boolean = false,
    isProdukJadi: Boolean = false,
    hargaJual: Long,
    hpp: Long,
    laba: Long,
    ingredients: List<String>,
    addOnNote: String? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRestock: (() -> Unit)? = null,
    onWaste: (() -> Unit)? = null,
    menuIdForTestTag: Long = 0L
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isLowProdukJadi) TerracottaContainer.copy(alpha = 0.25f) else SubtleGrayBg
        ),
        border = BorderStroke(1.dp, if (isLowProdukJadi) TerracottaRed.copy(alpha = 0.45f) else OutlineWarm),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = CaramelContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = EspressoDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onEdit,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = TerracottaRed)
                    }
                }
            }

            if (!produkJadiBadge.isNullOrBlank()) {
                Surface(
                    color = if (isLowProdukJadi) AmberWarningContainer else SageGreenContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isLowProdukJadi) AmberWarning.copy(alpha = 0.45f) else SageGreen.copy(alpha = 0.35f)
                    )
                ) {
                    Text(
                        text = produkJadiBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLowProdukJadi) AmberWarning else EmeraldDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetricMiniLabel("Harga Jual", CurrencyFormatter.formatRupiah(hargaJual), CaramelAccent)
                MetricMiniLabel(if (isProdukJadi) "Modal / Pcs" else "HPP", CurrencyFormatter.formatRupiah(hpp), TextSecondaryMocha)
                MetricMiniLabel("Laba Kotor", CurrencyFormatter.formatRupiah(laba), if (laba >= 0) SageGreen else TerracottaRed)
            }

            if (ingredients.isNotEmpty()) {
                Text(
                    text = "Resep: ${ingredients.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
            }
            if (!addOnNote.isNullOrBlank()) {
                Text(
                    text = addOnNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isProdukJadi) TextSecondaryMocha else CaramelAccent,
                    fontWeight = FontWeight.Medium
                )
            }

            if (isProdukJadi && (onRestock != null || onWaste != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onRestock != null) {
                        Button(
                            onClick = onRestock,
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("restock_menu_$menuIdForTestTag")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ Restock", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (onWaste != null) {
                        OutlinedButton(
                            onClick = onWaste,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                            border = BorderStroke(1.dp, AmberWarning),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("waste_menu_$menuIdForTestTag")
                        ) {
                            Icon(Icons.Filled.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("- Waste", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniLabel(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondaryMocha)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = color
        )
    }
}

@Composable
private fun EmptyMenuPlaceholder(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Coffee, contentDescription = null, tint = TextSecondaryMocha, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondaryMocha)
        }
    }
}
