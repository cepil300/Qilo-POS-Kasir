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
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.hasOwnerPin
import com.example.data.repository.PosRepository
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.floor
import kotlin.math.roundToLong

enum class DiscountType(val label: String) {
    NOMINAL("Rp"),
    PERSEN("%")
}

enum class PaymentMethod(val label: String) {
    TUNAI("Tunai"),
    QRIS("QRIS / Transfer")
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
    val allAddOns: List<AddOnWithResep> = emptyList(),
    val bahanMap: Map<Long, BahanBaku> = emptyMap(),
    val cartAllocatedBahan: Map<Long, Double> = emptyMap(),
    val cartItems: List<CartItem> = emptyList(),
    val holdOrders: List<HoldOrder> = emptyList(),
    val activeHoldOrderId: Long? = null,
    val namaPelangganAktif: String = "",
    val tipeDiskon: DiscountType = DiscountType.NOMINAL,
    val nilaiDiskonInput: String = "",
    val metodePembayaran: PaymentMethod = PaymentMethod.TUNAI,
    val uangDiterimaInput: String = "",
    val isPaymentScreenOpen: Boolean = false,
    val isProcessingCheckout: Boolean = false,
    val lastCompletedTransaksi: TransaksiWithDetails? = null,
    val pengaturanToko: PengaturanToko = PengaturanToko(),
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

    val pajakRupiah: Long
        get() = 0L

    val totalBayar: Long
        get() = (subtotal - diskonRupiah + pajakRupiah).coerceAtLeast(0L)

    val uangDiterimaParsed: Long
        get() = if (metodePembayaran == PaymentMethod.QRIS) {
            totalBayar
        } else {
            uangDiterimaInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
        }

    val kembalian: Long
        get() = (uangDiterimaParsed - totalBayar).coerceAtLeast(0L)

    val isCashSufficient: Boolean
        get() = metodePembayaran == PaymentMethod.QRIS || uangDiterimaParsed >= totalBayar

    val canCheckout: Boolean
        get() = cartItems.isNotEmpty() && !isProcessingCheckout && isCashSufficient

    val isKaryawanMode: Boolean
        get() = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()
}

private data class KasirDraftState(
    val searchQuery: String = "",
    val selectedKategori: String = "Semua",
    val cartItems: List<CartItem> = emptyList(),
    val activeHoldOrderId: Long? = null,
    val namaPelangganAktif: String = "",
    val tipeDiskon: DiscountType = DiscountType.NOMINAL,
    val nilaiDiskonInput: String = "",
    val metodePembayaran: PaymentMethod = PaymentMethod.TUNAI,
    val uangDiterimaInput: String = "",
    val isPaymentScreenOpen: Boolean = false,
    val isProcessingCheckout: Boolean = false,
    val lastCompletedTransaksi: TransaksiWithDetails? = null,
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

    private val catalogFlow = combine(
        repository.allMenuWithResep,
        repository.allAddOnWithResep,
        repository.allBahan,
        repository.allKategori
    ) { menus, addOns, bahanList, kategoriList ->
        KasirCatalogSnapshot(menus, addOns, bahanList, kategoriList)
    }

    val uiState: StateFlow<KasirUiState> = combine(
        catalogFlow,
        repository.allHoldOrders,
        repository.pengaturanToko,
        draftState
    ) { catalog, holdOrders, pengaturanToko, draft ->
        val menus = catalog.menus
        val addOns = catalog.addOns
        val bahanList = catalog.bahanList
        val bahanMap = bahanList.associateBy { it.id }
        val allocatedBahan = computeAllocatedBahan(draft.cartItems)
        val allocatedProdukJadi = computeAllocatedProdukJadi(draft.cartItems)

        val orderedCategoryNames = catalog.kategoriList.map { it.nama }
        val extraMenuCats = menus.map { it.menu.kategori }
            .filter { menuCat -> orderedCategoryNames.none { it.equals(menuCat, ignoreCase = true) } }
            .distinct()
        val categoriesList = listOf("Semua") + (orderedCategoryNames + extraMenuCats).distinct()
        val activeKategori = if (categoriesList.any { it.equals(draft.selectedKategori, ignoreCase = true) }) {
            draft.selectedKategori
        } else {
            "Semua"
        }

        val filteredMenus = menus.filter { m ->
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
            allAddOns = addOns,
            bahanMap = bahanMap,
            cartAllocatedBahan = allocatedBahan,
            cartItems = draft.cartItems,
            holdOrders = holdOrders,
            activeHoldOrderId = draft.activeHoldOrderId,
            namaPelangganAktif = draft.namaPelangganAktif,
            tipeDiskon = draft.tipeDiskon,
            nilaiDiskonInput = draft.nilaiDiskonInput,
            metodePembayaran = draft.metodePembayaran,
            uangDiterimaInput = draft.uangDiterimaInput,
            isPaymentScreenOpen = draft.isPaymentScreenOpen,
            isProcessingCheckout = draft.isProcessingCheckout,
            lastCompletedTransaksi = draft.lastCompletedTransaksi,
            pengaturanToko = pengaturanToko,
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

    fun openPaymentScreen() {
        if (uiState.value.cartItems.isNotEmpty()) {
            draftState.update { it.copy(isPaymentScreenOpen = true) }
        }
    }

    fun closePaymentScreen() {
        draftState.update { it.copy(isPaymentScreenOpen = false) }
    }

    fun onNamaPelangganChange(nama: String) {
        draftState.update { it.copy(namaPelangganAktif = nama) }
    }

    fun onTipeDiskonChange(type: DiscountType) {
        draftState.update { it.copy(tipeDiskon = type, nilaiDiskonInput = "") }
    }

    fun onNilaiDiskonChange(value: String) {
        val clean = value.filter { it.isDigit() }
        draftState.update { it.copy(nilaiDiskonInput = clean) }
    }

    fun onMetodePembayaranChange(method: PaymentMethod) {
        draftState.update { it.copy(metodePembayaran = method) }
    }

    fun onUangDiterimaChange(value: String) {
        val clean = value.filter { it.isDigit() }
        draftState.update { it.copy(uangDiterimaInput = clean) }
    }

    fun setQuickCash(amount: Long) {
        draftState.update { it.copy(uangDiterimaInput = amount.toString()) }
    }

    fun canAddWithAddOns(
        menuWithResep: MenuWithResep,
        addOns: List<AddOnWithResep>,
        extraQty: Int = 1
    ): Pair<Boolean, String?> {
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

    fun clearCart() {
        draftState.update {
            it.copy(
                cartItems = emptyList(),
                activeHoldOrderId = null,
                namaPelangganAktif = "",
                nilaiDiskonInput = "",
                uangDiterimaInput = "",
                isPaymentScreenOpen = false
            )
        }
    }

    fun holdCurrentOrder(namaPelangganAtauMeja: String) {
        val state = uiState.value
        if (state.cartItems.isEmpty()) return
        val label = namaPelangganAtauMeja.trim().ifBlank { "Meja / Pelanggan" }

        val drafts = state.cartItems.map { item ->
            HoldOrderItemDraft(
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
        val holdOrder = HoldOrder(
            namaPelangganAtauMeja = label,
            itemsJson = HoldOrderItemDraft.toJson(drafts),
            tipeDiskon = state.tipeDiskon.name,
            nilaiDiskon = state.nilaiDiskonParsed,
            totalEstimasi = state.totalBayar
        )

        viewModelScope.launch {
            val activeId = draftState.value.activeHoldOrderId
            if (activeId != null) {
                state.holdOrders.find { it.id == activeId }?.let {
                    repository.deleteHoldOrder(it)
                }
            }
            repository.insertHoldOrder(holdOrder)
            draftState.update {
                it.copy(
                    cartItems = emptyList(),
                    activeHoldOrderId = null,
                    namaPelangganAktif = "",
                    nilaiDiskonInput = "",
                    uangDiterimaInput = "",
                    isPaymentScreenOpen = false,
                    feedbackMessage = "Pesanan '$label' disimpan ke Hold Order."
                )
            }
        }
    }

    fun resumeHoldOrder(holdOrder: HoldOrder) {
        val currentState = uiState.value
        val menuMap = currentState.menuCards.associate { it.menuWithResep.menu.id to it.menuWithResep }
        val addOnMap = currentState.allAddOns.associateBy { it.addOn.id }
        val drafts = HoldOrderItemDraft.fromJson(holdOrder.itemsJson)

        val restoredCart = drafts.mapNotNull { draft ->
            val menu = menuMap[draft.menuId] ?: return@mapNotNull null
            val addOns = draft.addOnIds.mapNotNull { addOnMap[it] }
            CartItem(
                menuWithResep = menu,
                selectedAddOns = addOns,
                catatan = draft.catatan,
                qty = draft.qty
            )
        }

        if (restoredCart.isEmpty()) {
            draftState.update { it.copy(feedbackMessage = "Menu pada Hold Order sudah tidak tersedia.") }
            return
        }

        val discountType = runCatching { DiscountType.valueOf(holdOrder.tipeDiskon) }
            .getOrDefault(DiscountType.NOMINAL)

        draftState.update {
            it.copy(
                cartItems = restoredCart,
                activeHoldOrderId = holdOrder.id,
                namaPelangganAktif = holdOrder.namaPelangganAtauMeja,
                tipeDiskon = discountType,
                nilaiDiskonInput = if (holdOrder.nilaiDiskon > 0L) holdOrder.nilaiDiskon.toString() else "",
                isPaymentScreenOpen = false,
                feedbackMessage = "Melanjutkan pesanan '${holdOrder.namaPelangganAtauMeja}'."
            )
        }
    }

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
        val state = uiState.value
        if (!state.canCheckout) return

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

        val kasirAktif = state.pengaturanToko.activeKaryawanNama.ifBlank { "Owner" }

        viewModelScope.launch {
            draftState.update { it.copy(isProcessingCheckout = true) }
            try {
                val result = repository.prosesCheckout(
                    items = lineRequests,
                    tipeDiskon = state.tipeDiskon.name,
                    nilaiDiskon = state.nilaiDiskonParsed,
                    metodePembayaran = state.metodePembayaran.label,
                    uangDiterimaInput = state.uangDiterimaParsed,
                    namaPelanggan = state.namaPelangganAktif,
                    holdOrderId = state.activeHoldOrderId,
                    namaKasir = kasirAktif
                )
                draftState.update {
                    it.copy(
                        cartItems = emptyList(),
                        activeHoldOrderId = null,
                        namaPelangganAktif = "",
                        nilaiDiskonInput = "",
                        uangDiterimaInput = "",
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
