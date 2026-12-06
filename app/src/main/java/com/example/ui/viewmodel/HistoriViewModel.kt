package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.repository.PosRepository
import com.example.util.CsvExporter
import com.example.util.CurrencyFormatter
import com.example.util.MonthlyRecapBuilder
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

enum class PeriodeFilter(val label: String) {
    HARI_INI("Hari Ini"),
    KEMARIN("Kemarin"),
    MINGGU_INI("Minggu Ini"),
    BULAN_INI("Bulan Ini"),
    BULAN_LALU("Bulan Lalu"),
    RENTANG_TANGGAL("Rentang tanggal")
}

enum class LaporanMainTab(val label: String) {
    RINGKASAN("Ringkasan"),
    PENJUALAN("Penjualan"),
    RIWAYAT("Riwayat")
}

enum class HistoriListTab(val label: String) {
    TRANSAKSI("Transaksi"),
    KAS_KECIL("Kas Kecil"),
    STOK("Stock"),
    WASTE("Waste")
}

data class ProductProfitStat(
    val menuId: Long,
    val namaMenu: String,
    val kategori: String = "",
    val qtyTerjual: Int,
    val totalPenjualan: Long,
    val totalHpp: Long,
    val laba: Long
)

data class MenuSalesRankStat(
    val menuId: Long,
    val namaMenu: String,
    val kategori: String,
    val hargaJual: Long,
    val qtyTerjual: Int,
    val totalPenjualan: Long
)

data class PeakHourStat(
    val hour: Int,
    val timeWindow: String,
    val transaksiCount: Int,
    val totalOmzet: Long
)

data class SalesTrendPoint(
    val label: String,
    val omzet: Long,
    val transaksiCount: Int
)

data class CashierPerformanceStat(
    val namaKasir: String,
    val transaksiCount: Int,
    val totalOmzet: Long,
    val avgTicket: Long,
    val voidCount: Int
)

data class FinancialSummary(
    val omzetKotor: Long = 0L,
    val omzetTunai: Long = 0L,
    val omzetQris: Long = 0L,
    val jumlahTransaksi: Int = 0,
    val jenisMenuTerjual: Int = 0,
    val hppTerpakai: Long = 0L,
    val nilaiWaste: Long = 0L,
    val totalHppGabungan: Long = 0L,
    val totalKasKecil: Long = 0L,
    val totalKasKecilCash: Long = 0L,
    val totalKasKecilQris: Long = 0L,
    val labaKotor: Long = 0L,
    val keuntunganBersih: Long = 0L,
    val arusKasBersih: Long = 0L,
    val estimasiTunaiDiLaci: Long = 0L,
    val totalNilaiStok: Long = 0L
)

data class HistoriUiState(
    val activeMainTab: LaporanMainTab = LaporanMainTab.RINGKASAN,
    val selectedPeriod: PeriodeFilter = PeriodeFilter.HARI_INI,
    val customStartMillis: Long = CurrencyFormatter.getTodayRange().first,
    val customEndMillis: Long = CurrencyFormatter.getTodayRange().second,
    val periodDisplayLabel: String = PeriodeFilter.HARI_INI.label,
    val activeListTab: HistoriListTab = HistoriListTab.TRANSAKSI,
    val summary: FinancialSummary = FinancialSummary(),
    val labaPerProduk: List<ProductProfitStat> = emptyList(),
    val penjualanMenuUrut: List<MenuSalesRankStat> = emptyList(),
    val menuPalingSeringDipesan: List<MenuSalesRankStat> = emptyList(),
    val menuPalingJarangDipesan: List<MenuSalesRankStat> = emptyList(),
    val waktuPalingRamai: List<PeakHourStat> = emptyList(),
    val salesTrend: List<SalesTrendPoint> = emptyList(),
    val cashierPerformance: List<CashierPerformanceStat> = emptyList(),
    val transaksiList: List<TransaksiWithDetails> = emptyList(),
    val pengeluaranList: List<PengeluaranKas> = emptyList(),
    val stokLogList: List<LogStok> = emptyList(),
    val wasteList: List<LogWaste> = emptyList(),
    val selectedTransaksi: TransaksiWithDetails? = null,
    val pengaturanToko: PengaturanToko = PengaturanToko(),
    val feedbackMessage: String? = null
) {
    val isKaryawanMode: Boolean
        get() = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoriViewModel(private val repository: PosRepository) : ViewModel() {

    private val activeMainTab = MutableStateFlow(LaporanMainTab.RINGKASAN)
    private val selectedPeriod = MutableStateFlow(PeriodeFilter.HARI_INI)
    private val customRange = MutableStateFlow(CurrencyFormatter.getTodayRange())
    private val refreshNonce = MutableStateFlow(0)
    private val activeListTab = MutableStateFlow(HistoriListTab.TRANSAKSI)
    private val selectedTransaksiId = MutableStateFlow<Long?>(null)
    private val feedbackMessage = MutableStateFlow<String?>(null)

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
                        activeMainTab.value = LaporanMainTab.RINGKASAN
                        selectedPeriod.value = PeriodeFilter.HARI_INI
                        customRange.value = CurrencyFormatter.getTodayRange()
                        activeListTab.value = HistoriListTab.TRANSAKSI
                        selectedTransaksiId.value = null
                        feedbackMessage.value = null
                    }
                }
        }
    }

    private val periodQuerySpec = combine(
        selectedPeriod,
        customRange,
        refreshNonce,
        repository.pengaturanToko
    ) { period, custom, _, pengaturan ->
        val effectivePeriod = if (pengaturan.activeRole == "KARYAWAN" && pengaturan.hasOwnerPin()) PeriodeFilter.HARI_INI else period
        val range = when (effectivePeriod) {
            PeriodeFilter.HARI_INI -> CurrencyFormatter.getTodayRange()
            PeriodeFilter.KEMARIN -> CurrencyFormatter.getYesterdayRange()
            PeriodeFilter.MINGGU_INI -> CurrencyFormatter.getThisWeekRange()
            PeriodeFilter.BULAN_INI -> CurrencyFormatter.getThisMonthRange()
            PeriodeFilter.BULAN_LALU -> CurrencyFormatter.getLastMonthRange()
            PeriodeFilter.RENTANG_TANGGAL -> custom
        }
        Triple(effectivePeriod, range, custom)
    }

    private val transaksiFlow = periodQuerySpec.flatMapLatest { (_, range, _) ->
        repository.getTransaksiByPeriod(range.first, range.second)
    }

    private val pengeluaranFlow = periodQuerySpec.flatMapLatest { (_, range, _) ->
        repository.getPengeluaranKasByPeriod(range.first, range.second)
    }

    private val wasteFlow = periodQuerySpec.flatMapLatest { (_, range, _) ->
        repository.getLogWasteByPeriod(range.first, range.second)
    }

    private val stokLogFlow = periodQuerySpec.flatMapLatest { (_, range, _) ->
        repository.getLogStokByPeriod(range.first, range.second)
    }

    val uiState: StateFlow<HistoriUiState> = combine(
        activeMainTab,
        periodQuerySpec,
        activeListTab,
        transaksiFlow,
        pengeluaranFlow,
        wasteFlow,
        stokLogFlow,
        repository.allBahan,
        repository.allMenuWithResep,
        selectedTransaksiId,
        feedbackMessage,
        repository.pengaturanToko
    ) { values ->
        val mainTab = values[0] as LaporanMainTab
        @Suppress("UNCHECKED_CAST")
        val spec = values[1] as Triple<PeriodeFilter, Pair<Long, Long>, Pair<Long, Long>>
        val period = spec.first
        val activeRange = spec.second
        val customPair = spec.third
        val listTab = values[2] as HistoriListTab
        @Suppress("UNCHECKED_CAST")
        val transaksiList = values[3] as List<TransaksiWithDetails>
        @Suppress("UNCHECKED_CAST")
        val pengeluaranList = values[4] as List<PengeluaranKas>
        @Suppress("UNCHECKED_CAST")
        val wasteList = values[5] as List<LogWaste>
        @Suppress("UNCHECKED_CAST")
        val stokLogList = values[6] as List<LogStok>
        @Suppress("UNCHECKED_CAST")
        val allBahan = values[7] as List<BahanBaku>
        @Suppress("UNCHECKED_CAST")
        val allMenus = values[8] as List<MenuWithResep>
        val selectedId = values[9] as Long?
        val feedback = values[10] as String?
        val pengaturanToko = values[11] as PengaturanToko

        val activeTransaksi = transaksiList.filter { !it.transaksi.isVoid }
        val omzetTunai = activeTransaksi.sumOf { it.transaksi.effectiveTunai() }
        val omzetQris = activeTransaksi.sumOf { it.transaksi.effectiveQris() }
        val omzetKotor = omzetTunai + omzetQris

        val hppTerpakai = activeTransaksi.sumOf { it.transaksi.totalHpp }
        val nilaiWaste = wasteList.sumOf { it.nilaiKerugianHpp }
        val totalHppGabungan = hppTerpakai + nilaiWaste
        val totalKasKecilCash = pengeluaranList
            .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val totalKasKecilQris = pengeluaranList
            .filter { it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val totalKasKecil = totalKasKecilCash + totalKasKecilQris
        val labaKotor = omzetKotor - hppTerpakai
        val keuntunganBersih = omzetKotor - totalHppGabungan - totalKasKecil
        val arusKasBersih = omzetKotor - totalKasKecil
        val estimasiTunai = omzetTunai - totalKasKecilCash
        val totalNilaiStok = allBahan.sumOf { (it.stok * it.hargaModalPerSatuan).roundToLong() } +
            allMenus.filter { it.menu.isProdukJadi }.sumOf { (it.menu.stokLangsung * it.menu.hppLangsung).roundToLong() }

        // Hitung Laba per Produk (dari transaksi aktif non-void)
        val menuCategoryById = allMenus.associate { it.menu.id to it.menu.kategori }
        val profitAccumulator = linkedMapOf<Long, MutableList<com.example.data.local.entity.DetailTransaksi>>()
        activeTransaksi.forEach { twd ->
            twd.details.forEach { detail ->
                profitAccumulator.getOrPut(detail.menuId) { mutableListOf() }.add(detail)
            }
        }
        val labaPerProduk = profitAccumulator.map { (menuId, details) ->
            val namaMenu = details.first().namaMenu
            val qty = details.sumOf { it.qty }
            val sales = details.sumOf { it.subtotalItem }
            val hpp = details.sumOf { it.totalHppItem }
            ProductProfitStat(
                menuId = menuId,
                namaMenu = namaMenu,
                kategori = menuCategoryById[menuId]?.ifBlank { "Umum" } ?: "Umum",
                qtyTerjual = qty,
                totalPenjualan = sales,
                totalHpp = hpp,
                laba = sales - hpp
            )
        }.sortedByDescending { it.laba }

        val soldMenuIds = profitAccumulator.keys
        val penjualanMenuUrut = allMenus.map { mwr ->
            val details = profitAccumulator[mwr.menu.id].orEmpty()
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

        // Hitung Waktu Paling Ramai
        val cal = Calendar.getInstance()
        val hourBuckets = mutableMapOf<Int, MutableList<TransaksiWithDetails>>()
        activeTransaksi.forEach { twd ->
            cal.timeInMillis = twd.transaksi.waktuTransaksi
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            hourBuckets.getOrPut(hour) { mutableListOf() }.add(twd)
        }
        val waktuPalingRamai = hourBuckets.map { (hour, list) ->
            val window = String.format(Locale.getDefault(), "%02d:00 - %02d:59", hour, hour)
            PeakHourStat(
                hour = hour,
                timeWindow = window,
                transaksiCount = list.size,
                totalOmzet = list.sumOf { it.transaksi.totalBayar }
            )
        }.sortedWith(compareByDescending<PeakHourStat> { it.transaksiCount }.thenByDescending { it.totalOmzet })
            .take(5)

        val salesTrend = buildSalesTrend(
            period = period,
            range = activeRange,
            activeTransaksi = activeTransaksi
        )

        val cashierPerformance = transaksiList
            .groupBy { it.transaksi.namaKasir.trim().ifBlank { "Pemilik" } }
            .map { (kasir, list) ->
                val validSales = list.filter { !it.transaksi.isVoid }
                val totalOmzet = validSales.sumOf { it.transaksi.totalBayar }
                val avgTicket = if (validSales.isNotEmpty()) totalOmzet / validSales.size else 0L
                CashierPerformanceStat(
                    namaKasir = kasir,
                    transaksiCount = validSales.size,
                    totalOmzet = totalOmzet,
                    avgTicket = avgTicket,
                    voidCount = list.count { it.transaksi.isVoid }
                )
            }
            .sortedWith(
                compareByDescending<CashierPerformanceStat> { it.totalOmzet }
                    .thenByDescending { it.transaksiCount }
            )

        val selectedTransaksi = transaksiList.find { it.transaksi.id == selectedId }
            ?: transaksiList.firstOrNull()

        val displayLabel = if (period == PeriodeFilter.RENTANG_TANGGAL) {
            CurrencyFormatter.formatShortDateRange(customPair.first, customPair.second)
        } else {
            period.label
        }

        val isKaryawan = pengaturanToko.activeRole == "KARYAWAN" && pengaturanToko.hasOwnerPin()
        val effectiveMainTab = if (isKaryawan) LaporanMainTab.RIWAYAT else mainTab

        HistoriUiState(
            activeMainTab = effectiveMainTab,
            selectedPeriod = period,
            customStartMillis = customPair.first,
            customEndMillis = customPair.second,
            periodDisplayLabel = displayLabel,
            activeListTab = listTab,
            summary = FinancialSummary(
                omzetKotor = omzetKotor,
                omzetTunai = omzetTunai,
                omzetQris = omzetQris,
                jumlahTransaksi = activeTransaksi.size,
                jenisMenuTerjual = soldMenuIds.size,
                hppTerpakai = hppTerpakai,
                nilaiWaste = nilaiWaste,
                totalHppGabungan = totalHppGabungan,
                totalKasKecil = totalKasKecil,
                totalKasKecilCash = totalKasKecilCash,
                totalKasKecilQris = totalKasKecilQris,
                labaKotor = labaKotor,
                keuntunganBersih = keuntunganBersih,
                arusKasBersih = arusKasBersih,
                estimasiTunaiDiLaci = estimasiTunai,
                totalNilaiStok = totalNilaiStok
            ),
            labaPerProduk = labaPerProduk,
            penjualanMenuUrut = penjualanMenuUrut,
            menuPalingSeringDipesan = menuPalingSeringDipesan,
            menuPalingJarangDipesan = menuPalingJarangDipesan,
            waktuPalingRamai = waktuPalingRamai,
            salesTrend = salesTrend,
            cashierPerformance = cashierPerformance,
            transaksiList = transaksiList,
            pengeluaranList = pengeluaranList,
            stokLogList = stokLogList,
            wasteList = wasteList,
            selectedTransaksi = selectedTransaksi,
            pengaturanToko = pengaturanToko,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoriUiState()
    )

    fun onSelectMainTab(tab: LaporanMainTab) {
        if (uiState.value.isKaryawanMode) {
            activeMainTab.value = LaporanMainTab.RIWAYAT
            return
        }
        activeMainTab.value = tab
    }

    fun onSelectPeriod(period: PeriodeFilter) {
        if (uiState.value.isKaryawanMode) {
            selectedPeriod.value = PeriodeFilter.HARI_INI
            return
        }
        selectedPeriod.value = period
    }

    fun openLaporan(tab: LaporanMainTab, period: PeriodeFilter) {
        activeMainTab.value = if (uiState.value.isKaryawanMode) LaporanMainTab.RIWAYAT else tab
        onSelectPeriod(period)
    }

    fun onSelectCustomDateRange(startMillis: Long, endMillis: Long) {
        if (uiState.value.isKaryawanMode) {
            selectedPeriod.value = PeriodeFilter.HARI_INI
            return
        }
        val startCal = Calendar.getInstance().apply {
            timeInMillis = minOf(startMillis, endMillis)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = maxOf(startMillis, endMillis)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        customRange.value = startCal.timeInMillis to endCal.timeInMillis
        selectedPeriod.value = PeriodeFilter.RENTANG_TANGGAL
    }

    fun refreshLaporan() {
        refreshNonce.value += 1
        feedbackMessage.value = "Data laporan diperbarui."
    }

    fun onSelectListTab(tab: HistoriListTab) {
        activeListTab.value = tab
    }

    fun onSelectTransaksi(transaksiId: Long) {
        selectedTransaksiId.value = transaksiId
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    suspend fun verifyOwnerPin(inputPin: String): Boolean {
        val current = repository.getPengaturanOnce()
        return current.hasOwnerPin() && current.ownerPin == inputPin
    }

    fun tambahPengeluaranKas(
        keterangan: String,
        nominal: Long,
        metodePembayaran: String = "Cash",
        authorizedOwnerPin: String? = null
    ) {
        val state = uiState.value
        if (state.isKaryawanMode) {
            val cleanPin = authorizedOwnerPin.orEmpty()
            if (!state.pengaturanToko.hasOwnerPin() || state.pengaturanToko.ownerPin != cleanPin) {
                feedbackMessage.value = "Fitur Kas Kecil di Mode Karyawan memerlukan PIN Pemilik."
                return
            }
        }
        val cleanKet = keterangan.trim()
        if (cleanKet.isBlank() || nominal <= 0L) {
            feedbackMessage.value = "Isi keterangan dan nominal pengeluaran kas kecil (> 0)."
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
            feedbackMessage.value = "Pengeluaran kas kecil '$cleanKet' ($cleanMetode) berhasil dicatat."
        }
    }

    fun voidTransaksi(
        transaksiId: Long,
        alasan: String,
        kembalikanStok: Boolean,
        authorizedOwnerPin: String? = null
    ) {
        val state = uiState.value
        if (state.isKaryawanMode) {
            val cleanPin = authorizedOwnerPin.orEmpty()
            if (!state.pengaturanToko.hasOwnerPin() || state.pengaturanToko.ownerPin != cleanPin) {
                feedbackMessage.value = "Void transaksi di Mode Karyawan memerlukan PIN Pemilik."
                return
            }
        }
        viewModelScope.launch {
            try {
                val voided = repository.voidTransaksi(
                    transaksiId = transaksiId,
                    alasan = alasan,
                    voidOleh = state.pengaturanToko.resolvedNamaPemilik(),
                    kembalikanStok = kembalikanStok
                )
                val stokNote = if (kembalikanStok) " & stok dikembalikan" else ""
                feedbackMessage.value = "Transaksi ${voided.transaksi.nomorStruk} di-VOID$stokNote."
            } catch (e: Exception) {
                feedbackMessage.value = e.message ?: "Gagal membatalkan transaksi."
            }
        }
    }

    fun hapusPengeluaranKas(pengeluaran: PengeluaranKas) {
        if (uiState.value.isKaryawanMode) {
            feedbackMessage.value = "Mode Karyawan tidak diizinkan menghapus catatan kas kecil."
            return
        }
        viewModelScope.launch {
            repository.deletePengeluaranKas(pengeluaran)
            feedbackMessage.value = "Catatan kas kecil dihapus."
        }
    }

    private fun buildSalesTrend(
        period: PeriodeFilter,
        range: Pair<Long, Long>,
        activeTransaksi: List<TransaksiWithDetails>
    ): List<SalesTrendPoint> {
        val isSingleDay = period == PeriodeFilter.HARI_INI ||
            period == PeriodeFilter.KEMARIN ||
            (range.second - range.first) <= 26L * 60L * 60L * 1000L

        val cal = Calendar.getInstance()
        return if (isSingleDay) {
            val byHour = activeTransaksi.groupBy { twd ->
                cal.timeInMillis = twd.transaksi.waktuTransaksi
                cal.get(Calendar.HOUR_OF_DAY)
            }
            val minHour = minOf(8, byHour.keys.minOrNull() ?: 8)
            val maxHour = maxOf(21, byHour.keys.maxOrNull() ?: 21)
            (minHour..maxHour).map { hour ->
                val list = byHour[hour].orEmpty()
                SalesTrendPoint(
                    label = String.format(Locale.getDefault(), "%02d", hour),
                    omzet = list.sumOf { it.transaksi.totalBayar },
                    transaksiCount = list.size
                )
            }
        } else {
            val dayFmt = java.text.SimpleDateFormat("dd/MM", Locale.getDefault())
            val keyFmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val byDay = activeTransaksi.groupBy { twd ->
                keyFmt.format(java.util.Date(twd.transaksi.waktuTransaksi))
            }
            val startCal = Calendar.getInstance().apply {
                timeInMillis = range.first
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endMillis = range.second
            val points = mutableListOf<SalesTrendPoint>()
            var guard = 0
            while (startCal.timeInMillis <= endMillis && guard < 31) {
                val key = keyFmt.format(startCal.time)
                val list = byDay[key].orEmpty()
                points.add(
                    SalesTrendPoint(
                        label = dayFmt.format(startCal.time),
                        omzet = list.sumOf { it.transaksi.totalBayar },
                        transaksiCount = list.size
                    )
                )
                startCal.add(Calendar.DAY_OF_MONTH, 1)
                guard++
            }
            points
        }
    }

    private fun targetMonthReferenceTimestamp(state: HistoriUiState): Long {
        return when (state.selectedPeriod) {
            PeriodeFilter.HARI_INI -> System.currentTimeMillis()
            PeriodeFilter.KEMARIN -> CurrencyFormatter.getYesterdayRange().first
            PeriodeFilter.MINGGU_INI -> CurrencyFormatter.getThisWeekRange().second
            PeriodeFilter.BULAN_INI -> CurrencyFormatter.getThisMonthRange().first
            PeriodeFilter.BULAN_LALU -> CurrencyFormatter.getLastMonthRange().first
            PeriodeFilter.RENTANG_TANGGAL -> state.customEndMillis
        }
    }

    private fun resolvePeriodRange(state: HistoriUiState): Pair<Long, Long> {
        return when (state.selectedPeriod) {
            PeriodeFilter.HARI_INI -> CurrencyFormatter.getTodayRange()
            PeriodeFilter.KEMARIN -> CurrencyFormatter.getYesterdayRange()
            PeriodeFilter.MINGGU_INI -> CurrencyFormatter.getThisWeekRange()
            PeriodeFilter.BULAN_INI -> CurrencyFormatter.getThisMonthRange()
            PeriodeFilter.BULAN_LALU -> CurrencyFormatter.getLastMonthRange()
            PeriodeFilter.RENTANG_TANGGAL -> state.customStartMillis to state.customEndMillis
        }
    }

    fun exportCsv(context: Context) {
        val state = uiState.value
        if (state.isKaryawanMode) {
            feedbackMessage.value = "Ekspor laporan hanya tersedia untuk Mode Pemilik."
            return
        }
        viewModelScope.launch {
            val refTs = targetMonthReferenceTimestamp(state)
            val (year, monthZeroBased, monthRange) = CurrencyFormatter.getMonthRangeForTimestamp(refTs)
            val monthTransaksi = repository.getTransaksiByPeriod(monthRange.first, monthRange.second).first()
            val monthPengeluaran = repository.getPengeluaranKasByPeriod(monthRange.first, monthRange.second).first()

            if (state.transaksiList.isEmpty() &&
                state.pengeluaranList.isEmpty() &&
                state.wasteList.isEmpty() &&
                monthTransaksi.isEmpty() &&
                monthPengeluaran.isEmpty()
            ) {
                feedbackMessage.value = "Belum ada data pada periode '${state.periodDisplayLabel}' untuk diekspor."
                return@launch
            }

            val monthlyRecap = MonthlyRecapBuilder.build(
                year = year,
                monthZeroBased = monthZeroBased,
                transaksiList = monthTransaksi,
                pengeluaranList = monthPengeluaran
            )

            val result = CsvExporter.exportAndShareReport(
                context = context,
                periodLabel = state.periodDisplayLabel,
                monthlyRecap = monthlyRecap,
                transaksiList = state.transaksiList,
                pengeluaranList = state.pengeluaranList,
                wasteList = state.wasteList
            )
            result.onSuccess {
                feedbackMessage.value = "Laporan Excel/CSV berhasil dibuat dan siap dibagikan."
            }.onFailure { e ->
                feedbackMessage.value = "Gagal mengekspor CSV: ${e.localizedMessage}"
            }
        }
    }

    fun exportPdf(context: Context) {
        val state = uiState.value
        if (state.isKaryawanMode) {
            feedbackMessage.value = "Ekspor laporan PDF hanya tersedia untuk Mode Pemilik."
            return
        }
        viewModelScope.launch {
            val refTs = targetMonthReferenceTimestamp(state)
            val (year, monthZeroBased, monthRange) = CurrencyFormatter.getMonthRangeForTimestamp(refTs)
            val monthTransaksi = repository.getTransaksiByPeriod(monthRange.first, monthRange.second).first()
            val monthPengeluaran = repository.getPengeluaranKasByPeriod(monthRange.first, monthRange.second).first()

            if (state.transaksiList.isEmpty() &&
                state.pengeluaranList.isEmpty() &&
                state.wasteList.isEmpty() &&
                monthTransaksi.isEmpty() &&
                monthPengeluaran.isEmpty()
            ) {
                feedbackMessage.value = "Belum ada data pada periode '${state.periodDisplayLabel}' untuk diekspor."
                return@launch
            }

            val monthlyRecap = MonthlyRecapBuilder.build(
                year = year,
                monthZeroBased = monthZeroBased,
                transaksiList = monthTransaksi,
                pengeluaranList = monthPengeluaran
            )

            val activeRange = resolvePeriodRange(state)
            val result = PdfReportGenerator.exportAndShareReport(
                context = context,
                pengaturan = state.pengaturanToko,
                periodLabel = PdfReportGenerator.formatPeriodRangeLabel(activeRange.first, activeRange.second),
                summary = state.summary,
                productProfits = state.labaPerProduk,
                transaksiList = state.transaksiList,
                pengeluaranList = state.pengeluaranList,
                wasteList = state.wasteList,
                monthlyRecap = monthlyRecap,
                periodRange = activeRange
            )
            result.onSuccess {
                feedbackMessage.value = "Laporan PDF berhasil dibuat dan siap dibagikan."
            }.onFailure { e ->
                feedbackMessage.value = "Gagal mengekspor PDF: ${e.localizedMessage}"
            }
        }
    }
}
