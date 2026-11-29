package com.example.data.repository

import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.dao.KaryawanDao
import com.example.data.local.dao.KategoriDao
import com.example.data.local.dao.MenuDao
import com.example.data.local.dao.PengaturanDao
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
import com.example.data.local.entity.TransaksiWithDetails
import com.example.data.local.entity.hasOwnerPin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PosRepository(
    private val bahanBakuDao: BahanBakuDao,
    private val menuDao: MenuDao,
    private val transaksiDao: TransaksiDao,
    private val kategoriDao: KategoriDao,
    private val pengaturanDao: PengaturanDao,
    private val karyawanDao: KaryawanDao,
    private val resetAllDatabaseAction: suspend () -> Unit = {}
) {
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
        totalHargaBeli: Double
    ): BahanBaku {
        val persen = getPengaturanOnce().persenStokMenipis.coerceIn(1, 99)
        return bahanBakuDao.tambahAtauRestockBahan(
            nama = nama,
            satuan = satuan,
            jumlahStokBaru = jumlahStok,
            totalHargaBeliBaru = totalHargaBeli,
            persenStokMenipis = persen
        )
    }

    suspend fun restockBahanById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeli: Double
    ): BahanBaku {
        val persen = getPengaturanOnce().persenStokMenipis.coerceIn(1, 99)
        return bahanBakuDao.restockById(
            bahanId = bahanId,
            jumlahTambah = jumlahTambah,
            totalHargaBeliBaru = totalHargaBeli,
            persenStokMenipis = persen
        )
    }

    suspend fun catatWasteBahan(
        bahanId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste = bahanBakuDao.catatWasteBahan(bahanId, jumlahRusak, alasan)

    suspend fun deleteBahan(bahan: BahanBaku) = bahanBakuDao.deleteBahan(bahan)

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
                activeKaryawanNama = "Owner"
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
                activeKaryawanNama = "Owner"
            )
        )
        return true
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
                activeKaryawanNama = "Owner"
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
                activeKaryawanNama = "Owner"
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
    )

    suspend fun restockProdukJadi(
        menuId: Long,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long
    ): Menu {
        val persen = getPengaturanOnce().persenStokMenipis.coerceIn(1, 99)
        return menuDao.restockProdukJadi(
            menuId = menuId,
            jumlahTambah = jumlahTambah,
            hargaBeliPerPcs = hargaBeliPerPcs,
            persenStokMenipis = persen
        )
    }

    suspend fun catatWasteProdukJadi(
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste = menuDao.catatWasteProdukJadi(
        menuId = menuId,
        jumlahRusak = jumlahRusak,
        alasan = alasan
    )

    suspend fun deleteMenu(menu: Menu) = menuDao.deleteMenu(menu)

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
        namaKasir: String = "Owner"
    ): TransaksiWithDetails = transaksiDao.prosesCheckout(
        items = items,
        tipeDiskon = tipeDiskon,
        nilaiDiskon = nilaiDiskon,
        metodePembayaran = metodePembayaran,
        uangDiterimaInput = uangDiterimaInput,
        namaPelanggan = namaPelanggan,
        holdOrderId = holdOrderId,
        namaKasir = namaKasir
    )

    suspend fun insertHoldOrder(holdOrder: HoldOrder): Long =
        transaksiDao.insertHoldOrder(holdOrder)

    suspend fun deleteHoldOrder(holdOrder: HoldOrder) =
        transaksiDao.deleteHoldOrder(holdOrder)

    suspend fun insertPengeluaranKas(pengeluaran: PengeluaranKas): Long =
        transaksiDao.insertPengeluaranKas(pengeluaran)

    suspend fun deletePengeluaranKas(pengeluaran: PengeluaranKas) =
        transaksiDao.deletePengeluaranKas(pengeluaran)

    // Reset Data
    suspend fun clearAllTransaksiData() = transaksiDao.clearAllTransaksiData()

    suspend fun resetAllDatabase() = resetAllDatabaseAction()
}
