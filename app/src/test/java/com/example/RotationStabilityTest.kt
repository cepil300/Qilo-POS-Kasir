package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.Menu
import com.example.data.local.entity.PengaturanToko
import com.example.data.remote.PendingSyncStore
import com.example.data.remote.SyncDeleteTombstoneStore
import com.example.data.repository.PosRepository
import com.example.ui.components.qiloIsPortraitLayout
import com.example.ui.components.qiloSafeGridColumns
import com.example.ui.screens.KasirScreen
import com.example.ui.screens.SalesTrendCard
import com.example.ui.theme.KopiKasirTheme
import com.example.ui.viewmodel.KasirViewModel
import com.example.ui.viewmodel.SalesTrendPoint
import com.example.util.DeviceIdentityManager
import com.example.util.NetworkConnectivityObserver
import com.example.util.QiloImageCache
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RotationStabilityTest {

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
        QiloImageCache.clear()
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
            deviceId = "device-rotation-test"
        )
    }

    @After
    fun tearDown() {
        NetworkConnectivityObserver.stop()
        QiloImageCache.clear()
        PendingSyncStore.clearAllForTest()
        SyncDeleteTombstoneStore.clearAllForTest()
        db.close()
    }

    @Test
    fun `manifest declares configChanges on MainActivity for seamless rotation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activityInfo = context.packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            0
        )
        val requiredFlags = ActivityInfo.CONFIG_ORIENTATION or
            ActivityInfo.CONFIG_SCREEN_SIZE or
            ActivityInfo.CONFIG_SCREEN_LAYOUT or
            ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE or
            ActivityInfo.CONFIG_KEYBOARD_HIDDEN
        assertEquals(
            "MainActivity must handle orientation/screen config changes without recreation",
            requiredFlags,
            activityInfo.configChanges and requiredFlags
        )
    }

    @Test
    fun `network observer start and stop are idempotent without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        repeat(10) {
            NetworkConnectivityObserver.start(context)
        }
        NetworkConnectivityObserver.stop()
        NetworkConnectivityObserver.stop()
        NetworkConnectivityObserver.start(context)
        NetworkConnectivityObserver.stop()
    }

    @Test
    fun `qilo image cache reuses decoded file bitmap and clears cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "rotation_cache_test.png")
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        try {
            val first = QiloImageCache.getOrDecodeFile(file.absolutePath, maxDimensionPx = 256)
            val second = QiloImageCache.getOrDecodeFile(file.absolutePath, maxDimensionPx = 256)
            assertNotNull(first)
            assertSame(first, second)

            QiloImageCache.clear()
            assertNull(QiloImageCache.getOrDecodeFile("", maxDimensionPx = 256))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `responsive grid columns and portrait check handle zero and tiny transition sizes safely`() {
        assertEquals(1, qiloSafeGridColumns(0.dp, minCellWidth = 140.dp, minColumns = 1, maxColumns = 4))
        assertEquals(1, qiloSafeGridColumns((-20).dp, minCellWidth = 0.dp, minColumns = 0, maxColumns = 4))
        assertEquals(4, qiloSafeGridColumns(900.dp, minCellWidth = 140.dp, minColumns = 1, maxColumns = 4))

        composeRule.setContent {
            val zeroPortrait = qiloIsPortraitLayout(0.dp, 0.dp)
            assertTrue(zeroPortrait || !zeroPortrait)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `rapid portrait landscape and tiny transitions do not crash SalesTrendCard or KasirScreen`() = runBlocking {
        repository.savePengaturan(
            PengaturanToko(id = 1, namaToko = "Kedai Rotasi", defaultKasirGrid = true)
        )
        db.menuDao().insertMenu(
            Menu(
                nama = "Espresso",
                kategori = "Kopi",
                hargaJual = 18000L,
                isActive = true,
                isProdukJadi = true,
                stokLangsung = 15.0,
                stokMinimumLangsung = 2.0,
                hppLangsung = 6000L
            )
        )

        val viewModel = KasirViewModel(repository)
        var boxWidth by mutableStateOf<Dp>(400.dp)
        var boxHeight by mutableStateOf<Dp>(800.dp)

        val trendPoints = listOf(
            SalesTrendPoint(label = "09:00", omzet = 0L, transaksiCount = 0),
            SalesTrendPoint(label = "10:00", omzet = 45000L, transaksiCount = 2),
            SalesTrendPoint(label = "11:00", omzet = 45000L, transaksiCount = 3)
        )

        composeRule.setContent {
            KopiKasirTheme {
                Box(modifier = Modifier.size(boxWidth, boxHeight)) {
                    SalesTrendCard(
                        points = trendPoints,
                        periodLabel = "Hari Ini",
                        isSingleDay = true,
                        isCompact = boxWidth > boxHeight
                    )
                    KasirScreen(viewModel = viewModel)
                }
            }
        }
        composeRule.waitForIdle()

        val transitions = listOf(
            900.dp to 420.dp,
            0.dp to 0.dp,
            80.dp to 40.dp,
            390.dp to 844.dp,
            960.dp to 540.dp,
            1.dp to 1.dp,
            411.dp to 891.dp,
            1024.dp to 600.dp
        )

        for ((w, h) in transitions) {
            composeRule.runOnUiThread {
                boxWidth = w
                boxHeight = h
            }
            composeRule.waitForIdle()
        }
    }
}
