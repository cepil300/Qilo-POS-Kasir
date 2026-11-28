package com.example.data.repository

import com.example.data.local.dao.BahanBakuDao
import com.example.data.local.dao.CheckoutLineRequest
import com.example.data.local.dao.KategoriDao
import com.example.data.local.dao.MenuDao
import com.example.data.local.dao.PengaturanDao
import com.example.data.local.dao.TransaksiDao
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.BahanBaku
import com.example.data.local.entity.HoldOrder
import com.example.data.local.entity.Kategori
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.PengaturanToko
import com.example.data.local.entity.PengeluaranKas
import com.example.data.local.entity.TransaksiWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PosRepository(
    private val bahanBakuDao: BahanBakuDao,
    private val menuDao: MenuDao,
    private val transaksiDao: TransaksiDao,
    private val kategoriDao: KategoriDao,
    private val pengaturanDao: PengaturanDao,
    private val resetAllDatabaseAction: suspend () -> Unit = {}
) {
    // Bahan Baku
    val allBahan: Flow<List<BahanBaku>> = bahanBakuDao.getAllBahan()
    val allLogWaste: Flow<List<LogWaste>> = bahanBakuDao.getAllLogWaste()

    fun getLogWasteByPeriod(startTime: Long, endTime: Long): Flow<List<LogWaste>> =
        bahanBakuDao.getLogWasteByPeriod(startTime, endTime)

    suspend fun tambahAtauRestockBahan(
        nama: String,
        satuan: String,
        jumlahStok: Double,
        totalHargaBeli: Double
    ): BahanBaku = bahanBakuDao.tambahAtauRestockBahan(nama, satuan, jumlahStok, totalHargaBeli)

    suspend fun restockBahanById(
        bahanId: Long,
        jumlahTambah: Double,
        totalHargaBeli: Double
    ): BahanBaku = bahanBakuDao.restockById(bahanId, jumlahTambah, totalHargaBeli)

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
        allowedAddOnIds: List<Long> = emptyList()
    ): Long = menuDao.saveMenuWithResep(
        menuId = menuId,
        nama = nama,
        kategori = kategori,
        hargaJual = hargaJual,
        komposisi = komposisi,
        hasAddOn = hasAddOn,
        allowedAddOnIds = allowedAddOnIds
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
        holdOrderId: Long?
    ): TransaksiWithDetails = transaksiDao.prosesCheckout(
        items = items,
        tipeDiskon = tipeDiskon,
        nilaiDiskon = nilaiDiskon,
        metodePembayaran = metodePembayaran,
        uangDiterimaInput = uangDiterimaInput,
        namaPelanggan = namaPelanggan,
        holdOrderId = holdOrderId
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
