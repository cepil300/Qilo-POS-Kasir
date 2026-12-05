package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.dao.InsufficientStockException
import com.example.data.local.database.AppDatabase
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.hasOwnerPin
import com.example.data.repository.PosRepository
import com.example.ui.viewmodel.PengaturanViewModel
import com.example.util.BluetoothPrinterHelper
import com.example.util.PdfReceiptGenerator
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Qilo", appName)
    }

    @Test
    fun `restock weighted average cost calculates accurately`() = runTest {
        val bahanDao = db.bahanBakuDao()

        // Stok awal: 100g @ Rp 200/g (total Rp 20.000)
        val first = bahanDao.tambahAtauRestockBahan(
            nama = "Biji Kopi",
            satuan = "gram",
            jumlahStokBaru = 100.0,
            totalHargaBeliBaru = 20000.0
        )
        assertEquals(100.0, first.stok, 0.001)
        assertEquals(200.0, first.hargaModalPerSatuan, 0.001)

        // Restock case-insensitive: +100g seharga Rp 40.000 -> total 200g, rata-rata = (20.000 + 40.000) / 200 = 300
        val restocked = bahanDao.tambahAtauRestockBahan(
            nama = "biji kopi",
            satuan = "gram",
            jumlahStokBaru = 100.0,
            totalHargaBeliBaru = 40000.0
        )
        assertEquals(first.id, restocked.id)
        assertEquals(200.0, restocked.stok, 0.001)
        assertEquals(300.0, restocked.hargaModalPerSatuan, 0.001)
    }

    @Test
    fun `checkout deducts menu and addon stock atomically and prevents overselling`() = runTest {
        val bahanDao = db.bahanBakuDao()
        val menuDao = db.menuDao()
        val transaksiDao = db.transaksiDao()

        val kopi = bahanDao.tambahAtauRestockBahan("Biji Kopi", "gram", 50.0, 10000.0) // Rp 200/g
        val susu = bahanDao.tambahAtauRestockBahan("Susu UHT", "gram", 300.0, 6000.0) // Rp 20/g

        val menuId = menuDao.saveMenuWithResep(
            menuId = null,
            nama = "Latte",
            kategori = "Kopi",
            hargaJual = 25000L,
            komposisi = listOf(kopi.id to 18.0, susu.id to 150.0)
        )
        val addOnId = menuDao.saveAddOnWithResep(
            addOnId = null,
            nama = "Extra Shot",
            hargaTambahan = 6000L,
            komposisi = listOf(kopi.id to 18.0)
        )

        // Checkout 1 Latte + Extra Shot -> butuh 36g Kopi (tersisa 14g) & 150g Susu (tersisa 150g)
        val result = transaksiDao.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = "Latte",
                    hargaMenu = 25000L,
                    addOnIds = listOf(addOnId),
                    addOnsSummary = "Extra Shot (+Rp 6.000)",
                    hargaTambahanAddOn = 6000L,
                    catatan = "Less ice",
                    qty = 1
                )
            ),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 1000L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 50000L,
            namaPelanggan = "Meja 1",
            holdOrderId = null
        )

        assertEquals(31000L, result.transaksi.subtotal)
        assertEquals(30000L, result.transaksi.totalBayar)
        assertEquals(20000L, result.transaksi.kembalian)
        // HPP: (36 * 200) + (150 * 20) = 7200 + 3000 = 10200
        assertEquals(10200L, result.transaksi.totalHpp)

        val potongan = PotonganBahanItem.fromJson(result.details.first().rincianPotongBahan)
        assertEquals(2, potongan.size)

        val kopiAfter = bahanDao.getBahanById(kopi.id)!!
        val susuAfter = bahanDao.getBahanById(susu.id)!!
        assertEquals(14.0, kopiAfter.stok, 0.001)
        assertEquals(150.0, susuAfter.stok, 0.001)

        // Mencoba checkout 1 Latte lagi (butuh 18g kopi, sisa hanya 14g) harus gagal & rollback
        var thrown = false
        try {
            transaksiDao.prosesCheckout(
                items = listOf(
                    CheckoutLineRequest(
                        menuId = menuId,
                        namaMenu = "Latte",
                        hargaMenu = 25000L,
                        addOnIds = emptyList(),
                        addOnsSummary = "",
                        hargaTambahanAddOn = 0L,
                        catatan = "",
                        qty = 1
                    )
                ),
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                metodePembayaran = "QRIS / Transfer",
                uangDiterimaInput = 25000L,
                namaPelanggan = "",
                holdOrderId = null
            )
        } catch (_: InsufficientStockException) {
            thrown = true
        }
        assertTrue(thrown)
        assertEquals(150.0, bahanDao.getBahanById(susu.id)!!.stok, 0.001)
    }

    @Test
    fun `waste deducts stock and logs loss`() = runTest {
        val bahanDao = db.bahanBakuDao()
        val susu = bahanDao.tambahAtauRestockBahan("Susu UHT", "gram", 500.0, 10000.0) // Rp 20/g

        val log = bahanDao.catatWasteBahan(susu.id, 100.0, "Tumpah")
        assertEquals(2000L, log.nilaiKerugianHpp)
        assertEquals(400.0, bahanDao.getBahanById(susu.id)!!.stok, 0.001)
    }

    @Test
    fun `kategori ordering, per-menu addons, and pdf receipt generation work`() = runTest {
        val kategoriDao = db.kategoriDao()
        val bahanDao = db.bahanBakuDao()
        val menuDao = db.menuDao()
        val transaksiDao = db.transaksiDao()

        kategoriDao.addKategori("Kopi")
        kategoriDao.addKategori("Snack")
        val initialCats = kategoriDao.getAllKategoriOnce()
        assertEquals(listOf("Kopi", "Snack"), initialCats.map { it.nama })

        kategoriDao.swapUrutan(initialCats[0], initialCats[1])
        val reorderedCats = kategoriDao.getAllKategoriOnce()
        assertEquals(listOf("Snack", "Kopi"), reorderedCats.map { it.nama })

        val kopi = bahanDao.tambahAtauRestockBahan("Kopi", "gram", 500.0, 50000.0)
        val shotId = menuDao.saveAddOnWithResep(null, "Extra Shot", 6000L, listOf(kopi.id to 18.0))
        val oatId = menuDao.saveAddOnWithResep(null, "Oat Milk", 8000L, listOf(kopi.id to 1.0))

        val latteId = menuDao.saveMenuWithResep(
            menuId = null,
            nama = "Latte",
            kategori = "Kopi",
            hargaJual = 25000L,
            komposisi = listOf(kopi.id to 18.0),
            hasAddOn = true,
            allowedAddOnIds = listOf(shotId)
        )
        val snackId = menuDao.saveMenuWithResep(
            menuId = null,
            nama = "Cookies",
            kategori = "Snack",
            hargaJual = 15000L,
            komposisi = listOf(kopi.id to 5.0),
            hasAddOn = false,
            allowedAddOnIds = listOf(oatId)
        )

        val latteLoaded = menuDao.getMenuWithResepById(latteId)!!
        assertTrue(latteLoaded.menu.hasAddOn)
        assertEquals(listOf(shotId), latteLoaded.allowedAddOns.map { it.id })

        val snackLoaded = menuDao.getMenuWithResepById(snackId)!!
        assertFalse(snackLoaded.menu.hasAddOn)
        assertTrue(snackLoaded.allowedAddOns.isEmpty())

        val trx = transaksiDao.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = latteId,
                    namaMenu = "Latte",
                    hargaMenu = 25000L,
                    addOnIds = listOf(shotId),
                    addOnsSummary = "Extra Shot (+Rp 6.000)",
                    hargaTambahanAddOn = 6000L,
                    catatan = "",
                    qty = 1
                )
            ),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 50000L,
            namaPelanggan = "Budi",
            holdOrderId = null
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val escPosText = String(
            BluetoothPrinterHelper.buildEscPos58mmPayload(
                twd = trx,
                pengaturan = PengaturanToko(namaToko = "KOPI SENJA", footerStruk = "WiFi: kopi123")
            ),
            Charsets.UTF_8
        )
        assertTrue(escPosText.contains("KOPI SENJA"))
        assertTrue(escPosText.contains("Kasir  : Owner"))

        // Robolectric Android 16 doesn't bundle native Skia PDF creation for PdfDocument
        try {
            val pdfFile = PdfReceiptGenerator.generateReceiptPdfFile(
                context = context,
                twd = trx,
                pengaturan = PengaturanToko(namaToko = "KOPI SENJA", footerStruk = "WiFi: kopi123")
            )
            assertTrue(pdfFile.exists())
            assertTrue(pdfFile.length() > 500L)
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("closed") == true)
        }
        assertEquals(2, kategoriDao.getAllKategori().first().size)
    }

    @Test
    fun `karyawan mode switching, owner pin verification, and namaKasir checkout persistence work`() = runTest {
        val repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )

        val rinaId = repo.insertKaryawan(Karyawan(nama = "Rina", pin = "1234", isActive = true))
        assertTrue(rinaId > 0L)
        assertEquals(1, repo.activeKaryawan.first().size)

        // Tidak ada PIN default: belum bisa masuk Mode Karyawan sebelum PIN Owner dibuat
        val initialPengaturan = repo.getPengaturanOnce()
        assertFalse(initialPengaturan.hasOwnerPin())
        assertEquals("", initialPengaturan.ownerPin)
        assertFalse(repo.switchToKaryawan("Rina"))
        assertEquals("OWNER", repo.getPengaturanOnce().activeRole)
        assertFalse(repo.switchToOwner("123456"))

        // Buat PIN Owner terlebih dahulu beserta Nama Toko & pertanyaan keamanan
        assertTrue(
            repo.createOwnerPin(
                newPin = "654321",
                namaToko = "Kedai Qilo",
                securityQuestion = "Nama hewan peliharaan?",
                securityAnswer = "Mochi"
            )
        )
        assertTrue(repo.getPengaturanOnce().hasOwnerPin())
        assertEquals("Kedai Qilo", repo.getPengaturanOnce().namaToko)
        assertEquals("Nama hewan peliharaan?", repo.getPengaturanOnce().securityQuestion)
        // createOwnerPin kedua kali harus gagal
        assertFalse(repo.createOwnerPin("111111"))

        assertTrue(repo.switchToKaryawan("Rina"))
        val afterSwitch = repo.getPengaturanOnce()
        assertEquals("KARYAWAN", afterSwitch.activeRole)
        assertEquals("Rina", afterSwitch.activeKaryawanNama)

        val kopi = repo.tambahAtauRestockBahan("Kopi House", "gram", 200.0, 20000.0)
        val menuId = repo.saveMenuWithResep(null, "Americano", "Kopi", 18000L, listOf(kopi.id to 18.0))

        val trx = repo.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = menuId,
                    namaMenu = "Americano",
                    hargaMenu = 18000L,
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
            uangDiterimaInput = 20000L,
            namaPelanggan = "",
            holdOrderId = null,
            namaKasir = afterSwitch.activeKaryawanNama
        )
        assertEquals("Rina", trx.transaksi.namaKasir)
        val kasirReceipt = String(
            BluetoothPrinterHelper.buildEscPos58mmPayload(trx, afterSwitch),
            Charsets.UTF_8
        )
        assertTrue(kasirReceipt.contains("Kasir  : Rina"))

        // Wrong PIN should fail
        assertFalse(repo.switchToOwner("000000"))
        assertEquals("KARYAWAN", repo.getPengaturanOnce().activeRole)

        // Created Owner PIN 654321 should succeed
        assertTrue(repo.switchToOwner("654321"))
        val backToOwner = repo.getPengaturanOnce()
        assertEquals("OWNER", backToOwner.activeRole)
        assertEquals("Owner", backToOwner.activeKaryawanNama)

        // Update PIN Owner
        assertFalse(repo.updateOwnerPin("999999", "112233"))
        assertTrue(repo.updateOwnerPin("654321", "112233"))
        assertTrue(repo.switchToKaryawan("Rina"))
        assertFalse(repo.switchToOwner("654321"))
        assertTrue(repo.switchToOwner("112233"))

        // Verifikasi login karyawan dengan PIN karyawan & login pemilik via biometrik
        assertFalse(repo.verifyAndSwitchToKaryawan(rinaId, "0000"))
        assertTrue(repo.verifyAndSwitchToKaryawan(rinaId, "1234"))
        assertEquals("KARYAWAN", repo.getPengaturanOnce().activeRole)
        assertEquals("Rina", repo.getPengaturanOnce().activeKaryawanNama)

        assertTrue(repo.switchToOwnerWithBiometric())
        assertEquals("OWNER", repo.getPengaturanOnce().activeRole)
        assertEquals("Owner", repo.getPengaturanOnce().activeKaryawanNama)

        // Lupa PIN via pertanyaan keamanan (case-insensitive & trim)
        assertFalse(repo.verifyOwnerSecurityAnswer("salah"))
        assertTrue(repo.verifyOwnerSecurityAnswer("  mochi "))
        assertFalse(repo.resetOwnerPinWithSecurityAnswer("salah", "998877"))
        assertTrue(repo.resetOwnerPinWithSecurityAnswer("MOCHI", "998877"))
        assertTrue(repo.switchToOwner("998877"))
    }

    @Test
    fun `produk jadi checkout, restock average hpp, and waste work atomically`() = runTest {
        val menuDao = db.menuDao()
        val transaksiDao = db.transaksiDao()

        val cikiId = menuDao.saveMenuWithResep(
            menuId = null,
            nama = "Chitato Sapi Panggang",
            kategori = "Makanan",
            hargaJual = 10000L,
            komposisi = emptyList(),
            isProdukJadi = true,
            stokLangsung = 10.0,
            stokMinimumLangsung = 3.0,
            hppLangsung = 6000L
        )

        // Checkout 3 pcs -> stok tersisa 7, total HPP = 18.000
        val trx = transaksiDao.prosesCheckout(
            items = listOf(
                CheckoutLineRequest(
                    menuId = cikiId,
                    namaMenu = "Chitato Sapi Panggang",
                    hargaMenu = 10000L,
                    addOnIds = emptyList(),
                    addOnsSummary = "",
                    hargaTambahanAddOn = 0L,
                    catatan = "",
                    qty = 3
                )
            ),
            tipeDiskon = "NOMINAL",
            nilaiDiskon = 0L,
            metodePembayaran = "Tunai",
            uangDiterimaInput = 30000L,
            namaPelanggan = "",
            holdOrderId = null
        )
        assertEquals(30000L, trx.transaksi.totalBayar)
        assertEquals(18000L, trx.transaksi.totalHpp)
        assertEquals(7.0, menuDao.getMenuById(cikiId)!!.stokLangsung, 0.001)

        // Restock +7 pcs @ Rp 8.000 -> total 14 pcs, rata-rata HPP = (7*6000 + 7*8000) / 14 = 7000
        val restocked = menuDao.restockProdukJadi(cikiId, 7.0, 8000L)
        assertEquals(14.0, restocked.stokLangsung, 0.001)
        assertEquals(7000L, restocked.hppLangsung)

        // Waste 2 pcs -> stok tersisa 12 pcs, kerugian HPP = 14.000
        val wasteLog = menuDao.catatWasteProdukJadi(cikiId, 2.0, "Kedaluwarsa")
        assertEquals(14000L, wasteLog.nilaiKerugianHpp)
        assertEquals(12.0, menuDao.getMenuById(cikiId)!!.stokLangsung, 0.001)

        // Mencoba checkout 15 pcs (sisa 12) harus gagal dengan InsufficientStockException
        var thrown = false
        try {
            transaksiDao.prosesCheckout(
                items = listOf(
                    CheckoutLineRequest(
                        menuId = cikiId,
                        namaMenu = "Chitato Sapi Panggang",
                        hargaMenu = 10000L,
                        addOnIds = emptyList(),
                        addOnsSummary = "",
                        hargaTambahanAddOn = 0L,
                        catatan = "",
                        qty = 15
                    )
                ),
                tipeDiskon = "NOMINAL",
                nilaiDiskon = 0L,
                metodePembayaran = "Tunai",
                uangDiterimaInput = 150000L,
                namaPelanggan = "",
                holdOrderId = null
            )
        } catch (_: InsufficientStockException) {
            thrown = true
        }
        assertTrue(thrown)
        assertEquals(12.0, menuDao.getMenuById(cikiId)!!.stokLangsung, 0.001)
    }

    @Test
    fun `pengaturan logo upload downscales safely and handles invalid uri without crash`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )
        repo.savePengaturan(PengaturanToko(namaToko = "Kedai Uji", ownerPin = "123456"))

        val viewModel = PengaturanViewModel(repo)

        // Create a large 1200x800 PNG in cacheDir and import via file:// Uri
        val rawFile = File(context.cacheDir, "test_large_logo.png")
        val rawBitmap = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888)
        FileOutputStream(rawFile).use { out ->
            rawBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        rawBitmap.recycle()

        viewModel.saveLogoFromUri(context, Uri.fromFile(rawFile))
        repeat(40) {
            if (repo.getPengaturanOnce().logoPath.isNotBlank()) return@repeat
            delay(50L)
        }

        val saved = repo.getPengaturanOnce()
        assertTrue(saved.logoPath.isNotBlank())
        assertTrue(saved.tampilkanLogo)
        assertEquals("Kedai Uji", saved.namaToko)
        assertEquals("123456", saved.ownerPin)

        val savedFile = File(saved.logoPath)
        assertTrue(savedFile.exists())
        val decoded = BitmapFactory.decodeFile(savedFile.absolutePath)
        assertTrue(decoded.width <= 512 && decoded.height <= 512)
        decoded.recycle()

        // Invalid / non-existent Uri should not crash and should keep existing logo intact
        viewModel.saveLogoFromUri(context, Uri.fromFile(File(context.cacheDir, "does_not_exist.png")))
        delay(200L)
        assertEquals(saved.logoPath, repo.getPengaturanOnce().logoPath)

        // Remove logo clears logoPath and deletes file
        viewModel.removeLogo(context)
        repeat(40) {
            if (repo.getPengaturanOnce().logoPath.isBlank()) return@repeat
            delay(50L)
        }
        assertEquals("", repo.getPengaturanOnce().logoPath)
        assertFalse(savedFile.exists())
        rawFile.delete()
    }

    @Test
    fun `skip login sets default admin pin 00000 and test kasir pin 000000`() = runTest {
        val repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )

        assertFalse(repo.getPengaturanOnce().hasOwnerPin())
        repo.skipLoginWithDefaultAccounts()

        val afterSkip = repo.getPengaturanOnce()
        assertTrue(afterSkip.hasOwnerPin())
        assertEquals("00000", afterSkip.ownerPin)
        assertEquals("OWNER", afterSkip.activeRole)
        assertEquals("Owner", afterSkip.activeKaryawanNama)

        val testKasir = repo.getKaryawanByNama("Test Kasir")
        assertTrue(testKasir != null)
        assertEquals("000000", testKasir!!.pin)
        assertTrue(testKasir.isActive)

        // Switching to Test Kasir with PIN 000000 and back to Admin with PIN 00000 must succeed
        assertTrue(repo.verifyAndSwitchToKaryawan(testKasir.id, "000000"))
        assertEquals("KARYAWAN", repo.getPengaturanOnce().activeRole)
        assertEquals("Test Kasir", repo.getPengaturanOnce().activeKaryawanNama)

        assertFalse(repo.switchToOwner("12345"))
        assertTrue(repo.switchToOwner("00000"))
        assertEquals("OWNER", repo.getPengaturanOnce().activeRole)

        // Calling skipLoginWithDefaultAccounts again must not duplicate Test Kasir
        repo.skipLoginWithDefaultAccounts()
        assertEquals(1, repo.activeKaryawan.first().count { it.nama == "Test Kasir" })

        // Changing 5-digit default PIN 00000 to 6-digit PIN works
        assertTrue(repo.updateOwnerPin("00000", "654321"))
        assertEquals("654321", repo.getPengaturanOnce().ownerPin)
    }

    @Test
    fun `pengaturan backup folder manual setting and reset to default work`() = runTest {
        val repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )
        val viewModel = PengaturanViewModel(repo)

        val treeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FQiloBackup")
        viewModel.setBackupFolder(treeUri)
        repeat(40) {
            if (repo.getPengaturanOnce().backupFolderUri.isNotBlank()) return@repeat
            delay(50L)
        }

        val withManual = repo.getPengaturanOnce()
        assertEquals(treeUri.toString(), withManual.backupFolderUri)
        assertTrue(withManual.backupFolderLabel.contains("Documents/QiloBackup"))

        viewModel.clearBackupFolder()
        repeat(40) {
            if (repo.getPengaturanOnce().backupFolderUri.isBlank()) return@repeat
            delay(50L)
        }
        val cleared = repo.getPengaturanOnce()
        assertEquals("", cleared.backupFolderUri)
        assertEquals("", cleared.backupFolderLabel)
    }

    @Test
    fun `cloud auth session, merge updates, and unconfigured supabase safety work`() = runTest {
        val repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )

        // Configured BuildConfig values must report configured and validate malformed input locally
        assertTrue(com.example.data.remote.SupabaseManager.isConfigured())
        val invalidLoginRes = com.example.data.remote.SupabaseManager.login("invalid-email", "")
        assertTrue(invalidLoginRes.isFailure)

        // Saving auth session updates userId, userEmail, and namaToko
        repo.saveAuthSession(
            userId = "user-uuid-123",
            email = "owner@qilo.id",
            namaToko = "Kopi Nusantara"
        )
        val loggedIn = repo.getPengaturanOnce()
        assertEquals("user-uuid-123", loggedIn.userId)
        assertEquals("owner@qilo.id", loggedIn.userEmail)
        assertEquals("Kopi Nusantara", loggedIn.namaToko)
        assertTrue(loggedIn.autoSyncEnabled)

        // Merging remote menus & bahan creates/updates local records cleanly
        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = listOf(
                com.example.data.remote.MenuSyncDto(
                    userId = "user-uuid-123",
                    localId = 0L,
                    nama = "Es Kopi Cloud",
                    kategori = "Signature",
                    hargaJual = 24000L,
                    isActive = true,
                    updatedAt = 2000L
                )
            ),
            remoteBahan = listOf(
                com.example.data.remote.BahanBakuSyncDto(
                    userId = "user-uuid-123",
                    localId = 0L,
                    nama = "Sirup Karamel Cloud",
                    satuan = "ml",
                    stok = 1000.0,
                    hargaModalPerSatuan = 50.0,
                    batasMinimum = 100.0,
                    updatedAt = 2000L
                )
            )
        )
        val pulledMenus = repo.getAllMenusOnce()
        assertTrue(pulledMenus.any { it.nama == "Es Kopi Cloud" && it.hargaJual == 24000L })
        val pulledBahan = repo.getAllBahanOnce()
        assertTrue(pulledBahan.any { it.nama == "Sirup Karamel Cloud" && it.stok == 1000.0 })

        // Logout clears userId, userEmail, lastSyncTime, and Account A local data so another account never inherits it
        repo.updateLastSyncTime(123456789L)
        assertEquals(123456789L, repo.getPengaturanOnce().lastSyncTime)
        repo.logoutCloudAccount()
        val afterLogout = repo.getPengaturanOnce()
        assertEquals("", afterLogout.userId)
        assertEquals("", afterLogout.userEmail)
        assertEquals(0L, afterLogout.lastSyncTime)
        assertTrue(repo.getAllMenusOnce().isEmpty())
    }

    @Test
    fun `cloud pull updates text settings without clearing local images and deduplicates waste and kas kecil`() = runTest {
        val repo = PosRepository(
            bahanBakuDao = db.bahanBakuDao(),
            menuDao = db.menuDao(),
            transaksiDao = db.transaksiDao(),
            kategoriDao = db.kategoriDao(),
            pengaturanDao = db.pengaturanDao(),
            karyawanDao = db.karyawanDao(),
            shiftDao = db.shiftDao()
        )

        repo.savePengaturan(
            PengaturanToko(
                userId = "u-sync-1",
                namaToko = "Toko Lama",
                logoPath = "/data/user/0/app/files/store_logo_local.png",
                qrisImagePath = "/data/user/0/app/files/store_qris_local.png",
                updatedAt = 1000L
            )
        )

        val wasteList = listOf(
            com.example.data.remote.WasteLogSyncDto(
                id = "w-1",
                userId = "u-sync-1",
                localId = 10L,
                itemId = "1",
                namaItem = "Biji Kopi",
                tipeItem = "Bahan Baku",
                jumlah = 50.0,
                satuan = "gram",
                estimasiKerugian = 10000L,
                keterangan = "Tumpah",
                namaKasir = "Owner",
                tanggal = 5000L
            )
        )
        val kasList = listOf(
            com.example.data.remote.PengeluaranKasSyncDto(
                id = "k-1",
                userId = "u-sync-1",
                localId = 20L,
                waktu = 6000L,
                keterangan = "Beli Susu",
                nominal = 35000L,
                metodePembayaran = "Cash",
                updatedAt = 6000L
            )
        )

        repo.mergePulledCloudUpdates(
            remoteProfile = com.example.data.remote.ProfileReadDto(
                id = "u-sync-1",
                namaToko = "Toko Cloud Baru",
                alamatDanTelepon = "Jl. Merdeka No. 9 • 08111",
                footerStruk = "Terima kasih sudah berkunjung!",
                pajakPersen = 10.0,
                serviceChargePersen = 5.0,
                ownerPin = "654321",
                updatedAt = 9000L
            ),
            remoteMenus = emptyList(),
            remoteBahan = emptyList(),
            remoteKaryawan = listOf(
                com.example.data.remote.KaryawanSyncDto(
                    id = "kar-1",
                    userId = "u-sync-1",
                    nama = "Dina",
                    pin = "2468",
                    isActive = true,
                    updatedAt = 9000L
                )
            ),
            remoteWasteLogs = wasteList,
            remotePengeluaranKas = kasList
        )

        // Second pull of identical waste & kas kecil must not duplicate records
        repo.mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = emptyList(),
            remoteBahan = emptyList(),
            remoteWasteLogs = wasteList,
            remotePengeluaranKas = kasList
        )

        val updatedSettings = repo.getPengaturanOnce()
        assertEquals("Toko Cloud Baru", updatedSettings.namaToko)
        assertEquals("Jl. Merdeka No. 9 • 08111", updatedSettings.alamatDanTelepon)
        assertEquals("Terima kasih sudah berkunjung!", updatedSettings.footerStruk)
        assertEquals(10.0, updatedSettings.pajakPersen, 0.001)
        assertEquals(5.0, updatedSettings.serviceChargePersen, 0.001)
        assertEquals("654321", updatedSettings.ownerPin)
        // Local image paths must remain intact
        assertEquals("/data/user/0/app/files/store_logo_local.png", updatedSettings.logoPath)
        assertEquals("/data/user/0/app/files/store_qris_local.png", updatedSettings.qrisImagePath)

        assertEquals(1, repo.getAllKaryawanOnce().count { it.nama == "Dina" && it.pin == "2468" })
        assertEquals(1, repo.getAllLogWasteOnce().size)
        assertEquals(1, repo.getAllPengeluaranKasOnce().size)
        assertEquals(35000L, repo.getAllPengeluaranKasOnce().first().nominal)
    }
}

