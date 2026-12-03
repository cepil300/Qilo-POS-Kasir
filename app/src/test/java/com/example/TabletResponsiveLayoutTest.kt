package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.AccountSelectionScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.KasirScreen
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.KasirViewModel
import com.example.util.DeviceIdentityManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TabletResponsiveLayoutTest {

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
            deviceId = "device-tablet-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land")
    fun `auth screen on tablet landscape is centered and capped to 420dp without clipping`() {
        composeRule.setContent {
            KopiKasirTheme {
                AuthScreen(
                    onLoginSuccess = { _, _, _ -> },
                    onRegisterSuccess = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_forgot_password_button").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_toggle_mode_button").assertIsDisplayed()

        val rootBounds = composeRule.onNodeWithTag("auth_screen").getUnclippedBoundsInRoot()
        val inputBounds = composeRule.onNodeWithTag("auth_email_input").getUnclippedBoundsInRoot()

        assertTrue(
            "Auth input width (${inputBounds.width}) should stay within 420.dp form bound",
            inputBounds.width <= 420.dp
        )

        val rootCenterX = (rootBounds.left.value + rootBounds.right.value) / 2f
        val inputCenterX = (inputBounds.left.value + inputBounds.right.value) / 2f
        assertTrue(
            "Auth form should be horizontally centered on tablet (diff=${abs(rootCenterX - inputCenterX)})",
            abs(rootCenterX - inputCenterX) <= 12f
        )
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port")
    fun `auth screen on phone portrait renders cleanly without horizontal overflow`() {
        composeRule.setContent {
            KopiKasirTheme {
                AuthScreen(
                    onLoginSuccess = { _, _, _ -> },
                    onRegisterSuccess = { _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_toggle_mode_button").assertIsDisplayed()

        val rootBounds = composeRule.onNodeWithTag("auth_screen").getUnclippedBoundsInRoot()
        val inputBounds = composeRule.onNodeWithTag("auth_email_input").getUnclippedBoundsInRoot()
        assertTrue(inputBounds.left >= rootBounds.left)
        assertTrue(inputBounds.right <= rootBounds.right)
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land")
    fun `account selection and owner PIN keypad fit compactly on tablet landscape`() {
        val pengaturan = PengaturanToko(
            id = 1,
            namaToko = "Kedai Qilo Tablet",
            namaPemilik = "Pemilik",
            ownerPin = "123456"
        )
        val kasirList = listOf(
            Karyawan(id = 1, nama = "Kasir Andi", pin = "111111", isActive = true)
        )

        composeRule.setContent {
            KopiKasirTheme {
                AccountSelectionScreen(
                    pengaturan = pengaturan,
                    activeKaryawanList = kasirList,
                    onCreateOwnerPin = { _, _, _, _ -> true },
                    onVerifyOwnerPin = { true },
                    onVerifySecurityAnswer = { true },
                    onResetOwnerPinWithAnswer = { _, _ -> true },
                    onLoginOwnerBiometric = { true },
                    onVerifyKaryawanPin = { _, _ -> true }
                )
            }
        }

        composeRule.onNodeWithTag("account_option_pemilik").assertIsDisplayed()
        composeRule.onNodeWithTag("account_option_karyawan").assertIsDisplayed()

        val rootBounds = composeRule.onNodeWithTag("account_selection_screen").getUnclippedBoundsInRoot()
        val ownerBounds = composeRule.onNodeWithTag("account_option_pemilik").getUnclippedBoundsInRoot()
        val kasirBounds = composeRule.onNodeWithTag("account_option_karyawan").getUnclippedBoundsInRoot()

        assertTrue(
            "Owner and Karyawan cards should sit side-by-side on wide tablet",
            kasirBounds.left > ownerBounds.right && abs(ownerBounds.top.value - kasirBounds.top.value) <= 4f
        )
        val combinedWidth = kasirBounds.right - ownerBounds.left
        assertTrue(
            "Account cards container width ($combinedWidth) should be <= 520.dp",
            combinedWidth <= 520.dp
        )
        val rootCenterX = (rootBounds.left.value + rootBounds.right.value) / 2f
        val rowCenterX = (ownerBounds.left.value + kasirBounds.right.value) / 2f
        assertTrue(
            "Account cards should be centered on tablet (diff=${abs(rootCenterX - rowCenterX)})",
            abs(rootCenterX - rowCenterX) <= 12f
        )

        composeRule.onNodeWithTag("account_option_pemilik").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_owner_pin_1").assertIsDisplayed()
        composeRule.onNodeWithTag("login_owner_pin_3").assertIsDisplayed()
        composeRule.onNodeWithTag("login_owner_pin_0").assertIsDisplayed()
        composeRule.onNodeWithTag("login_owner_pin_clear").assertIsDisplayed()
        composeRule.onNodeWithTag("login_owner_pin_backspace").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_forgot_pin_button").assertIsDisplayed()

        val key1Bounds = composeRule.onNodeWithTag("login_owner_pin_1").getUnclippedBoundsInRoot()
        val key3Bounds = composeRule.onNodeWithTag("login_owner_pin_3").getUnclippedBoundsInRoot()
        val keypadWidth = key3Bounds.right - key1Bounds.left
        assertTrue(
            "PIN keypad width ($keypadWidth) should be <= 300.dp",
            keypadWidth <= 300.dp + 1.dp
        )
        assertTrue(
            "PIN keypad button height (${key1Bounds.height}) should be >= 48.dp",
            key1Bounds.height >= 48.dp
        )
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land")
    fun `kasir screen on tablet landscape uses 3-to-4 column grid and proportional cart panel`() = runBlocking {
        repository.savePengaturan(
            PengaturanToko(
                id = 1,
                namaToko = "Kedai Qilo",
                defaultKasirGrid = true
            )
        )
        val menuIds = (1..4).map { idx ->
            db.menuDao().insertMenu(
                Menu(
                    nama = "Menu $idx",
                    kategori = "Kopi",
                    hargaJual = 18000L,
                    isActive = true,
                    isProdukJadi = true,
                    stokLangsung = 20.0,
                    stokMinimumLangsung = 2.0,
                    hppLangsung = 8000L
                )
            )
        }

        val viewModel = KasirViewModel(repository)

        composeRule.setContent {
            KopiKasirTheme {
                KasirScreen(viewModel = viewModel)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTextSafe("Menu 1") &&
                composeRule.onAllNodesWithTextSafe("Pesanan Aktif")
        }

        val card1 = composeRule.onNodeWithTag("menu_card_${menuIds[0]}").getUnclippedBoundsInRoot()
        val card3 = composeRule.onNodeWithTag("menu_card_${menuIds[2]}").getUnclippedBoundsInRoot()
        val cartTitle = composeRule.onNodeWithText("Pesanan Aktif").getUnclippedBoundsInRoot()

        assertEquals(
            "First 3 menu cards should sit in the same row (3-4 columns on tablet landscape)",
            card1.top.value,
            card3.top.value,
            4f
        )
        assertTrue(
            "Cart panel should sit side-by-side to the right of the menu grid",
            cartTitle.left > card3.right
        )
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextSafe(text: String): Boolean {
        return runCatching {
            onNodeWithText(text).assertIsDisplayed()
            true
        }.getOrDefault(false)
    }
}
