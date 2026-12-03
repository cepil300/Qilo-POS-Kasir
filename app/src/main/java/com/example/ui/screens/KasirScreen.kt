package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.TakeoutDining
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CanvasWhite
import com.example.ui.theme.CaramelAccent
import com.example.ui.theme.CaramelContainer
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
import com.example.ui.components.NetworkStatusBadge
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.MenuCardUi
import com.example.ui.viewmodel.OrderType
import com.example.util.CurrencyFormatter
import com.example.util.rememberIsOnline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirScreen(
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedMenuForAddOn by remember { mutableStateOf<MenuWithResep?>(null) }
    var editingCartItem by remember { mutableStateOf<CartItem?>(null) }
    var showHoldInputDialog by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(uiState.pengaturanToko.defaultKasirGrid) }
    val isOnline = rememberIsOnline()
    val isCloudLinked = uiState.pengaturanToko.userId.isNotBlank() &&
        !uiState.pengaturanToko.userId.startsWith("local-skip")

    LaunchedEffect(uiState.pengaturanToko.defaultKasirGrid) {
        isGridView = uiState.pengaturanToko.defaultKasirGrid
    }

    val qtyByMenuId = remember(uiState.cartItems) {
        uiState.cartItems.groupBy { it.menuWithResep.menu.id }
            .mapValues { (_, items) -> items.sumOf { it.qty } }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        if (!uiState.feedbackMessage.isNullOrBlank()) {
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(uiState.cartItems.isEmpty()) {
        if (uiState.cartItems.isEmpty()) {
            showCartSheet = false
        }
    }

    val onMenuCardClick: (MenuCardUi) -> Unit = { card ->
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
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SubtleGrayBg)
    ) {
        val isPortrait = maxHeight > maxWidth || maxWidth < 600.dp

        if (isPortrait) {
            // MODE PORTRAIT: Kanvas Menu Full-Width + Floating Checkout Bar
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KasirCategoryAndViewStrip(
                        categories = uiState.categories,
                        selectedKategori = uiState.selectedKategori,
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        totalMenuCount = uiState.menuCards.size,
                        isGridView = isGridView,
                        onSelectKategori = viewModel::onSelectKategori,
                        onToggleView = { isGridView = it },
                        showCountBadge = false,
                        holdCount = uiState.holdOrders.size,
                        onOpenHoldList = viewModel::openHoldListDialog,
                        showLandscapeHoldButton = false
                    )

                    MenuBrowserContent(
                        uiState = uiState,
                        isGridView = isGridView,
                        isLandscape = false,
                        qtyByMenuId = qtyByMenuId,
                        onMenuClick = onMenuCardClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                PortraitStickyCartBar(
                    uiState = uiState,
                    onOpenCartSheet = { showCartSheet = true },
                    onOrderClick = { showCartSheet = true }
                )
            }
        } else {
            // MODE LANDSCAPE: Split-Pane 2 Kolom (Kiri Menu 3-4 kolom, Kanan Keranjang 340-380dp)
            val cartWidth = when {
                this@BoxWithConstraints.maxWidth >= 960.dp -> 380.dp
                this@BoxWithConstraints.maxWidth >= 760.dp -> 360.dp
                else -> 340.dp
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KasirCategoryAndViewStrip(
                        categories = uiState.categories,
                        selectedKategori = uiState.selectedKategori,
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        totalMenuCount = uiState.menuCards.size,
                        isGridView = isGridView,
                        onSelectKategori = viewModel::onSelectKategori,
                        onToggleView = { isGridView = it },
                        showCountBadge = true,
                        holdCount = uiState.holdOrders.size,
                        onOpenHoldList = viewModel::openHoldListDialog,
                        showLandscapeHoldButton = true,
                        isOnline = isOnline,
                        isCloudLinked = isCloudLinked,
                        isSyncingCloud = uiState.isSyncingCloud,
                        onSyncClick = viewModel::syncCloudNow
                    )

                    MenuBrowserContent(
                        uiState = uiState,
                        isGridView = isGridView,
                        isLandscape = true,
                        qtyByMenuId = qtyByMenuId,
                        onMenuClick = onMenuCardClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                CartAndPaymentPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenHoldInput = { showHoldInputDialog = true },
                    onEditCartItem = { item -> editingCartItem = item },
                    modifier = Modifier
                        .width(cartWidth)
                        .fillMaxHeight()
                )
            }
        }
    }

    if (showCartSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = sheetState,
            sheetMaxWidth = QiloResponsiveTokens.BottomSheetMaxWidth,
            containerColor = CanvasWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .heightIn(max = 580.dp)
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

    if (uiState.isHoldListDialogOpen) {
        HoldOrderListDialog(
            holdOrders = uiState.holdOrders,
            canDeleteHold = !uiState.isKaryawanMode,
            onDismiss = viewModel::dismissHoldListDialog,
            onResume = { hold ->
                viewModel.resumeHoldOrder(hold)
                viewModel.dismissHoldListDialog()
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
private fun KasirCategoryAndViewStrip(
    categories: List<String>,
    selectedKategori: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    totalMenuCount: Int,
    isGridView: Boolean,
    onSelectKategori: (String) -> Unit,
    onToggleView: (Boolean) -> Unit,
    showCountBadge: Boolean,
    holdCount: Int,
    onOpenHoldList: () -> Unit,
    showLandscapeHoldButton: Boolean,
    isOnline: Boolean = true,
    isCloudLinked: Boolean = true,
    isSyncingCloud: Boolean = false,
    onSyncClick: () -> Unit = {}
) {
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            isSearchExpanded = true
        }
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            focusRequester.requestFocus()
        }
    }

    BackHandler(enabled = isSearchExpanded) {
        onSearchQueryChange("")
        focusManager.clearFocus()
        isSearchExpanded = false
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = isSearchExpanded,
            transitionSpec = {
                (fadeIn() + expandHorizontally(expandFrom = Alignment.End)) togetherWith
                    (fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End))
            },
            label = "kasir_category_search_switcher",
            modifier = Modifier.weight(1f)
        ) { expanded ->
            if (expanded) {
                Surface(
                    color = CanvasWhite,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari Menu",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari menu...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = InkDark,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(EmeraldPrimary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("kasir_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Hapus Pencarian",
                                    tint = InkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                onSearchQueryChange("")
                                focusManager.clearFocus()
                                isSearchExpanded = false
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Tutup Pencarian",
                                tint = InkDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { kat ->
                        val isSelected = selectedKategori == kat
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) EmeraldPrimary else CanvasWhite,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "cat_bg"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else InkDark,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "cat_text"
                        )
                        Surface(
                            onClick = { onSelectKategori(kat) },
                            shape = RoundedCornerShape(50),
                            color = bgColor,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = kat,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showCountBadge && !isSearchExpanded) {
            Surface(
                color = NeutralChipSurface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "$totalMenuCount item",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Surface(
            color = CanvasWhite,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(3.dp)
            ) {
                Surface(
                    color = if (isSearchExpanded) MintContainer else Color.Transparent,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable {
                            if (isSearchExpanded) {
                                onSearchQueryChange("")
                                focusManager.clearFocus()
                                isSearchExpanded = false
                            } else {
                                isSearchExpanded = true
                            }
                        }
                        .testTag("toggle_search_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari Menu",
                            tint = if (isSearchExpanded) EmeraldDeep else InkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Surface(
                    color = MintContainer,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onToggleView(!isGridView) }
                        .testTag(if (isGridView) "toggle_list_view" else "toggle_grid_view")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isGridView) Icons.Filled.GridView else Icons.Filled.ViewList,
                            contentDescription = if (isGridView) "Ganti ke Tampilan List" else "Ganti ke Tampilan Grid",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        if (showLandscapeHoldButton) {
            if (!isSearchExpanded) {
                NetworkStatusBadge(
                    isOnline = isOnline,
                    isSyncingCloud = isSyncingCloud,
                    isCloudAccountLinked = isCloudLinked,
                    isOnDarkHero = false,
                    showDetailedLabel = false,
                    modifier = Modifier.testTag("kasir_network_status_badge")
                )
            }

            Surface(
                onClick = onSyncClick,
                enabled = !isSyncingCloud,
                shape = RoundedCornerShape(12.dp),
                color = if (isSyncingCloud) MintContainer else CanvasWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSyncingCloud) EmeraldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .size(46.dp)
                    .testTag("kasir_sync_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSyncingCloud) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldDeep
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sinkronkan Data Cloud",
                            tint = InkDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onOpenHoldList,
                shape = RoundedCornerShape(12.dp),
                color = if (holdCount > 0) MintContainer else CanvasWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (holdCount > 0) EmeraldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .size(46.dp)
                    .testTag("open_hold_list_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BadgedBox(
                        badge = {
                            if (holdCount > 0) {
                                Badge(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = "$holdCount",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmarks,
                            contentDescription = "Daftar Hold",
                            tint = if (holdCount > 0) EmeraldDeep else InkDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuBrowserContent(
    uiState: KasirUiState,
    isGridView: Boolean,
    isLandscape: Boolean,
    qtyByMenuId: Map<Long, Int>,
    onMenuClick: (MenuCardUi) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.menuCards.isEmpty()) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = CanvasWhite,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Coffee,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Menu tidak ditemukan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Coba kata kunci lain atau tambah menu di tab Menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else if (isGridView) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val columns = if (isLandscape) {
                val colCount = when {
                    maxWidth >= 640.dp -> 4
                    maxWidth >= 390.dp -> 3
                    else -> 2
                }
                GridCells.Fixed(colCount)
            } else {
                GridCells.Fixed(2)
            }
            LazyVerticalGrid(
                columns = columns,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
                contentPadding = PaddingValues(bottom = 14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.menuCards, key = { it.menuWithResep.menu.id }) { card ->
                    MenuGridCard(
                        card = card,
                        qtyInCart = qtyByMenuId[card.menuWithResep.menu.id] ?: 0,
                        isCompact = isLandscape,
                        onClick = { onMenuClick(card) }
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = CanvasWhite,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderLight)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = uiState.menuCards,
                    key = { _, card -> card.menuWithResep.menu.id }
                ) { index, card ->
                    MenuListRow(
                        card = card,
                        qtyInCart = qtyByMenuId[card.menuWithResep.menu.id] ?: 0,
                        onClick = { onMenuClick(card) }
                    )
                    if (index < uiState.menuCards.lastIndex) {
                        HorizontalDivider(
                            color = BorderLight.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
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
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portrait_cart_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = hasItems, onClick = onOpenCartSheet)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("open_cart_sheet_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BadgedBox(
                    badge = {
                        if (totalQty > 0) {
                            Badge(containerColor = EmeraldPrimary, contentColor = Color.White) {
                                Text(
                                    text = "$totalQty",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (hasItems) MintContainer else NeutralChipSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = "Keranjang",
                            tint = if (hasItems) EmeraldDeep else InkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (hasItems) {
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = EmeraldPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = if (uiState.namaPelangganAktif.isNotBlank()) {
                                "$totalQty item • ${uiState.namaPelangganAktif}"
                            } else {
                                "$totalQty item • Ketuk untuk lihat"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Keranjang Kosong",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Text(
                            text = "Ketuk menu di atas untuk memesan",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (hasItems) {
                    Icon(
                        imageVector = Icons.Filled.ExpandLess,
                        contentDescription = "Buka keranjang",
                        tint = EmeraldDeep
                    )
                }
            }

            Button(
                onClick = onOrderClick,
                enabled = hasItems,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
                    disabledContentColor = Color.White.copy(alpha = 0.85f)
                ),
                shape = RoundedCornerShape(14.dp),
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

@Composable
private fun KasirStockDetailLabel(
    card: MenuCardUi,
    modifier: Modifier = Modifier
) {
    val menu = card.menuWithResep.menu
    val isAvailable = card.isTersedia
    val isMinus = menu.isProdukJadi && menu.stokLangsung < -1e-6
    val hasNoRecipe = !menu.isProdukJadi && card.menuWithResep.resepList.isEmpty()

    val isLow = when {
        !isAvailable || isMinus -> false
        menu.isProdukJadi -> card.sisaPorsiMaks <= menu.stokMinimumLangsung.toInt()
        hasNoRecipe -> false
        else -> card.sisaPorsiMaks in 1..5
    }

    val stockText = when {
        isMinus -> "Stok: ${CurrencyFormatter.formatNumber(menu.stokLangsung)} pcs"
        menu.isProdukJadi && !isAvailable -> "Stok: 0 pcs"
        menu.isProdukJadi -> "Stok: ${card.sisaPorsiMaks} pcs"
        hasNoRecipe -> "Tanpa batas stok"
        !isAvailable -> "Stok: 0 porsi"
        else -> "Stok: ${card.sisaPorsiMaks} porsi"
    }

    val stockColor = when {
        isMinus || !isAvailable -> TerracottaRed
        isLow -> AmberWarning
        else -> InkMuted
    }

    val dotColor = when {
        isMinus || !isAvailable -> TerracottaRed
        isLow -> AmberWarning
        hasNoRecipe -> InkMuted.copy(alpha = 0.6f)
        else -> EmeraldPrimary
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = stockText,
            style = MaterialTheme.typography.labelSmall,
            color = stockColor,
            fontWeight = if (isLow || !isAvailable || isMinus) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MenuGridCard(
    card: MenuCardUi,
    qtyInCart: Int = 0,
    isCompact: Boolean = false,
    onClick: () -> Unit
) {
    val menu = card.menuWithResep.menu
    val isAvailable = card.isTersedia
    val inCart = qtyInCart > 0
    val hasVariants = menu.hasAddOn && card.menuWithResep.allowedAddOns.isNotEmpty()
    val containerColor by animateColorAsState(
        targetValue = if (inCart) MintContainer.copy(alpha = 0.72f) else CanvasWhite,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "grid_card_bg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isCompact) 128.dp else 156.dp)
            .alpha(if (isAvailable) 1f else 0.62f)
            .clickable(onClick = onClick)
            .testTag("menu_card_${menu.id}"),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = if (inCart) 1.5.dp else 1.dp,
            color = when {
                inCart -> EmeraldPrimary
                isAvailable -> MaterialTheme.colorScheme.outlineVariant
                else -> TerracottaRed.copy(alpha = 0.45f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (inCart) 2.dp else 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Aksen garis atas penanda item aktif di keranjang
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        when {
                            inCart -> EmeraldPrimary
                            !isAvailable -> TerracottaRed.copy(alpha = 0.6f)
                            else -> Color.Transparent
                        }
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (isCompact) 124.dp else 152.dp)
                    .padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = if (isCompact) 8.dp else 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (inCart) CanvasWhite.copy(alpha = 0.9f) else NeutralChipSurface,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = menu.kategori,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (inCart) {
                            Surface(
                                color = EmeraldPrimary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${qtyInCart}x",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            val isMinus = menu.isProdukJadi && menu.stokLangsung < -1e-6
                            Surface(
                                color = if (isAvailable) MintContainer else TerracottaContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = when {
                                        isAvailable -> "Tersedia"
                                        isMinus -> "Stok Minus ${CurrencyFormatter.formatNumber(menu.stokLangsung)}"
                                        else -> "Stok Habis"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAvailable) EmeraldDeep else TerracottaRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = menu.nama,
                        style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    KasirStockDetailLabel(
                        card = card,
                        modifier = Modifier.testTag("menu_grid_stock_${menu.id}")
                    )
                    if (hasVariants) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = CaramelAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Pilih varian",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaramelAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CurrencyFormatter.formatRupiah(menu.hargaJual),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 14.sp else 15.sp,
                        color = EmeraldPrimary
                    )

                    if (isAvailable) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (inCart) EmeraldPrimary else MintContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah ${menu.nama}",
                                tint = if (inCart) Color.White else EmeraldDeep,
                                modifier = Modifier.size(16.dp)
                            )
                        }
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
    val hasVariants = menu.hasAddOn && card.menuWithResep.allowedAddOns.isNotEmpty()
    val isMinus = menu.isProdukJadi && menu.stokLangsung < -1e-6

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(if (inCart) MintContainer.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .alpha(if (isAvailable) 1f else 0.56f)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("menu_list_row_${menu.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (inCart) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(EmeraldPrimary)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = menu.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (hasVariants) {
                    Text(
                        text = "• Varian",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaramelAccent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KasirStockDetailLabel(
                    card = card,
                    modifier = Modifier.testTag("menu_list_stock_${menu.id}")
                )
                Text(
                    text = "• ${menu.kategori}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = CurrencyFormatter.formatRupiah(menu.hargaJual),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = if (isAvailable) EmeraldDeep else InkMuted,
                maxLines = 1
            )

            when {
                inCart -> {
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldPrimary)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${qtyInCart}x",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                isAvailable -> {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Tambah ${menu.nama}",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                else -> {
                    Text(
                        text = if (isMinus) "Minus" else "Habis",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TerracottaRed,
                        maxLines = 1
                    )
                }
            }
        }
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
        color = CanvasWhite,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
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
    val totalQty = uiState.cartItems.sumOf { it.qty }
    val hasItems = uiState.cartItems.isNotEmpty()

    Column(modifier = modifier) {
        // Header Dock Pesanan Aktif Qilo POS
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MintContainer.copy(alpha = 0.65f),
                            CanvasWhite
                        )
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pesanan Aktif",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            AnimatedVisibility(
                                visible = totalQty > 0,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Surface(
                                    color = EmeraldPrimary,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "$totalQty item",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (uiState.namaPelangganAktif.isNotBlank()) {
                            Text(
                                text = "Open Bill: ${uiState.namaPelangganAktif}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = if (hasItems) "Siap diproses ke pembayaran" else "Pilih menu untuk memulai",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (hasItems) MintContainer else NeutralChipSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hold_order_button")
                    ) {
                        IconButton(
                            onClick = onOpenHoldInput,
                            enabled = hasItems,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = "Simpan Hold Order",
                                tint = if (hasItems) EmeraldDeep else InkMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        color = if (hasItems) TerracottaContainer else NeutralChipSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_cart_button")
                    ) {
                        IconButton(
                            onClick = viewModel::clearCart,
                            enabled = hasItems,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Kosongkan Keranjang",
                                tint = if (hasItems) TerracottaRed else InkMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (onCloseSheet != null) {
                        IconButton(onClick = onCloseSheet) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Tutup Keranjang",
                                tint = InkDark
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = BorderLight)

        // Daftar Item Keranjang
        Box(
            modifier = Modifier
                .weight(1f, fill = onCloseSheet == null)
                .fillMaxWidth()
                .background(SubtleGrayBg.copy(alpha = 0.55f))
        ) {
            if (!hasItems) {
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
                            .size(width = 160.dp, height = 108.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Keranjang masih kosong",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ketuk menu di panel kiri untuk menambahkan pesanan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (onCloseSheet == null) Modifier.fillMaxHeight() else Modifier.heightIn(max = 320.dp)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.cartItems, key = { it.lineId }) { item ->
                        CartItemRow(
                            item = item,
                            onEdit = { onEditCartItem(item) },
                            onIncrement = { viewModel.incrementCartItem(item.lineId) },
                            onDecrement = { viewModel.decrementCartItem(item.lineId) },
                            onRemove = { viewModel.removeCartItem(item.lineId) }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = BorderLight)

        // Tipe Pesanan (Dine-In / Take Away / Delivery) + No. Meja
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CanvasWhite)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = SubtleGrayBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OrderType.entries.forEach { orderType ->
                        val selected = uiState.tipePesanan == orderType
                        val icon = when (orderType) {
                            OrderType.DINE_IN -> Icons.Filled.Restaurant
                            OrderType.TAKE_AWAY -> Icons.Filled.TakeoutDining
                            OrderType.DELIVERY -> Icons.Filled.DeliveryDining
                        }
                        Surface(
                            onClick = { viewModel.onTipePesananChange(orderType) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) EmeraldPrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("cart_order_type_${orderType.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else InkMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = orderType.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else InkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.tipePesanan == OrderType.DINE_IN) {
                val focusManager = LocalFocusManager.current
                OutlinedTextField(
                    value = uiState.nomorMejaInput,
                    onValueChange = viewModel::onNomorMejaChange,
                    placeholder = { Text("No. Meja (opsional, misal: 04)", fontSize = 12.sp, color = InkMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.TableRestaurant,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SubtleGrayBg,
                        unfocusedContainerColor = SubtleGrayBg,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = EmeraldPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cart_nomor_meja_input")
                )
            }
        }

        HorizontalDivider(color = BorderLight)

        // Footer Total & Tombol Konfirmasi Pesanan
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SubtleGrayBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (uiState.serviceChargeRupiah > 0L || uiState.pajakRupiah > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Subtotal",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                    Text(
                        text = CurrencyFormatter.formatRupiah(uiState.subtotal),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkDark
                    )
                }
                if (uiState.serviceChargeRupiah > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Service Charge",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.serviceChargeRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkDark
                        )
                    }
                }
                if (uiState.pajakRupiah > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pajak",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.pajakRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkDark
                        )
                    }
                }
                HorizontalDivider(
                    color = BorderLight.copy(alpha = 0.8f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Akhir",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.totalBayar),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = EmeraldPrimary
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onOrderClick,
                enabled = hasItems,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
                    disabledContentColor = Color.White.copy(alpha = 0.85f)
                ),
                shape = RoundedCornerShape(14.dp),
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
                    letterSpacing = 0.3.sp,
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
    Surface(
        color = CanvasWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.menuWithResep.menu.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.addOnsSummary.isNotBlank()) {
                    Text(
                        text = "+ ${item.addOnsSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CaramelAccent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.catatan.isNotBlank()) {
                    Text(
                        text = "Catatan: ${item.catatan}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = CurrencyFormatter.formatRupiah(item.subtotal),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = EmeraldPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onEdit)
                        .testTag("edit_cart_item_${item.lineId}"),
                    shape = RoundedCornerShape(8.dp),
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
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDecrement),
                    shape = RoundedCornerShape(8.dp),
                    color = NeutralChipSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Kurangi",
                            tint = InkDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = "${item.qty}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(24.dp)
                )

                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onIncrement),
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldPrimary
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
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth),
        containerColor = CanvasWhite,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = menuWithResep.menu.nama,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Text(
                        text = "Harga dasar: ${CurrencyFormatter.formatRupiah(menuWithResep.menu.hargaJual)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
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
                        color = InkMuted
                    )
                } else {
                    Text(
                        text = "Pilih Varian / Add-on",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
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
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = isSelected || canAdd) {
                                    if (isSelected) {
                                        selectedAddOns.removeAll { it.addOn.id == addOnWithResep.addOn.id }
                                    } else if (canAdd) {
                                        selectedAddOns.add(addOnWithResep)
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MintContainer.copy(alpha = 0.7f) else SubtleGrayBg,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                            )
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
                                        color = if (isSelected || canAdd) InkDark else InkMuted.copy(alpha = 0.5f)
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
                                    color = EmeraldPrimary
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedAddOns.toList(), catatan) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = "$confirmButtonLabel • ${CurrencyFormatter.formatRupiah(totalPerUnit)}",
                    fontWeight = FontWeight.Bold
                )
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
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(480.dp),
        containerColor = CanvasWhite,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Simpan Open Bill",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Masukkan nama pelanggan atau nomor meja untuk melanjutkan pembayaran nanti:",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Pelanggan / No. Meja") },
                    placeholder = { Text("Misal: Meja 04 / Budi") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Simpan Hold", fontWeight = FontWeight.Bold)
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
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.BottomSheetMaxWidth),
        containerColor = CanvasWhite,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmarks,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Daftar Pesanan Di-Hold (${holdOrders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            }
        },
        text = {
            if (holdOrders.isEmpty()) {
                Text(
                    text = "Belum ada pesanan yang di-hold.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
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
                            shape = RoundedCornerShape(14.dp),
                            color = SubtleGrayBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        color = InkDark
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatDateTime(hold.waktuHold),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(hold.totalEstimasi),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EmeraldPrimary
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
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
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Text("Lanjut", fontWeight = FontWeight.Bold)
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
