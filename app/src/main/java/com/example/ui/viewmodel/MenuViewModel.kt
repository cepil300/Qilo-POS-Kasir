package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.MenuWithResep
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val namaInput: String = "",
    val kategoriInput: String = "Kopi",
    val hargaJualInput: String = "",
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

    val estimasiHpp: Long
        get() = resepDraft.sumOf { it.subtotalModal }.roundToLong()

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
    val namaInput: String = "",
    val kategoriInput: String = "",
    val hargaJualInput: String = "",
    val hasAddOn: Boolean = false,
    val selectedAddOnIds: Set<Long> = emptySet(),
    val selectedBahanId: Long? = null,
    val takaranInput: String = "",
    val resepDraftPairs: List<Pair<Long, Double>> = emptyList(),
    val activeListTab: MenuItemType = MenuItemType.MENU_UTAMA,
    val feedbackMessage: String? = null
)

class MenuViewModel(private val repository: PosRepository) : ViewModel() {

    private val formDraft = MutableStateFlow(MenuFormDraft())

    val uiState: StateFlow<MenuUiState> = combine(
        repository.allBahan,
        repository.allMenuWithResep,
        repository.allAddOnWithResep,
        repository.allKategori,
        formDraft
    ) { bahanList, menus, addOns, kategoriList, draft ->
        val bahanMap = bahanList.associateBy { it.id }
        val selectedBahan = draft.selectedBahanId?.let { bahanMap[it] } ?: bahanList.firstOrNull()
        val resepRows = draft.resepDraftPairs.mapNotNull { (id, qty) ->
            bahanMap[id]?.let { RecipeIngredientDraft(it, qty) }
        }
        val effectiveKategori = if (draft.kategoriInput.isNotBlank()) {
            draft.kategoriInput
        } else {
            kategoriList.firstOrNull()?.nama ?: "Kopi"
        }

        MenuUiState(
            formType = draft.formType,
            editingId = draft.editingId,
            namaInput = draft.namaInput,
            kategoriInput = effectiveKategori,
            hargaJualInput = draft.hargaJualInput,
            hasAddOn = draft.hasAddOn,
            selectedAddOnIds = draft.selectedAddOnIds,
            selectedBahanForAdd = selectedBahan,
            takaranInput = draft.takaranInput,
            resepDraft = resepRows,
            activeListTab = draft.activeListTab,
            kategoriList = kategoriList,
            allBahan = bahanList,
            menuList = menus,
            addOnList = addOns,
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
                activeListTab = type
            )
        }
    }

    fun onActiveListTabChange(tab: MenuItemType) {
        formDraft.update { it.copy(activeListTab = tab) }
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

    fun onTakaranChange(value: String) {
        val filtered = value.filter { it.isDigit() || it == '.' }
        formDraft.update { it.copy(takaranInput = filtered) }
    }

    fun addIngredientToRecipe() {
        val state = uiState.value
        val bahan = state.selectedBahanForAdd
        if (bahan == null) {
            formDraft.update { it.copy(feedbackMessage = "Belum ada bahan baku. Tambahkan stok bahan terlebih dahulu.") }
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
            current.copy(resepDraftPairs = updated, takaranInput = "")
        }
    }

    fun removeIngredientFromRecipe(bahanId: Long) {
        formDraft.update { current ->
            current.copy(resepDraftPairs = current.resepDraftPairs.filterNot { it.first == bahanId })
        }
    }

    fun startEditMenu(menuWithResep: MenuWithResep) {
        formDraft.update {
            it.copy(
                formType = MenuItemType.MENU_UTAMA,
                editingId = menuWithResep.menu.id,
                namaInput = menuWithResep.menu.nama,
                kategoriInput = menuWithResep.menu.kategori,
                hargaJualInput = menuWithResep.menu.hargaJual.toString(),
                hasAddOn = menuWithResep.menu.hasAddOn,
                selectedAddOnIds = menuWithResep.allowedAddOns.map { ao -> ao.id }.toSet(),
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
                namaInput = addOnWithResep.addOn.nama,
                hargaJualInput = addOnWithResep.addOn.hargaTambahan.toString(),
                hasAddOn = false,
                selectedAddOnIds = emptySet(),
                resepDraftPairs = addOnWithResep.resepList.map { r -> r.bahan.id to r.resep.jumlahPakai },
                activeListTab = MenuItemType.ADD_ON
            )
        }
    }

    fun resetForm() {
        formDraft.update {
            it.copy(
                editingId = null,
                namaInput = "",
                kategoriInput = "",
                hargaJualInput = "",
                hasAddOn = false,
                selectedAddOnIds = emptySet(),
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
        if (state.resepDraft.isEmpty()) {
            formDraft.update { it.copy(feedbackMessage = "Tambahkan minimal 1 bahan baku untuk resep.") }
            return
        }
        if (state.formType == MenuItemType.MENU_UTAMA && state.hasAddOn && state.selectedAddOnIds.isEmpty() && state.addOnList.isNotEmpty()) {
            formDraft.update { it.copy(feedbackMessage = "Pilih minimal 1 add-on atau matikan opsi Add-on untuk menu ini.") }
            return
        }

        val komposisi = state.resepDraft.map { it.bahan.id to it.jumlahPakai }
        val editId = state.editingId

        viewModelScope.launch {
            if (state.formType == MenuItemType.MENU_UTAMA) {
                repository.saveMenuWithResep(
                    menuId = editId,
                    nama = nama,
                    kategori = state.kategoriInput,
                    hargaJual = state.hargaJualParsed,
                    komposisi = komposisi,
                    hasAddOn = state.hasAddOn,
                    allowedAddOnIds = state.selectedAddOnIds.toList()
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
            formDraft.update {
                it.copy(
                    editingId = null,
                    namaInput = "",
                    kategoriInput = "",
                    hargaJualInput = "",
                    hasAddOn = false,
                    selectedAddOnIds = emptySet(),
                    takaranInput = "",
                    resepDraftPairs = emptyList(),
                    feedbackMessage = "${state.formType.label} '$nama' berhasil $actionWord."
                )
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
}
