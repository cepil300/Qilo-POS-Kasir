package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.PembayaranPajakPanel
import com.example.ui.screens.ReceiptPreviewCard
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.PaymentMethod
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.BluetoothPrinterHelper
import com.example.util.CashRoundingHelper
import com.example.util.CashRoundingMode
import com.example.util.DeviceIdentityManager
import com.example.util.PdfReceiptGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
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
class CashRoundingFeatureTest {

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
            deviceId = "device-cash-rounding-test"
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
    fun `migration 32 to 33 adds cash rounding columns idempotently`() {
        val dbName = "migration_32_33_cash_rounding_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(32) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `pengaturan_toko` (
                                `id` INTEGER NOT NULL,
                                `namaToko` TEXT NOT NULL,
                                `serviceChargePersen` REAL NOT NULL DEFAULT 0.0,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `pengaturan_toko` (`id`, `namaToko`, `serviceChargePersen`)
                            VALUES (1, 'Kopi Qilo', 5.0)
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `transaksi` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `nomorStruk` TEXT NOT NULL,
                                `totalBayar` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `transaksi` (`nomorStruk`, `totalBayar`)
                            VALUES ('QL-0001', 25000)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_32_33.migrate(rawDb)
        AppDatabase.MIGRATION_32_33.migrate(rawDb)

        rawDb.query(
            "SELECT cashRoundingStep, cashRoundingMode FROM pengaturan_toko WHERE id = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
            assertEquals("NEAREST", cursor.getString(1))
        }

        rawDb.query(
            "SELECT pembulatanRupiah FROM transaksi WHERE nomorStruk = 'QL-0001'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0L, cursor.getLong(0))
        }

        rawDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `cash rounding helper handles steps, modes, and skips non-cash methods`() {
        // Off
        val off = CashRoundingHelper.calculate(23_450L, "Tunai", CashRoundingHelper.STEP_OFF, CashRoundingMode.NEAREST.code)
        assertEquals(23_450L, off.roundedTotal)
        assertEquals(0L, off.pembulatanRupiah)

        // Rp 100
        val near100Down = CashRoundingHelper.calculate(23_440L, "Tunai", CashRoundingHelper.STEP_100, CashRoundingMode.NEAREST.code)
        assertEquals(23_400L, near100Down.roundedTotal)
        assertEquals(-40L, near100Down.pembulatanRupiah)

        val near100Up = CashRoundingHelper.calculate(23_450L, "Tunai", CashRoundingHelper.STEP_100, CashRoundingMode.NEAREST.code)
        assertEquals(23_500L, near100Up.roundedTotal)
        assertEquals(50L, near100Up.pembulatanRupiah)

        // Rp 500
        val near500Down = CashRoundingHelper.calculate(23_150L, "Tunai", CashRoundingHelper.STEP_500, CashRoundingMode.NEAREST.code)
        assertEquals(23_000L, near500Down.roundedTotal)
        assertEquals(-150L, near500Down.pembulatanRupiah)

        val down500 = CashRoundingHelper.calculate(23_450L, "Tunai", CashRoundingHelper.STEP_500, CashRoundingMode.DOWN.code)
        assertEquals(23_000L, down500.roundedTotal)
        assertEquals(-450L, down500.pembulatanRupiah)

        val up500 = CashRoundingHelper.calculate(23_050L, "Tunai", CashRoundingHelper.STEP_500, CashRoundingMode.UP.code)
        assertEquals(23_500L, up500.roundedTotal)
        assertEquals(450L, up500.pembulatanRupiah)

        // Non-cash must never round
        val qris = CashRoundingHelper.calculate(23_450L, "QRIS", CashRoundingHelper.STEP_500, CashRoundingMode.UP.code)
        assertEquals(23_450L, qris.roundedTotal)
        assertEquals(0L, qris.pembulatanRupiah)

        val split = CashRoundingHelper.calculate(23_450L, "Tunai + QRIS", CashRoundingHelper.STEP_500, CashRoundingMode.UP.code)
        assertEquals(23_450L, split.roundedTotal)
        assertEquals(0L, split.pembulatanRupiah)
    }

    @Test
    fun `checkout applies cash rounding only to Tunai and keeps shift balance accurate`() = runBlocking {
        withTimeout(10_000L) {
            repo.savePengaturan(
                PengaturanToko(
                    namaToko = "Kedai Qilo",
                    cashRoundingStep = CashRoundingHelper.STEP_500,
                    cashRoundingMode = CashRoundingMode.NEAREST.code
                )
            )
            val kopi = repo.tambahAtauRestockBahan("Biji Kopi", "gram", 500.0, 50_000.0)
            val menuId = repo.saveMenuWithResep(null, "Kopi Susu", "Kopi", 23_450L, listOf(kopi.id to 18.0))
            val menuWithResep = repo.allMenuWithResep.first { it.isNotEmpty() }.first { it.menu.id == menuId }

            repo.bukaShift(modalAwal = 100_000L)

            val viewModel = KasirViewModel(repo)
            val collectJob = launch { viewModel.uiState.collect {} }

            viewModel.uiState.first {
                it.bahanMap.containsKey(kopi.id) &&
                    it.cashRoundingStep == 500 &&
                    it.cashRoundingMode == CashRoundingMode.NEAREST
            }

            viewModel.addItemToCart(menuWithResep, emptyList(), "")
            viewModel.onMetodePembayaranChange(PaymentMethod.QRIS)
            val qrisState = viewModel.uiState.first {
                it.metodePembayaran == PaymentMethod.QRIS && it.subtotal == 23_450L
            }
            assertEquals(23_450L, qrisState.totalSebelumPembulatan)
            assertEquals(0L, qrisState.pembulatanRupiah)
            assertEquals(23_450L, qrisState.totalBayar)

            viewModel.onMetodePembayaranChange(PaymentMethod.SPLIT)
            val splitState = viewModel.uiState.first { it.metodePembayaran == PaymentMethod.SPLIT }
            assertEquals(0L, splitState.pembulatanRupiah)
            assertEquals(23_450L, splitState.totalBayar)

            viewModel.onMetodePembayaranChange(PaymentMethod.TUNAI)
            viewModel.onUangDiterimaChange("25000")
            val tunaiState = viewModel.uiState.first {
                it.metodePembayaran == PaymentMethod.TUNAI &&
                    it.totalBayar == 23_500L &&
                    it.uangDiterimaParsed == 25_000L
            }
            assertEquals(23_450L, tunaiState.totalSebelumPembulatan)
            assertEquals(50L, tunaiState.pembulatanRupiah)
            assertEquals(1_500L, tunaiState.kembalian)
            assertTrue(tunaiState.canCheckout)

            viewModel.checkout()
            val doneState = viewModel.uiState.first { it.lastCompletedTransaksi != null }
            val tx = doneState.lastCompletedTransaksi!!.transaksi
            assertEquals(23_450L, tx.subtotal)
            assertEquals(50L, tx.pembulatanRupiah)
            assertEquals(23_500L, tx.totalBayar)
            assertEquals(25_000L, tx.uangDiterima)
            assertEquals(1_500L, tx.kembalian)

            val activeShift = repo.activeShift.first { it != null && it.totalPenjualanTunai == 23_500L }!!
            assertEquals(23_500L, activeShift.totalPenjualanTunai)

            collectJob.cancel()
        }
    }

    @Test
    fun `pengaturan payment panel updates rounding step and mode with live simulation`() {
        runBlocking {
            repo.savePengaturan(PengaturanToko(namaToko = "Kedai Qilo"))
        }
        val viewModel = PengaturanViewModel(repo)

        composeRule.setContent {
            KopiKasirTheme {
                val state by viewModel.uiState.collectAsState()
                PembayaranPajakPanel(
                    uiState = state,
                    viewModel = viewModel,
                    isPortrait = true
                )
            }
        }

        composeRule.onNodeWithTag("rounding_step_500").performScrollTo().performClick()
        composeRule.waitForIdle()
        awaitCondition { viewModel.uiState.value.pengaturan.cashRoundingStep == 500 }

        composeRule.onNodeWithTag("rounding_mode_DOWN").performScrollTo().performClick()
        composeRule.waitForIdle()
        awaitCondition { viewModel.uiState.value.pengaturan.cashRoundingMode == "DOWN" }

        composeRule.onNodeWithTag("rounding_simulation_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Rp 23.000 (-Rp 450)").assertIsDisplayed()

        val saved = runBlocking { repo.pengaturanToko.first() }
        assertEquals(500, saved.cashRoundingStep)
        assertEquals("DOWN", saved.cashRoundingMode)
    }

    @Test
    fun `payment screen, receipt preview, thermal payload, and pdf show cash rounding`() {
        runBlocking {
            repo.savePengaturan(
                PengaturanToko(
                    namaToko = "Kedai Qilo",
                    cashRoundingStep = 100,
                    cashRoundingMode = CashRoundingMode.NEAREST.code
                )
            )
            val kopi = repo.tambahAtauRestockBahan("Biji Kopi", "gram", 500.0, 50_000.0)
            val menuId = repo.saveMenuWithResep(null, "Matcha Latte", "Non-Kopi", 23_440L, listOf(kopi.id to 10.0))
            val menuWithResep = repo.allMenuWithResep.first { it.isNotEmpty() }.first { it.menu.id == menuId }

            val viewModel = KasirViewModel(repo)
            val collectJob = launch { viewModel.uiState.collect {} }
            viewModel.uiState.first { it.cashRoundingStep == 100 && it.bahanMap.containsKey(kopi.id) }
            viewModel.addItemToCart(menuWithResep, emptyList(), "")
            viewModel.onMetodePembayaranChange(PaymentMethod.TUNAI)
            viewModel.uiState.first { it.totalBayar == 23_400L }

            composeRule.setContent {
                KopiKasirTheme {
                    val state by viewModel.uiState.collectAsState()
                    PaymentScreen(uiState = state, viewModel = viewModel)
                }
            }

            composeRule.onNodeWithTag("payment_cash_rounding_info").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("-Rp 40").assertIsDisplayed()
            collectJob.cancel()
        }

        val txWithDetails = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 1L,
                nomorStruk = "QL-0088",
                waktuTransaksi = 1_710_000_000_000L,
                subtotal = 23_450L,
                tipeDiskon = "PERSEN",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                pembulatanRupiah = 50L,
                totalBayar = 23_500L,
                totalHpp = 8_000L,
                uangDiterima = 25_000L,
                kembalian = 1_500L,
                metodePembayaran = "Tunai"
            ),
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 1L,
                    menuId = 1L,
                    namaMenu = "Matcha Latte",
                    qty = 1,
                    hargaSatuanMenu = 23_450L,
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    subtotalItem = 23_450L,
                    hppPerUnit = 8_000L,
                    totalHppItem = 8_000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        val payload = BluetoothPrinterHelper.buildEscPos58mmPayload(
            txWithDetails,
            PengaturanToko(namaToko = "Kedai Qilo")
        ).toString(Charsets.UTF_8)
        assertTrue(payload.contains("Pembulatan"))
        assertTrue(payload.contains("+Rp 50"))

        // Robolectric Android 16 tidak menyertakan native Skia PDF creation untuk PdfDocument
        try {
            val pdfFile = PdfReceiptGenerator.generateReceiptPdfFile(
                context,
                txWithDetails,
                PengaturanToko(namaToko = "Kedai Qilo")
            )
            assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
            pdfFile.delete()
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("closed") == true)
        }
    }

    @Test
    fun `receipt preview card renders pembulatan tunai row when non-zero`() {
        val txWithDetails = TransaksiWithDetails(
            transaksi = Transaksi(
                id = 2L,
                nomorStruk = "QL-0089",
                waktuTransaksi = 1_710_000_000_000L,
                subtotal = 23_450L,
                tipeDiskon = "PERSEN",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                pembulatanRupiah = 50L,
                totalBayar = 23_500L,
                totalHpp = 8_000L,
                uangDiterima = 25_000L,
                kembalian = 1_500L,
                metodePembayaran = "Tunai"
            ),
            details = listOf(
                DetailTransaksi(
                    id = 1L,
                    transaksiId = 2L,
                    menuId = 1L,
                    namaMenu = "Kopi Susu",
                    qty = 1,
                    hargaSatuanMenu = 23_450L,
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    subtotalItem = 23_450L,
                    hppPerUnit = 8_000L,
                    totalHppItem = 8_000L,
                    rincianPotongBahan = "[]"
                )
            )
        )

        composeRule.setContent {
            KopiKasirTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ReceiptPreviewCard(
                        transaksiWithDetails = txWithDetails,
                        showIngredientsBreakdown = false,
                        pengaturanToko = PengaturanToko(namaToko = "Kedai Qilo")
                    )
                }
            }
        }

        composeRule.onNodeWithTag("receipt_money_pembulatan").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pembulatan Tunai").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("+Rp 50").performScrollTo().assertIsDisplayed()
    }
}
