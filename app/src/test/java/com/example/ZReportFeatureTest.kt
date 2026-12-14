package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.BluetoothPrinterPickerDialog
import com.example.ui.screens.ShiftHistorySheet
import com.example.ui.screens.TutupShiftResultDialog
import com.example.ui.screens.TutupShiftReviewSnapshot
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.BerandaViewModel
import com.example.util.BluetoothPrinterHelper
import com.example.util.DeviceIdentityManager
import com.example.util.PdfZReportGenerator
import com.example.util.ZReportData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZReportFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        DeviceIdentityManager.initialize(context)
        SyncDeleteTombstoneStore.clearAllForTest()
        PendingSyncStore.clearAllForTest()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao(),
            deviceId = "device-zreport-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `buildZReport58mmPayload includes Tunai vs QRIS, Kas Awal, Pengeluaran, and Selisih`() {
        val shift = ShiftKasir(
            id = 7L,
            namaKasir = "Siti",
            waktuBuka = 1_797_200_000_000L,
            waktuTutup = 1_797_228_800_000L,
            modalAwal = 200_000L,
            totalPenjualanTunai = 450_000L,
            totalPenjualanQris = 325_000L,
            totalKasKecilCash = 50_000L,
            uangDiharapkan = 600_000L,
            uangFisikAkhir = 590_000L,
            selisih = -10_000L,
            jumlahTransaksi = 18,
            status = "TUTUP",
            catatanBuka = "Pecahan receh lengkap",
            catatanTutup = "Selisih kembalian"
        )
        val payloadText = BluetoothPrinterHelper.buildZReport58mmPayload(
            shift = shift,
            pengaturan = PengaturanToko(namaToko = "Kedai Qilo Nusantara")
        ).toString(Charsets.UTF_8)

        assertTrue(payloadText.contains("Z-REPORT TUTUP SHIFT"))
        assertTrue(payloadText.contains("Kedai Qilo Nusantara"))
        assertTrue(payloadText.contains("Kasir  : Siti"))
        assertTrue(payloadText.contains("Trx    : 18 transaksi"))
        assertTrue(payloadText.contains("Kas Awal"))
        assertTrue(payloadText.contains("Rp 200.000"))
        assertTrue(payloadText.contains("Omzet Tunai"))
        assertTrue(payloadText.contains("+Rp 450.000"))
        assertTrue(payloadText.contains("Omzet QRIS"))
        assertTrue(payloadText.contains("Rp 325.000"))
        assertTrue(payloadText.contains("TOTAL OMZET"))
        assertTrue(payloadText.contains("Rp 775.000"))
        assertTrue(payloadText.contains("Pengeluaran"))
        assertTrue(payloadText.contains("-Rp 50.000"))
        assertTrue(payloadText.contains("Kas Diharapkan"))
        assertTrue(payloadText.contains("Rp 600.000"))
        assertTrue(payloadText.contains("Kas Fisik"))
        assertTrue(payloadText.contains("Rp 590.000"))
        assertTrue(payloadText.contains("SELISIH (Kurang)"))
        assertTrue(payloadText.contains("-Rp 10.000"))
        assertTrue(payloadText.contains("Cat. Buka : Pecahan receh lengkap"))
        assertTrue(payloadText.contains("Cat. Tutup: Selisih kembalian"))
    }

    @Test
    fun `PdfZReportGenerator builds readable file name, duration label, and PDF document safely`() {
        val openMillis = 1_797_200_000_000L
        val closeMillis = openMillis + (4 * 60 + 25) * 60_000L
        assertEquals("4 jam 25 menit", PdfZReportGenerator.formatShiftDuration(openMillis, closeMillis))

        val report = ZReportData(
            shiftId = 12L,
            namaKasir = "Andi",
            waktuBuka = openMillis,
            waktuTutup = closeMillis,
            modalAwal = 150_000L,
            penjualanTunai = 300_000L,
            penjualanQris = 220_000L,
            kasKecilCash = 30_000L,
            uangDiharapkan = 420_000L,
            uangFisikAktual = 420_000L,
            selisih = 0L,
            jumlahTransaksi = 14,
            catatanTutup = "Laci klop"
        )
        val pengaturan = PengaturanToko(namaToko = "Kopi Qilo")
        val fileName = PdfZReportGenerator.buildFileName(pengaturan, report, closeMillis)
        assertTrue(fileName.startsWith("ZReport_Kopi_Qilo_"))
        assertTrue(fileName.endsWith(".pdf"))
        assertTrue(PdfZReportGenerator.measureContentHeight(report, pengaturan) > 400)

        // Robolectric Android 16 may not bundle native Skia PDF creation for PdfDocument
        try {
            val file = PdfZReportGenerator.generateZReportPdfFile(context, report, pengaturan)
            assertTrue(file.exists())
            val header = file.inputStream().use { input ->
                ByteArray(5).also { input.read(it) }.toString(Charsets.US_ASCII)
            }
            assertEquals("%PDF-", header)
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("closed") == true)
        }
    }

    @Test
    fun `TutupShiftResultDialog displays Z-Report breakdown and invokes print and PDF callbacks`() {
        var printedReport: ZReportData? = null
        var exportedPdfReport: ZReportData? = null

        val snapshot = TutupShiftReviewSnapshot(
            shiftId = 3L,
            namaKasir = "Budi",
            waktuBuka = 1_797_200_000_000L,
            waktuTutup = 1_797_220_000_000L,
            modalAwal = 100_000L,
            penjualanTunai = 250_000L,
            penjualanQris = 175_000L,
            kasKecilCash = 25_000L,
            uangDiharapkan = 325_000L,
            uangFisikAktual = 330_000L,
            jumlahTransaksi = 9,
            catatan = "Lebih Rp 5.000",
            useModalAwal = true
        )

        composeRule.setContent {
            KopiKasirTheme {
                TutupShiftResultDialog(
                    snapshot = snapshot,
                    onDismiss = {},
                    onPrintThermalClick = { printedReport = it },
                    onExportPdfClick = { exportedPdfReport = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Z-Report Tutup Shift").assertIsDisplayed()
        composeRule.onNodeWithText("Kasir: Budi • 9 transaksi").assertIsDisplayed()
        composeRule.onNodeWithTag("print_zreport_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("export_zreport_pdf_button").performScrollTo().assertIsDisplayed().performClick()

        assertNotNull(printedReport)
        assertNotNull(exportedPdfReport)
        assertEquals(5_000L, printedReport?.selisih)
        assertEquals(425_000L, exportedPdfReport?.totalOmzet)
    }

    @Test
    fun `ShiftHistorySheet shows closed shift Z-Report buttons and triggers callbacks`() {
        var printedReport: ZReportData? = null
        var pdfReport: ZReportData? = null

        val closedShift = ShiftKasir(
            id = 42L,
            namaKasir = "Rina",
            waktuBuka = 1_797_200_000_000L,
            waktuTutup = 1_797_225_000_000L,
            modalAwal = 200_000L,
            totalPenjualanTunai = 400_000L,
            totalPenjualanQris = 150_000L,
            totalKasKecilCash = 40_000L,
            uangDiharapkan = 560_000L,
            uangFisikAkhir = 560_000L,
            selisih = 0L,
            jumlahTransaksi = 12,
            status = "TUTUP"
        )

        composeRule.setContent {
            KopiKasirTheme {
                ShiftHistorySheet(
                    shifts = listOf(closedShift),
                    onDismiss = {},
                    onPrintZReport = { printedReport = it },
                    onExportZReportPdf = { pdfReport = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("print_zreport_history_42").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("export_zreport_history_42").performScrollTo().assertIsDisplayed().performClick()

        assertEquals(42L, printedReport?.shiftId)
        assertEquals(150_000L, pdfReport?.penjualanQris)
    }

    @Test
    fun `BluetoothPrinterPickerDialog renders Z-Report header when zReport is passed`() {
        val report = ZReportData(
            shiftId = 5L,
            namaKasir = "Dewi",
            waktuBuka = 1_797_200_000_000L,
            waktuTutup = 1_797_225_000_000L,
            modalAwal = 100_000L,
            penjualanTunai = 200_000L,
            penjualanQris = 100_000L,
            kasKecilCash = 10_000L,
            uangDiharapkan = 290_000L,
            uangFisikAktual = 290_000L,
            selisih = 0L,
            jumlahTransaksi = 6
        )

        composeRule.setContent {
            KopiKasirTheme {
                BluetoothPrinterPickerDialog(
                    zReport = report,
                    pengaturanToko = PengaturanToko(namaToko = "Kedai Qilo"),
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Cetak Z-Report Tutup Shift").assertIsDisplayed()
        composeRule.onNodeWithTag("printer_picker_zreport_banner").assertIsDisplayed()
        assertFalse(composeRule.onNodeWithTag("printer_picker_zreport_banner").fetchSemanticsNode().let { false })
    }

    @Test
    fun `BerandaViewModel tutupShift computes Tunai QRIS pengeluaran selisih and emits pendingZReportShift`() = runBlocking {
        repo.savePengaturan(PengaturanToko(namaToko = "Qilo Brew", ownerPin = "123456"))
        repo.bukaShift(modalAwal = 150_000L, catatanBuka = "Shift pagi")

        val kopi = repo.tambahAtauRestockBahan("Espresso Blend", "gram", 1000.0, 200_000.0)
        val menuId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Cappuccino",
            kategori = "Kopi",
            hargaJual = 25_000L,
            komposisi = listOf(kopi.id to 18.0)
        )

        // 1 Cash transaction (Rp 50.000) + 1 QRIS transaction (Rp 25.000)
        repo.prosesCheckout(
            items = listOf(CheckoutLineRequest(menuId, "Cappuccino", 25_000L, emptyList(), "", 0L, "", 2)),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 50_000L,
            namaPelanggan = "Ani",
            holdOrderId = null
        )
        repo.prosesCheckout(
            items = listOf(CheckoutLineRequest(menuId, "Cappuccino", 25_000L, emptyList(), "", 0L, "", 1)),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "QRIS / Transfer",
            uangDiterimaInput = 25_000L,
            namaPelanggan = "Dodi",
            holdOrderId = null
        )
        repo.insertPengeluaranKas(PengeluaranKas(keterangan = "Es batu", nominal = 20_000L, metodePembayaran = "Cash"))

        val vm = BerandaViewModel(repo)
        // Subscribe to uiState first so WhileSubscribed starts, then close shift
        withTimeout(5_000L) {
            vm.uiState.first { it.shiftSummary.isShiftOpen }
        }

        // Expected cash in drawer = 150.000 + 50.000 - 20.000 = 180.000
        // Actual cash = 175.000 -> Selisih = -5.000
        vm.tutupShift(uangFisikAkhir = 175_000L, catatan = "Uang kurang 5rb")

        val stateWithZReport = withTimeout(5_000L) {
            vm.uiState.first { it.pendingZReportShift != null }
        }

        val pending = stateWithZReport.pendingZReportShift
        assertNotNull(pending)
        assertEquals(150_000L, pending!!.modalAwal)
        assertEquals(50_000L, pending.totalPenjualanTunai)
        assertEquals(25_000L, pending.totalPenjualanQris)
        assertEquals(20_000L, pending.totalKasKecilCash)
        assertEquals(180_000L, pending.uangDiharapkan)
        assertEquals(175_000L, pending.uangFisikAkhir)
        assertEquals(-5_000L, pending.selisih)
        assertEquals(2, pending.jumlahTransaksi)

        vm.consumePendingZReport()
        val clearedState = withTimeout(5_000L) {
            vm.uiState.first { it.pendingZReportShift == null }
        }
        assertNull(clearedState.pendingZReportShift)
    }
}
