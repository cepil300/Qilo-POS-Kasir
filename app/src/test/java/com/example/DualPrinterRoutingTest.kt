package com.example

import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.screens.DevicePrinterPanel
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.BluetoothPrinterHelper
import com.example.util.DeviceIdentityManager
import com.example.util.PairedPrinterDevice
import com.example.util.ThermalPrintTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class DualPrinterRoutingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: PosRepository
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        DeviceIdentityManager.initialize(context)
        SyncDeleteTombstoneStore.clearAllForTest()
        PendingSyncStore.clearAllForTest()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao(),
            deviceId = "device-dual-printer-test"
        )
    }

    @After
    fun tearDown() {
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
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
    fun `migration 31 to 32 adds kitchenPrinterName and kitchenPrinterAddress idempotently`() {
        val dbName = "migration_31_32_dual_printer_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(31) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `pengaturan_toko` (
                                `id` INTEGER NOT NULL,
                                `namaToko` TEXT NOT NULL,
                                `defaultPrinterName` TEXT NOT NULL,
                                `defaultPrinterAddress` TEXT NOT NULL,
                                `autoPrintStruk` INTEGER NOT NULL DEFAULT 1,
                                `jumlahSalinanStruk` INTEGER NOT NULL DEFAULT 1,
                                `autoPrintTiketDapur` INTEGER NOT NULL DEFAULT 0,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `pengaturan_toko` (
                                `id`, `namaToko`, `defaultPrinterName`, `defaultPrinterAddress`,
                                `autoPrintStruk`, `jumlahSalinanStruk`, `autoPrintTiketDapur`
                            ) VALUES (1, 'Kopi Qilo', 'Printer Kasir', 'AA:BB:CC:DD:EE:01', 1, 2, 1)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        AppDatabase.MIGRATION_31_32.migrate(rawDb)
        AppDatabase.MIGRATION_31_32.migrate(rawDb)

        rawDb.query(
            "SELECT namaToko, defaultPrinterAddress, kitchenPrinterName, kitchenPrinterAddress FROM pengaturan_toko WHERE id = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Kopi Qilo", cursor.getString(0))
            assertEquals("AA:BB:CC:DD:EE:01", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
        }
        rawDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `resolveKitchenPrinterAddress falls back to cashier printer and splits when distinct`() {
        val singlePrinter = PengaturanToko(
            defaultPrinterName = "Kasir-58",
            defaultPrinterAddress = "AA:BB:CC:00:00:01",
            kitchenPrinterName = "",
            kitchenPrinterAddress = ""
        )
        assertEquals("AA:BB:CC:00:00:01", BluetoothPrinterHelper.resolveKitchenPrinterAddress(singlePrinter))
        assertFalse(BluetoothPrinterHelper.hasSeparateKitchenPrinter(singlePrinter))
        assertEquals(
            "AA:BB:CC:00:00:01",
            BluetoothPrinterHelper.preferredPrinterAddressFor(ThermalPrintTarget.KITCHEN_TICKET, singlePrinter)
        )

        val dualPrinter = singlePrinter.copy(
            kitchenPrinterName = "Bar-58",
            kitchenPrinterAddress = "AA:BB:CC:00:00:02"
        )
        assertEquals("AA:BB:CC:00:00:02", BluetoothPrinterHelper.resolveKitchenPrinterAddress(dualPrinter))
        assertTrue(BluetoothPrinterHelper.hasSeparateKitchenPrinter(dualPrinter))
        assertEquals(
            "AA:BB:CC:00:00:01",
            BluetoothPrinterHelper.preferredPrinterAddressFor(ThermalPrintTarget.CUSTOMER_RECEIPT, dualPrinter)
        )
        assertEquals(
            "AA:BB:CC:00:00:02",
            BluetoothPrinterHelper.preferredPrinterAddressFor(ThermalPrintTarget.KITCHEN_TICKET, dualPrinter)
        )
    }

    @Test
    fun `planAutoCheckoutPrintRoute separates cashier and kitchen jobs when distinct printers configured`() {
        val pengaturan = PengaturanToko(
            defaultPrinterName = "Kasir",
            defaultPrinterAddress = "11:22:33:44:55:01",
            kitchenPrinterName = "Dapur",
            kitchenPrinterAddress = "11:22:33:44:55:02",
            autoPrintStruk = true,
            jumlahSalinanStruk = 2,
            autoPrintTiketDapur = true
        )

        val route = BluetoothPrinterHelper.planAutoCheckoutPrintRoute(pengaturan)
        assertTrue(route.hasAnyJob)
        assertTrue(route.printCustomerReceipt)
        assertEquals(2, route.customerReceiptCopies)
        assertEquals("11:22:33:44:55:01", route.cashierPrinterAddress)
        assertTrue(route.printKitchenTicket)
        assertEquals("11:22:33:44:55:02", route.kitchenPrinterAddress)
        assertFalse(route.combineOnSamePrinter)
    }

    @Test
    fun `planAutoCheckoutPrintRoute combines jobs when both point to same address`() {
        val pengaturan = PengaturanToko(
            defaultPrinterAddress = "11:22:33:44:55:01",
            kitchenPrinterAddress = "11:22:33:44:55:01",
            autoPrintStruk = true,
            autoPrintTiketDapur = true
        )
        val route = BluetoothPrinterHelper.planAutoCheckoutPrintRoute(pengaturan)
        assertTrue(route.hasAnyJob)
        assertTrue(route.combineOnSamePrinter)
    }

    @Test
    fun `planAutoCheckoutPrintRoute runs kitchen job even when only kitchen printer is configured`() {
        val pengaturan = PengaturanToko(
            defaultPrinterAddress = "",
            kitchenPrinterAddress = "11:22:33:44:55:02",
            autoPrintStruk = true,
            autoPrintTiketDapur = true
        )
        val route = BluetoothPrinterHelper.planAutoCheckoutPrintRoute(pengaturan)
        assertTrue(route.hasAnyJob)
        assertFalse(route.printCustomerReceipt)
        assertTrue(route.printKitchenTicket)
        assertEquals("11:22:33:44:55:02", route.kitchenPrinterAddress)
        assertFalse(route.combineOnSamePrinter)
    }

    @Test
    fun `buildKitchenTestPagePayload formats dedicated kitchen test receipt`() {
        val text = BluetoothPrinterHelper.buildKitchenTestPagePayload(
            PengaturanToko(namaToko = "Kedai Qilo")
        ).toString(Charsets.UTF_8)

        assertTrue(text.contains("PRINTER BAR / DAPUR"))
        assertTrue(text.contains("Kedai Qilo"))
        assertTrue(text.contains("TEST PRINT TIKET DAPUR"))
    }

    @Test
    fun `DevicePrinterPanel assigns separate Cashier and Kitchen printers and supports clearing`() = runBlocking {
        repo.savePengaturan(PengaturanToko(namaToko = "Kedai Qilo"))
        val viewModel = PengaturanViewModel(repo)
        val btAdapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        val cashierDevice = PairedPrinterDevice(
            name = "Kasir-Thermal",
            address = "00:11:22:33:44:01",
            device = btAdapter.getRemoteDevice("00:11:22:33:44:01")
        )
        val kitchenDevice = PairedPrinterDevice(
            name = "Bar-Thermal",
            address = "00:11:22:33:44:02",
            device = btAdapter.getRemoteDevice("00:11:22:33:44:02")
        )

        composeRule.setContent {
            KopiKasirTheme {
                val uiState by viewModel.uiState.collectAsState()
                DevicePrinterPanel(
                    uiState = uiState,
                    viewModel = viewModel,
                    isPortrait = true,
                    initialPairedPrinters = listOf(cashierDevice, kitchenDevice),
                    initialShowPrinterList = true
                )
            }
        }

        awaitCondition { viewModel.uiState.value.pengaturan.namaToko == "Kedai Qilo" }
        composeRule.waitForIdle()

        // Default slot is Cashier -> pick Kasir-Thermal
        composeRule.onNodeWithTag("paired_printer_00:11:22:33:44:01").performScrollTo().performClick()
        awaitCondition { viewModel.uiState.value.pengaturan.defaultPrinterAddress == "00:11:22:33:44:01" }
        composeRule.waitForIdle()

        // Switch slot to Bar/Dapur -> pick Bar-Thermal
        composeRule.onNodeWithTag("assign_slot_kitchen").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("paired_printer_00:11:22:33:44:02").performScrollTo().performClick()

        awaitCondition {
            val saved = viewModel.uiState.value.pengaturan
            saved.defaultPrinterAddress == "00:11:22:33:44:01" &&
                saved.kitchenPrinterAddress == "00:11:22:33:44:02"
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Kasir-Thermal").onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Bar-Thermal").onFirst().performScrollTo().assertIsDisplayed()

        // Clear kitchen printer -> reverts back to fallback
        composeRule.onNodeWithTag("clear_kitchen_printer_button").performScrollTo().performClick()
        awaitCondition { viewModel.uiState.value.pengaturan.kitchenPrinterAddress.isEmpty() }
        composeRule.waitForIdle()

        assertEquals("00:11:22:33:44:01", viewModel.uiState.value.pengaturan.defaultPrinterAddress)
        assertEquals("", viewModel.uiState.value.pengaturan.kitchenPrinterAddress)
    }

    @Test
    fun `clearForAccountSwitch preserves both Cashier and Kitchen printer settings`() = runBlocking {
        repo.saveAuthSession(
            userId = "user-dual",
            email = "dual@qilo.id",
            username = "dual",
            namaToko = "Kedai Dual"
        )
        repo.savePengaturan(
            repo.getPengaturanOnce().copy(
                defaultPrinterName = "Kasir-58",
                defaultPrinterAddress = "AA:00:00:00:00:01",
                kitchenPrinterName = "Dapur-58",
                kitchenPrinterAddress = "AA:00:00:00:00:02"
            )
        )

        db.clearForAccountSwitch()
        val preserved = repo.getPengaturanOnce()
        assertEquals("Kasir-58", preserved.defaultPrinterName)
        assertEquals("AA:00:00:00:00:01", preserved.defaultPrinterAddress)
        assertEquals("Dapur-58", preserved.kitchenPrinterName)
        assertEquals("AA:00:00:00:00:02", preserved.kitchenPrinterAddress)
    }
}
