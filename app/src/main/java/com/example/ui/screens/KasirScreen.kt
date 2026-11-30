package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.MenuWithResep
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CardSurfaceLight
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineWarm
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.SubtleGrayBg
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaRed
import com.example.ui.theme.TextSecondaryMocha
import com.example.ui.theme.WarmCreamSurface
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.MenuCardUi
import com.example.ui.viewmodel.OrderType
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirScreen(
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedMenuForAddOn by remember { mutableStateOf<MenuWithResep?>(null) }
    var editingCartItem by remember { mutableStateOf<CartItem?>(null) }
    var showHoldInputDialog by remember { mutableStateOf(false) }
    var showHoldListDialog by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(uiState.pengaturanToko.defaultKasirGrid) }

    LaunchedEffect(uiState.pengaturanToko.defaultKasirGrid) {
        isGridView = uiState.pengaturanToko.defaultKasirGrid
    }

    val qtyByMenuId = remember(uiState.cartItems) {
        uiState.cartItems.groupBy { it.menuWithResep.menu.id }
            .mapValues { (_, items) -> items.sumOf { it.qty } }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(uiState.cartItems.isEmpty()) {
        if (uiState.cartItems.isEmpty()) {
            showCartSheet = false
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

        if (isPortrait) {
            // MODE PORTRAIT: Daftar Menu Full-Width + Sticky Cart Bar di Bawah
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            placeholder = { Text("Cari menu...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari Menu", tint = TextSecondaryMocha) },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Hapus Pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CardSurfaceLight,
                                unfocusedContainerColor = CardSurfaceLight,
                                unfocusedBorderColor = OutlineWarm,
                                focusedBorderColor = SageGreen
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kasir_search_input")
                        )

                        OutlinedButton(
                            onClick = { showHoldListDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SageGreenContainer,
                                contentColor = EmeraldDeep
                            ),
                            border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("open_hold_list_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.holdOrders.isNotEmpty()) {
                                        Badge(containerColor = SageGreen, contentColor = Color.White) {
                                            Text("${uiState.holdOrders.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Bookmarks, contentDescription = "Daftar Hold", modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hold", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(uiState.categories) { kat ->
                                val isSelected = uiState.selectedKategori == kat
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.onSelectKategori(kat) },
                                    label = {
                                        Text(
                                            text = kat,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = Color.Transparent,
                                        selectedBorderColor = SageGreen.copy(alpha = 0.45f)
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = WarmCreamSurface,
                                        labelColor = EspressoDark,
                                        selectedContainerColor = SageGreenContainer,
                                        selectedLabelColor = EmeraldDeep
                                    )
                                )
                            }
                        }

                        Surface(
                            color = CardSurfaceLight,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Surface(
                                    color = if (isGridView) SageGreenContainer else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isGridView = true }
                                        .testTag("toggle_grid_view")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = "Tampilan Grid",
                                            tint = if (isGridView) EmeraldDeep else TextSecondaryMocha,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Surface(
                                    color = if (!isGridView) SageGreenContainer else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isGridView = false }
                                        .testTag("toggle_list_view")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.ViewList,
                                            contentDescription = "Tampilan List Garis",
                                            tint = if (!isGridView) EmeraldDeep else TextSecondaryMocha,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    MenuBrowserContent(
                        uiState = uiState,
                        isGridView = isGridView,
                        qtyByMenuId = qtyByMenuId,
                        onMenuClick = { card ->
                            val menu = card.menuWithResep
                            val allowedIds = menu.allowedAddOns.map { it.id }.toSet()
                            val menuSpecificAddOns = uiState.allAddOns.filter { it.addOn.id in allowedIds }
                            if (!card.isTersedia) {
                                viewModel.addItemToCart(menu, emptyList(), "")
                            } else if (menu.menu.hasAddOn && menuSpecificAddOns.isNotEmpty()) {
                                selectedMenuForAddOn = menu
                            } else {
                                viewModel.addItemToCart(menu, emptyList(), "")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Sticky Bottom Cart Summary Bar (Portrait)
                PortraitStickyCartBar(
                    uiState = uiState,
                    onOpenCartSheet = { showCartSheet = true },
                    onOrderClick = { showCartSheet = true }
                )
            }
        } else {
            // MODE LANDSCAPE: Split View 60% Menu Kiri / 40% Keranjang Kanan
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // KOLOM KIRI (60% lebar): Pencarian, Filter Kategori, dan Grid/List Menu
                Column(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            placeholder = { Text("Cari menu kopi, non-kopi, makanan...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Cari Menu", tint = TextSecondaryMocha) },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Hapus Pencarian")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CardSurfaceLight,
                                unfocusedContainerColor = CardSurfaceLight,
                                unfocusedBorderColor = OutlineWarm,
                                focusedBorderColor = SageGreen
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kasir_search_input")
                        )

                        OutlinedButton(
                            onClick = { showHoldListDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SageGreenContainer,
                                contentColor = EmeraldDeep
                            ),
                            border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("open_hold_list_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.holdOrders.isNotEmpty()) {
                                        Badge(containerColor = SageGreen, contentColor = Color.White) {
                                            Text("${uiState.holdOrders.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Bookmarks, contentDescription = "Daftar Hold", modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hold", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(uiState.categories) { kat ->
                                val isSelected = uiState.selectedKategori == kat
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.onSelectKategori(kat) },
                                    label = {
                                        Text(
                                            text = kat,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = Color.Transparent,
                                        selectedBorderColor = SageGreen.copy(alpha = 0.45f)
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = WarmCreamSurface,
                                        labelColor = EspressoDark,
                                        selectedContainerColor = SageGreenContainer,
                                        selectedLabelColor = EmeraldDeep
                                    )
                                )
                            }
                        }

                        // Toggle Pilihan Tampilan Menu: Grid (2 Kolom) vs List Garis
                        Surface(
                            color = CardSurfaceLight,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Surface(
                                    color = if (isGridView) SageGreenContainer else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isGridView = true }
                                        .testTag("toggle_grid_view")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = "Tampilan Grid",
                                            tint = if (isGridView) EmeraldDeep else TextSecondaryMocha,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Surface(
                                    color = if (!isGridView) SageGreenContainer else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isGridView = false }
                                        .testTag("toggle_list_view")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.ViewList,
                                            contentDescription = "Tampilan List Garis",
                                            tint = if (!isGridView) EmeraldDeep else TextSecondaryMocha,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    MenuBrowserContent(
                        uiState = uiState,
                        isGridView = isGridView,
                        qtyByMenuId = qtyByMenuId,
                        onMenuClick = { card ->
                            val menu = card.menuWithResep
                            val allowedIds = menu.allowedAddOns.map { it.id }.toSet()
                            val menuSpecificAddOns = uiState.allAddOns.filter { it.addOn.id in allowedIds }
                            if (!card.isTersedia) {
                                viewModel.addItemToCart(menu, emptyList(), "")
                            } else if (menu.menu.hasAddOn && menuSpecificAddOns.isNotEmpty()) {
                                selectedMenuForAddOn = menu
                            } else {
                                viewModel.addItemToCart(menu, emptyList(), "")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // KOLOM KANAN (40% lebar): Panel Keranjang & Pembayaran Sticky
                CartAndPaymentPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenHoldInput = { showHoldInputDialog = true },
                    onEditCartItem = { item -> editingCartItem = item },
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (isPortrait) 84.dp else 16.dp
                )
        )
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState,
            containerColor = CardSurfaceLight
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .heightIn(max = 540.dp)
            ) {
                CartPanelContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenHoldInput = { showHoldInputDialog = true },
                    onEditCartItem = { item -> editingCartItem = item },
                    onOrderClick = {
                        showCartSheet = false
                        viewModel.openPaymentScreen()
                    },
                    onCloseSheet = { showCartSheet = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    selectedMenuForAddOn?.let { menu ->
        val allowedIds = menu.allowedAddOns.map { it.id }.toSet()
        val menuSpecificAddOns = uiState.allAddOns.filter { it.addOn.id in allowedIds }
        AddOnSelectionDialog(
            menuWithResep = menu,
            allAddOns = menuSpecificAddOns,
            canSelectCheck = { addOns -> viewModel.canAddWithAddOns(menu, addOns, 1) },
            onDismiss = { selectedMenuForAddOn = null },
            onConfirm = { chosenAddOns, note ->
                viewModel.addItemToCart(menu, chosenAddOns, note)
                selectedMenuForAddOn = null
            }
        )
    }

    editingCartItem?.let { item ->
        val menu = item.menuWithResep
        val allowedIds = menu.allowedAddOns.map { it.id }.toSet()
        val menuSpecificAddOns = (
            (if (menu.menu.hasAddOn) uiState.allAddOns.filter { it.addOn.id in allowedIds } else emptyList()) +
                item.selectedAddOns
            ).distinctBy { it.addOn.id }
        AddOnSelectionDialog(
            menuWithResep = menu,
            allAddOns = menuSpecificAddOns,
            initialSelectedAddOns = item.selectedAddOns,
            initialCatatan = item.catatan,
            confirmButtonLabel = "Simpan",
            canSelectCheck = { addOns -> viewModel.canUpdateCartItemAddOns(item.lineId, addOns) },
            onDismiss = { editingCartItem = null },
            onConfirm = { chosenAddOns, note ->
                viewModel.updateCartItem(item.lineId, chosenAddOns, note)
                editingCartItem = null
            }
        )
    }

    if (showHoldInputDialog) {
        HoldOrderInputDialog(
            initialName = uiState.namaPelangganAktif,
            onDismiss = { showHoldInputDialog = false },
            onConfirm = { name ->
                viewModel.holdCurrentOrder(name)
                showHoldInputDialog = false
            }
        )
    }

    if (showHoldListDialog) {
        HoldOrderListDialog(
            holdOrders = uiState.holdOrders,
            canDeleteHold = !uiState.isKaryawanMode,
            onDismiss = { showHoldListDialog = false },
            onResume = { hold ->
                viewModel.resumeHoldOrder(hold)
                showHoldListDialog = false
            },
            onDelete = { hold ->
                viewModel.deleteHoldOrder(hold)
            }
        )
    }

    uiState.lastCompletedTransaksi?.let { completed ->
        ReceiptSuccessDialog(
            transaksiWithDetails = completed,
            pengaturanToko = uiState.pengaturanToko,
            onDismiss = viewModel::dismissReceiptDialog
        )
    }
}

@Composable
private fun MenuBrowserContent(
    uiState: KasirUiState,
    isGridView: Boolean,
    qtyByMenuId: Map<Long, Int>,
    onMenuClick: (MenuCardUi) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.menuCards.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(WarmCreamSurface, MaterialTheme.shapes.large),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Coffee,
                    contentDescription = null,
                    tint = TextSecondaryMocha,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Menu tidak ditemukan",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoDark
                )
                Text(
                    text = "Coba kata kunci lain atau tambah menu di tab Menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
            }
        }
    } else if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = modifier.fillMaxSize()
        ) {
            items(uiState.menuCards, key = { it.menuWithResep.menu.id }) { card ->
                MenuGridCard(
                    card = card,
                    qtyInCart = qtyByMenuId[card.menuWithResep.menu.id] ?: 0,
                    onClick = { onMenuClick(card) }
                )
            }
        }
    } else {
        Surface(
            color = CardSurfaceLight,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, OutlineWarm),
            modifier = modifier.fillMaxSize()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.menuCards, key = { it.menuWithResep.menu.id }) { card ->
                    MenuListRow(
                        card = card,
                        qtyInCart = qtyByMenuId[card.menuWithResep.menu.id] ?: 0,
                        onClick = { onMenuClick(card) }
                    )
                    HorizontalDivider(color = OutlineWarm.copy(alpha = 0.7f), thickness = 0.8.dp)
                }
            }
        }
    }
}

@Composable
private fun PortraitStickyCartBar(
    uiState: KasirUiState,
    onOpenCartSheet: () -> Unit,
    onOrderClick: () -> Unit
) {
    val totalQty = uiState.cartItems.sumOf { it.qty }
    val hasItems = uiState.cartItems.isNotEmpty()

    Surface(
        color = CanvasWhite,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portrait_cart_bar")
    ) {
        Surface(
            color = CardSurfaceLight,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, OutlineWarm),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(enabled = hasItems, onClick = onOpenCartSheet)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("open_cart_sheet_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BadgedBox(
                            badge = {
                                if (totalQty > 0) {
                                    Badge(containerColor = SageGreen, contentColor = Color.White) {
                                        Text("$totalQty")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = "Keranjang",
                                tint = if (hasItems) SageGreen else TextSecondaryMocha,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (hasItems) {
                                Text(
                                    text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = SageGreen,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (uiState.namaPelangganAktif.isNotBlank()) {
                                        "$totalQty item • ${uiState.namaPelangganAktif}"
                                    } else {
                                        "$totalQty item • Ketuk untuk lihat"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryMocha,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "Keranjang Kosong",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EspressoDark
                                )
                                Text(
                                    text = "Ketuk menu di atas untuk memesan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryMocha,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (hasItems) {
                            Icon(
                                imageVector = Icons.Filled.ExpandLess,
                                contentDescription = "Buka keranjang",
                                tint = SageGreen
                            )
                        }
                    }

                    Button(
                        onClick = onOrderClick,
                        enabled = hasItems,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SageGreen,
                            contentColor = Color.White,
                            disabledContainerColor = SageGreen.copy(alpha = 0.7f),
                            disabledContentColor = Color.White.copy(alpha = 0.9f)
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("order_button")
                    ) {
                        Icon(Icons.Filled.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ORDER",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }
    }


@Composable
private fun MenuGridCard(
    card: MenuCardUi,
    qtyInCart: Int = 0,
    onClick: () -> Unit
) {
    val menu = card.menuWithResep.menu
    val isAvailable = card.isTersedia
    val inCart = qtyInCart > 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .alpha(if (isAvailable) 1f else 0.62f)
            .clickable(onClick = onClick)
            .testTag("menu_card_${menu.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (inCart) SageGreenContainer else CardSurfaceLight
        ),
        border = BorderStroke(
            width = if (inCart) 1.5.dp else 1.dp,
            color = when {
                inCart -> SageGreen.copy(alpha = 0.5f)
                isAvailable -> OutlineWarm
                else -> TerracottaRed.copy(alpha = 0.4f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (inCart) Color.White.copy(alpha = 0.85f) else WarmCreamSurface,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = menu.kategori,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryMocha,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (inCart) {
                        Surface(
                            color = SageGreen,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${qtyInCart}x",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        color = if (isAvailable) {
                            if (inCart) Color.White.copy(alpha = 0.85f) else SageGreenContainer
                        } else TerracottaContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (isAvailable) "Tersedia" else "Stok Habis",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAvailable) EmeraldDeep else TerracottaRed,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = menu.nama,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EspressoDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = CurrencyFormatter.formatRupiah(menu.hargaJual),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SageGreen
                )
                if (menu.isProdukJadi && isAvailable) {
                    val isLow = card.sisaPorsiMaks <= menu.stokMinimumLangsung.toInt()
                    Surface(
                        color = if (isLow) AmberWarningContainer else WarmCreamSurface,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Stok ${card.sisaPorsiMaks} pcs",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLow) AmberWarning else TextSecondaryMocha,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                } else if (isAvailable && card.sisaPorsiMaks in 1..5) {
                    Surface(
                        color = AmberWarningContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "Sisa ${card.sisaPorsiMaks}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuListRow(
    card: MenuCardUi,
    qtyInCart: Int = 0,
    onClick: () -> Unit
) {
    val menu = card.menuWithResep.menu
    val isAvailable = card.isTersedia
    val inCart = qtyInCart > 0
    val isLowProdukJadi = menu.isProdukJadi && isAvailable && card.sisaPorsiMaks <= menu.stokMinimumLangsung.toInt()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (inCart) SageGreenContainer else Color.Transparent)
            .alpha(if (isAvailable) 1f else 0.6f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("menu_list_row_${menu.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = menu.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (inCart) {
                    Surface(
                        color = SageGreen,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${qtyInCart}x",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = buildString {
                    append(menu.kategori)
                    if (menu.isProdukJadi) {
                        append(" • Produk Jadi")
                        if (isAvailable) {
                            append(" • Stok ${card.sisaPorsiMaks} pcs")
                        }
                    } else if (isAvailable && card.sisaPorsiMaks in 1..5) {
                        append(" • Sisa ${card.sisaPorsiMaks}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isLowProdukJadi || (!menu.isProdukJadi && isAvailable && card.sisaPorsiMaks in 1..5)) {
                    AmberWarning
                } else {
                    TextSecondaryMocha
                }
            )
        }

        Surface(
            color = if (isAvailable) {
                if (inCart) Color.White.copy(alpha = 0.85f) else SageGreenContainer
            } else TerracottaContainer,
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = if (isAvailable) "Tersedia" else "Habis",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isAvailable) EmeraldDeep else TerracottaRed,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Text(
            text = CurrencyFormatter.formatRupiah(menu.hargaJual),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = SageGreen,
            textAlign = TextAlign.End,
            modifier = Modifier.width(96.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CartAndPaymentPanel(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    onOpenHoldInput: () -> Unit,
    onEditCartItem: (CartItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CardSurfaceLight,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, OutlineWarm),
        tonalElevation = 2.dp
    ) {
        CartPanelContent(
            uiState = uiState,
            viewModel = viewModel,
            onOpenHoldInput = onOpenHoldInput,
            onEditCartItem = onEditCartItem,
            onOrderClick = viewModel::openPaymentScreen,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CartPanelContent(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    onOpenHoldInput: () -> Unit,
    onEditCartItem: (CartItem) -> Unit,
    onOrderClick: () -> Unit,
    onCloseSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Header Keranjang & Hold Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SubtleGrayBg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keranjang Pesanan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
                if (uiState.namaPelangganAktif.isNotBlank()) {
                    Text(
                        text = "Open Bill: ${uiState.namaPelangganAktif}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenHoldInput,
                    enabled = uiState.cartItems.isNotEmpty(),
                    modifier = Modifier.testTag("hold_order_button")
                ) {
                    Icon(
                        Icons.Filled.BookmarkAdd,
                        contentDescription = "Simpan Hold Order",
                        tint = if (uiState.cartItems.isNotEmpty()) SageGreen else TextSecondaryMocha.copy(alpha = 0.4f)
                    )
                }

                IconButton(
                    onClick = viewModel::clearCart,
                    enabled = uiState.cartItems.isNotEmpty(),
                    modifier = Modifier.testTag("clear_cart_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteSweep,
                        contentDescription = "Kosongkan Keranjang",
                        tint = if (uiState.cartItems.isNotEmpty()) TerracottaRed else TextSecondaryMocha.copy(alpha = 0.4f)
                    )
                }

                if (onCloseSheet != null) {
                    IconButton(onClick = onCloseSheet) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Tutup Keranjang",
                            tint = EspressoDark
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = OutlineWarm)

        // Daftar Item Keranjang
        Box(
            modifier = Modifier
                .weight(1f, fill = onCloseSheet == null)
                .fillMaxWidth()
        ) {
            if (uiState.cartItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_coffee_header),
                        contentDescription = "Ilustrasi kasir kosong",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 160.dp, height = 110.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Keranjang masih kosong",
                        style = MaterialTheme.typography.titleSmall,
                        color = EspressoDark
                    )
                    Text(
                        text = "Ketuk menu di sebelah kiri untuk mulai pesanan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMocha
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (onCloseSheet == null) Modifier.fillMaxHeight() else Modifier.heightIn(max = 320.dp)),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(uiState.cartItems, key = { it.lineId }) { item ->
                        CartItemRow(
                            item = item,
                            onEdit = { onEditCartItem(item) },
                            onIncrement = { viewModel.incrementCartItem(item.lineId) },
                            onDecrement = { viewModel.decrementCartItem(item.lineId) },
                            onRemove = { viewModel.removeCartItem(item.lineId) }
                        )
                        HorizontalDivider(
                            color = OutlineWarm.copy(alpha = 0.7f),
                            thickness = 0.8.dp
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = OutlineWarm)

        // Tipe Pesanan (Dine-In / Take Away / Delivery) + No. Meja
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardSurfaceLight)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OrderType.entries.forEach { orderType ->
                    val selected = uiState.tipePesanan == orderType
                    Surface(
                        onClick = { viewModel.onTipePesananChange(orderType) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) SageGreenContainer else WarmCreamSurface,
                        border = BorderStroke(1.dp, if (selected) SageGreen else OutlineWarm),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("cart_order_type_${orderType.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = orderType.label,
                                fontSize = 11.sp,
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
                val focusManager = LocalFocusManager.current
                OutlinedTextField(
                    value = uiState.nomorMejaInput,
                    onValueChange = viewModel::onNomorMejaChange,
                    placeholder = { Text("No. Meja (opsional, misal: 04)", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cart_nomor_meja_input")
                )
            }
        }

        HorizontalDivider(color = OutlineWarm)

        // BAGIAN TOTAL AKHIR & TOMBOL ORDER STICKY
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SubtleGrayBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (uiState.serviceChargeRupiah > 0L || uiState.pajakRupiah > 0L) {
                if (uiState.serviceChargeRupiah > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Service Charge",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMocha
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.serviceChargeRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = EspressoDark
                        )
                    }
                }
                if (uiState.pajakRupiah > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pajak",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMocha
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.pajakRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = EspressoDark
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Akhir :",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = EspressoDark
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = SageGreen
                )
            }

            Button(
                onClick = onOrderClick,
                enabled = uiState.cartItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SageGreen,
                    contentColor = Color.White,
                    disabledContainerColor = SageGreen.copy(alpha = 0.7f),
                    disabledContentColor = Color.White.copy(alpha = 0.9f)
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("bayar_button")
            ) {
                Icon(Icons.Filled.ShoppingCartCheckout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Konfirmasi Pesanan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onEdit: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Bagian Kiri (Rata Kiri): Nama Item (+ varian kecil) & 1 Nominal Total Harga Item
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.menuWithResep.menu.nama,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = EspressoDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.addOnsSummary.isNotBlank()) {
                Text(
                    text = "+ ${item.addOnsSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CaramelAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.catatan.isNotBlank()) {
                Text(
                    text = "Catatan: ${item.catatan}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryMocha,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = CurrencyFormatter.formatRupiah(item.subtotal),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = EspressoDark
            )
        }

        // Bagian Tengah: Tombol Edit Varian/Add-on + Kontrol Quantity Ringkas (- qty +)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(30.dp)
                    .clickable(onClick = onEdit)
                    .testTag("edit_cart_item_${item.lineId}"),
                shape = RoundedCornerShape(7.dp),
                color = CaramelContainer,
                border = BorderStroke(1.dp, CaramelAccent.copy(alpha = 0.45f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit varian atau add-on",
                        tint = CaramelAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(30.dp)
                    .clickable(onClick = onDecrement),
                shape = RoundedCornerShape(7.dp),
                color = WarmCreamSurface,
                border = BorderStroke(1.dp, OutlineWarm)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Kurangi",
                        tint = EspressoDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = "${item.qty}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = EspressoDark,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
                modifier = Modifier
                    .size(30.dp)
                    .clickable(onClick = onIncrement),
                shape = RoundedCornerShape(7.dp),
                color = SageGreen
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Tambah",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Bagian Pojok Kanan: Ikon Hapus Merah
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Hapus item",
                tint = TerracottaRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AddOnSelectionDialog(
    menuWithResep: MenuWithResep,
    allAddOns: List<AddOnWithResep>,
    initialSelectedAddOns: List<AddOnWithResep> = emptyList(),
    initialCatatan: String = "",
    confirmButtonLabel: String = "Tambah",
    canSelectCheck: (List<AddOnWithResep>) -> Pair<Boolean, String?>,
    onDismiss: () -> Unit,
    onConfirm: (List<AddOnWithResep>, String) -> Unit
) {
    val selectedAddOns = remember(menuWithResep.menu.id, initialSelectedAddOns) {
        mutableStateListOf<AddOnWithResep>().apply { addAll(initialSelectedAddOns) }
    }
    var catatan by remember(menuWithResep.menu.id, initialCatatan) { mutableStateOf(initialCatatan) }

    val totalPerUnit = menuWithResep.menu.hargaJual + selectedAddOns.sumOf { it.addOn.hargaTambahan }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(menuWithResep.menu.nama, fontWeight = FontWeight.Bold)
                Text(
                    text = "Harga dasar: ${CurrencyFormatter.formatRupiah(menuWithResep.menu.hargaJual)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (allAddOns.isEmpty()) {
                    Text(
                        text = "Menu ini tidak memiliki pilihan varian / add-on.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMocha
                    )
                } else {
                    Text(
                        text = "Pilih Varian / Add-on:",
                        style = MaterialTheme.typography.titleSmall,
                        color = EspressoDark
                    )

                    allAddOns.forEach { addOnWithResep ->
                        val isSelected = selectedAddOns.any { it.addOn.id == addOnWithResep.addOn.id }
                        val candidateList = if (isSelected) {
                            selectedAddOns.filterNot { it.addOn.id == addOnWithResep.addOn.id }
                        } else {
                            selectedAddOns + addOnWithResep
                        }
                        val (canAdd, errorMsg) = if (isSelected) true to null else canSelectCheck(candidateList)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = isSelected || canAdd) {
                                    if (isSelected) {
                                        selectedAddOns.removeAll { it.addOn.id == addOnWithResep.addOn.id }
                                    } else if (canAdd) {
                                        selectedAddOns.add(addOnWithResep)
                                    }
                                },
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) CaramelContainer else WarmCreamSurface,
                            border = BorderStroke(1.dp, if (isSelected) CaramelAccent else OutlineWarm)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    enabled = isSelected || canAdd,
                                    onCheckedChange = { checked ->
                                        if (checked && canAdd) {
                                            selectedAddOns.add(addOnWithResep)
                                        } else if (!checked) {
                                            selectedAddOns.removeAll { it.addOn.id == addOnWithResep.addOn.id }
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = addOnWithResep.addOn.nama,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected || canAdd) EspressoDark else TextSecondaryMocha.copy(alpha = 0.5f)
                                    )
                                    if (!canAdd && !isSelected) {
                                        Text(
                                            text = errorMsg ?: "Stok bahan habis",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TerracottaRed
                                        )
                                    }
                                }
                                Text(
                                    text = "+${CurrencyFormatter.formatRupiah(addOnWithResep.addOn.hargaTambahan)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CaramelAccent
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan singkat (opsional)") },
                    placeholder = { Text("Misal: Less sugar, es sedikit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedAddOns.toList(), catatan) },
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                modifier = Modifier.height(48.dp)
            ) {
                Text("$confirmButtonLabel • ${CurrencyFormatter.formatRupiah(totalPerUnit)}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun HoldOrderInputDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simpan Open Bill (Hold Order)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Masukkan nama pelanggan atau nomor meja untuk melanjutkan pembayaran nanti:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMocha
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Pelanggan / No. Meja") },
                    placeholder = { Text("Misal: Meja 04 / Budi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                colors = ButtonDefaults.buttonColors(containerColor = CaramelAccent)
            ) {
                Text("Simpan Hold")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun HoldOrderListDialog(
    holdOrders: List<HoldOrder>,
    canDeleteHold: Boolean,
    onDismiss: () -> Unit,
    onResume: (HoldOrder) -> Unit,
    onDelete: (HoldOrder) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daftar Pesanan Di-Hold (${holdOrders.size})") },
        text = {
            if (holdOrders.isEmpty()) {
                Text(
                    text = "Belum ada pesanan yang di-hold.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryMocha
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(holdOrders, key = { it.id }) { hold ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = WarmCreamSurface,
                            border = BorderStroke(1.dp, OutlineWarm)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hold.namaPelangganAtauMeja,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EspressoDark
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatDateTime(hold.waktuHold),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryMocha
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(hold.totalEstimasi),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = CaramelAccent
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (canDeleteHold) {
                                        IconButton(
                                            onClick = { onDelete(hold) },
                                            modifier = Modifier.testTag("delete_hold_button_${hold.id}")
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Hold", tint = TerracottaRed)
                                        }
                                    }
                                    Button(
                                        onClick = { onResume(hold) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SageGreen)
                                    ) {
                                        Text("Lanjut")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
