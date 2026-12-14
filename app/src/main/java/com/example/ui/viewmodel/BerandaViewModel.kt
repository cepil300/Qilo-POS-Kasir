package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.ShiftLiveSummary
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.data.local.entity.hasOwnerPin
import com.example.data.repository.PosRepository
import com.example.ui.components.NegativeStockWarningItem
import com.example.ui.components.buildNegativeStockWarnings
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class BerandaActivityType {
    PENJUALAN,
    PENGELUARAN,
    WASTE
}

data class BerandaActivityItem(
    val id: String,
    val type: BerandaActivityType,
    val title: String,
    val subtitle: String,
    val amount: Long,
    val isInflow: Boolean,
    val timestamp: Long,
    val isVoid: Boolean = false
)

data class BerandaUiState(
    val pengaturanToko: PengaturanToko = PengaturanToko(),
    val tanggalHariIniMillis: Long = System.currentTimeMillis(),
    val penjualanHariIni: Long = 0L,
    val omzetTunaiHariIni: Long = 0L,
    val omzetQrisHariIni: Long = 0L,
    val jumlahTransaksiHariIni: Int = 0,
    val hppTerpakaiHariIni: Long = 0L,
    val nilaiWasteHariIni: Long = 0L,
    val totalHppGabunganHariIni: Long = 0L,
    val pengeluaranHariIni: Long = 0L,
    val pengeluaranCashHariIni: Long = 0L,
    val pengeluaranQrisHariIni: Long = 0L,
    val labaKotorHariIni: Long = 0L,
    val labaBersihHariIni: Long = 0L,
    val penjualanDeltaPersen: Int? = null,
    val labaBersihDeltaPersen: Int? = null,
    val arusKasBersihHariIni: Long = 0L,
    val estimasiTunaiDiLaci: Long = 0L,
    val omzetKotorBulanIni: Long = 0L,
    val kasBulanIni: Long = 0L,
    val omzetBersihBulanIni: Long = 0L,
    val totalNilaiStok: Long = 0L,
    val totalBahan: Int = 0,
    val lowStockCount: Int = 0,
    val negativeStockWarnings: List<NegativeStockWarningItem> = emptyList(),
    val totalMenuCount: Int = 0,
    val penjualanMenuUrut: List<MenuSalesRankStat> = emptyList(),
    val menuPalingSeringDipesan: List<MenuSalesRankStat> = emptyList(),
    val menuPalingJarangDipesan: List<MenuSalesRankStat> = emptyList(),
    val shiftSummary: ShiftLiveSummary = ShiftLiveSummary(),
    val pendingZReportShift: ShiftKasir? = null,
    val aktivitasTerakhir: List<BerandaActivityItem> = emptyList(),
    val isSyncingCloud: Boolean = false,
    val feedbackMessage: String? = null
) {
    val isKaryawanMode: Boolean
        get() = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()
}

class BerandaViewModel(private val repository: PosRepository) : ViewModel() {

    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val pendingZReportShift = MutableStateFlow<ShiftKasir?>(null)
    private val todayRange = CurrencyFormatter.getTodayRange()

    val uiState: StateFlow<BerandaUiState> = combine(
        repository.pengaturanToko,
        repository.getTransaksiByPeriod(todayRange.first, todayRange.second),
        repository.getPengeluaranKasByPeriod(todayRange.first, todayRange.second),
        repository.getLogWasteByPeriod(todayRange.first, todayRange.second),
        repository.allTransaksi,
        repository.allPengeluaranKas,
        repository.allLogWaste,
        repository.allBahan,
        repository.allMenuWithResep,
        repository.activeShift,
        repository.recentClosedShifts,
        feedbackMessage,
        repository.isSyncingCloudFlow,
        pendingZReportShift
    ) { values ->
        val pengaturanToko = values[0] as PengaturanToko
        @Suppress("UNCHECKED_CAST")
        val transaksiToday = values[1] as List<TransaksiWithDetails>
        @Suppress("UNCHECKED_CAST")
        val pengeluaranToday = values[2] as List<PengeluaranKas>
        @Suppress("UNCHECKED_CAST")
        val wasteToday = values[3] as List<LogWaste>
        @Suppress("UNCHECKED_CAST")
        val allTransaksi = values[4] as List<TransaksiWithDetails>
        @Suppress("UNCHECKED_CAST")
        val allPengeluaran = values[5] as List<PengeluaranKas>
        @Suppress("UNCHECKED_CAST")
        val allWaste = values[6] as List<LogWaste>
        @Suppress("UNCHECKED_CAST")
        val allBahan = values[7] as List<com.example.data.local.entity.BahanBaku>
        @Suppress("UNCHECKED_CAST")
        val allMenu = values[8] as List<com.example.data.local.entity.MenuWithResep>
        val activeShift = values[9] as ShiftKasir?
        @Suppress("UNCHECKED_CAST")
        val closedShifts = values[10] as List<ShiftKasir>
        val feedback = values[11] as String?
        val isSyncingCloud = values[12] as Boolean
        val pendingZReport = values[13] as ShiftKasir?

        val activeTransaksiToday = transaksiToday.filter { !it.transaksi.isVoid }
        val omzetTunai = activeTransaksiToday.sumOf { it.transaksi.effectiveTunai() }
        val omzetQris = activeTransaksiToday.sumOf { it.transaksi.effectiveQris() }
        val penjualanHariIni = omzetTunai + omzetQris

        val hppTerpakai = activeTransaksiToday.sumOf { it.transaksi.totalHpp }
        val nilaiWaste = wasteToday.sumOf { it.nilaiKerugianHpp }
        val totalHppGabungan = hppTerpakai + nilaiWaste
        val pengeluaranCashHariIni = pengeluaranToday
            .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val pengeluaranQrisHariIni = pengeluaranToday
            .filter { it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val pengeluaranHariIni = pengeluaranToday.sumOf { it.nominal }

        val labaKotor = penjualanHariIni - hppTerpakai
        val labaBersih = penjualanHariIni - totalHppGabungan - pengeluaranHariIni
        val arusKasBersih = penjualanHariIni - pengeluaranHariIni
        val estimasiTunaiDiLaci = omzetTunai - pengeluaranCashHariIni

        val yesterdayRange = CurrencyFormatter.getYesterdayRange()
        val transaksiYesterday = allTransaksi.filter {
            !it.transaksi.isVoid && it.transaksi.waktuTransaksi in yesterdayRange.first..yesterdayRange.second
        }
        val pengeluaranYesterday = allPengeluaran.filter {
            it.waktu in yesterdayRange.first..yesterdayRange.second
        }
        val wasteYesterday = allWaste.filter {
            it.waktu in yesterdayRange.first..yesterdayRange.second
        }
        val penjualanKemarin = transaksiYesterday.sumOf { it.transaksi.totalBayar }
        val hppKemarin = transaksiYesterday.sumOf { it.transaksi.totalHpp } +
            wasteYesterday.sumOf { it.nilaiKerugianHpp }
        val labaBersihKemarin = penjualanKemarin - hppKemarin - pengeluaranYesterday.sumOf { it.nominal }

        val hasSalesToday = activeTransaksiToday.isNotEmpty() && penjualanHariIni > 0L
        val penjualanDeltaPersen = if (hasSalesToday && penjualanKemarin > 0L) {
            (((penjualanHariIni - penjualanKemarin).toDouble() / penjualanKemarin.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }
        val labaBersihDeltaPersen = if (hasSalesToday && labaBersihKemarin > 0L) {
            (((labaBersih - labaBersihKemarin).toDouble() / labaBersihKemarin.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }

        val monthRange = CurrencyFormatter.getThisMonthRange()
        val omzetKotorBulanIni = allTransaksi
            .filter { !it.transaksi.isVoid && it.transaksi.waktuTransaksi in monthRange.first..monthRange.second }
            .sumOf { it.transaksi.totalBayar }
        val kasBulanIni = allPengeluaran
            .filter { it.waktu in monthRange.first..monthRange.second }
            .sumOf { it.nominal }
        val omzetBersihBulanIni = omzetKotorBulanIni - kasBulanIni

        val totalNilaiStok = allBahan.sumOf { (it.stok * it.hargaModalPerSatuan).roundToLong() } +
            allMenu.filter { it.menu.isProdukJadi }.sumOf { (it.menu.stokLangsung * it.menu.hppLangsung).roundToLong() }
        val lowStockCount = allBahan.count { it.stok <= it.batasMinimum + 1e-6 } +
            allMenu.count { it.menu.isProdukJadi && it.menu.stokLangsung <= it.menu.stokMinimumLangsung + 1e-6 }
        val negativeStockWarnings = buildNegativeStockWarnings(
            bahanList = allBahan,
            menuList = allMenu.map { it.menu }
        )

        val shiftSummary = repository.computeShiftLiveSummary(
            activeShift = activeShift,
            closedShifts = closedShifts,
            allTransaksi = allTransaksi,
            allPengeluaran = allPengeluaran
        )

        val recentSales = allTransaksi.take(5).map { tw ->
            val firstMenu = tw.details.firstOrNull()?.namaMenu ?: "Pesanan"
            val extraCount = (tw.details.size - 1).coerceAtLeast(0)
            val summaryDesc = if (extraCount > 0) {
                "$firstMenu +$extraCount item (${tw.transaksi.metodePembayaran})"
            } else {
                "$firstMenu (${tw.transaksi.metodePembayaran})"
            }
            BerandaActivityItem(
                id = "sale_${tw.transaksi.id}",
                type = BerandaActivityType.PENJUALAN,
                title = if (tw.transaksi.isVoid) "VOID ${tw.transaksi.nomorStruk}" else "Penjualan ${tw.transaksi.nomorStruk}",
                subtitle = if (tw.transaksi.isVoid) "Dibatalkan • $summaryDesc" else summaryDesc,
                amount = tw.transaksi.totalBayar,
                isInflow = true,
                timestamp = tw.transaksi.waktuTransaksi,
                isVoid = tw.transaksi.isVoid
            )
        }

        val recentExpenses = allPengeluaran.take(5).map { exp ->
            BerandaActivityItem(
                id = "exp_${exp.id}",
                type = BerandaActivityType.PENGELUARAN,
                title = "Pengeluaran",
                subtitle = "${exp.keterangan} (${exp.metodePembayaran})",
                amount = exp.nominal,
                isInflow = false,
                timestamp = exp.waktu
            )
        }

        val recentWaste = allWaste.take(5).map { w ->
            BerandaActivityItem(
                id = "waste_${w.id}",
                type = BerandaActivityType.WASTE,
                title = "Waste Bahan",
                subtitle = "${w.namaBahan} (${CurrencyFormatter.formatStok(w.jumlahRusak, w.satuan)})",
                amount = w.nilaiKerugianHpp,
                isInflow = false,
                timestamp = w.waktu
            )
        }

        val aktivitasTerakhir = (recentSales + recentExpenses + recentWaste)
            .sortedByDescending { it.timestamp }
            .take(5)

        val menuDetailMap = linkedMapOf<Long, MutableList<com.example.data.local.entity.DetailTransaksi>>()
        activeTransaksiToday.forEach { twd ->
            twd.details.forEach { detail ->
                menuDetailMap.getOrPut(detail.menuId) { mutableListOf() }.add(detail)
            }
        }
        val penjualanMenuUrut = allMenu.map { mwr ->
            val details = menuDetailMap[mwr.menu.id].orEmpty()
            MenuSalesRankStat(
                menuId = mwr.menu.id,
                namaMenu = mwr.menu.nama,
                kategori = mwr.menu.kategori,
                hargaJual = mwr.menu.hargaJual,
                qtyTerjual = details.sumOf { it.qty },
                totalPenjualan = details.sumOf { it.subtotalItem }
            )
        }.sortedWith(
            compareByDescending<MenuSalesRankStat> { it.qtyTerjual }
                .thenByDescending { it.totalPenjualan }
                .thenBy { it.namaMenu.lowercase(Locale.getDefault()) }
        )
        val menuPalingSeringDipesan = penjualanMenuUrut.take(3)
        val menuPalingJarangDipesan = penjualanMenuUrut
            .sortedWith(
                compareBy<MenuSalesRankStat> { it.qtyTerjual }
                    .thenBy { it.totalPenjualan }
                    .thenBy { it.namaMenu.lowercase(Locale.getDefault()) }
            )
            .take(3)

        BerandaUiState(
            pengaturanToko = pengaturanToko,
            tanggalHariIniMillis = System.currentTimeMillis(),
            penjualanHariIni = penjualanHariIni,
            omzetTunaiHariIni = omzetTunai,
            omzetQrisHariIni = omzetQris,
            jumlahTransaksiHariIni = activeTransaksiToday.size,
            hppTerpakaiHariIni = hppTerpakai,
            nilaiWasteHariIni = nilaiWaste,
            totalHppGabunganHariIni = totalHppGabungan,
            pengeluaranHariIni = pengeluaranHariIni,
            pengeluaranCashHariIni = pengeluaranCashHariIni,
            pengeluaranQrisHariIni = pengeluaranQrisHariIni,
            labaKotorHariIni = labaKotor,
            labaBersihHariIni = labaBersih,
            penjualanDeltaPersen = penjualanDeltaPersen,
            labaBersihDeltaPersen = labaBersihDeltaPersen,
            arusKasBersihHariIni = arusKasBersih,
            estimasiTunaiDiLaci = estimasiTunaiDiLaci,
            omzetKotorBulanIni = omzetKotorBulanIni,
            kasBulanIni = kasBulanIni,
            omzetBersihBulanIni = omzetBersihBulanIni,
            totalNilaiStok = totalNilaiStok,
            totalBahan = allBahan.size,
            lowStockCount = lowStockCount,
            negativeStockWarnings = negativeStockWarnings,
            totalMenuCount = allMenu.size,
            penjualanMenuUrut = penjualanMenuUrut,
            menuPalingSeringDipesan = menuPalingSeringDipesan,
            menuPalingJarangDipesan = menuPalingJarangDipesan,
            shiftSummary = shiftSummary,
            pendingZReportShift = pendingZReport,
            aktivitasTerakhir = aktivitasTerakhir,
            isSyncingCloud = isSyncingCloud,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BerandaUiState()
    )

    fun bukaShift(modalAwal: Long, catatan: String = "") {
        viewModelScope.launch {
            try {
                val shift = repository.bukaShift(modalAwal, catatan)
                feedbackMessage.value = if (shift.modalAwal > 0L) {
                    "Shift kasir (${shift.namaKasir}) dibuka dengan modal ${CurrencyFormatter.formatRupiah(shift.modalAwal)}."
                } else {
                    "Shift kasir (${shift.namaKasir}) dibuka tanpa uang modal awal."
                }
            } catch (e: Exception) {
                feedbackMessage.value = e.message ?: "Gagal membuka shift kasir."
            }
        }
    }

    fun tutupShift(uangFisikAkhir: Long, catatan: String = "") {
        viewModelScope.launch {
            try {
                val closed = repository.tutupShift(uangFisikAkhir, catatan)
                pendingZReportShift.value = closed
                val selisihText = when {
                    closed.selisih == 0L -> "Klop (Rp 0)"
                    closed.selisih > 0L -> "+${CurrencyFormatter.formatRupiah(closed.selisih)}"
                    else -> "-${CurrencyFormatter.formatRupiah(-closed.selisih)}"
                }
                feedbackMessage.value = "Shift ditutup (${closed.jumlahTransaksi} transaksi). Selisih laci: $selisihText."
            } catch (e: Exception) {
                feedbackMessage.value = e.message ?: "Gagal menutup shift kasir."
            }
        }
    }

    fun consumePendingZReport() {
        pendingZReportShift.value = null
    }

    fun tambahPengeluaranKas(
        keterangan: String,
        nominal: Long,
        metodePembayaran: String = "Cash"
    ) {
        val cleanKet = keterangan.trim()
        if (cleanKet.isBlank() || nominal <= 0L) {
            feedbackMessage.value = "Isi keterangan dan nominal pengeluaran (> 0)."
            return
        }
        val cleanMetode = if (metodePembayaran.equals("QRIS", ignoreCase = true)) "QRIS" else "Cash"
        viewModelScope.launch {
            repository.insertPengeluaranKas(
                PengeluaranKas(
                    keterangan = cleanKet,
                    nominal = nominal,
                    metodePembayaran = cleanMetode
                )
            )
            feedbackMessage.value = "Pengeluaran '$cleanKet' ($cleanMetode) berhasil dicatat."
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }
}
