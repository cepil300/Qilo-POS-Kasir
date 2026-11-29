package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.AddOn
import com.example.data.local.entity.AddOnWithResep
import com.example.data.local.entity.LogStok
import com.example.data.local.entity.LogWaste
import com.example.data.local.entity.Menu
import com.example.data.local.entity.MenuAddOnCrossRef
import com.example.data.local.entity.MenuWithResep
import com.example.data.local.entity.ResepAddOn
import com.example.data.local.entity.ResepMenu
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToLong

@Dao
interface MenuDao {

    @Transaction
    @Query("SELECT * FROM menu WHERE isActive = 1 ORDER BY kategori ASC, nama ASC")
    fun getAllMenuWithResep(): Flow<List<MenuWithResep>>

    @Transaction
    @Query("SELECT * FROM menu WHERE id = :menuId")
    suspend fun getMenuWithResepById(menuId: Long): MenuWithResep?

    @Query("SELECT * FROM menu WHERE id = :menuId")
    suspend fun getMenuById(menuId: Long): Menu?

    @Transaction
    @Query("SELECT * FROM add_on WHERE isActive = 1 ORDER BY nama ASC")
    fun getAllAddOnWithResep(): Flow<List<AddOnWithResep>>

    @Transaction
    @Query("SELECT * FROM add_on WHERE id IN (:ids)")
    suspend fun getAddOnsWithResepByIds(ids: List<Long>): List<AddOnWithResep>

    @Insert
    suspend fun insertMenu(menu: Menu): Long

    @Update
    suspend fun updateMenu(menu: Menu)

    @Delete
    suspend fun deleteMenu(menu: Menu)

    @Query("UPDATE menu SET stokLangsung = :stokBaru, hppLangsung = :hppBaru, stokMinimumLangsung = :stokMinimumBaru WHERE id = :menuId")
    suspend fun updateStokDanHppDanMinimumProdukJadi(
        menuId: Long,
        stokBaru: Double,
        hppBaru: Long,
        stokMinimumBaru: Double
    )

    @Query("UPDATE menu SET stokLangsung = :stokBaru WHERE id = :menuId")
    suspend fun updateStokLangsung(menuId: Long, stokBaru: Double)

    @Insert
    suspend fun insertLogWaste(logWaste: LogWaste): Long

    @Insert
    suspend fun insertLogStok(logStok: LogStok): Long

    @Insert
    suspend fun insertResepMenu(resepList: List<ResepMenu>)

    @Query("DELETE FROM resep_menu WHERE menuId = :menuId")
    suspend fun deleteResepMenuByMenuId(menuId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMenuAddOnRefs(refs: List<MenuAddOnCrossRef>)

    @Query("DELETE FROM menu_add_on_cross_ref WHERE menuId = :menuId")
    suspend fun deleteMenuAddOnRefsByMenuId(menuId: Long)

    @Insert
    suspend fun insertAddOn(addOn: AddOn): Long

    @Update
    suspend fun updateAddOn(addOn: AddOn)

    @Delete
    suspend fun deleteAddOn(addOn: AddOn)

    @Insert
    suspend fun insertResepAddOn(resepList: List<ResepAddOn>)

    @Query("DELETE FROM resep_add_on WHERE addOnId = :addOnId")
    suspend fun deleteResepAddOnByAddOnId(addOnId: Long)

    @Transaction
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
    ): Long {
        val cleanStok = if (isProdukJadi) stokLangsung.coerceAtLeast(0.0) else 0.0
        val cleanMinStok = if (isProdukJadi) stokMinimumLangsung.coerceAtLeast(0.0) else 5.0
        val cleanHpp = if (isProdukJadi) hppLangsung.coerceAtLeast(0L) else 0L
        val cleanNama = nama.trim()
        val now = System.currentTimeMillis()

        val targetId = if (menuId == null || menuId == 0L) {
            val newId = insertMenu(
                Menu(
                    nama = cleanNama,
                    kategori = kategori,
                    hargaJual = hargaJual,
                    hasAddOn = hasAddOn,
                    isProdukJadi = isProdukJadi,
                    stokLangsung = cleanStok,
                    stokMinimumLangsung = cleanMinStok,
                    hppLangsung = cleanHpp
                )
            )
            if (isProdukJadi && cleanStok > 0.0) {
                insertLogStok(
                    LogStok(
                        itemId = newId,
                        namaItem = cleanNama,
                        satuan = "pcs",
                        tipeAksi = "INPUT_STOK",
                        kategoriItem = "Produk Jadi",
                        jumlahTambah = cleanStok,
                        stokSebelum = 0.0,
                        stokSesudah = cleanStok,
                        totalHargaBeli = (cleanStok * cleanHpp).roundToLong(),
                        waktu = now
                    )
                )
            }
            newId
        } else {
            val previousMenu = getMenuById(menuId)
            updateMenu(
                Menu(
                    id = menuId,
                    nama = cleanNama,
                    kategori = kategori,
                    hargaJual = hargaJual,
                    hasAddOn = hasAddOn,
                    isProdukJadi = isProdukJadi,
                    stokLangsung = cleanStok,
                    stokMinimumLangsung = cleanMinStok,
                    hppLangsung = cleanHpp
                )
            )
            deleteResepMenuByMenuId(menuId)
            deleteMenuAddOnRefsByMenuId(menuId)
            if (isProdukJadi && cleanStok > 0.0) {
                val prevStok = if (previousMenu?.isProdukJadi == true) previousMenu.stokLangsung.coerceAtLeast(0.0) else 0.0
                val delta = cleanStok - prevStok
                if (delta > 0.0) {
                    insertLogStok(
                        LogStok(
                            itemId = menuId,
                            namaItem = cleanNama,
                            satuan = "pcs",
                            tipeAksi = if (previousMenu?.isProdukJadi == true && prevStok > 0.0) "RESTOCK" else "INPUT_STOK",
                            kategoriItem = "Produk Jadi",
                            jumlahTambah = delta,
                            stokSebelum = prevStok,
                            stokSesudah = cleanStok,
                            totalHargaBeli = (delta * cleanHpp).roundToLong(),
                            waktu = now
                        )
                    )
                }
            }
            menuId
        }
        if (!isProdukJadi && komposisi.isNotEmpty()) {
            val resepEntities = komposisi.map { (bahanId, qty) ->
                ResepMenu(menuId = targetId, bahanId = bahanId, jumlahPakai = qty)
            }
            insertResepMenu(resepEntities)
        }
        if (hasAddOn && allowedAddOnIds.isNotEmpty()) {
            val refs = allowedAddOnIds.distinct().map { addOnId ->
                MenuAddOnCrossRef(menuId = targetId, addOnId = addOnId)
            }
            insertMenuAddOnRefs(refs)
        }
        return targetId
    }

    /**
     * Menambah stok Produk Jadi (tanpa racikan) dan menghitung ulang rata-rata harga modal
     * menggunakan Weighted Average Cost jika harga beli per pcs berubah.
     */
    @Transaction
    suspend fun restockProdukJadi(
        menuId: Long,
        jumlahTambah: Double,
        hargaBeliPerPcs: Long,
        persenStokMenipis: Int = 20
    ): Menu {
        require(jumlahTambah > 0.0) { "Jumlah restock harus lebih dari 0" }
        require(hargaBeliPerPcs >= 0L) { "Harga beli tidak valid" }

        val existing = getMenuById(menuId)
            ?: throw IllegalArgumentException("Produk jadi tidak ditemukan")
        require(existing.isProdukJadi) { "Menu ini bukan produk jadi" }

        val stokLama = existing.stokLangsung.coerceAtLeast(0.0)
        val totalStokBaru = stokLama + jumlahTambah
        val hppRataRataBaru = if (totalStokBaru > 0.0) {
            val totalNilaiLama = stokLama * existing.hppLangsung.coerceAtLeast(0L).toDouble()
            val totalNilaiBaru = jumlahTambah * hargaBeliPerPcs.toDouble()
            ((totalNilaiLama + totalNilaiBaru) / totalStokBaru).roundToLong()
        } else {
            hargaBeliPerPcs
        }
        val cleanPersen = persenStokMenipis.coerceIn(1, 99)
        val stokMinimumBaru = ((totalStokBaru * cleanPersen / 100.0) * 10.0).roundToLong() / 10.0

        updateStokDanHppDanMinimumProdukJadi(menuId, totalStokBaru, hppRataRataBaru, stokMinimumBaru)
        insertLogStok(
            LogStok(
                itemId = existing.id,
                namaItem = existing.nama,
                satuan = "pcs",
                tipeAksi = "RESTOCK",
                kategoriItem = "Produk Jadi",
                jumlahTambah = jumlahTambah,
                stokSebelum = stokLama,
                stokSesudah = totalStokBaru,
                totalHargaBeli = (jumlahTambah * hargaBeliPerPcs).roundToLong(),
                waktu = System.currentTimeMillis()
            )
        )
        return existing.copy(
            stokLangsung = totalStokBaru,
            hppLangsung = hppRataRataBaru,
            stokMinimumLangsung = stokMinimumBaru
        )
    }

    /**
     * Mencatat waste/barang rusak atau kedaluwarsa untuk Produk Jadi.
     */
    @Transaction
    suspend fun catatWasteProdukJadi(
        menuId: Long,
        jumlahRusak: Double,
        alasan: String
    ): LogWaste {
        require(jumlahRusak > 0.0) { "Jumlah rusak harus lebih dari 0" }
        val existing = getMenuById(menuId)
            ?: throw IllegalArgumentException("Produk jadi tidak ditemukan")
        require(existing.isProdukJadi) { "Menu ini bukan produk jadi" }
        require(jumlahRusak <= existing.stokLangsung + 1e-6) {
            "Jumlah waste ($jumlahRusak) melebihi sisa stok (${existing.stokLangsung} pcs)"
        }

        val stokBaru = (existing.stokLangsung - jumlahRusak).coerceAtLeast(0.0)
        updateStokLangsung(menuId, stokBaru)

        val kerugian = (jumlahRusak * existing.hppLangsung.coerceAtLeast(0L)).roundToLong()
        val log = LogWaste(
            bahanId = existing.id,
            namaBahan = "${existing.nama} (Produk Jadi)",
            satuan = "pcs",
            jumlahRusak = jumlahRusak,
            nilaiKerugianHpp = kerugian,
            alasan = alasan.ifBlank { "Rusak / Kedaluwarsa" },
            waktu = System.currentTimeMillis()
        )
        val logId = insertLogWaste(log)
        return log.copy(id = logId)
    }

    @Transaction
    suspend fun saveAddOnWithResep(
        addOnId: Long?,
        nama: String,
        hargaTambahan: Long,
        komposisi: List<Pair<Long, Double>>
    ): Long {
        val targetId = if (addOnId == null || addOnId == 0L) {
            insertAddOn(AddOn(nama = nama.trim(), hargaTambahan = hargaTambahan))
        } else {
            updateAddOn(AddOn(id = addOnId, nama = nama.trim(), hargaTambahan = hargaTambahan))
            deleteResepAddOnByAddOnId(addOnId)
            addOnId
        }
        if (komposisi.isNotEmpty()) {
            val resepEntities = komposisi.map { (bahanId, qty) ->
                ResepAddOn(addOnId = targetId, bahanId = bahanId, jumlahPakai = qty)
            }
            insertResepAddOn(resepEntities)
        }
        return targetId
    }
}
