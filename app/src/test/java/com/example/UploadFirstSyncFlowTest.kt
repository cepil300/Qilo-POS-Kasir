package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SupabaseManager
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.util.DeviceIdentityManager
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UploadFirstSyncFlowTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: PosRepository

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        DeviceIdentityManager.initialize(context)
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        SupabaseManager.clearCachedSchemaAdaptationsForTest()

        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao(),
            deviceId = "device-upload-first-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
    }

    @Test
    fun `produk jadi Menu toSyncDto includes stok stok_minimum pakai_resep harga_jual harga_modal and updated_at`() {
        val now = 1_798_000_000_000L
        val produkJadi = Menu(
            id = 12L,
            cloudId = "menu-cloud-12",
            nama = "Teh Botol Sosro",
            kategori = "Minuman",
            hargaJual = 7000L,
            isActive = true,
            hasAddOn = false,
            isProdukJadi = true,
            stokLangsung = 24.0,
            stokMinimumLangsung = 6.0,
            hppLangsung = 3500L,
            updatedAt = now
        )

        val dto = with(SupabaseManager) {
            produkJadi.toSyncDto(
                userId = "user-sync-1",
                remoteId = "menu-cloud-12",
                effectiveHpp = 3500L
            )
        }
        val payload = json.encodeToJsonElement(dto).jsonObject
        val transformed = SupabaseManager.transformRowForTable(
            table = "menus",
            rawRow = payload,
            excludedCols = emptySet(),
            isoCols = emptySet(),
            intCols = emptySet(),
            nowMillis = now
        )

        assertEquals(24.0, transformed["stok"]!!.jsonPrimitive.doubleOrNull!!, 1e-6)
        assertEquals(6.0, transformed["stok_minimum"]!!.jsonPrimitive.doubleOrNull!!, 1e-6)
        assertEquals(false, transformed["pakai_resep"]!!.jsonPrimitive.booleanOrNull)
        assertEquals(7000L, transformed["harga_jual"]!!.jsonPrimitive.longOrNull)
        assertEquals(3500L, transformed["harga_modal"]!!.jsonPrimitive.longOrNull)
        assertEquals(now, transformed["updated_at"]!!.jsonPrimitive.longOrNull)

        assertTrue(dto.resolvedIsProdukJadi(hasRemoteRecipe = false))
        assertEquals(24.0, dto.resolvedStokLangsung(), 1e-6)
        assertEquals(6.0, dto.resolvedStokMinimumLangsung(), 1e-6)
        assertEquals(3500L, dto.resolvedHargaModal(effectiveIsProdukJadi = true))
    }

    @Test
    fun `stock sync mode and fallback guard prevent negative -1 overwrite on unconfirmed or failed RPC`() {
        assertEquals(
            SupabaseManager.StockSyncMode.DIRECT_UPSERT_UNCONFIRMED_OR_PENDING,
            SupabaseManager.resolveStockSyncMode(delta = -1.0, isPendingMasterOrUnconfirmed = true)
        )
        assertEquals(
            SupabaseManager.StockSyncMode.DELTA_RPC,
            SupabaseManager.resolveStockSyncMode(delta = -1.0, isPendingMasterOrUnconfirmed = false)
        )
        assertEquals(
            SupabaseManager.StockSyncMode.DIRECT_UPSERT_UNCONFIRMED_OR_PENDING,
            SupabaseManager.resolveStockSyncMode(delta = 0.0, isPendingMasterOrUnconfirmed = false)
        )

        assertTrue(
            SupabaseManager.shouldFallbackToLocalStockUpsert(
                rpcSucceeded = false,
                serverStock = null,
                localStock = 9.0
            )
        )
        assertTrue(
            SupabaseManager.shouldFallbackToLocalStockUpsert(
                rpcSucceeded = true,
                serverStock = null,
                localStock = 9.0
            )
        )
        // Crucial bug guard: if server RPC returned -1 because server row started at 0 before master upsert
        assertTrue(
            SupabaseManager.shouldFallbackToLocalStockUpsert(
                rpcSucceeded = true,
                serverStock = -1.0,
                localStock = 9.0
            )
        )
        // Normal server confirmation >= 0 does not fall back
        assertFalse(
            SupabaseManager.shouldFallbackToLocalStockUpsert(
                rpcSucceeded = true,
                serverStock = 9.0,
                localStock = 9.0
            )
        )
        // Legitimate oversell when local itself went negative accepts negative server result
        assertFalse(
            SupabaseManager.shouldFallbackToLocalStockUpsert(
                rpcSucceeded = true,
                serverStock = -1.0,
                localStock = -1.0
            )
        )
    }

    @Test
    fun `offline created produk jadi with checkout deduction stays pending and resists stale zero server pull`() = runTest {
        val baseTime = 1_798_100_000_000L
        val userId = "user-produk-jadi-offline"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )

        val menuId = repository.saveMenuWithResep(
            menuId = null,
            nama = "Air Mineral 600ml",
            kategori = "Minuman",
            hargaJual = 5000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 10.0,
            stokMinimumLangsung = 2.0,
            hppLangsung = 2500L
        )
        val created = db.menuDao().getMenuById(menuId)!!
        assertTrue(repository.isMenuPendingPush(menuId, userId))
        assertTrue(PendingSyncStore.isUnconfirmedOnServer(userId, PendingSyncStore.TABLE_MENUS, menuId, created.cloudId))

        // Offline checkout 1 pcs -> local stock becomes 9.0
        val trx = repository.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = created.nama,
                    hargaMenu = created.hargaJual,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 1
                )
            ),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 5000L,
            namaPelanggan = "Pelanggan Offline",
            holdOrderId = null
        )
        assertFalse(trx.transaksi.isSynced)
        assertEquals(9.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)

        // Stale server snapshot returns stok = 0 with a later timestamp: must NOT overwrite local 9.0
        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = listOf(
                MenuSyncDto(
                    id = created.cloudId,
                    cloudId = created.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = created.nama,
                    kategori = created.kategori,
                    hargaJual = 5000L,
                    isActive = true,
                    isProdukJadi = true,
                    stokLangsung = 0.0,
                    stok = 0.0,
                    pakaiResep = false,
                    updatedAt = created.updatedAt + 60_000L
                )
            ),
            remoteBahan = emptyList(),
            fetchStatus = CloudFetchStatus(menusSucceeded = true)
        )

        val afterStalePull = db.menuDao().getMenuById(menuId)!!
        assertEquals(9.0, afterStalePull.stokLangsung, 1e-6)
        assertTrue(PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_MENUS, menuId, created.cloudId))

        // Once server upload finishes and pending flag is cleared, newer remote stock can update locally
        repository.clearMenuPendingPush(menuId, afterStalePull.updatedAt, userId)
        assertFalse(PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_MENUS, menuId, created.cloudId))

        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = listOf(
                MenuSyncDto(
                    id = created.cloudId,
                    cloudId = created.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = created.nama,
                    kategori = created.kategori,
                    hargaJual = 5500L,
                    isActive = true,
                    isProdukJadi = true,
                    stokLangsung = 15.0,
                    stok = 15.0,
                    pakaiResep = false,
                    updatedAt = afterStalePull.updatedAt + 120_000L
                )
            ),
            remoteBahan = emptyList(),
            fetchStatus = CloudFetchStatus(menusSucceeded = true)
        )
        val afterSyncedPull = db.menuDao().getMenuById(menuId)!!
        assertEquals(15.0, afterSyncedPull.stokLangsung, 1e-6)
        assertEquals(5500L, afterSyncedPull.hargaJual)
    }

    @Test
    fun `realtime listener guard ignores stale or pending payloads for menus and bahan baku and accepts newer synced updates`() = runTest {
        val baseTime = 1_798_200_000_000L
        val userId = "user-realtime-guard"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )

        val bahan = repository.tambahAtauRestockBahan(
            nama = "Biji Espresso",
            satuan = "gram",
            jumlahStok = 500.0,
            totalHargaBeli = 100_000.0,
            batasMinimum = 100.0
        )
        val menuId = repository.saveMenuWithResep(
            menuId = null,
            nama = "Roti Croissant",
            kategori = "Roti",
            hargaJual = 18000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 12.0,
            stokMinimumLangsung = 3.0,
            hppLangsung = 9000L
        )
        val menu = db.menuDao().getMenuById(menuId)!!

        // Incoming realtime events with newer or stale timestamps must be ignored while local items are pending
        val menuAcceptedWhilePending = repository.handleRealtimeMenuUpdate(
            MenuSyncDto(
                id = menu.cloudId,
                cloudId = menu.cloudId,
                userId = userId,
                localId = menuId,
                nama = menu.nama,
                kategori = menu.kategori,
                hargaJual = 18000L,
                isProdukJadi = true,
                stokLangsung = 0.0,
                updatedAt = menu.updatedAt + 10_000L
            )
        )
        val bahanAcceptedWhilePending = repository.handleRealtimeBahanUpdate(
            BahanBakuSyncDto(
                id = "remote-bahan-1",
                userId = userId,
                localId = bahan.id,
                nama = bahan.nama,
                satuan = "gram",
                stok = 0.0,
                hargaModalPerSatuan = 200.0,
                updatedAt = bahan.updatedAt + 10_000L
            )
        )
        assertFalse(menuAcceptedWhilePending)
        assertFalse(bahanAcceptedWhilePending)
        assertEquals(12.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertEquals(500.0, db.bahanBakuDao().getBahanById(bahan.id)!!.stok, 1e-6)

        // Clear pending flags to simulate completed upload; stale older timestamp still ignored
        repository.clearMenuPendingPush(menuId, menu.updatedAt, userId)
        repository.clearBahanPendingPush(bahan.id, bahan.updatedAt, userId)

        assertFalse(
            repository.handleRealtimeMenuUpdate(
                MenuSyncDto(
                    id = menu.cloudId,
                    cloudId = menu.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = menu.nama,
                    kategori = menu.kategori,
                    hargaJual = 18000L,
                    isProdukJadi = true,
                    stokLangsung = 3.0,
                    updatedAt = menu.updatedAt - 1_000L
                )
            )
        )
        assertFalse(
            repository.handleRealtimeBahanUpdate(
                BahanBakuSyncDto(
                    id = "remote-bahan-1",
                    userId = userId,
                    localId = bahan.id,
                    nama = bahan.nama,
                    satuan = "gram",
                    stok = 50.0,
                    hargaModalPerSatuan = 200.0,
                    updatedAt = bahan.updatedAt
                )
            )
        )

        // Newer synced realtime payload must apply cleanly
        assertTrue(
            repository.handleRealtimeMenuUpdate(
                MenuSyncDto(
                    id = menu.cloudId,
                    cloudId = menu.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = menu.nama,
                    kategori = menu.kategori,
                    hargaJual = 20000L,
                    isProdukJadi = true,
                    stokLangsung = 8.0,
                    updatedAt = menu.updatedAt + 60_000L
                )
            )
        )
        assertTrue(
            repository.handleRealtimeBahanUpdate(
                BahanBakuSyncDto(
                    id = "remote-bahan-1",
                    userId = userId,
                    localId = bahan.id,
                    nama = bahan.nama,
                    satuan = "gram",
                    stok = 350.0,
                    hargaModalPerSatuan = 210.0,
                    updatedAt = bahan.updatedAt + 60_000L
                )
            )
        )

        assertEquals(8.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertEquals(20000L, db.menuDao().getMenuById(menuId)!!.hargaJual)
        assertEquals(350.0, db.bahanBakuDao().getBahanById(bahan.id)!!.stok, 1e-6)
        assertEquals(210.0, db.bahanBakuDao().getBahanById(bahan.id)!!.hargaModalPerSatuan, 1e-6)
    }

    @Test
    fun `offline checkout and restock preserve requiresFullRowUpsert and return without blocking`() = runTest {
        val baseTime = 1_798_300_000_000L
        val userId = "user-offline-checkout"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = true,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )
        repository.isOnlineOverrideForTest = { false }

        val menuId = repository.saveMenuWithResep(
            menuId = null,
            nama = "Es Kopi Botol",
            kategori = "Minuman",
            hargaJual = 15000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 5.0,
            stokMinimumLangsung = 1.0,
            hppLangsung = 7000L
        )
        repository.restockProdukJadi(menuId = menuId, jumlahTambah = 5.0, hargaBeliPerPcs = 7000L)
        val restocked = db.menuDao().getMenuById(menuId)!!
        assertEquals(10.0, restocked.stokLangsung, 1e-6)
        assertTrue(PendingSyncStore.requiresFullRowUpsert(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))

        // Offline checkout preserves existing requiresFullRowUpsert = true while marking isPending = true
        val trx1 = repository.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = restocked.nama,
                    hargaMenu = restocked.hargaJual,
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
            uangDiterimaInput = 30000L,
            namaPelanggan = "Walk-in",
            holdOrderId = null
        )
        assertFalse(trx1.transaksi.isSynced)
        assertEquals(8.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertTrue(PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))
        assertTrue(PendingSyncStore.requiresFullRowUpsert(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))

        // Clear master pending flags (simulate already-synced menu), then do another offline checkout
        repository.clearMenuPendingPush(menuId, db.menuDao().getMenuById(menuId)!!.updatedAt, userId)
        assertFalse(PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))
        assertFalse(PendingSyncStore.requiresFullRowUpsert(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))

        val trx2 = repository.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = restocked.nama,
                    hargaMenu = restocked.hargaJual,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 1
                )
            ),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 15000L,
            namaPelanggan = "Walk-in 2",
            holdOrderId = null
        )
        assertFalse(trx2.transaksi.isSynced)
        assertEquals(7.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertTrue(PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))
        assertFalse(PendingSyncStore.requiresFullRowUpsert(userId, PendingSyncStore.TABLE_MENUS, menuId, restocked.cloudId))
    }

    @Test
    fun `offline void restores stock and sets requiresFullRowUpsert while online void uses delta mode`() = runTest {
        val baseTime = 1_798_400_000_000L
        val userId = "user-void-sync"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = true,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )

        val menuId = repository.saveMenuWithResep(
            menuId = null,
            nama = "Teh Tarik Botol",
            kategori = "Minuman",
            hargaJual = 12000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 10.0,
            stokMinimumLangsung = 2.0,
            hppLangsung = 6000L
        )
        val created = db.menuDao().getMenuById(menuId)!!
        repository.clearMenuPendingPush(menuId, created.updatedAt, userId)

        var sawVoidDeltaPositive = false
        repository.checkoutPushOverrideForTest = { _, _, _, _, _, menuDeltas ->
            if ((menuDeltas[menuId] ?: 0.0) > 0.0) {
                sawVoidDeltaPositive = true
            }
            Result.success(Unit)
        }
        repository.isOnlineOverrideForTest = { true }

        val onlineTrx = repository.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = created.nama,
                    hargaMenu = created.hargaJual,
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
            uangDiterimaInput = 24000L,
            namaPelanggan = "Online Buyer",
            holdOrderId = null
        )
        assertEquals(8.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)

        // Online void uses +delta mode (requiresFullRowUpsert remains false)
        val onlineVoided = repository.voidTransaksi(
            transaksiId = onlineTrx.transaksi.id,
            alasan = "Salah input",
            voidOleh = "Kasir",
            kembalikanStok = true
        )
        assertTrue(onlineVoided.transaksi.isVoid)
        assertTrue(sawVoidDeltaPositive)
        assertEquals(10.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertFalse(PendingSyncStore.requiresFullRowUpsert(userId, PendingSyncStore.TABLE_MENUS, menuId, created.cloudId))

        // Switch offline: checkout then void offline -> must set isSynced=false & requiresFullRowUpsert=true
        repository.checkoutPushOverrideForTest = null
        repository.isOnlineOverrideForTest = { false }
        repository.clearMenuPendingPush(menuId, db.menuDao().getMenuById(menuId)!!.updatedAt, userId)

        val offlineTrx = repository.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = created.nama,
                    hargaMenu = created.hargaJual,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 3
                )
            ),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 36000L,
            namaPelanggan = "Offline Buyer",
            holdOrderId = null
        )
        assertEquals(7.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        repository.clearMenuPendingPush(menuId, db.menuDao().getMenuById(menuId)!!.updatedAt, userId)

        val offlineVoided = repository.voidTransaksi(
            transaksiId = offlineTrx.transaksi.id,
            alasan = "Batal offline",
            voidOleh = "Kasir",
            kembalikanStok = true
        )
        assertTrue(offlineVoided.transaksi.isVoid)
        assertFalse(offlineVoided.transaksi.isSynced)
        assertEquals(10.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertTrue(PendingSyncStore.isPending(userId, PendingSyncStore.TABLE_MENUS, menuId, created.cloudId))
        assertTrue(PendingSyncStore.requiresFullRowUpsert(userId, PendingSyncStore.TABLE_MENUS, menuId, created.cloudId))
    }

    @Test
    fun `mergeRemote stale zero guard protects local positive stock even when lastSyncTime is 0L`() = runTest {
        val userId = "user-zero-lastsync"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = 0L,
                updatedAt = 0L
            )
        )

        val bahan = repository.tambahAtauRestockBahan(
            nama = "Susu Oat",
            satuan = "ml",
            jumlahStok = 1000.0,
            totalHargaBeli = 35_000.0,
            batasMinimum = 200.0
        )
        val menuId = repository.saveMenuWithResep(
            menuId = null,
            nama = "Matcha Kaleng",
            kategori = "Minuman",
            hargaJual = 20000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 15.0,
            stokMinimumLangsung = 3.0,
            hppLangsung = 10000L
        )
        val menu = db.menuDao().getMenuById(menuId)!!

        // Even if pending flag wasn't set or was cleared early, lastSyncTime == 0L + local positive stock blocks stale 0
        repository.clearMenuPendingPush(menuId, menu.updatedAt, userId)
        repository.clearBahanPendingPush(bahan.id, bahan.updatedAt, userId)

        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = listOf(
                MenuSyncDto(
                    id = menu.cloudId,
                    cloudId = menu.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = menu.nama,
                    kategori = menu.kategori,
                    hargaJual = 20000L,
                    isActive = true,
                    isProdukJadi = true,
                    stokLangsung = 0.0,
                    stok = 0.0,
                    pakaiResep = false,
                    updatedAt = menu.updatedAt + 50_000L
                )
            ),
            remoteBahan = listOf(
                BahanBakuSyncDto(
                    id = "remote-susu-oat",
                    userId = userId,
                    localId = bahan.id,
                    nama = bahan.nama,
                    satuan = "ml",
                    stok = 0.0,
                    hargaModalPerSatuan = 35.0,
                    updatedAt = bahan.updatedAt + 50_000L
                )
            ),
            fetchStatus = CloudFetchStatus(menusSucceeded = true, bahanSucceeded = true)
        )

        assertEquals(15.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertEquals(1000.0, db.bahanBakuDao().getBahanById(bahan.id)!!.stok, 1e-6)
    }

    @Test
    fun `realtime listener guard ignores updates while in-flight upload is active and accepts after upload ends`() = runTest {
        val baseTime = 1_798_500_000_000L
        val userId = "user-inflight-realtime"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )

        val bahan = repository.tambahAtauRestockBahan(
            nama = "Sirup Vanilla",
            satuan = "ml",
            jumlahStok = 750.0,
            totalHargaBeli = 75_000.0,
            batasMinimum = 100.0
        )
        val menuId = repository.saveMenuWithResep(
            menuId = null,
            nama = "Brownies Fudge",
            kategori = "Pastry",
            hargaJual = 25000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 20.0,
            stokMinimumLangsung = 4.0,
            hppLangsung = 12000L
        )
        val menu = db.menuDao().getMenuById(menuId)!!

        // Clear pending flags to isolate in-flight upload protection
        repository.clearMenuPendingPush(menuId, menu.updatedAt, userId)
        repository.clearBahanPendingPush(bahan.id, bahan.updatedAt, userId)

        repository.beginMenuUpload(menuId)
        repository.beginBahanUpload(bahan.id)
        try {
            val menuIgnored = repository.handleRealtimeMenuUpdate(
                MenuSyncDto(
                    id = menu.cloudId,
                    cloudId = menu.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = menu.nama,
                    kategori = menu.kategori,
                    hargaJual = 25000L,
                    isProdukJadi = true,
                    stokLangsung = 0.0,
                    updatedAt = menu.updatedAt + 120_000L
                )
            )
            val bahanIgnored = repository.handleRealtimeBahanUpdate(
                BahanBakuSyncDto(
                    id = "remote-sirup-1",
                    userId = userId,
                    localId = bahan.id,
                    nama = bahan.nama,
                    satuan = "ml",
                    stok = 0.0,
                    hargaModalPerSatuan = 100.0,
                    updatedAt = bahan.updatedAt + 120_000L
                )
            )
            assertFalse(menuIgnored)
            assertFalse(bahanIgnored)
            assertEquals(20.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
            assertEquals(750.0, db.bahanBakuDao().getBahanById(bahan.id)!!.stok, 1e-6)
        } finally {
            repository.endMenuUpload(menuId)
            repository.endBahanUpload(bahan.id)
        }

        // After upload finishes, valid newer server update applies cleanly
        assertTrue(
            repository.handleRealtimeMenuUpdate(
                MenuSyncDto(
                    id = menu.cloudId,
                    cloudId = menu.cloudId,
                    userId = userId,
                    localId = menuId,
                    nama = menu.nama,
                    kategori = menu.kategori,
                    hargaJual = 26000L,
                    isProdukJadi = true,
                    stokLangsung = 18.0,
                    updatedAt = menu.updatedAt + 150_000L
                )
            )
        )
        assertTrue(
            repository.handleRealtimeBahanUpdate(
                BahanBakuSyncDto(
                    id = "remote-sirup-1",
                    userId = userId,
                    localId = bahan.id,
                    nama = bahan.nama,
                    satuan = "ml",
                    stok = 650.0,
                    hargaModalPerSatuan = 105.0,
                    updatedAt = bahan.updatedAt + 150_000L
                )
            )
        )
        assertEquals(18.0, db.menuDao().getMenuById(menuId)!!.stokLangsung, 1e-6)
        assertEquals(650.0, db.bahanBakuDao().getBahanById(bahan.id)!!.stok, 1e-6)
    }

    @Test
    fun `bahanBaku toSyncDto sends stok_minimum and decodes stok_minimum with batas_stok_menipis fallback`() {
        val now = 1_798_600_000_000L
        val bahan = BahanBaku(
            id = 5L,
            nama = "Susu Full Cream",
            satuan = "ml",
            stok = 2000.0,
            hargaModalPerSatuan = 22.0,
            batasMinimum = 350.0,
            updatedAt = now
        )
        val dto = with(SupabaseManager) {
            bahan.toSyncDto(userId = "user-bahan-sync", remoteId = "rem-bahan-5")
        }
        val rawObj = json.encodeToJsonElement(dto).jsonObject
        val transformed = SupabaseManager.transformRowForTable(
            table = "bahan_baku",
            rawRow = rawObj,
            excludedCols = emptySet(),
            isoCols = emptySet(),
            intCols = emptySet(),
            nowMillis = now
        )

        assertEquals(350.0, transformed["stok_minimum"]!!.jsonPrimitive.doubleOrNull!!, 1e-6)
        assertEquals(350.0, transformed["batas_minimum"]!!.jsonPrimitive.doubleOrNull!!, 1e-6)
        assertFalse(transformed.containsKey("batas_stok_menipis"))

        val intStokMinJson = """
            {
              "id": "rem-bahan-5",
              "user_id": "user-bahan-sync",
              "nama": "Susu Full Cream",
              "satuan": "ml",
              "stok": 2000,
              "stok_minimum": 420,
              "batas_minimum": 150.0,
              "updated_at": "2026-12-01T10:00:00Z"
            }
        """.trimIndent()
        val decodedInt = json.decodeFromString<BahanBakuSyncDto>(intStokMinJson)
        assertEquals(420.0, decodedInt.resolvedBatasMinimum(), 1e-6)
        assertTrue(decodedInt.hasExplicitBatasMinimum())

        val doubleStokMinJson = """
            {
              "id": "rem-bahan-5",
              "user_id": "user-bahan-sync",
              "nama": "Susu Full Cream",
              "satuan": "ml",
              "stok": 2000.5,
              "stok_minimum": 275.5,
              "batas_stok_menipis": 999,
              "updated_at": 1798600001000
            }
        """.trimIndent()
        val decodedDouble = json.decodeFromString<BahanBakuSyncDto>(doubleStokMinJson)
        assertEquals(275.5, decodedDouble.resolvedBatasMinimum(), 1e-6)

        val zeroStokMinJson = """
            {
              "id": "rem-bahan-5",
              "user_id": "user-bahan-sync",
              "nama": "Susu Full Cream",
              "satuan": "ml",
              "stok": 2000,
              "stok_minimum": 0,
              "batas_minimum": 150.0
            }
        """.trimIndent()
        val decodedZero = json.decodeFromString<BahanBakuSyncDto>(zeroStokMinJson)
        assertEquals(0.0, decodedZero.resolvedBatasMinimum(), 1e-6)
        assertTrue(decodedZero.hasExplicitBatasMinimum())

        val fallbackMenipisJson = """
            {
              "id": "rem-bahan-5",
              "user_id": "user-bahan-sync",
              "nama": "Susu Full Cream",
              "satuan": "ml",
              "stok": 2000,
              "stok_minimum": null,
              "batas_stok_menipis": 180.25,
              "batas_minimum": 150.0
            }
        """.trimIndent()
        val sanitizedFallback = SupabaseManager.stripJsonNulls(json.parseToJsonElement(fallbackMenipisJson).jsonObject)
        val decodedFallback = json.decodeFromJsonElement<BahanBakuSyncDto>(sanitizedFallback)
        assertEquals(180.25, decodedFallback.resolvedBatasMinimum(), 1e-6)
        assertTrue(decodedFallback.hasExplicitBatasMinimum())
    }

    @Test
    fun `mergePulledCloudUpdates and realtime update Room batasMinimum when only stok_minimum changes on Web`() = runTest {
        val baseTime = 1_798_700_000_000L
        val userId = "user-web-stok-min"
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )

        val bahan = repository.tambahAtauRestockBahan(
            nama = "Gula Cair",
            satuan = "ml",
            jumlahStok = 1000.0,
            totalHargaBeli = 25_000.0,
            batasMinimum = 150.0
        )
        // Simulate already synced with updatedAt == baseTime
        val syncedLocal = bahan.copy(updatedAt = baseTime)
        db.bahanBakuDao().updateBahan(syncedLocal)
        repository.clearBahanPendingPush(bahan.id, baseTime, userId)

        // 1. Web Dashboard updates ONLY stok_minimum WITHOUT bumping updated_at (same timestamp)
        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = listOf(
                BahanBakuSyncDto(
                    id = "remote-gula-cair",
                    userId = userId,
                    localId = bahan.id,
                    nama = "Gula Cair",
                    satuan = "ml",
                    stok = 1000.0,
                    hargaModalPerSatuan = 25.0,
                    stokMinimum = 320.0,
                    batasMinimum = 150.0,
                    updatedAt = baseTime
                )
            ),
            fetchStatus = CloudFetchStatus(bahanSucceeded = true)
        )
        assertEquals(320.0, db.bahanBakuDao().getBahanById(bahan.id)!!.batasMinimum, 1e-6)

        // 2. Web Dashboard updates ONLY stok_minimum WITH bumped updated_at
        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = listOf(
                BahanBakuSyncDto(
                    id = "remote-gula-cair",
                    userId = userId,
                    localId = bahan.id,
                    nama = "Gula Cair",
                    satuan = "ml",
                    stok = 1000.0,
                    hargaModalPerSatuan = 25.0,
                    stokMinimum = 450.0,
                    batasMinimum = 150.0,
                    updatedAt = baseTime + 5_000L
                )
            ),
            fetchStatus = CloudFetchStatus(bahanSucceeded = true)
        )
        assertEquals(450.0, db.bahanBakuDao().getBahanById(bahan.id)!!.batasMinimum, 1e-6)

        // 3. Realtime update changing ONLY batas_stok_menipis fallback without updated_at bump
        val appliedRealtime = repository.handleRealtimeBahanUpdate(
            BahanBakuSyncDto(
                id = "remote-gula-cair",
                userId = userId,
                localId = bahan.id,
                nama = "Gula Cair",
                satuan = "ml",
                stok = 1000.0,
                hargaModalPerSatuan = 25.0,
                stokMinimum = null,
                batasStokMenipis = 500.0,
                batasMinimum = 150.0,
                updatedAt = 0L
            )
        )
        assertTrue(appliedRealtime)
        assertEquals(500.0, db.bahanBakuDao().getBahanById(bahan.id)!!.batasMinimum, 1e-6)
    }
}


