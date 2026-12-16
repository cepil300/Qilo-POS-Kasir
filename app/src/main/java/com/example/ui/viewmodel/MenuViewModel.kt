package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuWithResep
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

enum class MenuItemType(val label: String) {
    MENU_UTAMA("Menu Utama"),
    ADD_ON("Varian / Add-on")
}

data class RecipeIngredientDraft(
    val bahan: BahanBaku,
    val jumlahPakai: Double
) {
    val subtotalModal: Double
        get() = jumlahPakai * bahan.hargaModalPerSatuan
}

data class MenuUiState(
    val formType: MenuItemType = MenuItemType.MENU_UTAMA,
    val editingId: Long? = null,
    val isProdukJadi: Boolean = false,
    val namaInput: String = "",
    val kategoriInput: String = "Kopi",
    val hargaJualInput: String = "",
    val hppLangsungInput: String = "",
    val stokLangsungInput: String = "",
    val stokMinimumLangsungInput: String = "5",
    val hasAddOn: Boolean = false,
    val selectedAddOnIds: Set<Long> = emptySet(),
    val selectedBahanForAdd: BahanBaku? = null,
    val takaranInput: String = "",
    val resepDraft: List<RecipeIngredientDraft> = emptyList(),
    val activeListTab: MenuItemType = MenuItemType.MENU_UTAMA,
    val kategoriList: List<Kategori> = emptyList(),
    val allBahan: List<BahanBaku> = emptyList(),
    val menuList: List<MenuWithResep> = emptyList(),
    val addOnList: List<AddOnWithResep> = emptyList(),
    val feedbackMessage: String? = null
) {
    val hargaJualParsed: Long
        get() = hargaJualInput.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val hppLangsungParsed: Long
        get() = hppLangsungInput.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val stokLangsungParsed: Double
        get() = stokLangsungInput.toDoubleOrNull() ?: 0.0

    val stokMinimumLangsungParsed: Double
        get() = stokMinimumLangsungInput.toDoubleOrNull() ?: 5.0

    val estimasiHpp: Long
        get() = if (formType == MenuItemType.MENU_UTAMA && isProdukJadi) {
            hppLangsungParsed
        } else {
            resepDraft.sumOf { it.subtotalModal }.roundToLong()
        }

    val estimasiLabaKotor: Long
        get() = hargaJualParsed - estimasiHpp

    val marginPersen: Double
        get() = if (hargaJualParsed > 0L) {
            (estimasiLabaKotor.toDouble() / hargaJualParsed.toDouble()) * 100.0
        } else 0.0
}

private data class MenuFormDraft(
    val formType: MenuItemType = MenuItemType.MENU_UTAMA,
    val editingId: Long? = null,
    val isProdukJadi: Boolean = false,
    val namaInput: String = "",
    val kategoriInput: String = "",
    val hargaJualInput: String = "",
    val hppLangsungInput: String = "",
    val stokLangsungInput: String = "",
    val stokMinimumLangsungInput: String = "5",
    val stokMinimumEditedManually: Boolean = false,
    val hasAddOn: Boolean = false,
    val selectedAddOnIds: Set<Long> = emptySet(),
    val selectedBahanId: Long? = null,
    val takaranInput: String = "",
    val resepDraftPairs: List<Pair<Long, Double>> = emptyList(),
    val activeListTab: MenuItemType = MenuItemType.MENU_UTAMA,
    val feedbackMessage: String? = null
)

private data class MenuCatalogSnapshot(
    val bahanList: List<BahanBaku>,
    val menus: List<MenuWithResep>,
    val addOns: List<AddOnWithResep>,
    val kategoriList: List<Kategori>
)

class MenuViewModel(private val repository: PosRepository) : ViewModel() {

    private val formDraft = MutableStateFlow(MenuFormDraft())
    private val togglingAvailabilityIds = mutableSetOf<Long>()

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
                        formDraft.value = MenuFormDraft()
                    }
                }
        }
    }

    private val catalogFlow = combine(
        repository.allBahan,
        repository.allMenuWithResep,
        repository.allAddOnWithResep,
        repository.allKategori
    ) { bahanList, menus, addOns, kategoriList ->
        MenuCatalogSnapshot(
            bahanList = bahanList,
            menus = menus.sortedByDescending { it.menu.isAvailable },
            addOns = addOns,
            kategoriList = kategoriList
        )
    }

    val uiState: StateFlow<MenuUiState> = combine(
        catalogFlow,
        formDraft
    ) { snapshot, draft ->
        val bahanMap = snapshot.bahanList.associateBy { it.id }
        val selectedBahan = draft.selectedBahanId?.let { bahanMap[it] }
        val resepRows = draft.resepDraftPairs.mapNotNull { (id, qty) ->
            bahanMap[id]?.let { RecipeIngredientDraft(it, qty) }
        }
        val effectiveKategori = if (draft.kategoriInput.isNotBlank()) {
            draft.kategoriInput
        } else {
            snapshot.kategoriList.firstOrNull()?.nama ?: "Kopi"
        }

        MenuUiState(
            formType = draft.formType,
            editingId = draft.editingId,
            isProdukJadi = draft.isProdukJadi,
            namaInput = draft.namaInput,
            kategoriInput = effectiveKategori,
            hargaJualInput = draft.hargaJualInput,
            hppLangsungInput = draft.hppLangsungInput,
            stokLangsungInput = draft.stokLangsungInput,
            stokMinimumLangsungInput = draft.stokMinimumLangsungInput,
            hasAddOn = draft.hasAddOn,
            selectedAddOnIds = draft.selectedAddOnIds,
            selectedBahanForAdd = selectedBahan,
            takaranInput = draft.takaranInput,
            resepDraft = resepRows,
            activeListTab = draft.activeListTab,
            kategoriList = snapshot.kategoriList,
            allBahan = snapshot.bahanList,
            menuList = snapshot.menus,
            addOnList = snapshot.addOns,
            feedbackMessage = draft.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MenuUiState()
    )

    fun onFormTypeChange(type: MenuItemType) {
        formDraft.update {
            it.copy(
                formType = type,
                editingId = null,
                isProdukJadi = if (type == MenuItemType.ADD_ON) false else it.isProdukJadi,
                selectedBahanId = null,
                activeListTab = type
            )
        }
    }

    fun onIsProdukJadiChange(isProdukJadi: Boolean) {
        formDraft.update {
            it.copy(
                isProdukJadi = isProdukJadi,
                hasAddOn = if (isProdukJadi) false else it.hasAddOn,
                selectedAddOnIds = if (isProdukJadi) emptySet() else it.selectedAddOnIds
            )
        }
    }

    fun onActiveListTabChange(tab: MenuItemType) {
        formDraft.update { current ->
            if (current.formType == tab) {
                current.copy(activeListTab = tab)
            } else {
                current.copy(
                    formType = tab,
                    activeListTab = tab,
                    editingId = null,
                    isProdukJadi = false,
                    namaInput = "",
                    kategoriInput = "",
                    hargaJualInput = "",
                    hppLangsungInput = "",
                    stokLangsungInput = "",
                    stokMinimumLangsungInput = "5",
                    stokMinimumEditedManually = false,
                    hasAddOn = false,
                    selectedAddOnIds = emptySet(),
                    selectedBahanId = null,
                    takaranInput = "",
                    resepDraftPairs = emptyList()
                )
            }
        }
    }

    fun onNamaChange(nama: String) {
        formDraft.update { it.copy(namaInput = nama) }
    }

    fun onKategoriChange(kategori: String) {
        formDraft.update { it.copy(kategoriInput = kategori) }
    }

    fun addKategori(namaInput: String) {
        val clean = namaInput.trim()
        if (clean.isBlank()) {
            formDraft.update { it.copy(feedbackMessage = "Nama kategori tidak boleh kosong.") }
            return
        }
        val exists = uiState.value.kategoriList.any { it.nama.equals(clean, ignoreCase = true) }
        if (exists) {
            val existingName = uiState.value.kategoriList.first { it.nama.equals(clean, ignoreCase = true) }.nama
            formDraft.update {
                it.copy(
                    kategoriInput = existingName,
                    feedbackMessage = "Kategori '$existingName' sudah ada dan langsung dipilih."
                )
            }
            return
        }
        viewModelScope.launch {
            repository.addKategori(clean)
            formDraft.update {
                it.copy(
                    kategoriInput = clean,
                    feedbackMessage = "Kategori '$clean' ditambahkan."
                )
            }
        }
    }

    fun renameKategori(kategori: Kategori, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) {
            formDraft.update { it.copy(feedbackMessage = "Nama kategori tidak boleh kosong.") }
            return
        }
        val duplicate = uiState.value.kategoriList.any {
            it.id != kategori.id && it.nama.equals(clean, ignoreCase = true)
        }
        if (duplicate) {
            formDraft.update { it.copy(feedbackMessage = "Kategori '$clean' sudah digunakan.") }
            return
        }
        viewModelScope.launch {
            repository.renameKategori(kategori, clean)
            formDraft.update { draft ->
                val updatedKat = if (draft.kategoriInput == kategori.nama) clean else draft.kategoriInput
                draft.copy(
                    kategoriInput = updatedKat,
                    feedbackMessage = "Kategori diperbarui menjadi '$clean'."
                )
            }
        }
    }

    fun deleteKategori(kategori: Kategori) {
        viewModelScope.launch {
            if (uiState.value.kategoriList.size <= 1) {
                formDraft.update { it.copy(feedbackMessage = "Minimal harus ada 1 kategori menu.") }
                return@launch
            }
            repository.deleteKategori(kategori)
            formDraft.update { draft ->
                val updatedKat = if (draft.kategoriInput == kategori.nama) "" else draft.kategoriInput
                draft.copy(
                    kategoriInput = updatedKat,
                    feedbackMessage = "Kategori '${kategori.nama}' dihapus."
                )
            }
        }
    }

    fun onHargaJualChange(value: String) {
        formDraft.update { it.copy(hargaJualInput = value.filter { ch -> ch.isDigit() }) }
    }

    fun onHppLangsungChange(value: String) {
        formDraft.update { it.copy(hppLangsungInput = value.filter { ch -> ch.isDigit() }) }
    }

    fun onStokLangsungChange(value: String) {
        val clean = buildString {
            value.forEachIndexed { index, ch ->
                if (ch.isDigit() || ch == '.' || (ch == '-' && index == 0)) {
                    append(ch)
                }
            }
        }
        formDraft.update { current ->
            current.copy(stokLangsungInput = clean)
        }
    }

    fun onStokMinimumLangsungChange(value: String) {
        formDraft.update {
            it.copy(
                stokMinimumLangsungInput = value.filter { ch -> ch.isDigit() || ch == '.' },
                stokMinimumEditedManually = true
            )
        }
    }

    fun onHasAddOnChange(enabled: Boolean) {
        formDraft.update {
            it.copy(
                hasAddOn = enabled,
                selectedAddOnIds = if (enabled) it.selectedAddOnIds else emptySet()
            )
        }
    }

    fun onToggleMenuAddOn(addOnId: Long) {
        formDraft.update { current ->
            val updated = if (addOnId in current.selectedAddOnIds) {
                current.selectedAddOnIds - addOnId
            } else {
                current.selectedAddOnIds + addOnId
            }
            current.copy(selectedAddOnIds = updated)
        }
    }

    fun onSelectBahanForRecipe(bahan: BahanBaku) {
        formDraft.update { it.copy(selectedBahanId = bahan.id) }
    }

    fun clearSelectedBahanForRecipe() {
        formDraft.update { it.copy(selectedBahanId = null) }
    }

    fun onTakaranChange(value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' }
        formDraft.update { it.copy(takaranInput = filtered) }
    }

    fun addIngredientToRecipe() {
        val state = uiState.value
        val bahan = state.selectedBahanForAdd
        if (bahan == null) {
            val message = if (state.allBahan.isEmpty()) {
                "Belum ada bahan baku. Tambahkan stok bahan terlebih dahulu."
            } else {
                "Pilih bahan baku terlebih dahulu."
            }
            formDraft.update { it.copy(feedbackMessage = message) }
            return
        }
        val takaran = state.takaranInput.toDoubleOrNull()
        if (takaran == null || takaran <= 0.0) {
            formDraft.update { it.copy(feedbackMessage = "Masukkan takaran pemakaian yang valid (> 0).") }
            return
        }

        formDraft.update { current ->
            val existingIdx = current.resepDraftPairs.indexOfFirst { it.first == bahan.id }
            val updated = if (existingIdx >= 0) {
                current.resepDraftPairs.mapIndexed { idx, pair ->
                    if (idx == existingIdx) pair.first to takaran else pair
                }
            } else {
                current.resepDraftPairs + (bahan.id to takaran)
            }
            current.copy(
                resepDraftPairs = updated,
                selectedBahanId = null,
                takaranInput = ""
            )
        }
    }

    fun removeIngredientFromRecipe(bahanId: Long) {
        formDraft.update { current ->
            current.copy(resepDraftPairs = current.resepDraftPairs.filterNot { it.first == bahanId })
        }
    }

    fun startEditMenu(menuWithResep: MenuWithResep) {
        val menu = menuWithResep.menu
        formDraft.update {
            it.copy(
                formType = MenuItemType.MENU_UTAMA,
                editingId = menu.id,
                isProdukJadi = menu.isProdukJadi,
                namaInput = menu.nama,
                kategoriInput = menu.kategori,
                hargaJualInput = menu.hargaJual.toString(),
                hppLangsungInput = if (menu.isProdukJadi) menu.hppLangsung.toString() else "",
                stokLangsungInput = if (menu.isProdukJadi) formatQtyInput(menu.stokLangsung) else "",
                stokMinimumLangsungInput = if (menu.isProdukJadi) formatQtyInput(menu.stokMinimumLangsung) else "5",
                stokMinimumEditedManually = menu.isProdukJadi,
                hasAddOn = menu.hasAddOn,
                selectedAddOnIds = menuWithResep.allowedAddOns.map { ao -> ao.id }.toSet(),
                selectedBahanId = null,
                resepDraftPairs = menuWithResep.resepList.map { r -> r.bahan.id to r.resep.jumlahPakai },
                activeListTab = MenuItemType.MENU_UTAMA
            )
        }
    }

    fun startEditAddOn(addOnWithResep: AddOnWithResep) {
        formDraft.update {
            it.copy(
                formType = MenuItemType.ADD_ON,
                editingId = addOnWithResep.addOn.id,
                isProdukJadi = false,
                namaInput = addOnWithResep.addOn.nama,
                hargaJualInput = addOnWithResep.addOn.hargaTambahan.toString(),
                hppLangsungInput = "",
                stokLangsungInput = "",
                stokMinimumLangsungInput = "5",
                stokMinimumEditedManually = false,
                hasAddOn = false,
                selectedAddOnIds = emptySet(),
                selectedBahanId = null,
                resepDraftPairs = addOnWithResep.resepList.map { r -> r.bahan.id to r.resep.jumlahPakai },
                activeListTab = MenuItemType.ADD_ON
            )
        }
    }

    fun resetForm() {
        formDraft.update {
            it.copy(
                editingId = null,
                isProdukJadi = false,
                namaInput = "",
                kategoriInput = "",
                hargaJualInput = "",
                hppLangsungInput = "",
                stokLangsungInput = "",
                stokMinimumLangsungInput = "5",
                stokMinimumEditedManually = false,
                hasAddOn = false,
                selectedAddOnIds = emptySet(),
                selectedBahanId = null,
                takaranInput = "",
                resepDraftPairs = emptyList()
            )
        }
    }

    fun clearFeedback() {
        formDraft.update { it.copy(feedbackMessage = null) }
    }

    fun saveItem() {
        val state = uiState.value
        val nama = state.namaInput.trim()
        if (nama.isBlank()) {
            formDraft.update { it.copy(feedbackMessage = "Nama menu/add-on wajib diisi.") }
            return
        }
        if (state.hargaJualParsed <= 0L) {
            formDraft.update { it.copy(feedbackMessage = "Harga jual harus lebih dari Rp 0.") }
            return
        }

        val isSavingProdukJadi = state.formType == MenuItemType.MENU_UTAMA && state.isProdukJadi
        if (isSavingProdukJadi) {
            if (state.hppLangsungInput.isBlank()) {
                formDraft.update { it.copy(feedbackMessage = "Masukkan harga modal / beli per pcs.") }
                return
            }
            if (state.stokLangsungInput.toDoubleOrNull() == null) {
                formDraft.update { it.copy(feedbackMessage = "Masukkan jumlah stok awal (pcs) yang valid.") }
                return
            }
        } else {
            if (state.resepDraft.isEmpty()) {
                formDraft.update { it.copy(feedbackMessage = "Tambahkan minimal 1 bahan baku untuk resep.") }
                return
            }
            if (state.formType == MenuItemType.MENU_UTAMA && state.hasAddOn && state.selectedAddOnIds.isEmpty() && state.addOnList.isNotEmpty()) {
                formDraft.update { it.copy(feedbackMessage = "Pilih minimal 1 add-on atau matikan opsi Add-on untuk menu ini.") }
                return
            }
        }

        val komposisi = if (isSavingProdukJadi) emptyList() else state.resepDraft.map { it.bahan.id to it.jumlahPakai }
        val editId = state.editingId

        viewModelScope.launch {
            if (state.formType == MenuItemType.MENU_UTAMA) {
                repository.saveMenuWithResep(
                    menuId = editId,
                    nama = nama,
                    kategori = state.kategoriInput,
                    hargaJual = state.hargaJualParsed,
                    komposisi = komposisi,
                    hasAddOn = if (isSavingProdukJadi) false else state.hasAddOn,
                    allowedAddOnIds = if (isSavingProdukJadi) emptyList() else state.selectedAddOnIds.toList(),
                    isProdukJadi = isSavingProdukJadi,
                    stokLangsung = if (isSavingProdukJadi) state.stokLangsungParsed else 0.0,
                    stokMinimumLangsung = if (isSavingProdukJadi) state.stokMinimumLangsungParsed.coerceAtLeast(0.0) else 5.0,
                    hppLangsung = if (isSavingProdukJadi) state.hppLangsungParsed else 0L
                )
            } else {
                repository.saveAddOnWithResep(
                    addOnId = editId,
                    nama = nama,
                    hargaTambahan = state.hargaJualParsed,
                    komposisi = komposisi
                )
            }
            val actionWord = if (editId == null) "ditambahkan" else "diperbarui"
            val itemLabel = when {
                state.formType == MenuItemType.ADD_ON -> state.formType.label
                isSavingProdukJadi -> "Produk Retail"
                else -> "Produk Olahan"
            }
            formDraft.update {
                it.copy(
                    editingId = null,
                    namaInput = "",
                    kategoriInput = "",
                    hargaJualInput = "",
                    hppLangsungInput = "",
                    stokLangsungInput = "",
                    stokMinimumLangsungInput = "5",
                    stokMinimumEditedManually = false,
                    hasAddOn = false,
                    selectedAddOnIds = emptySet(),
                    selectedBahanId = null,
                    takaranInput = "",
                    resepDraftPairs = emptyList(),
                    feedbackMessage = "$itemLabel '$nama' berhasil $actionWord."
                )
            }
        }
    }

    fun restockProdukJadi(
        menu: Menu,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double? = null
    ) {
        if (jumlahTambah <= 0.0) {
            formDraft.update { it.copy(feedbackMessage = "Jumlah restock harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.restockProdukJadi(
                    menuId = menu.id,
                    jumlahTambah = jumlahTambah,
                    hargaBeliPerPcs = hargaBeliPerPcs,
                    stokMinimumBaru = stokMinimumBaru
                )
                formDraft.update {
                    it.copy(
                        feedbackMessage = "Restock '${menu.nama}' berhasil (+${formatQtyInput(jumlahTambah)} pcs) & HPP rata-rata diperbarui."
                    )
                }
            } catch (e: Exception) {
                formDraft.update { it.copy(feedbackMessage = e.message ?: "Gagal melakukan restock produk.") }
            }
        }
    }

    fun catatWasteProdukJadi(menu: Menu, jumlahRusak: Double, alasan: String) {
        if (jumlahRusak <= 0.0) {
            formDraft.update { it.copy(feedbackMessage = "Jumlah barang rusak harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.catatWasteProdukJadi(
                    menuId = menu.id,
                    jumlahRusak = jumlahRusak,
                    alasan = alasan
                )
                formDraft.update {
                    it.copy(
                        feedbackMessage = "Waste '${menu.nama}' (-${formatQtyInput(jumlahRusak)} pcs) dicatat."
                    )
                }
            } catch (e: Exception) {
                formDraft.update { it.copy(feedbackMessage = e.message ?: "Gagal mencatat waste produk.") }
            }
        }
    }

    fun toggleMenuAvailability(menuWithResep: MenuWithResep) {
        val menuId = menuWithResep.menu.id
        if (!togglingAvailabilityIds.add(menuId)) return
        val targetAvailable = !menuWithResep.menu.isAvailable
        viewModelScope.launch {
            try {
                repository.toggleMenuAvailability(
                    menuId = menuId,
                    isAvailable = targetAvailable
                )
            } finally {
                togglingAvailabilityIds.remove(menuId)
            }
        }
    }

    fun deleteMenu(menuWithResep: MenuWithResep) {
        viewModelScope.launch {
            repository.deleteMenu(menuWithResep.menu)
            if (formDraft.value.editingId == menuWithResep.menu.id && formDraft.value.formType == MenuItemType.MENU_UTAMA) {
                resetForm()
            }
            formDraft.update { it.copy(feedbackMessage = "Menu '${menuWithResep.menu.nama}' dihapus.") }
        }
    }

    fun deleteAddOn(addOnWithResep: AddOnWithResep) {
        viewModelScope.launch {
            repository.deleteAddOn(addOnWithResep.addOn)
            if (formDraft.value.editingId == addOnWithResep.addOn.id && formDraft.value.formType == MenuItemType.ADD_ON) {
                resetForm()
            }
            formDraft.update { it.copy(feedbackMessage = "Add-on '${addOnWithResep.addOn.nama}' dihapus.") }
        }
    }

    private fun formatQtyInput(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }
}
