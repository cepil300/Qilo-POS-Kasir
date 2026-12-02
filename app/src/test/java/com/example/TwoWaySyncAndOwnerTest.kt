package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.Transaksi
import com.example.data.remote.AddOnSyncDto
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.HoldOrderSyncDto
import com.example.data.remote.KaryawanSyncDto
import com.example.data.remote.KategoriSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PengeluaranKasSyncDto
import com.example.data.remote.ProfileReadDto
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.remote.TransaksiSyncDto
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.ui.screens.PengaturanScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.PengaturanPage
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.DeviceIdentityManager
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwoWaySyncAndOwnerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: PosRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DeviceIdentityManager.initialize(context)
        SyncDeleteTombstoneStore.clearAllForTest()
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
            deviceId = "device-test-1"
        )
    }

    @After
    fun tearDown() {
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
    }

    @Test
    fun `profile pull and realtime update sync namaPemilik without overwriting custom namaToko or device role`() = runTest {
        val t1 = 1_796_100_000_000L
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                namaToko = "Kopi Nusantara",
                namaPemilik = "Pemilik",
                activeRole = "KARYAWAN",
                activeKaryawanNama = "Kasir Andi",
                ownerPin = "123456",
                userId = "user-cloud-1",
                userEmail = "owner@kopinusantara.id",
                updatedAt = t1 - 5_000L
            )
        )

        repository.mergePulledCloudUpdates(
            remoteProfile = ProfileReadDto(
                id = "user-cloud-1",
                email = "owner@kopinusantara.id",
                username = "kopinusantara",
                namaToko = "Qilo",
                namaPemilik = "Budi Santoso",
                updatedAt = t1
            ),
            remoteMenus = emptyList(),
            remoteBahan = emptyList()
        )

        val afterPull = repository.getPengaturanOnce()
        assertEquals("Budi Santoso", afterPull.namaPemilik)
        assertEquals("Kopi Nusantara", afterPull.namaToko)
        assertEquals("KARYAWAN", afterPull.activeRole)
        assertEquals("Kasir Andi", afterPull.activeKaryawanNama)

        repository.applyRemoteProfileRealtimeUpdate(
            ProfileReadDto(
                id = "user-cloud-1",
                email = "owner@kopinusantara.id",
                username = "kopinusantara",
                namaToko = "Kopi Nusantara",
                namaPemilik = "Siti Rahma",
                updatedAt = t1 + 10_000L
            )
        )

        val afterRealtime = repository.getPengaturanOnce()
        assertEquals("Siti Rahma", afterRealtime.namaPemilik)
        assertEquals("Kopi Nusantara", afterRealtime.namaToko)
        assertEquals("KARYAWAN", afterRealtime.activeRole)
        assertEquals("Kasir Andi", afterRealtime.activeKaryawanNama)
    }

    @Test
    fun `missing-row pruning removes synced deletions only when fetch succeeded and preserves unsynced edits`() = runTest {
        val syncTime = 1_796_200_000_000L
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = "user-cloud-2",
                lastSyncTime = syncTime,
                updatedAt = syncTime
            )
        )

        db.kategoriDao().insertKategori(Kategori(nama = "Kopi", urutan = 0, updatedAt = syncTime - 1_000L))
        db.kategoriDao().insertKategori(Kategori(nama = "Non-Kopi", urutan = 1, updatedAt = syncTime + 5_000L))
        val syncedBahanId = db.bahanBakuDao().insertBahan(
            BahanBaku(nama = "Gula Aren", satuan = "gram", stok = 500.0, hargaModalPerSatuan = 20.0, updatedAt = syncTime - 1_000L)
        )
        val unsyncedBahanId = db.bahanBakuDao().insertBahan(
            BahanBaku(nama = "Susu Oat", satuan = "ml", stok = 1000.0, hargaModalPerSatuan = 25.0, updatedAt = syncTime + 5_000L)
        )
        val syncedMenuId = db.menuDao().saveMenuWithResep(
            menuId = null,
            nama = "Es Kopi",
            kategori = "Kopi",
            hargaJual = 18000L,
            komposisi = listOf(syncedBahanId to 20.0),
            hasAddOn = true,
            allowedAddOnIds = emptyList()
        )
        val savedMenu = db.menuDao().getMenuById(syncedMenuId)!!
        db.menuDao().updateMenu(savedMenu.copy(updatedAt = syncTime - 1_000L))

        val karyawanId = db.karyawanDao().insertKaryawan(
            Karyawan(nama = "Dina", pin = "112233", updatedAt = syncTime - 1_000L)
        )
        db.bahanBakuDao().insertLogWaste(
            LogWaste(
                waktu = syncTime - 1_000L,
                bahanId = syncedBahanId,
                namaBahan = "Gula Aren",
                satuan = "gram",
                jumlahRusak = 5.0,
                nilaiKerugianHpp = 100L,
                alasan = "Tumpah",
                cloudId = "waste-old"
            )
        )
        db.bahanBakuDao().insertLogStok(
            LogStok(
                waktu = syncTime - 1_000L,
                itemId = syncedBahanId,
                namaItem = "Gula Aren",
                satuan = "gram",
                tipeAksi = "RESTOCK",
                jumlahTambah = 100.0,
                stokSebelum = 400.0,
                stokSesudah = 500.0,
                totalHargaBeli = 2000L,
                cloudId = "logstok-old"
            )
        )
        db.transaksiDao().insertPengeluaranKas(
            PengeluaranKas(waktu = syncTime - 1_000L, keterangan = "Es Batu", nominal = 15000L, cloudId = "kas-old")
        )
        db.shiftDao().insertShift(
            ShiftKasir(namaKasir = "Dina", waktuBuka = syncTime - 10_000L, status = "TUTUP", cloudId = "shift-old", deviceId = "device-test-1", updatedAt = syncTime - 1_000L)
        )
        db.transaksiDao().insertHoldOrder(
            HoldOrder(namaPelangganAtauMeja = "Meja 1", itemsJson = "[]", totalEstimasi = 18000L, waktuHold = syncTime - 1_000L, cloudId = "hold-old", updatedAt = syncTime - 1_000L)
        )
        db.transaksiDao().insertTransaksi(
            Transaksi(
                waktuTransaksi = syncTime - 1_000L,
                subtotal = 18000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 18000L,
                totalHpp = 6000L,
                metodePembayaran = "Cash",
                uangDiterima = 20000L,
                kembalian = 2000L,
                isSynced = true,
                cloudId = "trx-old",
                nomorStruk = "Q-001"
            )
        )

        // First: failed fetch must NOT prune anything
        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = emptyList(),
            fetchStatus = CloudFetchStatus()
        )
        assertEquals(2, db.kategoriDao().getAllKategoriOnce().size)
        assertEquals(2, db.bahanBakuDao().getAllBahanOnce().size)
        assertEquals(1, db.menuDao().getAllMenusOnce().size)
        assertEquals(1, db.karyawanDao().getAllKaryawanOnce().size)
        assertEquals(1, db.transaksiDao().getAllTransaksiWithDetailsOnce().size)

        // Second: succeeded fetch with empty cloud lists prunes synced records but preserves unsynced ones
        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = emptyList(),
            fetchStatus = CloudFetchStatus(
                karyawanSucceeded = true,
                kategoriSucceeded = true,
                bahanSucceeded = true,
                menusSucceeded = true,
                addOnsSucceeded = true,
                resepMenuSucceeded = true,
                resepAddOnSucceeded = true,
                menuAddOnRefsSucceeded = true,
                wasteLogsSucceeded = true,
                logStokSucceeded = true,
                pengeluaranKasSucceeded = true,
                shiftsSucceeded = true,
                holdOrdersSucceeded = true,
                transaksiSucceeded = true
            )
        )

        assertEquals(listOf("Non-Kopi"), db.kategoriDao().getAllKategoriOnce().map { it.nama })
        assertEquals(listOf(unsyncedBahanId), db.bahanBakuDao().getAllBahanOnce().map { it.id })
        assertTrue(db.menuDao().getAllMenusOnce().isEmpty())
        assertTrue(db.menuDao().getAllResepMenuOnce().isEmpty())
        assertFalse(db.karyawanDao().getAllKaryawanOnce().any { it.id == karyawanId })
        assertTrue(db.bahanBakuDao().getAllLogWasteOnce().isEmpty())
        assertTrue(db.bahanBakuDao().getAllLogStokOnce().isEmpty())
        assertTrue(db.transaksiDao().getAllPengeluaranKasOnce().isEmpty())
        assertTrue(db.shiftDao().getAllShiftsOnce().isEmpty())
        assertTrue(db.transaksiDao().getAllHoldOrdersOnce().isEmpty())
        assertTrue(db.transaksiDao().getAllTransaksiWithDetailsOnce().isEmpty())
    }

    @Test
    fun `offline delete tombstones block resurrection during merge until entity is recreated`() = runTest {
        val now = 1_796_300_000_000L
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = "user-cloud-3",
                autoSyncEnabled = false,
                lastSyncTime = now
            )
        )

        val katId = repository.addKategori("Teh")
        val kat = db.kategoriDao().getAllKategoriOnce().first { it.id == katId }
        val bahanId = db.bahanBakuDao().insertBahan(BahanBaku(nama = "Daun Teh", satuan = "gram", stok = 200.0, hargaModalPerSatuan = 15.0))
        val bahan = db.bahanBakuDao().getBahanById(bahanId)!!
        val menuId = repository.saveMenuWithResep(null, "Es Teh", "Teh", 10000L, emptyList())
        val menu = db.menuDao().getMenuById(menuId)!!
        val addOnId = repository.saveAddOnWithResep(null, "Jelly", 3000L, emptyList())
        val addOn = db.menuDao().getAllAddOnsOnce().first { it.id == addOnId }
        val karyId = repository.insertKaryawan(Karyawan(nama = "Rina", pin = "123123"))
        val kary = db.karyawanDao().getKaryawanById(karyId)!!
        val holdOrder = HoldOrder(id = 0, namaPelangganAtauMeja = "Takeaway", itemsJson = "[]", totalEstimasi = 10000L, waktuHold = now, cloudId = "hold-1")
        val savedHoldId = db.transaksiDao().insertHoldOrder(holdOrder)
        val savedHold = db.transaksiDao().getHoldOrderById(savedHoldId)!!
        val kasId = db.transaksiDao().insertPengeluaranKas(PengeluaranKas(waktu = now, keterangan = "Plastik", nominal = 5000L, cloudId = "kas-1"))
        val savedKas = db.transaksiDao().getAllPengeluaranKasOnce().first { it.id == kasId }

        repository.deleteKategori(kat)
        repository.deleteBahan(bahan)
        repository.deleteMenu(menu)
        repository.deleteAddOn(addOn)
        repository.deleteKaryawan(kary)
        repository.deleteHoldOrder(savedHold)
        repository.deletePengeluaranKas(savedKas)

        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteKategori = listOf(KategoriSyncDto(id = "rk-1", userId = "user-cloud-3", localId = katId, nama = "Teh", updatedAt = now)),
            remoteBahan = listOf(BahanBakuSyncDto(id = "rb-1", userId = "user-cloud-3", localId = bahanId, nama = "Daun Teh", updatedAt = now)),
            remoteMenus = listOf(MenuSyncDto(id = "rm-1", userId = "user-cloud-3", localId = menuId, nama = "Es Teh", kategori = "Teh", hargaJual = 10000L, updatedAt = now)),
            remoteAddOns = listOf(AddOnSyncDto(id = "ra-1", userId = "user-cloud-3", localId = addOnId, nama = "Jelly", hargaTambahan = 3000L, updatedAt = now)),
            remoteKaryawan = listOf(KaryawanSyncDto(id = "rkar-1", userId = "user-cloud-3", localId = karyId, nama = "Rina", pin = "123123", updatedAt = now)),
            remoteHoldOrders = listOf(HoldOrderSyncDto(id = "hold-1", cloudId = "hold-1", userId = "user-cloud-3", localId = savedHoldId, namaPelanggan = "Takeaway", waktuSimpan = now)),
            remotePengeluaranKas = listOf(PengeluaranKasSyncDto(id = "kas-1", cloudId = "kas-1", userId = "user-cloud-3", localId = kasId, keterangan = "Plastik", nominal = 5000L, waktu = now))
        )

        assertTrue(db.kategoriDao().getAllKategoriOnce().none { it.nama == "Teh" })
        assertTrue(db.bahanBakuDao().getAllBahanOnce().none { it.nama == "Daun Teh" })
        assertTrue(db.menuDao().getAllMenusOnce().none { it.nama == "Es Teh" })
        assertTrue(db.menuDao().getAllAddOnsOnce().none { it.nama == "Jelly" })
        assertTrue(db.karyawanDao().getAllKaryawanOnce().none { it.nama == "Rina" })
        assertTrue(db.transaksiDao().getAllHoldOrdersOnce().isEmpty())
        assertTrue(db.transaksiDao().getAllPengeluaranKasOnce().isEmpty())

        repository.addKategori("Teh")
        assertTrue(db.kategoriDao().getAllKategoriOnce().any { it.nama == "Teh" })
        assertFalse(SyncDeleteTombstoneStore.getTombstones("user-cloud-3").any { it.table == "kategori" && it.nameKey == "Teh" })
    }

    @Test
    fun `realtime delete and void transaction propagation apply across tables`() = runTest {
        val t1 = 1_796_400_000_000L
        val katId = db.kategoriDao().insertKategori(Kategori(nama = "Dessert", urutan = 0))
        val bahanId = db.bahanBakuDao().insertBahan(BahanBaku(nama = "Coklat", satuan = "gram", stok = 500.0, hargaModalPerSatuan = 30.0))
        val menuId = db.menuDao().saveMenuWithResep(null, "Brownies", "Dessert", 22000L, listOf(bahanId to 50.0))
        val addOnId = db.menuDao().saveAddOnWithResep(null, "Keju", 4000L, listOf(bahanId to 10.0))
        val trxId = db.transaksiDao().insertTransaksi(
            Transaksi(
                waktuTransaksi = t1,
                subtotal = 22000L,
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                diskonRupiah = 0L,
                totalBayar = 22000L,
                totalHpp = 8000L,
                metodePembayaran = "Cash",
                uangDiterima = 22000L,
                kembalian = 0L,
                isSynced = false,
                cloudId = "trx-void-1",
                nomorStruk = "Q-999"
            )
        )

        repository.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = emptyList(),
            remoteTransaksi = listOf(
                TransaksiSyncDto(
                    id = "trx-void-1",
                    cloudId = "trx-void-1",
                    nomorStruk = "Q-999",
                    tanggal = t1,
                    waktuTransaksi = t1,
                    totalBayar = 22000L,
                    isVoid = true,
                    alasanVoid = "Salah input",
                    waktuVoid = t1 + 1000L
                )
            )
        )
        val voided = db.transaksiDao().getTransaksiWithDetailsById(trxId)!!.transaksi
        assertTrue(voided.isVoid)
        assertEquals("Salah input", voided.alasanVoid)

        assertFalse(repository.applyRemoteRealtimeDelete("resep_menu", buildJsonObject { }, resolvedLocalId = 0L, resolvedNameKey = ""))
        assertTrue(repository.applyRemoteRealtimeDelete("menus", buildJsonObject { put("id", "r-menu") }, resolvedLocalId = menuId, resolvedNameKey = "Brownies"))
        assertTrue(db.menuDao().getMenuById(menuId) == null)

        assertTrue(repository.applyRemoteRealtimeDelete("add_ons", buildJsonObject { put("nama", "Keju") }, resolvedLocalId = addOnId, resolvedNameKey = "Keju"))
        assertTrue(db.menuDao().getAllAddOnsOnce().isEmpty())

        assertTrue(repository.applyRemoteRealtimeDelete("bahan_baku", buildJsonObject { put("local_id", bahanId) }, resolvedLocalId = 0L, resolvedNameKey = ""))
        assertTrue(db.bahanBakuDao().getAllBahanOnce().isEmpty())

        assertTrue(repository.applyRemoteRealtimeDelete("kategori", buildJsonObject { put("nama", "Dessert") }, resolvedLocalId = katId, resolvedNameKey = "Dessert"))
        assertTrue(db.kategoriDao().getAllKategoriOnce().isEmpty())

        assertTrue(repository.applyRemoteRealtimeDelete("transaksi", buildJsonObject { put("cloud_id", "trx-void-1") }, resolvedLocalId = trxId, resolvedNameKey = "Q-999"))
        assertTrue(db.transaksiDao().getAllTransaksiWithDetailsOnce().isEmpty())
    }

    @Test
    fun `nama pemilik is editable only in OWNER mode and hidden in KARYAWAN mode`() {
        kotlinx.coroutines.runBlocking {
            repository.savePengaturan(
                PengaturanToko(
                    id = 1,
                    namaToko = "Kedai Qilo",
                    namaPemilik = "Pak Budi",
                    activeRole = "KARYAWAN",
                    activeKaryawanNama = "Kasir Sari",
                    ownerPin = "123456",
                    userId = "u-owner-guard",
                    userEmail = "owner@qilo.id"
                )
            )
        }

        val viewModel = PengaturanViewModel(repository)
        composeRule.setContent {
            KopiKasirTheme {
                PengaturanScreen(
                    viewModel = viewModel,
                    onNavigateBack = {},
                    onLogout = {},
                    onCloudLoggedOut = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            viewModel.uiState.value.pengaturan.activeRole == "KARYAWAN"
        }
        composeRule.waitForIdle()

        viewModel.onNamaPemilikChange("Peretas")
        viewModel.updateNamaPemilik("Peretas")
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
        kotlinx.coroutines.runBlocking {
            assertEquals("Pak Budi", repository.getPengaturanOnce().namaPemilik)
        }

        viewModel.openPage(PengaturanPage.PROFIL_TOKO)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("profil_owner_name_input").assertCountEquals(0)
        composeRule.onNodeWithTag("profil_store_name_input").performScrollTo().assertIsDisplayed()

        viewModel.openPage(PengaturanPage.CLOUD_SYNC)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("account_owner_name_row").assertCountEquals(0)

        kotlinx.coroutines.runBlocking {
            repository.switchToOwner("123456")
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("account_owner_name_row").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("account_owner_name_row").performScrollTo().assertIsDisplayed()
        viewModel.openPage(PengaturanPage.PROFIL_TOKO)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profil_owner_name_input").performScrollTo().assertIsDisplayed()

        var ownerNameSaved = false
        viewModel.updateNamaPemilik("Bu Ani") { ownerNameSaved = true }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            ownerNameSaved
        }
        composeRule.waitForIdle()
        val updated = kotlinx.coroutines.runBlocking { repository.getPengaturanOnce() }
        assertEquals("Bu Ani", updated.namaPemilik)
        assertEquals("Bu Ani", updated.activeKaryawanNama)
    }
}
