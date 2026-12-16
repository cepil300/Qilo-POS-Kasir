package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.DetailTransaksi
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.ui.screens.ReceiptPreviewCard
import com.example.ui.screens.ReceiptSuccessDialog
import com.example.ui.theme.KopiKasirTheme
import com.example.util.BluetoothPrinterHelper
import com.example.util.CurrencyFormatter
import com.example.util.ThermalPrintTarget
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReceiptPrintConsistencyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleReceipt(): Pair<TransaksiWithDetails, PengaturanToko> {
        val transaksi = Transaksi(
            id = 42L,
            nomorStruk = "KK-261216-202312",
            waktuTransaksi = 1_797_427_380_000L,
            subtotal = 42_000L,
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 2_000L,
            diskonRupiah = 2_000L,
            keteranganDiskon = "Member",
            pajakPersen = 10.0,
            pajakRupiah = 4_000L,
            serviceChargePersen = 5.0,
            serviceChargeRupiah = 2_000L,
            pembulatanRupiah = 0L,
            totalBayar = 46_000L,
            totalHpp = 16_000L,
            metodePembayaran = "Tunai",
            uangDiterima = 50_000L,
            kembalian = 4_000L,
            namaPelanggan = "danu",
            namaKasir = "Adiev",
            tipePesanan = "Dine-In",
            nomorMeja = ""
        )
        val details = listOf(
            DetailTransaksi(
                id = 1L,
                transaksiId = 42L,
                menuId = 10L,
                namaMenu = "Mix Plater",
                qty = 1,
                hargaSatuanMenu = 22_000L,
                addOnsSummary = "Extra Cheese",
                hargaTambahanAddOn = 0L,
                catatan = "Pisah saus",
                subtotalItem = 22_000L,
                hppPerUnit = 8_000L,
                totalHppItem = 8_000L,
                rincianPotongBahan = "[]"
            ),
            DetailTransaksi(
                id = 2L,
                transaksiId = 42L,
                menuId = 11L,
                namaMenu = "Dirawa Palm Sugar Latte",
                qty = 1,
                hargaSatuanMenu = 20_000L,
                addOnsSummary = "",
                hargaTambahanAddOn = 0L,
                catatan = "",
                subtotalItem = 20_000L,
                hppPerUnit = 8_000L,
                totalHppItem = 8_000L,
                rincianPotongBahan = "[]"
            )
        )
        val pengaturan = PengaturanToko(
            namaToko = "DIRAWA",
            headerTambahan = "Specialty Coffee & Eatery",
            alamatDanTelepon = "Jl kh hasyim ashari cipondoh tangerang banten",
            nomorHp = "",
            footerStruk = "Terima kasih atas kunjungan Anda!"
        )
        return TransaksiWithDetails(transaksi, details) to pengaturan
    }

    @Test
    fun `58mm thermal payload matches cashier ReceiptPreviewCard structure and labels`() {
        val (twd, pengaturan) = sampleReceipt()
        val escPosText = BluetoothPrinterHelper.buildEscPos58mmPayload(twd, pengaturan)
            .toString(Charsets.UTF_8)

        // Check store header & receipt number right below address (no mid-word wrap on "tangerang")
        assertTrue(escPosText.contains("DIRAWA"))
        assertTrue(escPosText.contains("Specialty Coffee & Eatery"))
        assertFalse("Address should wrap cleanly at word boundaries", escPosText.contains("tan\ngerang"))
        assertTrue(escPosText.contains("tangerang"))
        val addressIdx = escPosText.indexOf("tangerang")
        val nomorIdx = escPosText.indexOf("KK-261216-202312")
        val metaIdx = escPosText.indexOf("Kasir  : Adiev")
        assertTrue("Nomor struk must appear right below address and before metadata", nomorIdx in (addressIdx + 1) until metaIdx)

        // Check unified metadata labels
        assertTrue(escPosText.contains("Kasir  : Adiev"))
        assertTrue(escPosText.contains("Waktu  : ${CurrencyFormatter.formatDateTime(twd.transaksi.waktuTransaksi)}"))
        assertTrue(escPosText.contains("Pesanan: Dine-In - Tunai"))
        assertTrue(escPosText.contains("Pelanggan: danu"))
        assertFalse(escPosText.contains("Struk  :"))
        assertFalse(escPosText.contains("Tipe   :"))
        assertFalse(escPosText.contains("Bayar  :"))

        // Check unified item format ("1x Name" + subtotal on right, add-ons, notes, "  @ Rp ...")
        assertTrue(escPosText.contains("1x Mix Plater"))
        assertTrue(escPosText.contains("Rp 22.000"))
        assertTrue(escPosText.contains("  + Extra Cheese"))
        assertTrue(escPosText.contains("  Catatan: Pisah saus"))
        assertTrue(escPosText.contains("  @ Rp 22.000"))
        assertTrue(escPosText.contains("1x Dirawa Palm Sugar"))
        assertTrue(escPosText.contains("   Latte"))
        assertTrue(escPosText.contains("  @ Rp 20.000"))
        assertFalse(escPosText.contains("1 x Rp 22.000"))

        // Check unified totals labels matching ReceiptPreviewCard
        assertTrue(escPosText.contains("Subtotal"))
        assertTrue(escPosText.contains("Diskon"))
        assertTrue(escPosText.contains("  Ket: Member"))
        assertTrue(escPosText.contains("Service (5%)"))
        assertTrue(escPosText.contains("Pajak (10%)"))
        assertTrue(escPosText.contains("TOTAL BAYAR"))
        assertTrue(escPosText.contains("Diterima (Tunai)"))
        assertTrue(escPosText.contains("Kembalian"))
        assertTrue(escPosText.contains("Terima kasih atas kunjungan"))
        assertTrue(escPosText.contains("Anda!"))

        // Ensure blank footer in PengaturanToko omits footer in thermal too (matches ReceiptPreviewCard)
        val noFooterText = BluetoothPrinterHelper.buildEscPos58mmPayload(
            twd,
            pengaturan.copy(footerStruk = "")
        ).toString(Charsets.UTF_8)
        assertFalse(noFooterText.contains("Terima kasih"))

        // Ensure ReceiptPreviewCard renders the same labels on screen
        composeRule.setContent {
            KopiKasirTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ReceiptPreviewCard(
                        transaksiWithDetails = twd,
                        showIngredientsBreakdown = false,
                        pengaturanToko = pengaturan
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("KK-261216-202312").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1x Mix Plater").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("  @ Rp 22.000").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("TOTAL BAYAR").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Diterima (Tunai)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Kembalian").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shouldShowPrinterPicker is false when printer is configured in settings and true only when unset`() {
        val unset = PengaturanToko(defaultPrinterAddress = "", kitchenPrinterAddress = "")
        assertTrue(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.CUSTOMER_RECEIPT, unset))
        assertTrue(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.KITCHEN_TICKET, unset))
        assertTrue(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.CUSTOMER_RECEIPT, unset, isZReport = true))

        val cashierConfigured = PengaturanToko(
            defaultPrinterName = "Kasir-58",
            defaultPrinterAddress = "AA:BB:CC:DD:EE:01",
            kitchenPrinterAddress = ""
        )
        assertFalse(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.CUSTOMER_RECEIPT, cashierConfigured))
        // Kitchen falls back to defaultPrinterAddress when kitchenPrinterAddress is blank
        assertFalse(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.KITCHEN_TICKET, cashierConfigured))
        assertFalse(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.CUSTOMER_RECEIPT, cashierConfigured, isZReport = true))

        val kitchenOnlyConfigured = PengaturanToko(
            defaultPrinterAddress = "",
            kitchenPrinterName = "Dapur-58",
            kitchenPrinterAddress = "AA:BB:CC:DD:EE:02"
        )
        assertTrue(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.CUSTOMER_RECEIPT, kitchenOnlyConfigured))
        assertFalse(BluetoothPrinterHelper.shouldShowPrinterPicker(ThermalPrintTarget.KITCHEN_TICKET, kitchenOnlyConfigured))
    }

    @Test
    fun `printConfiguredTarget58mm returns PrinterNotConfiguredException only when address is blank`() = runTest {
        val (twd, pengaturan) = sampleReceipt()
        val context = ApplicationProvider.getApplicationContext<Context>()

        val unsetResult = BluetoothPrinterHelper.printConfiguredTarget58mm(
            context = context,
            target = ThermalPrintTarget.CUSTOMER_RECEIPT,
            pengaturan = pengaturan.copy(defaultPrinterAddress = ""),
            transaksiWithDetails = twd
        )
        assertTrue(unsetResult.isFailure)
        assertTrue(unsetResult.exceptionOrNull() is BluetoothPrinterHelper.PrinterNotConfiguredException)

        val configuredResult = BluetoothPrinterHelper.printConfiguredTarget58mm(
            context = context,
            target = ThermalPrintTarget.CUSTOMER_RECEIPT,
            pengaturan = pengaturan.copy(defaultPrinterAddress = "AA:BB:CC:DD:EE:01"),
            transaksiWithDetails = twd
        )
        assertTrue(configuredResult.isFailure)
        assertFalse(configuredResult.exceptionOrNull() is BluetoothPrinterHelper.PrinterNotConfiguredException)
    }

    @Test
    fun `ReceiptSuccessDialog opens picker when default printer is unset`() {
        val (twd, pengaturan) = sampleReceipt()
        composeRule.setContent {
            KopiKasirTheme {
                ReceiptSuccessDialog(
                    transaksiWithDetails = twd,
                    pengaturanToko = pengaturan.copy(
                        defaultPrinterAddress = "",
                        kitchenPrinterAddress = "",
                        autoPrintStruk = false
                    ),
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        assertEquals(0, composeRule.onAllNodesWithText("Pilih Printer Thermal 58mm").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("print_bluetooth_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pilih Printer Thermal 58mm").assertIsDisplayed()
    }

    @Test
    fun `58mm thermal receipt and test page emit GS v 0 raster logo when tampilkanLogo is true`() {
        val (twd, pengaturan) = sampleReceipt()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val logoFile = File(context.cacheDir, "test_store_logo_dirawa.png")
        try {
            // Create dark-green 120x120 logo with transparent outer margin and white center square
            val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(120 * 120) { idx ->
                val x = idx % 120
                val y = idx / 120
                when {
                    x in 40 until 80 && y in 40 until 80 -> Color.WHITE
                    x in 10 until 110 && y in 10 until 110 -> Color.rgb(31, 75, 44)
                    else -> Color.TRANSPARENT
                }
            }
            bmp.setPixels(pixels, 0, 120, 0, 0, 120, 120)
            FileOutputStream(logoFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()

            val withLogoSettings = pengaturan.copy(
                logoPath = logoFile.absolutePath,
                tampilkanLogo = true
            )
            val receiptBytes = BluetoothPrinterHelper.buildEscPos58mmPayload(twd, withLogoSettings)
            val testPageBytes = BluetoothPrinterHelper.buildTestPagePayload(withLogoSettings)
            val withoutLogoBytes = BluetoothPrinterHelper.buildEscPos58mmPayload(
                twd,
                withLogoSettings.copy(tampilkanLogo = false)
            )

            // Banded GS v 0 m xL xH yL yH (128x128 logo -> 128 dots wide = 16 bytes, 24 rows per band)
            val gsV0Header = byteArrayOf(0x1D, 0x76, 0x30, 0x00, 16, 0x00)
            fun findAllSubArrays(haystack: ByteArray, needle: ByteArray): List<Int> {
                val matches = mutableListOf<Int>()
                outer@ for (i in 0..(haystack.size - needle.size)) {
                    for (j in needle.indices) {
                        if (haystack[i + j] != needle[j]) continue@outer
                    }
                    matches.add(i)
                }
                return matches
            }

            val receiptLogoMatches = findAllSubArrays(receiptBytes, gsV0Header)
            val testLogoMatches = findAllSubArrays(testPageBytes, gsV0Header)
            assertTrue("Expected banded GS v 0 raster logo in thermal receipt payload", receiptLogoMatches.size >= 2)
            assertTrue("Expected banded GS v 0 raster logo in test page payload", testLogoMatches.size >= 2)
            assertTrue("Expected no GS v 0 command when tampilkanLogo=false", findAllSubArrays(withoutLogoBytes, gsV0Header).isEmpty())

            // Verify bands have height <= 24 and sum to 128 rows total
            val totalRows = receiptLogoMatches.sumOf { idx ->
                val yL = receiptBytes[idx + 6].toInt() and 0xFF
                val yH = receiptBytes[idx + 7].toInt() and 0xFF
                val bandH = yL or (yH shl 8)
                assertTrue("Each GS v 0 band height must be <= 24 rows", bandH in 1..24)
                bandH
            }
            assertEquals(128, totalRows)

            // Verify middle band (band index 2 -> y = 48..71, where y=60 has transparent edge, dark border, and white center)
            val midBandIdx = receiptLogoMatches[2]
            val midBandDataStart = midBandIdx + 8
            val row60Start = midBandDataStart + (60 - 48) * 16
            // Far-left transparent edge (x=0..7) should be 0x00, dark green border (x ~ 16..23) non-zero, white center (x ~ 64..71) 0x00
            assertEquals(0, receiptBytes[row60Start].toInt() and 0xFF)
            assertTrue((receiptBytes[row60Start + 2].toInt() and 0xFF) != 0)
            assertEquals(0, receiptBytes[row60Start + 8].toInt() and 0xFF)
        } finally {
            logoFile.delete()
        }
    }
}
