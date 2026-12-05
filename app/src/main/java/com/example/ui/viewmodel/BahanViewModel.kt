package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.dao.OpnameBahanEntry
import com.example.data.local.dao.OpnameProdukEntry
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.hasOwnerPin
import com.example.data.repository.PosRepository
import com.example.ui.components.NegativeStockWarningItem
import com.example.ui.components.buildNegativeStockWarnings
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

enum class StokSubTab(val label: String) {
    BAHAN_BAKU("Bahan Baku"),
    PRODUK_JADI("Produk Jadi")
}

data class BahanUiState(
    val activeSubTab: StokSubTab = StokSubTab.BAHAN_BAKU,
    val namaInput: String = "",
    val satuanInput: String = "gram",
    val jumlahStokInput: String = "",
    val pakaiKemasanInput: Boolean = false,
    val namaKemasanInput: String = "Kemasan",
    val isiPerKemasanInput: String = "",
    val qtyKemasanInput: String = "",
    val totalHargaBeliInput: String = "",
    val batasMinimumInput: String = "",
    val searchQuery: String = "",
    val onlyLowStock: Boolean = false,
    val allBahan: List<BahanBaku> = emptyList(),
    val filteredBahan: List<BahanBaku> = emptyList(),
    val allProdukJadi: List<Menu> = emptyList(),
    val filteredProdukJadi: List<Menu> = emptyList(),
    val negativeStockWarnings: List<NegativeStockWarningItem> = emptyList(),
    val suggestions: List<BahanBaku> = emptyList(),
    val matchedExisting: BahanBaku? = null,
    val pengaturanToko: PengaturanToko = PengaturanToko(),
    val feedbackMessage: String? = null
) {
    val isKaryawanMode: Boolean
        get() = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()

    val lowBahanCount: Int
        get() = allBahan.count { it.stok <= it.batasMinimum + 1e-6 }

    val lowProdukJadiCount: Int
        get() = allProdukJadi.count { it.stokLangsung <= it.stokMinimumLangsung + 1e-6 }

    val totalLowStockCount: Int
        get() = lowBahanCount + lowProdukJadiCount

    val isiPerKemasanParsed: Double
        get() = if (pakaiKemasanInput) {
            isiPerKemasanInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
        } else {
            1.0
        }

    val qtyKemasanParsed: Double
        get() = if (pakaiKemasanInput) {
            qtyKemasanInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
        } else {
            0.0
        }

    val jumlahLangsungParsed: Double
        get() = jumlahStokInput.toDoubleOrNull() ?: 0.0

    val totalStokMasukParsed: Double
        get() = if (pakaiKemasanInput) {
            qtyKemasanParsed * isiPerKemasanParsed
        } else {
            jumlahLangsungParsed
        }

    val jumlahParsed: Double
        get() = totalStokMasukParsed

    val totalHargaParsed: Double
        get() = totalHargaBeliInput.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0

    val batasMinimumParsed: Double?
        get() = batasMinimumInput.toDoubleOrNull()?.coerceAtLeast(0.0)

    val previewModalMasukPerSatuan: Double
        get() = if (totalStokMasukParsed > 0.0) {
            totalHargaParsed / totalStokMasukParsed
        } else {
            0.0
        }

    val previewStokBaru: Double
        get() = (matchedExisting?.stok ?: 0.0) + totalStokMasukParsed

    val previewBatasMinimumBaru: Double
        get() = batasMinimumParsed ?: matchedExisting?.batasMinimum ?: 0.0

    val previewModalBaru: Double
        get() {
            val totalMasuk = totalStokMasukParsed
            if (totalMasuk <= 0.0) return matchedExisting?.hargaModalPerSatuan ?: 0.0
            val existing = matchedExisting
            return if (existing == null) {
                totalHargaParsed / totalMasuk
            } else {
                val stokLamaEfektif = maxOf(0.0, existing.stok)
                val totalBasis = stokLamaEfektif + totalMasuk
                if (totalBasis > 0.0) {
                    ((stokLamaEfektif * existing.hargaModalPerSatuan) + totalHargaParsed) / totalBasis
                } else {
                    existing.hargaModalPerSatuan
                }
            }
        }
}

private data class BahanDraft(
    val activeSubTab: StokSubTab = StokSubTab.BAHAN_BAKU,
    val namaInput: String = "",
    val satuanInput: String = "gram",
    val jumlahStokInput: String = "",
    val pakaiKemasanInput: Boolean = false,
    val namaKemasanInput: String = "Kemasan",
    val isiPerKemasanInput: String = "",
    val qtyKemasanInput: String = "",
    val totalHargaBeliInput: String = "",
    val batasMinimumInput: String = "",
    val lastMatchedBahanId: Long? = null,
    val searchQuery: String = "",
    val onlyLowStock: Boolean = false,
    val feedbackMessage: String? = null
)

class BahanViewModel(private val repository: PosRepository) : ViewModel() {

    private val draft = MutableStateFlow(BahanDraft())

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
                        draft.value = BahanDraft()
                    }
                }
        }
    }

    val uiState: StateFlow<BahanUiState> = combine(
        repository.allBahan,
        repository.allMenuWithResep,
        repository.pengaturanToko,
        draft
    ) { allBahan, allMenuWithResep, pengaturanToko, d ->
        val cleanName = d.namaInput.trim()
        val matched = if (cleanName.isNotEmpty()) {
            allBahan.find { it.nama.equals(cleanName, ignoreCase = true) }
        } else null

        val suggestions = if (cleanName.isNotEmpty() && matched == null) {
            allBahan.filter { it.nama.contains(cleanName, ignoreCase = true) }.take(5)
        } else emptyList()

        val filteredBahan = allBahan.filter { b ->
            val matchSearch = d.searchQuery.isBlank() || b.nama.contains(d.searchQuery, ignoreCase = true)
            val matchLow = !d.onlyLowStock || b.stok <= b.batasMinimum + 1e-6
            matchSearch && matchLow
        }

        val allProdukJadi = allMenuWithResep
            .map { it.menu }
            .filter { it.isProdukJadi }

        val filteredProdukJadi = allProdukJadi.filter { m ->
            val matchSearch = d.searchQuery.isBlank() ||
                m.nama.contains(d.searchQuery, ignoreCase = true) ||
                m.kategori.contains(d.searchQuery, ignoreCase = true)
            val matchLow = !d.onlyLowStock || m.stokLangsung <= m.stokMinimumLangsung + 1e-6
            matchSearch && matchLow
        }

        val negativeStockWarnings = buildNegativeStockWarnings(
            bahanList = allBahan,
            menuList = allProdukJadi
        )

        BahanUiState(
            activeSubTab = d.activeSubTab,
            namaInput = d.namaInput,
            satuanInput = matched?.satuan ?: d.satuanInput,
            jumlahStokInput = d.jumlahStokInput,
            pakaiKemasanInput = d.pakaiKemasanInput,
            namaKemasanInput = d.namaKemasanInput,
            isiPerKemasanInput = if (matched != null && matched.pakaiKemasan && matched.isiPerKemasan > 0.0) {
                formatQtyInput(matched.isiPerKemasan)
            } else {
                d.isiPerKemasanInput
            },
            qtyKemasanInput = d.qtyKemasanInput,
            totalHargaBeliInput = d.totalHargaBeliInput,
            batasMinimumInput = d.batasMinimumInput,
            searchQuery = d.searchQuery,
            onlyLowStock = d.onlyLowStock,
            allBahan = allBahan,
            filteredBahan = filteredBahan,
            allProdukJadi = allProdukJadi,
            filteredProdukJadi = filteredProdukJadi,
            negativeStockWarnings = negativeStockWarnings,
            suggestions = suggestions,
            matchedExisting = matched,
            pengaturanToko = pengaturanToko,
            feedbackMessage = d.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BahanUiState()
    )

    fun onSubTabChange(tab: StokSubTab) {
        draft.update { it.copy(activeSubTab = tab, onlyLowStock = false) }
    }

    fun onNamaChange(nama: String) {
        val cleanName = nama.trim()
        val matched = if (cleanName.isNotEmpty()) {
            uiState.value.allBahan.find { it.nama.equals(cleanName, ignoreCase = true) }
        } else null

        draft.update { current ->
            when {
                matched != null && matched.id != current.lastMatchedBahanId -> current.copy(
                    namaInput = nama,
                    batasMinimumInput = formatQtyInput(matched.batasMinimum),
                    pakaiKemasanInput = matched.pakaiKemasan,
                    namaKemasanInput = matched.namaKemasan.ifBlank { "Kemasan" },
                    isiPerKemasanInput = if (matched.pakaiKemasan && matched.isiPerKemasan > 0.0) {
                        formatQtyInput(matched.isiPerKemasan)
                    } else {
                        ""
                    },
                    qtyKemasanInput = "",
                    lastMatchedBahanId = matched.id
                )
                matched == null && current.lastMatchedBahanId != null -> current.copy(
                    namaInput = nama,
                    batasMinimumInput = "",
                    pakaiKemasanInput = false,
                    namaKemasanInput = "Kemasan",
                    isiPerKemasanInput = "",
                    qtyKemasanInput = "",
                    lastMatchedBahanId = null
                )
                else -> current.copy(namaInput = nama)
            }
        }
    }

    fun onSelectSuggestion(bahan: BahanBaku) {
        draft.update {
            it.copy(
                namaInput = bahan.nama,
                satuanInput = bahan.satuan,
                batasMinimumInput = formatQtyInput(bahan.batasMinimum),
                pakaiKemasanInput = bahan.pakaiKemasan,
                namaKemasanInput = bahan.namaKemasan.ifBlank { "Kemasan" },
                isiPerKemasanInput = if (bahan.pakaiKemasan && bahan.isiPerKemasan > 0.0) {
                    formatQtyInput(bahan.isiPerKemasan)
                } else {
                    ""
                },
                qtyKemasanInput = "",
                lastMatchedBahanId = bahan.id
            )
        }
    }

    fun onSatuanChange(satuan: String) {
        draft.update { it.copy(satuanInput = satuan) }
    }

    fun onTogglePakaiKemasan(pakaiKemasan: Boolean) {
        draft.update { current ->
            current.copy(
                pakaiKemasanInput = pakaiKemasan,
                namaKemasanInput = if (pakaiKemasan) current.namaKemasanInput.ifBlank { "Kemasan" } else current.namaKemasanInput
            )
        }
    }

    fun onNamaKemasanChange(value: String) {
        draft.update { it.copy(namaKemasanInput = value) }
    }

    fun onIsiPerKemasanChange(value: String) {
        val matched = uiState.value.matchedExisting
        if (matched != null && matched.pakaiKemasan && matched.isiPerKemasan > 0.0) {
            return
        }
        draft.update { it.copy(isiPerKemasanInput = sanitizeDecimalInput(value)) }
    }

    fun onQtyKemasanChange(value: String) {
        draft.update { it.copy(qtyKemasanInput = sanitizeDecimalInput(value)) }
    }

    fun onJumlahStokChange(value: String) {
        draft.update { it.copy(jumlahStokInput = sanitizeDecimalInput(value)) }
    }

    fun onTotalHargaBeliChange(value: String) {
        draft.update { it.copy(totalHargaBeliInput = value.filter { ch -> ch.isDigit() }) }
    }

    fun onBatasMinimumChange(value: String) {
        draft.update { it.copy(batasMinimumInput = sanitizeDecimalInput(value)) }
    }

    fun onSearchQueryChange(query: String) {
        draft.update { it.copy(searchQuery = query) }
    }

    fun onToggleOnlyLowStock(onlyLow: Boolean) {
        draft.update { it.copy(onlyLowStock = onlyLow) }
    }

    fun clearFeedback() {
        draft.update { it.copy(feedbackMessage = null) }
    }

    fun simpanAtauRestock() {
        val state = uiState.value
        if (state.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Mode Karyawan hanya dapat melihat stok dan mencatat waste.") }
            return
        }
        val nama = state.namaInput.trim()
        if (nama.isBlank()) {
            draft.update { it.copy(feedbackMessage = "Nama bahan baku wajib diisi.") }
            return
        }
        if (state.pakaiKemasanInput) {
            if (state.isiPerKemasanParsed <= 0.0) {
                draft.update { it.copy(feedbackMessage = "Isi per kemasan harus lebih dari 0.") }
                return
            }
            if (state.qtyKemasanParsed <= 0.0) {
                draft.update { it.copy(feedbackMessage = "Qty beli kemasan harus lebih dari 0.") }
                return
            }
        }
        val totalStokMasuk = state.totalStokMasukParsed
        if (totalStokMasuk <= 0.0) {
            draft.update { it.copy(feedbackMessage = "Jumlah stok harus lebih dari 0.") }
            return
        }
        if (state.totalHargaBeliInput.isBlank()) {
            draft.update { it.copy(feedbackMessage = "Masukkan total harga beli stok.") }
            return
        }

        val isRestock = state.matchedExisting != null
        val cleanNamaKemasan = state.namaKemasanInput.trim().ifBlank { "Kemasan" }
        val isiKemasan = if (state.pakaiKemasanInput) state.isiPerKemasanParsed else 1.0
        val qtyKemasan = if (state.pakaiKemasanInput) state.qtyKemasanParsed else null

        viewModelScope.launch {
            try {
                repository.tambahAtauRestockBahan(
                    nama = nama,
                    satuan = state.satuanInput,
                    jumlahStok = totalStokMasuk,
                    totalHargaBeli = state.totalHargaParsed,
                    batasMinimum = state.batasMinimumParsed,
                    pakaiKemasan = state.pakaiKemasanInput,
                    namaKemasan = cleanNamaKemasan,
                    isiPerKemasan = isiKemasan,
                    qtyKemasan = qtyKemasan
                )
                draft.update {
                    it.copy(
                        namaInput = "",
                        jumlahStokInput = "",
                        pakaiKemasanInput = false,
                        namaKemasanInput = "Kemasan",
                        isiPerKemasanInput = "",
                        qtyKemasanInput = "",
                        totalHargaBeliInput = "",
                        batasMinimumInput = "",
                        lastMatchedBahanId = null,
                        feedbackMessage = if (isRestock) {
                            "Restock '$nama' berhasil & harga modal rata-rata diperbarui."
                        } else {
                            "Bahan baku baru '$nama' berhasil disimpan."
                        }
                    )
                }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal menyimpan bahan baku.") }
            }
        }
    }

    fun quickRestock(
        bahan: BahanBaku,
        jumlahTambah: Double,
        totalHargaBeli: Double,
        batasMinimum: Double? = null,
        pakaiKemasanInput: Boolean? = null,
        namaKemasanInput: String? = null,
        isiPerKemasanInput: Double? = null,
        qtyKemasan: Double? = null,
        catatan: String? = null
    ) {
        if (uiState.value.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Mode Karyawan tidak diizinkan melakukan restock.") }
            return
        }
        if (jumlahTambah <= 0.0) {
            draft.update { it.copy(feedbackMessage = "Jumlah restock harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.restockBahanById(
                    bahanId = bahan.id,
                    jumlahTambah = jumlahTambah,
                    totalHargaBeli = totalHargaBeli,
                    batasMinimum = batasMinimum,
                    pakaiKemasanInput = pakaiKemasanInput,
                    namaKemasanInput = namaKemasanInput,
                    isiPerKemasanInput = isiPerKemasanInput,
                    qtyKemasan = qtyKemasan,
                    catatan = catatan
                )
                draft.update {
                    it.copy(feedbackMessage = "Restock '${bahan.nama}' berhasil (+$jumlahTambah ${bahan.satuan}).")
                }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal melakukan restock.") }
            }
        }
    }

    fun catatWaste(bahan: BahanBaku, jumlahRusak: Double, alasan: String) {
        if (jumlahRusak <= 0.0) {
            draft.update { it.copy(feedbackMessage = "Jumlah rusak harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.catatWasteBahan(bahan.id, jumlahRusak, alasan)
                draft.update {
                    it.copy(feedbackMessage = "Waste '${bahan.nama}' (-$jumlahRusak ${bahan.satuan}) dicatat.")
                }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal mencatat waste.") }
            }
        }
    }

    fun deleteBahan(bahan: BahanBaku) {
        if (uiState.value.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Mode Karyawan tidak diizinkan menghapus bahan.") }
            return
        }
        viewModelScope.launch {
            repository.deleteBahan(bahan)
            draft.update { it.copy(feedbackMessage = "Bahan '${bahan.nama}' dihapus.") }
        }
    }

    fun updateBahan(
        bahan: BahanBaku,
        nama: String,
        satuan: String,
        stok: Double,
        hargaModalPerSatuan: Double,
        batasMinimum: Double,
        pakaiKemasan: Boolean = bahan.pakaiKemasan,
        namaKemasan: String = bahan.namaKemasan,
        isiPerKemasan: Double = bahan.isiPerKemasan
    ) {
        val state = uiState.value
        if (state.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Mode Karyawan tidak diizinkan mengedit bahan.") }
            return
        }
        val cleanNama = nama.trim()
        if (cleanNama.isBlank()) {
            draft.update { it.copy(feedbackMessage = "Nama bahan baku wajib diisi.") }
            return
        }
        if (stok.isNaN() || stok.isInfinite() || hargaModalPerSatuan < 0.0 || batasMinimum < 0.0) {
            draft.update { it.copy(feedbackMessage = "Modal dan batas minimum tidak boleh negatif.") }
            return
        }
        if (pakaiKemasan && (isiPerKemasan.isNaN() || isiPerKemasan.isInfinite() || isiPerKemasan <= 0.0)) {
            draft.update { it.copy(feedbackMessage = "Isi per kemasan harus lebih dari 0.") }
            return
        }
        val duplicate = state.allBahan.any {
            it.id != bahan.id && it.nama.trim().equals(cleanNama, ignoreCase = true)
        }
        if (duplicate) {
            draft.update { it.copy(feedbackMessage = "Nama bahan '$cleanNama' sudah digunakan.") }
            return
        }
        val cleanNamaKemasan = namaKemasan.trim().ifBlank { "Kemasan" }
        val resolvedIsi = if (pakaiKemasan) isiPerKemasan else 1.0
        viewModelScope.launch {
            try {
                repository.updateBahan(
                    bahan.copy(
                        nama = cleanNama,
                        satuan = satuan,
                        stok = stok,
                        hargaModalPerSatuan = hargaModalPerSatuan,
                        batasMinimum = batasMinimum,
                        pakaiKemasan = pakaiKemasan,
                        namaKemasan = cleanNamaKemasan,
                        isiPerKemasan = resolvedIsi,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                draft.update { it.copy(feedbackMessage = "Data bahan '$cleanNama' berhasil diperbarui.") }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal memperbarui data bahan.") }
            }
        }
    }

    fun restockProdukJadi(
        menu: Menu,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double? = null
    ) {
        if (uiState.value.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Mode Karyawan tidak diizinkan melakukan restock.") }
            return
        }
        if (jumlahTambah <= 0.0) {
            draft.update { it.copy(feedbackMessage = "Jumlah restock harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.restockProdukJadi(menu.id, jumlahTambah, hargaBeliPerPcs, stokMinimumBaru)
                val qtyStr = if (jumlahTambah % 1.0 == 0.0) jumlahTambah.toInt().toString() else jumlahTambah.toString()
                draft.update {
                    it.copy(feedbackMessage = "Restock '${menu.nama}' berhasil (+$qtyStr pcs) & HPP diperbarui.")
                }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal melakukan restock produk jadi.") }
            }
        }
    }

    fun updateProdukJadiStok(
        menu: Menu,
        nama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ) {
        if (uiState.value.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Mode Karyawan tidak diizinkan mengedit stok produk.") }
            return
        }
        val cleanNama = nama.trim()
        if (cleanNama.isBlank()) {
            draft.update { it.copy(feedbackMessage = "Nama produk wajib diisi.") }
            return
        }
        if (stokBaru.isNaN() || stokBaru.isInfinite() || hppBaru < 0L || stokMinimumBaru < 0.0) {
            draft.update { it.copy(feedbackMessage = "Modal dan batas minimum tidak boleh negatif.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.updateProdukJadiStok(
                    menuId = menu.id,
                    nama = cleanNama,
                    stokBaru = stokBaru,
                    hppBaru = hppBaru,
                    stokMinimumBaru = stokMinimumBaru
                )
                draft.update { it.copy(feedbackMessage = "Data stok '$cleanNama' berhasil diperbarui.") }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal memperbarui stok produk jadi.") }
            }
        }
    }

    fun catatWasteProdukJadi(menu: Menu, jumlahRusak: Double, alasan: String) {
        if (jumlahRusak <= 0.0) {
            draft.update { it.copy(feedbackMessage = "Jumlah rusak harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            try {
                repository.catatWasteProdukJadi(menu.id, jumlahRusak, alasan)
                val qtyStr = if (jumlahRusak % 1.0 == 0.0) jumlahRusak.toInt().toString() else jumlahRusak.toString()
                draft.update {
                    it.copy(feedbackMessage = "Waste '${menu.nama}' (-$qtyStr pcs) dicatat.")
                }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal mencatat waste produk jadi.") }
            }
        }
    }

    fun submitStockOpnameMassal(
        bahanEntries: Map<Long, Double>,
        produkEntries: Map<Long, Double>
    ) {
        if (uiState.value.isKaryawanMode) {
            draft.update { it.copy(feedbackMessage = "Stock Opname hanya tersedia untuk Mode Pemilik.") }
            return
        }
        val bahanOps = bahanEntries.map { (id, fisik) -> OpnameBahanEntry(id, fisik.coerceAtLeast(0.0)) }
        val produkOps = produkEntries.map { (id, fisik) -> OpnameProdukEntry(id, fisik.coerceAtLeast(0.0)) }
        viewModelScope.launch {
            try {
                val updatedCount = repository.stockOpnameMassal(bahanOps, produkOps)
                draft.update {
                    it.copy(
                        feedbackMessage = if (updatedCount > 0) {
                            "Stock Opname selesai: $updatedCount item disesuaikan & dicatat ke log stok."
                        } else {
                            "Tidak ada perubahan stok yang disimpan."
                        }
                    )
                }
            } catch (e: Exception) {
                draft.update { it.copy(feedbackMessage = e.message ?: "Gagal menyimpan Stock Opname.") }
            }
        }
    }

    private fun formatQtyInput(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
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
}
