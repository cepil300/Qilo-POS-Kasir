package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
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
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.BahanKategori
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.SupabaseManager.toSyncDto
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.ui.screens.BahanScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.BahanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
class BahanKategoriFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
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
            shiftDao = db.shiftDao(),
            resetAllDatabaseAction = { db.resetAndReseedDatabase() }
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitCondition(condition: () -> Boolean) {
        repeat(120) {
            if (condition()) return
            Thread.sleep(25L)
        }
    }

    private suspend fun awaitAsync(condition: () -> Boolean) {
        kotlinx.coroutines.withContext(Dispatchers.Default) {
            repeat(120) {
                if (condition()) return@withContext
                kotlinx.coroutines.delay(25L)
            }
        }
    }

    @Test
    fun `migration 29 to 30 adds kategori with default Bahan Utama safely and idempotently`() {
        val dbName = "migration_29_30_bahan_kategori_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(29) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `bahan_baku` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `nama` TEXT NOT NULL,
                                `satuan` TEXT NOT NULL,
                                `stok` REAL NOT NULL,
                                `hargaModalPerSatuan` REAL NOT NULL,
                                `batasMinimum` REAL NOT NULL,
                                `pakaiKemasan` INTEGER NOT NULL,
                                `namaKemasan` TEXT NOT NULL,
                                `isiPerKemasan` REAL NOT NULL,
                                `updatedAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `bahan_baku` (
                                `id`, `nama`, `satuan`, `stok`, `hargaModalPerSatuan`,
                                `batasMinimum`, `pakaiKemasan`, `namaKemasan`, `isiPerKemasan`, `updatedAt`
                            ) VALUES (1, 'Susu Full Cream', 'ml', 1000.0, 20.0, 200.0, 0, 'Kemasan', 1.0, 1700000000000)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_29_30.migrate(rawDb)
        AppDatabase.MIGRATION_29_30.migrate(rawDb)

        rawDb.query("SELECT nama, stok, kategori FROM bahan_baku WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Susu Full Cream", cursor.getString(0))
            assertEquals(1000.0, cursor.getDouble(1), 0.001)
            assertEquals("Bahan Utama", cursor.getString(2))
        }
        rawDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `viewModel filters by category and saves or updates ingredient category`() = runTest(testDispatcher) {
        repo.savePengaturan(PengaturanToko(activeRole = "OWNER"))
        val viewModel = BahanViewModel(repo)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        viewModel.onNamaChange("Gula Aren Cair")
        viewModel.onSatuanChange("ml")
        viewModel.onKategoriInputChange(BahanKategori.PEMANIS)
        viewModel.onJumlahStokChange("1000")
        viewModel.onTotalHargaBeliChange("35000")
        viewModel.onBatasMinimumChange("200")
        awaitAsync { viewModel.uiState.value.namaInput == "Gula Aren Cair" }
        viewModel.simpanBahanBaru()
        awaitAsync { viewModel.uiState.value.allBahan.any { it.nama == "Gula Aren Cair" } }

        viewModel.onNamaChange("Cup 16oz")
        viewModel.onSatuanChange("pcs")
        viewModel.onKategoriInputChange(BahanKategori.PENDUKUNG_DAN_CUP)
        viewModel.onJumlahStokChange("100")
        viewModel.onTotalHargaBeliChange("85000")
        viewModel.onBatasMinimumChange("20")
        awaitAsync { viewModel.uiState.value.namaInput == "Cup 16oz" }
        viewModel.simpanBahanBaru()
        awaitAsync { viewModel.uiState.value.allBahan.size == 2 }

        assertEquals(BahanKategori.DEFAULT, viewModel.uiState.value.kategoriInput)
        assertEquals(2, viewModel.uiState.value.filteredBahan.size)

        viewModel.onSelectKategoriFilter(BahanKategori.PEMANIS)
        awaitAsync { viewModel.uiState.value.filteredBahan.size == 1 }
        assertEquals(1, viewModel.uiState.value.filteredBahan.size)
        assertEquals("Gula Aren Cair", viewModel.uiState.value.filteredBahan.first().nama)
        assertEquals(BahanKategori.PEMANIS, viewModel.uiState.value.filteredBahan.first().kategori)

        val cup = viewModel.uiState.value.allBahan.first { it.nama == "Cup 16oz" }
        viewModel.updateBahan(
            bahan = cup,
            nama = cup.nama,
            satuan = cup.satuan,
            stok = cup.stok,
            hargaModalPerSatuan = cup.hargaModalPerSatuan,
            batasMinimum = cup.batasMinimum,
            kategori = BahanKategori.SYRUP_DAN_SAUS
        )
        awaitAsync {
            viewModel.uiState.value.allBahan.firstOrNull { it.id == cup.id }?.kategori == BahanKategori.SYRUP_DAN_SAUS
        }

        viewModel.onSelectKategoriFilter(BahanKategori.SYRUP_DAN_SAUS)
        awaitAsync {
            viewModel.uiState.value.selectedKategoriFilter == BahanKategori.SYRUP_DAN_SAUS &&
                viewModel.uiState.value.filteredBahan.size == 1 &&
                viewModel.uiState.value.filteredBahan.firstOrNull()?.nama == "Cup 16oz"
        }
        assertEquals(1, viewModel.uiState.value.filteredBahan.size)
        assertEquals("Cup 16oz", viewModel.uiState.value.filteredBahan.first().nama)

        viewModel.onSelectKategoriFilter(BahanKategori.SEMUA)
        awaitAsync { viewModel.uiState.value.filteredBahan.size == 2 }
        assertEquals(2, viewModel.uiState.value.filteredBahan.size)

        collectJob.cancel()
    }

    @Test
    fun `supabase dto and repository merge sync kategori two way and handle missing remote kategori`() = runTest {
        repo.savePengaturan(PengaturanToko(userId = "local-skip", activeRole = "OWNER"))

        val localSirup = BahanBaku(
            id = 10L,
            nama = "Sirup Caramel",
            satuan = "ml",
            stok = 750.0,
            hargaModalPerSatuan = 90.0,
            batasMinimum = 150.0,
            kategori = BahanKategori.SYRUP_DAN_SAUS,
            updatedAt = 1_796_300_000_000L
        )
        val dto = localSirup.toSyncDto(userId = "user-cloud", remoteId = "rem-10")
        val obj = json.encodeToJsonElement(dto).jsonObject
        assertEquals(BahanKategori.SYRUP_DAN_SAUS, obj["kategori"]?.jsonPrimitive?.content)

        val legacyJson = """
            {
              "id": "rem-legacy",
              "user_id": "user-cloud",
              "local_id": 11,
              "nama": "Gula Pasir",
              "satuan": "gram",
              "stok": 2000.0,
              "harga_modal_satuan": 16,
              "batas_minimum": 300.0,
              "updated_at": 1796300100000
            }
        """.trimIndent()
        val decodedLegacy = json.decodeFromString<BahanBakuSyncDto>(legacyJson)
        assertEquals("", decodedLegacy.kategori)

        val insertedLocal = repo.tambahAtauRestockBahan(
            nama = "Bubuk Coklat",
            satuan = "gram",
            jumlahStok = 500.0,
            totalHargaBeli = 50000.0,
            kategori = BahanKategori.BUBUK_MINUMAN
        )

        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = listOf(
                decodedLegacy,
                BahanBakuSyncDto(
                    id = "rem-10",
                    userId = "user-cloud",
                    localId = 0L,
                    nama = "Sirup Caramel",
                    satuan = "ml",
                    stok = 750.0,
                    hargaModalPerSatuan = 90.0,
                    batasMinimum = 150.0,
                    kategori = BahanKategori.SYRUP_DAN_SAUS,
                    updatedAt = 1_796_300_200_000L
                ),
                BahanBakuSyncDto(
                    id = "rem-bubuk",
                    userId = "user-cloud",
                    localId = insertedLocal.id,
                    nama = "Bubuk Coklat",
                    satuan = "gram",
                    stok = 600.0,
                    hargaModalPerSatuan = 100.0,
                    batasMinimum = 100.0,
                    kategori = "",
                    updatedAt = insertedLocal.updatedAt + 50_000L
                )
            ),
            fetchStatus = CloudFetchStatus(bahanSucceeded = true)
        )

        val allBahan = db.bahanBakuDao().getAllBahanOnce()
        val gulaPasir = allBahan.first { it.nama == "Gula Pasir" }
        val sirup = allBahan.first { it.nama == "Sirup Caramel" }
        val bubuk = allBahan.first { it.nama == "Bubuk Coklat" }

        assertEquals(BahanKategori.DEFAULT, gulaPasir.kategori)
        assertEquals(BahanKategori.SYRUP_DAN_SAUS, sirup.kategori)
        assertEquals(BahanKategori.BUBUK_MINUMAN, bubuk.kategori)
    }

    @Test
    fun `bahanScreen renders borderless category filter chips, item labels, and edit selector`() = runTest {
        repo.savePengaturan(PengaturanToko(activeRole = "OWNER"))
        val pemanis = repo.tambahAtauRestockBahan(
            nama = "Susu Kental Manis",
            satuan = "gram",
            jumlahStok = 500.0,
            totalHargaBeli = 15000.0,
            kategori = BahanKategori.PEMANIS
        )
        val bubuk = repo.tambahAtauRestockBahan(
            nama = "Bubuk Taro",
            satuan = "gram",
            jumlahStok = 400.0,
            totalHargaBeli = 40000.0,
            kategori = BahanKategori.BUBUK_MINUMAN
        )
        val viewModel = BahanViewModel(repo)

        composeRule.setContent {
            KopiKasirTheme {
                BahanScreen(viewModel = viewModel)
            }
        }

        awaitCondition { viewModel.uiState.value.allBahan.size == 2 }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("bahan_kategori_filter_row").assertIsDisplayed()
        composeRule.onNodeWithTag("bahan_kategori_filter_semua").assertIsDisplayed()
        composeRule.onNodeWithTag("bahan_kategori_filter_pemanis").assertIsDisplayed()
        // First alphabetical item ("Bubuk Taro") and its category label are immediately visible
        composeRule.onNodeWithTag("bahan_item_kategori_${bubuk.id}").assertIsDisplayed()

        // Filter to Pemanis: Susu Kental Manis & its category label become visible, Bubuk Taro disappears
        composeRule.onNodeWithTag("bahan_kategori_filter_pemanis").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Susu Kental Manis").assertIsDisplayed()
        composeRule.onNodeWithTag("bahan_item_kategori_${pemanis.id}").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Bubuk Taro").fetchSemanticsNodes().isEmpty())

        // Open Edit dialog and verify category selector updates the category
        composeRule.onNodeWithTag("edit_bahan_${pemanis.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dialog_edit_bahan_kategori_syrup_saus").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_edit_bahan_kategori_syrup_saus").performClick()
        composeRule.onNodeWithTag("dialog_edit_bahan_confirm").performClick()

        awaitCondition {
            viewModel.uiState.value.allBahan.firstOrNull { it.id == pemanis.id }?.kategori == BahanKategori.SYRUP_DAN_SAUS
        }
        assertEquals(
            BahanKategori.SYRUP_DAN_SAUS,
            db.bahanBakuDao().getBahanById(pemanis.id)?.kategori
        )

        // Open Add Bahan form in portrait and verify category options exist
        composeRule.onNodeWithTag("stok_portrait_input_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bahan_kategori_option_pemanis").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bahan_kategori_option_pendukung_cup").performScrollTo().assertIsDisplayed()
    }
}
