package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalFocusManager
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
import com.example.data.local.entity.MenuWithResep
import com.example.ui.components.CenteredMaxWidthContainer
import com.example.ui.components.QiloCompactTextField
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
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

    var pendingDeleteMenuId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteAddOnId by rememberSaveable { mutableStateOf<Long?>(null) }
    var portraitShowForm by rememberSaveable { mutableStateOf(false) }

    val pendingDeleteMenu = remember(uiState.menuList, pendingDeleteMenuId) {
        pendingDeleteMenuId?.let { id -> uiState.menuList.firstOrNull { it.menu.id == id } }
    }
    val pendingDeleteAddOn = remember(uiState.addOnList, pendingDeleteAddOnId) {
        pendingDeleteAddOnId?.let { id -> uiState.addOnList.firstOrNull { it.addOn.id == id } }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        if (!uiState.feedbackMessage.isNullOrBlank()) {
            viewModel.clearFeedback()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SubtleGrayBg)
    ) {
        val isPortrait = qiloIsPortraitLayout(
            maxWidth.coerceAtLeast(1.dp),
            maxHeight.coerceAtLeast(1.dp)
        )

        if (isPortrait) {
            BackHandler(enabled = portraitShowForm) {
                portraitShowForm = false
            }

            Column(modifier = Modifier.fillMaxSize()) {
                MenuEditorialHeader(
                    title = if (portraitShowForm) {
                        when {
                            uiState.editingId == null && uiState.formType == MenuItemType.ADD_ON -> "Buat Add-on Baru"
                            uiState.editingId == null -> "Buat Menu Baru"
                            uiState.formType == MenuItemType.ADD_ON -> "Edit Add-on"
                            else -> "Edit Menu"
                        }
                    } else {
                        "Katalog Menu"
                    },
                    subtitle = if (portraitShowForm) {
                        when {
                            uiState.formType == MenuItemType.MENU_UTAMA && uiState.isProdukJadi ->
                                "Atur harga jual & stok produk retail"
                            uiState.formType == MenuItemType.ADD_ON ->
                                "Atur harga tambahan & resep add-on"
                            else ->
                                "Atur harga & resep untuk kalkulasi HPP"
                        }
                    } else {
                        "${uiState.menuList.size} menu • ${uiState.addOnList.size} varian add-on"
                    },
                    activeListTab = uiState.activeListTab,
                    showPortraitToggle = true,
                    portraitShowForm = portraitShowForm,
                    isEditing = uiState.editingId != null,
                    onTogglePortraitForm = { showForm ->
                        if (showForm && !portraitShowForm) {
                            if (uiState.editingId != null) {
                                viewModel.resetForm()
                            }
                            viewModel.onFormTypeChange(uiState.activeListTab)
                        }
                        portraitShowForm = showForm
                    }
                )

                CenteredMaxWidthContainer(
                    modifier = Modifier.weight(1f),
                    maxWidth = QiloResponsiveTokens.MainContentMaxWidth
                ) {
                    if (portraitShowForm) {
                        MenuRecipeFormPanel(
                            uiState = uiState,
                            viewModel = viewModel,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    } else {
                        MenuAndAddOnListPanel(
                            uiState = uiState,
                            onTabChange = viewModel::onActiveListTabChange,
                            onEditMenu = {
                                viewModel.startEditMenu(it)
                                portraitShowForm = true
                            },
                            onDeleteMenu = { pendingDeleteMenuId = it.menu.id },
                            onEditAddOn = {
                                viewModel.startEditAddOn(it)
                                portraitShowForm = true
                            },
                            onDeleteAddOn = { pendingDeleteAddOnId = it.addOn.id },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                MenuEditorialHeader(
                    title = "Katalog Menu",
                    subtitle = "${uiState.menuList.size} menu aktif • ${uiState.addOnList.size} varian add-on • ${uiState.kategoriList.size} kategori",
                    activeListTab = uiState.activeListTab,
                    showPortraitToggle = false,
                    portraitShowForm = false,
                    isEditing = uiState.editingId != null,
                    isCompact = true,
                    onTogglePortraitForm = {}
                )

                CenteredMaxWidthContainer(
                    modifier = Modifier.weight(1f),
                    maxWidth = QiloResponsiveTokens.MainContentMaxWidth
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuRecipeFormPanel(
                            uiState = uiState,
                            viewModel = viewModel,
                            isCompact = true,
                            modifier = Modifier
                                .weight(0.40f)
                                .fillMaxHeight()
                        )

                        Surface(
                            modifier = Modifier
                                .weight(0.60f)
                                .fillMaxHeight(),
                            color = CanvasWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            MenuAndAddOnListPanel(
                                uiState = uiState,
                                isCompact = true,
                                onTabChange = viewModel::onActiveListTabChange,
                                onEditMenu = viewModel::startEditMenu,
                                onDeleteMenu = { pendingDeleteMenuId = it.menu.id },
                                onEditAddOn = viewModel::startEditAddOn,
                                onDeleteAddOn = { pendingDeleteAddOnId = it.addOn.id },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteMenu?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMenuId = null },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
            containerColor = CanvasWhite,
            title = { Text("Hapus Menu?", fontWeight = FontWeight.Bold, color = InkDark) },
            text = {
                Text(
                    text = if (item.menu.isProdukJadi) {
                        "Produk retail '${item.menu.nama}' akan dihapus permanen."
                    } else {
                        "Menu '${item.menu.nama}' dan resepnya akan dihapus permanen."
                    },
                    color = InkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMenu(item)
                        pendingDeleteMenuId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMenuId = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }

    pendingDeleteAddOn?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAddOnId = null },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
            containerColor = CanvasWhite,
            title = { Text("Hapus Add-on?", fontWeight = FontWeight.Bold, color = InkDark) },
            text = {
                Text("Varian / Add-on '${item.addOn.nama}' akan dihapus permanen.", color = InkMuted)
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAddOn(item)
                        pendingDeleteAddOnId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAddOnId = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun MenuEditorialHeader(
    title: String,
    subtitle: String,
    activeListTab: MenuItemType,
    showPortraitToggle: Boolean,
    portraitShowForm: Boolean,
    isEditing: Boolean,
    isCompact: Boolean = false,
    onTogglePortraitForm: (Boolean) -> Unit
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCompact && !showPortraitToggle) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            modifier = Modifier.weight(1f)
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

                if (showPortraitToggle) {
                    if (portraitShowForm) {
                        Surface(
                            onClick = { onTogglePortraitForm(false) },
                            shape = RoundedCornerShape(12.dp),
                            color = NeutralChipSurface,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("menu_portrait_back_to_list_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali ke Daftar Menu",
                                    tint = InkDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (activeListTab == MenuItemType.ADD_ON) "Daftar Add-on" else "Daftar Menu",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkDark,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        val isAddOnTab = activeListTab == MenuItemType.ADD_ON
                        Surface(
                            onClick = { onTogglePortraitForm(true) },
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("menu_portrait_new_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isEditing || !isAddOnTab) {
                                    Icon(
                                        imageVector = if (isEditing) Icons.Filled.Edit else Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        isEditing -> "Lanjut Edit"
                                        isAddOnTab -> "+ Add-on"
                                        else -> "Menu Baru"
                                    },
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
            HorizontalDivider(color = BorderLight)
        }
    }
}

@Composable
private fun qiloMenuFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = BorderLight,
    focusedContainerColor = CanvasWhite,
    unfocusedContainerColor = SubtleGrayBg,
    errorContainerColor = SubtleGrayBg,
    focusedLabelColor = EmeraldPrimary,
    unfocusedLabelColor = InkMuted
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuRecipeFormPanel(
    uiState: MenuUiState,
    viewModel: MenuViewModel,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    var bahanDropdownExpanded by rememberSaveable { mutableStateOf(false) }
    val selectedBahanLabel = uiState.selectedBahanForAdd?.let {
        "${it.nama} (${it.satuan})"
    }.orEmpty()
    var bahanSearchText by remember(selectedBahanLabel) { mutableStateOf(selectedBahanLabel) }
    var isBahanFiltering by remember(selectedBahanLabel) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var showKategoriSheet by rememberSaveable { mutableStateOf(false) }
    var showAddKategoriDialog by rememberSaveable { mutableStateOf(false) }
    var editingKategoriId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingKategoriId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingKategori = remember(uiState.kategoriList, editingKategoriId) {
        editingKategoriId?.let { id -> uiState.kategoriList.firstOrNull { it.id == id } }
    }
    val deletingKategori = remember(uiState.kategoriList, deletingKategoriId) {
        deletingKategoriId?.let { id -> uiState.kategoriList.firstOrNull { it.id == id } }
    }

    val isProdukJadiMode = uiState.formType == MenuItemType.MENU_UTAMA && uiState.isProdukJadi
    val fieldColors = qiloMenuFieldColors()
    val fieldShape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp)

    Surface(
        modifier = modifier,
        color = CanvasWhite,
        shape = RoundedCornerShape(if (isCompact) 14.dp else 16.dp),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompact) 12.dp else 16.dp,
                        vertical = if (isCompact) 8.dp else 14.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 30.dp else 38.dp)
                        .clip(RoundedCornerShape(if (isCompact) 8.dp else 10.dp))
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isProdukJadiMode) Icons.Outlined.Inventory2 else Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(if (isCompact) 16.dp else 20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            uiState.editingId == null && uiState.formType == MenuItemType.ADD_ON -> "Buat Add-on Baru"
                            uiState.editingId == null -> "Buat Menu Baru"
                            uiState.formType == MenuItemType.ADD_ON -> "Edit Add-on"
                            isProdukJadiMode -> "Edit Produk Retail"
                            else -> "Edit Produk Olahan"
                        },
                        fontSize = if (isCompact) 13.5.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Text(
                        text = when {
                            isProdukJadiMode -> "Input stok, modal & harga jual produk retail"
                            uiState.formType == MenuItemType.ADD_ON -> "Atur komposisi resep & harga tambahan add-on"
                            else -> "Atur komposisi resep & kalkulasi HPP"
                        },
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (uiState.editingId != null) {
                    Surface(
                        onClick = viewModel::resetForm,
                        shape = RoundedCornerShape(if (isCompact) 8.dp else 10.dp),
                        color = TerracottaContainer.copy(alpha = 0.7f),
                        modifier = Modifier.heightIn(min = if (isCompact) 30.dp else 38.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 8.dp else 10.dp,
                                vertical = if (isCompact) 4.dp else 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Batal Edit",
                                tint = TerracottaRed,
                                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                            )
                            Text(
                                text = "Batal",
                                fontSize = if (isCompact) 11.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TerracottaRed
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderLight)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(if (isCompact) 10.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 12.dp)
            ) {
                // Pilihan Jenis Menu Utama: Produk Olahan vs Produk Retail
                if (uiState.formType == MenuItemType.MENU_UTAMA) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)) {
                        Text(
                            text = "Jenis Produk",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                        ) {
                            Surface(
                                onClick = { viewModel.onIsProdukJadiChange(false) },
                                color = if (!uiState.isProdukJadi) MintContainer else SubtleGrayBg,
                                shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (!uiState.isProdukJadi) EmeraldPrimary else BorderLight
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isCompact) 36.dp else 48.dp)
                                    .testTag("menu_mode_racikan")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = 8.dp,
                                        vertical = if (isCompact) 5.dp else 8.dp
                                    ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Produk Olahan",
                                        fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!uiState.isProdukJadi) EmeraldDeep else InkDark,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Pakai Resep",
                                        fontSize = if (isCompact) 10.sp else 11.sp,
                                        color = if (!uiState.isProdukJadi) EmeraldPrimary else InkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Surface(
                                onClick = { viewModel.onIsProdukJadiChange(true) },
                                color = if (uiState.isProdukJadi) MintContainer else SubtleGrayBg,
                                shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.isProdukJadi) EmeraldPrimary else BorderLight
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isCompact) 36.dp else 48.dp)
                                    .testTag("menu_mode_produk_jadi")
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = 8.dp,
                                        vertical = if (isCompact) 5.dp else 8.dp
                                    ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Produk Retail",
                                        fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (uiState.isProdukJadi) EmeraldDeep else InkDark,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Tanpa Racikan",
                                        fontSize = if (isCompact) 10.sp else 11.sp,
                                        color = if (uiState.isProdukJadi) EmeraldPrimary else InkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                QiloCompactTextField(
                    value = uiState.namaInput,
                    onValueChange = viewModel::onNamaChange,
                    isCompact = isCompact,
                    label = {
                        Text(
                            when {
                                uiState.formType == MenuItemType.ADD_ON -> "Nama Varian / Add-on"
                                uiState.isProdukJadi -> "Nama Produk Retail"
                                else -> "Nama Menu"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when {
                                uiState.formType == MenuItemType.ADD_ON -> "Misal: Extra Espresso Shot"
                                uiState.isProdukJadi -> "Misal: Teh Botol, Air Mineral"
                                else -> "Misal: Caramel Macchiato"
                            }
                        )
                    },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_name_input")
                )

                if (uiState.formType == MenuItemType.MENU_UTAMA) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            QiloCompactTextField(
                                value = uiState.kategoriInput,
                                onValueChange = {},
                                isCompact = isCompact,
                                readOnly = true,
                                enabled = false,
                                label = { Text("Kategori") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Category,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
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
                                shape = fieldShape,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(fieldShape)
                                    .clickable { showKategoriSheet = true }
                                    .testTag("menu_kategori_selector")
                            )
                        }

                        OutlinedButton(
                            onClick = { showAddKategoriDialog = true },
                            shape = fieldShape,
                            border = BorderStroke(1.dp, EmeraldPrimary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CanvasWhite,
                                contentColor = EmeraldPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .padding(top = if (isCompact) 2.dp else 4.dp)
                                .height(if (isCompact) 38.dp else 54.dp)
                                .testTag("menu_add_kategori_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah Kategori",
                                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Tambah",
                                fontSize = if (isCompact) 12.sp else 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                QiloCompactTextField(
                    value = uiState.hargaJualInput,
                    onValueChange = viewModel::onHargaJualChange,
                    isCompact = isCompact,
                    label = {
                        Text(
                            if (uiState.formType == MenuItemType.MENU_UTAMA) "Harga Jual (Rp)"
                            else "Harga Tambahan (Rp)"
                        )
                    },
                    placeholder = { Text(if (isProdukJadiMode) "5000" else "25000") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_price_input")
                )

                if (uiState.formType == MenuItemType.MENU_UTAMA && !uiState.isProdukJadi) {
                    Surface(
                        color = SubtleGrayBg,
                        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(if (isCompact) 9.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pilihan Add-on / Topping",
                                        fontSize = if (isCompact) 12.sp else 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                    Text(
                                        text = if (uiState.hasAddOn) {
                                            "Kasir memilih add-on saat menu ditekan"
                                        } else {
                                            "Langsung masuk keranjang saat ditekan"
                                        },
                                        fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                                        color = InkMuted
                                    )
                                }
                                Switch(
                                    checked = uiState.hasAddOn,
                                    onCheckedChange = viewModel::onHasAddOnChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = EmeraldPrimary
                                    ),
                                    modifier = Modifier.testTag("menu_has_addon_switch")
                                )
                            }

                            if (uiState.hasAddOn) {
                                HorizontalDivider(color = BorderLight)
                                if (uiState.addOnList.isEmpty()) {
                                    Text(
                                        text = "Belum ada data Varian / Add-on. Buat terlebih dahulu di tab Varian & Add-on.",
                                        fontSize = 12.sp,
                                        color = InkMuted
                                    )
                                } else {
                                    Text(
                                        text = "Pilih Add-on yang Berlaku:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkDark
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        uiState.addOnList.forEach { addOnItem ->
                                            val checked = addOnItem.addOn.id in uiState.selectedAddOnIds
                                            Surface(
                                                color = if (checked) MintContainer else CanvasWhite,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (checked) EmeraldPrimary else BorderLight
                                                ),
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
                                                        onCheckedChange = { viewModel.onToggleMenuAddOn(addOnItem.addOn.id) },
                                                        colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary)
                                                    )
                                                    Text(
                                                        text = addOnItem.addOn.nama,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = InkDark,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = "+${CurrencyFormatter.formatRupiah(addOnItem.addOn.hargaTambahan)}",
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = EmeraldDeep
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

                HorizontalDivider(color = BorderLight)

                if (isProdukJadiMode) {
                    Text(
                        text = "Stok & Harga Modal (Per Pcs)",
                        fontSize = if (isCompact) 12.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )

                    QiloCompactTextField(
                        value = uiState.hppLangsungInput,
                        onValueChange = viewModel::onHppLangsungChange,
                        isCompact = isCompact,
                        label = { Text("Harga Modal / Beli per Pcs (Rp)") },
                        placeholder = { Text("3200") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("produk_jadi_hpp_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                    ) {
                        QiloCompactTextField(
                            value = uiState.stokLangsungInput,
                            onValueChange = viewModel::onStokLangsungChange,
                            isCompact = isCompact,
                            label = {
                                Text(if (uiState.editingId == null) "Stok Awal (Pcs)" else "Stok Saat Ini (Pcs)")
                            },
                            placeholder = { Text("24") },
                            singleLine = true,
                            shape = fieldShape,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("produk_jadi_stok_input")
                        )

                        QiloCompactTextField(
                            value = uiState.stokMinimumLangsungInput,
                            onValueChange = viewModel::onStokMinimumLangsungChange,
                            isCompact = isCompact,
                            label = { Text("Batas Min (Pcs)") },
                            supportingText = { Text("Masuk Menipis jika ≤ angka ini") },
                            placeholder = { Text("5") },
                            singleLine = true,
                            shape = fieldShape,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("produk_jadi_min_stok_input")
                        )
                    }
                } else {
                    Text(
                        text = "Komposisi Bahan Baku (Per 1 Porsi)",
                        fontSize = if (isCompact) 12.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )

                    val filteredBahan = remember(uiState.allBahan, bahanSearchText, isBahanFiltering) {
                        val q = bahanSearchText.trim()
                        if (!isBahanFiltering || q.isEmpty()) {
                            uiState.allBahan
                        } else {
                            uiState.allBahan.filter {
                                it.nama.contains(q, ignoreCase = true) ||
                                    it.satuan.contains(q, ignoreCase = true)
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = bahanDropdownExpanded && uiState.allBahan.isNotEmpty(),
                        onExpandedChange = { nextExpanded ->
                            if (uiState.allBahan.isNotEmpty()) {
                                bahanDropdownExpanded = nextExpanded
                                if (nextExpanded) {
                                    isBahanFiltering = false
                                } else {
                                    isBahanFiltering = false
                                    bahanSearchText = selectedBahanLabel
                                }
                            }
                        }
                    ) {
                        QiloCompactTextField(
                            value = if (uiState.allBahan.isEmpty()) "" else bahanSearchText,
                            onValueChange = { query ->
                                if (uiState.allBahan.isNotEmpty()) {
                                    bahanSearchText = query
                                    isBahanFiltering = true
                                    if (!bahanDropdownExpanded) {
                                        bahanDropdownExpanded = true
                                    }
                                }
                            },
                            isCompact = isCompact,
                            readOnly = uiState.allBahan.isEmpty(),
                            enabled = uiState.allBahan.isNotEmpty(),
                            singleLine = true,
                            label = { Text("Pilih Bahan Baku") },
                            placeholder = {
                                Text(
                                    if (uiState.allBahan.isEmpty()) {
                                        "Belum ada bahan baku"
                                    } else {
                                        "Cari nama atau satuan bahan..."
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = if (bahanDropdownExpanded) EmeraldPrimary else InkMuted,
                                    modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
                                )
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (bahanSearchText.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                bahanSearchText = ""
                                                isBahanFiltering = true
                                                viewModel.clearSelectedBahanForRecipe()
                                                if (uiState.allBahan.isNotEmpty()) {
                                                    bahanDropdownExpanded = true
                                                }
                                            },
                                            modifier = if (isCompact) Modifier.size(28.dp) else Modifier
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = "Hapus pencarian bahan",
                                                tint = InkMuted,
                                                modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                                            )
                                        }
                                    }
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = bahanDropdownExpanded)
                                }
                            },
                            shape = fieldShape,
                            colors = fieldColors,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                                .testTag("recipe_bahan_search_input")
                        )

                        ExposedDropdownMenu(
                            expanded = bahanDropdownExpanded && uiState.allBahan.isNotEmpty(),
                            onDismissRequest = {
                                bahanDropdownExpanded = false
                                isBahanFiltering = false
                                bahanSearchText = selectedBahanLabel
                            },
                            containerColor = CanvasWhite,
                            modifier = Modifier.heightIn(max = 260.dp)
                        ) {
                            if (filteredBahan.isEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Bahan \"$bahanSearchText\" tidak ditemukan",
                                            color = InkMuted,
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {},
                                    enabled = false
                                )
                            } else {
                                filteredBahan.forEach { bahan ->
                                    val isCurrent = bahan.id == uiState.selectedBahanForAdd?.id
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${bahan.nama} (${bahan.satuan})",
                                                    color = if (isCurrent) EmeraldDeep else InkDark,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = CurrencyFormatter.formatRupiah(bahan.hargaModalPerSatuan),
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 12.sp,
                                                    color = if (isCurrent) EmeraldDeep else InkMuted
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.onSelectBahanForRecipe(bahan)
                                            bahanSearchText = "${bahan.nama} (${bahan.satuan})"
                                            isBahanFiltering = false
                                            bahanDropdownExpanded = false
                                            focusManager.clearFocus()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val unitLabel = uiState.selectedBahanForAdd?.satuan ?: "gram/pcs"
                        QiloCompactTextField(
                            value = uiState.takaranInput,
                            onValueChange = viewModel::onTakaranChange,
                            isCompact = isCompact,
                            label = { Text("Takaran ($unitLabel)") },
                            placeholder = { Text("18") },
                            singleLine = true,
                            shape = fieldShape,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recipe_qty_input")
                        )

                        Button(
                            onClick = viewModel::addIngredientToRecipe,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDeep,
                                contentColor = Color.White
                            ),
                            shape = fieldShape,
                            contentPadding = PaddingValues(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .padding(top = if (isCompact) 2.dp else 4.dp)
                                .height(if (isCompact) 38.dp else 54.dp)
                                .testTag("add_ingredient_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(if (isCompact) 16.dp else 18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah", fontSize = if (isCompact) 12.sp else 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (uiState.resepDraft.isNotEmpty()) {
                        Surface(
                            color = SubtleGrayBg,
                            shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isCompact) 8.dp else 10.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                            ) {
                                uiState.resepDraft.forEachIndexed { index, item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.bahan.nama,
                                                fontSize = if (isCompact) 12.sp else 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = InkDark
                                            )
                                            Text(
                                                text = "${CurrencyFormatter.formatStok(item.jumlahPakai, item.bahan.satuan)} • Modal ${CurrencyFormatter.formatRupiah(item.subtotalModal)}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                                                color = InkMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeIngredientFromRecipe(item.bahan.id) },
                                            modifier = if (isCompact) Modifier.size(30.dp) else Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Hapus bahan dari resep",
                                                tint = TerracottaRed,
                                                modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
                                            )
                                        }
                                    }
                                    if (index < uiState.resepDraft.lastIndex) {
                                        HorizontalDivider(color = BorderLight)
                                    }
                                }
                            }
                        }
                    }
                }

                // Kartu Kalkulasi HPP & Laba Kotor Real-time
                val isProfitable = uiState.estimasiLabaKotor >= 0L
                Surface(
                    color = if (isProfitable) MintContainer else TerracottaContainer,
                    shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isProfitable) EmeraldPrimary.copy(alpha = 0.35f) else TerracottaRed.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(if (isCompact) 9.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isProdukJadiMode) "Harga Modal / Pcs" else "Estimasi HPP / Porsi",
                                fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                color = InkDark
                            )
                            Text(
                                text = CurrencyFormatter.formatRupiah(uiState.estimasiHpp),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isProdukJadiMode) "Laba Kotor per Pcs" else "Estimasi Laba Kotor",
                                fontSize = if (isCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfitable) EmeraldDeep else TerracottaRed
                            )
                            Text(
                                text = "${CurrencyFormatter.formatRupiah(uiState.estimasiLabaKotor)} (${String.format(Locale.US, "%.1f", uiState.marginPersen)}%)",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = if (isCompact) 12.sp else 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfitable) EmeraldDeep else TerracottaRed
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderLight)

            Box(modifier = Modifier.padding(if (isCompact) 10.dp else 14.dp)) {
                val saveTargetLabel = when {
                    uiState.formType == MenuItemType.ADD_ON -> "Add-on"
                    isProdukJadiMode -> "Produk Retail"
                    else -> "Produk Olahan"
                }
                Button(
                    onClick = viewModel::saveItem,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 40.dp else 50.dp)
                        .testTag("save_menu_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(if (isCompact) 16.dp else 18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.editingId == null) "Simpan $saveTargetLabel" else "Perbarui $saveTargetLabel",
                        fontSize = if (isCompact) 13.sp else 14.5.sp,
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
            sheetMaxWidth = QiloResponsiveTokens.BottomSheetMaxWidth,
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
                        modifier = Modifier.minimumInteractiveComponentSize()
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
                                    onClick = { editingKategoriId = kat.id },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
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
                                    onClick = { deletingKategoriId = kat.id },
                                    enabled = canDelete,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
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
        var newKategoriName by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddKategoriDialog = false },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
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
                    shape = fieldShape,
                    colors = fieldColors,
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
                    Text("Tambah", fontWeight = FontWeight.Bold)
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
        var editName by rememberSaveable(kat.id) { mutableStateOf(kat.nama) }
        AlertDialog(
            onDismissRequest = { editingKategoriId = null },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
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
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameKategori(kat, editName)
                        editingKategoriId = null
                    },
                    enabled = editName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingKategoriId = null }) {
                    Text("Batal", color = InkMuted)
                }
            }
        )
    }

    deletingKategori?.let { kat ->
        AlertDialog(
            onDismissRequest = { deletingKategoriId = null },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(480.dp),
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
                        deletingKategoriId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingKategoriId = null }) {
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
    onEditAddOn: (AddOnWithResep) -> Unit,
    onDeleteAddOn: (AddOnWithResep) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf("Semua") }

    val searchExpanded = showSearchBar || searchQuery.isNotEmpty()
    val categoryChips = remember(uiState.kategoriList, uiState.menuList) {
        val names = buildList {
            add("Semua")
            uiState.kategoriList.forEach { if (it.nama.isNotBlank()) add(it.nama) }
            uiState.menuList.forEach {
                val kat = it.menu.kategori.trim()
                if (kat.isNotBlank() && kat !in this) add(kat)
            }
        }
        names
    }

    val filteredMenus = remember(uiState.menuList, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        uiState.menuList.filter { mwr ->
            val matchCat = selectedCategory == "Semua" ||
                mwr.menu.kategori.equals(selectedCategory, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                mwr.menu.nama.contains(q, ignoreCase = true) ||
                mwr.menu.kategori.contains(q, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    val filteredAddOns = remember(uiState.addOnList, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) uiState.addOnList
        else uiState.addOnList.filter { it.addOn.nama.contains(q, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Qilo Underline Navigation Tabs (konsisten dengan HistoriScreen)
        Surface(color = CanvasWhite, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    MenuItemType.entries.forEach { tab ->
                        val isSelected = uiState.activeListTab == tab
                        val count = if (tab == MenuItemType.MENU_UTAMA) uiState.menuList.size else uiState.addOnList.size
                        val tabIcon = if (tab == MenuItemType.MENU_UTAMA) {
                            Icons.Outlined.Coffee
                        } else {
                            Icons.Outlined.AddCircleOutline
                        }
                        val labelText = if (tab == MenuItemType.MENU_UTAMA) {
                            "Menu Utama ($count)"
                        } else {
                            "Varian & Add-on ($count)"
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (isCompact) 36.dp else 48.dp)
                                .clickable { onTabChange(tab) }
                                .testTag("menu_list_tab_${tab.name}"),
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
                                    text = labelText,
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
                HorizontalDivider(color = BorderLight)
            }
        }

        // Control Bar: Filter Kategori (untuk Menu Utama) + Tombol Cari
        Surface(color = CanvasWhite, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompact) 10.dp else 12.dp,
                        vertical = if (isCompact) 6.dp else 8.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                ) {
                    if (uiState.activeListTab == MenuItemType.MENU_UTAMA) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            categoryChips.forEach { katName ->
                                val isSelected = selectedCategory == katName
                                Surface(
                                    onClick = { selectedCategory = katName },
                                    color = if (isSelected) MintContainer else SubtleGrayBg,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) EmeraldPrimary else BorderLight
                                    )
                                ) {
                                    Text(
                                        text = katName,
                                        fontSize = if (isCompact) 11.5.sp else 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) EmeraldDeep else InkMuted,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(
                                            horizontal = if (isCompact) 10.dp else 12.dp,
                                            vertical = if (isCompact) 5.dp else 7.dp
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Daftar Tambahan & Topping",
                            fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        onClick = {
                            if (searchExpanded) {
                                searchQuery = ""
                                showSearchBar = false
                            } else {
                                showSearchBar = true
                            }
                        },
                        color = if (searchExpanded) MintContainer else SubtleGrayBg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (searchExpanded) EmeraldPrimary else BorderLight
                        ),
                        modifier = Modifier
                            .size(if (isCompact) 32.dp else 38.dp)
                            .testTag("menu_search_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Cari Menu",
                                tint = if (searchExpanded) EmeraldDeep else InkDark,
                                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = searchExpanded) {
                    QiloCompactTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        isCompact = isCompact,
                        placeholder = {
                            Text(
                                if (uiState.activeListTab == MenuItemType.MENU_UTAMA) {
                                    "Cari nama menu atau kategori..."
                                } else {
                                    "Cari nama varian / add-on..."
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(if (isCompact) 16.dp else 20.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    showSearchBar = false
                                },
                                modifier = if (isCompact) Modifier.size(28.dp) else Modifier
                            ) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = "Tutup Pencarian",
                                    tint = InkMuted,
                                    modifier = Modifier.size(if (isCompact) 16.dp else 20.dp)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                        colors = qiloMenuFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input")
                    )
                }
            }
        }
        HorizontalDivider(color = BorderLight)

        val gridPadH = if (isCompact) 9.dp else 12.dp
        val gridPadV = if (isCompact) 7.dp else 8.dp
        val gridSpace = if (isCompact) 6.dp else 8.dp

        if (uiState.activeListTab == MenuItemType.MENU_UTAMA) {
            if (filteredMenus.isEmpty()) {
                val emptyMessage = if (uiState.menuList.isEmpty()) {
                    "Belum ada Menu Utama. Ketuk Menu Baru untuk membuat katalog pertama Anda."
                } else {
                    "Tidak ada menu yang cocok dengan pencarian atau kategori."
                }
                EmptyMenuPlaceholder(emptyMessage)
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
                    val useTwoColumns = safeMaxWidth >= if (isCompact) 430.dp else 520.dp
                    val renderMenuCard: @Composable (MenuWithResep) -> Unit = { mwr ->
                        val menu = mwr.menu
                        val hpp = if (menu.isProdukJadi) {
                            menu.hppLangsung
                        } else {
                            mwr.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                        }
                        val laba = menu.hargaJual - hpp
                        val marginPersen = if (menu.hargaJual > 0L) {
                            (laba.toDouble() / menu.hargaJual.toDouble()) * 100.0
                        } else 0.0
                        val stokCountText = if (menu.stokLangsung % 1.0 == 0.0) {
                            menu.stokLangsung.toInt().toString()
                        } else {
                            String.format(Locale.US, "%.1f", menu.stokLangsung)
                        }
                        val isLowStock = menu.isProdukJadi && menu.stokLangsung <= menu.stokMinimumLangsung + 1e-6
                        val produkJadiBadgeText = if (menu.isProdukJadi) {
                            "Stok $stokCountText pcs"
                        } else null
                        val addOnInfo = if (!menu.isProdukJadi && menu.hasAddOn && mwr.allowedAddOns.isNotEmpty()) {
                            "Add-on: ${mwr.allowedAddOns.joinToString(", ") { it.nama }}"
                        } else null
                        QiloMenuCatalogCard(
                            title = menu.nama,
                            categoryBadge = menu.kategori,
                            produkJadiBadge = produkJadiBadgeText,
                            isLowProdukJadi = isLowStock,
                            isProdukJadi = menu.isProdukJadi,
                            isAddOn = false,
                            hargaJual = menu.hargaJual,
                            hpp = hpp,
                            laba = laba,
                            marginPersen = marginPersen,
                            ingredients = if (menu.isProdukJadi) emptyList() else mwr.resepList.map {
                                "${it.bahan.nama}: ${CurrencyFormatter.formatStok(it.resep.jumlahPakai, it.bahan.satuan)}"
                            },
                            addOnNote = addOnInfo,
                            isCompact = isCompact,
                            onEdit = { onEditMenu(mwr) },
                            onDelete = { onDeleteMenu(mwr) }
                        )
                    }

                    if (useTwoColumns) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = gridPadH, vertical = gridPadV),
                            verticalArrangement = Arrangement.spacedBy(gridSpace),
                            horizontalArrangement = Arrangement.spacedBy(gridSpace),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItems(filteredMenus, key = { it.menu.id }) { mwr ->
                                renderMenuCard(mwr)
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = gridPadH, vertical = gridPadV),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredMenus, key = { it.menu.id }) { mwr ->
                                renderMenuCard(mwr)
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredAddOns.isEmpty()) {
                val emptyMessage = if (uiState.addOnList.isEmpty()) {
                    "Belum ada Varian / Add-on. Ketuk + Add-on untuk membuat tambahan atau topping baru."
                } else {
                    "Tidak ada varian / add-on yang cocok."
                }
                EmptyMenuPlaceholder(emptyMessage)
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
                    val useTwoColumns = safeMaxWidth >= if (isCompact) 430.dp else 520.dp
                    val renderAddOnCard: @Composable (AddOnWithResep) -> Unit = { aor ->
                        val hpp = aor.resepList.sumOf { it.resep.jumlahPakai * it.bahan.hargaModalPerSatuan }.roundToLong()
                        val laba = aor.addOn.hargaTambahan - hpp
                        val marginPersen = if (aor.addOn.hargaTambahan > 0L) {
                            (laba.toDouble() / aor.addOn.hargaTambahan.toDouble()) * 100.0
                        } else 0.0
                        QiloMenuCatalogCard(
                            title = aor.addOn.nama,
                            categoryBadge = "Add-on",
                            isProdukJadi = false,
                            isAddOn = true,
                            hargaJual = aor.addOn.hargaTambahan,
                            hpp = hpp,
                            laba = laba,
                            marginPersen = marginPersen,
                            ingredients = aor.resepList.map {
                                "${it.bahan.nama}: ${CurrencyFormatter.formatStok(it.resep.jumlahPakai, it.bahan.satuan)}"
                            },
                            isCompact = isCompact,
                            onEdit = { onEditAddOn(aor) },
                            onDelete = { onDeleteAddOn(aor) }
                        )
                    }

                    if (useTwoColumns) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = gridPadH, vertical = gridPadV),
                            verticalArrangement = Arrangement.spacedBy(gridSpace),
                            horizontalArrangement = Arrangement.spacedBy(gridSpace),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItems(filteredAddOns, key = { it.addOn.id }) { aor ->
                                renderAddOnCard(aor)
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = gridPadH, vertical = gridPadV),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredAddOns, key = { it.addOn.id }) { aor ->
                                renderAddOnCard(aor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QiloMenuCatalogCard(
    title: String,
    categoryBadge: String,
    produkJadiBadge: String? = null,
    isLowProdukJadi: Boolean = false,
    isProdukJadi: Boolean = false,
    isAddOn: Boolean = false,
    hargaJual: Long,
    hpp: Long,
    laba: Long,
    marginPersen: Double,
    ingredients: List<String>,
    addOnNote: String? = null,
    isCompact: Boolean = false,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = CanvasWhite,
        shape = RoundedCornerShape(if (isCompact) 11.dp else 12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLowProdukJadi) TerracottaRed.copy(alpha = 0.45f) else BorderLight
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isCompact) 9.dp else 11.dp,
                vertical = if (isCompact) 7.dp else 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 6.dp)
        ) {
            // Top Row: Compact Icon + Title & Chips + Edit/Delete Icon Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isCompact) 28.dp else 32.dp)
                        .clip(RoundedCornerShape(if (isCompact) 8.dp else 9.dp))
                        .background(
                            when {
                                isLowProdukJadi -> TerracottaContainer
                                isAddOn -> NeutralChipSurface
                                else -> MintContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isProdukJadi -> Icons.Outlined.Inventory2
                            isAddOn -> Icons.Outlined.AddCircleOutline
                            else -> Icons.Outlined.Coffee
                        },
                        contentDescription = null,
                        tint = when {
                            isLowProdukJadi -> TerracottaRed
                            isAddOn -> InkDark
                            else -> EmeraldDeep
                        },
                        modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = if (isCompact) 12.5.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = NeutralChipSurface,
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = categoryBadge,
                                fontSize = if (isCompact) 9.sp else 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkDark,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        if (!produkJadiBadge.isNullOrBlank()) {
                            Surface(
                                color = if (isLowProdukJadi) AmberWarningContainer else MintContainer,
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(
                                    text = produkJadiBadge,
                                    fontSize = if (isCompact) 9.sp else 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLowProdukJadi) AmberWarning else EmeraldDeep,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    if (ingredients.isNotEmpty() || !addOnNote.isNullOrBlank()) {
                        val subSummary = buildList {
                            if (ingredients.isNotEmpty()) add("Resep: ${ingredients.joinToString(", ")}")
                            if (!addOnNote.isNullOrBlank()) add(addOnNote)
                        }.joinToString(" • ")
                        Text(
                            text = subSummary,
                            fontSize = if (isCompact) 10.sp else 11.sp,
                            color = if (!addOnNote.isNullOrBlank() && ingredients.isEmpty()) EmeraldDeep else InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onEdit,
                        shape = RoundedCornerShape(if (isCompact) 7.dp else 8.dp),
                        color = MintContainer,
                        modifier = Modifier.size(if (isCompact) 30.dp else 36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onDelete,
                        shape = RoundedCornerShape(if (isCompact) 7.dp else 8.dp),
                        color = TerracottaContainer,
                        modifier = Modifier.size(if (isCompact) 30.dp else 36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Hapus",
                                tint = TerracottaRed,
                                modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                            )
                        }
                    }
                }
            }

            // Compact 3-Metric Strip (Harga / HPP / Laba)
            Surface(
                color = SubtleGrayBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, BorderLight.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(
                            horizontal = if (isCompact) 8.dp else 10.dp,
                            vertical = if (isCompact) 4.dp else 5.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QiloMenuMetricCell(
                        label = if (isAddOn) "Tambahan" else "Harga",
                        value = CurrencyFormatter.formatRupiah(hargaJual),
                        valueColor = EmeraldDeep,
                        isCompact = isCompact,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        color = BorderLight,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = if (isCompact) 4.dp else 6.dp)
                    )
                    QiloMenuMetricCell(
                        label = if (isProdukJadi) "Modal/Pcs" else "HPP",
                        value = CurrencyFormatter.formatRupiah(hpp),
                        valueColor = InkDark,
                        isCompact = isCompact,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        color = BorderLight,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = if (isCompact) 4.dp else 6.dp)
                    )
                    QiloMenuMetricCell(
                        label = "Laba (${String.format(Locale.US, "%.0f", marginPersen)}%)",
                        value = CurrencyFormatter.formatRupiah(laba),
                        valueColor = if (laba >= 0L) EmeraldPrimary else TerracottaRed,
                        isCompact = isCompact,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QiloMenuMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            fontSize = if (isCompact) 9.5.sp else 10.sp,
            color = InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 10.5.sp else 12.sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyMenuPlaceholder(message: String) {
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
                    imageVector = Icons.Filled.Coffee,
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
