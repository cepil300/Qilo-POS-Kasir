package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.BahanKategori
import com.example.data.local.entity.BahanSatuan
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.SupabaseManager.toSyncDto
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.ui.screens.BahanScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.BahanViewModel
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
class BahanSatuanSyncTest {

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
    fun `BahanSatuan options and normalize match Web Dashboard standard units`() {
        assertEquals(
            listOf("gram", "kg", "ml", "liter", "pcs", "biji", "pack", "botol", "sachet", "lembar"),
            BahanSatuan.OPTIONS
        )

        assertEquals("gram", BahanSatuan.normalize("gr"))
        assertEquals("gram", BahanSatuan.normalize("G."))
        assertEquals("gram", BahanSatuan.normalize("Grams"))
        assertEquals("kg", BahanSatuan.normalize("kilogram"))
        assertEquals("kg", BahanSatuan.normalize("KG"))
        assertEquals("ml", BahanSatuan.normalize("cc"))
        assertEquals("ml", BahanSatuan.normalize("Mililiter"))
        assertEquals("liter", BahanSatuan.normalize("L"))
        assertEquals("liter", BahanSatuan.normalize("Litre"))
        assertEquals("pcs", BahanSatuan.normalize("PCS"))
        assertEquals("pcs", BahanSatuan.normalize("buah"))
        assertEquals("biji", BahanSatuan.normalize("Biji"))
        assertEquals("biji", BahanSatuan.normalize("butir"))
        assertEquals("pack", BahanSatuan.normalize("bungkus"))
        assertEquals("botol", BahanSatuan.normalize("Botol"))
        assertEquals("botol", BahanSatuan.normalize("btl"))
        assertEquals("sachet", BahanSatuan.normalize("SACHET"))
        assertEquals("lembar", BahanSatuan.normalize("lbr"))
        assertEquals("gram", BahanSatuan.normalize(null))
        assertEquals("gram", BahanSatuan.normalize("   "))

        assertEquals("250 gram", CurrencyFormatter.formatStok(250.0, "gr"))
        assertEquals("2,5 liter", CurrencyFormatter.formatStok(2.5, "L"))
        assertEquals("12 biji", CurrencyFormatter.formatStok(12.0, "Biji"))
    }

    @Test
    fun `SupabaseManager decodes normalized satuan and pushes satuan and stok_minimum`() {
        val rawPayload = """
            [
              {
                "id": "rem-1",
                "user_id": "owner-1",
                "local_id": 1,
                "nama": "Biji Arabika",
                "satuan": "Kilogram",
                "stok": 3.5,
                "harga_modal_satuan": 180000,
                "stok_minimum": 1.0,
                "updated_at": 1799000000000
              },
              {
                "id": "rem-2",
                "user_id": "owner-1",
                "local_id": 2,
                "nama": "Susu Oat",
                "satuan": "L",
                "stok": 10.0,
                "harga_modal_satuan": 35000,
                "stok_minimum": 2.0,
                "updated_at": 1799000000000
              },
              {
                "id": "rem-3",
                "user_id": "owner-1",
                "local_id": 3,
                "nama": "Sirup Vanilla",
                "satuan": "BTL",
                "stok": 4.0,
                "harga_modal_satuan": 95000,
                "stok_minimum": 1.0,
                "updated_at": 1799000000000
              },
              {
                "id": "rem-4",
                "user_id": "owner-1",
                "local_id": 4,
                "nama": "Gula Pasir",
                "satuan": "",
                "stok": 1000.0,
                "harga_modal_satuan": 16,
                "stok_minimum": 250.0,
                "updated_at": 1799000000000
              }
            ]
        """.trimIndent()

        val decoded = json.decodeFromString<List<BahanBakuSyncDto>>(rawPayload)
        assertEquals("kg", decoded[0].satuan)
        assertEquals(1.0, decoded[0].resolvedBatasMinimum(), 1e-6)
        assertEquals("liter", decoded[1].satuan)
        assertEquals(2.0, decoded[1].resolvedBatasMinimum(), 1e-6)
        assertEquals("botol", decoded[2].satuan)
        assertEquals("gram", decoded[3].satuan)
        assertEquals(250.0, decoded[3].resolvedBatasMinimum(), 1e-6)

        val local = BahanBaku(
            id = 55L,
            nama = "Bubuk Matcha",
            satuan = "GR",
            stok = 500.0,
            hargaModalPerSatuan = 240.0,
            batasMinimum = 125.0,
            kategori = BahanKategori.BUBUK_MINUMAN,
            updatedAt = 1_799_100_000_000L
        )
        val dto = local.toSyncDto(userId = "owner-1", remoteId = "rem-55")
        val rawObj = json.encodeToJsonElement(dto).jsonObject
        val transformed = SupabaseManager.transformRowForTable(
            table = "bahan_baku",
            rawRow = rawObj,
            excludedCols = emptySet(),
            isoCols = setOf("updated_at"),
            intCols = setOf("local_id", "harga_modal_satuan"),
            nowMillis = 1_799_100_000_000L
        )

        assertEquals("gram", transformed["satuan"]?.jsonPrimitive?.content)
        assertEquals(125.0, transformed["stok_minimum"]?.jsonPrimitive?.doubleOrNull ?: -1.0, 1e-6)
    }

    @Test
    fun `pull and realtime sync update satuan and stok_minimum even when only those fields change on Web`() = runTest {
        val baseTime = 1_799_200_000_000L
        val userId = "owner-satuan-sync"
        repo.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )

        val lokal = repo.tambahAtauRestockBahan(
            nama = "Susu Full Cream",
            satuan = "ml",
            jumlahStok = 5000.0,
            totalHargaBeli = 100_000.0,
            batasMinimum = 500.0
        )
        repo.clearBahanPendingPush(lokal.id, lokal.updatedAt, userId)
        val syncedBahan = db.bahanBakuDao().getBahanById(lokal.id)!!

        // 1. Web pull changes ONLY satuan ("ml" -> "liter" sent as "L") and stok_minimum (500 -> 2) with SAME updated_at
        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = listOf(
                BahanBakuSyncDto(
                    id = "rem-susu",
                    userId = userId,
                    localId = syncedBahan.id,
                    nama = syncedBahan.nama,
                    satuan = "L",
                    stok = 5000.0,
                    hargaModalPerSatuan = 20.0,
                    stokMinimum = 2.0,
                    batasMinimum = 500.0,
                    updatedAt = syncedBahan.updatedAt
                )
            ),
            fetchStatus = CloudFetchStatus(bahanSucceeded = true)
        )

        val afterPull = db.bahanBakuDao().getBahanById(lokal.id)!!
        assertEquals("liter", afterPull.satuan)
        assertEquals(2.0, afterPull.batasMinimum, 1e-6)

        // 2. Realtime update from Web changes ONLY satuan ("liter" -> "botol") with updated_at = 0L
        val acceptedSatuanOnly = repo.handleRealtimeBahanUpdate(
            BahanBakuSyncDto(
                id = "rem-susu",
                userId = userId,
                localId = syncedBahan.id,
                nama = syncedBahan.nama,
                satuan = "Botol",
                stok = 5000.0,
                hargaModalPerSatuan = 20.0,
                stokMinimum = 2.0,
                updatedAt = 0L
            )
        )
        assertTrue(acceptedSatuanOnly)
        assertEquals("botol", db.bahanBakuDao().getBahanById(lokal.id)!!.satuan)

        // 3. Realtime update from Web changes ONLY stok_minimum (2.0 -> 3.0) with same timestamp
        val acceptedThresholdOnly = repo.handleRealtimeBahanUpdate(
            BahanBakuSyncDto(
                id = "rem-susu",
                userId = userId,
                localId = syncedBahan.id,
                nama = syncedBahan.nama,
                satuan = "botol",
                stok = 5000.0,
                hargaModalPerSatuan = 20.0,
                stokMinimum = 3.0,
                updatedAt = afterPull.updatedAt
            )
        )
        assertTrue(acceptedThresholdOnly)
        assertEquals(3.0, db.bahanBakuDao().getBahanById(lokal.id)!!.batasMinimum, 1e-6)

        // 4. Local edit marks pending push -> realtime metadata overwrite must be blocked until push completes
        repo.updateBahan(
            db.bahanBakuDao().getBahanById(lokal.id)!!.copy(
                satuan = "pack",
                batasMinimum = 4.0
            )
        )
        val blockedWhilePending = repo.handleRealtimeBahanUpdate(
            BahanBakuSyncDto(
                id = "rem-susu",
                userId = userId,
                localId = syncedBahan.id,
                nama = syncedBahan.nama,
                satuan = "lembar",
                stok = 5000.0,
                hargaModalPerSatuan = 20.0,
                stokMinimum = 1.0,
                updatedAt = 0L
            )
        )
        assertFalse(blockedWhilePending)
        val stillLocal = db.bahanBakuDao().getBahanById(lokal.id)!!
        assertEquals("pack", stillLocal.satuan)
        assertEquals(4.0, stillLocal.batasMinimum, 1e-6)
    }

    @Test
    fun `bahanScreen and viewModel normalize satuan, expose all 10 standard units, and persist edits`() = runTest {
        repo.savePengaturan(PengaturanToko(activeRole = "OWNER"))
        // Seed legacy alias "gr" directly via DAO to verify UI normalizes display and Edit preselection
        val insertedId = db.bahanBakuDao().insertBahan(
            BahanBaku(
                nama = "Kopi House Blend",
                satuan = "gr",
                stok = 1000.0,
                hargaModalPerSatuan = 250.0,
                batasMinimum = 200.0,
                kategori = BahanKategori.BAHAN_UTAMA,
                updatedAt = 1_799_300_000_000L
            )
        )

        val viewModel = BahanViewModel(repo)
        val collectJob = launch(testDispatcher) { viewModel.uiState.collect() }

        composeRule.setContent {
            KopiKasirTheme {
                BahanScreen(viewModel = viewModel)
            }
        }

        awaitCondition { viewModel.uiState.value.allBahan.size == 1 }
        composeRule.waitForIdle()

        // Item card displays normalized "1.000 gram" (not "gr")
        composeRule.onNodeWithText("1.000 gram", substring = true).assertIsDisplayed()

        // Edit dialog shows all 10 standard units and updates selected unit cleanly
        composeRule.onNodeWithTag("edit_bahan_$insertedId").performClick()
        composeRule.waitForIdle()

        BahanSatuan.OPTIONS.forEach { unit ->
            composeRule.onNodeWithTag("dialog_edit_bahan_satuan_$unit").performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithTag("dialog_edit_bahan_satuan_botol").performScrollTo().performClick()
        composeRule.onNodeWithTag("dialog_edit_bahan_confirm").performClick()

        awaitCondition {
            viewModel.uiState.value.allBahan.firstOrNull { it.id == insertedId }?.satuan == "botol"
        }
        assertEquals("botol", db.bahanBakuDao().getBahanById(insertedId)?.satuan)

        // Open Add Bahan form in portrait and verify dropdown contains standardized units (e.g. liter, biji, sachet, lembar)
        composeRule.onNodeWithTag("stok_portrait_input_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bahan_satuan_dropdown").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("satuan_option_liter").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("satuan_option_biji").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("satuan_option_sachet").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("satuan_option_lembar").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("satuan_option_liter").performScrollTo().performClick()
        awaitCondition { viewModel.uiState.value.satuanInput == "liter" }
        assertEquals("liter", viewModel.uiState.value.satuanInput)

        // ViewModel normalizes programmatic alias input too
        viewModel.onSatuanChange("Kilogram")
        awaitAsync { viewModel.uiState.value.satuanInput == "kg" }
        assertEquals("kg", viewModel.uiState.value.satuanInput)

        collectJob.cancel()
    }
}
