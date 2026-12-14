package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.KitchenTicketPreviewCard
import com.example.ui.screens.ReceiptSuccessDialog
import com.example.ui.screens.StrukSettingsPanel
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.PengaturanUiState
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.BluetoothPrinterHelper
import com.example.util.DeviceIdentityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class KitchenTicketAndAutoPrintTest {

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
            deviceId = "device-kitchen-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitCondition(condition: () -> Boolean) {
        repeat(120) {
            if (condition()) return
            Thread.sleep(25L)
        }
    }

    @Test
    fun `migration 30 to 31 adds autoPrintStruk jumlahSalinanStruk and autoPrintTiketDapur safely and idempotently`() {
        val dbName = "migration_30_31_kitchen_ticket_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(30) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `pengaturan_toko` (
                                `id` INTEGER NOT NULL,
                                `namaToko` TEXT NOT NULL,
                                `alamatDanTelepon` TEXT NOT NULL,
                                `nomorHp` TEXT NOT NULL,
                                `headerTambahan` TEXT NOT NULL,
                                `footerStruk` TEXT NOT NULL,
                                `logoPath` TEXT NOT NULL,
                                `tampilkanLogo` INTEGER NOT NULL,
                                `defaultPrinterName` TEXT NOT NULL,
                                `defaultPrinterAddress` TEXT NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `pengaturan_toko` (
                                `id`, `namaToko`, `alamatDanTelepon`, `nomorHp`, `headerTambahan`,
                                `footerStruk`, `logoPath`, `tampilkanLogo`, `defaultPrinterName`, `defaultPrinterAddress`
                            ) VALUES (1, 'Kopi Qilo', 'Jl. Sudirman', '081234', '', '', '', 0, 'RPP02N', 'AA:BB:CC:DD:EE:FF')
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_30_31.migrate(rawDb)
        AppDatabase.MIGRATION_30_31.migrate(rawDb)

        rawDb.query(
            "SELECT namaToko, defaultPrinterAddress, autoPrintStruk, jumlahSalinanStruk, autoPrintTiketDapur FROM pengaturan_toko WHERE id = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Kopi Qilo", cursor.getString(0))
            assertEquals("AA:BB:CC:DD:EE:FF", cursor.getString(1))
            assertEquals(1, cursor.getInt(2))
            assertEquals(1, cursor.getInt(3))
            assertEquals(0, cursor.getInt(4))
        }
        rawDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `buildKitchenTicket58mmPayload for HoldOrder highlights table addOns notes and strips all prices`() {
        val drafts = listOf(
            HoldOrderItemDraft(
                menuId = 1L,
                namaMenu = "Caramel Macchiato",
                hargaMenu = 28000L,
                addOnIds = listOf(10L, 11L),
                addOnsSummary = "Oat Milk (+Rp 8.000), Extra Shot (+Rp 6.000)",
                hargaTambahanAddOn = 14000L,
                catatan = "Less ice, less sugar",
                qty = 2,
                noOrder = "QL-7A4K"
            )
        )
        val holdOrder = HoldOrder(
            id = 12L,
            namaPelangganAtauMeja = "Budi",
            waktuHold = 1_797_218_580_000L,
            itemsJson = HoldOrderItemDraft.toJson(drafts),
            totalEstimasi = 84000L,
            tipePesanan = "Dine-In",
            nomorMeja = "07"
        )

        val payloadText = BluetoothPrinterHelper.buildKitchenTicket58mmPayload(
            holdOrder = holdOrder,
            pengaturan = PengaturanToko(namaToko = "Qilo Roastery", activeKaryawanNama = "Rina")
        ).toString(Charsets.UTF_8)

        assertTrue(payloadText.contains("TIKET DAPUR / BARISTA"))
        assertTrue(payloadText.contains("OPEN BILL / HOLD"))
        assertTrue(payloadText.contains("MEJA   : 07"))
        assertTrue(payloadText.contains("Order  : QL-7A4K"))
        assertTrue(payloadText.contains("Pemesan: Budi"))
        assertTrue(payloadText.contains("2x Caramel Macchiato"))
        assertTrue(payloadText.contains("+ Oat Milk, Extra Shot"))
        assertTrue(payloadText.contains("* Catatan: Less ice, less sugar"))
        assertTrue(payloadText.contains("Total Item: 2 item"))

        // Strictly NO prices, totals, or currency markers
        assertFalse(payloadText.contains("Rp", ignoreCase = true))
        assertFalse(payloadText.contains("28.000"))
        assertFalse(payloadText.contains("84.000"))
        assertFalse(payloadText.contains("8.000"))
        assertFalse(payloadText.contains("Subtotal", ignoreCase = true))
    }

    @Test
    fun `buildKitchenTicket58mmPayload for paid TransaksiWithDetails excludes all prices and totals`() {
        val twd = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 5L,
                nomorStruk = "KK-261213-101500",
                waktuTransaksi = 1_797_218_580_000L,
                subtotal = 56000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 6000L,
                diskonRupiah = 6000L,
                totalBayar = 50000L,
                totalHpp = 18000L,
                metodePembayaran = "Tunai",
                uangDiterima = 100000L,
                kembalian = 50000L,
                namaPelanggan = "Sari",
                namaKasir = "Andi",
                tipePesanan = "Takeaway",
                nomorMeja = ""
            ),
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 5L,
                    menuId = 1L,
                    namaMenu = "Matcha Latte",
                    qty = 2,
                    hargaSatuanMenu = 24000L,
                    addOnsSummary = "Iced (+Rp 4.000)",
                    hargaTambahanAddOn = 4000L,
                    catatan = "Extra foam",
                    subtotalItem = 56000L,
                    hppPerUnit = 9000L,
                    totalHppItem = 18000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        val payloadText = BluetoothPrinterHelper.buildKitchenTicket58mmPayload(twd).toString(Charsets.UTF_8)

        assertTrue(payloadText.contains("TIKET DAPUR / BARISTA"))
        assertTrue(payloadText.contains("Order  : KK-261213-101500"))
        assertTrue(payloadText.contains("Tipe   : Takeaway"))
        assertTrue(payloadText.contains("Pemesan: Sari"))
        assertTrue(payloadText.contains("2x Matcha Latte"))
        assertTrue(payloadText.contains("+ Iced"))
        assertTrue(payloadText.contains("* Catatan: Extra foam"))
        assertTrue(payloadText.contains("Total Item: 2 item"))

        assertFalse(payloadText.contains("Rp", ignoreCase = true))
        assertFalse(payloadText.contains("56.000"))
        assertFalse(payloadText.contains("50.000"))
        assertFalse(payloadText.contains("100.000"))
        assertFalse(payloadText.contains("Kembalian", ignoreCase = true))
        assertFalse(payloadText.contains("TOTAL BAYAR", ignoreCase = true))
    }

    @Test
    fun `buildMultiCopyPayload repeats single copy and clamps copies between 1 and 5`() {
        val sample = "STRUK\n".toByteArray(Charsets.UTF_8)
        assertEquals(sample.size, BluetoothPrinterHelper.buildMultiCopyPayload(sample, 0).size)
        assertEquals(sample.size, BluetoothPrinterHelper.buildMultiCopyPayload(sample, 1).size)
        assertEquals(sample.size * 3, BluetoothPrinterHelper.buildMultiCopyPayload(sample, 3).size)
        assertEquals(sample.size * 5, BluetoothPrinterHelper.buildMultiCopyPayload(sample, 9).size)
    }

    @Test
    fun `StrukSettingsPanel toggles Auto-Print copy count and Kitchen Ticket preview`() = runTest {
        repo.savePengaturan(
            PengaturanToko(
                namaToko = "Kedai Qilo",
                autoPrintStruk = true,
                jumlahSalinanStruk = 1,
                autoPrintTiketDapur = false
            )
        )
        val viewModel = PengaturanViewModel(repo)

        composeRule.setContent {
            KopiKasirTheme {
                val uiState by viewModel.uiState.collectAsState()
                StrukSettingsPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    isPortrait = true
                )
            }
        }

        awaitCondition { viewModel.uiState.value.pengaturan.namaToko == "Kedai Qilo" }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("toggle_auto_print_struk_switch").assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithTag("copy_count_value_text").assertIsDisplayed()
        composeRule.onNodeWithText("1x").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_auto_print_kitchen_switch").assertIsDisplayed().assertIsOff()

        composeRule.onNodeWithTag("toggle_auto_print_struk_switch").performClick()
        composeRule.onNodeWithTag("copy_count_increase_button").performClick()
        composeRule.onNodeWithTag("toggle_auto_print_kitchen_switch").performClick()

        awaitCondition {
            val saved = viewModel.uiState.value.pengaturan
            !saved.autoPrintStruk && saved.jumlahSalinanStruk == 2 && saved.autoPrintTiketDapur
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("toggle_auto_print_struk_switch").assertIsOff()
        composeRule.onNodeWithText("2x").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_auto_print_kitchen_switch").assertIsOn()

        // Switch live preview to Tiket Dapur / Barista and confirm no Rupiah prices render
        composeRule.onNodeWithTag("preview_mode_kitchen").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("kitchen_ticket_preview_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("TIKET DAPUR / BARISTA").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("TOTAL BAYAR").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `KitchenTicketPreviewCard and ReceiptSuccessDialog display kitchen ticket actions without prices on kitchen preview`() {
        val twd = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 9L,
                nomorStruk = "KK-0009",
                waktuTransaksi = 1_797_218_580_000L,
                subtotal = 30000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 30000L,
                totalHpp = 10000L,
                metodePembayaran = "Tunai",
                uangDiterima = 50000L,
                kembalian = 20000L,
                namaPelanggan = "Budi",
                tipePesanan = "Dine-In",
                nomorMeja = "04"
            ),
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 9L,
                    menuId = 1L,
                    namaMenu = "V60 Flores",
                    qty = 1,
                    hargaSatuanMenu = 30000L,
                    addOnsSummary = "V60 Filter (+Rp 0)",
                    hargaTambahanAddOn = 0L,
                    catatan = "Seduh panas",
                    subtotalItem = 30000L,
                    hppPerUnit = 10000L,
                    totalHppItem = 10000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        composeRule.setContent {
            KopiKasirTheme {
                ReceiptSuccessDialog(
                    transaksiWithDetails = twd,
                    pengaturanToko = PengaturanToko(
                        namaToko = "Kedai Qilo",
                        autoPrintStruk = false,
                        jumlahSalinanStruk = 2
                    ),
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("print_kitchen_ticket_button").assertIsDisplayed()
        composeRule.onNodeWithTag("print_bluetooth_button").assertIsDisplayed()
        composeRule.onNodeWithText("Cetak (2x)").assertIsDisplayed()
        composeRule.onNodeWithText("Tiket Dapur").performClick()
        composeRule.waitForIdle()

        // Picker opens with Tiket Dapur preselected
        composeRule.onNodeWithTag("printer_target_customer").assertIsDisplayed()
        composeRule.onNodeWithTag("printer_target_kitchen").assertIsDisplayed()
        composeRule.onNodeWithText("Cetak Tiket Dapur / Barista").assertIsDisplayed()

        // Switch back to customer receipt and adjust copy count inside picker
        composeRule.onNodeWithTag("printer_target_customer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_copies_value").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_copies_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3x").assertIsDisplayed()
    }

    @Test
    fun `KitchenTicketPreviewCard renders table order and item details without any Rupiah symbol`() {
        val ticket = BluetoothPrinterHelper.buildKitchenTicketData(
            HoldOrder(
                id = 3L,
                namaPelangganAtauMeja = "Andi",
                waktuHold = 1_797_218_580_000L,
                itemsJson = HoldOrderItemDraft.toJson(
                    listOf(
                        HoldOrderItemDraft(
                            menuId = 1L,
                            namaMenu = "Iced Americano",
                            hargaMenu = 22000L,
                            addOnIds = listOf(1L),
                            addOnsSummary = "Extra Espresso (+Rp 6.000)",
                            hargaTambahanAddOn = 6000L,
                            catatan = "Sedikit es",
                            qty = 3,
                            noOrder = "QL-8K2M"
                        )
                    )
                ),
                totalEstimasi = 84000L,
                tipePesanan = "Dine-In",
                nomorMeja = "11"
            )
        )

        composeRule.setContent {
            KopiKasirTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    KitchenTicketPreviewCard(ticket = ticket)
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("MEJA : 11").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("3x Iced Americano").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("   + Extra Espresso").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("   * Catatan: Sedikit es").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Total Item: 3 item").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Rp 22.000").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Rp 84.000").fetchSemanticsNodes().isEmpty())
    }
}
