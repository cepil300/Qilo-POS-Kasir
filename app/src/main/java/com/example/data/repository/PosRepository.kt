package com.example.data.repository

import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.dao.KaryawanDao
import com.example.data.local.dao.KategoriDao
import com.example.data.local.dao.MenuDao
import com.example.data.local.dao.OpnameBahanEntry
import com.example.data.local.dao.OpnameProdukEntry
import com.example.data.local.dao.PengaturanDao
import com.example.data.local.dao.ShiftDao
import com.example.data.local.dao.TransaksiDao
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.Karyawan
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.ShiftLiveSummary
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.ProfileDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.TransaksiSyncDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PosRepository(
    private val bahanBakuDao: BahanBakuDao,
    private val menuDao: MenuDao,
    private val transaksiDao: TransaksiDao,
    private val kategoriDao: KategoriDao,
    private val pengaturanDao: PengaturanDao,
    private val karyawanDao: KaryawanDao,
    private val shiftDao: ShiftDao,
    private val resetAllDatabaseAction: suspend () -> Unit = {}
) {
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun triggerAutoSync() {
        syncScope.launch {
            runCatching {
                val pengaturan = getPengaturanOnce()
                if (pengaturan.userId.isNotBlank() &&
                    pengaturan.autoSyncEnabled &&
                    SupabaseManager.isConfigured()
                ) {
                    SupabaseManager.syncAllData(this@PosRepository)
                }
            }
        }
    }

    // Bahan Baku
    val allBahan: Flow<List<BahanBaku>> = bahanBakuDao.getAllBahan()
    val allLogWaste: Flow<List<LogWaste>> = bahanBakuDao.getAllLogWaste()
    val allLogStok: Flow<List<LogStok>> = bahanBakuDao.getAllLogStok()

    fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>> =
        bahanBakuDao.getLogWasteByPeriod(startTime, endTime)

    fun getLogStokByPeriod(startTime: Long, endTime: Long): Flow<List<LogStok>> =
        bahanBakuDao.getLogStokByPeriod(startTime, endTime)

    suspend fun tambahAtauRestockBahan(
        nama: String,
        satuan: String,
        jumlahStok: Double,
        totalHargaBeli: Double,
        batasMinimum: Double? = null
    ): BahanBaku {
        return bahanBakuDao.tambahAtauRestockBahan(
            nama = nama,
            satuan = satuan,
            jumlahStokBaru = jumlahStok,
            totalHargaBeliBaru = totalHargaBeli,
            batasMinimum = batasMinimum
        ).also { triggerAutoSync() }
    }

    suspend fun restockBahanById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeli: Double,
        batasMinimum: Double? = null
    ): BahanBaku {
        return bahanBakuDao.restockById(
            bahanId = bahanId,
            jumlahTambah = jumlahTambah,
            totalHargaBeliBaru = totalHargaBeli,
            batasMinimum = batasMinimum
        ).also { triggerAutoSync() }
    }

    suspend fun catatWasteBahan(
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste = bahanBakuDao.catatWasteBahan(bahanId, jumlahRusak, alasan)
        .also { triggerAutoSync() }

    suspend fun deleteBahan(bahan: BahanBaku) {
        bahanBakuDao.deleteBahan(bahan)
        triggerAutoSync()
    }

    suspend fun updateBahan(bahan: BahanBaku) {
        bahanBakuDao.updateBahan(bahan.copy(updatedAt = System.currentTimeMillis()))
        triggerAutoSync()
    }

    // Kategori Menu
    val allKategori: Flow<List<Kategori>> = kategoriDao.getAllKategori()

    suspend fun addKategori(nama: String): Long = kategoriDao.addKategori(nama)

    suspend fun renameKategori(kategori: Kategori, newName: String) =
        kategoriDao.renameKategori(kategori, newName)

    suspend fun deleteKategori(kategori: Kategori) = kategoriDao.deleteKategori(kategori)

    suspend fun swapKategoriUrutan(first: Kategori, second: Kategori) =
        kategoriDao.swapUrutan(first, second)

    suspend fun countMenusByKategori(namaKategori: String): Int =
        kategoriDao.countMenusByKategori(namaKategori)

    // Pengaturan Toko & Struk
    val pengaturanToko: Flow<PengaturanToko> = pengaturanDao.observePengaturan()
        .map { it ?: PengaturanToko() }

    suspend fun getPengaturanOnce(): PengaturanToko =
        pengaturanDao.getPengaturanOnce() ?: PengaturanToko()

    suspend fun savePengaturan(pengaturan: PengaturanToko) {
        pengaturanDao.upsertPengaturan(pengaturan.copy(id = 1))
    }

    suspend fun saveAuthSession(
        userId: String,
        email: String,
        namaToko: String? = null
    ) {
        val current = getPengaturanOnce()
        val cleanStore = namaToko?.trim().orEmpty()
        savePengaturan(
            current.copy(
                userId = userId.trim(),
                userEmail = email.trim(),
                namaToko = if (cleanStore.isNotBlank()) cleanStore else current.namaToko
            )
        )
    }

    suspend fun updateLastSyncTime(timeMillis: Long) {
        val current = getPengaturanOnce()
        savePengaturan(current.copy(lastSyncTime = timeMillis))
    }

    suspend fun syncCloudNow(): Result<Long> = withContext(syncScope.coroutineContext) {
        SupabaseManager.syncAllData(this@PosRepository)
    }

    suspend fun pullCloudOnLoginIfEmpty(userId: String): Result<Long> =
        withContext(syncScope.coroutineContext) {
            val menus = menuDao.getAllMenusOnce()
            val transaksi = transaksiDao.getAllTransaksiWithDetailsOnce()
            val isEffectivelyEmpty = transaksi.isEmpty() &&
                (menus.isEmpty() || menus.all { it.nama.startsWith("Dummy ", ignoreCase = true) })
            if (isEffectivelyEmpty) {
                SupabaseManager.pullAllDataOnFreshLogin(this@PosRepository, userId)
            } else {
                SupabaseManager.syncAllData(this@PosRepository, userIdOverride = userId)
            }
        }

    suspend fun completeCloudLogin(
        userId: String,
        email: String
    ): Result<Long> = withContext(syncScope.coroutineContext) {
        val syncResult = pullCloudOnLoginIfEmpty(userId)
        saveAuthSession(userId = userId, email = email)
        syncResult
    }

    suspend fun completeCloudRegister(
        userId: String,
        email: String,
        namaToko: String
    ) = withContext(syncScope.coroutineContext) {
        saveAuthSession(userId = userId, email = email, namaToko = namaToko)
        triggerAutoSync()
    }

    suspend fun logoutCloudAccount(): Result<Unit> {
        val signOutResult = SupabaseManager.logout()
        val current = getPengaturanOnce()
        savePengaturan(
            current.copy(
                userId = "",
                userEmail = "",
                lastSyncTime = 0L
            )
        )
        return signOutResult
    }

    // Karyawan & Mode Akses
    val allKaryawan: Flow<List<Karyawan>> = karyawanDao.getAllKaryawan()
    val activeKaryawan: Flow<List<Karyawan>> = karyawanDao.getActiveKaryawan()

    suspend fun insertKaryawan(karyawan: Karyawan): Long =
        karyawanDao.insertKaryawan(karyawan)

    suspend fun updateKaryawan(karyawan: Karyawan) =
        karyawanDao.updateKaryawan(karyawan)

    suspend fun deleteKaryawan(karyawan: Karyawan) =
        karyawanDao.deleteKaryawan(karyawan)

    suspend fun getKaryawanByNama(nama: String): Karyawan? =
        karyawanDao.getKaryawanByNama(nama)

    suspend fun switchToKaryawan(nama: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        val cleanName = nama.trim().ifBlank { "Karyawan" }
        savePengaturan(
            current.copy(
                activeRole = "KARYAWAN",
                activeKaryawanNama = cleanName
            )
        )
        return true
    }

    suspend fun verifyAndSwitchToKaryawan(karyawanId: Long, inputPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        val karyawan = karyawanDao.getKaryawanById(karyawanId) ?: return false
        if (!karyawan.isActive || karyawan.pin != inputPin) return false
        savePengaturan(
            current.copy(
                activeRole = "KARYAWAN",
                activeKaryawanNama = karyawan.nama.trim().ifBlank { "Karyawan" }
            )
        )
        return true
    }

    suspend fun switchToOwner(inputPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin() || current.ownerPin != inputPin) return false
        savePengaturan(
            current.copy(
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun switchToOwnerWithBiometric(): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        savePengaturan(
            current.copy(
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun skipLoginWithDefaultAccounts() {
        val current = getPengaturanOnce()
        val resolvedOwnerPin = if (current.hasOwnerPin()) current.ownerPin else "00000"
        savePengaturan(
            current.copy(
                ownerPin = resolvedOwnerPin,
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        val existingTestKasir = karyawanDao.getKaryawanByNama("Test Kasir")
        if (existingTestKasir == null) {
            karyawanDao.insertKaryawan(
                Karyawan(
                    nama = "Test Kasir",
                    pin = "000000",
                    isActive = true
                )
            )
        }
    }

    suspend fun createOwnerPin(
        newPin: String,
        namaToko: String = "",
        securityQuestion: String = "",
        securityAnswer: String = ""
    ): Boolean {
        val current = getPengaturanOnce()
        if (current.hasOwnerPin()) return false
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false
        val cleanNamaToko = namaToko.trim()
        val cleanQuestion = securityQuestion.trim()
        val cleanAnswer = securityAnswer.trim()
        savePengaturan(
            current.copy(
                namaToko = if (cleanNamaToko.isNotBlank()) cleanNamaToko else current.namaToko,
                ownerPin = newPin,
                securityQuestion = cleanQuestion,
                securityAnswer = cleanAnswer,
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun verifyOwnerSecurityAnswer(answer: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        if (current.securityQuestion.isBlank() || current.securityAnswer.isBlank()) return false
        return current.securityAnswer.trim().equals(answer.trim(), ignoreCase = true)
    }

    suspend fun resetOwnerPinWithSecurityAnswer(answer: String, newPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin()) return false
        if (current.securityQuestion.isBlank() || current.securityAnswer.isBlank()) return false
        if (!current.securityAnswer.trim().equals(answer.trim(), ignoreCase = true)) return false
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false
        savePengaturan(
            current.copy(
                ownerPin = newPin,
                activeRole = "OWNER",
                activeKaryawanNama = current.resolvedNamaPemilik()
            )
        )
        return true
    }

    suspend fun updateOwnerSecurityQuestion(
        currentPin: String,
        securityQuestion: String,
        securityAnswer: String
    ): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin() || current.ownerPin != currentPin) return false
        val cleanQuestion = securityQuestion.trim()
        val cleanAnswer = securityAnswer.trim()
        if (cleanQuestion.isBlank() || cleanAnswer.isBlank()) return false
        savePengaturan(
            current.copy(
                securityQuestion = cleanQuestion,
                securityAnswer = cleanAnswer
            )
        )
        return true
    }

    suspend fun updateOwnerPin(oldPin: String, newPin: String): Boolean {
        val current = getPengaturanOnce()
        if (!current.hasOwnerPin() || current.ownerPin != oldPin) return false
        if (newPin.length != 6 || !newPin.all { it.isDigit() }) return false
        savePengaturan(current.copy(ownerPin = newPin))
        return true
    }

    suspend fun updateNamaPemilik(namaBaru: String): Boolean {
        val cleanName = namaBaru.trim()
        if (cleanName.isBlank()) return false
        val current = getPengaturanOnce()
        val isOwnerActive = current.activeRole != "KARYAWAN" || !current.hasOwnerPin()
        savePengaturan(
            current.copy(
                namaPemilik = cleanName,
                activeKaryawanNama = if (isOwnerActive) cleanName else current.activeKaryawanNama
            )
        )
        return true
    }

    // Menu & AddOn
    val allMenuWithResep: Flow<List<MenuWithResep>> = menuDao.getAllMenuWithResep()
    val allAddOnWithResep: Flow<List<AddOnWithResep>> = menuDao.getAllAddOnWithResep()

    suspend fun saveMenuWithResep(
        menuId: Long?,
        nama: String,
        kategori: String,
        hargaJual: Long,
        komposisi: List<Pair<Long, Double>>,
        hasAddOn: Boolean = false,
        allowedAddOnIds: List<Long> = emptyList(),
        isProdukJadi: Boolean = false,
        stokLangsung: Double = 0.0,
        stokMinimumLangsung: Double = 5.0,
        hppLangsung: Long = 0L
    ): Long = menuDao.saveMenuWithResep(
        menuId = menuId,
        nama = nama,
        kategori = kategori,
        hargaJual = hargaJual,
        komposisi = komposisi,
        hasAddOn = hasAddOn,
        allowedAddOnIds = allowedAddOnIds,
        isProdukJadi = isProdukJadi,
        stokLangsung = stokLangsung,
        stokMinimumLangsung = stokMinimumLangsung,
        hppLangsung = hppLangsung
    ).also { triggerAutoSync() }

    suspend fun restockProdukJadi(
        menuId: Long,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        stokMinimumBaru: Double? = null
    ): Menu {
        return menuDao.restockProdukJadi(
            menuId = menuId,
            jumlahTambah = jumlahTambah,
            hargaBeliPerPcs = hargaBeliPerPcs,
            stokMinimumBaru = stokMinimumBaru
        ).also { triggerAutoSync() }
    }

    suspend fun updateProdukJadiStok(
        menuId: Long,
        nama: String,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    ): Menu = menuDao.updateProdukJadiStok(
        menuId = menuId,
        nama = nama,
        stokBaru = stokBaru,
        hppBaru = hppBaru,
        stokMinimumBaru = stokMinimumBaru
    ).also { triggerAutoSync() }

    suspend fun catatWasteProdukJadi(
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste = menuDao.catatWasteProdukJadi(
        menuId = menuId,
        jumlahRusak = jumlahRusak,
        alasan = alasan
    ).also { triggerAutoSync() }

    suspend fun deleteMenu(menu: Menu) {
        menuDao.deleteMenu(menu)
        triggerAutoSync()
    }

    suspend fun saveAddOnWithResep(
        addOnId: Long?,
        nama: String,
        hargaTambahan: Long,
        komposisi: List<Pair<Long, Double>>
    ): Long = menuDao.saveAddOnWithResep(addOnId, nama, hargaTambahan, komposisi)

    suspend fun deleteAddOn(addOn: AddOn) = menuDao.deleteAddOn(addOn)

    // Transaksi, HoldOrder & Kas Kecil
    val allTransaksi: Flow<List<TransaksiWithDetails>> = transaksiDao.getAllTransaksiWithDetails()
    val allHoldOrders: Flow<List<HoldOrder>> = transaksiDao.getAllHoldOrders()
    val allPengeluaranKas: Flow<List<PengeluaranKas>> = transaksiDao.getAllPengeluaranKas()

    fun getTransaksiByPeriod(startTime: Long, endTime: Long): Flow<List<TransaksiWithDetails>> =
        transaksiDao.getTransaksiByPeriod(startTime, endTime)

    fun getPengeluaranKasByPeriod(startTime: Long, endTime: Long): Flow<List<PengeluaranKas>> =
        transaksiDao.getPengeluaranKasByPeriod(startTime, endTime)

    suspend fun prosesCheckout(
        items: List<CheckoutLineRequest>,
        tipeDiskon: String,
        nilaiDiskon: Long,
        metodePembayaran: String,
        uangDiterimaInput: Long,
        namaPelanggan: String,
        holdOrderId: Long?,
        namaKasir: String = "Pemilik",
        tipePesanan: String = "Dine-In",
        nomorMeja: String = "",
        pajakPersen: Double = 0.0,
        serviceChargePersen: Double = 0.0,
        nominalTunaiSplitInput: Long = 0L
    ): TransaksiWithDetails = transaksiDao.prosesCheckout(
        items = items,
        tipeDiskon = tipeDiskon,
        nilaiDiskon = nilaiDiskon,
        metodePembayaran = metodePembayaran,
        uangDiterimaInput = uangDiterimaInput,
        namaPelanggan = namaPelanggan,
        holdOrderId = holdOrderId,
        namaKasir = namaKasir,
        tipePesanan = tipePesanan,
        nomorMeja = nomorMeja,
        pajakPersen = pajakPersen,
        serviceChargePersen = serviceChargePersen,
        nominalTunaiSplitInput = nominalTunaiSplitInput
    ).also { triggerAutoSync() }

    suspend fun voidTransaksi(
        transaksiId: Long,
        alasan: String,
        voidOleh: String,
        kembalikanStok: Boolean
    ): TransaksiWithDetails = transaksiDao.voidTransaksi(
        transaksiId = transaksiId,
        alasan = alasan,
        voidOleh = voidOleh,
        kembalikanStok = kembalikanStok
    ).also { triggerAutoSync() }

    suspend fun stockOpnameMassal(
        bahanEntries: List<OpnameBahanEntry>,
        produkEntries: List<OpnameProdukEntry>
    ): Int {
        val countBahan = if (bahanEntries.isNotEmpty()) {
            bahanBakuDao.stockOpnameMassalBahan(bahanEntries)
        } else 0
        val countProduk = if (produkEntries.isNotEmpty()) {
            menuDao.stockOpnameMassalProdukJadi(produkEntries)
        } else 0
        val total = countBahan + countProduk
        if (total > 0) {
            triggerAutoSync()
        }
        return total
    }

    // Shift Kasir
    val activeShift: Flow<ShiftKasir?> = shiftDao.observeActiveShift()
    val allShifts: Flow<List<ShiftKasir>> = shiftDao.getAllShifts()
    val recentClosedShifts: Flow<List<ShiftKasir>> = shiftDao.getRecentClosedShifts(20)

    fun computeShiftLiveSummary(
        activeShift: ShiftKasir?,
        closedShifts: List<ShiftKasir>,
        allTransaksi: List<TransaksiWithDetails>,
        allPengeluaran: List<PengeluaranKas>
    ): ShiftLiveSummary {
        if (activeShift == null || activeShift.status != "BUKA") {
            return ShiftLiveSummary(
                activeShift = null,
                recentClosedShifts = closedShifts
            )
        }
        val shiftSales = allTransaksi.filter {
            !it.transaksi.isVoid && it.transaksi.waktuTransaksi >= activeShift.waktuBuka
        }
        val penjualanTunai = shiftSales.sumOf { it.transaksi.effectiveTunai() }
        val penjualanQris = shiftSales.sumOf { it.transaksi.effectiveQris() }
        val totalOmzet = shiftSales.sumOf { it.transaksi.totalBayar }
        val kasKecilCash = allPengeluaran
            .filter { it.waktu >= activeShift.waktuBuka && !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val uangDiharapkan = activeShift.modalAwal + penjualanTunai - kasKecilCash
        return ShiftLiveSummary(
            activeShift = activeShift,
            recentClosedShifts = closedShifts,
            modalAwal = activeShift.modalAwal,
            penjualanTunai = penjualanTunai,
            penjualanQris = penjualanQris,
            totalOmzet = totalOmzet,
            kasKecilCash = kasKecilCash,
            uangDiharapkan = uangDiharapkan,
            jumlahTransaksi = shiftSales.size
        )
    }

    suspend fun bukaShift(
        modalAwal: Long,
        catatanBuka: String = ""
    ): ShiftKasir {
        require(modalAwal >= 0L) { "Modal awal tidak boleh negatif" }
        val existingOpen = shiftDao.getActiveShiftOnce()
        if (existingOpen != null) {
            throw IllegalStateException("Masih ada shift aktif atas nama ${existingOpen.namaKasir}. Tutup shift terlebih dahulu.")
        }
        val pengaturan = getPengaturanOnce()
        val effectiveModal = if (pengaturan.shiftUseModalAwal) modalAwal else 0L
        val namaKasir = if (pengaturan.activeRole == "KARYAWAN" && pengaturan.hasOwnerPin()) {
            pengaturan.activeKaryawanNama.trim().ifBlank { "Karyawan" }
        } else {
            pengaturan.resolvedNamaPemilik()
        }
        val now = System.currentTimeMillis()
        val shift = ShiftKasir(
            namaKasir = namaKasir,
            waktuBuka = now,
            waktuTutup = 0L,
            modalAwal = effectiveModal,
            uangDiharapkan = effectiveModal,
            status = "BUKA",
            catatanBuka = catatanBuka.trim()
        )
        val id = shiftDao.insertShift(shift)
        return shift.copy(id = id)
    }

    suspend fun tutupShift(
        uangFisikAkhir: Long,
        catatanTutup: String = ""
    ): ShiftKasir {
        require(uangFisikAkhir >= 0L) { "Uang fisik akhir tidak boleh negatif" }
        val activeShift = shiftDao.getActiveShiftOnce()
            ?: throw IllegalStateException("Tidak ada shift kasir yang sedang dibuka")

        val sales = transaksiDao.getTransaksiSinceOnce(activeShift.waktuBuka)
            .filter { !it.transaksi.isVoid }
        val pengeluaran = transaksiDao.getPengeluaranSinceOnce(activeShift.waktuBuka)
        val penjualanTunai = sales.sumOf { it.transaksi.effectiveTunai() }
        val penjualanQris = sales.sumOf { it.transaksi.effectiveQris() }
        val kasKecilCash = pengeluaran
            .filter { !it.metodePembayaran.equals("QRIS", ignoreCase = true) }
            .sumOf { it.nominal }
        val uangDiharapkan = activeShift.modalAwal + penjualanTunai - kasKecilCash
        val selisih = uangFisikAkhir - uangDiharapkan
        val now = System.currentTimeMillis()

        val closed = activeShift.copy(
            waktuTutup = now,
            totalPenjualanTunai = penjualanTunai,
            totalPenjualanQris = penjualanQris,
            totalKasKecilCash = kasKecilCash,
            uangDiharapkan = uangDiharapkan,
            uangFisikAkhir = uangFisikAkhir,
            selisih = selisih,
            jumlahTransaksi = sales.size,
            status = "TUTUP",
            catatanTutup = catatanTutup.trim()
        )
        shiftDao.updateShift(closed)
        return closed
    }

    suspend fun insertHoldOrder(holdOrder: HoldOrder): Long =
        transaksiDao.insertHoldOrder(holdOrder)

    suspend fun deleteHoldOrder(holdOrder: HoldOrder) =
        transaksiDao.deleteHoldOrder(holdOrder)

    suspend fun insertPengeluaranKas(pengeluaran: PengeluaranKas): Long =
        transaksiDao.insertPengeluaranKas(pengeluaran)

    suspend fun deletePengeluaranKas(pengeluaran: PengeluaranKas) =
        transaksiDao.deletePengeluaranKas(pengeluaran)

    // Cloud Sync Data Helpers
    suspend fun getAllMenusOnce(): List<Menu> = menuDao.getAllMenusOnce()

    suspend fun getAllBahanOnce(): List<BahanBaku> = bahanBakuDao.getAllBahanOnce()

    suspend fun getAllTransaksiWithDetailsOnce(): List<TransaksiWithDetails> =
        transaksiDao.getAllTransaksiWithDetailsOnce()

    suspend fun markTransaksiSynced(ids: List<Long>) {
        if (ids.isNotEmpty()) {
            transaksiDao.markTransaksiSynced(ids)
        }
    }

    suspend fun mergePulledCloudUpdates(
        remoteProfile: ProfileDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>
    ) {
        if (remoteProfile != null && remoteProfile.namaToko.isNotBlank()) {
            val current = getPengaturanOnce()
            val isDefaultStoreName = current.namaToko.isBlank() ||
                current.namaToko.equals("Qilo", ignoreCase = true)
            if (isDefaultStoreName) {
                savePengaturan(
                    current.copy(
                        namaToko = remoteProfile.namaToko.trim(),
                        alamatDanTelepon = remoteProfile.alamatDanTelepon.ifBlank { current.alamatDanTelepon },
                        namaPemilik = remoteProfile.namaPemilik.ifBlank { current.namaPemilik }
                    )
                )
            }
        }

        val existingCategories = kategoriDao.getAllKategoriOnce().map { it.nama.trim().lowercase() }.toMutableSet()
        val localMenus = menuDao.getAllMenusOnce()
        val localMenuById = localMenus.associateBy { it.id }
        val localMenuByName = localMenus.associateBy { it.nama.trim().lowercase() }

        remoteMenus.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val cleanKategori = remote.kategori.trim().ifBlank { "Kopi" }
            if (!existingCategories.contains(cleanKategori.lowercase())) {
                kategoriDao.addKategori(cleanKategori)
                existingCategories.add(cleanKategori.lowercase())
            }
            val matched = (if (remote.localId > 0L) localMenuById[remote.localId] else null)
                ?: localMenuByName[cleanName.lowercase()]
            if (matched != null) {
                if (remote.updatedAt > matched.updatedAt || matched.updatedAt == 0L) {
                    menuDao.updateMenu(
                        matched.copy(
                            nama = cleanName,
                            kategori = cleanKategori,
                            hargaJual = remote.hargaJual,
                            isActive = remote.isActive,
                            hasAddOn = remote.hasAddOn,
                            isProdukJadi = remote.isProdukJadi,
                            stokLangsung = remote.stokLangsung,
                            stokMinimumLangsung = remote.stokMinimumLangsung,
                            hppLangsung = remote.hppLangsung,
                            updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    )
                }
            } else {
                menuDao.insertMenu(
                    Menu(
                        nama = cleanName,
                        kategori = cleanKategori,
                        hargaJual = remote.hargaJual,
                        isActive = remote.isActive,
                        hasAddOn = remote.hasAddOn,
                        isProdukJadi = remote.isProdukJadi,
                        stokLangsung = remote.stokLangsung,
                        stokMinimumLangsung = remote.stokMinimumLangsung,
                        hppLangsung = remote.hppLangsung,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            }
        }

        val localBahan = bahanBakuDao.getAllBahanOnce()
        val localBahanById = localBahan.associateBy { it.id }
        val localBahanByName = localBahan.associateBy { it.nama.trim().lowercase() }

        remoteBahan.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val matched = (if (remote.localId > 0L) localBahanById[remote.localId] else null)
                ?: localBahanByName[cleanName.lowercase()]
            if (matched != null) {
                if (remote.updatedAt > matched.updatedAt) {
                    bahanBakuDao.updateBahan(
                        matched.copy(
                            nama = cleanName,
                            satuan = remote.satuan.ifBlank { matched.satuan },
                            stok = remote.stok,
                            hargaModalPerSatuan = remote.hargaModalPerSatuan,
                            batasMinimum = remote.batasMinimum,
                            updatedAt = remote.updatedAt
                        )
                    )
                }
            } else {
                bahanBakuDao.insertBahan(
                    BahanBaku(
                        nama = cleanName,
                        satuan = remote.satuan.ifBlank { "gram" },
                        stok = remote.stok,
                        hargaModalPerSatuan = remote.hargaModalPerSatuan,
                        batasMinimum = remote.batasMinimum,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun importPulledCloudDataIfEmpty(
        remoteProfile: ProfileDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteTransaksi: List<TransaksiSyncDto>
    ) {
        if (remoteProfile != null) {
            val current = getPengaturanOnce()
            savePengaturan(
                current.copy(
                    namaToko = remoteProfile.namaToko.trim().ifBlank { current.namaToko },
                    alamatDanTelepon = remoteProfile.alamatDanTelepon.ifBlank { current.alamatDanTelepon },
                    namaPemilik = remoteProfile.namaPemilik.ifBlank { current.namaPemilik }
                )
            )
        }

        // Bersihkan item dummy bawaan bila cloud sudah memiliki data asli milik toko
        if (remoteMenus.isNotEmpty()) {
            menuDao.getAllMenusOnce()
                .filter { it.nama.startsWith("Dummy ", ignoreCase = true) }
                .forEach { menuDao.deleteMenu(it) }
        }
        if (remoteBahan.isNotEmpty()) {
            bahanBakuDao.getAllBahanOnce()
                .filter { it.nama.startsWith("Dummy ", ignoreCase = true) }
                .forEach { bahanBakuDao.deleteBahan(it) }
        }

        mergePulledCloudUpdates(
            remoteProfile = null,
            remoteMenus = remoteMenus,
            remoteBahan = remoteBahan
        )

        remoteTransaksi.forEach { remote ->
            if (remote.nomorStruk.isBlank()) return@forEach
            val existing = transaksiDao.getTransaksiByNomorStruk(remote.nomorStruk)
            if (existing == null) {
                transaksiDao.insertTransaksi(
                    Transaksi(
                        nomorStruk = remote.nomorStruk,
                        waktuTransaksi = remote.waktuTransaksi,
                        subtotal = remote.subtotal,
                        tipeDiskon = remote.tipeDiskon,
                        nilaiDiskon = remote.nilaiDiskon,
                        diskonRupiah = remote.diskonRupiah,
                        totalBayar = remote.totalBayar,
                        totalHpp = remote.totalHpp,
                        metodePembayaran = remote.metodePembayaran,
                        uangDiterima = remote.uangDiterima,
                        kembalian = remote.kembalian,
                        namaPelanggan = remote.namaPelanggan,
                        namaKasir = remote.namaKasir,
                        tipePesanan = remote.tipePesanan,
                        nomorMeja = remote.nomorMeja,
                        pajakPersen = remote.pajakPersen,
                        pajakRupiah = remote.pajakRupiah,
                        serviceChargePersen = remote.serviceChargePersen,
                        serviceChargeRupiah = remote.serviceChargeRupiah,
                        nominalTunai = remote.nominalTunai,
                        nominalQris = remote.nominalQris,
                        isVoid = remote.isVoid,
                        alasanVoid = remote.alasanVoid,
                        waktuVoid = remote.waktuVoid,
                        voidOleh = remote.voidOleh,
                        isSynced = true
                    )
                )
            }
        }
    }

    // Reset Data
    suspend fun clearAllTransaksiData() {
        transaksiDao.clearAllTransaksiData()
        shiftDao.deleteAllShifts()
    }

    suspend fun resetAllDatabase() = resetAllDatabaseAction()
}
