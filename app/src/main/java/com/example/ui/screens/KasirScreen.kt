package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.filled.Print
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
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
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
import com.example.ui.components.NetworkCloudSyncButton
import com.example.ui.components.QiloCompactTextField
import com.example.ui.components.QiloDialogProperties
import com.example.ui.components.QiloResponsiveTokens
import com.example.ui.components.qiloDialogBounds
import com.example.ui.components.qiloIsPortraitLayout
import com.example.ui.viewmodel.CartItem
import com.example.ui.viewmodel.KasirUiState
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.MenuCardUi
import com.example.ui.viewmodel.OrderType
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.ThermalPrintTarget
import com.example.util.rememberCachedResourcePainter
import com.example.util.rememberIsOnline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirScreen(
    viewModel: KasirViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshingHoldOrders by viewModel.isRefreshingHoldOrders.collectAsStateWithLifecycle()

    var selectedMenuIdForAddOn by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingCartLineId by rememberSaveable { mutableStateOf<String?>(null) }
    var showHoldInputDialog by rememberSaveable { mutableStateOf(false) }
    var showCartSheet by rememberSaveable { mutableStateOf(false) }
    var kitchenPrintHoldOrderId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isDirectPrintingHoldTicket by remember { mutableStateOf(false) }
    var pendingDirectPrintHold by remember { mutableStateOf<HoldOrder?>(null) }
    var isGridView by rememberSaveable { mutableStateOf(uiState.pengaturanToko.defaultKasirGrid) }
    val selectedMenuForAddOn = remember(selectedMenuIdForAddOn, uiState.menuCards) {
        selectedMenuIdForAddOn?.let { targetId ->
            uiState.menuCards.firstOrNull { it.menuWithResep.menu.id == targetId }?.menuWithResep
        }
    }
    val editingCartItem = remember(editingCartLineId, uiState.cartItems) {
        editingCartLineId?.let { targetLineId ->
            uiState.cartItems.firstOrNull { it.lineId == targetLineId }
        }
    }
    val kitchenPrintHoldOrder = remember(kitchenPrintHoldOrderId, uiState.holdOrders) {
        kitchenPrintHoldOrderId?.let { targetHoldId ->
            uiState.holdOrders.firstOrNull { it.id == targetHoldId }
        }
    }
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

    LaunchedEffect(uiState.pendingHoldKitchenTicket) {
        val pendingHold = uiState.pendingHoldKitchenTicket ?: return@LaunchedEffect
        viewModel.consumePendingHoldKitchenTicket()
        val targetAddress = BluetoothPrinterHelper.resolveKitchenPrinterAddress(uiState.pengaturanToko)
        if (targetAddress.isNotBlank() && BluetoothPrinterHelper.hasBluetoothPermission(context)) {
            val pairedPrinter = withContext(Dispatchers.IO) {
                withTimeoutOrNull(6_000L) {
                    BluetoothPrinterHelper.getPairedPrinters(context)
                        .getOrNull()
                        ?.firstOrNull { it.address.equals(targetAddress, ignoreCase = true) }
                }
            }
            val printRes = pairedPrinter?.let { printer ->
                withContext(Dispatchers.IO) {
                    withTimeoutOrNull(6_000L) {
                        BluetoothPrinterHelper.printKitchenTicket58mm(
                            context = context,
                            printer = printer,
                            holdOrder = pendingHold,
                            pengaturan = uiState.pengaturanToko
                        )
                    }
                }
            }
            if (printRes?.isSuccess == true && pairedPrinter != null) {
                val targetLabel = if (BluetoothPrinterHelper.hasSeparateKitchenPrinter(uiState.pengaturanToko)) {
                    "Printer Bar/Dapur (${pairedPrinter.name})"
                } else {
                    "printer default (${pairedPrinter.name})"
                }
                Toast.makeText(
                    context,
                    "Tiket Dapur dikirim ke $targetLabel.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                kitchenPrintHoldOrderId = pendingHold.id
            }
        } else {
            kitchenPrintHoldOrderId = pendingHold.id
        }
    }

    fun launchDirectPrintHoldTicket(hold: HoldOrder) {
        if (isDirectPrintingHoldTicket) return
        isDirectPrintingHoldTicket = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                withTimeoutOrNull(8_000L) {
                    BluetoothPrinterHelper.printConfiguredTarget58mm(
                        context = context,
                        target = ThermalPrintTarget.KITCHEN_TICKET,
                        pengaturan = uiState.pengaturanToko,
                        holdOrder = hold
                    )
                }
            }
            isDirectPrintingHoldTicket = false
            when {
                res == null -> {
                    Toast.makeText(
                        context,
                        "Koneksi printer timeout. Silakan pilih printer.",
                        Toast.LENGTH_SHORT
                    ).show()
                    kitchenPrintHoldOrderId = hold.id
                }
                res.isSuccess -> {
                    val printerName = res.getOrNull()?.name ?: "printer dapur"
                    Toast.makeText(
                        context,
                        "Tiket Dapur berhasil dicetak ke $printerName.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                else -> {
                    val err = res.exceptionOrNull()
                    if (err !is BluetoothPrinterHelper.PrinterNotConfiguredException) {
                        Toast.makeText(
                            context,
                            err?.message ?: "Gagal mencetak Tiket Dapur ke printer tersimpan.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    kitchenPrintHoldOrderId = hold.id
                }
            }
        }
    }

    val holdPrintPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val hold = pendingDirectPrintHold
        pendingDirectPrintHold = null
        if (hold == null) return@rememberLauncherForActivityResult
        val granted = result.values.any { it } || BluetoothPrinterHelper.hasBluetoothPermission(context)
        if (granted) {
            launchDirectPrintHoldTicket(hold)
        } else {
            kitchenPrintHoldOrderId = hold.id
        }
    }

    fun handlePrintHoldKitchenTicket(hold: HoldOrder) {
        if (BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.KITCHEN_TICKET, uiState.pengaturanToko)) {
            kitchenPrintHoldOrderId = hold.id
            return
        }
        if (!BluetoothPrinterHelper.hasBluetoothPermission(context)) {
            pendingDirectPrintHold = hold
            holdPrintPermissionLauncher.launch(BluetoothPrinterHelper.requiredPermissions())
            return
        }
        launchDirectPrintHoldTicket(hold)
    }

    val isKasirInteractive = !uiState.isPaymentScreenOpen

    LaunchedEffect(uiState.cartItems.isEmpty()) {
        if (uiState.cartItems.isEmpty()) {
            showCartSheet = false
        }
    }

    LaunchedEffect(uiState.isPaymentScreenOpen) {
        if (uiState.isPaymentScreenOpen) {
            showCartSheet = false
            showHoldInputDialog = false
            selectedMenuIdForAddOn = null
            editingCartLineId = null
        }
    }

    val onMenuCardClick: (MenuCardUi) -> Unit = { card ->
        if (isKasirInteractive) {
            val menu = card.menuWithResep
            val allowedIds = menu.allowedAddOns.map { it.id }.toSet()
            val menuSpecificAddOns = uiState.allAddOns.filter { it.addOn.id in allowedIds }
            if (!card.isTersedia) {
                viewModel.addItemToCart(menu, emptyList(), "")
            } else if (menu.menu.hasAddOn && menuSpecificAddOns.isNotEmpty()) {
                selectedMenuIdForAddOn = menu.menu.id
            } else {
                viewModel.addItemToCart(menu, emptyList(), "")
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SubtleGrayBg)
            .then(
                if (uiState.isPaymentScreenOpen) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val safeWidth = maxWidth.coerceAtLeast(1.dp)
        val safeHeight = maxHeight.coerceAtLeast(1.dp)
        val isPortrait = qiloIsPortraitLayout(safeWidth, safeHeight)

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
                        showLandscapeHoldButton = false,
                        interactionsEnabled = isKasirInteractive
                    )

                    MenuBrowserContent(
                        uiState = uiState,
                        isGridView = isGridView,
                        isLandscape = false,
                        qtyByMenuId = qtyByMenuId,
                        interactionsEnabled = isKasirInteractive,
                        onMenuClick = onMenuCardClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                PortraitStickyCartBar(
                    uiState = uiState,
                    interactionsEnabled = isKasirInteractive,
                    onOpenCartSheet = { if (isKasirInteractive) showCartSheet = true },
                    onOrderClick = { if (isKasirInteractive) showCartSheet = true }
                )
            }
        } else {
            // MODE LANDSCAPE TABLET: Split-Pane Compact (Kiri Menu 3-4 kolom, Kanan Keranjang proporsional)
            val maxAllowedCart = (safeWidth - 32.dp).coerceAtLeast(1.dp)
            val minCartWidth = 288.dp.coerceAtMost(maxAllowedCart)
            val maxCartWidth = 340.dp.coerceAtLeast(minCartWidth)
            val cartWidth = (safeWidth * 0.36f).coerceIn(minCartWidth, maxCartWidth)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        onSyncClick = viewModel::syncCloudNow,
                        interactionsEnabled = isKasirInteractive,
                        isCompact = true
                    )

                    MenuBrowserContent(
                        uiState = uiState,
                        isGridView = isGridView,
                        isLandscape = true,
                        qtyByMenuId = qtyByMenuId,
                        interactionsEnabled = isKasirInteractive,
                        onMenuClick = onMenuCardClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                CartAndPaymentPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    interactionsEnabled = isKasirInteractive,
                    onOpenHoldInput = { if (isKasirInteractive) showHoldInputDialog = true },
                    onEditCartItem = { item -> if (isKasirInteractive) editingCartLineId = item.lineId },
                    isCompact = true,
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
                    onEditCartItem = { item -> editingCartLineId = item.lineId },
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
            onDismiss = { selectedMenuIdForAddOn = null },
            onConfirm = { chosenAddOns, note ->
                viewModel.addItemToCart(menu, chosenAddOns, note)
                selectedMenuIdForAddOn = null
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
            onDismiss = { editingCartLineId = null },
            onConfirm = { chosenAddOns, note ->
                viewModel.updateCartItem(item.lineId, chosenAddOns, note)
                editingCartLineId = null
            }
        )
    }

    if (showHoldInputDialog) {
        HoldOrderInputDialog(
            initialName = uiState.namaPelangganAktif,
            initialPrintKitchenTicket = uiState.pengaturanToko.autoPrintTiketDapur,
            onDismiss = { showHoldInputDialog = false },
            onConfirm = { name, printKitchenTicket ->
                viewModel.holdCurrentOrder(name, printKitchenTicketNow = printKitchenTicket)
                showHoldInputDialog = false
            }
        )
    }

    if (uiState.isHoldListDialogOpen) {
        HoldOrderListDialog(
            holdOrders = uiState.holdOrders,
            isRefreshingHoldOrders = isRefreshingHoldOrders,
            canDeleteHold = !uiState.isKaryawanMode,
            pajakPersen = uiState.pajakPersen,
            serviceChargePersen = uiState.serviceChargePersen,
            onRefresh = viewModel::refreshHoldOrdersOnly,
            onDismiss = viewModel::dismissHoldListDialog,
            onResume = { hold ->
                viewModel.resumeHoldOrder(hold)
                viewModel.dismissHoldListDialog()
            },
            onPrintKitchenTicket = { hold ->
                handlePrintHoldKitchenTicket(hold)
            },
            onDelete = { hold ->
                viewModel.deleteHoldOrder(hold)
            }
        )
    }

    kitchenPrintHoldOrder?.let { hold ->
        BluetoothPrinterPickerDialog(
            holdOrder = hold,
            pengaturanToko = uiState.pengaturanToko,
            onDismiss = { kitchenPrintHoldOrderId = null }
        )
    }

    if (uiState.holdResumeOutOfStockItems.isNotEmpty()) {
        HoldResumeOutOfStockDialog(
            outOfStockItems = uiState.holdResumeOutOfStockItems,
            isCartEmpty = uiState.cartItems.isEmpty(),
            onDismiss = viewModel::dismissHoldResumeOutOfStockDialog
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
    onSyncClick: () -> Unit = {},
    interactionsEnabled: Boolean = true,
    isCompact: Boolean = false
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

    BackHandler(enabled = isSearchExpanded && interactionsEnabled) {
        onSearchQueryChange("")
        focusManager.clearFocus()
        isSearchExpanded = false
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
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
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                    border = BorderStroke(1.5.dp, EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompact) 38.dp else 46.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = if (isCompact) 10.dp else 12.dp, end = if (isCompact) 2.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari Menu",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari menu...",
                                    style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                enabled = interactionsEnabled,
                                singleLine = true,
                                textStyle = (if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium).copy(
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
                                onClick = { if (interactionsEnabled) onSearchQueryChange("") },
                                enabled = interactionsEnabled,
                                modifier = Modifier.size(if (isCompact) 30.dp else 36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Hapus Pencarian",
                                    tint = InkMuted,
                                    modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (interactionsEnabled) {
                                    onSearchQueryChange("")
                                    focusManager.clearFocus()
                                    isSearchExpanded = false
                                }
                            },
                            enabled = interactionsEnabled,
                            modifier = Modifier
                                .size(if (isCompact) 30.dp else 36.dp)
                                .testTag("close_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Tutup Pencarian",
                                tint = InkDark,
                                modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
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
                            onClick = { if (interactionsEnabled) onSelectKategori(kat) },
                            enabled = interactionsEnabled,
                            shape = RoundedCornerShape(50),
                            color = bgColor,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.heightIn(min = if (isCompact) 34.dp else 40.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(
                                    horizontal = if (isCompact) 11.dp else 16.dp,
                                    vertical = if (isCompact) 5.dp else 8.dp
                                )
                            ) {
                                Text(
                                    text = kat,
                                    fontSize = if (isCompact) 11.5.sp else 14.sp,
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
                    fontSize = if (isCompact) 10.5.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMuted,
                    modifier = Modifier.padding(
                        horizontal = if (isCompact) 8.dp else 10.dp,
                        vertical = if (isCompact) 4.dp else 6.dp
                    )
                )
            }
        }

        Surface(
            color = CanvasWhite,
            shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(if (isCompact) 2.dp else 3.dp)
            ) {
                Surface(
                    color = if (isSearchExpanded) MintContainer else Color.Transparent,
                    shape = RoundedCornerShape(if (isCompact) 8.dp else 9.dp),
                    modifier = Modifier
                        .size(if (isCompact) 32.dp else 40.dp)
                        .clip(RoundedCornerShape(if (isCompact) 8.dp else 9.dp))
                        .clickable(enabled = interactionsEnabled) {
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
                            modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
                        )
                    }
                }

                Surface(
                    color = MintContainer,
                    shape = RoundedCornerShape(if (isCompact) 8.dp else 9.dp),
                    modifier = Modifier
                        .size(if (isCompact) 32.dp else 40.dp)
                        .clip(RoundedCornerShape(if (isCompact) 8.dp else 9.dp))
                        .clickable(enabled = interactionsEnabled) { onToggleView(!isGridView) }
                        .testTag(if (isGridView) "toggle_list_view" else "toggle_grid_view")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isGridView) Icons.Filled.GridView else Icons.Filled.ViewList,
                            contentDescription = if (isGridView) "Ganti ke Tampilan List" else "Ganti ke Tampilan Grid",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(if (isCompact) 16.dp else 19.dp)
                        )
                    }
                }
            }
        }

        if (showLandscapeHoldButton) {
            NetworkCloudSyncButton(
                isOnline = isOnline,
                isSyncingCloud = isSyncingCloud,
                isCloudAccountLinked = isCloudLinked,
                enabled = interactionsEnabled,
                onClick = { if (interactionsEnabled) onSyncClick() },
                buttonSize = if (isCompact) 38.dp else 46.dp,
                cornerRadius = if (isCompact) 10.dp else 12.dp,
                iconSize = if (isCompact) 18.dp else 21.dp,
                modifier = Modifier.testTag("kasir_sync_button")
            )

            Surface(
                onClick = { if (interactionsEnabled) onOpenHoldList() },
                enabled = interactionsEnabled,
                shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                color = if (holdCount > 0) MintContainer else CanvasWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (holdCount > 0) EmeraldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .size(if (isCompact) 38.dp else 46.dp)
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
                            modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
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
    interactionsEnabled: Boolean = true,
    onMenuClick: (MenuCardUi) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.menuCards.isEmpty()) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = CanvasWhite,
            shape = RoundedCornerShape(if (isLandscape) 14.dp else 18.dp),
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
                        .size(if (isLandscape) 52.dp else 64.dp)
                        .clip(CircleShape)
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Coffee,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(if (isLandscape) 26.dp else 32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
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
            val safeGridWidth = maxWidth.coerceAtLeast(1.dp)
            val colCount = if (isLandscape) {
                when {
                    safeGridWidth >= 600.dp -> 4
                    safeGridWidth >= 320.dp -> 3
                    safeGridWidth >= 180.dp -> 2
                    else -> 1
                }
            } else {
                if (safeGridWidth >= 220.dp) 2 else 1
            }.coerceAtLeast(1)
            val columns = GridCells.Fixed(colCount)
            LazyVerticalGrid(
                columns = columns,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 10.dp),
                contentPadding = PaddingValues(bottom = if (isLandscape) 10.dp else 14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.menuCards, key = { it.menuWithResep.menu.id }) { card ->
                    MenuGridCard(
                        card = card,
                        qtyInCart = qtyByMenuId[card.menuWithResep.menu.id] ?: 0,
                        isCompact = isLandscape,
                        enabled = interactionsEnabled,
                        onClick = { onMenuClick(card) }
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = CanvasWhite,
            shape = RoundedCornerShape(if (isLandscape) 13.dp else 16.dp),
            border = BorderStroke(1.dp, BorderLight)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(vertical = if (isLandscape) 2.dp else 4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = uiState.menuCards,
                    key = { _, card -> card.menuWithResep.menu.id }
                ) { index, card ->
                    MenuListRow(
                        card = card,
                        qtyInCart = qtyByMenuId[card.menuWithResep.menu.id] ?: 0,
                        isCompact = isLandscape,
                        enabled = interactionsEnabled,
                        onClick = { onMenuClick(card) }
                    )
                    if (index < uiState.menuCards.lastIndex) {
                        HorizontalDivider(
                            color = BorderLight.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = if (isLandscape) 11.dp else 14.dp)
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
    interactionsEnabled: Boolean = true,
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
                    .clickable(enabled = hasItems && interactionsEnabled, onClick = onOpenCartSheet)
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
                enabled = hasItems && interactionsEnabled,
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
    enabled: Boolean = true,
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
            .heightIn(min = if (isCompact) 104.dp else 156.dp)
            .alpha(if (isAvailable) 1f else 0.62f)
            .clickable(enabled = enabled, onClick = onClick)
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
        shape = RoundedCornerShape(if (isCompact) 13.dp else 16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Aksen garis atas penanda item aktif di keranjang
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompact) 3.dp else 4.dp)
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
                    .heightIn(min = if (isCompact) 100.dp else 152.dp)
                    .padding(horizontal = if (isCompact) 9.dp else 12.dp, vertical = if (isCompact) 7.dp else 10.dp),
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
                            fontSize = if (isCompact) 9.5.sp else 11.sp,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 6.dp else 8.dp,
                                vertical = if (isCompact) 2.dp else 3.dp
                            )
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
                                    fontSize = if (isCompact) 9.5.sp else 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompact) 6.dp else 8.dp,
                                        vertical = if (isCompact) 2.dp else 3.dp
                                    )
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
                                    fontSize = if (isCompact) 9.5.sp else 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAvailable) EmeraldDeep else TerracottaRed,
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompact) 6.dp else 8.dp,
                                        vertical = if (isCompact) 2.dp else 3.dp
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = menu.nama,
                        fontSize = if (isCompact) 13.sp else 16.sp,
                        lineHeight = if (isCompact) 16.sp else 20.sp,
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
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = CaramelAccent,
                                modifier = Modifier.size(if (isCompact) 11.dp else 12.dp)
                            )
                            Text(
                                text = "Pilih varian",
                                fontSize = if (isCompact) 10.sp else 11.sp,
                                color = CaramelAccent,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CurrencyFormatter.formatRupiah(menu.hargaJual),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 13.sp else 15.sp,
                        color = EmeraldPrimary
                    )

                    if (isAvailable) {
                        Box(
                            modifier = Modifier
                                .size(if (isCompact) 24.dp else 30.dp)
                                .clip(CircleShape)
                                .background(if (inCart) EmeraldPrimary else MintContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah ${menu.nama}",
                                tint = if (inCart) Color.White else EmeraldDeep,
                                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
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
    isCompact: Boolean = false,
    enabled: Boolean = true,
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
            .heightIn(min = if (isCompact) 46.dp else 58.dp)
            .background(if (inCart) MintContainer.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (isAvailable) 1f else 0.56f)
            .padding(
                horizontal = if (isCompact) 11.dp else 14.dp,
                vertical = if (isCompact) 6.dp else 10.dp
            )
            .testTag("menu_list_row_${menu.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 9.dp else 12.dp)
    ) {
        if (inCart) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (isCompact) 28.dp else 34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(EmeraldPrimary)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 1.dp else 3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = menu.nama,
                    fontSize = if (isCompact) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (hasVariants) {
                    Text(
                        text = "• Varian",
                        fontSize = if (isCompact) 10.sp else 11.sp,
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
                    fontSize = if (isCompact) 10.5.sp else 11.sp,
                    color = InkMuted.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Text(
                text = CurrencyFormatter.formatRupiah(menu.hargaJual),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompact) 12.5.sp else 13.5.sp,
                color = if (isAvailable) EmeraldDeep else InkMuted,
                maxLines = 1
            )

            when {
                inCart -> {
                    Box(
                        modifier = Modifier
                            .height(if (isCompact) 24.dp else 28.dp)
                            .clip(RoundedCornerShape(if (isCompact) 7.dp else 8.dp))
                            .background(EmeraldPrimary)
                            .padding(horizontal = if (isCompact) 7.dp else 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${qtyInCart}x",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                isAvailable -> {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 24.dp else 28.dp)
                            .clip(RoundedCornerShape(if (isCompact) 7.dp else 8.dp))
                            .background(MintContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Tambah ${menu.nama}",
                            tint = EmeraldDeep,
                            modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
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
    interactionsEnabled: Boolean = true,
    onOpenHoldInput: () -> Unit,
    onEditCartItem: (CartItem) -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = CanvasWhite,
        shape = RoundedCornerShape(if (isCompact) 16.dp else 20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        CartPanelContent(
            uiState = uiState,
            viewModel = viewModel,
            interactionsEnabled = interactionsEnabled,
            onOpenHoldInput = onOpenHoldInput,
            onEditCartItem = onEditCartItem,
            onOrderClick = { if (interactionsEnabled) viewModel.openPaymentScreen() },
            isCompact = isCompact,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CartPanelContent(
    uiState: KasirUiState,
    viewModel: KasirViewModel,
    interactionsEnabled: Boolean = true,
    onOpenHoldInput: () -> Unit,
    onEditCartItem: (CartItem) -> Unit,
    onOrderClick: () -> Unit,
    onCloseSheet: (() -> Unit)? = null,
    isCompact: Boolean = false,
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
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 8.dp else 12.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 32.dp else 40.dp)
                            .clip(RoundedCornerShape(if (isCompact) 9.dp else 12.dp))
                            .background(EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompact) 16.dp else 20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Pesanan Aktif",
                                fontSize = if (isCompact) 14.sp else 16.sp,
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
                                        fontSize = if (isCompact) 10.sp else 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(
                                            horizontal = if (isCompact) 6.dp else 8.dp,
                                            vertical = if (isCompact) 1.dp else 2.dp
                                        )
                                    )
                                }
                            }
                        }
                        if (uiState.namaPelangganAktif.isNotBlank()) {
                            Text(
                                text = "Open Bill: ${uiState.namaPelangganAktif}",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = if (hasItems) "Siap diproses ke pembayaran" else "Pilih menu untuk memulai",
                                fontSize = if (isCompact) 10.5.sp else 11.sp,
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
                        shape = RoundedCornerShape(if (isCompact) 8.dp else 10.dp),
                        modifier = Modifier
                            .then(if (isCompact) Modifier else Modifier.minimumInteractiveComponentSize())
                            .testTag("hold_order_button")
                    ) {
                        IconButton(
                            onClick = { if (interactionsEnabled) onOpenHoldInput() },
                            enabled = hasItems && interactionsEnabled,
                            modifier = Modifier.size(if (isCompact) 34.dp else 40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = "Simpan Hold Order",
                                tint = if (hasItems) EmeraldDeep else InkMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
                            )
                        }
                    }

                    Surface(
                        color = if (hasItems) TerracottaContainer else NeutralChipSurface,
                        shape = RoundedCornerShape(if (isCompact) 8.dp else 10.dp),
                        modifier = Modifier
                            .then(if (isCompact) Modifier else Modifier.minimumInteractiveComponentSize())
                            .testTag("clear_cart_button")
                    ) {
                        IconButton(
                            onClick = { if (interactionsEnabled) viewModel.clearCart() },
                            enabled = hasItems && interactionsEnabled,
                            modifier = Modifier.size(if (isCompact) 34.dp else 40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Kosongkan Keranjang",
                                tint = if (hasItems) TerracottaRed else InkMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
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
                        .padding(if (isCompact) 12.dp else 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = rememberCachedResourcePainter(resId = R.drawable.img_coffee_header, maxDimensionPx = 768),
                        contentDescription = "Ilustrasi kasir kosong",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(
                                width = if (isCompact) 112.dp else 160.dp,
                                height = if (isCompact) 74.dp else 108.dp
                            )
                            .clip(RoundedCornerShape(if (isCompact) 12.dp else 16.dp))
                    )
                    Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 12.dp))
                    Text(
                        text = "Keranjang masih kosong",
                        fontSize = if (isCompact) 13.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark
                    )
                    Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 4.dp))
                    Text(
                        text = "Ketuk menu di panel kiri untuk menambahkan pesanan.",
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (onCloseSheet == null) Modifier.fillMaxHeight() else Modifier.heightIn(max = 320.dp)),
                    contentPadding = PaddingValues(
                        horizontal = if (isCompact) 9.dp else 12.dp,
                        vertical = if (isCompact) 7.dp else 10.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                ) {
                    items(uiState.cartItems, key = { it.lineId }) { item ->
                        CartItemRow(
                            item = item,
                            isCompact = isCompact,
                            enabled = interactionsEnabled,
                            onEdit = { if (interactionsEnabled) onEditCartItem(item) },
                            onIncrement = { if (interactionsEnabled) viewModel.incrementCartItem(item.lineId) },
                            onDecrement = { if (interactionsEnabled) viewModel.decrementCartItem(item.lineId) },
                            onRemove = { if (interactionsEnabled) viewModel.removeCartItem(item.lineId) }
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
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 7.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
        ) {
            Surface(
                color = SubtleGrayBg,
                shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompact) 2.dp else 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 4.dp)
                ) {
                    OrderType.entries.forEach { orderType ->
                        val selected = uiState.tipePesanan == orderType
                        val icon = when (orderType) {
                            OrderType.DINE_IN -> Icons.Filled.Restaurant
                            OrderType.TAKE_AWAY -> Icons.Filled.TakeoutDining
                            OrderType.DELIVERY -> Icons.Filled.DeliveryDining
                        }
                        Surface(
                            onClick = { if (interactionsEnabled) viewModel.onTipePesananChange(orderType) },
                            enabled = interactionsEnabled,
                            shape = RoundedCornerShape(if (isCompact) 8.dp else 9.dp),
                            color = if (selected) EmeraldPrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isCompact) 32.dp else 38.dp)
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
                                    modifier = Modifier.size(if (isCompact) 13.dp else 14.dp)
                                )
                                Spacer(modifier = Modifier.width(if (isCompact) 3.dp else 4.dp))
                                Text(
                                    text = orderType.label,
                                    fontSize = if (isCompact) 10.5.sp else 11.sp,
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
                QiloCompactTextField(
                    value = uiState.nomorMejaInput,
                    onValueChange = viewModel::onNomorMejaChange,
                    enabled = interactionsEnabled,
                    isCompact = isCompact,
                    placeholder = {
                        Text(
                            "No. Meja (opsional, misal: 04)",
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            color = InkMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.TableRestaurant,
                            contentDescription = null,
                            tint = EmeraldDeep,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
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
                .padding(
                    horizontal = if (isCompact) 11.dp else 14.dp,
                    vertical = if (isCompact) 8.dp else 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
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
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        color = InkMuted
                    )
                    Text(
                        text = CurrencyFormatter.formatRupiah(uiState.subtotal),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = if (isCompact) 11.sp else 12.sp,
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
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            color = InkMuted
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.serviceChargeRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 11.sp else 12.sp,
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
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            color = InkMuted
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(uiState.pajakRupiah),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkDark
                        )
                    }
                }
                HorizontalDivider(
                    color = BorderLight.copy(alpha = 0.8f),
                    modifier = Modifier.padding(vertical = 1.dp)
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
                    fontSize = if (isCompact) 13.5.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
                Text(
                    text = CurrencyFormatter.formatRupiah(uiState.totalSebelumPembulatan),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 17.sp else 22.sp,
                    color = EmeraldPrimary
                )
            }

            if (!isCompact) {
                Spacer(modifier = Modifier.height(2.dp))
            }

            Button(
                onClick = onOrderClick,
                enabled = hasItems && interactionsEnabled,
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
                    .height(if (isCompact) 40.dp else 52.dp)
                    .testTag("bayar_button")
            ) {
                Icon(
                    Icons.Filled.ShoppingCartCheckout,
                    contentDescription = null,
                    modifier = Modifier.size(if (isCompact) 17.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Konfirmasi Pesanan",
                    fontSize = if (isCompact) 13.sp else 15.sp,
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
    isCompact: Boolean = false,
    enabled: Boolean = true,
    onEdit: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = CanvasWhite,
        shape = RoundedCornerShape(if (isCompact) 11.dp else 14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 9.dp else 12.dp,
                    vertical = if (isCompact) 7.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 3.dp)
            ) {
                Text(
                    text = item.menuWithResep.menu.nama,
                    fontSize = if (isCompact) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.addOnsSummary.isNotBlank()) {
                    Text(
                        text = "+ ${item.addOnsSummary}",
                        fontSize = if (isCompact) 10.5.sp else 11.sp,
                        color = CaramelAccent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.catatan.isNotBlank()) {
                    Text(
                        text = "Catatan: ${item.catatan}",
                        fontSize = if (isCompact) 10.5.sp else 11.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = CurrencyFormatter.formatRupiah(item.subtotal),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 12.sp else 13.sp,
                    color = EmeraldPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(if (isCompact) 24.dp else 32.dp)
                        .clip(RoundedCornerShape(if (isCompact) 6.dp else 8.dp))
                        .clickable(enabled = enabled, onClick = onEdit)
                        .testTag("edit_cart_item_${item.lineId}"),
                    shape = RoundedCornerShape(if (isCompact) 6.dp else 8.dp),
                    color = CaramelContainer,
                    border = BorderStroke(1.dp, CaramelAccent.copy(alpha = 0.45f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit varian atau add-on",
                            tint = CaramelAccent,
                            modifier = Modifier.size(if (isCompact) 13.dp else 16.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(if (isCompact) 24.dp else 32.dp)
                        .clip(RoundedCornerShape(if (isCompact) 6.dp else 8.dp))
                        .clickable(enabled = enabled, onClick = onDecrement),
                    shape = RoundedCornerShape(if (isCompact) 6.dp else 8.dp),
                    color = NeutralChipSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Kurangi",
                            tint = InkDark,
                            modifier = Modifier.size(if (isCompact) 13.dp else 16.dp)
                        )
                    }
                }

                Text(
                    text = "${item.qty}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 12.sp else 14.sp,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(if (isCompact) 18.dp else 24.dp)
                )

                Surface(
                    modifier = Modifier
                        .size(if (isCompact) 24.dp else 32.dp)
                        .clip(RoundedCornerShape(if (isCompact) 6.dp else 8.dp))
                        .clickable(enabled = enabled, onClick = onIncrement),
                    shape = RoundedCornerShape(if (isCompact) 6.dp else 8.dp),
                    color = EmeraldPrimary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Tambah",
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompact) 13.dp else 16.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.size(if (isCompact) 24.dp else 34.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Hapus item",
                    tint = TerracottaRed,
                    modifier = Modifier.size(if (isCompact) 15.dp else 18.dp)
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
    initialPrintKitchenTicket: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var printKitchenTicket by rememberSaveable { mutableStateOf(initialPrintKitchenTicket) }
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { printKitchenTicket = !printKitchenTicket }
                        .padding(vertical = 4.dp)
                        .testTag("hold_print_kitchen_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = printKitchenTicket,
                        onCheckedChange = { printKitchenTicket = it },
                        modifier = Modifier.testTag("hold_print_kitchen_checkbox")
                    )
                    Text(
                        text = "Cetak Tiket Dapur / Barista setelah Hold",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = InkDark
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, printKitchenTicket) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_hold_order_button")
            ) {
                Text(
                    text = if (printKitchenTicket) "Hold & Cetak" else "Simpan Hold",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

private fun formatHoldOrderNumber(hold: HoldOrder): String =
    HoldOrderItemDraft.resolveDisplayOrderNumber(hold)

private fun formatHoldPercentLabel(percent: Double): String {
    return if (percent % 1.0 == 0.0) {
        percent.toInt().toString()
    } else {
        String.format(java.util.Locale("id", "ID"), "%.1f", percent)
    }
}

@Composable
private fun HoldOrderListDialog(
    holdOrders: List<HoldOrder>,
    isRefreshingHoldOrders: Boolean,
    canDeleteHold: Boolean,
    pajakPersen: Double,
    serviceChargePersen: Double,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    onResume: (HoldOrder) -> Unit,
    onPrintKitchenTicket: (HoldOrder) -> Unit,
    onDelete: (HoldOrder) -> Unit
) {
    var selectedHoldDetail by remember { mutableStateOf<Pair<Int, HoldOrder>?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val indexedHoldOrders = remember(holdOrders) {
        holdOrders.mapIndexed { idx, hold -> (idx + 1) to hold }
    }
    val filteredHoldOrders = remember(indexedHoldOrders, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            indexedHoldOrders
        } else {
            indexedHoldOrders.filter { (queueNum, hold) ->
                val orderNumber = formatHoldOrderNumber(hold)
                hold.namaPelangganAtauMeja.contains(q, ignoreCase = true) ||
                    orderNumber.contains(q, ignoreCase = true) ||
                    hold.nomorMeja.contains(q, ignoreCase = true) ||
                    "#$queueNum".contains(q, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(holdOrders) {
        selectedHoldDetail = selectedHoldDetail?.let { (_, currentHold) ->
            val updatedIndex = holdOrders.indexOfFirst { it.id == currentHold.id }
            if (updatedIndex >= 0) {
                (updatedIndex + 1) to holdOrders[updatedIndex]
            } else {
                null
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.BottomSheetMaxWidth),
        containerColor = CanvasWhite,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MintContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmarks,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Daftar Pesanan Di-Hold (${holdOrders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshingHoldOrders,
                    modifier = Modifier.testTag("refresh_hold_orders_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Segarkan Pesanan Di-Hold",
                        tint = if (isRefreshingHoldOrders) EmeraldPrimary.copy(alpha = 0.45f) else EmeraldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    if (isRefreshingHoldOrders) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .testTag("hold_orders_refresh_progress"),
                                color = EmeraldPrimary,
                                trackColor = MintContainer
                            )
                            Text(
                                text = "Mengecek pesanan baru...",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = EmeraldDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (holdOrders.isEmpty()) {
                    Text(
                        text = "Belum ada pesanan yang di-hold.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SubtleGrayBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = InkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Cari nama / No. Antrean (mis. QL-7A4K)",
                                        fontSize = 11.sp,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        color = InkDark,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(EmeraldPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hold_order_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Hapus Pencarian",
                                    tint = InkMuted,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { searchQuery = "" }
                                        .testTag("hold_order_search_clear")
                                )
                            }
                        }
                    }

                    if (filteredHoldOrders.isEmpty()) {
                        Text(
                            text = "Tidak ada pesanan hold yang cocok dengan \"$searchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredHoldOrders, key = { (_, hold) -> hold.id }) { (queueNumber, hold) ->
                                val orderNumber = formatHoldOrderNumber(hold)
                                val isWebOrder = HoldOrderItemDraft.isOnlineQueueOrderCode(orderNumber)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SubtleGrayBg,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hold_order_card_${hold.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedHoldDetail = queueNumber to hold }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                                .testTag("hold_order_detail_trigger_${hold.id}"),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    color = MintContainer,
                                                    shape = RoundedCornerShape(5.dp),
                                                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        text = "#$queueNumber",
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        color = EmeraldDeep,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Text(
                                                    text = hold.namaPelangganAtauMeja,
                                                    fontSize = 13.sp,
                                                    lineHeight = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InkDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Text(
                                                    text = CurrencyFormatter.formatHourMinute(hold.waktuHold),
                                                    fontSize = 10.sp,
                                                    lineHeight = 14.sp,
                                                    color = InkMuted,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = if (isWebOrder) "No. Antrean: $orderNumber" else "No. Order: $orderNumber",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                                lineHeight = 14.sp,
                                                fontWeight = if (isWebOrder) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isWebOrder) EmeraldDeep else InkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = CurrencyFormatter.formatRupiah(hold.totalEstimasi),
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    lineHeight = 15.sp,
                                                    color = EmeraldPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Visibility,
                                                        contentDescription = null,
                                                        tint = InkMuted,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "Detail",
                                                        fontSize = 10.sp,
                                                        lineHeight = 13.sp,
                                                        color = InkMuted,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { onPrintKitchenTicket(hold) },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("print_kitchen_hold_button_${hold.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Print,
                                                    contentDescription = "Cetak Tiket Dapur",
                                                    tint = EmeraldDeep,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (canDeleteHold) {
                                                IconButton(
                                                    onClick = { onDelete(hold) },
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .testTag("delete_hold_button_${hold.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "Hapus Hold",
                                                        tint = TerracottaRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Button(
                                                onClick = { onResume(hold) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                                shape = RoundedCornerShape(9.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .height(32.dp)
                                                    .testTag("resume_hold_button_${hold.id}")
                                            ) {
                                                Text("Lanjut", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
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
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )

    selectedHoldDetail?.let { (queueNumber, hold) ->
        HoldOrderDetailDialog(
            queueNumber = queueNumber,
            hold = hold,
            canDeleteHold = canDeleteHold,
            pajakPersen = pajakPersen,
            serviceChargePersen = serviceChargePersen,
            onDismiss = { selectedHoldDetail = null },
            onResume = {
                selectedHoldDetail = null
                onResume(hold)
            },
            onPrintKitchenTicket = {
                onPrintKitchenTicket(hold)
            },
            onDelete = {
                selectedHoldDetail = null
                onDelete(hold)
            }
        )
    }
}

@Composable
private fun HoldOrderDetailDialog(
    queueNumber: Int,
    hold: HoldOrder,
    canDeleteHold: Boolean,
    pajakPersen: Double,
    serviceChargePersen: Double,
    onDismiss: () -> Unit,
    onResume: () -> Unit,
    onPrintKitchenTicket: () -> Unit,
    onDelete: () -> Unit
) {
    val parsedItems = remember(hold.itemsJson) {
        HoldOrderItemDraft.fromJson(hold.itemsJson)
    }
    val orderNumber = remember(hold.id, hold.cloudId, hold.itemsJson, hold.namaPelangganAtauMeja) {
        formatHoldOrderNumber(hold)
    }
    val isWebOrder = remember(orderNumber) {
        HoldOrderItemDraft.isOnlineQueueOrderCode(orderNumber)
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val itemsSubtotal = remember(parsedItems, hold.totalEstimasi) {
        if (parsedItems.isNotEmpty()) {
            parsedItems.sumOf { (it.hargaMenu + it.hargaTambahanAddOn) * it.qty }
        } else {
            hold.totalEstimasi
        }
    }
    val isPercentDiscount = hold.tipeDiskon.equals("PERSEN", ignoreCase = true)
    val diskonRupiah = remember(itemsSubtotal, hold.tipeDiskon, hold.nilaiDiskon) {
        if (isPercentDiscount) {
            ((itemsSubtotal * hold.nilaiDiskon.coerceIn(0L, 100L)) / 100.0).roundToLong()
        } else {
            hold.nilaiDiskon.coerceIn(0L, itemsSubtotal)
        }
    }
    val setelahDiskon = (itemsSubtotal - diskonRupiah).coerceAtLeast(0L)
    val computedService = ((setelahDiskon * serviceChargePersen.coerceIn(0.0, 100.0)) / 100.0).roundToLong()
    val computedPajak = (((setelahDiskon + computedService) * pajakPersen.coerceIn(0.0, 100.0)) / 100.0).roundToLong()
    val totalTagihan = if (hold.totalEstimasi > 0L || parsedItems.isEmpty()) {
        hold.totalEstimasi
    } else {
        (setelahDiskon + computedService + computedPajak).coerceAtLeast(0L)
    }
    val extraChargesDiff = (totalTagihan - setelahDiskon).coerceAtLeast(0L)
    val matchesCurrentRates = extraChargesDiff == (computedService + computedPajak)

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
                    .qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth)
                    .heightIn(max = maxDialogHeight)
                    .testTag("hold_order_detail_dialog"),
                shape = RoundedCornerShape(22.dp),
                color = CanvasWhite,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MintContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = EmeraldDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Detail Pesanan Di-Hold",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isWebOrder) "No. Antrean: $orderNumber" else "No. Order: $orderNumber",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isWebOrder) EmeraldDeep else InkMuted
                                    )
                                }
                            }

                            Surface(
                                color = MintContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "#$queueNumber",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = EmeraldDeep,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            color = SubtleGrayBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hold.namaPelangganAtauMeja,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val orderLabel = buildString {
                                        append(hold.tipePesanan.ifBlank { "Dine-In" })
                                        if (hold.nomorMeja.isNotBlank()) {
                                            append(" • Meja ${hold.nomorMeja}")
                                        }
                                    }
                                    Surface(
                                        color = NeutralChipSurface,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = orderLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Waktu Hold: ${CurrencyFormatter.formatDateTime(hold.waktuHold)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = BorderLight)

                    // Scrollable items + total summary
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Daftar Item (${parsedItems.sumOf { it.qty }} item)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )

                        if (parsedItems.isEmpty()) {
                            Surface(
                                color = SubtleGrayBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Rincian item pesanan tidak tersedia.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                parsedItems.forEach { item ->
                                    val unitPrice = item.hargaMenu + item.hargaTambahanAddOn
                                    val lineSubtotal = unitPrice * item.qty
                                    Surface(
                                        color = SubtleGrayBg,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, BorderLight),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = item.namaMenu,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InkDark
                                                )
                                                Text(
                                                    text = "${item.qty} x ${CurrencyFormatter.formatRupiah(unitPrice)}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 11.sp,
                                                    color = InkMuted
                                                )
                                                if (item.addOnsSummary.isNotBlank()) {
                                                    Text(
                                                        text = "Add-on: ${item.addOnsSummary}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldDeep
                                                    )
                                                }
                                                if (item.catatan.isNotBlank()) {
                                                    Text(
                                                        text = "Catatan: ${item.catatan}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = InkMuted
                                                    )
                                                }
                                            }
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(lineSubtotal),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = InkDark
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            color = MintContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Subtotal",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(itemsSubtotal),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkDark
                                    )
                                }

                                if (diskonRupiah > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isPercentDiscount) {
                                                "Diskon (${hold.nilaiDiskon}%)"
                                            } else {
                                                "Diskon"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TerracottaRed
                                        )
                                        Text(
                                            text = "-${CurrencyFormatter.formatRupiah(diskonRupiah)}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TerracottaRed
                                        )
                                    }
                                }

                                if (matchesCurrentRates) {
                                    if (computedService > 0L) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Service (${formatHoldPercentLabel(serviceChargePersen)}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(computedService),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = InkDark
                                            )
                                        }
                                    }
                                    if (computedPajak > 0L) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Pajak (${formatHoldPercentLabel(pajakPersen)}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupiah(computedPajak),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = InkDark
                                            )
                                        }
                                    }
                                } else if (extraChargesDiff > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Pajak & Service",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatRupiah(extraChargesDiff),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkDark
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    color = EmeraldPrimary.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total Tagihan",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkDark
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(totalTagihan),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BorderLight)

                    // Action buttons footer
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onResume,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("detail_hold_resume_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingCartCheckout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lanjut ke Kasir", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onPrintKitchenTicket,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldDeep),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("detail_hold_print_kitchen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Print,
                                contentDescription = "Cetak Tiket Dapur / Barista",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cetak Tiket Dapur / Barista", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("detail_hold_close_button")
                            ) {
                                Text("Tutup", fontWeight = FontWeight.SemiBold, color = InkDark)
                            }

                            if (canDeleteHold) {
                                OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TerracottaRed),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_hold_delete_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Hapus", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            properties = QiloDialogProperties,
            modifier = Modifier.qiloDialogBounds(QiloResponsiveTokens.PinDialogMaxWidth),
            containerColor = CanvasWhite,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Hapus Pesanan Di-Hold?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "Pesanan #$queueNumber ($orderNumber) atas nama \"${hold.namaPelangganAtauMeja}\" akan dihapus dari daftar hold.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal", color = InkDark)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_delete_hold_detail_button")
                ) {
                    Text("Ya, Hapus", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HoldResumeOutOfStockDialog(
    outOfStockItems: List<String>,
    isCartEmpty: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = QiloDialogProperties,
        modifier = Modifier
            .qiloDialogBounds(QiloResponsiveTokens.DialogStandardMaxWidth)
            .testTag("hold_out_of_stock_dialog"),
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
                        .background(AmberWarningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = TerracottaRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "Beberapa Item Stok Habis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Item berikut tidak dimasukkan ke keranjang karena stok sudah habis. Hanya item yang masih tersedia yang masuk ke keranjang:",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                Surface(
                    color = AmberWarningContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        outOfStockItems.forEach { entry ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "•",
                                    fontWeight = FontWeight.Bold,
                                    color = TerracottaRed,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = entry,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = InkDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (isCartEmpty) {
                    Text(
                        text = "Seluruh item pada pesanan hold tersebut stoknya habis, sehingga keranjang kasir tidak terisi item.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerracottaRed,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("hold_out_of_stock_acknowledge_button")
            ) {
                Text("Mengerti", fontWeight = FontWeight.Bold)
            }
        }
    )
}
