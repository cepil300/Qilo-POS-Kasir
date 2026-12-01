package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.OpnameBahanEntry
import com.example.data.local.dao.OpnameProdukEntry
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.Menu
import com.example.data.repository.PosRepository
import com.example.ui.components.NegativeStockWarningCard
import com.example.ui.components.buildNegativeStockWarnings
import com.example.ui.theme.KopiKasirTheme
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NegativeStockSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository

    @Before
    fun setup() {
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
            shiftDao = db.shiftDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun negativeServerStockFromRpc_persistsInRoom_buildsExactWarning_andResolvesOnRestockOrOpname() = runTest {
        val susu = repo.tambahAtauRestockBahan(
            nama = "Susu UHT",
            satuan = "ml",
            jumlahStok = 100.0,
            totalHargaBeli = 2000.0,
            batasMinimum = 50.0
        )
        val airMineralId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Air Mineral",
            kategori = "Minuman",
            hargaJual = 5000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 1.0,
            stokMinimumLangsung = 2.0,
            hppLangsung = 2500L
        )

        // Simulasikan kembalian negatif dari RPC sesuaikan_stok_bahan (-150 ml) & sesuaikan_stok_menu (-1 pcs)
        repo.updateLocalBahanStokFromServer(bahanId = susu.id, newStock = -150.0)
        repo.updateLocalMenuStokFromServer(menuId = airMineralId, newStock = -1.0)

        val storedSusu = db.bahanBakuDao().getBahanById(susu.id)!!
        val storedAir = db.menuDao().getMenuById(airMineralId)!!
        assertEquals(-150.0, storedSusu.stok, 1e-6)
        assertEquals(-1.0, storedAir.stokLangsung, 1e-6)

        val warnings = buildNegativeStockWarnings(
            bahanList = repo.getAllBahanOnce(),
            menuList = repo.getAllMenusOnce()
        )
        assertEquals(2, warnings.size)
        assertEquals(
            "Peringatan Selisih Offline: Stok Air Mineral minus (-1 pcs). Harap cek fisik barang atau sesuaikan stok.",
            warnings[0].warningMessage
        )
        assertEquals(
            "Peringatan Selisih Offline: Stok Susu UHT minus (-150 ml). Harap cek fisik barang atau sesuaikan stok.",
            warnings[1].warningMessage
        )

        // Restock bahan dari -150 ml sebanyak +500 ml (Rp 10.000) -> stok baru = 350 ml & modal baru = 10000 / 500 = 20
        val restockedSusu = repo.restockBahanById(susu.id, 500.0, 10000.0)
        assertEquals(350.0, restockedSusu.stok, 1e-6)
        assertEquals(20.0, restockedSusu.hargaModalPerSatuan, 1e-6)

        // Stock opname produk jadi dari -1 pcs menjadi 0 pcs menghasilkan delta +1 pcs dan menghapus peringatan
        val opnameCount = repo.stockOpnameMassal(
            bahanEntries = emptyList<OpnameBahanEntry>(),
            produkEntries = listOf(OpnameProdukEntry(menuId = airMineralId, stokFisik = 0.0))
        )
        assertEquals(1, opnameCount)
        assertEquals(0.0, db.menuDao().getMenuById(airMineralId)!!.stokLangsung, 1e-6)
        val latestOpnameLog = db.bahanBakuDao().getAllLogStokOnce().last { it.tipeAksi == "OPNAME" }
        assertEquals(-1.0, latestOpnameLog.stokSebelum, 1e-6)
        assertEquals(0.0, latestOpnameLog.stokSesudah, 1e-6)
        assertEquals(1.0, latestOpnameLog.jumlahTambah, 1e-6)

        val remainingWarnings = buildNegativeStockWarnings(
            bahanList = repo.getAllBahanOnce(),
            menuList = repo.getAllMenusOnce()
        )
        assertTrue(remainingWarnings.isEmpty())
    }

    @Test
    fun formatNumber_avoidsNegativeZeroAndFormatsNegativeStock() {
        assertEquals("0", CurrencyFormatter.formatNumber(-0.0))
        assertEquals("0", CurrencyFormatter.formatNumber(-1e-9))
        assertEquals("-1 pcs", CurrencyFormatter.formatStok(-1.0, "pcs"))
        assertEquals("-150 ml", CurrencyFormatter.formatStok(-150.0, "ml"))
    }

    @Test
    fun negativeStockWarningCard_displaysExactIndonesianMessageAndTriggersAction() {
        val warnings = buildNegativeStockWarnings(
            bahanList = listOf(
                BahanBaku(
                    id = 1L,
                    nama = "Susu UHT",
                    satuan = "ml",
                    stok = -150.0,
                    hargaModalPerSatuan = 20.0
                )
            ),
            menuList = listOf(
                Menu(
                    id = 2L,
                    nama = "Air Mineral",
                    kategori = "Minuman",
                    hargaJual = 5000L,
                    isProdukJadi = true,
                    stokLangsung = -1.0
                )
            )
        )

        var clicked = false
        composeRule.setContent {
            KopiKasirTheme {
                NegativeStockWarningCard(
                    items = warnings,
                    actionLabel = "Cek Stok",
                    onActionClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("negative_stock_warning_card").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Peringatan Selisih Offline: Stok Susu UHT minus (-150 ml). Harap cek fisik barang atau sesuaikan stok."
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Peringatan Selisih Offline: Stok Air Mineral minus (-1 pcs). Harap cek fisik barang atau sesuaikan stok."
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("negative_stock_warning_action_button").performClick()
        assertTrue(clicked)
    }
}
