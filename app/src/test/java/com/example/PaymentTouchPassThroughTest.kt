package com.example

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.KasirScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.KasirViewModel
import com.example.util.DeviceIdentityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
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
class PaymentTouchPassThroughTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: PosRepository

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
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
            deviceId = "device-touch-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun `portrait payment overlay blocks touches over top bar hold refresh and menu grid`() {
        val menuId = runBlocking {
            repository.savePengaturan(PengaturanToko(namaToko = "Kedai Qilo", defaultKasirGrid = true))
            repository.saveMenuWithResep(
                menuId = null,
                nama = "Kopi Susu Gula Aren",
                kategori = "Kopi",
                hargaJual = 18000L,
                komposisi = emptyList(),
                isProdukJadi = true,
                stokLangsung = 25.0
            )
        }

        val viewModel = KasirViewModel(repository)
        runBlocking {
            val menuWithResep = repository.allMenuWithResep.first { it.isNotEmpty() }.first { it.menu.id == menuId }
            viewModel.uiState.first { it.menuCards.isNotEmpty() }
            viewModel.addItemToCart(menuWithResep, emptyList(), "")
            viewModel.uiState.first { it.cartItems.size == 1 }
        }

        var holdButtonTaps = 0
        var syncButtonTaps = 0

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            KopiKasirTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        topBar = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { syncButtonTaps++ },
                                    enabled = !uiState.isPaymentScreenOpen,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("bg_sync_button")
                                ) {
                                    Text("S")
                                }
                                Button(
                                    onClick = { holdButtonTaps++ },
                                    enabled = !uiState.isPaymentScreenOpen,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("bg_hold_button")
                                ) {
                                    Text("H")
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            KasirScreen(viewModel = viewModel)
                        }
                    }

                    if (uiState.isPaymentScreenOpen) {
                        PaymentScreen(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("menu_card_$menuId").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        val syncCenter = composeRule.onNodeWithTag("bg_sync_button").fetchSemanticsNode().boundsInRoot.center
        val holdCenter = composeRule.onNodeWithTag("bg_hold_button").fetchSemanticsNode().boundsInRoot.center
        val menuCenter = composeRule.onNodeWithTag("menu_card_$menuId").fetchSemanticsNode().boundsInRoot.center

        viewModel.openPaymentScreen()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("payment_screen_root").assertIsDisplayed()
        composeRule.onNodeWithText("Pembayaran Pesanan").assertIsDisplayed()

        // Tap directly over top-right empty space above underlying Sync & Hold buttons, and over Menu card
        composeRule.onNodeWithTag("payment_screen_root").performTouchInput {
            click(syncCenter)
            click(holdCenter)
            click(menuCenter)
            click(Offset(right - 12f, top + 18f))
        }
        composeRule.waitForIdle()

        assertEquals("Background sync button must not receive pass-through taps", 0, syncButtonTaps)
        assertEquals("Background hold button must not receive pass-through taps", 0, holdButtonTaps)
        assertFalse(viewModel.uiState.value.isHoldListDialogOpen)
        assertEquals(1, viewModel.uiState.value.cartItems.sumOf { it.qty })

        // Verify PaymentScreen's own controls still respond normally
        composeRule.onNodeWithTag("back_to_order_button").performClick()
        composeRule.waitForIdle()
        assertFalse(viewModel.uiState.value.isPaymentScreenOpen)
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land")
    fun `landscape payment overlay blocks touches over kasir hold sync and menu items`() {
        val menuId = runBlocking {
            repository.savePengaturan(PengaturanToko(namaToko = "Kedai Qilo Tablet", defaultKasirGrid = true))
            repository.saveMenuWithResep(
                menuId = null,
                nama = "Matcha Latte",
                kategori = "Non-Kopi",
                hargaJual = 22000L,
                komposisi = emptyList(),
                isProdukJadi = true,
                stokLangsung = 15.0
            )
        }

        val viewModel = KasirViewModel(repository)
        runBlocking {
            val menuWithResep = repository.allMenuWithResep.first { it.isNotEmpty() }.first { it.menu.id == menuId }
            viewModel.uiState.first { it.menuCards.isNotEmpty() }
            viewModel.addItemToCart(menuWithResep, emptyList(), "")
            viewModel.uiState.first { it.cartItems.size == 1 }
        }

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            KopiKasirTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KasirScreen(viewModel = viewModel)
                    if (uiState.isPaymentScreenOpen) {
                        PaymentScreen(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("menu_card_$menuId").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        val holdCenter = composeRule.onNodeWithTag("open_hold_list_button").fetchSemanticsNode().boundsInRoot.center
        val syncCenter = composeRule.onNodeWithTag("kasir_sync_button").fetchSemanticsNode().boundsInRoot.center
        val menuCenter = composeRule.onNodeWithTag("menu_card_$menuId").fetchSemanticsNode().boundsInRoot.center

        viewModel.openPaymentScreen()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("payment_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("payment_screen_root").performTouchInput {
            click(holdCenter)
            click(syncCenter)
            click(menuCenter)
            click(Offset(right - 16f, top + 20f))
        }
        composeRule.waitForIdle()

        assertFalse("Hold list dialog must remain closed when tapping PaymentScreen", viewModel.uiState.value.isHoldListDialogOpen)
        assertEquals("Cart qty must stay 1 without pass-through menu taps", 1, viewModel.uiState.value.cartItems.sumOf { it.qty })
        assertTrue(viewModel.uiState.value.isPaymentScreenOpen)

        // PaymentScreen checkout button must remain clickable and functional
        viewModel.onUangDiterimaChange("22000")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_payment_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            !viewModel.uiState.value.isPaymentScreenOpen
        }
        assertFalse(viewModel.uiState.value.isPaymentScreenOpen)
    }
}
