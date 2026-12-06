package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.repository.PosRepository
import com.example.ui.viewmodel.FinancialSummary
import com.example.ui.viewmodel.HistoriViewModel
import com.example.ui.viewmodel.ProductProfitStat
import com.example.util.MonthlyRecapBuilder
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfReportGeneratorTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `formatPeriodRangeLabel formats single day, same year, and cross year ranges in Indonesian`() {
        val idLocale = Locale("id", "ID")
        val cal = Calendar.getInstance(idLocale).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 30, 8, 0, 0)
        }
        val nov30 = cal.timeInMillis
        cal.set(2026, Calendar.DECEMBER, 6, 23, 59, 59)
        val dec06 = cal.timeInMillis

        assertEquals("06 Des 2026", PdfReportGenerator.formatPeriodRangeLabel(dec06, dec06))
        assertEquals("30 Nov – 06 Des 2026", PdfReportGenerator.formatPeriodRangeLabel(nov30, dec06))

        cal.set(2025, Calendar.DECEMBER, 30, 8, 0, 0)
        val dec30PrevYear = cal.timeInMillis
        cal.set(2026, Calendar.JANUARY, 5, 20, 0, 0)
        val jan05NextYear = cal.timeInMillis

        assertEquals(
            "30 Des 2025 – 05 Jan 2026",
            PdfReportGenerator.formatPeriodRangeLabel(dec30PrevYear, jan05NextYear)
        )
    }

    @Test
    fun `calculatePageCount produces multi page corporate report and names file by period range`() {
        val idLocale = Locale("id", "ID")
        val cal = Calendar.getInstance(idLocale).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 30, 0, 0, 0)
        }
        val startMillis = cal.timeInMillis
        cal.set(2026, Calendar.DECEMBER, 6, 23, 59, 59)
        val endMillis = cal.timeInMillis

        cal.set(2026, Calendar.DECEMBER, 5, 16, 7, 0)
        val dec5Millis = cal.timeInMillis
        cal.set(2026, Calendar.DECEMBER, 6, 13, 45, 0)
        val dec6Millis = cal.timeInMillis

        val transaksiList = (1..13).map { index ->
            val diskon = when (index) {
                12 -> 3_000L
                13 -> 4_000L
                else -> 0L
            }
            val subtotal = if (index == 1) 162_000L else 20_000L
            val totalBayar = subtotal - diskon
            val hpp = subtotal / 3L
            TransaksiWithDetails(
                transaksi = Transaksi(
                    id = index.toLong(),
                    nomorStruk = "KK-261205-0437$index",
                    waktuTransaksi = if (index <= 9) dec5Millis + index * 60_000L else dec6Millis + index * 60_000L,
                    subtotal = subtotal,
                    tipeDiskon = "NOMINAL",
                    nilaiDiskon = diskon,
                    diskonRupiah = diskon,
                    totalBayar = totalBayar,
                    totalHpp = hpp,
                    metodePembayaran = "Tunai",
                    uangDiterima = totalBayar,
                    kembalian = 0L,
                    namaKasir = if (index % 4 == 0) "randi" else "adiev",
                    nominalTunai = totalBayar,
                    nominalQris = 0L
                ),
                details = emptyList()
            )
        }

        val pengeluaranList = listOf(
            PengeluaranKas(
                id = 1L,
                waktu = dec6Millis - 3_600_000L,
                keterangan = "[BAHAN] es batu",
                nominal = 10_000L,
                metodePembayaran = "Cash"
            ),
            PengeluaranKas(
                id = 2L,
                waktu = dec6Millis + 7_200_000L,
                keterangan = "[GAJI] gaji nasrul",
                nominal = 100_000L,
                metodePembayaran = "Cash"
            )
        )

        val productProfits = listOf(
            ProductProfitStat(1L, "Dirawa Palm Sugar", "Umum", 15, 270_000L, 124_556L, 145_444L),
            ProductProfitStat(2L, "gacor", "Kopi", 10, 100_000L, 15_000L, 85_000L),
            ProductProfitStat(3L, "test beli 6", "Umum", 5, 50_000L, 8_682L, 41_318L),
            ProductProfitStat(4L, "Kopi Test", "Kopi", 1, 10_000L, 3_000L, 7_000L),
            ProductProfitStat(5L, "kotest", "Umum", 1, 10_000L, 200L, 9_800L)
        )

        val summary = FinancialSummary(
            omzetKotor = 434_000L,
            omzetTunai = 434_000L,
            omzetQris = 0L,
            jumlahTransaksi = 13,
            jenisMenuTerjual = 5,
            hppTerpakai = 161_958L,
            nilaiWaste = 0L,
            totalHppGabungan = 161_958L,
            totalKasKecil = 110_000L,
            totalKasKecilCash = 110_000L,
            totalKasKecilQris = 0L,
            labaKotor = 272_042L,
            keuntunganBersih = 162_042L,
            arusKasBersih = 324_000L,
            estimasiTunaiDiLaci = 324_000L
        )

        val monthlyRecap = MonthlyRecapBuilder.build(
            year = 2026,
            monthZeroBased = Calendar.DECEMBER,
            transaksiList = transaksiList,
            pengeluaranList = pengeluaranList
        )
        val pengaturan = PengaturanToko(
            namaToko = "DIRAWA",
            alamatDanTelepon = "Jl kh hasyim ashari cipondoh tangerang banten"
        )
        val periodLabel = PdfReportGenerator.formatPeriodRangeLabel(startMillis, endMillis)

        val totalPages = PdfReportGenerator.calculatePageCount(
            pengaturan = pengaturan,
            periodLabel = periodLabel,
            summary = summary,
            productProfits = productProfits,
            transaksiList = transaksiList,
            pengeluaranList = pengeluaranList,
            wasteList = emptyList(),
            monthlyRecap = monthlyRecap,
            generatedAtMillis = dec6Millis
        )
        assertTrue("Expected multi-page PDF layout (>= 3 pages), got $totalPages", totalPages >= 3)

        // Robolectric Android 16 doesn't bundle native Skia PDF creation for PdfDocument
        try {
            val pdfFile = PdfReportGenerator.generateReportPdfFile(
                context = context,
                pengaturan = pengaturan,
                periodLabel = periodLabel,
                summary = summary,
                productProfits = productProfits,
                transaksiList = transaksiList,
                pengeluaranList = pengeluaranList,
                wasteList = emptyList(),
                monthlyRecap = monthlyRecap,
                periodRange = startMillis to endMillis,
                generatedAtMillis = dec6Millis
            )
            assertEquals("Laporan_DIRAWA_2026_11_30_sd_2026_12_06.pdf", pdfFile.name)
            assertTrue(pdfFile.exists())
            val header = pdfFile.inputStream().use { input ->
                ByteArray(5).also { input.read(it) }.toString(Charsets.US_ASCII)
            }
            assertEquals("%PDF-", header)
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("closed") == true)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `HistoriViewModel populates menu kategori in labaPerProduk for PDF export`() = runBlocking {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val repo = PosRepository(
                bahanBakuDao = db.bahanBakuDao(),
                menuDao = db.menuDao(),
                transaksiDao = db.transaksiDao(),
                kategoriDao = db.kategoriDao(),
                pengaturanDao = db.pengaturanDao(),
                karyawanDao = db.karyawanDao(),
                shiftDao = db.shiftDao()
            )
            val kopi = db.bahanBakuDao().tambahAtauRestockBahan("Biji Kopi", "gram", 500.0, 50_000.0)
            val menuId = db.menuDao().saveMenuWithResep(
                menuId = null,
                nama = "Gacor Latte",
                kategori = "Kopi",
                hargaJual = 22_000L,
                komposisi = listOf(kopi.id to 20.0)
            )
            db.transaksiDao().prosesCheckout(
                items = listOf(
                    CheckoutLineRequest(
                        menuId = menuId,
                        namaMenu = "Gacor Latte",
                        hargaMenu = 22_000L,
                        addOnIds = emptyList(),
                        addOnsSummary = "",
                        hargaTambahanAddOn = 0L,
                        catatan = "",
                        qty = 2
                    )
                ),
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                metodePembayaran = "Tunai",
                uangDiterimaInput = 50_000L,
                namaPelanggan = "",
                holdOrderId = null
            )

            val factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return HistoriViewModel(repo) as T
                }
            }
            val vm = androidx.lifecycle.ViewModelProvider(store, factory)[HistoriViewModel::class.java]
            val state = withTimeout(5_000L) {
                vm.uiState.first { it.labaPerProduk.isNotEmpty() }
            }
            val stat = state.labaPerProduk.first()
            assertEquals("Gacor Latte", stat.namaMenu)
            assertEquals("Kopi", stat.kategori)
            assertEquals(2, stat.qtyTerjual)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }
}
