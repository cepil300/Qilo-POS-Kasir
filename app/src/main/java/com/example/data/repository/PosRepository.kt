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
import com.example.data.local.entity.PotonganBahanItem
import com.example.data.local.entity.ResepMenu
import com.example.data.local.entity.ShiftKasir
import com.example.data.local.entity.ShiftLiveSummary
import com.example.data.local.entity.Transaksi
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.effectiveQris
import com.example.data.local.entity.effectiveTunai
import com.example.data.local.entity.hasOwnerPin
import com.example.data.local.entity.resolvedNamaPemilik
import com.example.data.remote.BahanBakuSyncDto
import com.example.data.remote.KaryawanSyncDto
import com.example.data.remote.KategoriSyncDto
import com.example.data.remote.MenuSyncDto
import com.example.data.remote.PengeluaranKasSyncDto
import com.example.data.remote.ProfileReadDto
import com.example.data.remote.ResepMenuSyncDto
import com.example.data.remote.SupabaseManager
import com.example.data.remote.TransaksiSyncDto
import com.example.data.remote.WasteLogSyncDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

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

    private fun isAutoSyncEligible(pengaturan: PengaturanToko): Boolean {
        return pengaturan.userId.isNotBlank() &&
            !pengaturan.userId.startsWith("local-skip") &&
            pengaturan.autoSyncEnabled &&
            SupabaseManager.isConfigured()
    }

    private fun activeCashierName(pengaturan: PengaturanToko): String {
        return if (pengaturan.activeRole == "KARYAWAN" && pengaturan.hasOwnerPin()) {
            pengaturan.activeKaryawanNama.trim().ifBlank { "Karyawan" }
        } else {
            pengaturan.resolvedNamaPemilik()
        }
    }

    private fun triggerAutoSync() {
        syncScope.launch {
            runCatching {
                val pengaturan = getPengaturanOnce()
                if (isAutoSyncEligible(pengaturan)) {
                    SupabaseManager.syncAllData(this@PosRepository)
                }
            }
        }
    }

    private fun triggerBahanStockSync(bahanList: List<BahanBaku>) {
        if (bahanList.isEmpty()) return
        syncScope.launch {
            val pengaturan = getPengaturanOnce()
            if (isAutoSyncEligible(pengaturan)) {
                SupabaseManager.pushBahanStockRealtime(pengaturan.userId, bahanList)
            }
        }
    }

    private fun triggerMenuStockSync(menuList: List<Menu>) {
        if (menuList.isEmpty()) return
        syncScope.launch {
            val pengaturan = getPengaturanOnce()
            if (isAutoSyncEligible(pengaturan)) {
                SupabaseManager.pushMenuStockRealtime(pengaturan.userId, menuList, this@PosRepository)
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
        ).also { savedBahan ->
            triggerBahanStockSync(listOf(savedBahan))
        }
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
        ).also { updatedBahan ->
            triggerBahanStockSync(listOf(updatedBahan))
        }
    }

    suspend fun catatWasteBahan(
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        val log = bahanBakuDao.catatWasteBahan(bahanId, jumlahRusak, alasan)
        val updatedBahan = bahanBakuDao.getBahanById(bahanId)
        val pengaturan = getPengaturanOnce()
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                updatedBahan?.let {
                    SupabaseManager.pushBahanStockRealtime(pengaturan.userId, listOf(it))
                }
                SupabaseManager.pushWasteLogRealtime(
                    userId = pengaturan.userId,
                    logWaste = log,
                    tipeItem = "Bahan Baku",
                    namaKasir = activeCashierName(pengaturan)
                )
            }
        }
        return log
    }

    suspend fun deleteBahan(bahan: BahanBaku) {
        val pengaturan = getPengaturanOnce()
        bahanBakuDao.deleteBahan(bahan)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteBahan(pengaturan.userId, bahan.id, bahan.nama)
                runCatching { SupabaseManager.syncAllData(this@PosRepository) }
            }
        }
    }

    suspend fun updateBahan(bahan: BahanBaku) {
        val updated = bahan.copy(updatedAt = System.currentTimeMillis())
        bahanBakuDao.updateBahan(updated)
        triggerBahanStockSync(listOf(updated))
    }

    // Kategori Menu
    val allKategori: Flow<List<Kategori>> = kategoriDao.getAllKategori()

    suspend fun addKategori(nama: String): Long =
        kategoriDao.addKategori(nama).also { triggerAutoSync() }

    suspend fun renameKategori(kategori: Kategori, newName: String) {
        val cleanNew = newName.trim()
        val oldName = kategori.nama.trim()
        kategoriDao.renameKategori(kategori, newName)
        val pengaturan = getPengaturanOnce()
        if (cleanNew.isNotBlank() &&
            !oldName.equals(cleanNew, ignoreCase = false) &&
            pengaturan.userId.isNotBlank() &&
            !pengaturan.userId.startsWith("local-skip") &&
            pengaturan.autoSyncEnabled &&
            SupabaseManager.isConfigured()
        ) {
            syncScope.launch {
                SupabaseManager.renameRemoteKategori(pengaturan.userId, oldName, cleanNew)
                runCatching { SupabaseManager.syncAllData(this@PosRepository) }
            }
        }
    }

    suspend fun deleteKategori(kategori: Kategori) {
        val pengaturan = getPengaturanOnce()
        kategoriDao.deleteKategori(kategori)
        if (pengaturan.userId.isNotBlank() &&
            !pengaturan.userId.startsWith("local-skip") &&
            pengaturan.autoSyncEnabled &&
            SupabaseManager.isConfigured()
        ) {
            syncScope.launch {
                SupabaseManager.deleteRemoteKategori(pengaturan.userId, kategori.nama)
                runCatching { SupabaseManager.syncAllData(this@PosRepository) }
            }
        }
    }

    suspend fun swapKategoriUrutan(first: Kategori, second: Kategori) {
        kategoriDao.swapUrutan(first, second)
        triggerAutoSync()
    }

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

    suspend fun saveUserPengaturan(pengaturan: PengaturanToko) {
        val updated = pengaturan.copy(id = 1, updatedAt = System.currentTimeMillis())
        savePengaturan(updated)
        if (isAutoSyncEligible(updated)) {
            syncScope.launch {
                SupabaseManager.pushProfileRealtime(updated.userId, updated)
            }
        }
    }

    suspend fun saveAuthSession(
        userId: String,
        email: String,
        username: String? = null,
        namaToko: String? = null
    ) {
        val current = getPengaturanOnce()
        val cleanStore = namaToko?.trim().orEmpty()
        val cleanUsername = username?.trim()?.lowercase().orEmpty()
        savePengaturan(
            current.copy(
                userId = userId.trim(),
                userEmail = email.trim(),
                username = if (cleanUsername.isNotBlank()) cleanUsername else current.username,
                namaToko = if (cleanStore.isNotBlank()) cleanStore else current.namaToko,
                updatedAt = if (cleanStore.isNotBlank()) System.currentTimeMillis() else current.updatedAt
            )
        )
    }

    suspend fun updateLastSyncTime(timeMillis: Long) {
        val current = getPengaturanOnce()
        savePengaturan(current.copy(lastSyncTime = timeMillis))
    }

    suspend fun syncCloudNow(): Result<Long> = withContext(syncScope.coroutineContext) {
        val current = getPengaturanOnce()
        if (current.userId.startsWith("local-skip")) {
            return@withContext Result.failure(
                IllegalStateException("Mode Skip Login lokal tidak terhubung ke cloud. Login dengan akun email untuk sinkronisasi.")
            )
        }
        SupabaseManager.syncAllData(this@PosRepository)
    }

    suspend fun syncOnAppOpenIfAuthenticated(): Result<Long>? {
        val current = getPengaturanOnce()
        if (current.userId.isBlank() ||
            current.userId.startsWith("local-skip") ||
            !current.autoSyncEnabled ||
            !SupabaseManager.isConfigured()
        ) {
            return null
        }
        return syncCloudNow()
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
        email: String,
        username: String = ""
    ): Result<Long> = withContext(syncScope.coroutineContext) {
        val syncResult = pullCloudOnLoginIfEmpty(userId)
        saveAuthSession(userId = userId, email = email, username = username)
        syncResult
    }

    suspend fun completeCloudRegister(
        userId: String,
        email: String,
        namaToko: String,
        username: String = ""
    ) = withContext(syncScope.coroutineContext) {
        saveAuthSession(userId = userId, email = email, username = username, namaToko = namaToko)
        triggerAutoSync()
    }

    suspend fun logoutCloudAccount(): Result<Unit> {
        val signOutResult = SupabaseManager.logout()
        val current = getPengaturanOnce()
        savePengaturan(
            current.copy(
                userId = "",
                userEmail = "",
                username = "",
                lastSyncTime = 0L
            )
        )
        return signOutResult
    }

    // Karyawan & Mode Akses
    val allKaryawan: Flow<List<Karyawan>> = karyawanDao.getAllKaryawan()
    val activeKaryawan: Flow<List<Karyawan>> = karyawanDao.getActiveKaryawan()

    suspend fun insertKaryawan(karyawan: Karyawan): Long {
        val now = System.currentTimeMillis()
        val id = karyawanDao.insertKaryawan(karyawan.copy(updatedAt = now))
        val saved = karyawan.copy(id = id, updatedAt = now)
        val pengaturan = getPengaturanOnce()
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushKaryawanRealtime(pengaturan.userId, saved)
            }
        }
        return id
    }

    suspend fun updateKaryawan(karyawan: Karyawan) {
        val updated = karyawan.copy(updatedAt = System.currentTimeMillis())
        karyawanDao.updateKaryawan(updated)
        val pengaturan = getPengaturanOnce()
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushKaryawanRealtime(pengaturan.userId, updated)
            }
        }
    }

    suspend fun deleteKaryawan(karyawan: Karyawan) {
        val pengaturan = getPengaturanOnce()
        karyawanDao.deleteKaryawan(karyawan)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemoteKaryawan(pengaturan.userId, karyawan.id, karyawan.nama)
                runCatching { SupabaseManager.syncAllData(this@PosRepository) }
            }
        }
    }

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
        val resolvedUserId = current.userId.ifBlank { "local-skip-admin" }
        val resolvedEmail = current.userEmail.ifBlank { "admin@qilo.local" }
        savePengaturan(
            current.copy(
                userId = resolvedUserId,
                userEmail = resolvedEmail,
                username = current.username.ifBlank { "admin" },
                namaPemilik = "admin",
                ownerPin = "000000",
                activeRole = "OWNER",
                activeKaryawanNama = "admin"
            )
        )
        val existingTestKasir = karyawanDao.getKaryawanByNama("Test")
        if (existingTestKasir == null) {
            karyawanDao.insertKaryawan(
                Karyawan(
                    nama = "Test",
                    pin = "000000",
                    isActive = true
                )
            )
        } else if (!existingTestKasir.isActive || existingTestKasir.pin != "000000") {
            karyawanDao.updateKaryawan(
                existingTestKasir.copy(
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
        saveUserPengaturan(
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
        saveUserPengaturan(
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
        saveUserPengaturan(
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
        saveUserPengaturan(current.copy(ownerPin = newPin))
        return true
    }

    suspend fun updateNamaPemilik(namaBaru: String): Boolean {
        val cleanName = namaBaru.trim()
        if (cleanName.isBlank()) return false
        val current = getPengaturanOnce()
        val isOwnerActive = current.activeRole != "KARYAWAN" || !current.hasOwnerPin()
        saveUserPengaturan(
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
        ).also { updatedMenu ->
            triggerMenuStockSync(listOf(updatedMenu))
        }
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
    ).also { updatedMenu ->
        triggerMenuStockSync(listOf(updatedMenu))
    }

    suspend fun catatWasteProdukJadi(
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        val log = menuDao.catatWasteProdukJadi(
            menuId = menuId,
            jumlahRusak = jumlahRusak,
            alasan = alasan
        )
        val updatedMenu = menuDao.getMenuById(menuId)
        val pengaturan = getPengaturanOnce()
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                updatedMenu?.let {
                    SupabaseManager.pushMenuStockRealtime(pengaturan.userId, listOf(it), this@PosRepository)
                }
                SupabaseManager.pushWasteLogRealtime(
                    userId = pengaturan.userId,
                    logWaste = log,
                    tipeItem = "Produk Jadi",
                    namaKasir = activeCashierName(pengaturan)
                )
            }
        }
        return log
    }

    suspend fun deleteMenu(menu: Menu) {
        val pengaturan = getPengaturanOnce()
        menuDao.deleteMenu(menu)
        if (pengaturan.userId.isNotBlank() &&
            !pengaturan.userId.startsWith("local-skip") &&
            pengaturan.autoSyncEnabled &&
            SupabaseManager.isConfigured()
        ) {
            syncScope.launch {
                SupabaseManager.deleteRemoteMenu(pengaturan.userId, menu.id, menu.nama)
                runCatching { SupabaseManager.syncAllData(this@PosRepository) }
            }
        }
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
    ): TransaksiWithDetails {
        val twd = transaksiDao.prosesCheckout(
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
        )
        pushAffectedStocksAndTransaksi(twd, includeStocks = true)
        return twd
    }

    suspend fun voidTransaksi(
        transaksiId: Long,
        alasan: String,
        voidOleh: String,
        kembalikanStok: Boolean
    ): TransaksiWithDetails {
        val twd = transaksiDao.voidTransaksi(
            transaksiId = transaksiId,
            alasan = alasan,
            voidOleh = voidOleh,
            kembalikanStok = kembalikanStok
        )
        pushAffectedStocksAndTransaksi(twd, includeStocks = kembalikanStok)
        return twd
    }

    private fun pushAffectedStocksAndTransaksi(
        twd: TransaksiWithDetails,
        includeStocks: Boolean
    ) {
        syncScope.launch {
            runCatching {
                val pengaturan = getPengaturanOnce()
                if (!isAutoSyncEligible(pengaturan)) return@runCatching
                val bahanIds = linkedSetOf<Long>()
                val produkJadiMenuIds = linkedSetOf<Long>()
                if (includeStocks) {
                    twd.details.forEach { detail ->
                        PotonganBahanItem.fromJson(detail.rincianPotongBahan).forEach { pot ->
                            if (pot.bahanId > 0L) {
                                bahanIds.add(pot.bahanId)
                            } else if (pot.bahanId < 0L) {
                                produkJadiMenuIds.add(-pot.bahanId)
                            }
                        }
                    }
                }
                val updatedBahan = bahanIds.mapNotNull { bahanBakuDao.getBahanById(it) }
                val updatedMenus = produkJadiMenuIds.mapNotNull { menuDao.getMenuById(it) }
                SupabaseManager.pushCheckoutOrVoidRealtime(
                    repository = this@PosRepository,
                    userId = pengaturan.userId,
                    transaksiWithDetails = twd,
                    updatedBahan = updatedBahan,
                    updatedProdukJadiMenus = updatedMenus
                )
            }
        }
    }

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
            syncScope.launch {
                val pengaturan = getPengaturanOnce()
                if (isAutoSyncEligible(pengaturan)) {
                    val updatedBahan = bahanEntries.mapNotNull { bahanBakuDao.getBahanById(it.bahanId) }
                    val updatedMenus = produkEntries.mapNotNull { menuDao.getMenuById(it.menuId) }
                    if (updatedBahan.isNotEmpty()) {
                        SupabaseManager.pushBahanStockRealtime(pengaturan.userId, updatedBahan)
                    }
                    if (updatedMenus.isNotEmpty()) {
                        SupabaseManager.pushMenuStockRealtime(pengaturan.userId, updatedMenus, this@PosRepository)
                    }
                }
            }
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

    suspend fun insertPengeluaranKas(pengeluaran: PengeluaranKas): Long {
        val id = transaksiDao.insertPengeluaranKas(pengeluaran)
        val saved = pengeluaran.copy(id = id)
        val pengaturan = getPengaturanOnce()
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.pushPengeluaranKasRealtime(pengaturan.userId, saved)
            }
        }
        return id
    }

    suspend fun deletePengeluaranKas(pengeluaran: PengeluaranKas) {
        val pengaturan = getPengaturanOnce()
        transaksiDao.deletePengeluaranKas(pengeluaran)
        if (isAutoSyncEligible(pengaturan)) {
            syncScope.launch {
                SupabaseManager.deleteRemotePengeluaranKas(pengaturan.userId, pengeluaran)
            }
        }
    }

    // Cloud Sync Data Helpers
    suspend fun getAllKategoriOnce(): List<Kategori> = kategoriDao.getAllKategoriOnce()

    suspend fun getAllKaryawanOnce(): List<Karyawan> = karyawanDao.getAllKaryawanOnce()

    suspend fun getAllMenusOnce(): List<Menu> = menuDao.getAllMenusOnce()

    suspend fun getAllMenusWithResepOnce(): List<MenuWithResep> = menuDao.getAllMenusWithResepOnce()

    suspend fun getAllBahanOnce(): List<BahanBaku> = bahanBakuDao.getAllBahanOnce()

    suspend fun getAllLogWasteOnce(): List<LogWaste> = bahanBakuDao.getAllLogWasteOnce()

    suspend fun getAllPengeluaranKasOnce(): List<PengeluaranKas> = transaksiDao.getAllPengeluaranKasOnce()

    suspend fun getAllTransaksiWithDetailsOnce(): List<TransaksiWithDetails> =
        transaksiDao.getAllTransaksiWithDetailsOnce()

    suspend fun markTransaksiSynced(ids: List<Long>) {
        if (ids.isNotEmpty()) {
            transaksiDao.markTransaksiSynced(ids)
        }
    }

    suspend fun mergePulledCloudUpdates(
        remoteProfile: ProfileReadDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteKategori: List<KategoriSyncDto> = emptyList(),
        remoteResep: List<ResepMenuSyncDto> = emptyList(),
        remoteKaryawan: List<KaryawanSyncDto> = emptyList(),
        remoteWasteLogs: List<WasteLogSyncDto> = emptyList(),
        remotePengeluaranKas: List<PengeluaranKasSyncDto> = emptyList()
    ) {
        val initialPengaturan = getPengaturanOnce()
        val lastSyncTime = initialPengaturan.lastSyncTime

        if (remoteProfile != null) {
            val isDefaultStoreName = initialPengaturan.namaToko.isBlank() ||
                initialPengaturan.namaToko.equals("Qilo", ignoreCase = true)
            val remoteUser = remoteProfile.username.trim().lowercase()
            val isRemoteNewer = remoteProfile.updatedAt > 0L &&
                (initialPengaturan.updatedAt == 0L || remoteProfile.updatedAt > initialPengaturan.updatedAt)
            val shouldUpdateStore = remoteProfile.namaToko.isNotBlank() && (isDefaultStoreName || isRemoteNewer)
            val shouldUpdateUsername = remoteUser.isNotBlank() && initialPengaturan.username.isBlank()
            if (isRemoteNewer || shouldUpdateStore || shouldUpdateUsername) {
                val resolvedNamaPemilik = remoteProfile.namaPemilik.trim()
                    .takeIf { it.isNotBlank() && (isRemoteNewer || isDefaultStoreName) }
                    ?: initialPengaturan.namaPemilik
                val isOwnerActive = initialPengaturan.activeRole != "KARYAWAN" || !initialPengaturan.hasOwnerPin()
                val resolvedOwnerPin = remoteProfile.ownerPin
                    ?.trim()
                    ?.takeIf { it.length in 5..6 && it.all { ch -> ch.isDigit() } && (isRemoteNewer || !initialPengaturan.hasOwnerPin()) }
                    ?: initialPengaturan.ownerPin
                val resolvedQuestion = remoteProfile.securityQuestion
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && (isRemoteNewer || initialPengaturan.securityQuestion.isBlank()) }
                    ?: initialPengaturan.securityQuestion
                val resolvedAnswer = remoteProfile.securityAnswer
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && (isRemoteNewer || initialPengaturan.securityAnswer.isBlank()) }
                    ?: initialPengaturan.securityAnswer
                val combinedAlamat = buildString {
                    val addr = remoteProfile.alamatToko?.trim().orEmpty()
                    val telp = remoteProfile.noTelepon?.trim().orEmpty()
                    if (addr.isNotBlank()) append(addr)
                    if (telp.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(telp)
                    }
                }
                val resolvedRemoteAlamat = remoteProfile.alamatDanTelepon.ifBlank { combinedAlamat }
                val resolvedRemoteFooter = remoteProfile.footerStruk ?: remoteProfile.catatanStruk

                savePengaturan(
                    initialPengaturan.copy(
                        namaToko = if (shouldUpdateStore) remoteProfile.namaToko.trim() else initialPengaturan.namaToko,
                        alamatDanTelepon = if (isRemoteNewer || isDefaultStoreName) {
                            resolvedRemoteAlamat.ifBlank { initialPengaturan.alamatDanTelepon }
                        } else initialPengaturan.alamatDanTelepon,
                        namaPemilik = resolvedNamaPemilik,
                        activeKaryawanNama = if (isOwnerActive) resolvedNamaPemilik.ifBlank { "Pemilik" } else initialPengaturan.activeKaryawanNama,
                        username = if (shouldUpdateUsername) remoteUser else initialPengaturan.username,
                        headerTambahan = if (isRemoteNewer) remoteProfile.headerTambahan ?: initialPengaturan.headerTambahan else initialPengaturan.headerTambahan,
                        footerStruk = if (isRemoteNewer) resolvedRemoteFooter ?: initialPengaturan.footerStruk else initialPengaturan.footerStruk,
                        tampilkanLogo = if (isRemoteNewer) remoteProfile.tampilkanLogo ?: initialPengaturan.tampilkanLogo else initialPengaturan.tampilkanLogo,
                        defaultPrinterName = if (isRemoteNewer) remoteProfile.defaultPrinterName ?: initialPengaturan.defaultPrinterName else initialPengaturan.defaultPrinterName,
                        defaultPrinterAddress = if (isRemoteNewer) remoteProfile.defaultPrinterAddress ?: initialPengaturan.defaultPrinterAddress else initialPengaturan.defaultPrinterAddress,
                        defaultKasirGrid = if (isRemoteNewer) remoteProfile.defaultKasirGrid ?: initialPengaturan.defaultKasirGrid else initialPengaturan.defaultKasirGrid,
                        notifStokMenipis = if (isRemoteNewer) remoteProfile.notifStokMenipis ?: initialPengaturan.notifStokMenipis else initialPengaturan.notifStokMenipis,
                        persenStokMenipis = if (isRemoteNewer) (remoteProfile.persenStokMenipis ?: initialPengaturan.persenStokMenipis).coerceIn(1, 99) else initialPengaturan.persenStokMenipis,
                        themeMode = if (isRemoteNewer) remoteProfile.themeMode?.takeIf { it.isNotBlank() } ?: initialPengaturan.themeMode else initialPengaturan.themeMode,
                        accentTheme = if (isRemoteNewer) remoteProfile.accentTheme?.takeIf { it.isNotBlank() } ?: initialPengaturan.accentTheme else initialPengaturan.accentTheme,
                        ownerPin = resolvedOwnerPin,
                        securityQuestion = resolvedQuestion,
                        securityAnswer = resolvedAnswer,
                        pajakPersen = if (isRemoteNewer) (remoteProfile.pajakPersen ?: initialPengaturan.pajakPersen).coerceIn(0.0, 100.0) else initialPengaturan.pajakPersen,
                        serviceChargePersen = if (isRemoteNewer) (remoteProfile.serviceChargePersen ?: initialPengaturan.serviceChargePersen).coerceIn(0.0, 100.0) else initialPengaturan.serviceChargePersen,
                        shiftUseModalAwal = if (isRemoteNewer) remoteProfile.shiftUseModalAwal ?: initialPengaturan.shiftUseModalAwal else initialPengaturan.shiftUseModalAwal,
                        autoSyncEnabled = if (isRemoteNewer) remoteProfile.autoSyncEnabled ?: initialPengaturan.autoSyncEnabled else initialPengaturan.autoSyncEnabled,
                        updatedAt = maxOf(initialPengaturan.updatedAt, remoteProfile.updatedAt)
                    )
                )
            }
        }

        if (remoteKaryawan.isNotEmpty()) {
            val localKaryawan = karyawanDao.getAllKaryawanOnce()
            val localById = localKaryawan.associateBy { it.id }
            val localByName = localKaryawan.associateBy { it.nama.trim().lowercase() }

            remoteKaryawan.forEach { remote ->
                val cleanName = remote.nama.trim()
                val cleanPin = remote.pin.filter { it.isDigit() }
                if (cleanName.isBlank() || cleanPin.length !in 4..6) return@forEach
                val matched = (if (remote.localId > 0L) localById[remote.localId] else null)
                    ?: localByName[cleanName.lowercase()]
                if (matched != null) {
                    if (remote.updatedAt > matched.updatedAt || matched.updatedAt == 0L) {
                        karyawanDao.updateKaryawan(
                            matched.copy(
                                nama = cleanName,
                                pin = cleanPin,
                                isActive = remote.isActive,
                                updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                            )
                        )
                    }
                } else {
                    karyawanDao.insertKaryawan(
                        Karyawan(
                            nama = cleanName,
                            pin = cleanPin,
                            isActive = remote.isActive,
                            updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        // 1. Kategori & Bahan Baku terlebih dahulu agar foreign key Menu & ResepMenu aman
        val existingCategories = kategoriDao.getAllKategoriOnce()
            .map { it.nama.trim().lowercase() }
            .toMutableSet()

        remoteKategori
            .sortedWith(compareBy<KategoriSyncDto> { it.urutan }.thenBy { it.nama.lowercase() })
            .forEach { remoteKat ->
                val cleanKat = remoteKat.nama.trim()
                if (cleanKat.isNotBlank() && !existingCategories.contains(cleanKat.lowercase())) {
                    kategoriDao.addKategori(cleanKat)
                    existingCategories.add(cleanKat.lowercase())
                }
            }

        val localBahan = bahanBakuDao.getAllBahanOnce()
        val localBahanById = localBahan.associateBy { it.id }
        val localBahanByName = localBahan.associateBy { it.nama.trim().lowercase() }
        val remoteBahanIdToLocalId = mutableMapOf<String, Long>()

        remoteBahan.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val resolvedHargaModal = if (remote.hargaModalPerSatuan > 0.0) {
                remote.hargaModalPerSatuan
            } else {
                remote.hargaModalSatuan.toDouble()
            }
            val matched = (if (remote.localId > 0L) localBahanById[remote.localId] else null)
                ?: localBahanByName[cleanName.lowercase()]
            val localId = if (matched != null) {
                if (remote.updatedAt > matched.updatedAt || matched.updatedAt == 0L) {
                    bahanBakuDao.updateBahan(
                        matched.copy(
                            nama = cleanName,
                            satuan = remote.satuan.ifBlank { matched.satuan },
                            stok = remote.stok,
                            hargaModalPerSatuan = resolvedHargaModal,
                            batasMinimum = remote.batasMinimum,
                            updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    )
                }
                matched.id
            } else {
                bahanBakuDao.insertBahan(
                    BahanBaku(
                        nama = cleanName,
                        satuan = remote.satuan.ifBlank { "gram" },
                        stok = remote.stok,
                        hargaModalPerSatuan = resolvedHargaModal,
                        batasMinimum = remote.batasMinimum,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            }
            if (remote.id.isNotBlank()) {
                remoteBahanIdToLocalId[remote.id] = localId
            }
        }

        // 2. Menu (setelah Kategori tersedia)
        val remoteMenuIdsWithRecipe = remoteResep
            .filter { it.menuId.isNotBlank() && it.jumlahPakai > 0.0 }
            .map { it.menuId }
            .toSet()

        val localMenus = menuDao.getAllMenusOnce()
        val localMenuById = localMenus.associateBy { it.id }
        val localMenuByName = localMenus.associateBy { it.nama.trim().lowercase() }
        val remoteMenuIdToLocalId = mutableMapOf<String, Long>()
        val updatedOrInsertedMenuIds = mutableSetOf<Long>()

        remoteMenus.forEach { remote ->
            val cleanName = remote.nama.trim()
            if (cleanName.isBlank()) return@forEach
            val cleanKategori = remote.kategori.trim().ifBlank { "Kopi" }
            if (!existingCategories.contains(cleanKategori.lowercase())) {
                kategoriDao.addKategori(cleanKategori)
                existingCategories.add(cleanKategori.lowercase())
            }
            val hasRemoteRecipe = remote.id.isNotBlank() && remote.id in remoteMenuIdsWithRecipe
            val effectiveIsProdukJadi = if (hasRemoteRecipe) false else remote.isProdukJadi
            val resolvedHpp = if (remote.hpp > 0L) remote.hpp else remote.hppLangsung
            val matched = (if (remote.localId > 0L) localMenuById[remote.localId] else null)
                ?: localMenuByName[cleanName.lowercase()]
            val localId = if (matched != null) {
                if (remote.updatedAt > matched.updatedAt || matched.updatedAt == 0L) {
                    menuDao.updateMenu(
                        matched.copy(
                            nama = cleanName,
                            kategori = cleanKategori,
                            hargaJual = remote.hargaJual,
                            isActive = remote.isActive,
                            hasAddOn = remote.hasAddOn,
                            isProdukJadi = effectiveIsProdukJadi,
                            stokLangsung = remote.stokLangsung,
                            stokMinimumLangsung = remote.stokMinimumLangsung,
                            hppLangsung = if (effectiveIsProdukJadi) resolvedHpp else matched.hppLangsung,
                            updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                    )
                    updatedOrInsertedMenuIds.add(matched.id)
                }
                matched.id
            } else {
                val insertedId = menuDao.insertMenu(
                    Menu(
                        nama = cleanName,
                        kategori = cleanKategori,
                        hargaJual = remote.hargaJual,
                        isActive = remote.isActive,
                        hasAddOn = remote.hasAddOn,
                        isProdukJadi = effectiveIsProdukJadi,
                        stokLangsung = remote.stokLangsung,
                        stokMinimumLangsung = remote.stokMinimumLangsung,
                        hppLangsung = if (effectiveIsProdukJadi) resolvedHpp else 0L,
                        updatedAt = remote.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
                updatedOrInsertedMenuIds.add(insertedId)
                insertedId
            }
            if (remote.id.isNotBlank()) {
                remoteMenuIdToLocalId[remote.id] = localId
            }
        }

        // 3. Resep Menu (setelah Menu dan BahanBaku tersedia agar foreign key Room valid)
        if (remoteResep.isNotEmpty()) {
            val allLocalMenusWithResep = menuDao.getAllMenusWithResepOnce()
            val localMenuWithResepById = allLocalMenusWithResep.associateBy { it.menu.id }
            val localBahanIds = bahanBakuDao.getAllBahanOnce().map { it.id }.toSet()

            val groupedByLocalMenu = linkedMapOf<Long, MutableMap<Long, Double>>()
            for (row in remoteResep) {
                if (row.jumlahPakai <= 0.0) continue
                val localMenuId = remoteMenuIdToLocalId[row.menuId]
                    ?: row.menuId.toLongOrNull()?.takeIf { it in localMenuWithResepById }
                    ?: continue
                val localBahanId = remoteBahanIdToLocalId[row.bahanBakuId]
                    ?: row.bahanBakuId.toLongOrNull()?.takeIf { it in localBahanIds }
                    ?: continue
                val ingredientMap = groupedByLocalMenu.getOrPut(localMenuId) { linkedMapOf() }
                ingredientMap[localBahanId] = row.jumlahPakai
            }

            for ((localMenuId, ingredientMap) in groupedByLocalMenu) {
                if (ingredientMap.isEmpty()) continue
                val existingMenuWithResep = localMenuWithResepById[localMenuId] ?: continue
                val localMenu = existingMenuWithResep.menu
                val isLocalUnchangedSinceSync = lastSyncTime > 0L && localMenu.updatedAt <= lastSyncTime
                val shouldApplyRemoteResep = localMenuId in updatedOrInsertedMenuIds ||
                    isLocalUnchangedSinceSync ||
                    (!localMenu.isProdukJadi && existingMenuWithResep.resepList.isEmpty())

                if (shouldApplyRemoteResep) {
                    if (localMenu.isProdukJadi) {
                        menuDao.updateMenu(localMenu.copy(isProdukJadi = false))
                    }
                    menuDao.deleteResepMenuByMenuId(localMenuId)
                    val entities = ingredientMap.entries.map { (bahanId, qty) ->
                        ResepMenu(
                            menuId = localMenuId,
                            bahanId = bahanId,
                            jumlahPakai = qty
                        )
                    }
                    menuDao.insertResepMenu(entities)
                }
            }
        }

        // 4. Catatan Waste (waste_log)
        if (remoteWasteLogs.isNotEmpty()) {
            val allBahanNow = bahanBakuDao.getAllBahanOnce()
            val allMenusNow = menuDao.getAllMenusOnce()
            val localWasteMutable = bahanBakuDao.getAllLogWasteOnce().toMutableList()

            remoteWasteLogs.forEach { remote ->
                val baseName = remote.namaItem.removeSuffix("(Produk Jadi)").trim()
                if (baseName.isBlank() || remote.jumlah <= 0.0) return@forEach
                val isProdukJadi = remote.tipeItem.contains("Produk", ignoreCase = true) ||
                    remote.namaItem.contains("(Produk Jadi)", ignoreCase = true)
                val localNamaBahan = if (isProdukJadi) "$baseName (Produk Jadi)" else baseName
                val resolvedWaktu = remote.tanggal.takeIf { it > 0L } ?: System.currentTimeMillis()

                val alreadyExists = localWasteMutable.any { local ->
                    val localBaseName = local.namaBahan.removeSuffix("(Produk Jadi)").trim()
                    abs(local.waktu - resolvedWaktu) <= 2000L &&
                        localBaseName.equals(baseName, ignoreCase = true) &&
                        abs(local.jumlahRusak - remote.jumlah) <= 1e-6 &&
                        local.nilaiKerugianHpp == remote.estimasiKerugian
                }
                if (!alreadyExists) {
                    val resolvedLocalItemId = if (isProdukJadi) {
                        allMenusNow.firstOrNull { it.nama.trim().equals(baseName, ignoreCase = true) }?.id
                            ?: remote.itemId.toLongOrNull()
                            ?: 0L
                    } else {
                        allBahanNow.firstOrNull { it.nama.trim().equals(baseName, ignoreCase = true) }?.id
                            ?: remote.itemId.toLongOrNull()
                            ?: 0L
                    }
                    val newLog = LogWaste(
                        bahanId = resolvedLocalItemId,
                        namaBahan = localNamaBahan,
                        satuan = remote.satuan.ifBlank { if (isProdukJadi) "pcs" else "gram" },
                        jumlahRusak = remote.jumlah,
                        nilaiKerugianHpp = remote.estimasiKerugian,
                        alasan = remote.keterangan.ifBlank { "Rusak / Terbuang" },
                        waktu = resolvedWaktu
                    )
                    val insertedId = bahanBakuDao.insertLogWaste(newLog)
                    localWasteMutable.add(newLog.copy(id = insertedId))
                }
            }
        }

        // 5. Pengeluaran Kas Kecil (pengeluaran_kas)
        if (remotePengeluaranKas.isNotEmpty()) {
            val localPengeluaranMutable = transaksiDao.getAllPengeluaranKasOnce().toMutableList()
            remotePengeluaranKas.forEach { remote ->
                val cleanKet = remote.keterangan.trim()
                if (cleanKet.isBlank() || remote.nominal <= 0L) return@forEach
                val resolvedWaktu = (if (remote.waktu > 0L) remote.waktu else remote.tanggal)
                    .takeIf { it > 0L } ?: System.currentTimeMillis()
                val resolvedMetode = if (remote.metodePembayaran.equals("QRIS", ignoreCase = true)) {
                    "QRIS"
                } else {
                    "Cash"
                }
                val alreadyExists = localPengeluaranMutable.any { local ->
                    (remote.localId > 0L && local.id == remote.localId && abs(local.waktu - resolvedWaktu) <= 2000L) ||
                        (abs(local.waktu - resolvedWaktu) <= 2000L &&
                            local.nominal == remote.nominal &&
                            local.keterangan.trim().equals(cleanKet, ignoreCase = true))
                }
                if (!alreadyExists) {
                    val newKas = PengeluaranKas(
                        waktu = resolvedWaktu,
                        keterangan = cleanKet,
                        nominal = remote.nominal,
                        metodePembayaran = resolvedMetode
                    )
                    val insertedId = transaksiDao.insertPengeluaranKas(newKas)
                    localPengeluaranMutable.add(newKas.copy(id = insertedId))
                }
            }
        }
    }

    suspend fun importPulledCloudDataIfEmpty(
        remoteProfile: ProfileReadDto?,
        remoteMenus: List<MenuSyncDto>,
        remoteBahan: List<BahanBakuSyncDto>,
        remoteTransaksi: List<TransaksiSyncDto>,
        remoteKategori: List<KategoriSyncDto> = emptyList(),
        remoteResep: List<ResepMenuSyncDto> = emptyList(),
        remoteKaryawan: List<KaryawanSyncDto> = emptyList(),
        remoteWasteLogs: List<WasteLogSyncDto> = emptyList(),
        remotePengeluaranKas: List<PengeluaranKasSyncDto> = emptyList()
    ) {
        if (remoteProfile != null) {
            val current = getPengaturanOnce()
            val remoteUser = remoteProfile.username.trim().lowercase()
            val resolvedNamaPemilik = remoteProfile.namaPemilik.trim().ifBlank { current.namaPemilik }
            val resolvedOwnerPin = remoteProfile.ownerPin
                ?.trim()
                ?.takeIf { it.length in 5..6 && it.all { ch -> ch.isDigit() } }
                ?: current.ownerPin
            val combinedAlamat = buildString {
                val addr = remoteProfile.alamatToko?.trim().orEmpty()
                val telp = remoteProfile.noTelepon?.trim().orEmpty()
                if (addr.isNotBlank()) append(addr)
                if (telp.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(telp)
                }
            }
            val resolvedRemoteAlamat = remoteProfile.alamatDanTelepon.ifBlank { combinedAlamat }
            val resolvedRemoteFooter = remoteProfile.footerStruk ?: remoteProfile.catatanStruk
            savePengaturan(
                current.copy(
                    namaToko = remoteProfile.namaToko.trim().ifBlank { current.namaToko },
                    alamatDanTelepon = resolvedRemoteAlamat.ifBlank { current.alamatDanTelepon },
                    namaPemilik = resolvedNamaPemilik,
                    activeKaryawanNama = if (current.activeRole != "KARYAWAN") resolvedNamaPemilik.ifBlank { "Pemilik" } else current.activeKaryawanNama,
                    username = remoteUser.ifBlank { current.username },
                    headerTambahan = remoteProfile.headerTambahan ?: current.headerTambahan,
                    footerStruk = resolvedRemoteFooter ?: current.footerStruk,
                    tampilkanLogo = remoteProfile.tampilkanLogo ?: current.tampilkanLogo,
                    defaultPrinterName = remoteProfile.defaultPrinterName ?: current.defaultPrinterName,
                    defaultPrinterAddress = remoteProfile.defaultPrinterAddress ?: current.defaultPrinterAddress,
                    defaultKasirGrid = remoteProfile.defaultKasirGrid ?: current.defaultKasirGrid,
                    notifStokMenipis = remoteProfile.notifStokMenipis ?: current.notifStokMenipis,
                    persenStokMenipis = (remoteProfile.persenStokMenipis ?: current.persenStokMenipis).coerceIn(1, 99),
                    themeMode = remoteProfile.themeMode?.takeIf { it.isNotBlank() } ?: current.themeMode,
                    accentTheme = remoteProfile.accentTheme?.takeIf { it.isNotBlank() } ?: current.accentTheme,
                    ownerPin = resolvedOwnerPin,
                    securityQuestion = remoteProfile.securityQuestion?.trim()?.ifBlank { current.securityQuestion } ?: current.securityQuestion,
                    securityAnswer = remoteProfile.securityAnswer?.trim()?.ifBlank { current.securityAnswer } ?: current.securityAnswer,
                    pajakPersen = (remoteProfile.pajakPersen ?: current.pajakPersen).coerceIn(0.0, 100.0),
                    serviceChargePersen = (remoteProfile.serviceChargePersen ?: current.serviceChargePersen).coerceIn(0.0, 100.0),
                    shiftUseModalAwal = remoteProfile.shiftUseModalAwal ?: current.shiftUseModalAwal,
                    autoSyncEnabled = remoteProfile.autoSyncEnabled ?: current.autoSyncEnabled,
                    updatedAt = maxOf(current.updatedAt, remoteProfile.updatedAt)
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
            remoteBahan = remoteBahan,
            remoteKategori = remoteKategori,
            remoteResep = remoteResep,
            remoteKaryawan = remoteKaryawan,
            remoteWasteLogs = remoteWasteLogs,
            remotePengeluaranKas = remotePengeluaranKas
        )

        remoteTransaksi.forEach { remote ->
            if (remote.nomorStruk.isBlank()) return@forEach
            val existing = transaksiDao.getTransaksiByNomorStruk(remote.nomorStruk)
            if (existing == null) {
                val resolvedWaktu = if (remote.waktuTransaksi > 0L) remote.waktuTransaksi else remote.tanggal
                val resolvedMetode = remote.metodePembayaran.ifBlank { remote.metodeBayar }
                transaksiDao.insertTransaksi(
                    Transaksi(
                        nomorStruk = remote.nomorStruk,
                        waktuTransaksi = resolvedWaktu,
                        subtotal = remote.subtotal,
                        tipeDiskon = remote.tipeDiskon,
                        nilaiDiskon = remote.nilaiDiskon,
                        diskonRupiah = remote.diskonRupiah,
                        totalBayar = remote.totalBayar,
                        totalHpp = remote.totalHpp,
                        metodePembayaran = resolvedMetode,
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
