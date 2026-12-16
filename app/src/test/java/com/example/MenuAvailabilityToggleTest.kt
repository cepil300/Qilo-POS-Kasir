package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.HoldOrderItemDraft
import com.example.data.local.entity.Menu
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.repository.PosRepository
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.MenuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MenuAvailabilityToggleTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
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
            shiftDao = db.shiftDao(),
            resetAllDatabaseAction = { db.resetAndReseedDatabase() }
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `migration 28 to 29 adds is_available default 1 safely and is idempotent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_28_29_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(28) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `menu` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `cloudId` TEXT NOT NULL,
                                `nama` TEXT NOT NULL,
                                `kategori` TEXT NOT NULL,
                                `hargaJual` INTEGER NOT NULL,
                                `isActive` INTEGER NOT NULL,
                                `hasAddOn` INTEGER NOT NULL,
                                `isProdukJadi` INTEGER NOT NULL,
                                `stokLangsung` REAL NOT NULL,
                                `stokMinimumLangsung` REAL NOT NULL,
                                `hppLangsung` INTEGER NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `menu` (
                                `id`, `cloudId`, `nama`, `kategori`, `hargaJual`, `isActive`,
                                `hasAddOn`, `isProdukJadi`, `stokLangsung`, `stokMinimumLangsung`, `hppLangsung`, `updatedAt`
                            ) VALUES (1, 'cloud-m-1', 'Americano', 'Kopi', 20000, 1, 0, 0, 0.0, 5.0, 0, 1700000000000)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_28_29.migrate(rawDb)
        // Running a second time must not fail if column already exists
        AppDatabase.MIGRATION_28_29.migrate(rawDb)

        rawDb.query("SELECT nama, is_available FROM menu WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Americano", cursor.getString(0))
            assertEquals(1, cursor.getInt(1))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    private fun awaitCondition(condition: () -> Boolean) {
        repeat(120) {
            if (condition()) return
            Thread.sleep(25L)
        }
    }

    @Test
    fun `menu toggle flips availability, sorts OFF menus to bottom, and preserves state on edit`() = runTest {
        val bahan = repo.tambahAtauRestockBahan("Biji Kopi", "gram", 1000.0, 100000.0)
        val latteId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Caffe Latte",
            kategori = "Kopi",
            hargaJual = 25000L,
            komposisi = listOf(bahan.id to 18.0)
        )
        val americanoId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Americano",
            kategori = "Kopi",
            hargaJual = 18000L,
            komposisi = listOf(bahan.id to 18.0)
        )

        val menuVm = MenuViewModel(repo)
        val collectJob = launch(testDispatcher) { menuVm.uiState.collect {} }
        try {
            awaitCondition { menuVm.uiState.value.menuList.size == 2 }
            advanceUntilIdle()

            // Initially alphabetical within Kopi: Americano, Caffe Latte (both ON)
            assertEquals(listOf("Americano", "Caffe Latte"), menuVm.uiState.value.menuList.map { it.menu.nama })
            assertTrue(menuVm.uiState.value.menuList.all { it.menu.isAvailable })

            // Toggle Americano OFF -> should drop below Caffe Latte
            val americanoMwr = menuVm.uiState.value.menuList.first { it.menu.id == americanoId }
            menuVm.toggleMenuAvailability(americanoMwr)
            awaitCondition {
                menuVm.uiState.value.menuList.firstOrNull { it.menu.id == americanoId }?.menu?.isAvailable == false
            }
            advanceUntilIdle()

            assertEquals(listOf("Caffe Latte", "Americano"), menuVm.uiState.value.menuList.map { it.menu.nama })
            assertTrue(menuVm.uiState.value.menuList.first { it.menu.id == latteId }.menu.isAvailable)
            assertFalse(menuVm.uiState.value.menuList.first { it.menu.id == americanoId }.menu.isAvailable)

            // Editing Americano should preserve isAvailable = false
            repo.saveMenuWithResep(
                menuId = americanoId,
                nama = "Americano Hot",
                kategori = "Kopi",
                hargaJual = 19000L,
                komposisi = listOf(bahan.id to 18.0)
            )
            awaitCondition {
                menuVm.uiState.value.menuList.firstOrNull { it.menu.id == americanoId }?.menu?.nama == "Americano Hot"
            }
            advanceUntilIdle()
            val updatedAmericano = menuVm.uiState.value.menuList.first { it.menu.id == americanoId }
            assertFalse(updatedAmericano.menu.isAvailable)
            assertEquals(listOf("Caffe Latte", "Americano Hot"), menuVm.uiState.value.menuList.map { it.menu.nama })

            // Toggle Americano Hot back ON -> returns to alphabetical position at top
            menuVm.toggleMenuAvailability(updatedAmericano)
            awaitCondition {
                menuVm.uiState.value.menuList.firstOrNull { it.menu.id == americanoId }?.menu?.isAvailable == true
            }
            advanceUntilIdle()
            assertTrue(menuVm.uiState.value.menuList.first { it.menu.id == americanoId }.menu.isAvailable)
            assertEquals(listOf("Americano Hot", "Caffe Latte"), menuVm.uiState.value.menuList.map { it.menu.nama })
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `kasir hides OFF menus even with stock available and blocks direct or hold-order add`() = runTest {
        val bahan = repo.tambahAtauRestockBahan("Matcha Powder", "gram", 500.0, 250000.0)
        val onMenuId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Matcha Latte",
            kategori = "Non-Kopi",
            hargaJual = 26000L,
            komposisi = listOf(bahan.id to 10.0)
        )
        val offMenuId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Air Mineral",
            kategori = "Minuman",
            hargaJual = 6000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 50.0,
            stokMinimumLangsung = 5.0,
            hppLangsung = 3000L
        )

        repo.toggleMenuAvailability(offMenuId, false)

        val kasirVm = KasirViewModel(repo)
        val collectJob = launch(testDispatcher) { kasirVm.uiState.collect {} }
        try {
            awaitCondition { kasirVm.uiState.value.allMenus.size == 2 && kasirVm.uiState.value.menuCards.isNotEmpty() }
            advanceUntilIdle()

            val displayedNames = kasirVm.uiState.value.menuCards.map { it.menuWithResep.menu.nama }
            assertEquals(listOf("Matcha Latte"), displayedNames)
            assertFalse(kasirVm.uiState.value.categories.contains("Minuman"))

            val offMenuWithResep = kasirVm.uiState.value.allMenus.first { it.menu.id == offMenuId }
            val (canAdd, reason) = kasirVm.canAddWithAddOns(offMenuWithResep, emptyList(), 1)
            assertFalse(canAdd)
            assertTrue(reason?.contains("tidak dijual") == true)

            // Resuming a hold order containing an OFF menu flags it as unavailable
            val holdDrafts = listOf(
                HoldOrderItemDraft(
                    menuId = offMenuId,
                    namaMenu = "Air Mineral",
                    hargaMenu = 6000L,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 2
                ),
                HoldOrderItemDraft(
                    menuId = onMenuId,
                    namaMenu = "Matcha Latte",
                    hargaMenu = 26000L,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 1
                )
            )
            kasirVm.resumeHoldOrder(
                HoldOrder(
                    id = 99L,
                    namaPelangganAtauMeja = "Test",
                    itemsJson = HoldOrderItemDraft.toJson(holdDrafts),
                    totalEstimasi = 38000L
                )
            )
            awaitCondition { kasirVm.uiState.value.cartItems.isNotEmpty() }
            advanceUntilIdle()
            assertEquals(listOf("Matcha Latte"), kasirVm.uiState.value.cartItems.map { it.menuWithResep.menu.nama })
            assertTrue(kasirVm.uiState.value.holdResumeOutOfStockItems.any { it.contains("Air Mineral") })
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `supabase menu sync dto and mergeRemoteMenus sync is_available bidirectionally`() = runTest {
        val localMenu = Menu(
            id = 5L,
            cloudId = "cloud-menu-5",
            nama = "Es Kopi Susu",
            kategori = "Kopi",
            hargaJual = 20000L,
            isActive = true,
            isAvailable = false,
            updatedAt = 1796081000000L
        )
        val dto = with(SupabaseManager) {
            localMenu.toSyncDto(
                userId = "user-123",
                remoteId = "cloud-menu-5",
                effectiveHpp = 8000L
            )
        }
        assertFalse(dto.isAvailable)

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val serialized = json.encodeToString(dto)
        assertTrue(serialized.contains("\"is_available\":false"))

        val decodedLegacy = json.decodeFromString<MenuSyncDto>(
            """{"id":"cloud-legacy","user_id":"user-123","nama":"Americano","harga_jual":18000}"""
        )
        assertTrue(decodedLegacy.isAvailable)

        val remoteDisabled = MenuSyncDto(
            id = "cloud-remote-off",
            userId = "user-123",
            cloudId = "cloud-remote-off",
            nama = "Croissant",
            kategori = "Makanan",
            hargaJual = 22000L,
            isActive = true,
            isAvailable = false,
            isProdukJadi = true,
            stokLangsung = 10.0,
            updatedAt = 1796082000000L
        )
        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = listOf(remoteDisabled),
            remoteBahan = emptyList(),
            forceMasterOverwrite = true
        )
        val merged = db.menuDao().getMenuByNamaIgnoreCase("Croissant")
        assertTrue(merged != null)
        assertFalse(merged!!.isAvailable)
    }
}
