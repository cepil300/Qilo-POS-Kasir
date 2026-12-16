package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SupabaseManager
import com.example.data.repository.CloudFetchStatus
import com.example.data.repository.PosRepository
import com.example.ui.screens.MenuScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.MenuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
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
class MenuEyeIconSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        PendingSyncStore.clearAllForTest()
        SupabaseManager.clearCachedSchemaAdaptationsForTest()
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
        repo.menuAvailabilityPushOverrideForTest = null
        repo.isOnlineOverrideForTest = null
        PendingSyncStore.clearAllForTest()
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
    fun `eye icon tap pushes is_available and updated_at to Supabase immediately and keeps pending offline`() = runTest {
        val userId = "owner-menu-eye-sync"
        repo.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = 1_799_400_000_000L
            )
        )
        val menuId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Es Matcha Oat",
            kategori = "Non-Kopi",
            hargaJual = 28000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 15.0,
            stokMinimumLangsung = 3.0,
            hppLangsung = 14000L
        )
        repo.clearMenuPendingPush(menuId, db.menuDao().getMenuById(menuId)!!.updatedAt, userId)

        val pushedEvents = mutableListOf<Pair<Boolean, Long>>()
        repo.isOnlineOverrideForTest = { true }
        repo.menuAvailabilityPushOverrideForTest = { pushedUserId, pushedMenu ->
            assertEquals(userId, pushedUserId)
            pushedEvents.add(pushedMenu.isAvailable to pushedMenu.updatedAt)
            true
        }

        val menuVm = MenuViewModel(repo)
        val collectJob = launch(testDispatcher) { menuVm.uiState.collect {} }

        composeRule.setContent {
            KopiKasirTheme {
                MenuScreen(viewModel = menuVm)
            }
        }
        awaitCondition { menuVm.uiState.value.menuList.any { it.menu.id == menuId } }
        composeRule.waitForIdle()

        // Tap eye icon in UI -> disables menu locally AND pushes immediately
        composeRule.onNodeWithTag("menu_availability_toggle_$menuId").assertIsDisplayed().performClick()
        awaitCondition { pushedEvents.size == 1 }
        repo.awaitBackgroundSyncForTest()

        assertEquals(1, pushedEvents.size)
        assertFalse(pushedEvents.first().first)
        assertTrue(pushedEvents.first().second > 0L)
        assertFalse(db.menuDao().getMenuById(menuId)!!.isAvailable)
        assertFalse(repo.isMenuPendingPush(menuId, userId))

        // Verify Supabase patch JSON helper formats boolean is_available + epoch / ISO updated_at
        val patchEpoch = SupabaseManager.buildMenuAvailabilityPatch(
            isAvailable = false,
            updatedAtMillis = 1_799_400_123_000L,
            isoCols = emptySet()
        )
        assertEquals(false, patchEpoch["is_available"]?.jsonPrimitive?.booleanOrNull)
        assertEquals(1_799_400_123_000L, patchEpoch["updated_at"]?.jsonPrimitive?.longOrNull)

        val patchIso = SupabaseManager.buildMenuAvailabilityPatch(
            isAvailable = true,
            updatedAtMillis = 1_799_400_123_000L,
            isoCols = setOf("updated_at")
        )
        assertEquals(true, patchIso["is_available"]?.jsonPrimitive?.booleanOrNull)
        assertTrue(patchIso["updated_at"]?.jsonPrimitive?.content?.contains("T") == true)

        // When offline, eye toggle saves to Room and preserves pending flag without dropping change
        repo.isOnlineOverrideForTest = { false }
        composeRule.onNodeWithTag("menu_availability_toggle_$menuId").performClick()
        awaitCondition {
            menuVm.uiState.value.menuList.firstOrNull { it.menu.id == menuId }?.menu?.isAvailable == true
        }
        repo.awaitBackgroundSyncForTest()

        assertEquals(1, pushedEvents.size)
        assertTrue(db.menuDao().getMenuById(menuId)!!.isAvailable)
        assertTrue(repo.isMenuPendingPush(menuId, userId))

        collectJob.cancel()
    }

    @Test
    fun `pull and realtime menus sync is_available two-way from Web even without updated_at bump`() = runTest {
        val baseTime = 1_799_500_000_000L
        val userId = "owner-menu-two-way"
        repo.savePengaturan(
            PengaturanToko(
                id = 1,
                userId = userId,
                autoSyncEnabled = false,
                lastSyncTime = baseTime,
                updatedAt = baseTime
            )
        )
        val menuId = repo.saveMenuWithResep(
            menuId = null,
            nama = "Cappuccino",
            kategori = "Kopi",
            hargaJual = 24000L,
            komposisi = emptyList()
        )
        val initialMenu = db.menuDao().getMenuById(menuId)!!
        repo.clearMenuPendingPush(menuId, initialMenu.updatedAt, userId)
        db.menuDao().updateMenu(initialMenu.copy(updatedAt = baseTime))

        // 1. Pull decodes is_available=false from raw JSON and updates Room even if updated_at == baseTime
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val pulledRows = SupabaseManager.decodeRowsResilient(
            table = "menus",
            rawRows = listOf(
                json.parseToJsonElement(
                    """
                    {
                      "id": "${initialMenu.cloudId}",
                      "user_id": "$userId",
                      "cloud_id": "${initialMenu.cloudId}",
                      "nama": "Cappuccino",
                      "kategori": "Kopi",
                      "harga_jual": 24000,
                      "is_active": true,
                      "is_available": false,
                      "updated_at": $baseTime
                    }
                    """.trimIndent()
                ).jsonObject
            ),
            deserializer = MenuSyncDto.serializer()
        )
        assertEquals(1, pulledRows.size)
        assertFalse(pulledRows.first().isAvailable)

        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = pulledRows,
            remoteBahan = emptyList(),
            fetchStatus = CloudFetchStatus(menusSucceeded = true)
        )
        assertFalse(db.menuDao().getMenuById(menuId)!!.isAvailable)

        // 2. Realtime toggle from Web back to is_available=true with updated_at=0L applies cleanly
        val accepted = repo.handleRealtimeMenuUpdate(
            MenuSyncDto(
                id = initialMenu.cloudId,
                cloudId = initialMenu.cloudId,
                userId = userId,
                localId = menuId,
                nama = "Cappuccino",
                kategori = "Kopi",
                hargaJual = 24000L,
                isActive = true,
                isAvailable = true,
                updatedAt = 0L
            )
        )
        assertTrue(accepted)
        assertTrue(db.menuDao().getMenuById(menuId)!!.isAvailable)
    }
}
