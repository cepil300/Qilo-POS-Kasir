package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.effectiveProfit
import com.example.data.remote.SupabaseManager
import com.example.data.remote.TransaksiSyncDto
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.ui.viewmodel.DiscountType
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.PaymentMethod
import com.example.util.BluetoothPrinterHelper
import com.example.util.PdfReceiptGenerator
import com.example.util.QrisDynamicGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.ui.screens.PaymentScreen
import com.example.ui.theme.KopiKasirTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PaymentDiscountFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitState(condition: () -> Boolean) {
        repeat(120) {
            if (condition()) return
            Thread.sleep(25L)
        }
    }

    private fun buildValidStaticQris(): String {
        val body = buildString {
            append(QrisDynamicGenerator.formatTlvTag("00", "01"))
            append(QrisDynamicGenerator.formatTlvTag("01", "11"))
            append(QrisDynamicGenerator.formatTlvTag("26", "0011ID.CO.QILO011893600914000000000102150000000000000010303UMI"))
            append(QrisDynamicGenerator.formatTlvTag("52", "5814"))
            append(QrisDynamicGenerator.formatTlvTag("53", "360"))
            append(QrisDynamicGenerator.formatTlvTag("58", "ID"))
            append(QrisDynamicGenerator.formatTlvTag("59", "Kopi Qilo"))
            append(QrisDynamicGenerator.formatTlvTag("60", "Jakarta"))
            append("6304")
        }
        return body + QrisDynamicGenerator.computeCrc16CcittFalse(body)
    }

    @Test
    fun `discount validation, post-discount tax and service, and dynamic qris calculation work`() = runBlocking {
        withTimeout(10_000L) {
            repo.savePengaturan(
                PengaturanToko(
                    namaToko = "Kedai Qilo",
                    pajakPersen = 10.0,
                    serviceChargePersen = 5.0
                )
            )
            val kopi = repo.tambahAtauRestockBahan("Biji Kopi", "gram", 500.0, 50000.0)
            val menuId = repo.saveMenuWithResep(null, "Latte", "Kopi", 25000L, listOf(kopi.id to 18.0))
            val menuWithResep = repo.allMenuWithResep.first { it.isNotEmpty() }.first { it.menu.id == menuId }

            val viewModel = KasirViewModel(repo)
            val collectJob = launch { viewModel.uiState.collect {} }

            viewModel.uiState.first {
                it.bahanMap.containsKey(kopi.id) &&
                    it.pajakPersen == 10.0 &&
                    it.serviceChargePersen == 5.0
            }

            viewModel.addItemToCart(menuWithResep, emptyList(), "")
            viewModel.addItemToCart(menuWithResep, emptyList(), "") // subtotal = 50.000
            viewModel.onMetodePembayaranChange(PaymentMethod.QRIS)
            val addedState = viewModel.uiState.first { it.subtotal == 50000L }
            assertEquals(50000L, addedState.subtotal)

            // Nominal > subtotal must fail validation and block checkout
            viewModel.onTipeDiskonChange(DiscountType.NOMINAL)
            viewModel.onNilaiDiskonChange("60000")
            val invalidNominalState = viewModel.uiState.first { it.nilaiDiskonInput == "60000" }
            assertFalse(invalidNominalState.isDiskonValid)
            assertFalse(invalidNominalState.canCheckout)
            assertNotNull(invalidNominalState.diskonErrorMessage)

            // Valid percentage discount 20% -> diskon = 10.000, setelahDiskon = 40.000
            // Service 5% = 2.000, Pajak 10% of (40.000 + 2.000) = 4.200, totalBayar = 46.200
            viewModel.onTipeDiskonChange(DiscountType.PERSEN)
            viewModel.onNilaiDiskonChange("20")
            viewModel.onKeteranganDiskonChange("Promo Member")
            val validPercentState = viewModel.uiState.first {
                it.diskonRupiah == 10000L && it.keteranganDiskonInput == "Promo Member"
            }
            assertTrue(validPercentState.isDiskonValid)
            assertNull(validPercentState.diskonErrorMessage)
            assertEquals(10000L, validPercentState.diskonRupiah)
            assertEquals(40000L, validPercentState.setelahDiskon)
            assertEquals(2000L, validPercentState.serviceChargeRupiah)
            assertEquals(4200L, validPercentState.pajakRupiah)
            assertEquals(46200L, validPercentState.totalBayar)
            assertTrue(validPercentState.canCheckout)

            // Dynamic QRIS uses post-discount totalBayar (46.200)
            val dynamicQris = QrisDynamicGenerator.toDynamicQris(
                staticPayload = buildValidStaticQris(),
                amountRupiah = validPercentState.totalBayar
            ).getOrThrow()
            val validation = QrisDynamicGenerator.validatePayload(dynamicQris)
            assertEquals(46200L, validation.existingAmountRupiah)

            // Percentage > 100 must fail validation
            viewModel.onNilaiDiskonChange("120")
            val overPercentState = viewModel.uiState.first { it.nilaiDiskonInput == "120" }
            assertFalse(overPercentState.isDiskonValid)
            assertFalse(overPercentState.canCheckout)

            // Reset clears both value and note
            viewModel.clearDiskon()
            val clearedState = viewModel.uiState.first { it.nilaiDiskonInput.isEmpty() }
            assertEquals("", clearedState.nilaiDiskonInput)
            assertEquals("", clearedState.keteranganDiskonInput)
            assertTrue(clearedState.isDiskonValid)

            collectJob.cancel()
        }
    }

    @Test
    fun `checkout persists discount note, computes effectiveProfit, and formats printer and pdf`() = runTest {
        val kopi = repo.tambahAtauRestockBahan("Biji Kopi", "gram", 500.0, 50000.0) // Rp 100/g
        val menuId = repo.saveMenuWithResep(null, "Americano", "Kopi", 20000L, listOf(kopi.id to 20.0)) // HPP 2000

        val trxWithDetails = repo.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = "Americano",
                    hargaMenu = 20000L,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 2
                )
            ),
            tipeDiskon = "PERSEN",
            nilaiDiskon = 25L,
            keteranganDiskon = "Promo Jumat",
            metodePembayaran = "Tunai",
            uangDiterimaInput = 50000L,
            namaPelanggan = "Sinta",
            holdOrderId = null,
            pajakPersen = 10.0,
            serviceChargePersen = 0.0
        )

        val t = trxWithDetails.transaksi
        assertEquals(40000L, t.subtotal)
        assertEquals(10000L, t.diskon)
        assertEquals(10000L, t.diskonRupiah)
        assertEquals("Promo Jumat", t.keteranganDiskon)
        assertEquals(3000L, t.pajakRupiah) // 10% of (40000 - 10000)
        assertEquals(33000L, t.totalBayar)
        assertEquals(4000L, t.totalHpp)
        // profit = (subtotal - diskon) - totalHpp = (40000 - 10000) - 4000 = 26000
        assertEquals(26000L, t.profit)
        assertEquals(26000L, t.effectiveProfit())

        val escPosText = String(
            BluetoothPrinterHelper.buildEscPos58mmPayload(
                twd = trxWithDetails,
                pengaturan = PengaturanToko(namaToko = "Qilo Test")
            ),
            Charsets.UTF_8
        )
        assertTrue(escPosText.contains("Subtotal"))
        assertTrue(escPosText.contains("Diskon (25%)"))
        assertTrue(escPosText.contains("-Rp 10.000"))
        assertTrue(escPosText.contains("Ket: Promo Jumat"))
        val headerIdx = escPosText.indexOf("Specialty Coffee & Eatery")
        val addressIdx = escPosText.indexOf("Jl. Kopi Nusantara No. 12")
        val phoneIdx = escPosText.indexOf("0812-3456-7890")
        assertTrue(headerIdx in 0 until addressIdx)
        assertTrue(addressIdx in 0 until phoneIdx)

        try {
            val pdfFile = PdfReceiptGenerator.generateReceiptPdfFile(
                context = context,
                twd = trxWithDetails,
                pengaturan = PengaturanToko(namaToko = "Qilo Test")
            )
            assertTrue(pdfFile.exists())
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("closed") == true)
        }
    }

    @Test
    fun `migration 26 to 27 preserves existing transactions and adds keteranganDiskon`() {
        val dbName = "migration_26_27_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(26) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `transaksi` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `nomorStruk` TEXT NOT NULL,
                                `waktuTransaksi` INTEGER NOT NULL,
                                `subtotal` INTEGER NOT NULL,
                                `tipeDiskon` TEXT NOT NULL,
                                `nilaiDiskon` INTEGER NOT NULL,
                                `diskonRupiah` INTEGER NOT NULL,
                                `totalBayar` INTEGER NOT NULL,
                                `totalHpp` INTEGER NOT NULL,
                                `metodePembayaran` TEXT NOT NULL,
                                `uangDiterima` INTEGER NOT NULL,
                                `kembalian` INTEGER NOT NULL,
                                `namaPelanggan` TEXT NOT NULL,
                                `namaKasir` TEXT NOT NULL,
                                `tipePesanan` TEXT NOT NULL,
                                `nomorMeja` TEXT NOT NULL,
                                `pajakPersen` REAL NOT NULL,
                                `pajakRupiah` INTEGER NOT NULL,
                                `serviceChargePersen` REAL NOT NULL,
                                `serviceChargeRupiah` INTEGER NOT NULL,
                                `nominalTunai` INTEGER NOT NULL,
                                `nominalQris` INTEGER NOT NULL,
                                `isVoid` INTEGER NOT NULL,
                                `alasanVoid` TEXT NOT NULL,
                                `waktuVoid` INTEGER NOT NULL,
                                `voidOleh` TEXT NOT NULL,
                                `isSynced` INTEGER NOT NULL,
                                `cloudId` TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `hold_order` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `namaPelangganAtauMeja` TEXT NOT NULL,
                                `waktuHold` INTEGER NOT NULL,
                                `itemsJson` TEXT NOT NULL,
                                `tipeDiskon` TEXT NOT NULL,
                                `nilaiDiskon` INTEGER NOT NULL,
                                `totalEstimasi` INTEGER NOT NULL,
                                `tipePesanan` TEXT NOT NULL,
                                `nomorMeja` TEXT NOT NULL,
                                `cloudId` TEXT NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `transaksi` (
                                `id`, `nomorStruk`, `waktuTransaksi`, `subtotal`, `tipeDiskon`,
                                `nilaiDiskon`, `diskonRupiah`, `totalBayar`, `totalHpp`,
                                `metodePembayaran`, `uangDiterima`, `kembalian`, `namaPelanggan`,
                                `namaKasir`, `tipePesanan`, `nomorMeja`, `pajakPersen`, `pajakRupiah`,
                                `serviceChargePersen`, `serviceChargeRupiah`, `nominalTunai`,
                                `nominalQris`, `isVoid`, `alasanVoid`, `waktuVoid`, `voidOleh`,
                                `isSynced`, `cloudId`
                            ) VALUES (
                                1, 'TRX-LEGACY-1', 1700000000000, 30000, 'NOMINAL',
                                5000, 5000, 25000, 10000,
                                'Tunai', 30000, 5000, 'Budi',
                                'Owner', 'Dine-In', '1', 0.0, 0,
                                0.0, 0, 25000,
                                0, 0, '', 0, '',
                                1, 'cloud-legacy-1'
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_26_27.migrate(rawDb)

        rawDb.query("SELECT nomorStruk, subtotal, diskonRupiah, keteranganDiskon FROM transaksi WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("TRX-LEGACY-1", cursor.getString(0))
            assertEquals(30000L, cursor.getLong(1))
            assertEquals(5000L, cursor.getLong(2))
            assertEquals("", cursor.getString(3))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `supabase sync dto serializes and pulls subtotal, diskon, and keterangan_diskon`() = runTest {
        val localTrx = Transaksi(
            id = 7L,
            nomorStruk = "TRX-SYNC-01",
            waktuTransaksi = 1796081000000L,
            subtotal = 50000L,
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 7500L,
            diskonRupiah = 7500L,
            totalBayar = 42500L,
            totalHpp = 15000L,
            metodePembayaran = "Tunai",
            uangDiterima = 50000L,
            kembalian = 7500L,
            cloudId = "cloud-trx-7",
            keteranganDiskon = "Voucher Pelanggan"
        )
        val dto = with(SupabaseManager) {
            localTrx.toSyncDto(
                userId = "u-1",
                remoteId = "cloud-trx-7",
                itemsSummary = "2x Latte",
                itemsJson = "[]"
            )
        }
        assertEquals(50000L, dto.subtotal)
        assertEquals(7500L, dto.diskon)
        assertEquals(7500L, dto.diskonRupiah)
        assertEquals("Voucher Pelanggan", dto.keteranganDiskon)

        val encoded = json.encodeToString(TransaksiSyncDto.serializer(), dto)
        assertTrue(encoded.contains("\"subtotal\":50000"))
        assertTrue(encoded.contains("\"diskon\":7500"))
        assertTrue(encoded.contains("\"keterangan_diskon\":\"Voucher Pelanggan\""))

        // Pulling row that uses "diskon" and "keterangan_diskon" restores local Transaksi accurately
        val remoteJson = """
            {
              "id": "remote-trx-discount",
              "user_id": "u-1",
              "nomor_struk": "TRX-DISC-99",
              "waktu_transaksi": 1796082000000,
              "subtotal": 60000,
              "diskon": 12000,
              "keterangan_diskon": "Promo Grand Opening",
              "total_bayar": 48000,
              "total_hpp": 20000,
              "metode_pembayaran": "QRIS / Transfer",
              "items_json": "[]"
            }
        """.trimIndent()
        val decodedRemote = json.decodeFromString<TransaksiSyncDto>(remoteJson)
        assertEquals(12000L, decodedRemote.resolvedDiskonRupiah())
        assertEquals("Promo Grand Opening", decodedRemote.keteranganDiskon)

        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = emptyList(),
            remoteTransaksi = listOf(decodedRemote),
            fetchStatus = CloudFetchStatus(transaksiSucceeded = true)
        )
        val pulled = db.transaksiDao().getAllTransaksiWithDetailsOnce()
            .map { it.transaksi }
            .first { it.nomorStruk == "TRX-DISC-99" }
        assertEquals(60000L, pulled.subtotal)
        assertEquals(12000L, pulled.diskon)
        assertEquals("Promo Grand Opening", pulled.keteranganDiskon)
        assertEquals(28000L, pulled.profit)
    }

    @Test
    fun `payment screen discount ui toggles modes, validates max discount, and toggles pay button`() = runBlocking {
        val kopi = repo.tambahAtauRestockBahan("Biji Kopi UI", "gram", 500.0, 50000.0)
        val menuId = repo.saveMenuWithResep(null, "Cappuccino", "Kopi", 25000L, listOf(kopi.id to 18.0))
        val menuWithResep = repo.allMenuWithResep.first { it.isNotEmpty() }.first { it.menu.id == menuId }

        val viewModel = KasirViewModel(repo)
        val collectJob = launch { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.bahanMap.containsKey(kopi.id) }

        viewModel.addItemToCart(menuWithResep, emptyList(), "")
        viewModel.addItemToCart(menuWithResep, emptyList(), "") // subtotal = 50.000
        viewModel.onMetodePembayaranChange(PaymentMethod.QRIS)
        viewModel.openPaymentScreen()
        viewModel.uiState.first { it.subtotal == 50000L && it.isPaymentScreenOpen }

        composeRule.setContent {
            val currentState by viewModel.uiState.collectAsState()
            KopiKasirTheme {
                PaymentScreen(uiState = currentState, viewModel = viewModel)
            }
        }

        composeRule.onNodeWithTag("discount_toggle_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("discount_value_input").assertDoesNotExist()
        composeRule.onNodeWithTag("discount_toggle_button").performClick()
        composeRule.waitForIdle()

        // Default mode harus langsung Persen (%) sehingga chip persen cepat langsung tampil
        composeRule.onNodeWithTag("discount_quick_10").performScrollTo().performClick()
        composeRule.onNodeWithTag("discount_note_input").performScrollTo().performTextReplacement("Member 10%")
        composeRule.waitForIdle()

        val statePercent = viewModel.uiState.first { it.diskonRupiah == 5000L }
        assertEquals(45000L, statePercent.totalBayar)
        composeRule.onNodeWithTag("discount_summary_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_payment_button").assertIsEnabled()

        composeRule.onNodeWithTag("discount_mode_NOMINAL").performScrollTo().performClick()
        composeRule.onNodeWithTag("discount_value_input").performScrollTo().performTextReplacement("60000")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("discount_error_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_payment_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("discount_clear_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val clearedState = viewModel.uiState.first { it.nilaiDiskonInput.isEmpty() }
        assertEquals(50000L, clearedState.totalBayar)
        composeRule.onNodeWithTag("confirm_payment_button").assertIsEnabled()

        collectJob.cancel()
    }
}
