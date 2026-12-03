package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.PengaturanToko
import com.example.data.repository.PosRepository
import com.example.ui.viewmodel.MenuItemType
import com.example.ui.viewmodel.MenuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MenuAndResetFixTest {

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
    fun `resetAllDatabase preserves login session and wipes all database items`() = runTest {
        repo.savePengaturan(
            PengaturanToko(
                userId = "local-skip-test-user",
                userEmail = "owner@qilo.test",
                username = "ownerqilo",
                namaToko = "Kedai Lama",
                footerStruk = "Footer Lama",
                pajakPersen = 10.0,
                ownerPin = "123456",
                activeRole = "KARYAWAN",
                activeKaryawanNama = "Budi"
            )
        )
        repo.addKategori("Signature")
        val bahan = repo.tambahAtauRestockBahan("Kopi Arabika", "gram", 1000.0, 150000.0)
        val addOnId = repo.saveAddOnWithResep(null, "Extra Shot", 6000L, listOf(bahan.id to 18.0))
        val menuId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Es Kopi Susu",
            kategori = "Signature",
            hargaJual = 22000L,
            komposisi = listOf(bahan.id to 18.0),
            hasAddOn = true,
            allowedAddOnIds = listOf(addOnId)
        )
        repo.insertKaryawan(Karyawan(nama = "Budi", pin = "1234", isActive = true))
        repo.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = "Es Kopi Susu",
                    hargaMenu = 22000L,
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
            uangDiterimaInput = 50000L,
            namaPelanggan = "Pelanggan",
            holdOrderId = null
        )

        val resetRes = repo.resetAllDatabase()
        assertTrue(resetRes.isSuccess)

        val afterPengaturan = repo.getPengaturanOnce()
        assertEquals("local-skip-test-user", afterPengaturan.userId)
        assertEquals("owner@qilo.test", afterPengaturan.userEmail)
        assertEquals("ownerqilo", afterPengaturan.username)
        assertEquals("123456", afterPengaturan.ownerPin)
        assertEquals("OWNER", afterPengaturan.activeRole)
        assertEquals("Qilo", afterPengaturan.namaToko)
        assertEquals(0.0, afterPengaturan.pajakPersen, 0.001)

        assertTrue(repo.getAllMenusOnce().isEmpty())
        assertTrue(db.menuDao().getAllAddOnsOnce().isEmpty())
        assertTrue(repo.getAllBahanOnce().isEmpty())
        assertTrue(repo.getAllKaryawanOnce().isEmpty())
        assertTrue(repo.getAllTransaksiWithDetailsOnce().isEmpty())
        assertEquals(listOf("Kopi", "Non-Kopi", "Makanan"), repo.getAllKategoriOnce().map { it.nama })
    }

    @Test
    fun `menu viewModel syncs formType with active catalog tab`() = runTest {
        val viewModel = MenuViewModel(repo)
        val collectJob = launch(testDispatcher) {
            viewModel.uiState.collect {}
        }

        val initial = viewModel.uiState.first()
        assertEquals(MenuItemType.MENU_UTAMA, initial.activeListTab)
        assertEquals(MenuItemType.MENU_UTAMA, initial.formType)

        viewModel.onNamaChange("Draft Menu")
        viewModel.onActiveListTabChange(MenuItemType.ADD_ON)

        val addOnState = viewModel.uiState.first { it.activeListTab == MenuItemType.ADD_ON }
        assertEquals(MenuItemType.ADD_ON, addOnState.activeListTab)
        assertEquals(MenuItemType.ADD_ON, addOnState.formType)
        assertEquals("", addOnState.namaInput)

        viewModel.onNamaChange("Extra Espresso")
        viewModel.onActiveListTabChange(MenuItemType.MENU_UTAMA)

        val menuState = viewModel.uiState.first { it.activeListTab == MenuItemType.MENU_UTAMA }
        assertEquals(MenuItemType.MENU_UTAMA, menuState.activeListTab)
        assertEquals(MenuItemType.MENU_UTAMA, menuState.formType)
        assertEquals("", menuState.namaInput)

        collectJob.cancel()
    }

    @Test
    fun `menu viewModel starts with empty ingredient selection and resets after adding ingredient`() = runTest {
        val bahan = repo.tambahAtauRestockBahan("Susu Segar", "ml", 1000.0, 25000.0)
        val viewModel = MenuViewModel(repo)
        val collectJob = launch(testDispatcher) {
            viewModel.uiState.collect {}
        }

        val loaded = viewModel.uiState.first { it.allBahan.isNotEmpty() }
        assertNull(loaded.selectedBahanForAdd)

        viewModel.onSelectBahanForRecipe(bahan)
        val selected = viewModel.uiState.first { it.selectedBahanForAdd?.id == bahan.id }
        assertEquals(bahan.id, selected.selectedBahanForAdd?.id)

        viewModel.onTakaranChange("120")
        viewModel.addIngredientToRecipe()

        val afterAdd = viewModel.uiState.first { it.resepDraft.size == 1 }
        assertNull(afterAdd.selectedBahanForAdd)
        assertEquals("", afterAdd.takaranInput)

        collectJob.cancel()
    }
}
