package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.ReceiptPreviewCard
import com.example.ui.screens.StrukSettingsPanel
import com.example.ui.screens.buildCompactReceiptMetaLines
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.PengaturanUiState
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.CurrencyFormatter
import com.example.util.DeviceIdentityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReceiptCompactMetaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleTransaksi(
        namaPelanggan: String = "Meja 03",
        nomorMeja: String = "",
        tipePesanan: String = "Dine-In",
        namaKasir: String = "Pemilik",
        metodePembayaran: String = "Tunai"
    ): Transaksi {
        return Transaksi(
            id = 1L,
            nomorStruk = "QL-001",
            waktuTransaksi = 1_797_218_580_000L,
            subtotal = 25000L,
            tipeDiskon = "PERSEN",
            nilaiDiskon = 0L,
            diskonRupiah = 0L,
            totalBayar = 25000L,
            totalHpp = 8000L,
            metodePembayaran = metodePembayaran,
            uangDiterima = 50000L,
            kembalian = 25000L,
            namaPelanggan = namaPelanggan,
            namaKasir = namaKasir,
            tipePesanan = tipePesanan,
            nomorMeja = nomorMeja
        )
    }

    @Test
    fun `buildCompactReceiptMetaLines uses max 3 rows with customer and 2 rows without customer`() {
        val withCustomer = buildCompactReceiptMetaLines(sampleTransaksi(namaPelanggan = "Meja 03"))
        assertEquals(3, withCustomer.size)
        assertEquals("Kasir", withCustomer[0].label)
        assertEquals("Pemilik", withCustomer[0].primaryValue)
        assertTrue(withCustomer[0].suffixValue.isNotBlank())
        assertEquals("Pesanan", withCustomer[1].label)
        assertEquals("Dine-In • Tunai", withCustomer[1].primaryValue)
        assertEquals("Pelanggan", withCustomer[2].label)
        assertEquals("Meja 03", withCustomer[2].primaryValue)

        val withTableAndCustomer = buildCompactReceiptMetaLines(
            sampleTransaksi(namaPelanggan = "Budi", nomorMeja = "03")
        )
        assertEquals(3, withTableAndCustomer.size)
        assertEquals("Dine-In (Meja 03) • Tunai", withTableAndCustomer[1].primaryValue)

        val withoutCustomer = buildCompactReceiptMetaLines(sampleTransaksi(namaPelanggan = ""))
        assertEquals(2, withoutCustomer.size)
        assertTrue(withoutCustomer.size <= 3)
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-port")
    fun `ReceiptPreviewCard renders compact left-aligned metadata in at most 3 rows without wrapping`() {
        val transaksi = sampleTransaksi(namaPelanggan = "Meja 03")
        val formattedTime = CurrencyFormatter.formatDateTime(transaksi.waktuTransaksi)
        val twd = TransaksiWithDetails(
            transaksi = transaksi,
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 1L,
                    menuId = 1L,
                    namaMenu = "Americano",
                    qty = 1,
                    hargaSatuanMenu = 25000L,
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    subtotalItem = 25000L,
                    hppPerUnit = 8000L,
                    totalHppItem = 8000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        composeRule.setContent {
            KopiKasirTheme {
                ReceiptPreviewCard(
                    transaksiWithDetails = twd,
                    showIngredientsBreakdown = false,
                    pengaturanToko = PengaturanToko(namaToko = "Kedai Qilo")
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("receipt_meta_section").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_meta_row_1").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_meta_row_2").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_meta_row_3").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_meta_row_4").assertDoesNotExist()

        composeRule.onNodeWithText("Kasir").assertIsDisplayed()
        composeRule.onNodeWithText("Pemilik").assertIsDisplayed()
        composeRule.onNodeWithText(" • $formattedTime").assertIsDisplayed()
        composeRule.onNodeWithText("Pesanan").assertIsDisplayed()
        composeRule.onNodeWithText("Dine-In • Tunai").assertIsDisplayed()
        composeRule.onNodeWithText("Pelanggan").assertIsDisplayed()
        composeRule.onNodeWithText("Meja 03").assertIsDisplayed()

        // Values align cleanly to the same left column just after the colon (like thermal receipts)
        val kasirValLeft = composeRule.onNodeWithText("Pemilik").fetchSemanticsNode().boundsInRoot.left
        val pesananValLeft = composeRule.onNodeWithText("Dine-In • Tunai").fetchSemanticsNode().boundsInRoot.left
        val pelangganValLeft = composeRule.onNodeWithText("Meja 03").fetchSemanticsNode().boundsInRoot.left
        assertEquals(kasirValLeft, pesananValLeft, 1f)
        assertEquals(kasirValLeft, pelangganValLeft, 1f)

        // Every metadata row must remain a compact 1-line row
        val row1Height = composeRule.onNodeWithTag("receipt_meta_row_1").fetchSemanticsNode().size.height
        val row2Height = composeRule.onNodeWithTag("receipt_meta_row_2").fetchSemanticsNode().size.height
        val row3Height = composeRule.onNodeWithTag("receipt_meta_row_3").fetchSemanticsNode().size.height
        val sectionHeight = composeRule.onNodeWithTag("receipt_meta_section").fetchSemanticsNode().size.height
        assertEquals(row1Height + row2Height + row3Height, sectionHeight)
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-port")
    fun `ReceiptPreviewCard omits third row when namaPelanggan is blank`() {
        val twd = TransaksiWithDetails(
            transaksi = sampleTransaksi(namaPelanggan = ""),
            details = emptyList()
        )

        composeRule.setContent {
            KopiKasirTheme {
                ReceiptPreviewCard(
                    transaksiWithDetails = twd,
                    showIngredientsBreakdown = false,
                    pengaturanToko = PengaturanToko(namaToko = "Kedai Qilo")
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("receipt_meta_row_1").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_meta_row_2").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_meta_row_3").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-port")
    fun `ReceiptPreviewCard uses normal font size for TOTAL BAYAR while keeping it bold`() {
        val transaksi = sampleTransaksi(namaPelanggan = "Meja 03").copy(
            subtotal = 53000L,
            totalBayar = 53000L,
            uangDiterima = 100000L,
            kembalian = 47000L
        )
        val twd = TransaksiWithDetails(
            transaksi = transaksi,
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 1L,
                    menuId = 1L,
                    namaMenu = "Caramel Latte",
                    qty = 2,
                    hargaSatuanMenu = 26500L,
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    subtotalItem = 53000L,
                    hppPerUnit = 9000L,
                    totalHppItem = 18000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        composeRule.setContent {
            KopiKasirTheme {
                ReceiptPreviewCard(
                    transaksiWithDetails = twd,
                    showIngredientsBreakdown = false,
                    pengaturanToko = PengaturanToko(namaToko = "Kedai Qilo")
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("receipt_money_subtotal").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_money_total").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_money_received").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_money_change").assertIsDisplayed()

        composeRule.onNodeWithText("Subtotal").assertIsDisplayed()
        composeRule.onNodeWithText("TOTAL BAYAR").assertIsDisplayed()
        composeRule.onNodeWithText("Diterima (Tunai)").assertIsDisplayed()
        composeRule.onNodeWithText("Kembalian").assertIsDisplayed()

        fun layoutStyleOf(text: String): androidx.compose.ui.text.TextStyle {
            val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            composeRule.onNodeWithText(text).performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
            ) { action ->
                action(results)
            }
            assertTrue("Expected TextLayoutResult for $text", results.isNotEmpty())
            assertEquals("Expected 1 line for $text", 1, results.first().lineCount)
            return results.first().layoutInput.style
        }

        val normalMetaFontSp = layoutStyleOf("Kasir").fontSize.value
        val totalStyle = layoutStyleOf("TOTAL BAYAR")
        val subtotalFontSp = layoutStyleOf("Subtotal").fontSize.value
        val receivedFontSp = layoutStyleOf("Diterima (Tunai)").fontSize.value
        val changeFontSp = layoutStyleOf("Kembalian").fontSize.value

        assertEquals(normalMetaFontSp, subtotalFontSp, 0.01f)
        assertEquals(normalMetaFontSp, totalStyle.fontSize.value, 0.01f)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Bold, totalStyle.fontWeight)
        assertEquals(subtotalFontSp, receivedFontSp, 0.01f)
        assertEquals(subtotalFontSp, changeFontSp, 0.01f)
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-port")
    fun `ReceiptPreviewCard renders all text in solid black and menu item name in bold`() {
        val transaksi = sampleTransaksi(namaPelanggan = "Meja 03").copy(
            subtotal = 53000L,
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 3000L,
            diskonRupiah = 3000L,
            keteranganDiskon = "Promo",
            totalBayar = 50000L,
            uangDiterima = 100000L,
            kembalian = 50000L
        )
        val twd = TransaksiWithDetails(
            transaksi = transaksi,
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 1L,
                    menuId = 1L,
                    namaMenu = "Caramel Latte",
                    qty = 2,
                    hargaSatuanMenu = 24000L,
                    addOnsSummary = "Oat Milk",
                    hargaTambahanAddOn = 2500L,
                    catatan = "Less Sugar",
                    subtotalItem = 53000L,
                    hppPerUnit = 9000L,
                    totalHppItem = 18000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        composeRule.setContent {
            KopiKasirTheme(darkTheme = true) {
                ReceiptPreviewCard(
                    transaksiWithDetails = twd,
                    showIngredientsBreakdown = false,
                    pengaturanToko = PengaturanToko(
                        namaToko = "Kedai Qilo",
                        headerTambahan = "Kopi & Roti",
                        alamatDanTelepon = "Jl. Merdeka 10",
                        footerStruk = "Terima kasih!"
                    )
                )
            }
        }
        composeRule.waitForIdle()

        fun layoutStyleOf(text: String): androidx.compose.ui.text.TextStyle {
            val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            composeRule.onNodeWithText(text).performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
            ) { action ->
                action(results)
            }
            assertTrue("Expected TextLayoutResult for $text", results.isNotEmpty())
            return results.first().layoutInput.style
        }

        val expectedBlack = androidx.compose.ui.graphics.Color.Black
        val allCheckedTexts = listOf(
            "Kedai Qilo",
            "Kopi & Roti",
            "Jl. Merdeka 10",
            "Kasir",
            "Pemilik",
            "Pesanan",
            "Dine-In • Tunai",
            "Pelanggan",
            "Meja 03",
            "2x Caramel Latte",
            "  + Oat Milk",
            "  Catatan: Less Sugar",
            "Subtotal",
            "Diskon",
            "  Ket: Promo",
            "TOTAL BAYAR",
            "Diterima (Tunai)",
            "Kembalian",
            "Terima kasih!"
        )
        allCheckedTexts.forEach { text ->
            assertEquals("Expected pure black text for '$text'", expectedBlack, layoutStyleOf(text).color)
        }

        assertEquals(
            androidx.compose.ui.text.font.FontWeight.Bold,
            layoutStyleOf("2x Caramel Latte").fontWeight
        )
        assertEquals(
            androidx.compose.ui.text.font.FontFamily.SansSerif,
            layoutStyleOf("2x Caramel Latte").fontFamily
        )
    }

    private fun createPengaturanViewModel(): Pair<AppDatabase, PengaturanViewModel> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DeviceIdentityManager.initialize(context)
        SyncDeleteTombstoneStore.clearAllForTest()
        PendingSyncStore.clearAllForTest()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val repository = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao(),
            deviceId = "device-struk-test"
        )
        return db to PengaturanViewModel(repository)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun `StrukSettingsPanel displays Test Print button in portrait layout`() {
        val (db, viewModel) = createPengaturanViewModel()
        try {
            composeRule.setContent {
                KopiKasirTheme {
                    StrukSettingsPanel(
                        uiState = PengaturanUiState(pengaturan = PengaturanToko(namaToko = "Kedai Qilo")),
                        viewModel = viewModel,
                        isPortrait = true
                    )
                }
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("struk_test_print_button")
                .performScrollTo()
                .assertIsDisplayed()
            composeRule.onNodeWithText("Test Print").assertIsDisplayed()
        } finally {
            PendingSyncStore.clearAllForTest()
            SyncDeleteTombstoneStore.clearAllForTest()
            db.close()
        }
    }

    @Test
    @Config(qualifiers = "w960dp-h600dp-land")
    fun `StrukSettingsPanel displays Test Print button in landscape layout`() {
        val (db, viewModel) = createPengaturanViewModel()
        try {
            composeRule.setContent {
                KopiKasirTheme {
                    StrukSettingsPanel(
                        uiState = PengaturanUiState(pengaturan = PengaturanToko(namaToko = "Kedai Qilo")),
                        viewModel = viewModel,
                        isPortrait = false
                    )
                }
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("struk_test_print_button").assertIsDisplayed()
            composeRule.onNodeWithText("Test Print").assertIsDisplayed()
        } finally {
            PendingSyncStore.clearAllForTest()
            SyncDeleteTombstoneStore.clearAllForTest()
            db.close()
        }
    }
}
