package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.ShiftLiveSummary
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.repository.PosRepository
import com.example.util.CashRoundingHelper
import com.example.util.CashRoundingMode
import com.example.util.CashRoundingResult
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.floor
import kotlin.math.roundToLong

enum class DiscountType(val label: String) {
    NOMINAL("Rp"),
    PERSEN("%")
}

enum class OrderType(val label: String) {
    DINE_IN("Dine-In"),
    TAKE_AWAY("Take Away"),
    DELIVERY("Delivery");

    companion object {
        fun fromLabel(label: String): OrderType =
            entries.find { it.label.equals(label.trim(), ignoreCase = true) } ?: DINE_IN
    }
}

enum class PaymentMethod(val label: String) {
    TUNAI("Tunai"),
    QRIS("QRIS / Transfer"),
    SPLIT("Tunai + QRIS")
}

data class CartItem(
    val lineId: String = UUID.randomUUID().toString(),
    val menuWithResep: MenuWithResep,
    val selectedAddOns: List<AddOnWithResep> = emptyList(),
    val catatan: String = "",
    val qty: Int = 1
) {
    val addOnTotalPerUnit: Long
        get() = selectedAddOns.sumOf { it.addOn.hargaTambahan }

    val unitPrice: Long
        get() = menuWithResep.menu.hargaJual + addOnTotalPerUnit

    val subtotal: Long
        get() = unitPrice * qty

    val addOnsSummary: String
        get() = selectedAddOns.joinToString(", ") {
            "${it.addOn.nama} (+${CurrencyFormatter.formatRupiah(it.addOn.hargaTambahan)})"
        }
}

data class MenuCardUi(
    val menuWithResep: MenuWithResep,
    val isTersedia: Boolean,
    val sisaPorsiMaks: Int
)

data class KasirUiState(
    val searchQuery: String = "",
    val selectedKategori: String = "Semua",
    val categories: List<String> = listOf("Semua", "Kopi", "Non-Kopi", "Makanan"),
    val menuCards: List<MenuCardUi> = emptyList(),
    val allMenus: List<MenuWithResep> = emptyList(),
    val allAddOns: List<AddOnWithResep> = emptyList(),
    val bahanMap: Map<Long, BahanBaku> = emptyMap(),
    val cartAllocatedBahan: Map<Long, Double> = emptyMap(),
    val cartItems: List<CartItem> = emptyList(),
    val holdOrders: List<HoldOrder> = emptyList(),
    val activeHoldOrderId: Long? = null,
    val namaPelangganAktif: String = "",
    val tipePesanan: OrderType = OrderType.DINE_IN,
    val nomorMejaInput: String = "",
    val tipeDiskon: DiscountType = DiscountType.PERSEN,
    val nilaiDiskonInput: String = "",
    val keteranganDiskonInput: String = "",
    val metodePembayaran: PaymentMethod = PaymentMethod.TUNAI,
    val uangDiterimaInput: String = "",
    val nominalTunaiSplitInput: String = "",
    val isPaymentScreenOpen: Boolean = false,
    val isProcessingCheckout: Boolean = false,
    val lastCompletedTransaksi: TransaksiWithDetails? = null,
    val pendingHoldKitchenTicket: HoldOrder? = null,
    val pengaturanToko: PengaturanToko = PengaturanToko(),
    val shiftSummary: ShiftLiveSummary = ShiftLiveSummary(),
    val isHoldListDialogOpen: Boolean = false,
    val holdResumeOutOfStockItems: List<String> = emptyList(),
    val isSyncingCloud: Boolean = false,
    val feedbackMessage: String? = null
) {
    val subtotal: Long
        get() = cartItems.sumOf { it.subtotal }

    val nilaiDiskonParsed: Long
        get() = nilaiDiskonInput.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val diskonRupiah: Long
        get() = when (tipeDiskon) {
            DiscountType.PERSEN -> ((subtotal * nilaiDiskonParsed.coerceIn(0L, 100L)) / 100.0).roundToLong()
            DiscountType.NOMINAL -> nilaiDiskonParsed.coerceIn(0L, subtotal)
        }

    val setelahDiskon: Long
        get() = (subtotal - diskonRupiah).coerceAtLeast(0L)

    val serviceChargePersen: Double
        get() = pengaturanToko.serviceChargePersen.coerceIn(0.0, 100.0)

    val serviceChargeRupiah: Long
        get() = ((setelahDiskon * serviceChargePersen) / 100.0).roundToLong()

    val pajakPersen: Double
        get() = pengaturanToko.pajakPersen.coerceIn(0.0, 100.0)

    val pajakRupiah: Long
        get() = (((setelahDiskon + serviceChargeRupiah) * pajakPersen) / 100.0).roundToLong()

    val cashRoundingStep: Int
        get() = CashRoundingHelper.normalizeStep(pengaturanToko.cashRoundingStep)

    val cashRoundingMode: CashRoundingMode
        get() = CashRoundingMode.fromCode(pengaturanToko.cashRoundingMode)

    val totalSebelumPembulatan: Long
        get() = (setelahDiskon + serviceChargeRupiah + pajakRupiah).coerceAtLeast(0L)

    val cashRoundingResult: CashRoundingResult
        get() = CashRoundingHelper.calculate(
            rawTotal = totalSebelumPembulatan,
            metodePembayaran = metodePembayaran.label,
            step = cashRoundingStep,
            modeCode = cashRoundingMode.code
        )

    val pembulatanRupiah: Long
        get() = cashRoundingResult.pembulatanRupiah

    val totalBayar: Long
        get() = cashRoundingResult.roundedTotal

    val nominalTunaiSplitParsed: Long
        get() = nominalTunaiSplitInput.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val nominalQrisSplit: Long
        get() = if (metodePembayaran == PaymentMethod.SPLIT) {
            (totalBayar - nominalTunaiSplitParsed).coerceAtLeast(0L)
        } else 0L

    val uangDiterimaParsed: Long
        get() = when (metodePembayaran) {
            PaymentMethod.QRIS, PaymentMethod.SPLIT -> totalBayar
            PaymentMethod.TUNAI -> uangDiterimaInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
        }

    val kembalian: Long
        get() = if (metodePembayaran == PaymentMethod.TUNAI) {
            (uangDiterimaParsed - totalBayar).coerceAtLeast(0L)
        } else 0L

    val isPaymentValid: Boolean
        get() = when (metodePembayaran) {
            PaymentMethod.QRIS -> true
            PaymentMethod.TUNAI -> uangDiterimaParsed >= totalBayar
            PaymentMethod.SPLIT -> totalBayar >= 2L && nominalTunaiSplitParsed in 1L until totalBayar
        }

    val isCashSufficient: Boolean
        get() = isPaymentValid

    val isDiskonValid: Boolean
        get() = when (tipeDiskon) {
            DiscountType.NOMINAL -> nilaiDiskonParsed <= subtotal
            DiscountType.PERSEN -> nilaiDiskonParsed <= 100L
        }

    val diskonErrorMessage: String?
        get() = when {
            tipeDiskon == DiscountType.NOMINAL && nilaiDiskonParsed > subtotal ->
                "Diskon tidak boleh melebihi subtotal (${CurrencyFormatter.formatRupiah(subtotal)})"
            tipeDiskon == DiscountType.PERSEN && nilaiDiskonParsed > 100L ->
                "Diskon persen maksimal 100%"
            else -> null
        }

    val canCheckout: Boolean
        get() = cartItems.isNotEmpty() && !isProcessingCheckout && isDiskonValid && isPaymentValid

    val isKaryawanMode: Boolean
        get() = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()
}

private data class KasirDraftState(
    val searchQuery: String = "",
    val selectedKategori: String = "Semua",
    val cartItems: List<CartItem> = emptyList(),
    val activeHoldOrderId: Long? = null,
    val activeOrderCode: String = "",
    val namaPelangganAktif: String = "",
    val tipePesanan: OrderType = OrderType.DINE_IN,
    val nomorMejaInput: String = "",
    val tipeDiskon: DiscountType = DiscountType.PERSEN,
    val nilaiDiskonInput: String = "",
    val keteranganDiskonInput: String = "",
    val metodePembayaran: PaymentMethod = PaymentMethod.TUNAI,
    val uangDiterimaInput: String = "",
    val nominalTunaiSplitInput: String = "",
    val isPaymentScreenOpen: Boolean = false,
    val isProcessingCheckout: Boolean = false,
    val lastCompletedTransaksi: TransaksiWithDetails? = null,
    val pendingHoldKitchenTicket: HoldOrder? = null,
    val isHoldListDialogOpen: Boolean = false,
    val holdResumeOutOfStockItems: List<String> = emptyList(),
    val isSyncingCloud: Boolean = false,
    val feedbackMessage: String? = null
)

private data class KasirCatalogSnapshot(
    val menus: List<MenuWithResep>,
    val addOns: List<AddOnWithResep>,
    val bahanList: List<BahanBaku>,
    val kategoriList: List<Kategori>
)

class KasirViewModel(private val repository: PosRepository) : ViewModel() {

    private val draftState = MutableStateFlow(KasirDraftState())
    private val _isRefreshingHoldOrders = MutableStateFlow(false)
    val isRefreshingHoldOrders: StateFlow<Boolean> = _isRefreshingHoldOrders.asStateFlow()

    init {
        viewModelScope.launch {
            var lastSeenUserId: String? = null
            repository.pengaturanToko
                .map { it.userId.trim() }
                .distinctUntilChanged()
                .collect { newUserId ->
                    val prev = lastSeenUserId
                    lastSeenUserId = newUserId
                    if (prev != null && !prev.equals(newUserId, ignoreCase = true)) {
                        draftState.value = KasirDraftState()
                        _isRefreshingHoldOrders.value = false
                    }
                }
        }
    }

    private val catalogFlow = combine(
        repository.allMenuWithResep,
        repository.allAddOnWithResep,
        repository.allBahan,
        repository.allKategori
    ) { menus, addOns, bahanList, kategoriList ->
        KasirCatalogSnapshot(menus, addOns, bahanList, kategoriList)
    }

    private val shiftLiveFlow = combine(
        repository.activeShift,
        repository.recentClosedShifts,
        repository.allTransaksi,
        repository.allPengeluaranKas
    ) { activeShift, closedShifts, allTransaksi, allPengeluaran ->
        repository.computeShiftLiveSummary(
            activeShift = activeShift,
            closedShifts = closedShifts,
            allTransaksi = allTransaksi,
            allPengeluaran = allPengeluaran
        )
    }

    private val draftWithSyncFlow = combine(
        draftState,
        repository.isSyncingCloudFlow
    ) { draft, repoSyncing ->
        draft to repoSyncing
    }

    val uiState: StateFlow<KasirUiState> = combine(
        catalogFlow,
        repository.allHoldOrders,
        repository.pengaturanToko,
        shiftLiveFlow,
        draftWithSyncFlow
    ) { catalog, holdOrders, pengaturanToko, shiftSummary, (draft, repoSyncing) ->
        val menus = catalog.menus
        val addOns = catalog.addOns
        val bahanList = catalog.bahanList
        val bahanMap = bahanList.associateBy { it.id }
        val allocatedBahan = computeAllocatedBahan(draft.cartItems)
        val allocatedProdukJadi = computeAllocatedProdukJadi(draft.cartItems)

        val availableMenus = menus.filter { it.menu.isAvailable }
        val orderedCategoryNames = catalog.kategoriList.map { it.nama }
        val extraMenuCats = availableMenus.map { it.menu.kategori }
            .filter { menuCat -> orderedCategoryNames.none { it.equals(menuCat, ignoreCase = true) } }
            .distinct()
        val categoriesList = listOf("Semua") + (orderedCategoryNames + extraMenuCats).distinct()
        val activeKategori = if (categoriesList.any { it.equals(draft.selectedKategori, ignoreCase = true) }) {
            draft.selectedKategori
        } else {
            "Semua"
        }

        val filteredMenus = availableMenus.filter { m ->
            val matchQuery = draft.searchQuery.isBlank() ||
                m.menu.nama.contains(draft.searchQuery, ignoreCase = true)
            val matchKat = activeKategori == "Semua" ||
                m.menu.kategori.equals(activeKategori, ignoreCase = true)
            matchQuery && matchKat
        }

        val menuCards = filteredMenus.map { mwr ->
            val maxPortions = computeMaxAdditionalPortions(
                menuWithResep = mwr,
                bahanMap = bahanMap,
                allocatedInCart = allocatedBahan,
                allocatedProdukJadi = allocatedProdukJadi
            )
            MenuCardUi(
                menuWithResep = mwr,
                isTersedia = maxPortions >= 1,
                sisaPorsiMaks = maxPortions
            )
        }

        KasirUiState(
            searchQuery = draft.searchQuery,
            selectedKategori = activeKategori,
            categories = if (categoriesList.size > 1) categoriesList else listOf("Semua", "Kopi", "Non-Kopi", "Makanan"),
            menuCards = menuCards,
            allMenus = menus,
            allAddOns = addOns,
            bahanMap = bahanMap,
            cartAllocatedBahan = allocatedBahan,
            cartItems = draft.cartItems,
            holdOrders = holdOrders,
            activeHoldOrderId = draft.activeHoldOrderId,
            namaPelangganAktif = draft.namaPelangganAktif,
            tipePesanan = draft.tipePesanan,
            nomorMejaInput = draft.nomorMejaInput,
            tipeDiskon = draft.tipeDiskon,
            nilaiDiskonInput = draft.nilaiDiskonInput,
            keteranganDiskonInput = draft.keteranganDiskonInput,
            metodePembayaran = draft.metodePembayaran,
            uangDiterimaInput = draft.uangDiterimaInput,
            nominalTunaiSplitInput = draft.nominalTunaiSplitInput,
            isPaymentScreenOpen = draft.isPaymentScreenOpen,
            isProcessingCheckout = draft.isProcessingCheckout,
            lastCompletedTransaksi = draft.lastCompletedTransaksi,
            pendingHoldKitchenTicket = draft.pendingHoldKitchenTicket,
            pengaturanToko = pengaturanToko,
            shiftSummary = shiftSummary,
            isHoldListDialogOpen = draft.isHoldListDialogOpen,
            holdResumeOutOfStockItems = draft.holdResumeOutOfStockItems,
            isSyncingCloud = draft.isSyncingCloud || repoSyncing,
            feedbackMessage = draft.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KasirUiState()
    )

    fun onSearchQueryChange(query: String) {
        draftState.update { it.copy(searchQuery = query) }
    }

    fun onSelectKategori(kategori: String) {
        draftState.update { it.copy(selectedKategori = kategori) }
    }

    fun clearFeedback() {
        draftState.update { it.copy(feedbackMessage = null) }
    }

    fun dismissReceiptDialog() {
        draftState.update { it.copy(lastCompletedTransaksi = null) }
    }

    fun openHoldListDialog() {
        draftState.update { it.copy(isHoldListDialogOpen = true) }
        refreshHoldOrdersOnly()
    }

    fun refreshHoldOrdersOnly() {
        if (!_isRefreshingHoldOrders.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.syncHoldOrdersOnly()
                    .onFailure { err ->
                        com.example.util.StartupCrashLogger.logException(
                            null,
                            "RefreshHoldOrdersOnly",
                            err
                        )
                    }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                com.example.util.StartupCrashLogger.logException(
                    null,
                    "RefreshHoldOrdersOnly",
                    e
                )
            } finally {
                _isRefreshingHoldOrders.value = false
            }
        }
    }

    fun dismissHoldListDialog() {
        draftState.update { it.copy(isHoldListDialogOpen = false) }
    }

    fun dismissHoldResumeOutOfStockDialog() {
        draftState.update { it.copy(holdResumeOutOfStockItems = emptyList()) }
    }

    fun syncCloudNow() {
        if (draftState.value.isSyncingCloud) return
        val currentUserId = uiState.value.pengaturanToko.userId.trim()
        if (currentUserId.isBlank()) {
            draftState.update {
                it.copy(feedbackMessage = "Akun toko belum login ke Supabase.")
            }
            return
        }
        viewModelScope.launch {
            draftState.update { it.copy(isSyncingCloud = true) }
            val result = repository.syncCloudNow()
            result.onSuccess {
                draftState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = "Sinkronisasi cloud berhasil diselesaikan."
                    )
                }
            }.onFailure { err ->
                draftState.update {
                    it.copy(
                        isSyncingCloud = false,
                        feedbackMessage = err.message ?: "Gagal menyinkronkan data ke cloud."
                    )
                }
            }
        }
    }

    fun openPaymentScreen() {
        if (uiState.value.cartItems.isNotEmpty()) {
            draftState.update { current ->
                val hasDiscount = current.nilaiDiskonInput.isNotBlank() || current.keteranganDiskonInput.isNotBlank()
                current.copy(
                    isPaymentScreenOpen = true,
                    tipeDiskon = if (hasDiscount) current.tipeDiskon else DiscountType.PERSEN
                )
            }
        }
    }

    fun closePaymentScreen() {
        draftState.update { it.copy(isPaymentScreenOpen = false) }
    }

    fun onNamaPelangganChange(nama: String) {
        draftState.update { it.copy(namaPelangganAktif = nama) }
    }

    fun onTipePesananChange(orderType: OrderType) {
        draftState.update {
            it.copy(
                tipePesanan = orderType,
                nomorMejaInput = if (orderType == OrderType.DINE_IN) it.nomorMejaInput else ""
            )
        }
    }

    fun onNomorMejaChange(nomorMeja: String) {
        draftState.update { it.copy(nomorMejaInput = nomorMeja) }
    }

    fun onTipeDiskonChange(type: DiscountType) {
        draftState.update {
            if (it.tipeDiskon == type) it else it.copy(tipeDiskon = type, nilaiDiskonInput = "")
        }
    }

    fun onNilaiDiskonChange(value: String) {
        val clean = value.filter { it.isDigit() }.take(12)
        draftState.update { it.copy(nilaiDiskonInput = clean) }
    }

    fun onKeteranganDiskonChange(value: String) {
        val clean = value.replace("\n", " ").take(60)
        draftState.update { it.copy(keteranganDiskonInput = clean) }
    }

    fun clearDiskon() {
        draftState.update {
            it.copy(
                tipeDiskon = DiscountType.PERSEN,
                nilaiDiskonInput = "",
                keteranganDiskonInput = ""
            )
        }
    }

    fun onMetodePembayaranChange(method: PaymentMethod) {
        draftState.update { it.copy(metodePembayaran = method) }
    }

    fun onUangDiterimaChange(value: String) {
        val clean = value.filter { it.isDigit() }
        draftState.update { it.copy(uangDiterimaInput = clean) }
    }

    fun onNominalTunaiSplitChange(value: String) {
        val clean = value.filter { it.isDigit() }
        draftState.update { it.copy(nominalTunaiSplitInput = clean) }
    }

    fun setQuickCash(amount: Long) {
        draftState.update { it.copy(uangDiterimaInput = amount.toString()) }
    }

    fun bukaShift(modalAwal: Long, catatan: String = "") {
        viewModelScope.launch {
            try {
                val shift = repository.bukaShift(modalAwal, catatan)
                draftState.update {
                    it.copy(
                        feedbackMessage = "Shift kasir (${shift.namaKasir}) dibuka dengan modal ${CurrencyFormatter.formatRupiah(shift.modalAwal)}."
                    )
                }
            } catch (e: Exception) {
                draftState.update {
                    it.copy(feedbackMessage = e.message ?: "Gagal membuka shift kasir.")
                }
            }
        }
    }

    fun tutupShift(uangFisikAkhir: Long, catatan: String = "") {
        viewModelScope.launch {
            try {
                val closed = repository.tutupShift(uangFisikAkhir, catatan)
                val selisihText = when {
                    closed.selisih == 0L -> "Klop (Rp 0)"
                    closed.selisih > 0L -> "+${CurrencyFormatter.formatRupiah(closed.selisih)}"
                    else -> "-${CurrencyFormatter.formatRupiah(-closed.selisih)}"
                }
                draftState.update {
                    it.copy(
                        feedbackMessage = "Shift ditutup (${closed.jumlahTransaksi} transaksi). Selisih laci: $selisihText."
                    )
                }
            } catch (e: Exception) {
                draftState.update {
                    it.copy(feedbackMessage = e.message ?: "Gagal menutup shift kasir.")
                }
            }
        }
    }

    fun canAddWithAddOns(
        menuWithResep: MenuWithResep,
        addOns: List<AddOnWithResep>,
        extraQty: Int = 1
    ): Pair<Boolean, String?> {
        if (!menuWithResep.menu.isActive || !menuWithResep.menu.isAvailable) {
            return false to "Menu ${menuWithResep.menu.nama} sedang tidak dijual."
        }
        val currentState = uiState.value

        if (menuWithResep.menu.isProdukJadi) {
            val alreadyInCart = currentState.cartItems
                .filter { it.menuWithResep.menu.id == menuWithResep.menu.id }
                .sumOf { it.qty }
            val currentStok = menuWithResep.menu.stokLangsung.coerceAtLeast(0.0)
            if (alreadyInCart + extraQty > currentStok + 1e-6) {
                val sisaBebas = (currentStok - alreadyInCart).coerceAtLeast(0.0)
                return false to "Stok ${menuWithResep.menu.nama} habis/kurang! Sisa tersedia: ${CurrencyFormatter.formatStok(sisaBebas, "pcs")}."
            }
        }

        val allocated = currentState.cartAllocatedBahan
        val neededPerUnit = mutableMapOf<Long, Double>()
        if (!menuWithResep.menu.isProdukJadi) {
            menuWithResep.resepList.forEach { r ->
                neededPerUnit[r.bahan.id] = (neededPerUnit[r.bahan.id] ?: 0.0) + r.resep.jumlahPakai
            }
        }
        addOns.forEach { ao ->
            ao.resepList.forEach { r ->
                neededPerUnit[r.bahan.id] = (neededPerUnit[r.bahan.id] ?: 0.0) + r.resep.jumlahPakai
            }
        }

        for ((bahanId, perUnit) in neededPerUnit) {
            val bahan = currentState.bahanMap[bahanId]
                ?: return false to "Bahan baku resep tidak ditemukan."
            val alreadyInCart = allocated[bahanId] ?: 0.0
            val additional = perUnit * extraQty
            if (alreadyInCart + additional > bahan.stok + 1e-6) {
                val sisaBebas = (bahan.stok - alreadyInCart).coerceAtLeast(0.0)
                return false to "Stok ${bahan.nama} kurang! Sisa tersedia: ${CurrencyFormatter.formatStok(sisaBebas, bahan.satuan)}."
            }
        }
        return true to null
    }

    fun addItemToCart(
        menuWithResep: MenuWithResep,
        selectedAddOns: List<AddOnWithResep>,
        catatan: String
    ) {
        val (ok, errorMsg) = canAddWithAddOns(menuWithResep, selectedAddOns, 1)
        if (!ok) {
            draftState.update { it.copy(feedbackMessage = errorMsg) }
            return
        }

        val cleanNote = catatan.trim()
        val sortedAddOnIds = selectedAddOns.map { it.addOn.id }.sorted()

        draftState.update { current ->
            val existingIdx = current.cartItems.indexOfFirst { item ->
                item.menuWithResep.menu.id == menuWithResep.menu.id &&
                    item.selectedAddOns.map { it.addOn.id }.sorted() == sortedAddOnIds &&
                    item.catatan == cleanNote
            }
            val updatedCart = if (existingIdx >= 0) {
                current.cartItems.mapIndexed { idx, item ->
                    if (idx == existingIdx) item.copy(qty = item.qty + 1) else item
                }
            } else {
                current.cartItems + CartItem(
                    menuWithResep = menuWithResep,
                    selectedAddOns = selectedAddOns,
                    catatan = cleanNote,
                    qty = 1
                )
            }
            current.copy(cartItems = updatedCart)
        }
    }

    fun incrementCartItem(lineId: String) {
        val item = draftState.value.cartItems.find { it.lineId == lineId } ?: return
        val (ok, errorMsg) = canAddWithAddOns(item.menuWithResep, item.selectedAddOns, 1)
        if (!ok) {
            draftState.update { it.copy(feedbackMessage = errorMsg) }
            return
        }
        draftState.update { current ->
            current.copy(
                cartItems = current.cartItems.map {
                    if (it.lineId == lineId) it.copy(qty = it.qty + 1) else it
                }
            )
        }
    }

    fun decrementCartItem(lineId: String) {
        draftState.update { current ->
            val updated = current.cartItems.mapNotNull { item ->
                if (item.lineId != lineId) item
                else if (item.qty > 1) item.copy(qty = item.qty - 1)
                else null
            }
            current.copy(cartItems = updated)
        }
    }

    fun removeCartItem(lineId: String) {
        draftState.update { current ->
            current.copy(cartItems = current.cartItems.filterNot { it.lineId == lineId })
        }
    }

    fun canUpdateCartItemAddOns(
        lineId: String,
        newAddOns: List<AddOnWithResep>
    ): Pair<Boolean, String?> {
        val currentState = uiState.value
        val targetItem = currentState.cartItems.find { it.lineId == lineId }
            ?: return false to "Item keranjang tidak ditemukan."

        val otherItems = currentState.cartItems.filterNot { it.lineId == lineId }
        val allocatedByOthers = computeAllocatedBahan(otherItems)
        val neededPerUnit = mutableMapOf<Long, Double>()

        if (!targetItem.menuWithResep.menu.isProdukJadi) {
            targetItem.menuWithResep.resepList.forEach { r ->
                neededPerUnit[r.bahan.id] = (neededPerUnit[r.bahan.id] ?: 0.0) + r.resep.jumlahPakai
            }
        }
        newAddOns.forEach { ao ->
            ao.resepList.forEach { r ->
                neededPerUnit[r.bahan.id] = (neededPerUnit[r.bahan.id] ?: 0.0) + r.resep.jumlahPakai
            }
        }

        for ((bahanId, perUnit) in neededPerUnit) {
            val bahan = currentState.bahanMap[bahanId]
                ?: return false to "Bahan baku resep tidak ditemukan."
            val alreadyUsed = allocatedByOthers[bahanId] ?: 0.0
            val additional = perUnit * targetItem.qty
            if (alreadyUsed + additional > bahan.stok + 1e-6) {
                val sisaBebas = (bahan.stok - alreadyUsed).coerceAtLeast(0.0)
                return false to "Stok ${bahan.nama} kurang untuk ${targetItem.qty} porsi! Tersedia: ${CurrencyFormatter.formatStok(sisaBebas, bahan.satuan)}."
            }
        }
        return true to null
    }

    fun updateCartItem(
        lineId: String,
        selectedAddOns: List<AddOnWithResep>,
        catatan: String
    ) {
        val (ok, errorMsg) = canUpdateCartItemAddOns(lineId, selectedAddOns)
        if (!ok) {
            draftState.update { it.copy(feedbackMessage = errorMsg) }
            return
        }

        val cleanNote = catatan.trim()
        val sortedAddOnIds = selectedAddOns.map { it.addOn.id }.sorted()

        draftState.update { current ->
            val targetItem = current.cartItems.find { it.lineId == lineId } ?: return@update current
            val duplicateIdx = current.cartItems.indexOfFirst { item ->
                item.lineId != lineId &&
                    item.menuWithResep.menu.id == targetItem.menuWithResep.menu.id &&
                    item.selectedAddOns.map { it.addOn.id }.sorted() == sortedAddOnIds &&
                    item.catatan == cleanNote
            }
            val updatedCart = if (duplicateIdx >= 0) {
                current.cartItems.mapIndexedNotNull { idx, item ->
                    when {
                        item.lineId == lineId -> null
                        idx == duplicateIdx -> item.copy(qty = item.qty + targetItem.qty)
                        else -> item
                    }
                }
            } else {
                current.cartItems.map { item ->
                    if (item.lineId == lineId) {
                        item.copy(
                            selectedAddOns = selectedAddOns,
                            catatan = cleanNote
                        )
                    } else {
                        item
                    }
                }
            }
            current.copy(cartItems = updatedCart)
        }
    }

    fun clearCart() {
        draftState.update {
            it.copy(
                cartItems = emptyList(),
                activeHoldOrderId = null,
                activeOrderCode = "",
                namaPelangganAktif = "",
                tipePesanan = OrderType.DINE_IN,
                nomorMejaInput = "",
                tipeDiskon = DiscountType.PERSEN,
                nilaiDiskonInput = "",
                keteranganDiskonInput = "",
                uangDiterimaInput = "",
                nominalTunaiSplitInput = "",
                isPaymentScreenOpen = false
            )
        }
    }

    fun holdCurrentOrder(
        namaPelangganAtauMeja: String,
        printKitchenTicketNow: Boolean = false
    ) {
        val state = uiState.value
        if (state.cartItems.isEmpty()) return
        val label = namaPelangganAtauMeja.trim().ifBlank { "Meja / Pelanggan" }

        val preservedQueueCode = draftState.value.activeOrderCode
            .trim()
            .takeIf { HoldOrderItemDraft.isOnlineQueueOrderCode(it) }
            .orEmpty()

        val drafts = state.cartItems.map { item ->
            HoldOrderItemDraft(
                menuId = item.menuWithResep.menu.id,
                namaMenu = item.menuWithResep.menu.nama,
                hargaMenu = item.menuWithResep.menu.hargaJual,
                addOnIds = item.selectedAddOns.map { it.addOn.id },
                addOnsSummary = item.addOnsSummary,
                hargaTambahanAddOn = item.addOnTotalPerUnit,
                catatan = item.catatan,
                qty = item.qty,
                noOrder = preservedQueueCode
            )
        }
        val holdOrder = HoldOrder(
            namaPelangganAtauMeja = label,
            itemsJson = HoldOrderItemDraft.toJson(drafts),
            tipeDiskon = state.tipeDiskon.name,
            nilaiDiskon = state.nilaiDiskonParsed,
            keteranganDiskon = if (state.diskonRupiah > 0L) state.keteranganDiskonInput.trim() else "",
            totalEstimasi = state.totalSebelumPembulatan,
            tipePesanan = state.tipePesanan.label,
            nomorMeja = if (state.tipePesanan == OrderType.DINE_IN) state.nomorMejaInput.trim() else ""
        )

        viewModelScope.launch {
            val activeId = draftState.value.activeHoldOrderId
            if (activeId != null) {
                state.holdOrders.find { it.id == activeId }?.let {
                    repository.deleteHoldOrder(it)
                }
            }
            val insertedId = repository.insertHoldOrder(holdOrder)
            val savedHold = repository.getHoldOrderById(insertedId) ?: holdOrder.copy(id = insertedId)
            val shouldTriggerKitchenTicket = printKitchenTicketNow || state.pengaturanToko.autoPrintTiketDapur
            draftState.update {
                it.copy(
                    cartItems = emptyList(),
                    activeHoldOrderId = null,
                    activeOrderCode = "",
                    namaPelangganAktif = "",
                    tipePesanan = OrderType.DINE_IN,
                    nomorMejaInput = "",
                    tipeDiskon = DiscountType.PERSEN,
                    nilaiDiskonInput = "",
                    keteranganDiskonInput = "",
                    uangDiterimaInput = "",
                    nominalTunaiSplitInput = "",
                    isPaymentScreenOpen = false,
                    pendingHoldKitchenTicket = if (shouldTriggerKitchenTicket) savedHold else it.pendingHoldKitchenTicket,
                    feedbackMessage = "Pesanan '$label' disimpan ke Hold Order."
                )
            }
        }
    }

    fun consumePendingHoldKitchenTicket() {
        draftState.update { it.copy(pendingHoldKitchenTicket = null) }
    }

    fun resumeHoldOrder(holdOrder: HoldOrder) {
        val currentState = uiState.value
        val activeMenus = currentState.allMenus.ifEmpty {
            currentState.menuCards.map { it.menuWithResep }
        }
        val menuMap = activeMenus.associateBy { it.menu.id }
        val menuByName = activeMenus.associateBy { it.menu.nama.trim().lowercase() }
        val addOnMap = currentState.allAddOns.associateBy { it.addOn.id }
        val addOnByName = currentState.allAddOns.associateBy { it.addOn.nama.trim().lowercase() }
        val drafts = HoldOrderItemDraft.fromJson(holdOrder.itemsJson)

        val allocatedProdukJadi = mutableMapOf<Long, Int>()
        val allocatedBahan = mutableMapOf<Long, Double>()
        val restoredCart = mutableListOf<CartItem>()
        val outOfStockItems = mutableListOf<String>()

        for (draft in drafts) {
            val qtyOrdered = draft.qty.coerceAtLeast(1)
            val addOnLabel = draft.addOnsSummary.trim()
            val addOnSuffix = if (addOnLabel.isNotBlank()) " ($addOnLabel)" else ""

            val menu = menuMap[draft.menuId]
                ?: menuByName[draft.namaMenu.trim().lowercase()]
            if (menu == null || !menu.menu.isActive || !menu.menu.isAvailable) {
                outOfStockItems += "${draft.namaMenu}$addOnSuffix (${qtyOrdered}x) - Stok habis / menu tidak tersedia"
                continue
            }

            val addOnsById = draft.addOnIds.mapNotNull { addOnMap[it] }
            val addOns = if (addOnsById.isNotEmpty() || draft.addOnsSummary.isBlank()) {
                addOnsById
            } else {
                draft.addOnsSummary.split(",")
                    .mapNotNull { addOnByName[it.trim().lowercase()] }
            }

            val neededPerUnit = mutableMapOf<Long, Double>()
            if (!menu.menu.isProdukJadi) {
                menu.resepList.forEach { r ->
                    neededPerUnit[r.bahan.id] = (neededPerUnit[r.bahan.id] ?: 0.0) + r.resep.jumlahPakai
                }
            }
            addOns.forEach { ao ->
                ao.resepList.forEach { r ->
                    neededPerUnit[r.bahan.id] = (neededPerUnit[r.bahan.id] ?: 0.0) + r.resep.jumlahPakai
                }
            }

            var maxAvailable = if (menu.menu.isProdukJadi) {
                val currentStok = menu.menu.stokLangsung.coerceAtLeast(0.0)
                val alreadyAllocated = allocatedProdukJadi[menu.menu.id] ?: 0
                val freeStok = (currentStok - alreadyAllocated).coerceAtLeast(0.0)
                floor(freeStok + 1e-6).toInt().coerceAtLeast(0)
            } else {
                Int.MAX_VALUE
            }

            for ((bahanId, perUnit) in neededPerUnit) {
                if (perUnit <= 0.0) continue
                val bahan = currentState.bahanMap[bahanId]
                if (bahan == null) {
                    maxAvailable = 0
                    break
                }
                val alreadyAllocated = allocatedBahan[bahanId] ?: 0.0
                val freeStok = (bahan.stok - alreadyAllocated).coerceAtLeast(0.0)
                val possible = floor((freeStok + 1e-6) / perUnit).toInt().coerceAtLeast(0)
                if (possible < maxAvailable) {
                    maxAvailable = possible
                }
            }

            if (maxAvailable <= 0) {
                outOfStockItems += "${draft.namaMenu}$addOnSuffix (${qtyOrdered}x) - Stok habis"
                continue
            }

            val acceptedQty = minOf(qtyOrdered, maxAvailable)
            if (acceptedQty < qtyOrdered) {
                val sisaHabis = qtyOrdered - acceptedQty
                outOfStockItems += "${draft.namaMenu}$addOnSuffix ($acceptedQty dari $qtyOrdered porsi masuk, $sisaHabis porsi stok habis)"
            }

            if (menu.menu.isProdukJadi) {
                allocatedProdukJadi[menu.menu.id] = (allocatedProdukJadi[menu.menu.id] ?: 0) + acceptedQty
            }
            for ((bahanId, perUnit) in neededPerUnit) {
                if (perUnit > 0.0) {
                    allocatedBahan[bahanId] = (allocatedBahan[bahanId] ?: 0.0) + (perUnit * acceptedQty)
                }
            }

            restoredCart += CartItem(
                menuWithResep = menu,
                selectedAddOns = addOns,
                catatan = draft.catatan,
                qty = acceptedQty
            )
        }

        viewModelScope.launch {
            repository.deleteHoldOrder(holdOrder)
        }

        if (restoredCart.isEmpty()) {
            val finalOutOfStock = outOfStockItems.ifEmpty {
                listOf("Semua item pada pesanan '${holdOrder.namaPelangganAtauMeja}' stoknya habis.")
            }
            draftState.update {
                it.copy(
                    holdResumeOutOfStockItems = finalOutOfStock,
                    feedbackMessage = "Semua item pada '${holdOrder.namaPelangganAtauMeja}' stoknya habis."
                )
            }
            return
        }

        val discountType = if (holdOrder.nilaiDiskon > 0L) {
            runCatching { DiscountType.valueOf(holdOrder.tipeDiskon) }
                .getOrDefault(DiscountType.PERSEN)
        } else {
            DiscountType.PERSEN
        }
        val restoredOrderType = OrderType.fromLabel(holdOrder.tipePesanan)
        val displayOrderNumber = HoldOrderItemDraft.resolveDisplayOrderNumber(holdOrder)

        draftState.update {
            it.copy(
                cartItems = restoredCart,
                activeHoldOrderId = null,
                activeOrderCode = displayOrderNumber,
                namaPelangganAktif = holdOrder.namaPelangganAtauMeja,
                tipePesanan = restoredOrderType,
                nomorMejaInput = if (restoredOrderType == OrderType.DINE_IN) holdOrder.nomorMeja else "",
                tipeDiskon = discountType,
                nilaiDiskonInput = if (holdOrder.nilaiDiskon > 0L) holdOrder.nilaiDiskon.toString() else "",
                keteranganDiskonInput = holdOrder.keteranganDiskon,
                isPaymentScreenOpen = false,
                holdResumeOutOfStockItems = outOfStockItems,
                feedbackMessage = if (outOfStockItems.isEmpty()) {
                    "Melanjutkan pesanan '${holdOrder.namaPelangganAtauMeja}' ($displayOrderNumber)."
                } else {
                    "Sebagian item stoknya habis ($displayOrderNumber). Item yang tersedia sudah masuk ke keranjang."
                }
            )
        }
    }

    fun resolveHoldOrderNumber(holdOrder: HoldOrder): String =
        HoldOrderItemDraft.resolveDisplayOrderNumber(holdOrder)

    fun deleteHoldOrder(holdOrder: HoldOrder) {
        if (uiState.value.isKaryawanMode) {
            draftState.update { it.copy(feedbackMessage = "Mode Karyawan tidak diizinkan menghapus Hold Order.") }
            return
        }
        viewModelScope.launch {
            repository.deleteHoldOrder(holdOrder)
            if (draftState.value.activeHoldOrderId == holdOrder.id) {
                draftState.update { it.copy(activeHoldOrderId = null, namaPelangganAktif = "") }
            }
        }
    }

    fun checkout() {
        if (draftState.value.isProcessingCheckout) return
        val state = uiState.value
        if (!state.canCheckout) return

        draftState.update { it.copy(isProcessingCheckout = true) }

        val lineRequests = state.cartItems.map { item ->
            CheckoutLineRequest(
                menuId = item.menuWithResep.menu.id,
                namaMenu = item.menuWithResep.menu.nama,
                hargaMenu = item.menuWithResep.menu.hargaJual,
                addOnIds = item.selectedAddOns.map { it.addOn.id },
                addOnsSummary = item.addOnsSummary,
                hargaTambahanAddOn = item.addOnTotalPerUnit,
                catatan = item.catatan,
                qty = item.qty
            )
        }

        val kasirAktif = if (state.isKaryawanMode) {
            state.pengaturanToko.activeKaryawanNama.ifBlank { "Karyawan" }
        } else {
            state.pengaturanToko.resolvedNamaPemilik()
        }

        val activeOrderCode = draftState.value.activeOrderCode.trim()
        val nomorStrukOverride = activeOrderCode
            .takeIf { HoldOrderItemDraft.isOnlineQueueOrderCode(it) }
            ?.uppercase()

        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    repository.prosesCheckout(
                        items = lineRequests,
                        tipeDiskon = state.tipeDiskon.name,
                        nilaiDiskon = state.nilaiDiskonParsed,
                        keteranganDiskon = state.keteranganDiskonInput.trim(),
                        metodePembayaran = state.metodePembayaran.label,
                        uangDiterimaInput = state.uangDiterimaParsed,
                        namaPelanggan = state.namaPelangganAktif,
                        holdOrderId = state.activeHoldOrderId,
                        namaKasir = kasirAktif,
                        tipePesanan = state.tipePesanan.label,
                        nomorMeja = if (state.tipePesanan == OrderType.DINE_IN) state.nomorMejaInput.trim() else "",
                        pajakPersen = state.pajakPersen,
                        serviceChargePersen = state.serviceChargePersen,
                        cashRoundingStep = state.cashRoundingStep,
                        cashRoundingMode = state.cashRoundingMode.code,
                        nominalTunaiSplitInput = if (state.metodePembayaran == PaymentMethod.SPLIT) state.nominalTunaiSplitParsed else 0L,
                        nomorStrukOverride = nomorStrukOverride
                    )
                }
                draftState.update {
                    it.copy(
                        cartItems = emptyList(),
                        activeHoldOrderId = null,
                        activeOrderCode = "",
                        namaPelangganAktif = "",
                        tipePesanan = OrderType.DINE_IN,
                        nomorMejaInput = "",
                        tipeDiskon = DiscountType.PERSEN,
                        nilaiDiskonInput = "",
                        keteranganDiskonInput = "",
                        uangDiterimaInput = "",
                        nominalTunaiSplitInput = "",
                        metodePembayaran = PaymentMethod.TUNAI,
                        isPaymentScreenOpen = false,
                        isProcessingCheckout = false,
                        lastCompletedTransaksi = result
                    )
                }
            } catch (e: Exception) {
                draftState.update {
                    it.copy(
                        isProcessingCheckout = false,
                        feedbackMessage = e.message ?: "Checkout gagal diproses."
                    )
                }
            }
        }
    }

    private fun computeAllocatedBahan(cartItems: List<CartItem>): Map<Long, Double> {
        val map = mutableMapOf<Long, Double>()
        for (item in cartItems) {
            if (!item.menuWithResep.menu.isProdukJadi) {
                for (r in item.menuWithResep.resepList) {
                    map[r.bahan.id] = (map[r.bahan.id] ?: 0.0) + (r.resep.jumlahPakai * item.qty)
                }
            }
            for (ao in item.selectedAddOns) {
                for (r in ao.resepList) {
                    map[r.bahan.id] = (map[r.bahan.id] ?: 0.0) + (r.resep.jumlahPakai * item.qty)
                }
            }
        }
        return map
    }

    private fun computeAllocatedProdukJadi(cartItems: List<CartItem>): Map<Long, Int> {
        val map = mutableMapOf<Long, Int>()
        for (item in cartItems) {
            if (item.menuWithResep.menu.isProdukJadi) {
                val menuId = item.menuWithResep.menu.id
                map[menuId] = (map[menuId] ?: 0) + item.qty
            }
        }
        return map
    }

    private fun computeMaxAdditionalPortions(
        menuWithResep: MenuWithResep,
        bahanMap: Map<Long, BahanBaku>,
        allocatedInCart: Map<Long, Double>,
        allocatedProdukJadi: Map<Long, Int>
    ): Int {
        if (menuWithResep.menu.isProdukJadi) {
            val currentStok = menuWithResep.menu.stokLangsung.coerceAtLeast(0.0)
            val alreadyInCart = allocatedProdukJadi[menuWithResep.menu.id] ?: 0
            val freeStok = (currentStok - alreadyInCart).coerceAtLeast(0.0)
            return floor(freeStok + 1e-6).toInt().coerceAtLeast(0)
        }
        if (menuWithResep.resepList.isEmpty()) return 999
        var minPortions = Int.MAX_VALUE
        for (r in menuWithResep.resepList) {
            val needPerPortion = r.resep.jumlahPakai
            if (needPerPortion <= 0.0) continue
            val currentStok = bahanMap[r.bahan.id]?.stok ?: 0.0
            val alreadyUsed = allocatedInCart[r.bahan.id] ?: 0.0
            val freeStok = (currentStok - alreadyUsed).coerceAtLeast(0.0)
            val possible = floor((freeStok + 1e-6) / needPerPortion).toInt()
            if (possible < minPortions) {
                minPortions = possible
            }
        }
        return if (minPortions == Int.MAX_VALUE) 999 else minPortions.coerceAtLeast(0)
    }
}
