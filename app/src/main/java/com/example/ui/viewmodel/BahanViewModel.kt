package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.hasOwnerPin
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BahanUiState(
    val namaInput: String = "",
    val satuanInput: String = "gram",
    val jumlahStokInput: String = "",
    val totalHargaBeliInput: String = "",
    val searchQuery: String = "",
    val onlyLowStock: Boolean = false,
    val allBahan: List<BahanBaku> = emptyList(),
    val filteredBahan: List<BahanBaku> = emptyList(),
    val suggestions: List<BahanBaku> = emptyList(),
    val matchedExisting: BahanBaku? = null,
    val pengaturanToko: PengaturanToko = PengaturanToko(),
    val feedbackMessage: String? = null
) {
    val isKaryawanMode: Boolean
        get() = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()
    val jumlahParsed: Double
        get() = jumlahStokInput.toDoubleOrNull() ?: 0.0

    val totalHargaParsed: Double
        get() = totalHargaBeliInput.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0

    val previewStokBaru: Double
        get() = (matchedExisting?.stok ?: 0.0) + jumlahParsed

    val previewModalBaru: Double
        get() {
            if (jumlahParsed <= 0.0) return matchedExisting?.hargaModalPerSatuan ?: 0.0
            val existing = matchedExisting
            return if (existing == null) {
                totalHargaParsed / jumlahParsed
            } else {
                val stokLama = existing.stok.coerceAtLeast(0.0)
                val totalStok = stokLama + jumlahParsed
                if (totalStok > 0.0) {
                    ((stokLama * existing.hargaModalPerSatuan) + totalHargaParsed) / totalStok
                } else existing.hargaModalPerSatuan
            }
        }
}

private data class BahanDraft(
    val namaInput: String = "",
    val satuanInput: String = "gram",
    val jumlahStokInput: String = "",
    val totalHargaBeliInput: String = "",
    val searchQuery: String = "",
    val onlyLowStock: Boolean = false,
    val feedbackMessage: String? = null
)

class BahanViewModel(private val repository: PosRepository) : ViewModel() {

    private val draft = MutableStateFlow(BahanDraft())

    val uiState: StateFlow<BahanUiState> = combine(
        repository.allBahan,
        repository.pengaturanToko,
        draft
    ) { allBahan, pengaturanToko, d ->
        val cleanName = d.namaInput.trim()
        val matched = if (cleanName.isNotEmpty()) {
            allBahan.find { it.nama.equals(cleanName, ignoreCase = true) }
        } else null

        val suggestions = if (cleanName.isNotEmpty() && matched == null) {
            allBahan.filter { it.nama.contains(cleanName, ignoreCase = true) }.take(5)
        } else emptyList()

        val filtered = allBahan.filter { b ->
            val matchSearch = d.searchQuery.isBlank() || b.nama.contains(d.searchQuery, ignoreCase = true)
            val matchLow = !d.onlyLowStock || b.stok <= b.batasMinimum
            matchSearch && matchLow
        }

        BahanUiState(
            namaInput = d.namaInput,
            satuanInput = matched?.satuan ?: d.satuanInput,
            jumlahStokInput = d.jumlahStokInput,
            totalHargaBeliInput = d.totalHargaBeliInput,
            searchQuery = d.searchQuery,
            onlyLowStock = d.onlyLowStock,
            allBahan = allBahan,
            filteredBahan = filtered,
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

    fun onNamaChange(nama: String) {
        draft.update { it.copy(namaInput = nama) }
    }

    fun onSelectSuggestion(bahan: BahanBaku) {
        draft.update { it.copy(namaInput = bahan.nama, satuanInput = bahan.satuan) }
    }

    fun onSatuanChange(satuan: String) {
        draft.update { it.copy(satuanInput = satuan) }
    }

    fun onJumlahStokChange(value: String) {
        draft.update { it.copy(jumlahStokInput = value.filter { ch -> ch.isDigit() || ch == '.' }) }
    }

    fun onTotalHargaBeliChange(value: String) {
        draft.update { it.copy(totalHargaBeliInput = value.filter { ch -> ch.isDigit() }) }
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
        if (state.jumlahParsed <= 0.0) {
            draft.update { it.copy(feedbackMessage = "Jumlah stok harus lebih dari 0.") }
            return
        }
        if (state.totalHargaBeliInput.isBlank()) {
            draft.update { it.copy(feedbackMessage = "Masukkan total harga beli stok.") }
            return
        }

        val isRestock = state.matchedExisting != null
        viewModelScope.launch {
            try {
                repository.tambahAtauRestockBahan(
                    nama = nama,
                    satuan = state.satuanInput,
                    jumlahStok = state.jumlahParsed,
                    totalHargaBeli = state.totalHargaParsed
                )
                draft.update {
                    it.copy(
                        namaInput = "",
                        jumlahStokInput = "",
                        totalHargaBeliInput = "",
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

    fun quickRestock(bahan: BahanBaku, jumlahTambah: Double, totalHargaBeli: Double) {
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
                repository.restockBahanById(bahan.id, jumlahTambah, totalHargaBeli)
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
}
