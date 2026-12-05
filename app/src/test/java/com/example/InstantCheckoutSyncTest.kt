package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.KasirScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.PaymentMethod
import com.example.util.DeviceIdentityManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InstantCheckoutSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: PosRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DeviceIdentityManager.initialize(context)
        SyncDeleteTombstoneStore.clearAllForTest()
        PendingSyncStore.clearAllForTest()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao(),
            deviceId = "device-instant-checkout-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
    }

    @Test
    fun `confirm payment responds instantly without waiting for slow cloud push and syncs in background`() {
        val now = 1_799_100_000_000L
        val menuId = runBlocking {
            repository.savePengaturan(
                PengaturanToko(
                    id = 1,
                    userId = "user-instant-ui",
                    userEmail = "kasir@qilo.id",
                    namaToko = "Qilo Test",
                    autoSyncEnabled = true
                )
            )
            repository.bukaShift(modalAwal = 50_000L)

            db.menuDao().insertMenu(
                Menu(
                    nama = "Kopi Susu Botol",
                    kategori = "Minuman",
                    hargaJual = 18_000L,
                    isActive = true,
                    isProdukJadi = true,
                    stokLangsung = 10.0,
                    stokMinimumLangsung = 2.0,
                    hppLangsung = 8_000L,
                    updatedAt = now
                )
            )
        }

        val pushStarted = AtomicInteger(0)
        val pushFinished = AtomicInteger(0)
        repository.checkoutPushOverrideForTest = { _, twd, _, _, _, _ ->
            pushStarted.incrementAndGet()
            delay(3_500L)
            repository.markTransaksiSynced(listOf(twd.transaksi.id))
            pushFinished.incrementAndGet()
            Result.success(Unit)
        }
        repository.shiftPushOverrideForTest = { _, _ -> Result.success(Unit) }

        val viewModel = KasirViewModel(repository)

        composeRule.setContent {
            KopiKasirTheme {
                KasirScreen(viewModel = viewModel)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("menu_card_$menuId").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        composeRule.onNodeWithTag("menu_card_$menuId").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.cartItems.isNotEmpty()
        }

        composeRule.runOnIdle {
            viewModel.openPaymentScreen()
            viewModel.onMetodePembayaranChange(PaymentMethod.TUNAI)
            viewModel.setQuickCash(20_000L)
        }

        composeRule.waitUntil(timeoutMillis = 3_000) {
            runCatching {
                composeRule.onNodeWithTag("confirm_payment_button").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        val clickStartMs = System.currentTimeMillis()
        composeRule.onNodeWithTag("confirm_payment_button").performClick()

        // Receipt dialog must appear immediately, well before the 3,500ms simulated network delay finishes
        composeRule.waitUntil(timeoutMillis = 1_500) {
            runCatching {
                composeRule.onNodeWithText("Pembayaran Berhasil!").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        val elapsedMs = System.currentTimeMillis() - clickStartMs
        assertTrue(
            "Payment confirmation UI took ${elapsedMs}ms (should be instant < 1500ms despite 3500ms cloud delay)",
            elapsedMs < 1_500L
        )
        assertEquals(0, pushFinished.get())

        val uiAfter = viewModel.uiState.value
        assertFalse(uiAfter.isPaymentScreenOpen)
        assertFalse(uiAfter.isProcessingCheckout)
        assertTrue(uiAfter.cartItems.isEmpty())
        assertNotNull(uiAfter.lastCompletedTransaksi)

        runBlocking {
            // Stock and shift totals must already be committed atomically in Room
            val updatedMenu = db.menuDao().getMenuById(menuId)!!
            assertEquals(9.0, updatedMenu.stokLangsung, 1e-6)
            val activeShift = db.shiftDao().getActiveShiftOnce("device-instant-checkout-test")!!
            assertEquals(18_000L, activeShift.totalPenjualanTunai)
            assertEquals(68_000L, activeShift.uangDiharapkan)
            assertEquals(1, activeShift.jumlahTransaksi)

            // Await background cloud sync and verify isSynced becomes true without blocking UI earlier
            repository.awaitBackgroundSyncForTest()
            assertEquals(1, pushStarted.get())
            assertEquals(1, pushFinished.get())
            val syncedTx = db.transaksiDao().getTransaksiWithDetailsById(uiAfter.lastCompletedTransaksi!!.transaksi.id)!!
            assertTrue(syncedTx.transaksi.isSynced)
        }
    }

    @Test
    fun `double clicking checkout only commits a single transaction`() {
        val now = 1_799_200_000_000L
        val menuId = runBlocking {
            repository.savePengaturan(
                PengaturanToko(
                    id = 1,
                    userId = "user-double-click",
                    autoSyncEnabled = true
                )
            )
            db.menuDao().insertMenu(
                Menu(
                    nama = "Matcha Latte Bottle",
                    kategori = "Minuman",
                    hargaJual = 22_000L,
                    isActive = true,
                    isProdukJadi = true,
                    stokLangsung = 10.0,
                    stokMinimumLangsung = 1.0,
                    hppLangsung = 10_000L,
                    updatedAt = now
                )
            )
        }
        repository.checkoutPushOverrideForTest = { _, twd, _, _, _, _ ->
            repository.markTransaksiSynced(listOf(twd.transaksi.id))
            Result.success(Unit)
        }

        val viewModel = KasirViewModel(repository)
        composeRule.setContent {
            KopiKasirTheme {
                KasirScreen(viewModel = viewModel)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.uiState.value.menuCards.isNotEmpty()
        }
        val menuWithResep = viewModel.uiState.value.menuCards.first { it.menuWithResep.menu.id == menuId }.menuWithResep

        composeRule.runOnIdle {
            viewModel.addItemToCart(menuWithResep, emptyList(), "")
            viewModel.openPaymentScreen()
            viewModel.onMetodePembayaranChange(PaymentMethod.TUNAI)
            viewModel.setQuickCash(22_000L)
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.canCheckout
        }

        composeRule.runOnIdle {
            viewModel.checkout()
            viewModel.checkout()
        }

        composeRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.lastCompletedTransaksi != null && !viewModel.uiState.value.isProcessingCheckout
        }

        runBlocking {
            repository.awaitBackgroundSyncForTest()
            assertEquals(1, db.transaksiDao().getAllTransaksiWithDetailsOnce().size)
            assertEquals(9.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        }
    }

    @Test
    fun `stale server RPC stock return from earlier checkout does not overwrite newer local checkout stock`() = runBlocking {
        val t1 = 1_799_300_000_000L
        val t2 = t1 + 500L
        val userId = "user-race-guard"
        repository.savePengaturan(
            PengaturanToko(id = 1, userId = userId, autoSyncEnabled = false)
        )

        val bahanId = db.bahanBakuDao().insertBahan(
            BahanBaku(
                nama = "Gula Cair",
                satuan = "ml",
                stok = 100.0,
                hargaModalPerSatuan = 50.0,
                updatedAt = t1
            )
        )
        val menuId = db.menuDao().insertMenu(
            Menu(
                nama = "Air Mineral",
                kategori = "Minuman",
                hargaJual = 5_000L,
                isActive = true,
                isProdukJadi = true,
                stokLangsung = 10.0,
                stokMinimumLangsung = 1.0,
                hppLangsung = 2_000L,
                updatedAt = t1
            )
        )

        // Two rapid offline checkouts: stock decreases 10 -> 9 -> 8, and both transaksi are unsynced
        val trx1 = repository.prosesCheckout(
            items = listOf(CheckoutLineRequest(menuId, "Air Mineral", 5_000L, emptyList(), "", 0L, "", 1)),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 5_000L,
            namaPelanggan = "A",
            holdOrderId = null
        )
        val menuAfter1 = db.menuDao().getMenuById(menuId)!!
        assertEquals(9.0, menuAfter1.stokLangsung, 1e-6)

        val trx2 = repository.prosesCheckout(
            items = listOf(CheckoutLineRequest(menuId, "Air Mineral", 5_000L, emptyList(), "", 0L, "", 1)),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 5_000L,
            namaPelanggan = "B",
            holdOrderId = null
        )
        assertEquals(8.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)

        // Simulate stale server RPC return from trx1 saying stock is 9.0: must NOT overwrite 8.0!
        repository.updateLocalMenuStokFromServer(
            menuId = menuId,
            newStock = 9.0,
            updatedAt = t2 + 100L,
            expectedLocalUpdatedAt = menuAfter1.updatedAt,
            excludeTransaksiId = trx1.transaksi.id
        )
        assertEquals(8.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)

        // Same guard for BahanBaku when updatedAt is newer locally
        db.bahanBakuDao().updateStokAbsolute(bahanId, stokBaru = 70.0, updatedAt = t2 + 200L)
        repository.updateLocalBahanStokFromServer(
            bahanId = bahanId,
            newStock = 85.0,
            updatedAt = t2 + 300L,
            expectedLocalUpdatedAt = t1
        )
        assertEquals(70.0, db.bahanBakuDao().getBahanById(bahanId)!!.stok, 1e-6)
        assertFalse(trx2.transaksi.isSynced)
    }

    @Test
    fun `hanging background cloud sync aborts cleanly at 7s timeout without blocking local commit`() = runBlocking {
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = "user-timeout-test",
                autoSyncEnabled = true
            )
        )
        val menuId = db.menuDao().insertMenu(
            Menu(
                nama = "Kopi Hitam",
                kategori = "Kopi",
                hargaJual = 12_000L,
                isActive = true,
                isProdukJadi = true,
                stokLangsung = 5.0,
                stokMinimumLangsung = 1.0,
                hppLangsung = 4_000L,
                updatedAt = 1_799_400_000_000L
            )
        )
        repository.checkoutPushOverrideForTest = { _, _, _, _, _, _ ->
            delay(10_000L)
            Result.success(Unit)
        }

        val startMs = System.currentTimeMillis()
        val trx = repository.prosesCheckout(
            items = listOf(CheckoutLineRequest(menuId, "Kopi Hitam", 12_000L, emptyList(), "", 0L, "", 1)),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 12_000L,
            namaPelanggan = "Tamu",
            holdOrderId = null
        )
        val commitMs = System.currentTimeMillis() - startMs
        assertTrue("Local checkout commit took ${commitMs}ms", commitMs < 500L)
        assertFalse(trx.transaksi.isSynced)

        // Background job must abort cleanly near 7s timeout (not hang for 10s+) and surface warning
        repository.awaitBackgroundSyncForTest()
        val totalWaitMs = System.currentTimeMillis() - startMs
        assertTrue("Background sync should time out around 7s, took ${totalWaitMs}ms", totalWaitMs < 9_000L)
        assertFalse(db.transaksiDao().getTransaksiWithDetailsById(trx.transaksi.id)!!.transaksi.isSynced)
        assertTrue(
            repository.lastBackgroundCheckoutWarningForTest?.contains("Koneksi internet lambat") == true
        )
    }

    @Test
    fun `resumed QR hold order preserves QL-XXXX order number on checkout and manual hold persists #ORD-XXXX`() = runBlocking {
        val now = 1_799_500_000_000L
        repository.savePengaturan(
            PengaturanToko(id = 1, userId = "user-qr-order-test", autoSyncEnabled = false)
        )
        val menuId = db.menuDao().insertMenu(
            Menu(
                nama = "Matcha Bottle",
                kategori = "Minuman",
                hargaJual = 25_000L,
                isActive = true,
                isProdukJadi = true,
                stokLangsung = 10.0,
                stokMinimumLangsung = 1.0,
                hppLangsung = 10_000L,
                updatedAt = now
            )
        )

        val manualDrafts = listOf(
            HoldOrderItemDraft(
                menuId = menuId,
                namaMenu = "Matcha Bottle",
                hargaMenu = 25_000L,
                addOnIds = emptyList(),
                addOnsSummary = "",
                hargaTambahanAddOn = 0L,
                catatan = "",
                qty = 1
            )
        )
        val manualId = repository.insertHoldOrder(
            HoldOrder(
                namaPelangganAtauMeja = "Meja 7",
                itemsJson = HoldOrderItemDraft.toJson(manualDrafts),
                totalEstimasi = 25_000L
            )
        )
        val savedManual = db.transaksiDao().getHoldOrderById(manualId)!!
        val expectedManualCode = "#ORD-${manualId.toString().padStart(4, '0')}"
        assertEquals(expectedManualCode, HoldOrderItemDraft.extractOrderCodeFromItemsJson(savedManual.itemsJson))

        val qrDrafts = listOf(
            HoldOrderItemDraft(
                menuId = menuId,
                namaMenu = "Matcha Bottle",
                hargaMenu = 25_000L,
                addOnIds = emptyList(),
                addOnsSummary = "",
                hargaTambahanAddOn = 0L,
                catatan = "",
                qty = 2,
                noOrder = "QL-7A4K"
            )
        )
        val qrId = repository.insertHoldOrder(
            HoldOrder(
                namaPelangganAtauMeja = "Rina",
                itemsJson = HoldOrderItemDraft.toJson(qrDrafts),
                totalEstimasi = 50_000L,
                tipePesanan = "QR Menu"
            )
        )
        val savedQr = db.transaksiDao().getHoldOrderById(qrId)!!
        assertEquals("QL-7A4K", HoldOrderItemDraft.resolveDisplayOrderNumber(savedQr))

        val viewModel = KasirViewModel(repository)
        composeRule.setContent {
            KopiKasirTheme {
                KasirScreen(viewModel = viewModel)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.uiState.value.menuCards.isNotEmpty()
        }

        composeRule.runOnIdle {
            viewModel.resumeHoldOrder(savedQr)
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.cartItems.isNotEmpty()
        }

        composeRule.runOnIdle {
            viewModel.openPaymentScreen()
            viewModel.onMetodePembayaranChange(PaymentMethod.QRIS)
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.canCheckout
        }
        composeRule.runOnIdle {
            viewModel.checkout()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.lastCompletedTransaksi != null && !viewModel.uiState.value.isProcessingCheckout
        }

        val completed = viewModel.uiState.value.lastCompletedTransaksi!!
        assertEquals("QL-7A4K", completed.transaksi.nomorStruk)
        assertEquals("QL-7A4K", db.transaksiDao().getTransaksiWithDetailsById(completed.transaksi.id)!!.transaksi.nomorStruk)
    }
}
